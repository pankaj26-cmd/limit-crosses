package com.limitcrosses.app.platform.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import com.limitcrosses.app.core.model.AppUsageInfo
import com.limitcrosses.app.core.model.MonitoredAppCatalog
import java.util.Calendar
import java.util.TimeZone

class UsageStatsHelper(private val context: Context) {

    companion object {
        const val PKG_FACEBOOK = MonitoredAppCatalog.PKG_FACEBOOK
        const val PKG_INSTAGRAM = MonitoredAppCatalog.PKG_INSTAGRAM
        const val PKG_SNAPCHAT = MonitoredAppCatalog.PKG_SNAPCHAT

        val MONITORED_PACKAGES = MonitoredAppCatalog.buildActivePackageMap(emptySet())
    }

    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
    private val powerManager =
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager

    @Volatile
    private var lastForegroundQueryEpochMs: Long = 0L

    @Volatile
    private var lastCachedForegroundPkg: String? = null

    @Volatile
    private var lastCachedInteractive: Boolean = true

    fun hasUsagePermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getUsageAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }

    fun hasOverlayPermission(): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun getOverlaySettingsIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            android.net.Uri.parse("package:${context.packageName}")
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }

    /**
     * Determines which package is currently in the foreground by incrementally scanning
     * UsageEvents (short delta window when warm, 15-min lookback on cold start) and returning
     * immediately without querying when the screen is non-interactive.
     */
    fun getForegroundPackage(): String? {
        if (powerManager != null && !powerManager.isInteractive) {
            lastCachedForegroundPkg = null
            lastCachedInteractive = false
            return null
        }
        if (!hasUsagePermission() || usageStatsManager == null) return null
        val endTime = System.currentTimeMillis()
        val midnight = getTodayMidnightEpochMs()
        val isWarmCache = lastForegroundQueryEpochMs > midnight &&
            (endTime - lastForegroundQueryEpochMs) in 1L..60_000L
        val startTime = if (isWarmCache) {
            (lastForegroundQueryEpochMs - 3_000L).coerceAtLeast(midnight)
        } else {
            (endTime - (15 * 60 * 1000L)).coerceAtLeast(midnight)
        }

        try {
            val events = usageStatsManager.queryEvents(startTime, endTime) ?: return null
            val event = UsageEvents.Event()
            var topPackage: String? = if (isWarmCache) lastCachedForegroundPkg else null
            var isInteractive = if (isWarmCache) lastCachedInteractive else true

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED,
                    1 -> { // MOVE_TO_FOREGROUND
                        topPackage = pkg
                        isInteractive = true
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    2 -> { // MOVE_TO_BACKGROUND
                        if (pkg == topPackage) {
                            topPackage = null
                        }
                    }
                    16, // SCREEN_NON_INTERACTIVE
                    17  // KEYGUARD_SHOWN
                    -> {
                        isInteractive = false
                        topPackage = null
                    }
                    15, // SCREEN_INTERACTIVE
                    18  // KEYGUARD_HIDDEN
                    -> {
                        isInteractive = true
                    }
                }
            }
            lastForegroundQueryEpochMs = endTime
            lastCachedForegroundPkg = topPackage
            lastCachedInteractive = isInteractive
            return if (isInteractive) topPackage else null
        } catch (_: Exception) {
            return null
        }
    }

    fun getTodayMidnightEpochMs(): Long {
        return getDayMidnightEpochMs(daysAgo = 0)
    }

    fun getDayMidnightEpochMs(daysAgo: Int): Long {
        val calendar = Calendar.getInstance(TimeZone.getDefault())
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        if (daysAgo != 0) {
            calendar.add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        return calendar.timeInMillis
    }

    fun getNextMidnightEpochMs(): Long {
        val calendar = Calendar.getInstance(TimeZone.getDefault())
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        return calendar.timeInMillis
    }

    fun queryMonitoredAppUsage(
        activePackages: Map<String, Pair<String, String>> = MONITORED_PACKAGES
    ): List<AppUsageInfo> {
        val startTime = getTodayMidnightEpochMs()
        val endTime = System.currentTimeMillis()
        return queryUsageForWindow(startTime, endTime, activePackages, includeLiveOpenAtEnd = true)
    }

    /**
     * Queries real usage for any past calendar day ([daysAgo] = 1 for yesterday, etc.)
     * across [activePackages].
     */
    fun queryHistoricalDayTotalSeconds(
        daysAgo: Int,
        activePackages: Map<String, Pair<String, String>> = MONITORED_PACKAGES
    ): Long {
        if (daysAgo <= 0) {
            return queryMonitoredAppUsage(activePackages).sumOf { it.usageSeconds }
        }
        val dayStart = getDayMidnightEpochMs(daysAgo)
        val dayEnd = getDayMidnightEpochMs(daysAgo - 1) - 1L
        return queryUsageForWindow(dayStart, dayEnd, activePackages, includeLiveOpenAtEnd = false)
            .sumOf { it.usageSeconds }
    }

    /**
     * Multi-activity state-machine query over [startTime..endTime] with boundary clamping
     * and OEM aggregated-stats fallback.
     */
    fun queryUsageForWindow(
        startTime: Long,
        endTime: Long,
        activePackages: Map<String, Pair<String, String>>,
        includeLiveOpenAtEnd: Boolean
    ): List<AppUsageInfo> {
        if (!hasUsagePermission() || usageStatsManager == null || endTime <= startTime) {
            return activePackages.map { (pkg, meta) ->
                AppUsageInfo(
                    packageName = pkg,
                    displayName = meta.first,
                    usageSeconds = 0L,
                    lastTimeUsedEpochMs = 0L,
                    targetDomain = meta.second
                )
            }
        }

        val usageMap = mutableMapOf<String, Long>()
        val lastTimeMap = mutableMapOf<String, Long>()
        activePackages.keys.forEach {
            usageMap[it] = 0L
            lastTimeMap[it] = 0L
        }

        val maxPossibleSecondsInWindow = ((endTime - startTime) / 1000L).coerceAtLeast(0L)

        try {
            val queryStart = startTime - (2 * 60 * 60 * 1000L)
            val events = usageStatsManager.queryEvents(queryStart, endTime)

            if (events != null) {
                val event = UsageEvents.Event()
                val activeActivities = mutableMapOf<String, Long>()

                while (events.hasNextEvent()) {
                    events.getNextEvent(event)
                    val pkg = event.packageName ?: continue
                    val time = event.timeStamp
                    val className = event.className ?: "default"
                    val actKey = "$pkg/$className"

                    when (event.eventType) {
                        UsageEvents.Event.ACTIVITY_RESUMED,
                        1 -> {
                            if (activePackages.containsKey(pkg)) {
                                val prevStart = activeActivities.remove(actKey)
                                if (prevStart != null && time > prevStart) {
                                    val effStart = prevStart.coerceAtLeast(startTime)
                                    val effEnd = time.coerceAtMost(endTime)
                                    if (effEnd > effStart) {
                                        val sec = (effEnd - effStart) / 1000L
                                        usageMap[pkg] = (usageMap[pkg] ?: 0L) + sec
                                    }
                                }
                                activeActivities[actKey] = time
                                if (time > (lastTimeMap[pkg] ?: 0L)) {
                                    lastTimeMap[pkg] = time
                                }
                            } else {
                                val keysToClose = activeActivities.keys.filter { k ->
                                    activePackages.keys.any { k.startsWith("$it/") }
                                }
                                for (k in keysToClose) {
                                    val start = activeActivities.remove(k)
                                    if (start != null && time > start) {
                                        val mPkg = k.substringBefore("/")
                                        val effStart = start.coerceAtLeast(startTime)
                                        val effEnd = time.coerceAtMost(endTime)
                                        if (effEnd > effStart) {
                                            val sec = (effEnd - effStart) / 1000L
                                            usageMap[mPkg] = (usageMap[mPkg] ?: 0L) + sec
                                        }
                                        if (time > (lastTimeMap[mPkg] ?: 0L)) {
                                            lastTimeMap[mPkg] = time
                                        }
                                    }
                                }
                            }
                        }

                        UsageEvents.Event.ACTIVITY_PAUSED,
                        2 -> {
                            if (activePackages.containsKey(pkg)) {
                                val start = activeActivities.remove(actKey)
                                if (start != null && time > start) {
                                    val effStart = start.coerceAtLeast(startTime)
                                    val effEnd = time.coerceAtMost(endTime)
                                    if (effEnd > effStart) {
                                        val sec = (effEnd - effStart) / 1000L
                                        usageMap[pkg] = (usageMap[pkg] ?: 0L) + sec
                                    }
                                }
                                if (time > (lastTimeMap[pkg] ?: 0L)) {
                                    lastTimeMap[pkg] = time
                                }
                            }
                        }

                        16, // SCREEN_NON_INTERACTIVE
                        17  // KEYGUARD_SHOWN
                        -> {
                            val keysToClose = activeActivities.keys.filter { k ->
                                activePackages.keys.any { k.startsWith("$it/") }
                            }
                            for (k in keysToClose) {
                                val start = activeActivities.remove(k)
                                if (start != null && time > start) {
                                    val mPkg = k.substringBefore("/")
                                    val effStart = start.coerceAtLeast(startTime)
                                    val effEnd = time.coerceAtMost(endTime)
                                    if (effEnd > effStart) {
                                        val sec = (effEnd - effStart) / 1000L
                                        usageMap[mPkg] = (usageMap[mPkg] ?: 0L) + sec
                                    }
                                    if (time > (lastTimeMap[mPkg] ?: 0L)) {
                                        lastTimeMap[mPkg] = time
                                    }
                                }
                            }
                        }
                    }
                }

                if (includeLiveOpenAtEnd) {
                    for ((k, start) in activeActivities) {
                        val mPkg = k.substringBefore("/")
                        if (activePackages.containsKey(mPkg) && endTime > start) {
                            val effStart = start.coerceAtLeast(startTime)
                            if (endTime > effStart) {
                                val activeSec = (endTime - effStart) / 1000L
                                usageMap[mPkg] = (usageMap[mPkg] ?: 0L) + activeSec
                                lastTimeMap[mPkg] = endTime
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {}

        if (usageMap.values.all { it == 0L }) {
            try {
                val aggregated = usageStatsManager.queryAndAggregateUsageStats(startTime, endTime)
                if (!aggregated.isNullOrEmpty()) {
                    activePackages.keys.forEach { pkg ->
                        val stat = aggregated[pkg]
                        if (stat != null && stat.totalTimeInForeground > 0L) {
                            val sec = (stat.totalTimeInForeground / 1000L).coerceIn(0L, maxPossibleSecondsInWindow)
                            usageMap[pkg] = sec
                            if (stat.lastTimeUsed > (lastTimeMap[pkg] ?: 0L)) {
                                lastTimeMap[pkg] = stat.lastTimeUsed
                            }
                        }
                    }
                }
            } catch (_: Exception) {}
        }

        activePackages.keys.forEach { pkg ->
            val raw = usageMap[pkg] ?: 0L
            usageMap[pkg] = raw.coerceIn(0L, maxPossibleSecondsInWindow)
        }

        return activePackages.map { (pkg, meta) ->
            AppUsageInfo(
                packageName = pkg,
                displayName = meta.first,
                usageSeconds = usageMap[pkg] ?: 0L,
                lastTimeUsedEpochMs = lastTimeMap[pkg] ?: 0L,
                targetDomain = meta.second
            )
        }
    }

    /**
     * Computes today's monitored usage broken down by 24 hour-of-day buckets (in minutes)
     * for Feature 3 Peak-Hour Heatmap inside Usage Details.
     */
    fun queryTodayHourlyUsageMinutes(
        activePackages: Map<String, Pair<String, String>> = MONITORED_PACKAGES
    ): List<Int> {
        val bucketsSec = LongArray(24)
        if (!hasUsagePermission() || usageStatsManager == null) {
            return List(24) { 0 }
        }
        val todayMidnight = getTodayMidnightEpochMs()
        val now = System.currentTimeMillis()
        try {
            val events = usageStatsManager.queryEvents(todayMidnight, now) ?: return List(24) { 0 }
            val event = UsageEvents.Event()
            val activeStarts = mutableMapOf<String, Long>()
            val cal = Calendar.getInstance(TimeZone.getDefault())

            fun creditSpan(sMs: Long, eMs: Long) {
                if (eMs <= sMs) return
                cal.timeInMillis = sMs
                val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
                bucketsSec[hour] += ((eMs - sMs) / 1000L).coerceAtLeast(0L)
            }

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                val time = event.timeStamp.coerceIn(todayMidnight, now)
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED, 1 -> {
                        if (activePackages.containsKey(pkg)) {
                            activeStarts[pkg] = time
                        } else {
                            activeStarts.entries.toList().forEach { (p, st) ->
                                activeStarts.remove(p)
                                creditSpan(st, time)
                            }
                        }
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED, 2 -> {
                        activeStarts.remove(pkg)?.let { st -> creditSpan(st, time) }
                    }
                    16, 17 -> {
                        activeStarts.entries.toList().forEach { (p, st) ->
                            activeStarts.remove(p)
                            creditSpan(st, time)
                        }
                    }
                }
            }
            activeStarts.values.forEach { st -> creditSpan(st, now) }
        } catch (_: Exception) {}
        return bucketsSec.map { (it / 60L).toInt() }
    }
}

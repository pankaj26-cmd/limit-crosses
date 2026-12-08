package com.limitcrosses.app.data.repository

import com.limitcrosses.app.core.model.AllowanceCalculator
import com.limitcrosses.app.core.model.AppUsageInfo
import com.limitcrosses.app.core.model.CombinedUsageReport
import com.limitcrosses.app.core.model.ExtensionStatus
import com.limitcrosses.app.core.model.FocusPolicyEvaluator
import com.limitcrosses.app.core.model.MonitoredAppCatalog
import com.limitcrosses.app.data.local.LocalDataStorage
import com.limitcrosses.app.domain.repository.DailyHistoryItem
import com.limitcrosses.app.domain.repository.UsageRepository
import com.limitcrosses.app.platform.service.AppBlockerOverlayManager
import com.limitcrosses.app.platform.usage.UsageStatsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class UsageRepositoryImpl(
    private val localDataStorage: LocalDataStorage,
    private val usageStatsHelper: UsageStatsHelper
) : UsageRepository {

    private val usageFlow = MutableStateFlow(createEmptyReport())
    private var simulatedLimitReached = false
    private val repoScope = CoroutineScope(Dispatchers.Default)
    private var hasBackfilledHistory = false

    init {
        refreshUsageSync()
        repoScope.launch {
            localDataStorage.dataUpdatesFlow.collect {
                refreshUsageSync()
            }
        }
    }

    override fun getCombinedUsageFlow(): Flow<CombinedUsageReport> = usageFlow.asStateFlow()

    override suspend fun refreshUsage(): CombinedUsageReport {
        return refreshUsageSync()
    }

    override fun setSimulatedLimitReached(reached: Boolean) {
        simulatedLimitReached = reached
        refreshUsageSync()
    }

    private fun activePackagesMap(): Map<String, Pair<String, String>> {
        val optedIn = localDataStorage.getOptedInOptionalPackages()
        return MonitoredAppCatalog.buildActivePackageMap(optedIn)
    }

    private fun refreshUsageSync(): CombinedUsageReport {
        val isLoggedOut = localDataStorage.getCurrentUserId() == null
        val currentUserId = localDataStorage.getCurrentUserId() ?: "guest"
        val limitConfig = localDataStorage.getLimitConfig(currentUserId)
        val limitMinutes = limitConfig?.dailyLimitMinutes ?: 30

        val activePackages = activePackagesMap()
        val appUsages = usageStatsHelper.queryMonitoredAppUsage(activePackages)
        val totalUsedSeconds = appUsages.sumOf { it.usageSeconds }
        val now = System.currentTimeMillis()

        val todayMidnight = usageStatsHelper.getTodayMidnightEpochMs()
        val activeExtensions = localDataStorage.getAllExtensionRequests().filter {
            it.userId == currentUserId &&
            (it.status == ExtensionStatus.APPROVED || it.status == ExtensionStatus.MODIFIED) &&
            (it.expiresAtEpochMs == null || it.expiresAtEpochMs > now) &&
            ((it.respondedAtEpochMs ?: 0L) >= todayMidnight || it.requestedAtEpochMs >= todayMidnight)
        }

        val evaluation = AllowanceCalculator.evaluateDailyAllowance(
            baseLimitMinutes = limitMinutes,
            totalUsedSeconds = totalUsedSeconds,
            activeExtensions = activeExtensions
        )

        // Check Remote Admin Freeze & Bedtime / Study Focus Lock Schedule
        val freezeState = localDataStorage.getUserFreezeState(currentUserId)
        val isFrozenByAdmin = freezeState?.isFrozen == true

        val schedule = localDataStorage.getFocusSchedule()
        val calNow = Calendar.getInstance()
        val minuteOfDay = calNow.get(Calendar.HOUR_OF_DAY) * 60 + calNow.get(Calendar.MINUTE)
        val isFocusScheduleActive = FocusPolicyEvaluator.isWithinFocusWindow(schedule, minuteOfDay)

        val realRemainingSeconds = evaluation.remainingSeconds
        val effectiveRemainingSeconds = if (isLoggedOut || simulatedLimitReached) 0L else realRemainingSeconds
        val effectiveUsedSeconds = if (isLoggedOut || simulatedLimitReached) (limitMinutes * 60L) else totalUsedSeconds

        val isExhausted = isLoggedOut || simulatedLimitReached || (effectiveRemainingSeconds <= 0L)
        val isLimitReached = isExhausted || isFrozenByAdmin || isFocusScheduleActive

        val blockReason = when {
            isLoggedOut -> "Signed out of Limit Crosses"
            isFrozenByAdmin -> freezeState?.reason?.ifBlank { null } ?: "Frozen by Administrator"
            isFocusScheduleActive -> "${schedule.label} (${FocusPolicyEvaluator.formatMinuteOfDay(schedule.startMinuteOfDay)}–${FocusPolicyEvaluator.formatMinuteOfDay(schedule.endMinuteOfDay)})"
            isExhausted -> "Combined daily allowance reached"
            else -> null
        }

        val effectiveLimitMinutes = evaluation.effectiveLimitMinutes
        val resetTimeEpochMs = usageStatsHelper.getNextMidnightEpochMs()
        val hasPermission = usageStatsHelper.hasUsagePermission()

        // Save Today's real snapshot and compute streak from real 7-day history
        val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayKey = dateKeyFormat.format(calNow.time)
        val todayUsedMin = (totalUsedSeconds / 60L).toInt()
        localDataStorage.saveDailyUsageSnapshot(todayKey, todayUsedMin, effectiveLimitMinutes)

        if (!hasBackfilledHistory && hasPermission) {
            backfillPastDays(effectiveLimitMinutes, activePackages)
            hasBackfilledHistory = true
        }

        val snapshots = localDataStorage.getAllDailyUsageSnapshots()
        val withinCapSeries = mutableListOf<Boolean>()
        for (i in 0 until 7) {
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -i) }
            val k = dateKeyFormat.format(c.time)
            val snap = snapshots[k]
            if (snap != null) {
                withinCapSeries.add(snap.first < snap.second)
            } else if (i == 0) {
                withinCapSeries.add(!isExhausted)
            }
        }
        val streakDays = FocusPolicyEvaluator.calculateStreakDays(withinCapSeries)

        if (!isLimitReached) {
            try {
                AppBlockerOverlayManager.hideOverlay()
            } catch (_: Exception) {}
        }

        val report = CombinedUsageReport(
            dailyLimitMinutes = effectiveLimitMinutes,
            totalUsedSeconds = effectiveUsedSeconds,
            remainingSeconds = effectiveRemainingSeconds,
            isLimitReached = isLimitReached,
            resetTimeEpochMs = resetTimeEpochMs,
            apps = appUsages,
            trackingActive = hasPermission,
            lastPolledEpochMs = System.currentTimeMillis(),
            streakDays = streakDays,
            isFrozenByAdmin = isFrozenByAdmin,
            isFocusScheduleActive = isFocusScheduleActive,
            blockReason = blockReason
        )

        usageFlow.value = report
        return report
    }

    private fun backfillPastDays(
        fallbackLimitMinutes: Int,
        activePackages: Map<String, Pair<String, String>>
    ) {
        val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val existing = localDataStorage.getAllDailyUsageSnapshots()
        for (daysAgo in 1 until 7) {
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val k = dateKeyFormat.format(c.time)
            if (!existing.containsKey(k)) {
                val sec = try {
                    usageStatsHelper.queryHistoricalDayTotalSeconds(daysAgo, activePackages)
                } catch (_: Exception) {
                    0L
                }
                val mins = (sec / 60L).toInt()
                localDataStorage.saveDailyUsageSnapshot(k, mins, fallbackLimitMinutes)
            }
        }
    }

    override suspend fun isTrackingActive(): Boolean {
        return usageStatsHelper.hasUsagePermission()
    }

    override suspend fun getResetTimeMillis(): Long {
        return usageStatsHelper.getNextMidnightEpochMs()
    }

    override fun getDailyHistory(): List<DailyHistoryItem> {
        val currentUserId = localDataStorage.getCurrentUserId() ?: "guest"
        val limitConfig = localDataStorage.getLimitConfig(currentUserId)
        val limitMinutes = limitConfig?.dailyLimitMinutes ?: 30
        val activePackages = activePackagesMap()

        if (usageStatsHelper.hasUsagePermission()) {
            backfillPastDays(limitMinutes, activePackages)
        }

        val snapshots = localDataStorage.getAllDailyUsageSnapshots()
        val displayFormat = SimpleDateFormat("EEE, MMM dd", Locale.getDefault())
        val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val list = mutableListOf<DailyHistoryItem>()

        for (i in 0 until 7) {
            val dateStr = if (i == 0) "Today" else displayFormat.format(cal.time)
            val dateKey = keyFormat.format(cal.time)
            val snap = snapshots[dateKey]
            val usedMin = if (i == 0) {
                (usageFlow.value.totalUsedSeconds / 60L).toInt()
            } else {
                snap?.first ?: 0
            }
            val dayLimit = snap?.second ?: limitMinutes
            list.add(
                DailyHistoryItem(
                    dateString = dateStr,
                    usedMinutes = usedMin,
                    limitMinutes = dayLimit,
                    reachedCap = usedMin >= dayLimit
                )
            )
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return list
    }

    private fun createEmptyReport(): CombinedUsageReport {
        return CombinedUsageReport(
            dailyLimitMinutes = 30,
            totalUsedSeconds = 0L,
            remainingSeconds = 30 * 60L,
            isLimitReached = false,
            resetTimeEpochMs = usageStatsHelper.getNextMidnightEpochMs(),
            apps = MonitoredAppCatalog.CORE_APPS.map { app ->
                AppUsageInfo(
                    packageName = app.packageName,
                    displayName = app.displayName,
                    usageSeconds = 0L,
                    lastTimeUsedEpochMs = 0L,
                    targetDomain = app.targetDomain
                )
            },
            trackingActive = false,
            lastPolledEpochMs = System.currentTimeMillis()
        )
    }
}

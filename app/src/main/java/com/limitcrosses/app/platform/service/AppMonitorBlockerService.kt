package com.limitcrosses.app.platform.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.limitcrosses.app.MainActivity
import com.limitcrosses.app.core.model.MonitoredAppCatalog
import com.limitcrosses.app.core.model.UserRole
import com.limitcrosses.app.data.local.LocalDataStorage
import com.limitcrosses.app.data.remote.BackendClient
import com.limitcrosses.app.domain.repository.UsageRepository
import com.limitcrosses.app.platform.receiver.LimitCrossesDeviceAdminReceiver
import com.limitcrosses.app.platform.usage.UsageStatsHelper
import com.limitcrosses.app.platform.widget.LimitCrossesWidgetProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.android.ext.android.inject

/**
 * Background Foreground Service that continuously tracks monitored foreground apps
 * (Core FB/IG/Snap + any user-opted-in extra apps), shows live remaining countdowns &
 * low-time warning alerts (10m, 5m, 1m), syncs remote Admin freeze/extension policies,
 * and updates Android Home Screen Widgets.
 */
class AppMonitorBlockerService : Service() {

    companion object {
        const val ACTION_START = "com.limitcrosses.app.ACTION_START_MONITOR"
        const val ACTION_STOP = "com.limitcrosses.app.ACTION_STOP_MONITOR"
        const val ACTION_LIMIT_REACHED = "com.limitcrosses.app.ACTION_LIMIT_REACHED"

        private const val CHANNEL_ID = "limit_crosses_guard_channel"
        private const val ALERT_CHANNEL_ID = "limit_crosses_alert_channel"
        private const val FOREGROUND_NOTIFICATION_ID = 9001
        private const val ALERT_NOTIFICATION_ID = 9002
        private const val WARN_NOTIFICATION_ID = 9003

        fun start(context: Context) {
            val intent = Intent(context, AppMonitorBlockerService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, AppMonitorBlockerService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }

    private val usageStatsHelper: UsageStatsHelper by inject()
    private val usageRepository: UsageRepository by inject()
    private val backendClient: BackendClient by inject()
    private val localDataStorage: LocalDataStorage by inject()

    private val serviceScope = CoroutineScope(Dispatchers.Default)
    private var monitorJob: Job? = null
    private var lastInterceptionEpochMs = 0L
    private var lastSyncPollEpochMs = 0L
    private var lastFullUsageRefreshMs = 0L
    private var lastBackgroundTelemetryPushEpochMs = 0L
    private var lastNotificationRefreshMs = 0L
    private var lastWidgetRefreshMs = 0L
    private var lastNotificationText: String = ""
    private var lastWidgetSignature: String = ""
    private var wasRestrictedApp = false
    private var lastDayOfYear = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
    private val warnedThresholdsToday = mutableSetOf<Int>()

    @Volatile
    private var screenWakeSignal: CompletableDeferred<Unit>? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    screenWakeSignal?.complete(Unit)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(screenReceiver, filter)
            }
        } catch (_: Exception) {}
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(FOREGROUND_NOTIFICATION_ID, buildForegroundNotification("Monitoring active apps..."))
        startMonitoringLoop()

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startMonitoringLoop() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            while (isActive) {
                var nextDelayMs = 3_500L
                try {
                    val isScreenInteractive = powerManager?.isInteractive ?: true
                    if (!isScreenInteractive) {
                        // Device screen is OFF: zero UsageStatsManager, notification, widget, or network wakeups
                        wasRestrictedApp = false
                        val signal = CompletableDeferred<Unit>()
                        screenWakeSignal = signal
                        withTimeoutOrNull(30_000L) { signal.await() }
                        screenWakeSignal = null
                        continue
                    }

                    val now = System.currentTimeMillis()
                    val currentDay = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
                    if (currentDay != lastDayOfYear) {
                        lastDayOfYear = currentDay
                        warnedThresholdsToday.clear()
                        lastFullUsageRefreshMs = 0L
                        try {
                            AppBlockerOverlayManager.hideOverlay()
                            usageRepository.refreshUsage()
                            LimitCrossesWidgetProvider.requestWidgetUpdate(applicationContext)
                            val currentUid = localDataStorage.getCurrentUserId()
                            if (currentUid != null) {
                                val user = localDataStorage.getUserById(currentUid)
                                if (user != null && user.role != UserRole.ADMIN && !user.registeredViaInviteCode.isNullOrBlank()) {
                                    backendClient.publishUsageTelemetry(currentUid)
                                }
                            }
                        } catch (_: Exception) {}
                    }

                    val activePackages = MonitoredAppCatalog.buildActivePackageMap(
                        localDataStorage.getOptedInOptionalPackages()
                    )
                    val foregroundPkg = usageStatsHelper.getForegroundPackage()
                    val isRestrictedApp = foregroundPkg != null && activePackages.containsKey(foregroundPkg)

                    // Sync Admin Freeze / Extensions FIRST (5s inside monitored apps, 60s when idle)
                    val syncInterval = if (isRestrictedApp) 5_000L else 60_000L
                    var syncedUpdates = 0
                    if (now - lastSyncPollEpochMs >= syncInterval) {
                        lastSyncPollEpochMs = now
                        val currentUid = localDataStorage.getCurrentUserId()
                        if (currentUid != null) {
                            val user = localDataStorage.getUserById(currentUid)
                            if (user != null && user.role != UserRole.ADMIN && !user.registeredViaInviteCode.isNullOrBlank()) {
                                try {
                                    syncedUpdates = backendClient.syncUserUpdates(currentUid).getOrDefault(0)
                                } catch (_: Exception) {}
                            }
                        }
                    }

                    // Only scan full 24h UsageStatsManager when active, transitioning out, synced updates, or every 30s idle
                    val shouldRefreshReport = isRestrictedApp ||
                        wasRestrictedApp ||
                        syncedUpdates > 0 ||
                        lastFullUsageRefreshMs == 0L ||
                        (now - lastFullUsageRefreshMs >= 30_000L)

                    val report = if (shouldRefreshReport) {
                        lastFullUsageRefreshMs = now
                        usageRepository.refreshUsage()
                    } else {
                        null
                    }

                    wasRestrictedApp = isRestrictedApp

                    if (isRestrictedApp && report != null) {
                        val appMeta = activePackages[foregroundPkg]
                        val appName = appMeta?.first ?: foregroundPkg!!

                        // 1. Check 10m, 5m, 1m low-time warning alerts before exhaustion
                        if (!report.isLimitReached && report.remainingSeconds > 0L) {
                            val remMin = ((report.remainingSeconds + 59L) / 60L).toInt()
                            for (threshold in listOf(10, 5, 1)) {
                                if (remMin <= threshold && warnedThresholdsToday.add(threshold)) {
                                    postLowTimeWarningAlert(threshold, appName)
                                }
                            }
                        }

                        // 2. Hard interception if limit exhausted, frozen by Admin, Focus Lock, or app sub-cap breached
                        val isSubCapBreached = !report.isSosPassActive && report.breachedSubCapPackages.contains(foregroundPkg)
                        if (report.isLimitReached || isSubCapBreached) {
                            val reason = if (report.isLimitReached) {
                                report.blockReason
                            } else {
                                "$appName daily sub-cap reached"
                            }
                            val blockNow = System.currentTimeMillis()
                            if (blockNow - lastInterceptionEpochMs > 2500L) {
                                lastInterceptionEpochMs = blockNow
                                interceptSocialApp(foregroundPkg!!, appName, reason)
                            }
                        }
                    }

                    // Update foreground notification ONLY when visible text changes (avoid redundant binder IPC)
                    val notifInterval = if (isRestrictedApp) 5_000L else 30_000L
                    if (report != null && (now - lastNotificationRefreshMs >= notifInterval)) {
                        lastNotificationRefreshMs = now
                        val remMinRounded = ((report.remainingSeconds + 59L) / 60L).toInt()
                        val statusText = when {
                            report.isFrozenByAdmin -> "FROZEN by Administrator • Monitored apps locked"
                            report.isFocusScheduleActive -> "FOCUS LOCK active • Scheduled quiet hours"
                            report.isLimitReached -> "0m left today • Resets at 12:00 AM"
                            isRestrictedApp -> {
                                val m = report.remainingSeconds / 60L
                                val s = report.remainingSeconds % 60L
                                "${m}m ${s}s remaining • ${activePackages.size} apps guarded • ${report.streakDays}d streak"
                            }
                            else -> "${remMinRounded}m remaining today • ${activePackages.size} apps guarded • ${report.streakDays}d streak"
                        }
                        if (statusText != lastNotificationText) {
                            lastNotificationText = statusText
                            updateForegroundNotification(statusText)
                        }

                        val widgetSig = "${report.isFrozenByAdmin}:${report.isFocusScheduleActive}:$remMinRounded:${report.dailyLimitMinutes}:${report.streakDays}"
                        if (widgetSig != lastWidgetSignature || (now - lastWidgetRefreshMs >= 60_000L)) {
                            lastWidgetSignature = widgetSig
                            lastWidgetRefreshMs = now
                            LimitCrossesWidgetProvider.requestWidgetUpdate(applicationContext)
                        }
                    }

                    // Throttled Telemetry Heartbeat (60s when in social app, 180s normal) to save battery & relay quota
                    val pushInterval = if (isRestrictedApp) 60_000L else 180_000L
                    if (now - lastBackgroundTelemetryPushEpochMs >= pushInterval) {
                        lastBackgroundTelemetryPushEpochMs = now
                        val currentUid = localDataStorage.getCurrentUserId()
                        if (currentUid != null) {
                            val user = localDataStorage.getUserById(currentUid)
                            if (user != null && user.role != UserRole.ADMIN && !user.registeredViaInviteCode.isNullOrBlank()) {
                                try {
                                    backendClient.publishUsageTelemetry(currentUid)
                                } catch (_: Exception) {}
                            }
                        }
                    }

                    nextDelayMs = if (isRestrictedApp) 2_000L else 3_500L
                } catch (_: Exception) {}

                delay(nextDelayMs)
            }
        }
    }

    private fun interceptSocialApp(packageName: String, appName: String, blockReason: String?) {
        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(homeIntent)
        } catch (_: Exception) {}

        AppBlockerOverlayManager.showOverlay(applicationContext, packageName, appName, blockReason)

        try {
            val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
                action = ACTION_LIMIT_REACHED
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("blocked_pkg", packageName)
                putExtra("blocked_name", appName)
            }
            startActivity(launchIntent)
        } catch (_: Exception) {}

        postLimitReachedAlert(appName, blockReason)

        try {
            val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            val adminComponent = ComponentName(this, LimitCrossesDeviceAdminReceiver::class.java)
            if (dpm != null && dpm.isDeviceOwnerApp(this.packageName)) {
                dpm.setPackagesSuspended(adminComponent, arrayOf(packageName), true)
            }
        } catch (_: Exception) {}
    }

    private fun buildForegroundNotification(contentText: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("Limit Crosses Active")
            .setContentText(contentText)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .build()
    }

    private fun updateForegroundNotification(contentText: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(FOREGROUND_NOTIFICATION_ID, buildForegroundNotification(contentText))
    }

    private fun postLowTimeWarningAlert(minutesLeft: Int, appName: String) {
        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            2,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("$minutesLeft min remaining in $appName")
            .setContentText("Your combined Limit Crosses allowance will lock in $minutesLeft minute(s).")
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(WARN_NOTIFICATION_ID, notification)
    }

    private fun postLimitReachedAlert(appName: String, blockReason: String?) {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_LIMIT_REACHED
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            1,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Limit Crosses: $appName Blocked")
            .setContentText(blockReason ?: "Your daily allowance is exhausted. Tap to solve puzzles & request extra time.")
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.notify(ALERT_NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val guardChannel = NotificationChannel(
                CHANNEL_ID,
                "Protection Status",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows real-time remaining daily screen time countdown."
            }

            val alertChannel = NotificationChannel(
                ALERT_CHANNEL_ID,
                "Limit & Countdown Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies at 10m/5m/1m remaining and when restricted apps are blocked."
            }

            notificationManager.createNotificationChannel(guardChannel)
            notificationManager.createNotificationChannel(alertChannel)
        }
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: Exception) {}
        super.onDestroy()
    }
}

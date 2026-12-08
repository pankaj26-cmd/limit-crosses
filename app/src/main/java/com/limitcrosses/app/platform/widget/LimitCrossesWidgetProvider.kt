package com.limitcrosses.app.platform.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.limitcrosses.app.MainActivity
import com.limitcrosses.app.R
import com.limitcrosses.app.core.model.AllowanceCalculator
import com.limitcrosses.app.core.model.ExtensionStatus
import com.limitcrosses.app.core.model.FocusPolicyEvaluator
import com.limitcrosses.app.core.model.MonitoredAppCatalog
import com.limitcrosses.app.data.local.LocalDataStorage
import com.limitcrosses.app.platform.usage.UsageStatsHelper
import com.limitcrosses.app.ui.theme.AppUiStyle
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class LimitCrossesWidgetProvider : AppWidgetProvider(), KoinComponent {

    private val localDataStorage: LocalDataStorage by inject()
    private val usageStatsHelper: UsageStatsHelper by inject()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, LimitCrossesWidgetProvider::class.java))
            onUpdate(context, mgr, ids)
        }
    }

    private fun updateSingleWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_limit_crosses)

        val currentUserId = localDataStorage.getCurrentUserId() ?: "guest"
        val baseLimit = localDataStorage.getLimitConfig(currentUserId)?.dailyLimitMinutes ?: 30
        val activeMap = MonitoredAppCatalog.buildActivePackageMap(localDataStorage.getOptedInOptionalPackages())
        val usages = try {
            usageStatsHelper.queryMonitoredAppUsage(activeMap)
        } catch (_: Exception) {
            emptyList()
        }
        val totalUsedSec = usages.sumOf { it.usageSeconds }
        val todayMidnight = usageStatsHelper.getTodayMidnightEpochMs()
        val now = System.currentTimeMillis()
        val activeExts = localDataStorage.getAllExtensionRequests().filter {
            it.userId == currentUserId &&
            (it.status == ExtensionStatus.APPROVED || it.status == ExtensionStatus.MODIFIED) &&
            (it.expiresAtEpochMs == null || it.expiresAtEpochMs > now) &&
            ((it.respondedAtEpochMs ?: 0L) >= todayMidnight || it.requestedAtEpochMs >= todayMidnight)
        }
        val eval = AllowanceCalculator.evaluateDailyAllowance(baseLimit, totalUsedSec, activeExts)
        val remMin = if (eval.remainingSeconds > 0L) ((eval.remainingSeconds + 59L) / 60L).toInt() else 0
        val usedMin = (totalUsedSec / 60L).toInt()

        val freeze = localDataStorage.getUserFreezeState(currentUserId)?.isFrozen == true
        val schedule = localDataStorage.getFocusSchedule()
        val cal = Calendar.getInstance()
        val minOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val inFocus = FocusPolicyEvaluator.isWithinFocusWindow(schedule, minOfDay)

        val snapshots = localDataStorage.getAllDailyUsageSnapshots()
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val series = (0 until 7).mapNotNull { i ->
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -i) }
            snapshots[df.format(c.time)]?.let { it.first < it.second }
        }
        val streak = FocusPolicyEvaluator.calculateStreakDays(series)

        val uiStyle = AppUiStyle.fromId(localDataStorage.getAppUiStyle())
        val bgHex = when (uiStyle) {
            AppUiStyle.NOTHING_OS -> "#FF000000"
            AppUiStyle.SWISS -> "#FF141414"
            AppUiStyle.ZEN -> "#FF13221C"
            AppUiStyle.COCKPIT -> "#FF061022"
            AppUiStyle.SPATIAL -> "#FF181B30"
            AppUiStyle.BENTO -> "#FF0E1320"
            AppUiStyle.RETRO_PIXEL -> "#FF0F0F1B"
            AppUiStyle.E_INK_PAPER -> "#FFF4F1EA"
            AppUiStyle.NEUMORPHIC -> "#FF1C1E2B"
            AppUiStyle.AURORA_WAVE -> "#FF050D14"
            AppUiStyle.KAIJU_CLASH -> "#FF070B12"
        }
        val accentHex = when (uiStyle) {
            AppUiStyle.NOTHING_OS -> "#FFD71921"
            AppUiStyle.SWISS -> "#FFFF4D00"
            AppUiStyle.ZEN -> "#FF10B981"
            AppUiStyle.COCKPIT -> "#FF06B6D4"
            AppUiStyle.SPATIAL -> "#FFA855F7"
            AppUiStyle.BENTO -> "#FF6366F1"
            AppUiStyle.RETRO_PIXEL -> "#FF39FF14"
            AppUiStyle.E_INK_PAPER -> "#FFB8502B"
            AppUiStyle.NEUMORPHIC -> "#FF7B93FF"
            AppUiStyle.AURORA_WAVE -> "#FF00E5B0"
            AppUiStyle.KAIJU_CLASH -> "#FF00E5FF"
        }

        views.setInt(R.id.widget_root, "setBackgroundColor", Color.parseColor(bgHex))
        views.setTextColor(R.id.widget_style_badge, Color.parseColor(accentHex))
        views.setTextViewText(R.id.widget_style_badge, uiStyle.badge.uppercase())

        val statusTitle = when {
            freeze -> "FROZEN"
            inFocus -> "FOCUS LOCK"
            remMin <= 0 -> "0m LEFT"
            else -> "${remMin}m LEFT"
        }
        views.setTextViewText(R.id.widget_remaining, statusTitle)
        views.setTextColor(
            R.id.widget_remaining,
            Color.parseColor(if (freeze || inFocus || remMin <= 5) "#FFFF5252" else "#FFFFFFFF")
        )
        views.setTextViewText(
            R.id.widget_details,
            "Used ${usedMin}/${eval.effectiveLimitMinutes}m • Streak ${streak}d"
        )

        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        views.setOnClickPendingIntent(R.id.widget_root, openIntent)

        val refreshIntent = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, LimitCrossesWidgetProvider::class.java).apply { action = ACTION_REFRESH_WIDGET },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.limitcrosses.app.ACTION_REFRESH_WIDGET"

        fun requestWidgetUpdate(context: Context) {
            try {
                val intent = Intent(context, LimitCrossesWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_WIDGET
                }
                context.sendBroadcast(intent)
            } catch (_: Exception) {}
        }
    }
}

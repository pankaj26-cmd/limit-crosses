package com.limitcrosses.app.core.model

import java.util.Calendar
import java.util.Locale

data class FocusScheduleConfig(
    val enabled: Boolean = false,
    val startMinuteOfDay: Int = 22 * 60 + 30, // 10:30 PM
    val endMinuteOfDay: Int = 6 * 60 + 30,    // 6:30 AM
    val label: String = "Bedtime Focus Lock"
)

data class RemoteFreezeState(
    val userId: String,
    val isFrozen: Boolean,
    val reason: String? = null,
    val updatedAtEpochMs: Long = 0L,
    val userEmail: String? = null
)

data class SosPassState(
    val activatedAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val reason: String = ""
)

data class SubCapAndFlexConfig(
    val perAppMaxMinutes: Map<String, Int> = emptyMap(),
    val weekendFlexEnabled: Boolean = false,
    val weekendBonusMinutes: Int = 15
)

data class WeeklyHabitScorecard(
    val totalMinutesUsedWeek: Int = 0,
    val hoursReclaimed: Float = 0f,
    val milestoneBadge: String = "Day 1 Starter",
    val peakRiskHourLabel: String = "9 PM – 11 PM",
    val topAppName: String = "None",
    val topAppPercent: Int = 0,
    val hourlyBuckets: List<Int> = List(24) { 0 }
)

object FocusPolicyEvaluator {

    const val SOS_DURATION_MS = 5 * 60 * 1000L
    const val SOS_COOLDOWN_MS = 7L * 24L * 60L * 60L * 1000L

    fun isSosPassActive(state: SosPassState?, nowMs: Long): Boolean {
        if (state == null) return false
        return nowMs in state.activatedAtEpochMs until state.expiresAtEpochMs
    }

    fun canActivateSosPass(state: SosPassState?, nowMs: Long, isFrozenByAdmin: Boolean): Boolean {
        if (isFrozenByAdmin) return false
        if (state == null || state.activatedAtEpochMs <= 0L) return true
        return (nowMs - state.activatedAtEpochMs) >= SOS_COOLDOWN_MS
    }

    fun nextSosAvailableInDays(state: SosPassState?, nowMs: Long): Int {
        if (state == null || state.activatedAtEpochMs <= 0L) return 0
        val remainingMs = (state.activatedAtEpochMs + SOS_COOLDOWN_MS) - nowMs
        if (remainingMs <= 0L) return 0
        return ((remainingMs + 86_399_999L) / 86_400_000L).toInt()
    }

    fun isWeekend(dayOfWeek: Int): Boolean {
        return dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY
    }

    fun effectiveWeekendBonusMinutes(config: SubCapAndFlexConfig, dayOfWeek: Int): Int {
        return if (config.weekendFlexEnabled && isWeekend(dayOfWeek)) {
            config.weekendBonusMinutes.coerceIn(0, 60)
        } else 0
    }

    fun evaluateBreachedSubCaps(
        appUsages: List<AppUsageInfo>,
        config: SubCapAndFlexConfig
    ): Set<String> {
        if (config.perAppMaxMinutes.isEmpty()) return emptySet()
        return appUsages.mapNotNull { app ->
            val maxMin = config.perAppMaxMinutes[app.packageName] ?: return@mapNotNull null
            if (maxMin > 0 && app.usageSeconds >= maxMin * 60L) app.packageName else null
        }.toSet()
    }

    fun buildWeeklyHabitScorecard(
        historyUsedAndLimitMin: List<Pair<Int, Int>>,
        apps: List<AppUsageInfo>,
        streakDays: Int,
        hourlyMinutes: List<Int> = List(24) { 0 }
    ): WeeklyHabitScorecard {
        val totalUsed = historyUsedAndLimitMin.sumOf { it.first }
        // Compare against typical 120m/day baseline to estimate weekly reclaimed time
        val baselinePerDay = 120
        val savedMinutes = historyUsedAndLimitMin.sumOf { (used, _) ->
            (baselinePerDay - used).coerceAtLeast(0)
        }
        val hoursReclaimed = ((savedMinutes / 60f) * 10f).toInt() / 10f

        val milestone = when {
            streakDays >= 14 -> "14-Day Focus Monk"
            streakDays >= 7 -> "7-Day Spartan"
            streakDays >= 3 -> "3-Day Apprentice"
            streakDays >= 1 -> "Day 1 Defender"
            else -> "Day 1 Starter"
        }

        val totalTodaySec = apps.sumOf { it.usageSeconds }
        val topApp = apps.maxByOrNull { it.usageSeconds }
        val topName = if (topApp != null && topApp.usageSeconds > 0L) topApp.displayName else "None"
        val topPct = if (totalTodaySec > 0L && topApp != null) {
            ((topApp.usageSeconds * 100L) / totalTodaySec).toInt().coerceIn(0, 100)
        } else 0

        val normalizedHours = List(24) { h -> hourlyMinutes.getOrElse(h) { 0 }.coerceAtLeast(0) }
        val peakHour = normalizedHours.indices.maxByOrNull { normalizedHours[it] } ?: 21
        val peakMax = normalizedHours.maxOrNull() ?: 0
        val peakLabel = if (peakMax <= 0) {
            "No Peak Yet"
        } else {
            val nextH = (peakHour + 1) % 24
            "${formatHourCompact(peakHour)} – ${formatHourCompact(nextH)}"
        }

        val intensity = normalizedHours.map { mins ->
            when {
                mins <= 0 -> 0
                mins < 5 -> 1
                mins < 15 -> 2
                else -> 3
            }
        }

        return WeeklyHabitScorecard(
            totalMinutesUsedWeek = totalUsed,
            hoursReclaimed = hoursReclaimed,
            milestoneBadge = milestone,
            peakRiskHourLabel = peakLabel,
            topAppName = topName,
            topAppPercent = topPct,
            hourlyBuckets = intensity
        )
    }

    private fun formatHourCompact(hour24: Int): String {
        val h = ((hour24 % 24) + 24) % 24
        val amPm = if (h >= 12) "PM" else "AM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return "$h12 $amPm"
    }

    /**
     * Evaluates whether [minuteOfDay] (0..1439) falls inside the configured Focus/Bedtime window.
     * Supports both same-day windows (e.g., 14:00..17:00) and overnight windows (e.g., 22:30..06:30).
     */
    fun isWithinFocusWindow(schedule: FocusScheduleConfig, minuteOfDay: Int): Boolean {
        if (!schedule.enabled) return false
        val m = minuteOfDay.coerceIn(0, 1439)
        val start = schedule.startMinuteOfDay.coerceIn(0, 1439)
        val end = schedule.endMinuteOfDay.coerceIn(0, 1439)
        if (start == end) return true
        return if (start < end) {
            m in start until end
        } else {
            // Overnight span (e.g. 22:30 -> 06:30)
            m >= start || m < end
        }
    }

    /**
     * Computes consecutive disciplined days (where daily limit was NOT exceeded).
     * Expects chronological newest-first list: [todayWithinCap, yesterdayWithinCap, dayBeforeWithinCap, ...].
     * Today is counted if within cap; if any past day breached the cap, streak stops there.
     */
    fun calculateStreakDays(withinCapNewestFirst: List<Boolean>): Int {
        var streak = 0
        for ((idx, withinCap) in withinCapNewestFirst.withIndex()) {
            if (withinCap) {
                streak++
            } else {
                // If today already exceeded cap, past completed streak still counts from yesterday unless yesterday also breached
                if (idx == 0) continue else break
            }
        }
        return streak
    }

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val m = minuteOfDay.coerceIn(0, 1439)
        val hour24 = m / 60
        val min = m % 60
        val amPm = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, min, amPm)
    }
}

package com.limitcrosses.app.core.model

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

object FocusPolicyEvaluator {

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

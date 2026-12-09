package com.limitcrosses.app

import com.limitcrosses.app.core.model.AppUsageInfo
import com.limitcrosses.app.core.model.FocusPolicyEvaluator
import com.limitcrosses.app.core.model.SosPassState
import com.limitcrosses.app.core.model.SubCapAndFlexConfig
import com.limitcrosses.app.core.security.SecurityManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class V23FeaturesTest {

    @Test
    fun `sos pass allows weekly 5-min unlock unless cooldown active or frozen by admin`() {
        val now = 1_800_000_000_000L
        assertTrue(FocusPolicyEvaluator.canActivateSosPass(null, now, isFrozenByAdmin = false))
        assertFalse(FocusPolicyEvaluator.canActivateSosPass(null, now, isFrozenByAdmin = true))

        val fresh = SosPassState(
            activatedAtEpochMs = now,
            expiresAtEpochMs = now + FocusPolicyEvaluator.SOS_DURATION_MS,
            reason = "Urgent family call"
        )
        assertTrue(FocusPolicyEvaluator.isSosPassActive(fresh, now + 60_000L))
        assertFalse(FocusPolicyEvaluator.isSosPassActive(fresh, now + FocusPolicyEvaluator.SOS_DURATION_MS + 1L))
        assertFalse(FocusPolicyEvaluator.canActivateSosPass(fresh, now + 24 * 60 * 60 * 1000L, isFrozenByAdmin = false))
        assertEquals(6, FocusPolicyEvaluator.nextSosAvailableInDays(fresh, now + 24 * 60 * 60 * 1000L))
        assertTrue(FocusPolicyEvaluator.canActivateSosPass(fresh, now + FocusPolicyEvaluator.SOS_COOLDOWN_MS, isFrozenByAdmin = false))
    }

    @Test
    fun `weekly habit scorecard computes reclaimed hours, milestone badge, top app, and peak hour`() {
        val history = listOf(
            30 to 45,
            20 to 45,
            40 to 45,
            15 to 45,
            30 to 45,
            25 to 45,
            20 to 45
        ) // 7 days total 180m used -> vs 840m baseline = 660m saved = 11.0h
        val apps = listOf(
            AppUsageInfo("com.facebook.katana", "Facebook", 180L, 0L, "facebook.com"),
            AppUsageInfo("com.instagram.android", "Instagram", 900L, 0L, "instagram.com"),
            AppUsageInfo("com.snapchat.android", "Snapchat", 120L, 0L, "snapchat.com")
        )
        val hours = MutableList(24) { 0 }
        hours[21] = 18 // 9 PM peak

        val scorecard = FocusPolicyEvaluator.buildWeeklyHabitScorecard(
            historyUsedAndLimitMin = history,
            apps = apps,
            streakDays = 7,
            hourlyMinutes = hours
        )
        assertEquals(180, scorecard.totalMinutesUsedWeek)
        assertEquals(11.0f, scorecard.hoursReclaimed, 0.01f)
        assertEquals("7-Day Spartan", scorecard.milestoneBadge)
        assertEquals("Instagram", scorecard.topAppName)
        assertEquals(75, scorecard.topAppPercent)
        assertEquals("9 PM – 10 PM", scorecard.peakRiskHourLabel)
        assertEquals(3, scorecard.hourlyBuckets[21])
    }

    @Test
    fun `per-app sub-caps detect single-app breach and weekend flex applies only sat-sun`() {
        val config = SubCapAndFlexConfig(
            perAppMaxMinutes = mapOf(
                "com.instagram.android" to 15,
                "com.google.android.youtube" to 20
            ),
            weekendFlexEnabled = true,
            weekendBonusMinutes = 15
        )
        val usages = listOf(
            AppUsageInfo("com.facebook.katana", "Facebook", 300L, 0L, "facebook.com"),
            AppUsageInfo("com.instagram.android", "Instagram", 950L, 0L, "instagram.com"), // >= 15m
            AppUsageInfo("com.google.android.youtube", "YouTube", 600L, 0L, "youtube.com") // < 20m
        )
        val breached = FocusPolicyEvaluator.evaluateBreachedSubCaps(usages, config)
        assertEquals(setOf("com.instagram.android"), breached)

        assertEquals(15, FocusPolicyEvaluator.effectiveWeekendBonusMinutes(config, Calendar.SATURDAY))
        assertEquals(15, FocusPolicyEvaluator.effectiveWeekendBonusMinutes(config, Calendar.SUNDAY))
        assertEquals(0, FocusPolicyEvaluator.effectiveWeekendBonusMinutes(config, Calendar.WEDNESDAY))
        assertEquals(0, FocusPolicyEvaluator.effectiveWeekendBonusMinutes(config.copy(weekendFlexEnabled = false), Calendar.SATURDAY))
    }

    @Test
    fun `pin salted hash verifies matching pin and rejects invalid pin`() {
        val hash = SecurityManager.hashPassword("PIN_SALT_V1_2580")
        assertTrue(SecurityManager.verifyPassword("PIN_SALT_V1_2580", hash))
        assertFalse(SecurityManager.verifyPassword("PIN_SALT_V1_1234", hash))
    }
}

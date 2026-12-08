package com.limitcrosses.app

import com.limitcrosses.app.core.model.AllowanceCalculator
import com.limitcrosses.app.core.model.ExtensionRequest
import com.limitcrosses.app.core.model.ExtensionStatus
import com.limitcrosses.app.ui.theme.AppUiStyle
import org.junit.Assert.*
import org.junit.Test

class AllowanceCalculatorTest {

    @Test
    fun testTwoHourAdminExtensionAfterBaseExhaustion() {
        val ext = ExtensionRequest(
            id = "adm-ext-1",
            userId = "u1",
            userName = "Mohit",
            requestedMinutes = 120,
            reason = "Weekend 2-hour allowance",
            status = ExtensionStatus.APPROVED,
            grantedMinutes = 120, // 2 hours
            requestedAtEpochMs = 1000L,
            respondedAtEpochMs = 1000L,
            baselineUsageSecondsAtApproval = 45 * 60L
        )

        val atGrant = AllowanceCalculator.evaluateDailyAllowance(
            baseLimitMinutes = 45,
            totalUsedSeconds = 45 * 60L,
            activeExtensions = listOf(ext)
        )
        assertEquals(165, atGrant.effectiveLimitMinutes)
        assertEquals(120 * 60L, atGrant.remainingSeconds)
        assertEquals(120, atGrant.remainingBonusMinutes)

        // After 1 hour 59 minutes of usage inside the 2-hour extension
        val almostDone = AllowanceCalculator.evaluateDailyAllowance(
            baseLimitMinutes = 45,
            totalUsedSeconds = (45 + 119) * 60L,
            activeExtensions = listOf(ext)
        )
        assertEquals(60L, almostDone.remainingSeconds)
        assertEquals(1, almostDone.remainingBonusMinutes)

        // At full 2 hours used
        val exhausted = AllowanceCalculator.evaluateDailyAllowance(
            baseLimitMinutes = 45,
            totalUsedSeconds = 165 * 60L,
            activeExtensions = listOf(ext)
        )
        assertEquals(0L, exhausted.remainingSeconds)
        assertEquals(0, exhausted.remainingBonusMinutes)
    }

    @Test
    fun testContinuousCountdownWhenExtensionGrantedBeforeBaseCap() {
        val ext = ExtensionRequest(
            id = "adm-ext-2",
            userId = "u1",
            userName = "Mohit",
            requestedMinutes = 120,
            reason = "Pre-approved 2 hours",
            status = ExtensionStatus.APPROVED,
            grantedMinutes = 120,
            requestedAtEpochMs = 1000L,
            respondedAtEpochMs = 1000L,
            baselineUsageSecondsAtApproval = 20 * 60L // Granted at 20m (<45m)
        )

        val justBeforeBase = AllowanceCalculator.evaluateDailyAllowance(
            baseLimitMinutes = 45,
            totalUsedSeconds = 44 * 60L + 59L,
            activeExtensions = listOf(ext)
        )
        val exactlyAtBase = AllowanceCalculator.evaluateDailyAllowance(
            baseLimitMinutes = 45,
            totalUsedSeconds = 45 * 60L,
            activeExtensions = listOf(ext)
        )

        // Continuous 1-second decrement without any jump/cliff
        assertEquals(justBeforeBase.remainingSeconds - 1L, exactlyAtBase.remainingSeconds)
        assertEquals(120 * 60L, exactlyAtBase.remainingSeconds)
    }

    @Test
    fun testOvershootBeforeApprovalStillGrantsFullTwoHours() {
        val ext = ExtensionRequest(
            id = "adm-ext-3",
            userId = "u1",
            userName = "Mohit",
            requestedMinutes = 120,
            reason = "2 hour unlock after 3m overshoot",
            status = ExtensionStatus.APPROVED,
            grantedMinutes = 120,
            requestedAtEpochMs = 1000L,
            respondedAtEpochMs = 1000L,
            baselineUsageSecondsAtApproval = 48 * 60L // 3m overshoot past 45m
        )

        val eval = AllowanceCalculator.evaluateDailyAllowance(
            baseLimitMinutes = 45,
            totalUsedSeconds = 48 * 60L,
            activeExtensions = listOf(ext)
        )

        // User receives full 120 minutes from approval time
        assertEquals(120 * 60L, eval.remainingSeconds)
        assertEquals(168, eval.effectiveLimitMinutes)
    }

    @Test
    fun testExtensionClampedToTwoHourMaximumPerGrant() {
        val overLimitExt = ExtensionRequest(
            id = "adm-ext-4",
            userId = "u1",
            userName = "Mohit",
            requestedMinutes = 240,
            reason = "Attempted 4h",
            status = ExtensionStatus.APPROVED,
            grantedMinutes = 240,
            requestedAtEpochMs = 1000L,
            respondedAtEpochMs = 1000L,
            baselineUsageSecondsAtApproval = 45 * 60L
        )

        val eval = AllowanceCalculator.evaluateDailyAllowance(
            baseLimitMinutes = 45,
            totalUsedSeconds = 45 * 60L,
            activeExtensions = listOf(overLimitExt)
        )
        assertEquals(120 * 60L, eval.remainingSeconds)
        assertEquals(165, eval.effectiveLimitMinutes)
    }

    @Test
    fun testAllElevenUiStyleRoundTripMapping() {
        assertEquals(11, AppUiStyle.entries.size)
        AppUiStyle.entries.forEach { style ->
            assertEquals(style, AppUiStyle.fromId(style.id))
            assertEquals(style, AppUiStyle.fromId(style.id.lowercase()))
        }
        assertEquals(AppUiStyle.NOTHING_OS, AppUiStyle.fromId("NOTHING_OS"))
        assertEquals(AppUiStyle.RETRO_PIXEL, AppUiStyle.fromId("RETRO_PIXEL"))
        assertEquals(AppUiStyle.E_INK_PAPER, AppUiStyle.fromId("E_INK_PAPER"))
        assertEquals(AppUiStyle.NEUMORPHIC, AppUiStyle.fromId("NEUMORPHIC"))
        assertEquals(AppUiStyle.AURORA_WAVE, AppUiStyle.fromId("AURORA_WAVE"))
        assertEquals(AppUiStyle.KAIJU_CLASH, AppUiStyle.fromId("KAIJU_CLASH"))
        assertEquals(AppUiStyle.BENTO, AppUiStyle.fromId("unknown_style"))
    }
}

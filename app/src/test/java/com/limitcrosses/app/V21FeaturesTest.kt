package com.limitcrosses.app

import com.limitcrosses.app.core.model.FocusPolicyEvaluator
import com.limitcrosses.app.core.model.FocusScheduleConfig
import com.limitcrosses.app.core.model.MonitoredAppCatalog
import com.limitcrosses.app.core.security.QrCodeHelper
import com.limitcrosses.app.ui.theme.AppUiStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V21FeaturesTest {

    @Test
    fun `core 3 apps remain mandatory while optional apps require explicit user opt-in`() {
        val defaultMap = MonitoredAppCatalog.buildActivePackageMap(emptySet())
        assertEquals(3, defaultMap.size)
        assertTrue(defaultMap.containsKey(MonitoredAppCatalog.PKG_FACEBOOK))
        assertTrue(defaultMap.containsKey(MonitoredAppCatalog.PKG_INSTAGRAM))
        assertTrue(defaultMap.containsKey(MonitoredAppCatalog.PKG_SNAPCHAT))
        assertFalse(defaultMap.containsKey("com.google.android.youtube"))
        assertFalse(defaultMap.containsKey("com.android.chrome"))

        val optedInMap = MonitoredAppCatalog.buildActivePackageMap(
            setOf("com.google.android.youtube", "com.reddit.frontpage")
        )
        assertEquals(5, optedInMap.size)
        assertTrue(optedInMap.containsKey("com.google.android.youtube"))
        assertTrue(optedInMap.containsKey("com.reddit.frontpage"))
        assertFalse(optedInMap.containsKey("com.twitter.android"))
        assertFalse(optedInMap.containsKey("com.zhiliaoapp.musically"))
    }

    @Test
    fun `focus schedule handles disabled state, same-day span, and overnight span`() {
        val disabled = FocusScheduleConfig(enabled = false, startMinuteOfDay = 0, endMinuteOfDay = 1439)
        assertFalse(FocusPolicyEvaluator.isWithinFocusWindow(disabled, 600))

        val afternoonStudy = FocusScheduleConfig(
            enabled = true,
            startMinuteOfDay = 14 * 60, // 2:00 PM
            endMinuteOfDay = 17 * 60    // 5:00 PM
        )
        assertFalse(FocusPolicyEvaluator.isWithinFocusWindow(afternoonStudy, 13 * 60 + 59))
        assertTrue(FocusPolicyEvaluator.isWithinFocusWindow(afternoonStudy, 14 * 60))
        assertTrue(FocusPolicyEvaluator.isWithinFocusWindow(afternoonStudy, 16 * 60 + 30))
        assertFalse(FocusPolicyEvaluator.isWithinFocusWindow(afternoonStudy, 17 * 60))

        val overnightSleep = FocusScheduleConfig(
            enabled = true,
            startMinuteOfDay = 22 * 60 + 30, // 10:30 PM
            endMinuteOfDay = 6 * 60 + 30     // 6:30 AM
        )
        assertTrue(FocusPolicyEvaluator.isWithinFocusWindow(overnightSleep, 23 * 60))
        assertTrue(FocusPolicyEvaluator.isWithinFocusWindow(overnightSleep, 0))
        assertTrue(FocusPolicyEvaluator.isWithinFocusWindow(overnightSleep, 6 * 60 + 29))
        assertFalse(FocusPolicyEvaluator.isWithinFocusWindow(overnightSleep, 6 * 60 + 30))
        assertFalse(FocusPolicyEvaluator.isWithinFocusWindow(overnightSleep, 15 * 60))
    }

    @Test
    fun `streak calculation counts consecutive under-cap days correctly`() {
        assertEquals(5, FocusPolicyEvaluator.calculateStreakDays(listOf(true, true, true, true, true, false, true)))
        assertEquals(2, FocusPolicyEvaluator.calculateStreakDays(listOf(false, true, true, false, true)))
        assertEquals(0, FocusPolicyEvaluator.calculateStreakDays(listOf(false, false, true)))
        assertEquals(7, FocusPolicyEvaluator.calculateStreakDays(List(7) { true }))
    }

    @Test
    fun `qr helper builds deep link, extracts invite and sync codes, and generates qr matrix`() {
        val uriContent = QrCodeHelper.buildInviteQrContent("lc-ab12-cd34")
        assertEquals("limitcrosses://invite?code=LC-AB12-CD34", uriContent)

        assertEquals("LC-AB12-CD34", QrCodeHelper.extractInviteCodeFromScan(uriContent))
        assertEquals("LC-AB12-CD34", QrCodeHelper.extractInviteCodeFromScan("  lc-ab12-cd34  "))

        val syncPayload = "LimitCrosses Sync: LCR-eyJ1c2VySWQiOiJ1MSJ9 end"
        assertEquals("LCR-eyJ1c2VySWQiOiJ1MSJ9", QrCodeHelper.extractSyncCodeFromScan(syncPayload))

        val matrix = QrCodeHelper.encodeQrMatrix(uriContent, size = 128)
        assertNotNull(matrix)
        assertEquals(128, matrix!!.width)
        assertEquals(128, matrix.height)
    }

    @Test
    fun `all 11 app ui styles resolve round-trip via id`() {
        assertEquals(11, AppUiStyle.entries.size)
        AppUiStyle.entries.forEach { style ->
            assertEquals(style, AppUiStyle.fromId(style.id))
            assertTrue(style.title.isNotBlank())
            assertTrue(style.badge.isNotBlank())
        }
        assertEquals(AppUiStyle.KAIJU_CLASH, AppUiStyle.fromId("KAIJU_CLASH"))
        assertEquals(AppUiStyle.BENTO, AppUiStyle.fromId("UNKNOWN_STYLE"))
    }
}

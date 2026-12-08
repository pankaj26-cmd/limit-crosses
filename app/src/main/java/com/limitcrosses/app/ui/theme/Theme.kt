package com.limitcrosses.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppThemeMode(val id: String, val title: String) {
    SYSTEM("SYSTEM", "System Default"),
    DARK("DARK", "Dark"),
    LIGHT("LIGHT", "Light");

    companion object {
        fun fromId(id: String?): AppThemeMode {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: SYSTEM
        }
    }
}

enum class AppUiStyle(
    val id: String,
    val title: String,
    val badge: String,
    val shortDesc: String
) {
    BENTO(
        id = "BENTO",
        title = "Bento Chrono-Grid",
        badge = "Bento Grid",
        shortDesc = "Horizontal multi-app pool ribbon & 2x2 Bento tiles"
    ),
    SPATIAL(
        id = "SPATIAL",
        title = "Spatial Horizon",
        badge = "Top Strip",
        shortDesc = "Top segmented switcher, poster banner & layered deck"
    ),
    ZEN(
        id = "ZEN",
        title = "Zen Mandala Sheet",
        badge = "Mindful",
        shortDesc = "Breathing mandala atmosphere & pull-up list sheet"
    ),
    COCKPIT(
        id = "COCKPIT",
        title = "Cyber Cockpit HUD",
        badge = "Telemetry",
        shortDesc = "Vertical draining tank gauge & live session timeline"
    ),
    SWISS(
        id = "SWISS",
        title = "Swiss 45-Dot Matrix",
        badge = "Editorial",
        shortDesc = "Giant typography, 45-dot minute grid & accordions"
    ),
    NOTHING_OS(
        id = "NOTHING_OS",
        title = "Nothing OS Glyph",
        badge = "N-Dot OLED",
        shortDesc = "Pure OLED black, N-dot matrix ring & signature red dot"
    ),
    RETRO_PIXEL(
        id = "RETRO_PIXEL",
        title = "Arcade 8-Bit Quest",
        badge = "RPG 8-Bit",
        shortDesc = "Pixel hearts, CRT scanlines, monospace RPG player HUD"
    ),
    E_INK_PAPER(
        id = "E_INK_PAPER",
        title = "E-Ink Kindle Journal",
        badge = "Paper Reader",
        shortDesc = "Warm paper tones, editorial serif type & ruled ledger"
    ),
    NEUMORPHIC(
        id = "NEUMORPHIC",
        title = "Liquid Pastel Clay",
        badge = "Soft Tactile",
        shortDesc = "Plush raised clay capsules, pastel rim lighting & pills"
    ),
    AURORA_WAVE(
        id = "AURORA_WAVE",
        title = "Boreal Aurora Wave",
        badge = "Northern Flux",
        shortDesc = "Oscillating aurora horizon wave, split waterfall & shimmer"
    ),
    KAIJU_CLASH(
        id = "KAIJU_CLASH",
        title = "Godzilla vs Kong KO",
        badge = "Titan KO",
        shortDesc = "Full-screen Godzilla slap cinema & sleeping Kong blackout"
    );

    companion object {
        fun fromId(id: String?): AppUiStyle {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: BENTO
        }
    }
}

val LocalThemeMode = compositionLocalOf { AppThemeMode.SYSTEM }
val LocalThemeChanger = compositionLocalOf<(AppThemeMode) -> Unit> { {} }
val LocalUiStyle = compositionLocalOf { AppUiStyle.BENTO }
val LocalUiStyleChanger = compositionLocalOf<(AppUiStyle) -> Unit> { {} }
val LocalIsDarkTheme = compositionLocalOf { true }

fun colorSchemeForStyle(style: AppUiStyle, isDark: Boolean): ColorScheme {
    return when (style) {
        AppUiStyle.BENTO -> if (isDark) {
            darkColorScheme(
                primary = Color(0xFF6366F1),
                onPrimary = Color.White,
                secondary = Color(0xFF22D3EE),
                onSecondary = Color.Black,
                tertiary = Color(0xFFEC4899),
                background = Color(0xFF07090F),
                onBackground = Color(0xFFF8FAFC),
                surface = Color(0xFF111622),
                onSurface = Color(0xFFF8FAFC),
                surfaceVariant = Color(0xFF161D2E),
                onSurfaceVariant = Color(0xFF94A3B8),
                outline = Color(0xFF24314A),
                error = Color(0xFFEF4444),
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF4F46E5),
                onPrimary = Color.White,
                secondary = Color(0xFF0284C7),
                onSecondary = Color.White,
                tertiary = Color(0xFFDB2777),
                background = Color(0xFFF1F5F9),
                onBackground = Color(0xFF0F172A),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF0F172A),
                surfaceVariant = Color(0xFFF8FAFC),
                onSurfaceVariant = Color(0xFF475569),
                outline = Color(0xFFCBD5E1),
                error = Color(0xFFDC2626),
                onError = Color.White
            )
        }

        AppUiStyle.SPATIAL -> if (isDark) {
            darkColorScheme(
                primary = Color(0xFFA855F7),
                onPrimary = Color.White,
                secondary = Color(0xFF38BDF8),
                onSecondary = Color.Black,
                tertiary = Color(0xFFF472B6),
                background = Color(0xFF0B0D18),
                onBackground = Color(0xFFFFFFFF),
                surface = Color(0xFF171A2E),
                onSurface = Color(0xFFFFFFFF),
                surfaceVariant = Color(0xDE1E2340),
                onSurfaceVariant = Color(0xFFB4BCD0),
                outline = Color(0xFF353D6E),
                error = Color(0xFFFB7185),
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF7C3AED),
                onPrimary = Color.White,
                secondary = Color(0xFF0284C7),
                onSecondary = Color.White,
                tertiary = Color(0xFFDB2777),
                background = Color(0xFFEEF2FF),
                onBackground = Color(0xFF1E1B4B),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF1E1B4B),
                surfaceVariant = Color(0xFFF5F3FF),
                onSurfaceVariant = Color(0xFF4338CA),
                outline = Color(0xFFC7D2FE),
                error = Color(0xFFE11D48),
                onError = Color.White
            )
        }

        AppUiStyle.ZEN -> if (isDark) {
            darkColorScheme(
                primary = Color(0xFF10B981),
                onPrimary = Color.Black,
                secondary = Color(0xFFF59E0B),
                onSecondary = Color.Black,
                tertiary = Color(0xFF34D399),
                background = Color(0xFF0D1512),
                onBackground = Color(0xFFECFDF5),
                surface = Color(0xFF16231E),
                onSurface = Color(0xFFECFDF5),
                surfaceVariant = Color(0xFF1B2C25),
                onSurfaceVariant = Color(0xFF99C2B3),
                outline = Color(0xFF2E473E),
                error = Color(0xFFF87171),
                onError = Color.Black
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF047857),
                onPrimary = Color.White,
                secondary = Color(0xFFB45309),
                onSecondary = Color.White,
                tertiary = Color(0xFF059669),
                background = Color(0xFFF5F1E8),
                onBackground = Color(0xFF1C2621),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF1C2621),
                surfaceVariant = Color(0xFFFAF8F3),
                onSurfaceVariant = Color(0xFF5A6B62),
                outline = Color(0xFFD8CFC0),
                error = Color(0xFFDC2626),
                onError = Color.White
            )
        }

        AppUiStyle.COCKPIT -> if (isDark) {
            darkColorScheme(
                primary = Color(0xFF06B6D4),
                onPrimary = Color.Black,
                secondary = Color(0xFFA855F7),
                onSecondary = Color.White,
                tertiary = Color(0xFFF43F5E),
                background = Color(0xFF030712),
                onBackground = Color(0xFFE0F2FE),
                surface = Color(0xFF0A1224),
                onSurface = Color(0xFFE0F2FE),
                surfaceVariant = Color(0xFF0F1B33),
                onSurfaceVariant = Color(0xFF7DD3FC),
                outline = Color(0xFF1E3A5F),
                error = Color(0xFFF43F5E),
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF0284C7),
                onPrimary = Color.White,
                secondary = Color(0xFF7C3AED),
                onSecondary = Color.White,
                tertiary = Color(0xFFE11D48),
                background = Color(0xFFF0F9FF),
                onBackground = Color(0xFF0C4A6E),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF0C4A6E),
                surfaceVariant = Color(0xFFF8FAFC),
                onSurfaceVariant = Color(0xFF0369A1),
                outline = Color(0xFF7DD3FC),
                error = Color(0xFFE11D48),
                onError = Color.White
            )
        }

        AppUiStyle.SWISS -> if (isDark) {
            darkColorScheme(
                primary = Color(0xFFFF4D00),
                onPrimary = Color.White,
                secondary = Color(0xFFFAFAFA),
                onSecondary = Color.Black,
                tertiary = Color(0xFFFACC15),
                background = Color(0xFF0A0A0A),
                onBackground = Color(0xFFFAFAFA),
                surface = Color(0xFF141414),
                onSurface = Color(0xFFFAFAFA),
                surfaceVariant = Color(0xFF1A1A1A),
                onSurfaceVariant = Color(0xFFA1A1AA),
                outline = Color(0xFF333333),
                error = Color(0xFFEF4444),
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = Color(0xFFEA580C),
                onPrimary = Color.White,
                secondary = Color(0xFF171717),
                onSecondary = Color.White,
                tertiary = Color(0xFFCA8A04),
                background = Color(0xFFF5F4EE),
                onBackground = Color(0xFF0A0A0A),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF0A0A0A),
                surfaceVariant = Color(0xFFFAFAF7),
                onSurfaceVariant = Color(0xFF52524C),
                outline = Color(0xFFC7C4B8),
                error = Color(0xFFDC2626),
                onError = Color.White
            )
        }

        AppUiStyle.NOTHING_OS -> if (isDark) {
            darkColorScheme(
                primary = Color(0xFFD71921), // Nothing OS Signature Red
                onPrimary = Color.White,
                secondary = Color(0xFFFFFFFF),
                onSecondary = Color.Black,
                tertiary = Color(0xFFB0B0B0),
                background = Color(0xFF000000), // Pure OLED Black
                onBackground = Color(0xFFFAFAFA),
                surface = Color(0xFF0E0E0E),
                onSurface = Color(0xFFFAFAFA),
                surfaceVariant = Color(0xFF161616),
                onSurfaceVariant = Color(0xFF9E9E9E),
                outline = Color(0xFF2B2B2B),
                error = Color(0xFFFF3B30),
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = Color(0xFFD71921), // Nothing OS Signature Red
                onPrimary = Color.White,
                secondary = Color(0xFF111111),
                onSecondary = Color.White,
                tertiary = Color(0xFF525252),
                background = Color(0xFFF4F4F0), // Crisp Nothing Light Paper
                onBackground = Color(0xFF0A0A0A),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF0A0A0A),
                surfaceVariant = Color(0xFFECECE6),
                onSurfaceVariant = Color(0xFF52524E),
                outline = Color(0xFFD4D4CD),
                error = Color(0xFFD71921),
                onError = Color.White
            )
        }

        AppUiStyle.RETRO_PIXEL -> if (isDark) {
            darkColorScheme(
                primary = Color(0xFF39FF14), // Arcade Neon Phosphor Green
                onPrimary = Color(0xFF09120A),
                secondary = Color(0xFFFFD600), // 8-Bit Gold Coin
                onSecondary = Color(0xFF191300),
                tertiary = Color(0xFF00E5FF),
                background = Color(0xFF0F0F1B), // CRT Midnight Navy
                onBackground = Color(0xFFF4F4F8),
                surface = Color(0xFF1A1B2E),
                onSurface = Color(0xFFF4F4F8),
                surfaceVariant = Color(0xFF23253E),
                onSurfaceVariant = Color(0xFFA6ACCD),
                outline = Color(0xFF3B3F66),
                error = Color(0xFFFF2A6D),
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF1B8A2A),
                onPrimary = Color.White,
                secondary = Color(0xFFD97706),
                onSecondary = Color.White,
                tertiary = Color(0xFF0284C7),
                background = Color(0xFFF5EEDC), // Classic Handheld Cream
                onBackground = Color(0xFF1A1B2E),
                surface = Color(0xFFFFFAF0),
                onSurface = Color(0xFF1A1B2E),
                surfaceVariant = Color(0xFFEBE2C8),
                onSurfaceVariant = Color(0xFF4B5563),
                outline = Color(0xFFB4A98C),
                error = Color(0xFFE11D48),
                onError = Color.White
            )
        }

        AppUiStyle.E_INK_PAPER -> if (isDark) {
            darkColorScheme(
                primary = Color(0xFFD97B56), // Warm Terracotta Ink
                onPrimary = Color(0xFF171614),
                secondary = Color(0xFF8AA890), // Muted Sage Ink
                onSecondary = Color(0xFF141815),
                tertiary = Color(0xFFC2B9A7),
                background = Color(0xFF171614), // Evening E-Reader Charcoal
                onBackground = Color(0xFFEBE6DC),
                surface = Color(0xFF201F1C),
                onSurface = Color(0xFFEBE6DC),
                surfaceVariant = Color(0xFF292723),
                onSurfaceVariant = Color(0xFFB0A99B),
                outline = Color(0xFF3D3A34),
                error = Color(0xFFE06C5A),
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = Color(0xFFB8502B), // Classic Bookprint Terracotta
                onPrimary = Color.White,
                secondary = Color(0xFF4A6B53), // Forest Margin Ink
                onSecondary = Color.White,
                tertiary = Color(0xFF6B6559),
                background = Color(0xFFF4F1EA), // Warm Matte E-Ink Paper
                onBackground = Color(0xFF1C1B18),
                surface = Color(0xFFFAF8F3),
                onSurface = Color(0xFF1C1B18),
                surfaceVariant = Color(0xFFEAE5DA),
                onSurfaceVariant = Color(0xFF5A564C),
                outline = Color(0xFFC9C2B4),
                error = Color(0xFFB91C1C),
                onError = Color.White
            )
        }

        AppUiStyle.NEUMORPHIC -> if (isDark) {
            darkColorScheme(
                primary = Color(0xFF7B93FF), // Soft Periwinkle Clay
                onPrimary = Color(0xFF0E1329),
                secondary = Color(0xFFFF8A7A), // Warm Coral Peach
                onSecondary = Color(0xFF2B110D),
                tertiary = Color(0xFF34D399),
                background = Color(0xFF1C1E2B), // Velvet Slate Clay
                onBackground = Color(0xFFEEF2FF),
                surface = Color(0xFF242738),
                onSurface = Color(0xFFEEF2FF),
                surfaceVariant = Color(0xFF2C3045),
                onSurfaceVariant = Color(0xFFA7B0CC),
                outline = Color(0xFF3E445E),
                error = Color(0xFFFF6B81),
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF5B6FF0), // Sculpted Pastel Indigo
                onPrimary = Color.White,
                secondary = Color(0xFFEF6C57), // Clay Coral
                onSecondary = Color.White,
                tertiary = Color(0xFF10B981),
                background = Color(0xFFE8ECF4), // Signature Neumorphic Mist
                onBackground = Color(0xFF1E2436),
                surface = Color(0xFFF1F4FA),
                onSurface = Color(0xFF1E2436),
                surfaceVariant = Color(0xFFDCE2EE),
                onSurfaceVariant = Color(0xFF56607A),
                outline = Color(0xFFC5CEE0),
                error = Color(0xFFE11D48),
                onError = Color.White
            )
        }

        AppUiStyle.AURORA_WAVE -> if (isDark) {
            darkColorScheme(
                primary = Color(0xFF00E5B0), // Boreal Northern Teal
                onPrimary = Color(0xFF021F18),
                secondary = Color(0xFF38BDF8), // Glacial Sky Cyan
                onSecondary = Color(0xFF031B26),
                tertiary = Color(0xFFA78BFA), // Ionized Violet
                background = Color(0xFF050D14), // Arctic Polar Night
                onBackground = Color(0xFFEBF8FF),
                surface = Color(0xFF0B1824),
                onSurface = Color(0xFFEBF8FF),
                surfaceVariant = Color(0xFF112434),
                onSurfaceVariant = Color(0xFF93B8CC),
                outline = Color(0xFF1E3B52),
                error = Color(0xFFFF5E7E),
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF008F72), // Arctic Mint Wave
                onPrimary = Color.White,
                secondary = Color(0xFF0284C7), // Glacier Blue
                onSecondary = Color.White,
                tertiary = Color(0xFF7C3AED),
                background = Color(0xFFEAF7F6), // Polar Frost Dawn
                onBackground = Color(0xFF0B1D26),
                surface = Color(0xFFF7FCFC),
                onSurface = Color(0xFF0B1D26),
                surfaceVariant = Color(0xFFD5ECEB),
                onSurfaceVariant = Color(0xFF3F6170),
                outline = Color(0xFFAED4D6),
                error = Color(0xFFDC2626),
                onError = Color.White
            )
        }

        AppUiStyle.KAIJU_CLASH -> if (isDark) {
            darkColorScheme(
                primary = Color(0xFF00E5FF), // Godzilla Atomic Spine Cyan
                onPrimary = Color(0xFF03141C),
                secondary = Color(0xFFFF6B2C), // Volcanic Clash Ember
                onSecondary = Color(0xFF210B03),
                tertiary = Color(0xFF7DD3FC),
                background = Color(0xFF070B12), // Deep Storm Skyline
                onBackground = Color(0xFFF1F6FB),
                surface = Color(0xD90E1624), // Translucent Storm Glass
                onSurface = Color(0xFFF1F6FB),
                surfaceVariant = Color(0xCC162235),
                onSurfaceVariant = Color(0xFFB5C7DB),
                outline = Color(0xFF2C4466),
                error = Color(0xFFFF4D4F),
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF0284C7),
                onPrimary = Color.White,
                secondary = Color(0xFFEA580C),
                onSecondary = Color.White,
                tertiary = Color(0xFF0369A1),
                background = Color(0xFF0F1726), // Keep atmospheric storm canvas for photo legibility
                onBackground = Color(0xFFF1F6FB),
                surface = Color(0xE0182235),
                onSurface = Color(0xFFF1F6FB),
                surfaceVariant = Color(0xCC223048),
                onSurfaceVariant = Color(0xFFC2D1E3),
                outline = Color(0xFF3E567B),
                error = Color(0xFFEF4444),
                onError = Color.White
            )
        }
    }
}

@Composable
fun LimitCrossesTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    uiStyle: AppUiStyle = AppUiStyle.BENTO,
    onThemeChange: (AppThemeMode) -> Unit = {},
    onUiStyleChange: (AppUiStyle) -> Unit = {},
    content: @Composable () -> Unit
) {
    val systemInDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemInDark
    }

    val colorScheme = colorSchemeForStyle(uiStyle, isDark)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = Color.Transparent.toArgb()
                window.navigationBarColor = Color.Transparent.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalThemeMode provides themeMode,
        LocalThemeChanger provides onThemeChange,
        LocalUiStyle provides uiStyle,
        LocalUiStyleChanger provides onUiStyleChange,
        LocalIsDarkTheme provides isDark
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

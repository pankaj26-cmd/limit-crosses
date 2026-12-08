package com.limitcrosses.app.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.drawscope.Stroke
import com.limitcrosses.app.R
import com.limitcrosses.app.ui.theme.AppThemeMode
import com.limitcrosses.app.ui.theme.AppUiStyle
import com.limitcrosses.app.ui.theme.LocalIsDarkTheme
import com.limitcrosses.app.ui.theme.LocalThemeMode
import com.limitcrosses.app.ui.theme.LocalUiStyle
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

data class RealCosmicScene(
    val id: String,
    val name: String,
    val constellation: String,
    val drawableRes: Int,
    val starlightAccent: Color,
    val seed: Long
)

object CosmicAtmosphereManager {
    // 4 high-definition deep space wallpapers for Dark Mode (Moon, Spiral Galaxy, Nebula, Earth & Lunar Orbit)
    val darkScenes = listOf(
        RealCosmicScene(
            id = "moon",
            name = "Luminous Lunar Corona",
            constellation = "Luna Celestial",
            drawableRes = R.drawable.cosmos_moon,
            starlightAccent = Color(0xFF00E5FF),
            seed = 101L
        ),
        RealCosmicScene(
            id = "galaxy",
            name = "Andromeda Spiral Galaxy",
            constellation = "Andromeda",
            drawableRes = R.drawable.cosmos_galaxy,
            starlightAccent = Color(0xFFF472B6),
            seed = 202L
        ),
        RealCosmicScene(
            id = "nebula",
            name = "Pillars of Creation Nebula",
            constellation = "Serpens Deep",
            drawableRes = R.drawable.cosmos_nebula,
            starlightAccent = Color(0xFF34D399),
            seed = 303L
        ),
        RealCosmicScene(
            id = "earth_moon",
            name = "Earth & Moon Orbital Horizon",
            constellation = "Solar System",
            drawableRes = R.drawable.cosmos_earth,
            starlightAccent = Color(0xFF60A5FA),
            seed = 404L
        )
    )

    // Ethereal Solar Dawn scene for Light Mode (Crescent Moon, Golden Sunlight, Stardust)
    val lightScene = RealCosmicScene(
        id = "solar_dawn",
        name = "Solar Dawn & Crescent Moon",
        constellation = "Helios Aurora",
        drawableRes = R.drawable.cosmos_dawn,
        starlightAccent = Color(0xFFF59E0B),
        seed = 999L
    )

    /**
     * Rotates dark cosmos scene every 10 minutes (600,000 ms).
     */
    fun getCurrentDarkSceneIndex(): Int {
        val tenMinuteSlot = System.currentTimeMillis() / (10 * 60 * 1000L)
        return (tenMinuteSlot % darkScenes.size).toInt()
    }
}

@Composable
fun CosmicBackgroundContainer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val themeMode = LocalThemeMode.current
    val uiStyle = LocalUiStyle.current
    val isDark = LocalIsDarkTheme.current
    val bgBase = MaterialTheme.colorScheme.background
    val primaryCol = MaterialTheme.colorScheme.primary
    val secondaryCol = MaterialTheme.colorScheme.secondary
    val outlineCol = MaterialTheme.colorScheme.outline

    var darkSceneIndex by remember { mutableStateOf(CosmicAtmosphereManager.getCurrentDarkSceneIndex()) }

    LaunchedEffect(isDark, uiStyle) {
        if (isDark && uiStyle == AppUiStyle.SPATIAL) {
            while (true) {
                delay(15_000L)
                val updated = CosmicAtmosphereManager.getCurrentDarkSceneIndex()
                if (updated != darkSceneIndex) {
                    darkSceneIndex = updated
                }
            }
        }
    }

    val activeScene = if (isDark) {
        CosmicAtmosphereManager.darkScenes[darkSceneIndex]
    } else {
        CosmicAtmosphereManager.lightScene
    }

    val infiniteTransition = rememberInfiniteTransition(label = "cosmicEffects")
    val twinkleFactor by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle"
    )

    val shootingStarProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shootingStar"
    )

    val stars = remember(activeScene.seed) {
        val rand = Random(activeScene.seed)
        List(45) {
            CosmicParticle(
                normX = rand.nextFloat(),
                normY = rand.nextFloat(),
                radius = 1.2f + rand.nextFloat() * 2.2f,
                alpha = 0.4f + rand.nextFloat() * 0.6f,
                twinkleSpeed = 0.6f + rand.nextFloat() * 1.4f
            )
        }
    }

    Box(modifier = modifier.fillMaxSize().background(bgBase)) {
        when (uiStyle) {
            AppUiStyle.SPATIAL -> {
                Crossfade(
                    targetState = activeScene.drawableRes,
                    animationSpec = tween(1200),
                    label = "cosmosWallpaperCrossfade"
                ) { resId ->
                    Image(
                        painter = painterResource(id = resId),
                        contentDescription = activeScene.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                if (isDark) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x9E090B16),
                                        Color(0xBC0B0D18),
                                        Color(0xD80B0D18),
                                        Color(0xF2070912)
                                    )
                                )
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xC0EEF2FF),
                                        Color(0xD4F5F3FF),
                                        Color(0xE8EEF2FF),
                                        Color(0xF5FFFFFF)
                                    )
                                )
                            )
                    )
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height
                    stars.forEach { star ->
                        val dynamicAlpha = (star.alpha * twinkleFactor * star.twinkleSpeed).coerceIn(0.15f, 1f)
                        val starColor = if (isDark) Color.White.copy(alpha = dynamicAlpha) else activeScene.starlightAccent.copy(alpha = dynamicAlpha * 0.7f)
                        drawCircle(
                            color = starColor,
                            radius = star.radius,
                            center = Offset(star.normX * width, star.normY * height)
                        )
                    }
                    if (isDark && shootingStarProgress < 0.18f) {
                        val progress = shootingStarProgress / 0.18f
                        val startX = width * 0.85f - (progress * width * 0.70f)
                        val startY = height * 0.10f + (progress * height * 0.30f)
                        val trailLength = width * 0.22f
                        val endX = startX + trailLength * 0.8f
                        val endY = startY - trailLength * 0.35f
                        val meteorAlpha = (1f - progress).coerceIn(0f, 1f) * 0.85f
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Transparent, secondaryCol.copy(alpha = meteorAlpha * 0.5f), Color.White.copy(alpha = meteorAlpha)),
                                start = Offset(endX, endY),
                                end = Offset(startX, startY)
                            ),
                            start = Offset(endX, endY),
                            end = Offset(startX, startY),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            AppUiStyle.BENTO -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryCol.copy(alpha = if (isDark) 0.14f else 0.08f), Color.Transparent),
                            center = Offset(size.width * 0.9f, size.height * 0.08f),
                            radius = size.width * 0.75f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(secondaryCol.copy(alpha = if (isDark) 0.08f else 0.05f), Color.Transparent),
                            center = Offset(size.width * 0.1f, size.height * 0.85f),
                            radius = size.width * 0.7f
                        )
                    )
                }
            }

            AppUiStyle.ZEN -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pulse = 0.85f + 0.15f * twinkleFactor
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryCol.copy(alpha = if (isDark) 0.15f else 0.10f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.28f),
                            radius = size.width * 0.75f * pulse
                        )
                    )
                }
            }

            AppUiStyle.COCKPIT -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 56f
                    val gridCol = outlineCol.copy(alpha = if (isDark) 0.22f else 0.18f)
                    var x = 0f
                    while (x < size.width) {
                        drawLine(gridCol, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(gridCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }
                }
            }

            AppUiStyle.SWISS -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stepX = size.width / 4f
                    val stepY = size.height / 6f
                    val markCol = outlineCol.copy(alpha = 0.45f)
                    for (ix in 1..3) {
                        for (iy in 1..5) {
                            val cx = ix * stepX
                            val cy = iy * stepY
                            drawLine(markCol, Offset(cx - 8f, cy), Offset(cx + 8f, cy), strokeWidth = 1.2f)
                            drawLine(markCol, Offset(cx, cy - 8f), Offset(cx, cy + 8f), strokeWidth = 1.2f)
                        }
                    }
                }
            }

            AppUiStyle.NOTHING_OS -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val dotSpacing = 44f
                    val dotCol = outlineCol.copy(alpha = if (isDark) 0.42f else 0.35f)
                    var x = dotSpacing / 2f
                    while (x < size.width) {
                        var y = dotSpacing / 2f
                        while (y < size.height) {
                            drawCircle(dotCol, radius = 1.5f, center = Offset(x, y))
                            y += dotSpacing
                        }
                        x += dotSpacing
                    }
                    // Subtle signature Glyph trace circle behind top area
                    drawCircle(
                        color = outlineCol.copy(alpha = if (isDark) 0.25f else 0.18f),
                        radius = size.width * 0.42f,
                        center = Offset(size.width * 0.5f, size.height * 0.26f),
                        style = Stroke(width = 2f)
                    )
                }
            }

            AppUiStyle.RETRO_PIXEL -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle CRT horizontal scanlines + floating 8-bit square pixels
                    val lineCol = outlineCol.copy(alpha = if (isDark) 0.18f else 0.14f)
                    var y = 0f
                    while (y < size.height) {
                        drawLine(lineCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += 14f
                    }
                    val block = 12f
                    listOf(
                        Offset(size.width * 0.12f, size.height * 0.14f),
                        Offset(size.width * 0.84f, size.height * 0.22f),
                        Offset(size.width * 0.18f, size.height * 0.68f),
                        Offset(size.width * 0.78f, size.height * 0.78f)
                    ).forEachIndexed { idx, pt ->
                        drawRect(
                            color = (if (idx % 2 == 0) primaryCol else secondaryCol).copy(alpha = 0.22f),
                            topLeft = pt,
                            size = Size(block, block)
                        )
                    }
                }
            }

            AppUiStyle.E_INK_PAPER -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Kindle/Notebook vertical margin line + subtle ruled reader guide lines
                    val ruleCol = outlineCol.copy(alpha = if (isDark) 0.26f else 0.38f)
                    drawLine(
                        color = primaryCol.copy(alpha = 0.28f),
                        start = Offset(32f, 0f),
                        end = Offset(32f, size.height),
                        strokeWidth = 1.5f
                    )
                    var y = 120f
                    while (y < size.height) {
                        drawLine(ruleCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.75f)
                        y += 56f
                    }
                }
            }

            AppUiStyle.NEUMORPHIC -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Tactile soft clay ambient gradient pillows
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryCol.copy(alpha = if (isDark) 0.18f else 0.14f), Color.Transparent),
                            center = Offset(size.width * 0.2f, size.height * 0.15f),
                            radius = size.width * 0.6f
                        ),
                        radius = size.width * 0.6f,
                        center = Offset(size.width * 0.2f, size.height * 0.15f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(secondaryCol.copy(alpha = if (isDark) 0.14f else 0.12f), Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.72f),
                            radius = size.width * 0.55f
                        ),
                        radius = size.width * 0.55f,
                        center = Offset(size.width * 0.85f, size.height * 0.72f)
                    )
                }
            }

            AppUiStyle.AURORA_WAVE -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Flowing northern lights horizon ribbons
                    val path1 = Path().apply {
                        moveTo(0f, size.height * 0.22f)
                        var x = 0f
                        while (x <= size.width) {
                            val dy = sin(x * 0.008f) * 44f
                            lineTo(x, size.height * 0.22f + dy)
                            x += 18f
                        }
                        lineTo(size.width, 0f)
                        lineTo(0f, 0f)
                        close()
                    }
                    drawPath(
                        path = path1,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryCol.copy(alpha = if (isDark) 0.22f else 0.16f),
                                secondaryCol.copy(alpha = if (isDark) 0.12f else 0.08f),
                                Color.Transparent
                            )
                        )
                    )
                }
            }

            AppUiStyle.KAIJU_CLASH -> {
                // Full-screen photorealistic Godzilla Slap storm scene with atmospheric vignette scrim
                Image(
                    painter = painterResource(id = R.drawable.kaiju_clash_slap),
                    contentDescription = "Godzilla vs Kong Clash Backdrop",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF04070D).copy(alpha = 0.62f),
                                    Color(0xFF060B14).copy(alpha = 0.38f),
                                    Color(0xFF04070D).copy(alpha = 0.78f)
                                )
                            )
                        )
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle storm rain & electric-cyan spore embers
                    val emberCol = primaryCol.copy(alpha = 0.35f * twinkleFactor)
                    stars.take(18).forEach { p ->
                        drawCircle(
                            color = emberCol,
                            radius = p.radius * 1.4f,
                            center = Offset(p.normX * size.width, p.normY * size.height)
                        )
                    }
                }
            }
        }

        // Foreground UI Content inside the styled container
        content()
    }
}

private data class CosmicParticle(
    val normX: Float,
    val normY: Float,
    val radius: Float,
    val alpha: Float,
    val twinkleSpeed: Float
)

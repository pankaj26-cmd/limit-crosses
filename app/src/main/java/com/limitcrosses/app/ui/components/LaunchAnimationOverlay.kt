package com.limitcrosses.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limitcrosses.app.BuildConfig
import com.limitcrosses.app.R
import com.limitcrosses.app.ui.theme.AppUiStyle
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Stylish 2.4-second opening animation choreographed specifically
 * for the user's last selected AppUiStyle.
 */
@Composable
fun LaunchAnimationOverlay(
    uiStyle: AppUiStyle,
    onAnimationFinished: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(uiStyle) {
        progress.snapTo(0f)
        exitAlpha.snapTo(1f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2150, easing = FastOutSlowInEasing)
        )
        delay(200L)
        exitAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 280)
        )
        onAnimationFinished()
    }

    val p = progress.value
    val primaryCol = MaterialTheme.colorScheme.primary
    val secondaryCol = MaterialTheme.colorScheme.secondary
    val bgCol = MaterialTheme.colorScheme.background
    val textCol = MaterialTheme.colorScheme.onBackground
    val mutedCol = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineCol = MaterialTheme.colorScheme.outline

    val titleScale = 0.88f + (0.12f * p.coerceIn(0f, 1f))
    val titleAlpha = ((p - 0.15f) / 0.45f).coerceIn(0f, 1f)
    val subAlpha = ((p - 0.45f) / 0.40f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .background(bgCol),
        contentAlignment = Alignment.Center
    ) {
        if (uiStyle == AppUiStyle.KAIJU_CLASH) {
            // Full-screen photorealistic Godzilla Slap -> Kong Knocked Out Sleeping sequence!
            val slapAlpha = if (p < 0.52f) 1f else (1f - ((p - 0.52f) / 0.22f)).coerceIn(0f, 1f)
            val sleepAlpha = if (p < 0.48f) 0f else ((p - 0.48f) / 0.26f).coerceIn(0f, 1f)
            val impactShake = if (p in 0.34f..0.52f) sin((p - 0.34f) * 95f) * 18f else 0f
            val shockFlash = if (p in 0.36f..0.48f) (1f - (kotlin.math.abs(p - 0.42f) / 0.06f)).coerceIn(0f, 0.55f) else 0f

            Image(
                painter = painterResource(id = R.drawable.kaiju_clash_slap),
                contentDescription = "Godzilla Slap",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = 1.04f + 0.10f * p,
                        scaleY = 1.04f + 0.10f * p,
                        translationX = impactShake,
                        translationY = impactShake * 0.4f,
                        alpha = slapAlpha
                    )
            )
            Image(
                painter = painterResource(id = R.drawable.kaiju_kong_sleep),
                contentDescription = "Kong Knocked Down Asleep",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = 1.02f + 0.04f * (1f - sleepAlpha),
                        scaleY = 1.02f + 0.04f * (1f - sleepAlpha),
                        alpha = sleepAlpha
                    )
            )
            if (shockFlash > 0f) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF00E5FF).copy(alpha = shockFlash)))
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF04070D).copy(alpha = 0.62f),
                                Color.Transparent,
                                Color(0xFF04070D).copy(alpha = 0.78f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top active UI badge
            Text(
                text = when (uiStyle) {
                    AppUiStyle.NOTHING_OS -> "NOTHING (R) • GLYPH SYSTEM"
                    AppUiStyle.SWISS -> "NO.09 // SWISS GRID"
                    AppUiStyle.COCKPIT -> "[ SYSTEM // ARMED ]"
                    AppUiStyle.RETRO_PIXEL -> "PLAYER 1 // PRESS START"
                    AppUiStyle.E_INK_PAPER -> "DAILY EDITION • VOL. II"
                    AppUiStyle.NEUMORPHIC -> "SOFT CLAY STUDIO"
                    AppUiStyle.AURORA_WAVE -> "BOREAL FLUX // 66°N"
                    AppUiStyle.KAIJU_CLASH -> if (p < 0.52f) "GODZILLA IMPACT • CLASH" else "TITAN KNOCKOUT • LIGHTS OUT"
                    else -> uiStyle.title.uppercase()
                },
                fontSize = 11.sp,
                fontFamily = when (uiStyle) {
                    AppUiStyle.NOTHING_OS, AppUiStyle.COCKPIT, AppUiStyle.RETRO_PIXEL -> FontFamily.Monospace
                    AppUiStyle.E_INK_PAPER -> FontFamily.Serif
                    else -> FontFamily.Default
                },
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = mutedCol.copy(alpha = titleAlpha)
            )

            // Centerpiece Style-Specific 2.5s Canvas Choreography
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(168.dp)) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f

                    when (uiStyle) {
                        AppUiStyle.BENTO -> {
                            // 4 Bento tiles snapping cleanly into a 2x2 grid
                            val gap = 14f
                            val tileSize = (w * 0.68f - gap) / 2f
                            val startX = cx - tileSize - gap / 2f
                            val startY = cy - tileSize - gap / 2f
                            val tileColors = listOf(primaryCol, secondaryCol, outlineCol, primaryCol.copy(alpha = 0.7f))
                            val targets = listOf(
                                Offset(startX, startY),
                                Offset(startX + tileSize + gap, startY),
                                Offset(startX, startY + tileSize + gap),
                                Offset(startX + tileSize + gap, startY + tileSize + gap)
                            )
                            targets.forEachIndexed { idx, target ->
                                val t = ((p - idx * 0.12f) / 0.45f).coerceIn(0f, 1f)
                                val scale = 0.3f + 0.7f * t
                                val curSize = tileSize * scale
                                val offsetShift = (tileSize - curSize) / 2f
                                drawRoundRect(
                                    color = tileColors[idx].copy(alpha = t),
                                    topLeft = Offset(target.x + offsetShift, target.y + offsetShift),
                                    size = Size(curSize, curSize),
                                    cornerRadius = CornerRadius(24f, 24f)
                                )
                            }
                        }

                        AppUiStyle.SPATIAL -> {
                            // Concentric spatial depth layers zooming forward
                            for (layer in 0..2) {
                                val t = ((p - layer * 0.14f) / 0.6f).coerceIn(0f, 1f)
                                val radius = (w * 0.44f) * (1.25f - 0.25f * t) - (layer * 22f)
                                drawCircle(
                                    brush = Brush.linearGradient(listOf(primaryCol, secondaryCol)),
                                    radius = radius.coerceAtLeast(12f),
                                    center = Offset(cx, cy),
                                    alpha = t * (0.35f + layer * 0.25f),
                                    style = Stroke(width = 6f)
                                )
                            }
                            drawCircle(
                                brush = Brush.radialGradient(listOf(secondaryCol, primaryCol)),
                                radius = w * 0.15f * p,
                                center = Offset(cx, cy)
                            )
                        }

                        AppUiStyle.ZEN -> {
                            // Calm expanding breathing mandala petals
                            val rings = 3
                            for (i in 0 until rings) {
                                val r = w * (0.20f + i * 0.12f) * (0.5f + 0.5f * p)
                                drawCircle(
                                    color = primaryCol.copy(alpha = (0.45f - i * 0.12f) * p),
                                    radius = r,
                                    center = Offset(cx, cy)
                                )
                            }
                            drawCircle(
                                color = secondaryCol.copy(alpha = p),
                                radius = w * 0.11f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 5f)
                            )
                        }

                        AppUiStyle.COCKPIT -> {
                            // Radar sweep + charging tank arc
                            drawCircle(
                                color = outlineCol,
                                radius = w * 0.42f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 3f)
                            )
                            val sweepAngle = p * 720f
                            val rad = Math.toRadians(sweepAngle.toDouble())
                            val ex = cx + (w * 0.40f) * cos(rad).toFloat()
                            val ey = cy + (w * 0.40f) * sin(rad).toFloat()
                            drawLine(primaryCol, Offset(cx, cy), Offset(ex, ey), strokeWidth = 5f, cap = StrokeCap.Round)
                            drawArc(
                                color = secondaryCol,
                                startAngle = -90f,
                                sweepAngle = p * 360f,
                                useCenter = false,
                                topLeft = Offset(cx - w * 0.30f, cy - w * 0.30f),
                                size = Size(w * 0.60f, w * 0.60f),
                                style = Stroke(width = 10f, cap = StrokeCap.Butt)
                            )
                        }

                        AppUiStyle.SWISS -> {
                            // 5x3 Dot-Matrix grid illuminating wave-style
                            val cols = 5
                            val rows = 3
                            val gapX = (w * 0.7f) / (cols - 1)
                            val gapY = (h * 0.45f) / (rows - 1)
                            val sx = cx - (w * 0.35f)
                            val sy = cy - (h * 0.225f)
                            var idx = 0
                            for (r in 0 until rows) {
                                for (c in 0 until cols) {
                                    val lit = p >= (idx / 15f)
                                    drawCircle(
                                        color = if (lit) primaryCol else outlineCol,
                                        radius = if (lit) 10f else 6f,
                                        center = Offset(sx + c * gapX, sy + r * gapY)
                                    )
                                    idx++
                                }
                            }
                        }

                        AppUiStyle.NOTHING_OS -> {
                            // Iconic Nothing OS Glyph LED segments + pulsing Red Dot
                            val rOuter = w * 0.42f
                            val segments = 12
                            for (i in 0 until segments) {
                                val segLit = p >= (i.toFloat() / segments.toFloat())
                                val startDeg = -90f + (i * (360f / segments)) + 4f
                                val sweepDeg = (360f / segments) - 8f
                                drawArc(
                                    color = if (segLit) secondaryCol else outlineCol.copy(alpha = 0.35f),
                                    startAngle = startDeg,
                                    sweepAngle = sweepDeg,
                                    useCenter = false,
                                    topLeft = Offset(cx - rOuter, cy - rOuter),
                                    size = Size(rOuter * 2f, rOuter * 2f),
                                    style = Stroke(width = 10f, cap = StrokeCap.Round)
                                )
                            }
                            // Pulsing Nothing Red Dot inside Glyph ring
                            val dotRadius = 16f + 6f * sin(p * Math.PI).toFloat()
                            drawCircle(
                                color = primaryCol,
                                radius = dotRadius,
                                center = Offset(cx, cy)
                            )
                        }

                        AppUiStyle.RETRO_PIXEL -> {
                            // 8-Bit expanding pixel shield & retro blocks
                            val cell = w * 0.14f
                            val coords = listOf(
                                -2 to -1, -1 to -2, 0 to -2, 1 to -1, 2 to -2,
                                -2 to 0, -1 to 0, 0 to 0, 1 to 0, 2 to 0,
                                -1 to 1, 0 to 1, 1 to 1,
                                0 to 2
                            )
                            val count = (coords.size * p.coerceIn(0f, 1f)).toInt().coerceAtLeast(1)
                            for (i in 0 until count) {
                                val (gx, gy) = coords[i]
                                drawRect(
                                    color = if (i % 3 == 0) secondaryCol else primaryCol,
                                    topLeft = Offset(cx + gx * (cell + 4f) - cell / 2f, cy + gy * (cell + 4f) - cell / 2f),
                                    size = Size(cell, cell)
                                )
                            }
                        }

                        AppUiStyle.E_INK_PAPER -> {
                            // Crisp editorial book frame + ink bookmark diagonal wipe
                            val left = cx - w * 0.34f
                            val top = cy - h * 0.34f
                            drawRect(
                                color = textCol.copy(alpha = 0.85f),
                                topLeft = Offset(left, top),
                                size = Size(w * 0.68f, h * 0.68f),
                                style = Stroke(width = 3f)
                            )
                            drawLine(
                                color = outlineCol,
                                start = Offset(cx, top),
                                end = Offset(cx, top + h * 0.68f),
                                strokeWidth = 2f
                            )
                            val ruleCount = (4 * p).toInt().coerceAtLeast(1)
                            for (line in 0 until ruleCount) {
                                val ly = top + 28f + line * 22f
                                drawLine(
                                    color = if (line == 0) primaryCol else textCol.copy(alpha = 0.55f),
                                    start = Offset(cx + 14f, ly),
                                    end = Offset(left + w * 0.68f - 14f, ly),
                                    strokeWidth = if (line == 0) 4f else 2f
                                )
                            }
                        }

                        AppUiStyle.NEUMORPHIC -> {
                            // Soft coalescing liquid-clay orbs
                            val offsetSep = (1f - p) * 44f
                            drawCircle(
                                color = primaryCol.copy(alpha = 0.55f),
                                radius = w * 0.24f,
                                center = Offset(cx - offsetSep, cy)
                            )
                            drawCircle(
                                color = secondaryCol.copy(alpha = 0.55f),
                                radius = w * 0.24f,
                                center = Offset(cx + offsetSep, cy)
                            )
                            drawCircle(
                                color = textCol.copy(alpha = 0.16f),
                                radius = w * (0.28f + 0.06f * p),
                                center = Offset(cx, cy),
                                style = Stroke(width = 6f)
                            )
                        }

                        AppUiStyle.AURORA_WAVE -> {
                            // Dual oscillating northern aurora ribbons
                            for (band in 0..1) {
                                val path = Path()
                                val yBase = cy - 16f + band * 34f
                                val phase = p * 5f + band * 1.4f
                                var x = w * 0.08f
                                path.moveTo(x, yBase)
                                while (x <= w * 0.92f) {
                                    val y = yBase + sin(x * 0.05f + phase) * 20f
                                    path.lineTo(x, y)
                                    x += 6f
                                }
                                drawPath(
                                    path = path,
                                    color = if (band == 0) primaryCol else secondaryCol,
                                    style = Stroke(width = 7f, cap = StrokeCap.Round)
                                )
                            }
                        }

                        AppUiStyle.KAIJU_CLASH -> {
                            // Atomic impact shockwave rings over full-bleed Godzilla vs Kong background
                            val shockR = (w * 0.14f) + (w * 0.34f) * p
                            drawCircle(
                                color = primaryCol.copy(alpha = (1f - p * 0.6f).coerceIn(0f, 1f)),
                                radius = shockR,
                                center = Offset(cx, cy),
                                style = Stroke(width = 5f)
                            )
                            drawCircle(
                                color = secondaryCol.copy(alpha = 0.7f),
                                radius = w * 0.10f * (1f - p * 0.35f),
                                center = Offset(cx, cy)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "LIMIT CROSSES",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 3.sp,
                    fontFamily = when (uiStyle) {
                        AppUiStyle.NOTHING_OS, AppUiStyle.SWISS, AppUiStyle.COCKPIT, AppUiStyle.RETRO_PIXEL -> FontFamily.Monospace
                        AppUiStyle.E_INK_PAPER -> FontFamily.Serif
                        else -> FontFamily.Default
                    },
                    color = textCol,
                    modifier = Modifier
                        .scale(titleScale)
                        .alpha(titleAlpha)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "v${BuildConfig.VERSION_NAME} • Mindful Boundaries",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryCol,
                    modifier = Modifier.alpha(subAlpha)
                )
            }

            // Bottom progress & attribution
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LinearProgressIndicator(
                    progress = { p },
                    modifier = Modifier
                        .width(160.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = primaryCol,
                    trackColor = outlineCol.copy(alpha = 0.4f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Crafted with mindful focus by Pankaj Yadav",
                    fontSize = 11.sp,
                    color = mutedCol.copy(alpha = subAlpha)
                )
            }
        }
    }
}

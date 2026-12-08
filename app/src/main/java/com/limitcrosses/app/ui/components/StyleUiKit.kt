package com.limitcrosses.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limitcrosses.app.R
import com.limitcrosses.app.ui.theme.AppUiStyle
import com.limitcrosses.app.ui.theme.LocalIsDarkTheme
import com.limitcrosses.app.ui.theme.LocalUiStyle
import com.limitcrosses.app.ui.theme.colorSchemeForStyle

fun styleCornerRadius(style: AppUiStyle): Dp = when (style) {
    AppUiStyle.BENTO -> 18.dp
    AppUiStyle.SPATIAL -> 26.dp
    AppUiStyle.ZEN -> 28.dp
    AppUiStyle.COCKPIT -> 12.dp
    AppUiStyle.SWISS -> 6.dp
    AppUiStyle.NOTHING_OS -> 22.dp
    AppUiStyle.RETRO_PIXEL -> 2.dp
    AppUiStyle.E_INK_PAPER -> 0.dp
    AppUiStyle.NEUMORPHIC -> 28.dp
    AppUiStyle.AURORA_WAVE -> 22.dp
    AppUiStyle.KAIJU_CLASH -> 16.dp
}

/**
 * Miniature interactive wireframe card showing each UI's distinct structural layout
 * inside the Startup UI Picker and Settings UI Gallery.
 */
@Composable
fun UiStylePreviewCard(
    style: AppUiStyle,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val previewPalette = colorSchemeForStyle(style, isDark)
    val selectedBorder = MaterialTheme.colorScheme.primary
    val corner = styleCornerRadius(style)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) selectedBorder.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) selectedBorder else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Miniature Phone Layout Wireframe
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(corner.coerceAtMost(14.dp)))
                    .background(previewPalette.background)
                    .border(
                        1.dp,
                        previewPalette.outline,
                        RoundedCornerShape(corner.coerceAtMost(14.dp))
                    )
                    .padding(8.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val pCol = previewPalette.primary
                    val sCol = previewPalette.secondary
                    val cCol = previewPalette.surface
                    val oCol = previewPalette.outline

                    when (style) {
                        AppUiStyle.BENTO -> {
                            // Top horizontal pool ribbon + 2x2 Bento tiles
                            drawRoundRect(cCol, Offset(0f, 0f), Size(w, h * 0.24f), CornerRadius(8f))
                            drawRoundRect(pCol, Offset(4f, 4f), Size(w * 0.55f, h * 0.24f - 8f), CornerRadius(6f))
                            val tileW = (w - 8f) / 2f
                            val tileH = (h * 0.64f - 6f) / 2f
                            val topY = h * 0.34f
                            drawRoundRect(cCol, Offset(0f, topY), Size(tileW, tileH), CornerRadius(8f))
                            drawRoundRect(cCol, Offset(tileW + 8f, topY), Size(tileW, tileH), CornerRadius(8f))
                            drawRoundRect(pCol, Offset(0f, topY + tileH + 6f), Size(tileW, tileH), CornerRadius(8f))
                            drawRoundRect(sCol.copy(alpha = 0.7f), Offset(tileW + 8f, topY + tileH + 6f), Size(tileW, tileH), CornerRadius(8f))
                        }

                        AppUiStyle.SPATIAL -> {
                            // Top segmented bar + Poster Banner + Layered Deck + FAB
                            drawRoundRect(cCol, Offset(0f, 0f), Size(w, h * 0.16f), CornerRadius(12f))
                            drawRoundRect(pCol, Offset(2f, 2f), Size(w * 0.3f, h * 0.16f - 4f), CornerRadius(10f))
                            drawRoundRect(pCol.copy(alpha = 0.85f), Offset(0f, h * 0.24f), Size(w, h * 0.36f), CornerRadius(14f))
                            drawRoundRect(cCol, Offset(6f, h * 0.66f), Size(w - 12f, h * 0.18f), CornerRadius(10f))
                            drawRoundRect(sCol.copy(alpha = 0.5f), Offset(2f, h * 0.78f), Size(w - 4f, h * 0.20f), CornerRadius(10f))
                            drawCircle(pCol, radius = 10f, center = Offset(w - 12f, h - 12f))
                        }

                        AppUiStyle.ZEN -> {
                            // Open Mandala top + Bottom Sheet drawer
                            drawCircle(pCol.copy(alpha = 0.22f), radius = h * 0.28f, center = Offset(w / 2f, h * 0.28f))
                            drawCircle(pCol, radius = h * 0.16f, center = Offset(w / 2f, h * 0.28f), style = Stroke(3f))
                            drawRoundRect(cCol, Offset(0f, h * 0.58f), Size(w, h * 0.42f), CornerRadius(18f))
                            drawLine(oCol, Offset(w * 0.15f, h * 0.72f), Offset(w * 0.85f, h * 0.72f), strokeWidth = 3f)
                            drawLine(oCol, Offset(w * 0.15f, h * 0.86f), Offset(w * 0.85f, h * 0.86f), strokeWidth = 3f)
                        }

                        AppUiStyle.COCKPIT -> {
                            // Vertical Tank left + telemetry right + timeline below
                            drawRoundRect(cCol, Offset(0f, 0f), Size(w * 0.35f, h * 0.6f), CornerRadius(6f))
                            drawRoundRect(pCol, Offset(6f, h * 0.22f), Size(w * 0.35f - 12f, h * 0.34f), CornerRadius(4f))
                            drawRoundRect(cCol, Offset(w * 0.42f, 0f), Size(w * 0.58f, h * 0.26f), CornerRadius(6f))
                            drawRoundRect(cCol, Offset(w * 0.42f, h * 0.32f), Size(w * 0.58f, h * 0.28f), CornerRadius(6f))
                            drawRoundRect(cCol, Offset(0f, h * 0.68f), Size(w, h * 0.30f), CornerRadius(6f))
                            drawCircle(pCol, radius = 10f, center = Offset(w / 2f, h - 8f))
                        }

                        AppUiStyle.SWISS -> {
                            // Oversized block + 15x2 Dot matrix + hairline rows
                            drawRoundRect(pCol, Offset(0f, 0f), Size(w * 0.25f, h * 0.25f), CornerRadius(2f))
                            val cols = 9
                            val stepX = w / cols
                            for (i in 0 until cols) {
                                val lit = i < 5
                                drawCircle(if (lit) pCol else oCol, radius = 3.5f, center = Offset(i * stepX + stepX / 2f, h * 0.42f))
                                drawCircle(if (lit) pCol else oCol, radius = 3.5f, center = Offset(i * stepX + stepX / 2f, h * 0.56f))
                            }
                            drawLine(oCol, Offset(0f, h * 0.74f), Offset(w, h * 0.74f), strokeWidth = 2f)
                            drawLine(oCol, Offset(0f, h * 0.90f), Offset(w, h * 0.90f), strokeWidth = 2f)
                        }

                        AppUiStyle.NOTHING_OS -> {
                            // Nothing OS Glyph Ring + Signature Red Dot + N-Dot Pill Widgets
                            drawCircle(oCol, radius = h * 0.30f, center = Offset(w * 0.28f, h * 0.44f), style = Stroke(4f))
                            drawArc(
                                color = sCol,
                                startAngle = -90f,
                                sweepAngle = 220f,
                                useCenter = false,
                                topLeft = Offset(w * 0.28f - h * 0.30f, h * 0.44f - h * 0.30f),
                                size = Size(h * 0.60f, h * 0.60f),
                                style = Stroke(4f)
                            )
                            drawCircle(pCol, radius = 6f, center = Offset(w * 0.28f, h * 0.44f))
                            drawRoundRect(cCol, Offset(w * 0.56f, h * 0.14f), Size(w * 0.42f, h * 0.28f), CornerRadius(16f))
                            drawRoundRect(cCol, Offset(w * 0.56f, h * 0.50f), Size(w * 0.42f, h * 0.28f), CornerRadius(16f))
                        }

                        AppUiStyle.RETRO_PIXEL -> {
                            // 8-Bit HUD bar + pixel blocks
                            drawRect(oCol, Offset(0f, 0f), Size(w, h), style = Stroke(3f))
                            drawRect(pCol, Offset(w * 0.08f, h * 0.18f), Size(w * 0.48f, h * 0.18f))
                            drawRect(sCol, Offset(w * 0.62f, h * 0.18f), Size(w * 0.12f, h * 0.18f))
                            drawRect(sCol, Offset(w * 0.78f, h * 0.18f), Size(w * 0.12f, h * 0.18f))
                            drawRect(cCol, Offset(w * 0.08f, h * 0.48f), Size(w * 0.84f, h * 0.36f))
                        }

                        AppUiStyle.E_INK_PAPER -> {
                            // Kindle page headline + ruled ink columns
                            drawLine(pCol, Offset(0f, h * 0.18f), Offset(w * 0.62f, h * 0.18f), strokeWidth = 4f)
                            drawLine(oCol, Offset(0f, h * 0.38f), Offset(w, h * 0.38f), strokeWidth = 1.5f)
                            drawLine(oCol, Offset(0f, h * 0.60f), Offset(w, h * 0.60f), strokeWidth = 1.5f)
                            drawLine(sCol, Offset(0f, h * 0.82f), Offset(w * 0.85f, h * 0.82f), strokeWidth = 2f)
                        }

                        AppUiStyle.NEUMORPHIC -> {
                            // Raised pastel pillow circle + soft capsule rows
                            drawCircle(pCol.copy(alpha = 0.25f), radius = h * 0.30f, center = Offset(w * 0.26f, h * 0.5f))
                            drawCircle(pCol, radius = h * 0.18f, center = Offset(w * 0.26f, h * 0.5f))
                            drawRoundRect(cCol, Offset(w * 0.52f, h * 0.16f), Size(w * 0.44f, h * 0.28f), CornerRadius(22f))
                            drawRoundRect(sCol.copy(alpha = 0.35f), Offset(w * 0.52f, h * 0.54f), Size(w * 0.44f, h * 0.28f), CornerRadius(22f))
                        }

                        AppUiStyle.AURORA_WAVE -> {
                            // Boreal horizon wave + split capsules
                            val wave = Path().apply {
                                moveTo(0f, h * 0.45f)
                                quadraticTo(w * 0.28f, h * 0.12f, w * 0.55f, h * 0.42f)
                                quadraticTo(w * 0.78f, h * 0.68f, w, h * 0.30f)
                            }
                            drawPath(wave, pCol, style = Stroke(4f))
                            drawRoundRect(cCol, Offset(0f, h * 0.62f), Size(w * 0.46f, h * 0.30f), CornerRadius(14f))
                            drawRoundRect(sCol.copy(alpha = 0.30f), Offset(w * 0.52f, h * 0.62f), Size(w * 0.48f, h * 0.30f), CornerRadius(14f))
                        }

                        AppUiStyle.KAIJU_CLASH -> {
                            // Atomic spine glow spikes + shockwave ring silhouette
                            drawCircle(pCol.copy(alpha = 0.28f), radius = h * 0.36f, center = Offset(w * 0.52f, h * 0.46f))
                            drawCircle(pCol, radius = h * 0.24f, center = Offset(w * 0.52f, h * 0.46f), style = Stroke(3f))
                            drawLine(sCol, Offset(w * 0.14f, h * 0.68f), Offset(w * 0.48f, h * 0.40f), strokeWidth = 4f)
                            drawLine(pCol, Offset(w * 0.52f, h * 0.14f), Offset(w * 0.52f, h * 0.78f), strokeWidth = 2f)
                        }
                    }
                }
                if (style == AppUiStyle.KAIJU_CLASH) {
                    Image(
                        painter = painterResource(id = R.drawable.kaiju_clash_slap),
                        contentDescription = style.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = style.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(selectedBorder)
                    )
                }
            }

            Text(
                text = style.shortDesc,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                fontFamily = when (style) {
                    AppUiStyle.NOTHING_OS, AppUiStyle.COCKPIT, AppUiStyle.RETRO_PIXEL -> FontFamily.Monospace
                    AppUiStyle.E_INK_PAPER -> FontFamily.Serif
                    else -> FontFamily.Default
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

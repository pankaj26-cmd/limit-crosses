package com.limitcrosses.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limitcrosses.app.BuildConfig
import com.limitcrosses.app.core.model.AppUsageInfo
import com.limitcrosses.app.core.model.CombinedUsageReport
import com.limitcrosses.app.ui.components.styleCornerRadius
import com.limitcrosses.app.ui.theme.*
import kotlin.math.sin

private fun brandColorForPackage(pkg: String, fallback: Color, snapColor: Color): Color = when (pkg) {
    "com.facebook.katana" -> BrandFacebook
    "com.instagram.android" -> BrandInstagram
    "com.snapchat.android" -> snapColor
    "com.google.android.youtube" -> Color(0xFFFF3B30)
    "com.twitter.android" -> Color(0xFF1DA1F2)
    "com.reddit.frontpage" -> Color(0xFFFF5722)
    "com.instagram.barcelona" -> BrandInstagram
    "com.zhiliaoapp.musically" -> Color(0xFF00F2EA)
    "com.android.chrome" -> Color(0xFF4285F4)
    else -> fallback
}

private fun formatAppDuration(usageSeconds: Long): String {
    val usedMin = (usageSeconds / 60L).toInt()
    return if (usageSeconds in 1..59) "< 1 min" else "$usedMin min"
}

@Composable
fun StyledDashboardBody(
    uiStyle: AppUiStyle,
    report: CombinedUsageReport?,
    activeBonusMinutes: Int,
    pendingRequestMinutes: Int?,
    resetTimerStr: String,
    isTrackingActive: Boolean,
    onNavigateToUsage: () -> Unit,
    onNavigateToPuzzles: () -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToLimitReached: () -> Unit
) {
    val limitMin = report?.dailyLimitMinutes ?: 30
    val totalUsedSeconds = report?.totalUsedSeconds ?: 0L
    val totalUsedMin = (totalUsedSeconds / 60L).toInt()
    val remainingSeconds = report?.remainingSeconds ?: (limitMin * 60L)
    val remainingMin = if (remainingSeconds > 0L) ((remainingSeconds + 59L) / 60L).toInt() else 0
    val apps = report?.apps ?: listOf(
        AppUsageInfo("com.facebook.katana", "Facebook", 0L, 0L, "facebook.com"),
        AppUsageInfo("com.instagram.android", "Instagram", 0L, 0L, "instagram.com"),
        AppUsageInfo("com.snapchat.android", "Snapchat", 0L, 0L, "snapchat.com")
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // v2.1.0 Policy / Freeze Alert & Live Streak Strip across all 6 UI themes
        if (report?.isFrozenByAdmin == true || report?.isFocusScheduleActive == true) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(styleCornerRadius(uiStyle)),
                color = CosmicDanger.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, CosmicDanger.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (report.isFrozenByAdmin) Icons.Default.AcUnit else Icons.Default.Bedtime,
                        contentDescription = null,
                        tint = CosmicDanger,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (report.isFrozenByAdmin) "FROZEN BY ADMIN" else "BEDTIME / FOCUS LOCK ACTIVE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = CosmicDanger
                        )
                        Text(
                            text = report.blockReason ?: "Monitored apps are currently restricted.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CosmicTextPrimary
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onNavigateToUsage() },
            shape = RoundedCornerShape(styleCornerRadius(uiStyle)),
            color = CosmicCard,
            border = BorderStroke(1.dp, CosmicCardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = if ((report?.streakDays ?: 0) > 0) CosmicSuccess else CosmicTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${report?.streakDays ?: 0}-Day Discipline Streak",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CosmicTextPrimary
                    )
                }
                Text(
                    text = "${apps.size} Apps Active →",
                    style = MaterialTheme.typography.labelSmall,
                    color = CosmicSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        when (uiStyle) {
            AppUiStyle.BENTO -> BentoDashboardContent(
                apps = apps,
                limitMin = limitMin,
                totalUsedSeconds = totalUsedSeconds,
                totalUsedMin = totalUsedMin,
                remainingMin = remainingMin,
                resetTimerStr = resetTimerStr,
                activeBonusMinutes = activeBonusMinutes,
                pendingRequestMinutes = pendingRequestMinutes,
                isTrackingActive = isTrackingActive,
                onNavigateToUsage = onNavigateToUsage,
                onNavigateToPuzzles = onNavigateToPuzzles,
                onNavigateToCosmos = onNavigateToCosmos,
                onNavigateToPermissions = onNavigateToPermissions,
                onNavigateToAbout = onNavigateToAbout
            )

            AppUiStyle.SPATIAL -> SpatialDashboardContent(
                apps = apps,
                limitMin = limitMin,
                totalUsedMin = totalUsedMin,
                remainingMin = remainingMin,
                resetTimerStr = resetTimerStr,
                onNavigateToUsage = onNavigateToUsage,
                onNavigateToPuzzles = onNavigateToPuzzles,
                onNavigateToCosmos = onNavigateToCosmos,
                onNavigateToPermissions = onNavigateToPermissions,
                onNavigateToAbout = onNavigateToAbout
            )

            AppUiStyle.ZEN -> ZenDashboardContent(
                apps = apps,
                limitMin = limitMin,
                totalUsedMin = totalUsedMin,
                remainingMin = remainingMin,
                resetTimerStr = resetTimerStr,
                onNavigateToUsage = onNavigateToUsage,
                onNavigateToPuzzles = onNavigateToPuzzles,
                onNavigateToCosmos = onNavigateToCosmos,
                onNavigateToPermissions = onNavigateToPermissions,
                onNavigateToAbout = onNavigateToAbout
            )

            AppUiStyle.COCKPIT -> CockpitDashboardContent(
                apps = apps,
                limitMin = limitMin,
                totalUsedSeconds = totalUsedSeconds,
                totalUsedMin = totalUsedMin,
                remainingSeconds = remainingSeconds,
                remainingMin = remainingMin,
                resetTimerStr = resetTimerStr,
                isTrackingActive = isTrackingActive,
                onNavigateToUsage = onNavigateToUsage,
                onNavigateToPuzzles = onNavigateToPuzzles,
                onNavigateToCosmos = onNavigateToCosmos,
                onNavigateToPermissions = onNavigateToPermissions,
                onNavigateToAbout = onNavigateToAbout
            )

            AppUiStyle.SWISS -> SwissDashboardContent(
                apps = apps,
                limitMin = limitMin,
                totalUsedMin = totalUsedMin,
                remainingMin = remainingMin,
                resetTimerStr = resetTimerStr,
                onNavigateToUsage = onNavigateToUsage,
                onNavigateToPuzzles = onNavigateToPuzzles,
                onNavigateToCosmos = onNavigateToCosmos,
                onNavigateToPermissions = onNavigateToPermissions,
                onNavigateToAbout = onNavigateToAbout
            )

            AppUiStyle.NOTHING_OS -> NothingOsDashboardContent(
                apps = apps,
                limitMin = limitMin,
                totalUsedSeconds = totalUsedSeconds,
                totalUsedMin = totalUsedMin,
                remainingMin = remainingMin,
                resetTimerStr = resetTimerStr,
                activeBonusMinutes = activeBonusMinutes,
                isTrackingActive = isTrackingActive,
                onNavigateToUsage = onNavigateToUsage,
                onNavigateToPuzzles = onNavigateToPuzzles,
                onNavigateToCosmos = onNavigateToCosmos,
                onNavigateToPermissions = onNavigateToPermissions,
                onNavigateToAbout = onNavigateToAbout
            )

            AppUiStyle.RETRO_PIXEL -> RetroPixelDashboardContent(
                apps = apps,
                limitMin = limitMin,
                totalUsedMin = totalUsedMin,
                remainingMin = remainingMin,
                resetTimerStr = resetTimerStr,
                activeBonusMinutes = activeBonusMinutes,
                isTrackingActive = isTrackingActive,
                onNavigateToUsage = onNavigateToUsage,
                onNavigateToPuzzles = onNavigateToPuzzles,
                onNavigateToCosmos = onNavigateToCosmos,
                onNavigateToPermissions = onNavigateToPermissions,
                onNavigateToAbout = onNavigateToAbout
            )

            AppUiStyle.E_INK_PAPER -> EInkPaperDashboardContent(
                apps = apps,
                limitMin = limitMin,
                totalUsedMin = totalUsedMin,
                remainingMin = remainingMin,
                resetTimerStr = resetTimerStr,
                onNavigateToUsage = onNavigateToUsage,
                onNavigateToPuzzles = onNavigateToPuzzles,
                onNavigateToCosmos = onNavigateToCosmos,
                onNavigateToPermissions = onNavigateToPermissions,
                onNavigateToAbout = onNavigateToAbout
            )

            AppUiStyle.NEUMORPHIC -> NeumorphicDashboardContent(
                apps = apps,
                limitMin = limitMin,
                totalUsedMin = totalUsedMin,
                remainingMin = remainingMin,
                resetTimerStr = resetTimerStr,
                activeBonusMinutes = activeBonusMinutes,
                onNavigateToUsage = onNavigateToUsage,
                onNavigateToPuzzles = onNavigateToPuzzles,
                onNavigateToCosmos = onNavigateToCosmos,
                onNavigateToPermissions = onNavigateToPermissions,
                onNavigateToAbout = onNavigateToAbout
            )

            AppUiStyle.AURORA_WAVE -> AuroraWaveDashboardContent(
                apps = apps,
                limitMin = limitMin,
                totalUsedMin = totalUsedMin,
                remainingMin = remainingMin,
                resetTimerStr = resetTimerStr,
                isTrackingActive = isTrackingActive,
                onNavigateToUsage = onNavigateToUsage,
                onNavigateToPuzzles = onNavigateToPuzzles,
                onNavigateToCosmos = onNavigateToCosmos,
                onNavigateToPermissions = onNavigateToPermissions,
                onNavigateToAbout = onNavigateToAbout
            )

            AppUiStyle.KAIJU_CLASH -> KaijuClashDashboardContent(
                apps = apps,
                limitMin = limitMin,
                totalUsedMin = totalUsedMin,
                remainingMin = remainingMin,
                resetTimerStr = resetTimerStr,
                isTrackingActive = isTrackingActive,
                onNavigateToUsage = onNavigateToUsage,
                onNavigateToPuzzles = onNavigateToPuzzles,
                onNavigateToCosmos = onNavigateToCosmos,
                onNavigateToPermissions = onNavigateToPermissions,
                onNavigateToAbout = onNavigateToAbout
            )
        }

        if (report?.isLimitReached == true) {
            Button(
                onClick = onNavigateToLimitReached,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CosmicDanger)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Daily Limit Exhausted — Open Blocker", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// =========================================================================
// 1. BENTO CHRONO-GRID: Stacked Horizontal Pool Ribbon + 2x2 Bento Tiles
// =========================================================================
@Composable
private fun BentoDashboardContent(
    apps: List<AppUsageInfo>,
    limitMin: Int,
    totalUsedSeconds: Long,
    totalUsedMin: Int,
    remainingMin: Int,
    resetTimerStr: String,
    activeBonusMinutes: Int,
    pendingRequestMinutes: Int?,
    isTrackingActive: Boolean,
    onNavigateToUsage: () -> Unit,
    onNavigateToPuzzles: () -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    val snapCol = BrandSnapchat
    val totalSecCap = (limitMin.coerceAtLeast(1) * 60f)

    // Stacked Pool Ribbon Card
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onNavigateToUsage() },
        shape = RoundedCornerShape(18.dp),
        color = CosmicCard,
        border = BorderStroke(1.dp, CosmicCardBorder)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text("UNIFIED DAILY POOL", style = MaterialTheme.typography.labelSmall, color = CosmicTextMuted, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${remainingMin}m",
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Black,
                            color = if (remainingMin <= 5) CosmicDanger else CosmicTextPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("remaining today", style = MaterialTheme.typography.bodySmall, color = CosmicTextSecondary, modifier = Modifier.padding(bottom = 6.dp))
                    }
                }
                Text(
                    text = if (totalUsedSeconds in 1..59) "< 1 / $limitMin m" else "$totalUsedMin / $limitMin m",
                    fontWeight = FontWeight.Bold,
                    color = CosmicSecondary,
                    fontSize = 14.sp
                )
            }

            // Multi-App Segmented Horizontal Ribbon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CosmicSurface)
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                apps.forEach { app ->
                    val frac = (app.usageSeconds / totalSecCap).coerceIn(0f, 1f)
                    if (frac > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(frac)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brandColorForPackage(app.packageName, CosmicPrimary, snapCol))
                        )
                    }
                }
                val remFrac = (1f - (totalUsedSeconds / totalSecCap)).coerceAtLeast(0.01f)
                Spacer(modifier = Modifier.weight(remFrac))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                apps.forEach { app ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(8.dp).clip(CircleShape)
                                .background(brandColorForPackage(app.packageName, CosmicPrimary, snapCol))
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("${app.displayName.take(4)}: ${formatAppDuration(app.usageSeconds)}", fontSize = 11.sp, color = CosmicTextSecondary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // 2x2 Asymmetric Bento Metric Tiles
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            modifier = Modifier.weight(1f).clickable { onNavigateToUsage() },
            shape = RoundedCornerShape(18.dp),
            color = CosmicCard,
            border = BorderStroke(1.dp, CosmicCardBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("TOP PLATFORM", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CosmicTextMuted)
                Spacer(modifier = Modifier.height(4.dp))
                val top = apps.maxByOrNull { it.usageSeconds } ?: apps.first()
                Text(top.displayName, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = brandColorForPackage(top.packageName, CosmicPrimary, snapCol))
                Text(formatAppDuration(top.usageSeconds), fontSize = 12.sp, color = CosmicTextSecondary)
            }
        }

        Surface(
            modifier = Modifier.weight(1f).clickable { onNavigateToPermissions() },
            shape = RoundedCornerShape(18.dp),
            color = CosmicCard,
            border = BorderStroke(1.dp, CosmicCardBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("MIDNIGHT RESET", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CosmicTextMuted)
                Spacer(modifier = Modifier.height(4.dp))
                Text(resetTimerStr.ifBlank { "12:00 AM" }, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = CosmicSuccess)
                Text(if (isTrackingActive) "Guard Active" else "Needs Access", fontSize = 12.sp, color = CosmicTextSecondary)
            }
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onNavigateToPuzzles,
            modifier = Modifier.weight(1f).height(64.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
        ) {
            Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                Text(if (pendingRequestMinutes != null) "PENDING" else "1,000+ BANK", fontSize = 10.sp, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
                Text(if (activeBonusMinutes > 0) "+${activeBonusMinutes}m Active →" else "Solve Puzzles →", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimary)
            }
        }

        OutlinedButton(
            onClick = onNavigateToCosmos,
            modifier = Modifier.weight(1f).height(64.dp),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CosmicSecondary)
        ) {
            Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                Text("NASA & ESA", fontSize = 10.sp, color = CosmicSecondary)
                Text("Learn Cosmos →", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = CosmicTextPrimary)
            }
        }
    }

    OutlinedButton(
        onClick = onNavigateToAbout,
        modifier = Modifier.fillMaxWidth().height(46.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CosmicCardBorder)
    ) {
        Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = CosmicSecondary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("About • Updates & Share APK (v${BuildConfig.VERSION_NAME})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CosmicTextPrimary)
    }
}

// =========================================================================
// 2. SPATIAL HORIZON CARDS: Top Pill Strip + Poster Banner + Layered App Deck
// =========================================================================
@Composable
private fun SpatialDashboardContent(
    apps: List<AppUsageInfo>,
    limitMin: Int,
    totalUsedMin: Int,
    remainingMin: Int,
    resetTimerStr: String,
    onNavigateToUsage: () -> Unit,
    onNavigateToPuzzles: () -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    var focusedPackage by remember { mutableStateOf("com.instagram.android") }
    val snapCol = BrandSnapchat

    // Top Floating Segmented Strip Navigation
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = CosmicSurface,
        border = BorderStroke(1.dp, CosmicCardBorder)
    ) {
        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(
                Triple("Focus", true, {}),
                Triple("Puzzles", false, onNavigateToPuzzles),
                Triple("Cosmos", false, onNavigateToCosmos),
                Triple("About", false, onNavigateToAbout)
            ).forEach { (label, active, action) ->
                Surface(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { action() },
                    color = if (active) CosmicPrimary else Color.Transparent,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else CosmicTextSecondary,
                        modifier = Modifier.padding(vertical = 8.dp).wrapContentWidth(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }

    // Giant Full-Bleed Gradient Poster Banner
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(CosmicPrimary, CosmicSecondary)))
            .clickable { onNavigateToUsage() }
            .padding(22.dp)
    ) {
        Column {
            Text("DAILY SOCIAL HORIZON", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, color = Color.White.copy(alpha = 0.85f))
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$remainingMin", fontSize = 54.sp, fontWeight = FontWeight.Black, color = Color.White, lineHeight = 56.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("min left today", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.padding(bottom = 10.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("$totalUsedMin of $limitMin min spent • Resets at ${resetTimerStr.ifBlank { "12:00 AM" }}", fontSize = 12.sp, color = Color.White.copy(alpha = 0.88f))
        }
    }

    // Tap-to-Focus Layered Overlapping Deck
    Text("TAP PLATFORM CARD TO INSPECT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CosmicTextMuted)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        apps.forEach { app ->
            val isFocused = focusedPackage == app.packageName
            val brandCol = brandColorForPackage(app.packageName, CosmicPrimary, snapCol)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { focusedPackage = app.packageName },
                shape = RoundedCornerShape(22.dp),
                color = if (isFocused) CosmicCard else CosmicSurface,
                border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, if (isFocused) brandCol else CosmicCardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(brandCol))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(app.displayName, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = CosmicTextPrimary)
                        }
                        Text(formatAppDuration(app.usageSeconds), fontWeight = FontWeight.Black, fontSize = 15.sp, color = brandCol)
                    }
                    if (isFocused) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val frac = if (limitMin > 0) (app.usageSeconds.toFloat() / (limitMin * 60f)).coerceIn(0f, 1f) else 0f
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                            color = brandCol,
                            trackColor = CosmicSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Domain: ${app.targetDomain} • Tap Permissions if paused", fontSize = 11.sp, color = CosmicTextMuted)
                    }
                }
            }
        }
    }

    OutlinedButton(
        onClick = onNavigateToPermissions,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CosmicCardBorder)
    ) {
        Text("Permissions & Background Guard", color = CosmicTextSecondary, fontSize = 12.sp)
    }
}

// =========================================================================
// 3. ZEN MANDALA SHEET: Open Concentric Mandala + Pull-Up Sheet Drawer
// =========================================================================
@Composable
private fun ZenDashboardContent(
    apps: List<AppUsageInfo>,
    limitMin: Int,
    totalUsedMin: Int,
    remainingMin: Int,
    resetTimerStr: String,
    onNavigateToUsage: () -> Unit,
    onNavigateToPuzzles: () -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "zenMandala")
    val pulse by inf.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "zenPulse"
    )
    val primaryCol = CosmicPrimary
    val cardCol = CosmicCard
    val snapCol = BrandSnapchat

    // Borderless Breathing Mandala Atmosphere on Top
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("MINDFUL PRESENCE", fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = CosmicTextMuted)
        Spacer(modifier = Modifier.height(10.dp))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp).clickable { onNavigateToUsage() }) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rBase = size.minDimension * 0.42f * pulse
                drawCircle(primaryCol.copy(alpha = 0.14f), radius = rBase)
                drawCircle(primaryCol.copy(alpha = 0.24f), radius = rBase * 0.78f)
                drawCircle(cardCol, radius = rBase * 0.56f)
                drawCircle(primaryCol, radius = rBase * 0.56f, style = Stroke(width = 4f))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${remainingMin}m", fontSize = 36.sp, fontWeight = FontWeight.Black, color = CosmicTextPrimary)
                Text("remaining", fontSize = 12.sp, color = CosmicTextSecondary)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("Pause, breathe, stay intentional.", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = CosmicTextPrimary)
        Text("$totalUsedMin of $limitMin min spent • Resets ${resetTimerStr.ifBlank { "12:00 AM" }}", fontSize = 12.sp, color = CosmicTextMuted)
    }

    // Calm Rounded Pull-Up Sheet Drawer Containing Clean Rows
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = CosmicCard,
        border = BorderStroke(1.dp, CosmicCardBorder)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(CosmicCardBorder)
                    .align(Alignment.CenterHorizontally)
            )
            apps.forEachIndexed { idx, app ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(brandColorForPackage(app.packageName, CosmicPrimary, snapCol)))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(app.displayName, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = CosmicTextPrimary)
                    }
                    Text(formatAppDuration(app.usageSeconds), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CosmicTextPrimary)
                }
                if (idx < apps.lastIndex) {
                    HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.6f))
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onNavigateToPuzzles,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
            ) {
                Text("Mindful Time Extension", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onNavigateToCosmos, modifier = Modifier.weight(1f)) {
                    Text("Cosmos Library", color = CosmicSecondary, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onNavigateToAbout, modifier = Modifier.weight(1f)) {
                    Text("About & Share", color = CosmicTextSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
            TextButton(onClick = onNavigateToPermissions, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Permission Health →", color = CosmicTextMuted, fontSize = 12.sp)
            }
        }
    }
}

// =========================================================================
// 4. CYBER COCKPIT HUD: Vertical Tank Left + Telemetry Right + Timeline Feed
// =========================================================================
@Composable
private fun CockpitDashboardContent(
    apps: List<AppUsageInfo>,
    limitMin: Int,
    totalUsedSeconds: Long,
    totalUsedMin: Int,
    remainingSeconds: Long,
    remainingMin: Int,
    resetTimerStr: String,
    isTrackingActive: Boolean,
    onNavigateToUsage: () -> Unit,
    onNavigateToPuzzles: () -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    val snapCol = BrandSnapchat
    val remFraction = if (limitMin > 0) (remainingSeconds.toFloat() / (limitMin * 60f)).coerceIn(0f, 1f) else 0f
    val remPct = (remFraction * 100).toInt()
    val remMinsPart = (remainingSeconds / 60L).toInt()
    val remSecsPart = (remainingSeconds % 60L).toInt()

    // Dual-Panel HUD Split
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // Left: Vertical Draining Fuel-Cell Reserve Tank
        Surface(
            modifier = Modifier.weight(0.42f).height(206.dp).clickable { onNavigateToUsage() },
            shape = RoundedCornerShape(12.dp),
            color = CosmicCard,
            border = BorderStroke(1.dp, CosmicPrimary)
        ) {
            Column(
                modifier = Modifier.padding(12.dp).fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("RESERVE_TANK", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CosmicTextMuted)
                Box(
                    modifier = Modifier
                        .width(58.dp)
                        .height(126.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CosmicSurface),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(remFraction.coerceAtLeast(0.04f))
                            .background(if (remPct <= 15) CosmicDanger else CosmicPrimary)
                    )
                }
                Text("$remPct% FULL", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 13.sp, color = CosmicTextPrimary)
            }
        }

        // Right: Live Monospace Telemetry Stack
        Column(modifier = Modifier.weight(0.58f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("COUNTDOWN_TIMER", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = CosmicTextMuted)
                    Text(
                        text = String.format("%02d:%02d", remMinsPart, remSecsPart),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                        color = CosmicPrimary
                    )
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("POOL_CONSUMED", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = CosmicTextMuted)
                    Text(
                        text = "$totalUsedMin / $limitMin MIN",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = CosmicTextPrimary
                    )
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onNavigateToPermissions() },
                shape = RoundedCornerShape(12.dp),
                color = CosmicSurface,
                border = BorderStroke(1.dp, if (isTrackingActive) CosmicSuccess else CosmicWarning)
            ) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("SYS // ${resetTimerStr.ifBlank { "00:00" }}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = CosmicTextMuted)
                    Text(if (isTrackingActive) "ARMED" else "WARN", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (isTrackingActive) CosmicSuccess else CosmicWarning)
                }
            }
        }
    }

    // Chronological Session Telemetry Log Feed
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = CosmicCard,
        border = BorderStroke(1.dp, CosmicCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("PLATFORM_TELEMETRY_FEED", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CosmicTextMuted)
            apps.forEach { app ->
                val bCol = brandColorForPackage(app.packageName, CosmicPrimary, snapCol)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.width(4.dp).height(24.dp).background(bCol))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(app.displayName.uppercase(), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CosmicTextPrimary)
                            Text(app.targetDomain, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = CosmicTextMuted)
                        }
                    }
                    Text("+${formatAppDuration(app.usageSeconds)}", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 14.sp, color = bCol)
                }
            }
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onNavigateToPuzzles,
            modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
        ) {
            Text("UNLOCK_PUZZLES", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimary)
        }
        OutlinedButton(
            onClick = onNavigateToAbout,
            modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, CosmicSecondary)
        ) {
            Text("UPDATES & SHARE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CosmicSecondary)
        }
    }
    TextButton(onClick = onNavigateToCosmos, modifier = Modifier.fillMaxWidth()) {
        Text("OPEN COSMOS MODULE →", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = CosmicTextSecondary)
    }
}

// =========================================================================
// 5. SWISS 45-DOT MATRIX POSTER: Oversized Type + Physical Dot Matrix + Accordions
// =========================================================================
@Composable
private fun SwissDashboardContent(
    apps: List<AppUsageInfo>,
    limitMin: Int,
    totalUsedMin: Int,
    remainingMin: Int,
    resetTimerStr: String,
    onNavigateToUsage: () -> Unit,
    onNavigateToPuzzles: () -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    var expandedPkg by remember { mutableStateOf("com.instagram.android") }
    val totalDots = limitMin.coerceIn(15, 60)
    val litDots = if (limitMin > 60) {
        ((totalUsedMin.toFloat() / limitMin.toFloat()) * totalDots).toInt().coerceIn(0, totalDots)
    } else {
        totalUsedMin.coerceIn(0, totalDots)
    }

    // Giant Editorial Poster Header
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onNavigateToUsage() }.padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
            Text("MINUTES REMAINING", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, color = CosmicTextMuted)
            Text(
                text = String.format("%02d", remainingMin),
                fontSize = 66.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 68.sp,
                color = CosmicTextPrimary
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("$totalUsedMin OF $limitMin USED", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = CosmicPrimary)
            Text("RESET ${resetTimerStr.ifBlank { "00:00" }}", fontSize = 11.sp, color = CosmicTextMuted)
        }
    }

    // Physical Dot-Matrix Grid (15 columns)
    val primaryCol = CosmicPrimary
    val borderCol = CosmicCardBorder
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = CosmicCard,
        border = BorderStroke(1.dp, CosmicCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("DAILY ALLOWANCE MATRIX ($totalDots UNITS)", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = CosmicTextMuted)
            Canvas(modifier = Modifier.fillMaxWidth().height((((totalDots + 14) / 15) * 18).dp)) {
                val cols = 15
                val stepX = size.width / cols
                val stepY = 18.dp.toPx()
                for (i in 0 until totalDots) {
                    val col = i % cols
                    val row = i / cols
                    val cx = col * stepX + stepX / 2f
                    val cy = row * stepY + stepY / 2f
                    drawCircle(
                        color = if (i < litDots) primaryCol else borderCol,
                        radius = 4.5.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }

    // Tap-to-Expand Swiss Accordion Strips
    Column(modifier = Modifier.fillMaxWidth()) {
        apps.forEach { app ->
            val isOpen = expandedPkg == app.packageName
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedPkg = if (isOpen) "" else app.packageName }
                    .padding(vertical = 10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "${if (isOpen) "▾" else "▸"} ${app.displayName.uppercase()}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp,
                        color = CosmicTextPrimary
                    )
                    Text(
                        text = formatAppDuration(app.usageSeconds).uppercase(),
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = if (isOpen) CosmicPrimary else CosmicTextPrimary
                    )
                }
                if (isOpen) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val share = if (limitMin > 0) ((app.usageSeconds * 100L) / (limitMin * 60L)).toInt() else 0
                    Text("  Target: ${app.targetDomain} • Consumes $share% of daily pool", fontSize = 12.sp, color = CosmicTextSecondary)
                }
            }
            HorizontalDivider(color = CosmicCardBorder)
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onNavigateToPuzzles,
            modifier = Modifier.weight(1f).height(44.dp),
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
        ) {
            Text("REQUEST TIME", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
        }
        OutlinedButton(
            onClick = onNavigateToAbout,
            modifier = Modifier.weight(1f).height(44.dp),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, CosmicTextPrimary)
        ) {
            Text("ABOUT & SHARE", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CosmicTextPrimary)
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = onNavigateToCosmos) { Text("LEARN COSMOS", fontSize = 11.sp, color = CosmicPrimary, fontWeight = FontWeight.Bold) }
        TextButton(onClick = onNavigateToPermissions) { Text("PERMISSIONS", fontSize = 11.sp, color = CosmicTextMuted, fontWeight = FontWeight.Bold) }
    }
}

// =========================================================================
// 6. NOTHING OS GLYPH STYLE: Glyph Ring + Red Dot + N-Dot Pill Widgets
// =========================================================================
@Composable
private fun NothingOsDashboardContent(
    apps: List<AppUsageInfo>,
    limitMin: Int,
    totalUsedSeconds: Long,
    totalUsedMin: Int,
    remainingMin: Int,
    resetTimerStr: String,
    activeBonusMinutes: Int,
    isTrackingActive: Boolean,
    onNavigateToUsage: () -> Unit,
    onNavigateToPuzzles: () -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    val redAccent = CosmicPrimary // Nothing Signal Red (#D71921)
    val secondaryLit = CosmicSecondary // Crisp White / Charcoal
    val offSegment = CosmicCardBorder
    val totalSegments = 18
    val remainingFraction = if (limitMin > 0) (1f - (totalUsedSeconds.toFloat() / (limitMin * 60f))).coerceIn(0f, 1f) else 0f
    val litSegments = (remainingFraction * totalSegments).toInt()

    // Iconic Nothing Glyph Dial + Dual Pixel-Pill Widgets
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Glyph Segmented Light Ring
        Surface(
            modifier = Modifier.size(164.dp).clickable { onNavigateToUsage() },
            shape = CircleShape,
            color = CosmicCard,
            border = BorderStroke(1.dp, CosmicCardBorder)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(14.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val segSweep = (360f / totalSegments) - 5f
                    for (i in 0 until totalSegments) {
                        val isLit = i < litSegments
                        val startDeg = -90f + (i * (360f / totalSegments))
                        drawArc(
                            color = if (isLit) (if (remainingMin <= 5) redAccent else secondaryLit) else offSegment,
                            startAngle = startDeg,
                            sweepAngle = segSweep,
                            useCenter = false,
                            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(redAccent))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${remainingMin}M",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = CosmicTextPrimary
                    )
                    Text(
                        text = "REMAINING",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp,
                        color = CosmicTextMuted
                    )
                }
            }
        }

        // Right: Stacked Nothing N-Dot Quick Widgets
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("SPENT / CAP", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = CosmicTextMuted)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$totalUsedMin / ${limitMin}M",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = CosmicTextPrimary
                    )
                    if (activeBonusMinutes > 0) {
                        Text("+${activeBonusMinutes}M BONUS", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = CosmicSuccess, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onNavigateToPermissions() },
                shape = RoundedCornerShape(22.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, if (isTrackingActive) CosmicCardBorder else redAccent)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (isTrackingActive) CosmicSuccess else redAccent))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isTrackingActive) "GLYPH ACTIVE" else "ACCESS OFF", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CosmicTextPrimary)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("RESET ${resetTimerStr.ifBlank { "12:00 AM" }}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = CosmicTextMuted)
                }
            }
        }
    }

    // Nothing OS Pill Widgets per App
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        apps.forEach { app ->
            val usedFrac = if (limitMin > 0) (app.usageSeconds.toFloat() / (limitMin * 60f)).coerceIn(0f, 1f) else 0f
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.displayName.uppercase(), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CosmicTextPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        // Dotted progress bar look
                        LinearProgressIndicator(
                            progress = { usedFrac },
                            modifier = Modifier.fillMaxWidth(0.85f).height(5.dp).clip(CircleShape),
                            color = redAccent,
                            trackColor = CosmicCardBorder
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = CosmicSurface,
                        border = BorderStroke(1.dp, CosmicCardBorder)
                    ) {
                        Text(
                            text = formatAppDuration(app.usageSeconds).uppercase(),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = CosmicTextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }

    // Nothing Capsule Actions
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onNavigateToPuzzles,
            modifier = Modifier.weight(1f).height(50.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = redAccent)
        ) {
            Text("PUZZLES +TIME", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onNavigateToAbout,
            modifier = Modifier.weight(1f).height(50.dp),
            shape = CircleShape,
            border = BorderStroke(1.dp, CosmicSecondary)
        ) {
            Text("ABOUT / SHARE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CosmicTextPrimary)
        }
    }

    TextButton(onClick = onNavigateToCosmos, modifier = Modifier.fillMaxWidth()) {
        Text("EXPLORE COSMOS ARCHIVE →", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = CosmicTextMuted)
    }
}

// =========================================================================
// 7. ARCADE 8-BIT QUEST (RETRO_PIXEL): RPG Stamina Blocks + Pixel Frame
// =========================================================================
@Composable
private fun RetroPixelDashboardContent(
    apps: List<AppUsageInfo>,
    limitMin: Int,
    totalUsedMin: Int,
    remainingMin: Int,
    resetTimerStr: String,
    activeBonusMinutes: Int,
    isTrackingActive: Boolean,
    onNavigateToUsage: () -> Unit,
    onNavigateToPuzzles: () -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    val hpFrac = if (limitMin > 0) (remainingMin.toFloat() / limitMin.toFloat()).coerceIn(0f, 1f) else 0f
    val totalBlocks = 10
    val litBlocks = (hpFrac * totalBlocks).toInt().coerceIn(0, totalBlocks)

    // RPG Player Status Frame
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onNavigateToUsage() },
        shape = RoundedCornerShape(2.dp),
        color = CosmicCard,
        border = BorderStroke(2.dp, CosmicPrimary)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PLAYER 1 // STAMINA",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    color = CosmicSecondary
                )
                Text(
                    text = if (isTrackingActive) "[SHIELD ON]" else "[SHIELD OFF]",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (isTrackingActive) CosmicPrimary else CosmicDanger,
                    modifier = Modifier.clickable { onNavigateToPermissions() }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${remainingMin}M LEFT",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    color = CosmicPrimary
                )
                Text(
                    text = "USED ${totalUsedMin}M/${limitMin}M",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CosmicTextSecondary
                )
            }

            // Segmented 8-Bit Energy Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (i in 0 until totalBlocks) {
                    val lit = i < litBlocks
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .background(
                                if (lit) {
                                    if (remainingMin <= 5) CosmicDanger else CosmicPrimary
                                } else {
                                    CosmicCardBorder
                                }
                            )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (activeBonusMinutes > 0) "+${activeBonusMinutes}M POWER-UP" else "NO BONUS ACTIVE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = CosmicSecondary
                )
                Text(
                    text = "RESET ${resetTimerStr.ifBlank { "12:00 AM" }}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = CosmicTextMuted
                )
            }
        }
    }

    // Quest Monsters / Monitored Apps Table
    apps.forEach { app ->
        val usedFrac = if (limitMin > 0) (app.usageSeconds.toFloat() / (limitMin * 60f)).coerceIn(0f, 1f) else 0f
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(2.dp),
            color = CosmicSurface,
            border = BorderStroke(1.5.dp, CosmicCardBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "> ${app.displayName.uppercase()}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = CosmicTextPrimary
                    )
                    Text(
                        text = formatAppDuration(app.usageSeconds).uppercase(),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = CosmicSecondary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(CosmicCardBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(usedFrac)
                            .fillMaxHeight()
                            .background(CosmicPrimary)
                    )
                }
            }
        }
    }

    // Retro Command Menu
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onNavigateToPuzzles,
            modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(2.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
        ) {
            Text("[+PUZZLES]", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimary)
        }
        OutlinedButton(
            onClick = onNavigateToCosmos,
            modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(2.dp),
            border = BorderStroke(1.5.dp, CosmicSecondary)
        ) {
            Text("[COSMOS]", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CosmicSecondary)
        }
        OutlinedButton(
            onClick = onNavigateToAbout,
            modifier = Modifier.weight(0.85f).height(46.dp),
            shape = RoundedCornerShape(2.dp),
            border = BorderStroke(1.5.dp, CosmicCardBorder)
        ) {
            Text("[INFO]", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CosmicTextPrimary)
        }
    }
}

// =========================================================================
// 8. E-INK KINDLE JOURNAL (E_INK_PAPER): Serif Editorial + Ruled Index
// =========================================================================
@Composable
private fun EInkPaperDashboardContent(
    apps: List<AppUsageInfo>,
    limitMin: Int,
    totalUsedMin: Int,
    remainingMin: Int,
    resetTimerStr: String,
    onNavigateToUsage: () -> Unit,
    onNavigateToPuzzles: () -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    // Editorial PaperMasthead
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavigateToUsage() }
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "DAILY DIGITAL LEDGER • FOCUS EDITION",
            fontFamily = FontFamily.Serif,
            fontSize = 11.sp,
            letterSpacing = 1.4.sp,
            color = CosmicPrimary,
            fontWeight = FontWeight.Bold
        )
        HorizontalDivider(thickness = 2.dp, color = CosmicTextPrimary)
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "$remainingMin min",
                    fontFamily = FontFamily.Serif,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = CosmicTextPrimary
                )
                Text(
                    text = "remaining in today's allowance",
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.sp,
                    color = CosmicTextSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$totalUsedMin / $limitMin min",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = CosmicPrimary
                )
                Text(
                    text = "Resets ${resetTimerStr.ifBlank { "midnight" }}",
                    fontFamily = FontFamily.Serif,
                    fontSize = 11.sp,
                    color = CosmicTextMuted
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = CosmicCardBorder)
    }

    // Ruled Index Ledger of Monitored Apps
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(0.dp),
        color = CosmicSurface,
        border = BorderStroke(1.dp, CosmicCardBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("INDEX OF MONITORED APPS", fontFamily = FontFamily.Serif, fontSize = 10.sp, letterSpacing = 1.2.sp, color = CosmicTextMuted)
                Text("TIME LOG", fontFamily = FontFamily.Serif, fontSize = 10.sp, letterSpacing = 1.2.sp, color = CosmicTextMuted)
            }
            HorizontalDivider(color = CosmicCardBorder)
            apps.forEachIndexed { idx, app ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${idx + 1}.  ${app.displayName}",
                        fontFamily = FontFamily.Serif,
                        fontSize = 15.sp,
                        color = CosmicTextPrimary
                    )
                    Text(
                        text = formatAppDuration(app.usageSeconds),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = CosmicPrimary
                    )
                }
                if (idx < apps.lastIndex) {
                    HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.55f))
                }
            }
        }
    }

    // Editorial Bookmarks Footer
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onNavigateToPuzzles,
            modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(0.dp),
            border = BorderStroke(1.dp, CosmicPrimary)
        ) {
            Text("Mental Trivia", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CosmicPrimary)
        }
        OutlinedButton(
            onClick = onNavigateToCosmos,
            modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(0.dp),
            border = BorderStroke(1.dp, CosmicSecondary)
        ) {
            Text("Cosmos Study", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CosmicSecondary)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TextButton(onClick = onNavigateToPermissions) {
            Text("Device Permissions →", fontFamily = FontFamily.Serif, fontSize = 12.sp, color = CosmicTextSecondary)
        }
        TextButton(onClick = onNavigateToAbout) {
            Text("Updates & Edition Notes →", fontFamily = FontFamily.Serif, fontSize = 12.sp, color = CosmicPrimary)
        }
    }
}

// =========================================================================
// 9. LIQUID PASTEL CLAY (NEUMORPHIC): Soft Pillows + Plush Rim Capsules
// =========================================================================
@Composable
private fun NeumorphicDashboardContent(
    apps: List<AppUsageInfo>,
    limitMin: Int,
    totalUsedMin: Int,
    remainingMin: Int,
    resetTimerStr: String,
    activeBonusMinutes: Int,
    onNavigateToUsage: () -> Unit,
    onNavigateToPuzzles: () -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    val remFrac = if (limitMin > 0) (remainingMin.toFloat() / limitMin.toFloat()).coerceIn(0f, 1f) else 0f

    // Sculpted Plush Clay Hero
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onNavigateToUsage() },
        shape = RoundedCornerShape(28.dp),
        color = CosmicSurface,
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.16f)),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(CosmicCard),
                contentAlignment = Alignment.Center
            ) {
                val track = CosmicCardBorder
                val fill = CosmicPrimary
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    drawArc(track, 0f, 360f, false, style = Stroke(11.dp.toPx(), cap = StrokeCap.Round))
                    drawArc(fill, -90f, 360f * remFrac, false, style = Stroke(11.dp.toPx(), cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${remainingMin}m", fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = CosmicTextPrimary)
                    Text("left", fontSize = 11.sp, color = CosmicTextMuted)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Soft Balance Clay", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = CosmicTextPrimary)
                Text("$totalUsedMin of $limitMin min spent", fontSize = 13.sp, color = CosmicPrimary, fontWeight = FontWeight.SemiBold)
                Surface(
                    shape = CircleShape,
                    color = CosmicCard
                ) {
                    Text(
                        text = if (activeBonusMinutes > 0) "+${activeBonusMinutes}m bonus • ${resetTimerStr.ifBlank { "12:00 AM" }}" else "Resets ${resetTimerStr.ifBlank { "midnight" }}",
                        fontSize = 11.sp,
                        color = CosmicTextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    // Tactile Chunky Bubble Bars per App
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        apps.forEach { app ->
            val frac = if (limitMin > 0) (app.usageSeconds.toFloat() / (limitMin * 60f)).coerceIn(0f, 1f) else 0f
            val dotColor = brandColorForPackage(app.packageName, CosmicPrimary, CosmicSecondary)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = CosmicSurface,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                shadowElevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(app.displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CosmicTextPrimary)
                        }
                        Text(formatAppDuration(app.usageSeconds), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CosmicPrimary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier.fillMaxWidth().height(9.dp).clip(CircleShape),
                        color = dotColor,
                        trackColor = CosmicCardBorder.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }

    // Squishy Pill Action Capsules
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onNavigateToPuzzles,
            modifier = Modifier.weight(1f).height(52.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
        ) {
            Text("Play Puzzles", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimary)
        }
        Button(
            onClick = onNavigateToAbout,
            modifier = Modifier.weight(1f).height(52.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = CosmicSecondary)
        ) {
            Text("Updates & Share", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSecondary)
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        TextButton(onClick = onNavigateToCosmos) { Text("Cosmos Explorer", color = CosmicTextSecondary, fontSize = 12.sp) }
        TextButton(onClick = onNavigateToPermissions) { Text("Permissions", color = CosmicTextSecondary, fontSize = 12.sp) }
    }
}

// =========================================================================
// 10. BOREAL AURORA WAVE (AURORA_WAVE): Oscillating Horizon + Glass Waterfall
// =========================================================================
@Composable
private fun AuroraWaveDashboardContent(
    apps: List<AppUsageInfo>,
    limitMin: Int,
    totalUsedMin: Int,
    remainingMin: Int,
    resetTimerStr: String,
    isTrackingActive: Boolean,
    onNavigateToUsage: () -> Unit,
    onNavigateToPuzzles: () -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    val waveTransition = rememberInfiniteTransition(label = "aurora_wave")
    val phase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    val remFrac = if (limitMin > 0) (remainingMin.toFloat() / limitMin.toFloat()).coerceIn(0f, 1f) else 0f

    // Boreal Oscillating Horizon Card
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onNavigateToUsage() },
        shape = RoundedCornerShape(22.dp),
        color = CosmicCard.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, CosmicPrimary.copy(alpha = 0.45f))
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(166.dp)) {
            val wavePrimary = CosmicPrimary
            val waveSecondary = CosmicSecondary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val amp = 14f + 20f * remFrac
                for (band in 0..1) {
                    val p = Path()
                    val yBase = size.height * (0.64f + band * 0.12f)
                    p.moveTo(0f, size.height)
                    p.lineTo(0f, yBase)
                    var x = 0f
                    while (x <= size.width) {
                        val y = yBase + sin(x * 0.015f + phase + band * 1.3f) * amp
                        p.lineTo(x, y)
                        x += 12f
                    }
                    p.lineTo(size.width, size.height)
                    p.close()
                    drawPath(
                        path = p,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                (if (band == 0) wavePrimary else waveSecondary).copy(alpha = 0.28f),
                                Color.Transparent
                            )
                        )
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BOREAL FLUX HORIZON",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = CosmicPrimary
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isTrackingActive) CosmicPrimary.copy(alpha = 0.18f) else CosmicDanger.copy(alpha = 0.18f),
                        modifier = Modifier.clickable { onNavigateToPermissions() }
                    ) {
                        Text(
                            text = if (isTrackingActive) "SHIELD ACTIVE" else "ENABLE ACCESS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isTrackingActive) CosmicPrimary else CosmicDanger,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text("${remainingMin}m left", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = CosmicTextPrimary)
                        Text("${totalUsedMin}m used of ${limitMin}m daily cap", fontSize = 12.sp, color = CosmicTextSecondary)
                    }
                    Text("Reset ${resetTimerStr.ifBlank { "midnight" }}", fontSize = 11.sp, color = CosmicSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // 2-Column Split Waterfall for Monitored Apps
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        apps.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { app ->
                    val frac = if (limitMin > 0) (app.usageSeconds.toFloat() / (limitMin * 60f)).coerceIn(0f, 1f) else 0f
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, CosmicCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(app.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CosmicTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatAppDuration(app.usageSeconds), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = CosmicSecondary)
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                color = CosmicPrimary,
                                trackColor = CosmicCardBorder
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    // Aurora Action Pills
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onNavigateToPuzzles,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
        ) {
            Text("Puzzles +Time", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimary)
        }
        OutlinedButton(
            onClick = onNavigateToCosmos,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CosmicSecondary)
        ) {
            Text("Cosmos Archive", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CosmicSecondary)
        }
    }
    TextButton(onClick = onNavigateToAbout, modifier = Modifier.fillMaxWidth()) {
        Text("Check Updates & Share APK →", color = CosmicTextMuted, fontSize = 11.sp)
    }
}

// =========================================================================
// 11. GODZILLA VS KONG KO (KAIJU_CLASH): Full-Screen Realistic Storm Glass HUD
// =========================================================================
@Composable
private fun KaijuClashDashboardContent(
    apps: List<AppUsageInfo>,
    limitMin: Int,
    totalUsedMin: Int,
    remainingMin: Int,
    resetTimerStr: String,
    isTrackingActive: Boolean,
    onNavigateToUsage: () -> Unit,
    onNavigateToPuzzles: () -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    val remFrac = if (limitMin > 0) (remainingMin.toFloat() / limitMin.toFloat()).coerceIn(0f, 1f) else 0f

    // Spacer so full-screen Godzilla Slap art shows cleanly in upper viewport
    Spacer(modifier = Modifier.height(68.dp))

    // Translucent Obsidian Storm HUD Card
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onNavigateToUsage() },
        shape = RoundedCornerShape(16.dp),
        color = CosmicCard.copy(alpha = 0.78f),
        border = BorderStroke(1.2.dp, CosmicPrimary.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TITAN BOUNDARY • ATOMIC SHIELD",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp,
                    color = CosmicPrimary
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isTrackingActive) CosmicPrimary.copy(alpha = 0.2f) else CosmicDanger.copy(alpha = 0.24f),
                    modifier = Modifier.clickable { onNavigateToPermissions() }
                ) {
                    Text(
                        text = if (isTrackingActive) "SHIELD ARMED" else "ARM GUARD",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isTrackingActive) CosmicPrimary else CosmicDanger,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text("${remainingMin}m left", fontSize = 36.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text("${totalUsedMin}m spent of ${limitMin}m • Kong sleeps at 0m", fontSize = 11.sp, color = CosmicSecondary, fontWeight = FontWeight.Bold)
                }
                Text("Reset ${resetTimerStr.ifBlank { "12:00 AM" }}", fontSize = 11.sp, color = CosmicTextSecondary)
            }

            LinearProgressIndicator(
                progress = { remFrac },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                color = if (remainingMin <= 5) CosmicDanger else CosmicPrimary,
                trackColor = Color.White.copy(alpha = 0.16f)
            )
        }
    }

    // Translucent Storm App Cards
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        apps.forEach { app ->
            val frac = if (limitMin > 0) (app.usageSeconds.toFloat() / (limitMin * 60f)).coerceIn(0f, 1f) else 0f
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicSurface.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, CosmicCardBorder.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        Spacer(modifier = Modifier.height(5.dp))
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier.fillMaxWidth(0.82f).height(4.dp).clip(CircleShape),
                            color = CosmicSecondary,
                            trackColor = Color.White.copy(alpha = 0.15f)
                        )
                    }
                    Text(
                        text = formatAppDuration(app.usageSeconds),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = CosmicPrimary
                    )
                }
            }
        }
    }

    // Battle Action Row
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onNavigateToPuzzles,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
        ) {
            Text("Puzzles +Time", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Color(0xFF04141C))
        }
        OutlinedButton(
            onClick = onNavigateToCosmos,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CosmicSecondary)
        ) {
            Text("Cosmos Archive", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CosmicSecondary)
        }
    }
    TextButton(onClick = onNavigateToAbout, modifier = Modifier.fillMaxWidth()) {
        Text("Updates & Share APK →", color = CosmicTextSecondary, fontSize = 11.sp)
    }
}

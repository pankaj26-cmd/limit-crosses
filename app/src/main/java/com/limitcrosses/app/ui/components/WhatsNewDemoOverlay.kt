package com.limitcrosses.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limitcrosses.app.BuildConfig
import com.limitcrosses.app.ui.theme.*

private data class DemoFeatureSlide(
    val badge: String,
    val title: String,
    val description: String,
    val howItWorks: String,
    val icon: ImageVector
)

/**
 * Interactive "What's New" feature walkthrough automatically displayed on first open
 * whenever a new version of Limit Crosses is installed, and replayable from About.
 */
@Composable
fun WhatsNewDemoScreen(
    onTryUiSwitcher: (() -> Unit)? = null,
    onOpenAboutUpdates: (() -> Unit)? = null,
    onCompleteDemo: () -> Unit
) {
    val slides = remember {
        listOf(
            DemoFeatureSlide(
                badge = "WEEKLY SCORECARD & SOS • 1 OF 6",
                title = "Habit Scorecard, Heatmap & 5m SOS Pass",
                description = "View hours reclaimed weekly, your 24-hour peak-risk scroll heatmap, milestone badges, and a 1x/week Emergency 5-Min SOS Pass with Admin audit logging.",
                howItWorks = "Open Detailed Usage Telemetry anytime to check or share your Weekly Scorecard.",
                icon = Icons.Default.LocalFireDepartment
            ),
            DemoFeatureSlide(
                badge = "ANTI-BYPASS & UNFREEZE • 2 OF 6",
                title = "Security PIN/Fingerprint & In-App Unfreeze Request",
                description = "Lock optional app toggles, Bedtime Lock, and Sub-Caps behind a 4-digit PIN or Fingerprint, plus send live Unfreeze Requests from the Frozen screen straight to Admin.",
                howItWorks = "Enable Security PIN inside Settings, or tap Request Unfreeze when paused by Admin.",
                icon = Icons.Default.Bedtime
            ),
            DemoFeatureSlide(
                badge = "OPT-IN, SUB-CAPS & FLEX • 3 OF 6",
                title = "Per-App Sub-Caps, Opt-In Pool & Weekend Flex",
                description = "Core FB/IG/Snap stay guarded while YouTube, X, Reddit, Threads, TikTok & Chrome require your opt-in. Set per-app max ceilings inside your shared pool + Sat–Sun Weekend Flex (+15m).",
                howItWorks = "Flip extra apps ON/OFF or adjust per-app ceilings & Weekend Flex in Settings.",
                icon = Icons.Default.Tune
            ),
            DemoFeatureSlide(
                badge = "LIVE ALERTS & WIDGETS • 4 OF 6",
                title = "Countdown Alerts & Styled Home Widgets",
                description = "See real-time remaining minutes in your status bar, receive heads-up warnings at 10m, 5m & 1m left, and pin a Home Screen Widget styled to match your active UI theme.",
                howItWorks = "Long-press your home screen -> Widgets -> Limit Crosses to pin your live daily gauge.",
                icon = Icons.Default.NotificationsActive
            ),
            DemoFeatureSlide(
                badge = "INSTANT ONBOARDING • 5 OF 6",
                title = "QR Invite & User Sync Scanner",
                description = "Admins generate scannable QR codes right alongside LC-XXXX invite codes, and users can join or sync instantly via Camera scan or Gallery QR photo.",
                howItWorks = "No manual typing needed — tap 'Scan Invite QR' during signup or 'Show Sync QR' in Settings.",
                icon = Icons.Default.QrCodeScanner
            ),
            DemoFeatureSlide(
                badge = "THEMES & ADMIN BONUS • 6 OF 6",
                title = "11 Switchable UIs + Realistic Godzilla vs Kong KO",
                description = "Includes full-screen Godzilla Slap & sleeping Kong blackout theme alongside Nothing OS Glyph, Arcade 8-Bit, E-Ink Kindle, Liquid Clay, Boreal Aurora, Bento, Spatial, Zen, Cockpit, and Swiss.",
                howItWorks = "Try switching live themes or simulating an Admin bonus below right now!",
                icon = Icons.Default.Palette
            )
        )
    }

    var currentIndex by remember { mutableStateOf(0) }
    var simulatedBonusMin by remember { mutableStateOf(60) }
    val currentStyle = LocalUiStyle.current
    val styleChanger = LocalUiStyleChanger.current
    val slide = slides[currentIndex]

    Scaffold(
        containerColor = Color.Transparent
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CosmicPrimary.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, CosmicPrimary.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "WHAT'S NEW IN v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CosmicPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                TextButton(onClick = onCompleteDemo) {
                    Text("Skip Tour", color = CosmicTextSecondary, fontWeight = FontWeight.SemiBold)
                }
            }

            // Interactive Feature Showcase Card
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(styleCornerRadius(currentStyle)),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, CosmicCardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier.size(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = CosmicPrimary.copy(alpha = 0.2f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = slide.icon,
                                        contentDescription = null,
                                        tint = CosmicPrimary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = slide.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = CosmicSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = CosmicTextPrimary
                        )

                        Text(
                            text = slide.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CosmicTextSecondary,
                            lineHeight = 20.sp
                        )

                        HorizontalDivider(color = CosmicCardBorder)

                        Text(
                            text = "Interactive Demo:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CosmicPrimary
                        )

                        Text(
                            text = slide.howItWorks,
                            style = MaterialTheme.typography.bodySmall,
                            color = CosmicTextMuted,
                            lineHeight = 18.sp
                        )

                        // Per-Slide Interactive Mini Sandbox
                        when (currentIndex) {
                            1 -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CosmicSurface,
                                    border = BorderStroke(1.dp, CosmicSecondary.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                "Preset Blackout Schedules + Instant Admin Freeze",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = CosmicTextPrimary
                                            )
                                            Text(
                                                "Sleep 10:30 PM–6:30 AM • Study 2–5 PM • Remote Sync",
                                                fontSize = 11.sp,
                                                color = CosmicSecondary
                                            )
                                        }
                                        Icon(Icons.Default.AcUnit, contentDescription = null, tint = CosmicDanger, modifier = Modifier.size(22.dp))
                                    }
                                }
                            }

                            2 -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CosmicSurface,
                                    border = BorderStroke(1.dp, CosmicSecondary.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Core Mandatory: Facebook • Instagram • Snapchat", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CosmicPrimary)
                                        Text("Optional Opt-In: YouTube • X • Reddit • Threads • TikTok • Chrome", fontSize = 11.sp, color = CosmicTextSecondary)
                                    }
                                }
                            }

                            5 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    // Live UI Style Tap Switcher right inside What's New
                                    AppUiStyle.entries.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { st ->
                                                val active = st == currentStyle
                                                FilterChip(
                                                    selected = active,
                                                    onClick = { styleChanger(st) },
                                                    label = {
                                                        Text(
                                                            st.title,
                                                            fontSize = 11.sp,
                                                            maxLines = 1
                                                        )
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = CosmicPrimary,
                                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    val totalSimulatedCap = 45 + simulatedBonusMin
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = CosmicSurface,
                                        border = BorderStroke(1.dp, CosmicSuccess.copy(alpha = 0.6f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Admin Bonus Demo: 45m + ${simulatedBonusMin}m", fontSize = 11.sp, color = CosmicTextSecondary)
                                                Text("= $totalSimulatedCap min", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = CosmicSuccess)
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(15, 30, 60, 120).forEach { mins ->
                                                    val sel = simulatedBonusMin == mins
                                                    OutlinedButton(
                                                        onClick = { simulatedBonusMin = mins },
                                                        modifier = Modifier.weight(1f).height(32.dp),
                                                        contentPadding = PaddingValues(0.dp),
                                                        shape = RoundedCornerShape(8.dp),
                                                        border = BorderStroke(1.dp, if (sel) CosmicSuccess else CosmicCardBorder),
                                                        colors = ButtonDefaults.outlinedButtonColors(
                                                            containerColor = if (sel) CosmicSuccess.copy(alpha = 0.2f) else CosmicCard,
                                                            contentColor = if (sel) CosmicSuccess else CosmicTextPrimary
                                                        )
                                                    ) {
                                                        Text(if (mins == 120) "+2h" else "+${mins}m", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (onTryUiSwitcher != null) {
                                        TextButton(onClick = onTryUiSwitcher) {
                                            Text("Open Full 6-UI Preview Gallery →", color = CosmicSecondary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (onOpenAboutUpdates != null) {
                                        OutlinedButton(
                                            onClick = {
                                                onCompleteDemo()
                                                onOpenAboutUpdates()
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, CosmicSecondary)
                                        ) {
                                            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp), tint = CosmicSecondary)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Open About, Check Updates & Share APK →", color = CosmicSecondary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Stepper Dots & Navigation Buttons
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    slides.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(8.dp)
                                .width(if (idx == currentIndex) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (idx == currentIndex) CosmicPrimary else CosmicCardBorder)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentIndex > 0) {
                        OutlinedButton(
                            onClick = { currentIndex-- },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CosmicCardBorder)
                        ) {
                            Text("Previous", color = CosmicTextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Button(
                        onClick = {
                            if (currentIndex < slides.lastIndex) {
                                currentIndex++
                            } else {
                                onCompleteDemo()
                            }
                        },
                        modifier = Modifier.weight(1.5f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
                    ) {
                        Text(
                            text = if (currentIndex < slides.lastIndex) "Next Feature →" else "Got It, Let's Start!",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

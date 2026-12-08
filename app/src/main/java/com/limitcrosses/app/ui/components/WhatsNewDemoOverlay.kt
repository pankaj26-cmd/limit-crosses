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
                badge = "UI OVERHAUL • 1 OF 4",
                title = "6 Switchable App UIs + Nothing OS Style",
                description = "Transform the entire app into Bento Chrono-Grid, Spatial Horizon, Zen Mandala, Cyber Cockpit HUD, Swiss 45-Dot Matrix, or Nothing OS Glyph.",
                howItWorks = "Tap any style below right now to preview it live, or switch anytime on app open and in Settings.",
                icon = Icons.Default.Palette
            ),
            DemoFeatureSlide(
                badge = "LAUNCH EXPERIENCE • 2 OF 4",
                title = "Dynamic 2.5s Stylized Opening Animation",
                description = "Every app launch opens with a smooth 2.5-second animated intro tailored automatically to whichever UI style you chose last.",
                howItWorks = "Whether you pick Nothing OS Glyph rings, Bento tiles, or Cyber Radar, your opening animation matches your vibe.",
                icon = Icons.Default.AutoAwesome
            ),
            DemoFeatureSlide(
                badge = "ADMIN POWER • 3 OF 4",
                title = "Admin Can Extend Time Up to 2 Hours (120 Min)",
                description = "Administrators can now directly extend any managed user's daily social allowance by up to +120 minutes (2 full hours) right from the Admin Console.",
                howItWorks = "Tap the presets below to simulate how extra time stacks cleanly onto your remaining daily budget until midnight.",
                icon = Icons.Default.MoreTime
            ),
            DemoFeatureSlide(
                badge = "UPDATES & SHARING • 4 OF 4",
                title = "In-App Self-Updates & Direct APK Share",
                description = "Check for future updates inside About & Updates, download & install directly inside the app, or share your installed APK over WhatsApp, Quick Share & Bluetooth.",
                howItWorks = "Whenever future updates install, this interactive walkthrough opens automatically once to demo the new tools!",
                icon = Icons.Default.SystemUpdate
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
                            0 -> {
                                // Live UI Style Tap Switcher right inside What's New
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    if (onTryUiSwitcher != null) {
                                        TextButton(onClick = onTryUiSwitcher) {
                                            Text("Open Full 6-UI Preview Gallery →", color = CosmicSecondary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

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
                                                "Active Opening Animation",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = CosmicTextPrimary
                                            )
                                            Text(
                                                "Currently paired with: ${currentStyle.title}",
                                                fontSize = 11.sp,
                                                color = CosmicSecondary
                                            )
                                        }
                                        Icon(Icons.Default.PlayCircle, contentDescription = null, tint = CosmicPrimary, modifier = Modifier.size(28.dp))
                                    }
                                }
                            }

                            2 -> {
                                // Interactive 2-hour extension simulator
                                val totalSimulatedCap = 45 + simulatedBonusMin
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CosmicSurface,
                                    border = BorderStroke(1.dp, CosmicSuccess.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Base 45m + Admin +${simulatedBonusMin}m", fontSize = 12.sp, color = CosmicTextSecondary)
                                            Text("= $totalSimulatedCap min total", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = CosmicSuccess)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(15, 30, 60, 120).forEach { mins ->
                                                val sel = simulatedBonusMin == mins
                                                OutlinedButton(
                                                    onClick = { simulatedBonusMin = mins },
                                                    modifier = Modifier.weight(1f).height(34.dp),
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
                            }

                            3 -> {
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

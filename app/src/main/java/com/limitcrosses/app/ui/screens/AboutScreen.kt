package com.limitcrosses.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.SendToMobile
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.limitcrosses.app.R
import com.limitcrosses.app.platform.update.UpdateState
import com.limitcrosses.app.platform.update.UpdateVersionParser
import com.limitcrosses.app.ui.components.PankajYadavFooter
import com.limitcrosses.app.ui.theme.*
import com.limitcrosses.app.ui.viewmodel.AboutViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    aboutViewModel: AboutViewModel,
    onBack: () -> Unit,
    onReplayWhatsNewDemo: () -> Unit = {},
    onNavigateToPrivacy: () -> Unit = {}
) {
    val updateState by aboutViewModel.updateState.collectAsState()
    val shareState by aboutViewModel.shareState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Check automatically on first arrival if idle
    LaunchedEffect(Unit) {
        if (updateState is UpdateState.Idle) {
            aboutViewModel.checkForUpdates()
        }
    }

    // Re-check install permission automatically when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                aboutViewModel.onResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(shareState.shareMessage, shareState.shareError) {
        shareState.shareMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            aboutViewModel.clearShareFeedback()
        }
        shareState.shareError?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            aboutViewModel.clearShareFeedback()
        }
    }

    Scaffold(
        containerColor = CosmicBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.about_title),
                        color = CosmicTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = CosmicTextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CosmicBackground)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. App Identity & Current Version Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        modifier = Modifier.size(68.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = CosmicPrimary.copy(alpha = 0.2f),
                        border = BorderStroke(1.5.dp, CosmicPrimary)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.HourglassTop,
                                contentDescription = stringResource(R.string.app_name),
                                tint = CosmicSecondary,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = CosmicTextPrimary
                    )

                    Text(
                        text = stringResource(R.string.about_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = CosmicTextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CosmicPrimary.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, CosmicPrimary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "v${aboutViewModel.currentVersionName} (Build ${aboutViewModel.currentVersionCode})",
                                style = MaterialTheme.typography.labelMedium,
                                color = CosmicPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CosmicSurface,
                            border = BorderStroke(1.dp, CosmicCardBorder)
                        ) {
                            Text(
                                text = aboutViewModel.installedApkSizeFormatted,
                                style = MaterialTheme.typography.labelMedium,
                                color = CosmicTextSecondary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 2. Direct In-App Update Engine Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = CosmicCard,
                border = BorderStroke(
                    1.dp,
                    if (updateState is UpdateState.UpdateAvailable ||
                        updateState is UpdateState.ReadyToInstall ||
                        updateState is UpdateState.NeedsInstallPermission
                    ) CosmicSuccess else CosmicCardBorder
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = null,
                            tint = CosmicSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.about_update_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CosmicTextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.about_update_section_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = CosmicTextSecondary,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    when (val state = updateState) {
                        is UpdateState.Idle -> {
                            Text(
                                text = "Installed: v${aboutViewModel.currentVersionName}. Tap below to check GitHub for new enhancements.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CosmicTextMuted
                            )
                        }

                        is UpdateState.Checking -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = CosmicSecondary
                                )
                                Text(
                                    text = stringResource(R.string.about_checking_updates),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CosmicSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        is UpdateState.UpToDate -> {
                            val timeStr = remember(state.checkedAtEpochMs) {
                                SimpleDateFormat("hh:mm a", Locale.getDefault())
                                    .format(Date(state.checkedAtEpochMs))
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CosmicSuccess.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, CosmicSuccess.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = CosmicSuccess,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "You're on the latest version (v${state.currentVersionName})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = CosmicSuccess
                                        )
                                        Text(
                                            text = "Last checked at $timeStr",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CosmicTextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        is UpdateState.UpdateAvailable -> {
                            val rel = state.release
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CosmicSuccess.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, CosmicSuccess),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "New Version Available: v${rel.versionName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = CosmicSuccess
                                        )
                                        if (rel.apkSizeBytes > 0L) {
                                            Text(
                                                text = UpdateVersionParser.formatBytes(rel.apkSizeBytes),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CosmicTextSecondary
                                            )
                                        }
                                    }
                                    if (rel.releaseNotes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = rel.releaseNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CosmicTextPrimary,
                                            lineHeight = 18.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    if (rel.apkDownloadUrl.isNotBlank()) {
                                        Button(
                                            onClick = { aboutViewModel.downloadAndInstall(rel) },
                                            modifier = Modifier.fillMaxWidth().height(44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = CosmicSuccess)
                                        ) {
                                            Icon(
                                                Icons.Default.Download,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Download & Install v${rel.versionName}",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rel.releasePageUrl)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(intent)
                                            },
                                            modifier = Modifier.fillMaxWidth().height(42.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, CosmicSuccess),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicSuccess)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Open Release on GitHub", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        is UpdateState.Downloading -> {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Downloading v${state.release.versionName}...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = CosmicSecondary
                                    )
                                    Text(
                                        text = "${state.progressPercent}%",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = CosmicPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp),
                                    color = CosmicSecondary,
                                    trackColor = CosmicSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val dlStr = UpdateVersionParser.formatBytes(state.downloadedBytes)
                                val totStr = if (state.totalBytes > 0L) UpdateVersionParser.formatBytes(state.totalBytes) else "..."
                                Text(
                                    text = "$dlStr / $totStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CosmicTextMuted
                                )
                            }
                        }

                        is UpdateState.NeedsInstallPermission -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CosmicWarning.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, CosmicWarning),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Update Downloaded — One-Time Install Permission Needed",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CosmicWarning
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Android requires enabling \"Allow from this source\" once so Limit Crosses can install v${state.release.versionName} directly.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CosmicTextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = { aboutViewModel.openInstallPermissionSettings() },
                                        modifier = Modifier.fillMaxWidth().height(42.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CosmicWarning)
                                    ) {
                                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Allow Direct Installs in Settings", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        is UpdateState.ReadyToInstall -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CosmicSuccess.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, CosmicSuccess),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "v${state.release.versionName} is Ready to Install!",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CosmicSuccess
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { aboutViewModel.installPreparedApk() },
                                        modifier = Modifier.fillMaxWidth().height(44.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CosmicSuccess)
                                    ) {
                                        Icon(Icons.Default.InstallMobile, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Install v${state.release.versionName} Now", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        is UpdateState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CosmicDanger.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, CosmicDanger.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = CosmicDanger, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CosmicDanger
                                    )
                                }
                            }
                        }
                    }

                    if (updateState !is UpdateState.Checking && updateState !is UpdateState.Downloading) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { aboutViewModel.checkForUpdates() },
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CosmicSecondary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicSecondary)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.about_btn_check_updates),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // 3. Share Installed App APK Directly Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CosmicPrimary.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = CosmicPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.about_share_apk_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CosmicTextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.about_share_apk_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = CosmicTextSecondary,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { aboutViewModel.shareCurrentApk() },
                        enabled = !shareState.isPreparingApkShare,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
                    ) {
                        if (shareState.isPreparingApkShare) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Preparing APK File...",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.SendToMobile,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Share App APK (v${aboutViewModel.currentVersionName})",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            // 4. Key App Highlights & Author Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = CosmicSurface,
                border = BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "About Limit Crosses",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CosmicTextPrimary
                    )
                    FeatureBullet("Unified 0–45 min combined daily allowance across Facebook, Instagram & Snapchat.")
                    FeatureBullet("1,000+ cognitive STEM & logic puzzles before requesting extra screen time.")
                    FeatureBullet("Zero-Accessibility architecture: clean Play Protect compliance using UsageStatsManager.")
                    FeatureBullet("Multi-device Admin governance, audit logging, and midnight local resets.")
                    FeatureBullet("Offline-first Learn Cosmos astronomy library powered by NASA & ESA citations.")

                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = CosmicCardBorder)
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(UpdateVersionParser.GITHUB_REPO_URL)
                                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f).height(40.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CosmicSecondary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicSecondary)
                        ) {
                            Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("GitHub Repo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onNavigateToPrivacy,
                            modifier = Modifier.weight(1f).height(40.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CosmicCardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicTextPrimary)
                        ) {
                            Icon(Icons.Default.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Privacy Policy", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    OutlinedButton(
                        onClick = onReplayWhatsNewDemo,
                        modifier = Modifier.fillMaxWidth().height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CosmicPrimary.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicPrimary)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Replay \"What's New\" Feature Demo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            PankajYadavFooter(detailed = true)

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun FeatureBullet(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = CosmicSuccess,
            modifier = Modifier.size(16.dp).padding(top = 2.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = CosmicTextSecondary,
            lineHeight = 18.sp
        )
    }
}

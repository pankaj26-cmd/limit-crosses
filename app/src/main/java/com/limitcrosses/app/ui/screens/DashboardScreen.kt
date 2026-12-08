package com.limitcrosses.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limitcrosses.app.R
import com.limitcrosses.app.core.model.UserRole
import com.limitcrosses.app.ui.components.PankajYadavFooter
import com.limitcrosses.app.ui.theme.*
import com.limitcrosses.app.ui.viewmodel.AuthViewModel
import com.limitcrosses.app.ui.viewmodel.DashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    dashboardViewModel: DashboardViewModel,
    authViewModel: AuthViewModel,
    onNavigateToUsage: () -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAbout: () -> Unit = {},
    onNavigateToAdmin: () -> Unit,
    onNavigateToPuzzles: () -> Unit,
    onNavigateToLimitReached: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onLoggedOut: () -> Unit
) {
    val context = LocalContext.current
    val usageReport by dashboardViewModel.usageState.collectAsState()
    val authState by authViewModel.uiState.collectAsState()
    val resetTimerStr by dashboardViewModel.resetTimeFormatted.collectAsState()
    val activeBonusMinutes by dashboardViewModel.activeBonusMinutes.collectAsState()
    val pendingRequestMinutes by dashboardViewModel.pendingRequestMinutes.collectAsState()

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showRestrictedSettingsGuide by remember { mutableStateOf(false) }
    val currentUiStyle = LocalUiStyle.current

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    dashboardViewModel.setDashboardVisible(true)
                    dashboardViewModel.manualRefresh()
                }
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> {
                    dashboardViewModel.setDashboardVisible(false)
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            dashboardViewModel.setDashboardVisible(false)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Trigger LimitReachedScreen if limit is exhausted
    LaunchedEffect(usageReport?.isLimitReached) {
        if (usageReport?.isLimitReached == true) {
            onNavigateToLimitReached()
        }
    }

    Scaffold(
        containerColor = CosmicBackground,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = CosmicTextPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CosmicPrimary.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, CosmicPrimary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = stringResource(R.string.best_effort_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = CosmicSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { dashboardViewModel.manualRefresh() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            tint = CosmicTextPrimary
                        )
                    }
                    if (authState.currentUser?.role == UserRole.ADMIN) {
                        IconButton(onClick = onNavigateToAdmin) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = stringResource(R.string.nav_admin),
                                tint = CosmicSecondary
                            )
                        }
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.nav_settings),
                            tint = CosmicTextPrimary
                        )
                    }
                    // Prominent Sign Out Button in Top Bar
                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = stringResource(R.string.action_logout),
                            tint = CosmicDanger
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CosmicBackground)
            )
        },
        floatingActionButton = {
            if (currentUiStyle == AppUiStyle.SPATIAL) {
                ExtendedFloatingActionButton(
                    onClick = onNavigateToPuzzles,
                    containerColor = CosmicPrimary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Default.Extension, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Puzzles +Time", fontWeight = FontWeight.Bold)
                }
            }
        },
        bottomBar = {
            if (currentUiStyle != AppUiStyle.SPATIAL) {
                Surface(
                    color = if (currentUiStyle == AppUiStyle.ZEN || currentUiStyle == AppUiStyle.NOTHING_OS || currentUiStyle == AppUiStyle.KAIJU_CLASH) {
                        CosmicSurface.copy(alpha = 0.88f)
                    } else {
                        CosmicSurface
                    },
                    shape = when (currentUiStyle) {
                        AppUiStyle.ZEN, AppUiStyle.NOTHING_OS, AppUiStyle.NEUMORPHIC -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        AppUiStyle.SWISS, AppUiStyle.E_INK_PAPER, AppUiStyle.RETRO_PIXEL -> RoundedCornerShape(0.dp)
                        else -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                    },
                    border = BorderStroke(1.dp, CosmicCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            Triple("Home", Icons.Default.Home, {}),
                            Triple("Puzzles", Icons.Default.Extension, onNavigateToPuzzles),
                            Triple("Cosmos", Icons.Default.Public, onNavigateToCosmos),
                            Triple("About", Icons.Default.Info, onNavigateToAbout)
                        ).forEachIndexed { idx, (label, icon, action) ->
                            val isActive = idx == 0
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { action() }
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (currentUiStyle == AppUiStyle.SWISS || currentUiStyle == AppUiStyle.NOTHING_OS || currentUiStyle == AppUiStyle.RETRO_PIXEL || currentUiStyle == AppUiStyle.E_INK_PAPER) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isActive) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(CosmicPrimary)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                        }
                                        Text(
                                            text = label.uppercase(),
                                            fontSize = 11.sp,
                                            fontWeight = if (isActive) FontWeight.Black else FontWeight.SemiBold,
                                            color = if (isActive) CosmicTextPrimary else CosmicTextMuted
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isActive) CosmicPrimary else CosmicTextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = label,
                                        fontSize = 10.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isActive) CosmicPrimary else CosmicTextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Logged in User Bar
            val user = authState.currentUser
            if (user != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = CosmicSurface,
                    border = BorderStroke(1.dp, CosmicCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(CosmicPrimary, CosmicSecondary)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = user.fullName.take(1).uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = user.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CosmicTextPrimary
                                )
                                Text(
                                    text = user.email,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CosmicTextSecondary
                                )
                            }
                        }

                        // Logout Pill
                        OutlinedButton(
                            onClick = { showLogoutDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, CosmicDanger.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicDanger)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_logout),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Administrator Granted Time Banner (Requirement 10)
            if (activeBonusMinutes > 0) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = CosmicSuccess.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, CosmicSuccess)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = CosmicSuccess,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "+$activeBonusMinutes minutes granted by your Administrator",
                                fontWeight = FontWeight.Bold,
                                color = CosmicTextPrimary,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "This extra time has been added to your daily allowance by your Administrator.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CosmicTextSecondary
                            )
                        }
                    }
                }
            }

            // Pending Extension Banner
            if (pendingRequestMinutes != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = CosmicWarning.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, CosmicWarning)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = null,
                            tint = CosmicWarning,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Extension Request Pending: +$pendingRequestMinutes min",
                                fontWeight = FontWeight.Bold,
                                color = CosmicTextPrimary,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Awaiting review by your Administrator. You will be credited once approved.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CosmicTextSecondary
                            )
                        }
                    }
                }
            }
            if (usageReport?.trackingActive != true) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = CosmicDanger.copy(alpha = 0.12f),
                    border = BorderStroke(1.5.dp, CosmicDanger.copy(alpha = 0.8f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = CosmicDanger.copy(alpha = 0.25f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = CosmicDanger,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tracking Inactive — Usage Access Needed",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CosmicTextPrimary
                                )
                                Text(
                                    text = "Android requires Usage Access to enforce daily social limits.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CosmicTextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Explanatory note for Android 13+ restricted settings
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CosmicSurface.copy(alpha = 0.8f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "⚠️ Is the toggle disabled or greyed out in Phone Settings?",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = CosmicWarning
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "On Android 13+, sideloaded apps require one-time approval. Tap 'Unlock in App Info' below, tap the 3 dots (⋮) in the top right, and choose 'Allow restricted settings'.",
                                    fontSize = 11.sp,
                                    color = CosmicTextSecondary,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    openUsageSettings(context)
                                },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
                            ) {
                                Text(text = "Open Usage Access", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    openAppDetailsSettings(context)
                                    showRestrictedSettingsGuide = true
                                },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CosmicSecondary),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicSecondary)
                            ) {
                                Text(text = "Unlock in App Info", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { showRestrictedSettingsGuide = true }) {
                                Icon(Icons.Default.HelpOutline, contentDescription = null, modifier = Modifier.size(14.dp), tint = CosmicSecondary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Step-by-step unlock guide", fontSize = 11.sp, color = CosmicSecondary)
                            }
                            TextButton(onClick = onNavigateToPermissions) {
                                Text("All Permissions Checklist →", fontSize = 11.sp, color = CosmicTextSecondary)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            } else {
                // Tracking Active Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CosmicSuccess.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, CosmicSuccess.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(CosmicSuccess)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.dash_tracking_active_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = CosmicSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Style-Aware Adaptive Dashboard Body (6 Distinct UI Architectures)
            StyledDashboardBody(
                uiStyle = currentUiStyle,
                report = usageReport,
                activeBonusMinutes = activeBonusMinutes,
                pendingRequestMinutes = pendingRequestMinutes,
                resetTimerStr = resetTimerStr,
                isTrackingActive = usageReport?.trackingActive == true,
                onNavigateToUsage = onNavigateToUsage,
                onNavigateToPuzzles = onNavigateToPuzzles,
                onNavigateToCosmos = onNavigateToCosmos,
                onNavigateToPermissions = onNavigateToPermissions,
                onNavigateToAbout = onNavigateToAbout,
                onNavigateToLimitReached = onNavigateToLimitReached
            )

            // CREATOR FOOTER: Pankaj Yadav (Bug 4 Fix)
            Spacer(modifier = Modifier.height(16.dp))
            PankajYadavFooter(detailed = true)
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    // SIGN OUT CONFIRMATION DIALOG (Bug 2 Fix)
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.dialog_sign_out_title),
                    fontWeight = FontWeight.Bold,
                    color = CosmicTextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_sign_out_message),
                    color = CosmicTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        authViewModel.logout {
                            onLoggedOut()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CosmicDanger)
                ) {
                    Text(
                        text = stringResource(R.string.action_logout),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(text = stringResource(R.string.action_cancel), color = CosmicTextSecondary)
                }
            },
            containerColor = CosmicCard,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // RESTRICTED SETTINGS GUIDE DIALOG (Bug 1 Fix)
    if (showRestrictedSettingsGuide) {
        AlertDialog(
            onDismissRequest = { showRestrictedSettingsGuide = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LockOpen, contentDescription = null, tint = CosmicSecondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Unlock Restricted Settings",
                        fontWeight = FontWeight.Bold,
                        color = CosmicTextPrimary
                    )
                }
            },
            text = {
                Column {
                    Text(
                        text = "On Android 13+ (Pixel, Samsung, Xiaomi, etc.), Android disables sensitive permissions for sideloaded APKs until unlocked:",
                        style = MaterialTheme.typography.bodySmall,
                        color = CosmicTextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CosmicSurface,
                        border = BorderStroke(1.dp, CosmicCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = "1. Tap 'Open App Info' below.", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CosmicTextPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "2. Tap the 3 dots (⋮) in the top-right corner.", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CosmicTextPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "3. Select 'Allow restricted settings' & confirm PIN.", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CosmicTextPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "4. Return to Limit Crosses & turn ON Usage Access.", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CosmicSuccess)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestrictedSettingsGuide = false
                        openAppDetailsSettings(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CosmicSecondary)
                ) {
                    Text(text = "Open App Info", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestrictedSettingsGuide = false }) {
                    Text(text = "Close", color = CosmicTextSecondary)
                }
            },
            containerColor = CosmicCard,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

private fun openUsageSettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:" + context.packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        val fallback = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(fallback)
    }
}

private fun openAppDetailsSettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:" + context.packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        val fallback = Intent(Settings.ACTION_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(fallback)
    }
}

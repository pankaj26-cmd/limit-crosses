package com.limitcrosses.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limitcrosses.app.R
import com.limitcrosses.app.core.model.FocusPolicyEvaluator
import com.limitcrosses.app.core.model.FocusScheduleConfig
import com.limitcrosses.app.core.model.MonitoredAppCatalog
import com.limitcrosses.app.core.model.UserRole
import com.limitcrosses.app.data.remote.CloudSyncRelayHelper
import com.limitcrosses.app.platform.update.UpdateState
import com.limitcrosses.app.ui.components.DeviceSetupGuideDialog
import com.limitcrosses.app.ui.components.PinChallengeDialog
import com.limitcrosses.app.ui.components.ScannableQrCodeCard
import com.limitcrosses.app.ui.theme.*
import com.limitcrosses.app.ui.viewmodel.AboutViewModel
import com.limitcrosses.app.ui.viewmodel.AuthViewModel
import com.limitcrosses.app.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settingsViewModel: SettingsViewModel,
    authViewModel: AuthViewModel,
    aboutViewModel: AboutViewModel,
    onBack: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onLoggedOut: () -> Unit,
    onAccountDeleted: () -> Unit
) {
    val uiState by settingsViewModel.uiState.collectAsState()
    val updateState by aboutViewModel.updateState.collectAsState()
    val shareState by aboutViewModel.shareState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    var showDeviceGuideDialog by remember { mutableStateOf(false) }
    var showRegistrationQrDialog by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var newPinInput by remember { mutableStateOf("") }
    var pendingProtectedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun runWithPinGuard(action: () -> Unit) {
        if (uiState.isPinLockEnabled) {
            pendingProtectedAction = action
        } else {
            action()
        }
    }

    Scaffold(
        containerColor = CosmicBackground,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title), color = CosmicTextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = CosmicTextPrimary)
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
                .padding(16.dp)
        ) {
            // Profile Card
            Text(
                text = stringResource(R.string.settings_section_profile),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CosmicTextPrimary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = androidx.compose.foundation.BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = uiState.currentUser?.fullName ?: "User",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = CosmicTextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = uiState.currentUser?.email ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CosmicTextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Role: ${uiState.currentUser?.role?.name ?: "USER"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CosmicSecondary
                    )

                    val handles = uiState.currentUser?.socialHandles
                    if (handles?.facebook != null || handles?.instagram != null || handles?.snapchat != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = CosmicCardBorder)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "Linked Display Handles:", style = MaterialTheme.typography.labelSmall, color = CosmicTextMuted)
                        handles.facebook?.let { Text(text = "FB: $it", style = MaterialTheme.typography.bodyMedium, color = CosmicTextSecondary) }
                        handles.instagram?.let { Text(text = "IG: $it", style = MaterialTheme.typography.bodyMedium, color = CosmicTextSecondary) }
                        handles.snapchat?.let { Text(text = "SC: $it", style = MaterialTheme.typography.bodyMedium, color = CosmicTextSecondary) }
                    }

                    if (uiState.currentUser?.role == UserRole.USER) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val user = uiState.currentUser ?: return@OutlinedButton
                                    val syncCode = CloudSyncRelayHelper.generateOfflineSyncCode(
                                        user = user,
                                        inviteCode = user.registeredViaInviteCode ?: "LC-UNIVERSAL",
                                        limitMinutes = 30
                                    )
                                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(syncCode))
                                    android.widget.Toast.makeText(context, "Registration code copied! Share with your Admin.", android.widget.Toast.LENGTH_LONG).show()
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CosmicSecondary),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicSecondary),
                                modifier = Modifier.weight(1f).height(38.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy Code", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { showRegistrationQrDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary),
                                modifier = Modifier.weight(1f).height(38.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.QrCode2, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Show Sync QR", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Language Selection
            Text(
                text = stringResource(R.string.settings_section_language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CosmicTextPrimary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = androidx.compose.foundation.BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = uiState.currentLanguage == "en",
                        onClick = { settingsViewModel.setLanguage("en") },
                        label = { Text(stringResource(R.string.settings_lang_en)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CosmicPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = CosmicSurface,
                            labelColor = CosmicTextSecondary
                        )
                    )
                    FilterChip(
                        selected = uiState.currentLanguage == "hi",
                        onClick = { settingsViewModel.setLanguage("hi") },
                        label = { Text(stringResource(R.string.settings_lang_hi)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CosmicPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = CosmicSurface,
                            labelColor = CosmicTextSecondary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Theme & Cosmos Appearance Selection
            Text(
                text = stringResource(R.string.settings_section_theme),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CosmicTextPrimary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = androidx.compose.foundation.BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.currentThemeMode == "SYSTEM",
                        onClick = { settingsViewModel.setThemeMode("SYSTEM") },
                        label = { Text("📱 " + stringResource(R.string.settings_theme_system)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CosmicPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = CosmicSurface,
                            labelColor = CosmicTextSecondary
                        )
                    )
                    FilterChip(
                        selected = uiState.currentThemeMode == "DARK",
                        onClick = { settingsViewModel.setThemeMode("DARK") },
                        label = { Text("🌙 " + stringResource(R.string.settings_theme_dark)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CosmicPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = CosmicSurface,
                            labelColor = CosmicTextSecondary
                        )
                    )
                    FilterChip(
                        selected = uiState.currentThemeMode == "LIGHT",
                        onClick = { settingsViewModel.setThemeMode("LIGHT") },
                        label = { Text("☀️ " + stringResource(R.string.settings_theme_light)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CosmicPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = CosmicSurface,
                            labelColor = CosmicTextSecondary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // App UI Architecture Switcher (All 10 UIs + Nothing OS Style)
            Text(
                text = "App UI Layout & Style (${AppUiStyle.entries.size} Designs)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CosmicTextPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Switch between all ${AppUiStyle.entries.size} unique UI designs anytime. Also controls the 2.5s opening animation on next launch.",
                style = MaterialTheme.typography.bodySmall,
                color = CosmicTextSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))

            val activeUiStyle = AppUiStyle.fromId(uiState.currentUiStyle)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppUiStyle.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { styleOption ->
                            com.limitcrosses.app.ui.components.UiStylePreviewCard(
                                style = styleOption,
                                isSelected = styleOption == activeUiStyle,
                                modifier = Modifier.weight(1f),
                                onClick = { settingsViewModel.setUiStyle(styleOption.id) }
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Choose UI on every app open",
                            fontWeight = FontWeight.SemiBold,
                            color = CosmicTextPrimary,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Show the UI picker screen right after the launch animation.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CosmicTextMuted
                        )
                    }
                    Switch(
                        checked = uiState.showUiPickerOnLaunch,
                        onCheckedChange = { settingsViewModel.setShowUiPickerOnLaunch(it) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Monitored Apps & Optional Opt-In Controls (Feature 3)
            Text(
                text = "Monitored Apps & Opt-In Pool",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CosmicTextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Core 3 apps stay strictly protected. Toggle extra distracting apps below to choose whether you want Limit Crosses to restrict them.",
                style = MaterialTheme.typography.labelSmall,
                color = CosmicTextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "CORE RESTRICTED APPS (ALWAYS MONITORED)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CosmicPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonitoredAppCatalog.CORE_APPS.forEach { coreApp ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CosmicPrimary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, CosmicPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = CosmicPrimary, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = coreApp.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CosmicTextPrimary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = CosmicCardBorder)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "OPTIONAL EXTRA APPS (YOUR CHOICE TO RESTRICT)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CosmicSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    MonitoredAppCatalog.OPTIONAL_APPS.forEachIndexed { idx, optApp ->
                        val isRestricted = optApp.packageName in uiState.optedInOptionalApps
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = optApp.displayName,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CosmicTextPrimary,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (isRestricted) "Included in daily quota & blocker" else "Unrestricted — tap to opt in",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isRestricted) CosmicSecondary else CosmicTextMuted
                                )
                            }
                            Switch(
                                checked = isRestricted,
                                onCheckedChange = { checked ->
                                    if (!checked && uiState.isPinLockEnabled) {
                                        runWithPinGuard { settingsViewModel.setOptionalPackageRestricted(optApp.packageName, false) }
                                    } else {
                                        settingsViewModel.setOptionalPackageRestricted(optApp.packageName, checked)
                                    }
                                }
                            )
                        }
                        if (idx < MonitoredAppCatalog.OPTIONAL_APPS.lastIndex) {
                            HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.4f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Scheduled Bedtime / Focus Blackout Lock (Feature 2)
            Text(
                text = "Bedtime & Focus Blackout Schedule",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CosmicTextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = BorderStroke(
                    1.dp,
                    if (uiState.focusSchedule.enabled) CosmicSecondary.copy(alpha = 0.6f) else CosmicCardBorder
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    val schedule = uiState.focusSchedule
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = schedule.label.ifBlank { "Bedtime Lock" },
                                fontWeight = FontWeight.Bold,
                                color = CosmicTextPrimary,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "${FocusPolicyEvaluator.formatMinuteOfDay(schedule.startMinuteOfDay)} – ${FocusPolicyEvaluator.formatMinuteOfDay(schedule.endMinuteOfDay)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (schedule.enabled) CosmicSecondary else CosmicTextMuted
                            )
                        }
                        Switch(
                            checked = schedule.enabled,
                            onCheckedChange = { enabled ->
                                if (!enabled && uiState.isPinLockEnabled) {
                                    runWithPinGuard { settingsViewModel.updateFocusSchedule(schedule.copy(enabled = false)) }
                                } else {
                                    settingsViewModel.updateFocusSchedule(schedule.copy(enabled = enabled))
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Quick Blackout Presets (Auto-locks monitored apps during quiet hours):",
                        style = MaterialTheme.typography.labelSmall,
                        color = CosmicTextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val presets = listOf(
                        FocusScheduleConfig(enabled = true, startMinuteOfDay = 22 * 60 + 30, endMinuteOfDay = 6 * 60 + 30, label = "Bedtime Lock"),
                        FocusScheduleConfig(enabled = true, startMinuteOfDay = 14 * 60, endMinuteOfDay = 17 * 60, label = "Study Deep Work"),
                        FocusScheduleConfig(enabled = true, startMinuteOfDay = 21 * 60, endMinuteOfDay = 7 * 60, label = "Digital Detox")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            val isSelected = schedule.enabled &&
                                schedule.startMinuteOfDay == preset.startMinuteOfDay &&
                                schedule.endMinuteOfDay == preset.endMinuteOfDay
                            FilterChip(
                                selected = isSelected,
                                onClick = { settingsViewModel.updateFocusSchedule(preset) },
                                label = {
                                    Text(
                                        text = when (preset.label) {
                                            "Bedtime Lock" -> "Sleep\n10:30p"
                                            "Study Deep Work" -> "Study\n2p–5p"
                                            else -> "Detox\n9p–7a"
                                        },
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Per-App Sub-Caps & Weekend Flex (Feature 6)
            Text(
                text = "Per-App Sub-Caps & Weekend Flex",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CosmicTextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Weekend Flex (+15m Sat–Sun)", fontWeight = FontWeight.Bold, color = CosmicTextPrimary, fontSize = 14.sp)
                            Text("Adds +15 bonus minutes automatically on Saturdays and Sundays.", style = MaterialTheme.typography.labelSmall, color = CosmicTextSecondary)
                        }
                        Switch(
                            checked = uiState.subCapFlex.weekendFlexEnabled,
                            onCheckedChange = { enabled ->
                                runWithPinGuard { settingsViewModel.setWeekendFlexEnabled(enabled, 15) }
                            }
                        )
                    }

                    HorizontalDivider(color = CosmicCardBorder)

                    Text("Max Minutes Per App (Inside Daily Cap):", style = MaterialTheme.typography.labelSmall, color = CosmicSecondary, fontWeight = FontWeight.Bold)
                    val activeApps = remember(uiState.optedInOptionalApps) {
                        MonitoredAppCatalog.buildActivePackageMap(uiState.optedInOptionalApps)
                    }
                    activeApps.forEach { (pkg, meta) ->
                        val currentSub = uiState.subCapFlex.perAppMaxMinutes[pkg] ?: 0
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(meta.first, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CosmicTextPrimary)
                                Text(if (currentSub > 0) "Max ${currentSub}m" else "Shared Pool", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (currentSub > 0) CosmicSecondary else CosmicTextMuted)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0, 10, 15, 20, 30).forEach { capMin ->
                                    val selected = currentSub == capMin
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            runWithPinGuard { settingsViewModel.setPerAppSubCap(pkg, capMin) }
                                        },
                                        label = {
                                            Text(if (capMin == 0) "Pool" else "${capMin}m", fontSize = 10.sp)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Anti-Bypass Security PIN & Biometric Lock (Feature 4)
            Text(
                text = "Anti-Bypass PIN & Biometric Lock",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CosmicTextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, if (uiState.isPinLockEnabled) CosmicPrimary.copy(alpha = 0.6f) else CosmicCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = if (uiState.isPinLockEnabled) "Security Lock Enabled" else "Protect Policy Toggles",
                            fontWeight = FontWeight.Bold,
                            color = CosmicTextPrimary,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (uiState.isPinLockEnabled) "Requires 4-digit PIN or Fingerprint before loosening limits or apps." else "Set a 4-digit PIN to stop impulsive bypassing in Settings.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CosmicTextSecondary
                        )
                    }
                    if (uiState.isPinLockEnabled) {
                        OutlinedButton(
                            onClick = {
                                runWithPinGuard { settingsViewModel.disablePinLock() }
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CosmicDanger),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicDanger)
                        ) {
                            Text("Disable", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = {
                                newPinInput = ""
                                showSetPinDialog = true
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
                        ) {
                            Text("Set PIN", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Backend Connectivity (Demo/Local Mode vs Cloud Mode)
            Text(
                text = stringResource(R.string.settings_section_backend),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CosmicTextPrimary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = androidx.compose.foundation.BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiState.isCloudSyncEnabled) stringResource(R.string.status_cloud_mode) else stringResource(R.string.status_demo_mode),
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.isCloudSyncEnabled) CosmicSecondary else CosmicSuccess
                            )
                            Text(
                                text = if (uiState.isCloudSyncEnabled) "Synchronizes state with external cloud endpoint." else "All accounts, limits, & audit records stored securely locally.",
                                style = MaterialTheme.typography.labelSmall,
                                color = CosmicTextMuted
                            )
                        }
                        Switch(
                            checked = uiState.isCloudSyncEnabled,
                            onCheckedChange = { settingsViewModel.toggleCloudSync(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CosmicSecondary,
                                checkedTrackColor = CosmicPrimary
                            )
                        )
                    }

                    if (uiState.isCloudSyncEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = uiState.cloudEndpoint,
                            onValueChange = { settingsViewModel.setCloudEndpoint(it) },
                            label = { Text(stringResource(R.string.settings_cloud_endpoint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CosmicSecondary,
                                unfocusedBorderColor = CosmicCardBorder,
                                focusedTextColor = CosmicTextPrimary,
                                unfocusedTextColor = CosmicTextPrimary
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // About, In-App Updates & Share APK Section
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToAbout() },
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = BorderStroke(
                    1.dp,
                    if (updateState is UpdateState.UpdateAvailable) CosmicSuccess else CosmicPrimary.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.about_title),
                                    fontWeight = FontWeight.Bold,
                                    color = CosmicTextPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = CosmicPrimary.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "v${aboutViewModel.currentVersionName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CosmicPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = when (val st = updateState) {
                                    is UpdateState.UpdateAvailable -> "New update v${st.release.versionName} available! Tap to install."
                                    is UpdateState.UpToDate -> "Up to date • Check for updates or share APK"
                                    else -> "Check for app updates or share current APK directly"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (updateState is UpdateState.UpdateAvailable) CosmicSuccess else CosmicTextSecondary
                            )
                        }
                        IconButton(onClick = onNavigateToAbout) {
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = CosmicSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onNavigateToAbout,
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CosmicSecondary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicSecondary)
                        ) {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check Updates", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { aboutViewModel.shareCurrentApk() },
                            enabled = !shareState.isPreparingApkShare,
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share APK", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Privacy Policy Link
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.nav_privacy),
                            fontWeight = FontWeight.Bold,
                            color = CosmicTextPrimary
                        )
                        Text(
                            text = "Review zero-leakage data retention and visibility policies.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CosmicTextSecondary
                        )
                    }
                    IconButton(onClick = onNavigateToPrivacy) {
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = CosmicSecondary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Permissions & Restricted Settings Shortcut
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Permissions & Tracking Access",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CosmicTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "If settings are greyed out, use 'Unlock Restricted Settings' to open App Info and tap ⋮ -> Allow restricted settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CosmicTextSecondary,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val intent = android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f).height(40.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CosmicSecondary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicSecondary)
                        ) {
                            Text("Usage Access", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = android.net.Uri.parse("package:" + context.packageName)
                                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f).height(40.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CosmicWarning.copy(alpha = 0.85f),
                                contentColor = Color.Black
                            )
                        ) {
                            Text("Unlock in App Info", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { showDeviceGuideDialog = true },
                        modifier = Modifier.fillMaxWidth().height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CosmicCardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicTextPrimary)
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = null, tint = CosmicWarning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Device Setup Guide (Xiaomi, Vivo, OPPO...)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Sign Out
            OutlinedButton(
                onClick = { authViewModel.logout { onLoggedOut() } },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicTextPrimary),
                border = androidx.compose.foundation.BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Icon(Icons.Default.ExitToApp, contentDescription = null, tint = CosmicTextPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.action_logout), fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Account Deletion Workflow (Admin Managed)
            if (uiState.pendingDeletionRequest != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = CosmicWarning.copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CosmicWarning)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("⏳", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Account Deletion Requested",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = CosmicTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Status: Pending Administrator Approval.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CosmicWarning
                        )
                        Text(
                            text = "Reason: \"${uiState.pendingDeletionRequest?.reason}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = CosmicTextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { settingsViewModel.cancelDeletionRequest() },
                            modifier = Modifier.fillMaxWidth().height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CosmicTextSecondary)
                        ) {
                            Text("Withdraw Request", fontSize = 12.sp, color = CosmicTextSecondary)
                        }
                    }
                }
            } else {
                Button(
                    onClick = { settingsViewModel.showDeleteConfirmation(true) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CosmicDanger.copy(alpha = 0.2f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CosmicDanger)
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, tint = CosmicDanger)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Request Account Deletion", color = CosmicDanger, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            com.limitcrosses.app.ui.components.PankajYadavFooter(detailed = true)

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Account Deletion Request Dialog (Admin Managed)
    if (uiState.isDeleteConfirmationVisible) {
        var deletionReason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { settingsViewModel.showDeleteConfirmation(false) },
            containerColor = CosmicCard,
            title = {
                Text("Request Account Deletion", color = CosmicTextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        text = "To preserve discipline and prevent bypassing daily limits, account deletion is managed by your Administrator. Please provide a reason for this request:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CosmicTextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = deletionReason,
                        onValueChange = { deletionReason = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Reason for Deletion", color = CosmicTextSecondary) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = CosmicTextPrimary,
                            unfocusedTextColor = CosmicTextPrimary,
                            focusedBorderColor = CosmicPrimary,
                            unfocusedBorderColor = CosmicCardBorder
                        ),
                        singleLine = false,
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        settingsViewModel.submitAccountDeletionRequest(deletionReason)
                    },
                    enabled = deletionReason.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
                ) {
                    Text("Submit to Admin", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { settingsViewModel.showDeleteConfirmation(false) }) {
                    Text(stringResource(R.string.action_cancel), color = CosmicTextSecondary)
                }
            }
        )
    }

    if (showDeviceGuideDialog) {
        DeviceSetupGuideDialog(
            onDismiss = { showDeviceGuideDialog = false },
            onOpenAppInfo = {
                showDeviceGuideDialog = false
                val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = android.net.Uri.parse("package:" + context.packageName)
                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            },
            onOpenUsageSettings = {
                showDeviceGuideDialog = false
                val intent = android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            }
        )
    }

    if (showRegistrationQrDialog) {
        val currentUser = uiState.currentUser
        val syncCode = remember(currentUser?.id, currentUser?.registeredViaInviteCode) {
            currentUser?.let {
                CloudSyncRelayHelper.generateOfflineSyncCode(
                    user = it,
                    inviteCode = it.registeredViaInviteCode ?: "LC-UNIVERSAL",
                    limitMinutes = 30
                )
            } ?: ""
        }
        AlertDialog(
            onDismissRequest = { showRegistrationQrDialog = false },
            containerColor = CosmicCard,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text("Link Device via QR", color = CosmicTextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Ask your Admin to open Admin Console -> Import User Registration and scan this QR code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CosmicTextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    if (syncCode.isNotBlank()) {
                        ScannableQrCodeCard(
                            content = syncCode,
                            caption = "User Sync QR (${currentUser?.fullName ?: ""})",
                            size = 200.dp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showRegistrationQrDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
                ) {
                    Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showSetPinDialog) {
        var useBio by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showSetPinDialog = false },
            containerColor = CosmicCard,
            shape = RoundedCornerShape(18.dp),
            title = { Text("Create 4-Digit Security PIN", color = CosmicTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("This PIN protects optional app opt-outs, Bedtime Lock, and Sub-Caps.", style = MaterialTheme.typography.bodySmall, color = CosmicTextSecondary)
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPinInput = it },
                        label = { Text("Enter 4-6 digits") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Allow Fingerprint Unlock", color = CosmicTextPrimary, fontSize = 13.sp)
                        Switch(checked = useBio, onCheckedChange = { useBio = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (settingsViewModel.enablePinLock(newPinInput, useBio)) {
                            showSetPinDialog = false
                        }
                    },
                    enabled = newPinInput.length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
                ) {
                    Text("Save PIN", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSetPinDialog = false }) { Text("Cancel", color = CosmicTextSecondary) }
            }
        )
    }

    val gatedAction = pendingProtectedAction
    if (gatedAction != null) {
        PinChallengeDialog(
            biometricEnabled = uiState.isBiometricUnlockEnabled,
            onVerifyPin = { pin -> settingsViewModel.verifyPin(pin) },
            onDismiss = { pendingProtectedAction = null },
            onUnlocked = {
                pendingProtectedAction = null
                gatedAction()
            }
        )
    }
}


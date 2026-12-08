package com.limitcrosses.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.limitcrosses.app.core.model.UserRole
import com.limitcrosses.app.core.model.UserStatus
import com.limitcrosses.app.data.local.LocalDataStorage
import com.limitcrosses.app.domain.repository.AuthRepository
import com.limitcrosses.app.platform.service.AppMonitorBlockerService
import com.limitcrosses.app.ui.components.CosmicBackgroundContainer
import com.limitcrosses.app.ui.components.LaunchAnimationOverlay
import com.limitcrosses.app.ui.components.UiStylePickerScreen
import com.limitcrosses.app.ui.components.WhatsNewDemoScreen
import com.limitcrosses.app.ui.navigation.LimitCrossesNavGraph
import com.limitcrosses.app.ui.navigation.Screen
import com.limitcrosses.app.ui.theme.AppThemeMode
import com.limitcrosses.app.ui.theme.AppUiStyle
import com.limitcrosses.app.ui.theme.LimitCrossesTheme
import org.koin.android.ext.android.inject

private enum class LaunchOverlayStage {
    SPLASH_ANIMATION,
    UI_PICKER,
    WHATS_NEW_DEMO,
    MAIN_APP
}

class MainActivity : ComponentActivity() {

    private val authRepository: AuthRepository by inject()
    private val localDataStorage: LocalDataStorage by inject()
    private var navController: NavHostController? = null

    private var pendingLimitReachedRoute by mutableStateOf(false)
    private var pendingInviteCode by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val openedByBlocker = intent?.action == AppMonitorBlockerService.ACTION_LIMIT_REACHED
        if (openedByBlocker) {
            pendingLimitReachedRoute = true
        }

        // Check for incoming invite deep links (e.g. limitcrosses://invite?code=XYZ)
        val deepLinkCode = intent?.data?.getQueryParameter("code")
            ?: intent?.getStringExtra("invite_code")
        if (!deepLinkCode.isNullOrBlank()) {
            pendingInviteCode = deepLinkCode
        }

        val initialNeedsWhatsNew = BuildConfig.VERSION_CODE > localDataStorage.getLastSeenVersionCode()
        val initialShowUiPicker = localDataStorage.shouldShowUiPickerOnLaunch()

        setContent {
            val themeModeString by localDataStorage.themeModeFlow.collectAsState()
            val uiStyleString by localDataStorage.uiStyleFlow.collectAsState()
            val currentThemeMode = AppThemeMode.fromId(themeModeString)
            val currentUiStyle = AppUiStyle.fromId(uiStyleString)

            var showPickerPreference by remember { mutableStateOf(initialShowUiPicker) }
            var needsWhatsNew by remember { mutableStateOf(initialNeedsWhatsNew) }
            var launchStage by remember {
                mutableStateOf(
                    if (openedByBlocker || !pendingInviteCode.isNullOrBlank()) {
                        LaunchOverlayStage.MAIN_APP
                    } else {
                        LaunchOverlayStage.SPLASH_ANIMATION
                    }
                )
            }

            LimitCrossesTheme(
                themeMode = currentThemeMode,
                uiStyle = currentUiStyle,
                onThemeChange = { newMode ->
                    localDataStorage.setAppThemeMode(newMode.id)
                },
                onUiStyleChange = { newStyle ->
                    localDataStorage.setAppUiStyle(newStyle.id)
                }
            ) {
                CosmicBackgroundContainer {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = androidx.compose.ui.graphics.Color.Transparent
                    ) {
                        val currentUserId = localDataStorage.getCurrentUserId()
                        val initialUser = currentUserId?.let { localDataStorage.getUserById(it) }
                        val user by authRepository.getCurrentUserFlow().collectAsState(initial = initialUser)
                        val hostNavController = rememberNavController().also { navController = it }

                        val limitConfig = user?.let { localDataStorage.getLimitConfig(it.id) }
                        val isLimitLocked = limitConfig?.isLocked == true

                        val startDestination = when {
                            pendingLimitReachedRoute -> Screen.LimitReached.route
                            user == null -> Screen.Welcome.route
                            user?.role == UserRole.ADMIN -> Screen.AdminDashboard.route
                            (user?.status == UserStatus.PENDING_LIMIT_SETUP && !isLimitLocked) -> Screen.PermissionsChecklist.route
                            else -> Screen.Dashboard.route
                        }

                        LaunchedEffect(user, isLimitLocked) {
                            if (user != null && (user?.status != UserStatus.PENDING_LIMIT_SETUP || isLimitLocked)) {
                                try {
                                    AppMonitorBlockerService.start(applicationContext)
                                } catch (_: Exception) {}
                            }
                        }

                        LaunchedEffect(pendingLimitReachedRoute) {
                            if (pendingLimitReachedRoute) {
                                hostNavController.navigate(Screen.LimitReached.route) {
                                    launchSingleTop = true
                                }
                                pendingLimitReachedRoute = false
                            }
                        }

                        LaunchedEffect(pendingInviteCode) {
                            val code = pendingInviteCode
                            if (!code.isNullOrBlank() && user == null) {
                                hostNavController.navigate(Screen.AccountCreation.createRoute(code)) {
                                    launchSingleTop = true
                                }
                                pendingInviteCode = null
                            }
                        }

                        when (launchStage) {
                            LaunchOverlayStage.SPLASH_ANIMATION -> {
                                LaunchAnimationOverlay(
                                    uiStyle = currentUiStyle,
                                    onAnimationFinished = {
                                        launchStage = when {
                                            initialShowUiPicker -> LaunchOverlayStage.UI_PICKER
                                            needsWhatsNew -> LaunchOverlayStage.WHATS_NEW_DEMO
                                            else -> LaunchOverlayStage.MAIN_APP
                                        }
                                    }
                                )
                            }

                            LaunchOverlayStage.UI_PICKER -> {
                                UiStylePickerScreen(
                                    currentStyle = currentUiStyle,
                                    currentThemeMode = currentThemeMode,
                                    showOnLaunchEnabled = showPickerPreference,
                                    onSelectStyle = { newStyle ->
                                        localDataStorage.setAppUiStyle(newStyle.id)
                                    },
                                    onSelectThemeMode = { newMode ->
                                        localDataStorage.setAppThemeMode(newMode.id)
                                    },
                                    onToggleShowOnLaunch = { enabled ->
                                        showPickerPreference = enabled
                                        localDataStorage.setShowUiPickerOnLaunch(enabled)
                                    },
                                    onConfirmContinue = {
                                        launchStage = if (needsWhatsNew) {
                                            LaunchOverlayStage.WHATS_NEW_DEMO
                                        } else {
                                            LaunchOverlayStage.MAIN_APP
                                        }
                                    }
                                )
                            }

                            LaunchOverlayStage.WHATS_NEW_DEMO -> {
                                WhatsNewDemoScreen(
                                    onTryUiSwitcher = {
                                        launchStage = LaunchOverlayStage.UI_PICKER
                                    },
                                    onOpenAboutUpdates = {
                                        localDataStorage.setLastSeenVersionCode(BuildConfig.VERSION_CODE)
                                        needsWhatsNew = false
                                        launchStage = LaunchOverlayStage.MAIN_APP
                                        hostNavController.navigate(Screen.About.route)
                                    },
                                    onCompleteDemo = {
                                        localDataStorage.setLastSeenVersionCode(BuildConfig.VERSION_CODE)
                                        needsWhatsNew = false
                                        launchStage = LaunchOverlayStage.MAIN_APP
                                    }
                                )
                            }

                            LaunchOverlayStage.MAIN_APP -> {
                                LimitCrossesNavGraph(
                                    navController = hostNavController,
                                    startDestination = startDestination
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == AppMonitorBlockerService.ACTION_LIMIT_REACHED) {
            pendingLimitReachedRoute = true
            navController?.navigate(Screen.LimitReached.route) {
                launchSingleTop = true
            }
        }
        val deepLinkCode = intent.data?.getQueryParameter("code")
            ?: intent.getStringExtra("invite_code")
        if (!deepLinkCode.isNullOrBlank()) {
            pendingInviteCode = deepLinkCode
            navController?.navigate(Screen.AccountCreation.createRoute(deepLinkCode)) {
                launchSingleTop = true
            }
        }
    }
}

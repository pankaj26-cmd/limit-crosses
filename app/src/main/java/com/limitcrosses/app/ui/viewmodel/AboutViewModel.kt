package com.limitcrosses.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.limitcrosses.app.platform.update.AppReleaseInfo
import com.limitcrosses.app.platform.update.AppUpdateManager
import com.limitcrosses.app.platform.update.UpdateState
import com.limitcrosses.app.platform.update.UpdateVersionParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AboutShareState(
    val isPreparingApkShare: Boolean = false,
    val shareMessage: String? = null,
    val shareError: String? = null
)

class AboutViewModel(
    private val appUpdateManager: AppUpdateManager
) : ViewModel() {

    val updateState: StateFlow<UpdateState> = appUpdateManager.updateState

    private val _shareState = MutableStateFlow(AboutShareState())
    val shareState: StateFlow<AboutShareState> = _shareState.asStateFlow()

    val currentVersionName: String
        get() = appUpdateManager.getCurrentVersionName()

    val currentVersionCode: Int
        get() = appUpdateManager.getCurrentVersionCode()

    val installedApkSizeFormatted: String
        get() = UpdateVersionParser.formatBytes(appUpdateManager.getInstalledApkSizeBytes())

    fun checkForUpdates() {
        viewModelScope.launch {
            appUpdateManager.checkForUpdates()
        }
    }

    fun downloadAndInstall(release: AppReleaseInfo) {
        viewModelScope.launch {
            appUpdateManager.downloadAndInstallUpdate(release)
        }
    }

    fun installPreparedApk() {
        when (val state = updateState.value) {
            is UpdateState.ReadyToInstall -> appUpdateManager.launchApkInstaller(state.apkFile)
            is UpdateState.NeedsInstallPermission -> appUpdateManager.openInstallUnknownAppsSettings()
            else -> {}
        }
    }

    fun openInstallPermissionSettings() {
        appUpdateManager.openInstallUnknownAppsSettings()
    }

    fun onResume() {
        appUpdateManager.onResumeCheckInstallPermission()
    }

    fun shareCurrentApk() {
        if (_shareState.value.isPreparingApkShare) return
        _shareState.value = AboutShareState(isPreparingApkShare = true)
        viewModelScope.launch {
            val result = appUpdateManager.shareCurrentAppApk()
            _shareState.value = result.fold(
                onSuccess = {
                    AboutShareState(
                        isPreparingApkShare = false,
                        shareMessage = "Share sheet opened with LimitCrosses-v$currentVersionName.apk"
                    )
                },
                onFailure = { ex ->
                    AboutShareState(
                        isPreparingApkShare = false,
                        shareError = ex.message ?: "Failed to prepare APK for sharing."
                    )
                }
            )
        }
    }

    fun clearShareFeedback() {
        _shareState.value = _shareState.value.copy(shareMessage = null, shareError = null)
    }
}

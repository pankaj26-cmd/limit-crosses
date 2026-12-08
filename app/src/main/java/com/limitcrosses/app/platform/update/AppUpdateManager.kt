package com.limitcrosses.app.platform.update

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.limitcrosses.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed class UpdateState {
    object Idle : UpdateState()
    object Checking : UpdateState()
    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int,
        val checkedAtEpochMs: Long
    ) : UpdateState()
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateState()
    data class Downloading(
        val release: AppReleaseInfo,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateState()
    data class NeedsInstallPermission(
        val release: AppReleaseInfo,
        val apkFile: File
    ) : UpdateState()
    data class ReadyToInstall(
        val release: AppReleaseInfo,
        val apkFile: File
    ) : UpdateState()
    data class Error(val message: String) : UpdateState()
}

class AppUpdateManager(private val context: Context) {

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val authority: String
        get() = "${context.packageName}.fileprovider"

    fun getCurrentVersionName(): String = BuildConfig.VERSION_NAME
    fun getCurrentVersionCode(): Int = BuildConfig.VERSION_CODE

    fun getInstalledApkSizeBytes(): Long {
        return try {
            val path = context.applicationInfo.publicSourceDir ?: context.applicationInfo.sourceDir
            if (!path.isNullOrBlank()) File(path).length() else 0L
        } catch (_: Exception) {
            0L
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallUnknownAppsSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    /**
     * Checks GitHub Releases API and the repository's fallback app-update.json manifest
     * to determine whether a newer version of Limit Crosses is available.
     */
    suspend fun checkForUpdates(): UpdateState = withContext(Dispatchers.IO) {
        val currentState = _updateState.value
        if (currentState is UpdateState.Downloading) {
            return@withContext currentState
        }

        _updateState.value = UpdateState.Checking

        try {
            val ghResult = fetchStringUrl(
                urlStr = UpdateVersionParser.GITHUB_RELEASES_API,
                acceptHeader = "application/vnd.github+json"
            )
            val manifestResult = fetchStringUrl(
                urlStr = UpdateVersionParser.RAW_UPDATE_MANIFEST_URL,
                acceptHeader = "application/json"
            )

            val ghRelease = ghResult?.let { UpdateVersionParser.parseGitHubReleaseJson(it) }
            val manifestRelease = manifestResult?.let { UpdateVersionParser.parseUpdateManifestJson(it) }

            if (ghResult == null && manifestResult == null) {
                val err = UpdateState.Error(
                    "Unable to check for updates. Please verify your internet connection."
                )
                _updateState.value = err
                return@withContext err
            }

            val bestRelease = UpdateVersionParser.selectBestCandidate(ghRelease, manifestRelease)
            val currentVer = getCurrentVersionName()
            val currentCode = getCurrentVersionCode()

            val nextState = if (
                bestRelease != null &&
                UpdateVersionParser.isUpdateNewer(
                    currentVersionName = currentVer,
                    currentVersionCode = currentCode,
                    candidateVersionName = bestRelease.versionName,
                    candidateVersionCode = bestRelease.versionCode
                )
            ) {
                UpdateState.UpdateAvailable(bestRelease)
            } else {
                UpdateState.UpToDate(
                    currentVersionName = currentVer,
                    currentVersionCode = currentCode,
                    checkedAtEpochMs = System.currentTimeMillis()
                )
            }

            _updateState.value = nextState
            nextState
        } catch (e: Exception) {
            val err = UpdateState.Error("Update check failed: ${e.message ?: "Unknown error"}")
            _updateState.value = err
            err
        }
    }

    /**
     * Downloads the APK from the release URL (following GitHub CDN redirects), validates it,
     * and immediately launches the Android Package Installer if permission is granted.
     */
    suspend fun downloadAndInstallUpdate(release: AppReleaseInfo): Result<Unit> = withContext(Dispatchers.IO) {
        if (release.apkDownloadUrl.isBlank()) {
            val errMsg = "No direct APK file attached to v${release.versionName}. Opening GitHub release page instead."
            _updateState.value = UpdateState.Error(errMsg)
            return@withContext Result.failure(IllegalStateException(errMsg))
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean older cached update APKs
        updatesDir.listFiles()?.forEach { old ->
            try { old.delete() } catch (_: Exception) {}
        }

        val safeVer = release.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val partFile = File(updatesDir, "LimitCrosses-v$safeVer.apk.part")
        val targetApk = File(updatesDir, "LimitCrosses-v$safeVer.apk")

        var conn: HttpURLConnection? = null
        try {
            _updateState.value = UpdateState.Downloading(
                release = release,
                progressPercent = 0,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes
            )

            conn = openFollowingRedirects(release.apkDownloadUrl)
            val status = conn.responseCode
            if (status !in 200..299) {
                throw IllegalStateException("Download failed with HTTP $status")
            }

            val contentLength = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloaded = 0L
            var lastEmitMs = 0L

            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val now = System.currentTimeMillis()
                        if (now - lastEmitMs >= 100L) {
                            lastEmitMs = now
                            val pct = if (contentLength > 0L) {
                                ((downloaded * 100L) / contentLength).toInt().coerceIn(0, 99)
                            } else 0
                            _updateState.value = UpdateState.Downloading(
                                release = release,
                                progressPercent = pct,
                                downloadedBytes = downloaded,
                                totalBytes = contentLength
                            )
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded <= 0L) {
                partFile.delete()
                throw IllegalStateException("Downloaded APK file was empty.")
            }

            if (targetApk.exists()) targetApk.delete()
            if (!partFile.renameTo(targetApk)) {
                partFile.copyTo(targetApk, overwrite = true)
                partFile.delete()
            }

            // Verify downloaded file is a genuine APK for com.limitcrosses.app
            val archiveInfo = try {
                context.packageManager.getPackageArchiveInfo(targetApk.absolutePath, 0)
            } catch (_: Exception) {
                null
            }
            if (archiveInfo == null || archiveInfo.packageName != context.packageName) {
                targetApk.delete()
                throw IllegalStateException("Downloaded file is not a valid Limit Crosses APK package.")
            }

            if (canRequestPackageInstalls()) {
                _updateState.value = UpdateState.ReadyToInstall(release, targetApk)
                withContext(Dispatchers.Main) {
                    launchApkInstaller(targetApk)
                }
            } else {
                _updateState.value = UpdateState.NeedsInstallPermission(release, targetApk)
            }

            Result.success(Unit)
        } catch (e: Exception) {
            try { partFile.delete() } catch (_: Exception) {}
            _updateState.value = UpdateState.Error("Update download failed: ${e.message ?: "Network error"}")
            Result.failure(e)
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    /**
     * Re-evaluates install permission when returning from system Settings and triggers installation.
     */
    fun onResumeCheckInstallPermission() {
        val current = _updateState.value
        if (current is UpdateState.NeedsInstallPermission && canRequestPackageInstalls()) {
            _updateState.value = UpdateState.ReadyToInstall(current.release, current.apkFile)
            launchApkInstaller(current.apkFile)
        }
    }

    /**
     * Launches Android's native package installer on an already-downloaded APK.
     */
    fun launchApkInstaller(apkFile: File): Result<Unit> {
        return try {
            if (!apkFile.exists()) {
                return Result.failure(IllegalStateException("Update APK file no longer exists. Please download again."))
            }
            if (!canRequestPackageInstalls()) {
                val cur = _updateState.value
                val rel = when (cur) {
                    is UpdateState.ReadyToInstall -> cur.release
                    is UpdateState.NeedsInstallPermission -> cur.release
                    else -> AppReleaseInfo(versionName = getCurrentVersionName())
                }
                _updateState.value = UpdateState.NeedsInstallPermission(rel, apkFile)
                openInstallUnknownAppsSettings()
                return Result.success(Unit)
            }

            val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            _updateState.value = UpdateState.Error("Unable to open installer: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Extracts the currently installed app's APK into a clean version-named FileProvider cache path
     * and launches Android's Share Sheet so the user can send it via WhatsApp, Telegram, Quick Share,
     * Bluetooth, Gmail, Files, or any other installed sharing mode.
     */
    suspend fun shareCurrentAppApk(): Result<Unit> {
        val preparedFileResult = withContext(Dispatchers.IO) {
            try {
                val sourceApkPath = context.applicationInfo.publicSourceDir
                    ?: context.applicationInfo.sourceDir
                    ?: return@withContext Result.failure<File>(
                        IllegalStateException("Unable to locate installed APK package path.")
                    )

                val sourceFile = File(sourceApkPath)
                if (!sourceFile.exists() || sourceFile.length() <= 0L) {
                    return@withContext Result.failure<File>(
                        IllegalStateException("Installed APK file is inaccessible.")
                    )
                }

                val sharedDir = File(context.cacheDir, "shared_apks").apply { mkdirs() }
                val safeVer = getCurrentVersionName().replace(Regex("[^A-Za-z0-9._-]"), "_")
                val targetName = "LimitCrosses-v$safeVer.apk"
                val destFile = File(sharedDir, targetName)

                // Clean out outdated cached versions
                sharedDir.listFiles()?.forEach { file ->
                    if (file.name != targetName) {
                        try { file.delete() } catch (_: Exception) {}
                    }
                }

                // Copy only if not already cached at exact size
                if (!destFile.exists() || destFile.length() != sourceFile.length()) {
                    sourceFile.copyTo(destFile, overwrite = true)
                }

                Result.success(destFile)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val apkFile = preparedFileResult.getOrElse { return Result.failure(it) }

        return try {
            val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
            val versionName = getCurrentVersionName()
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "Limit Crosses v$versionName (Android APK)")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Install Limit Crosses v$versionName — Mindful Social Media Screen Time Enforcer crafted by Pankaj Yadav.\nGitHub: ${UpdateVersionParser.GITHUB_REPO_URL}"
                )
                clipData = ClipData.newRawUri("Limit Crosses v$versionName APK", contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            // Grant explicit read permission to potential resolver targets for maximum OEM compatibility
            val resolveInfos = context.packageManager.queryIntentActivities(
                shareIntent,
                PackageManager.MATCH_DEFAULT_ONLY
            )
            for (info in resolveInfos) {
                try {
                    context.grantUriPermission(
                        info.activityInfo.packageName,
                        contentUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {}
            }

            val chooser = Intent.createChooser(
                shareIntent,
                "Share Limit Crosses v$versionName APK"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchStringUrl(urlStr: String, acceptHeader: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                useCaches = false
                setRequestProperty("Accept", acceptHeader)
                setRequestProperty("User-Agent", "LimitCrosses-Android/${getCurrentVersionName()}")
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    private fun openFollowingRedirects(startUrl: String, maxRedirects: Int = 6): HttpURLConnection {
        var currentUrl = startUrl
        var redirects = 0
        while (redirects <= maxRedirects) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 15000
                readTimeout = 30000
                useCaches = false
                setRequestProperty("User-Agent", "LimitCrosses-Android/${getCurrentVersionName()}")
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 ||
                code == 308
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect location missing (HTTP $code)")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects while downloading update APK")
    }
}

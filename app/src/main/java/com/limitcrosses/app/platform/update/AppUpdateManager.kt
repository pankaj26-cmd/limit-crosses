package com.limitcrosses.app.platform.update

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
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
import java.security.MessageDigest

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

            val ghRelease = ghResult?.let {
                UpdateVersionParser.parseGitHubReleaseJson(it, preferDebugApk = BuildConfig.DEBUG)
            }
            val manifestRelease = manifestResult?.let { UpdateVersionParser.parseUpdateManifestJson(it) }

            if (ghResult == null && manifestResult == null) {
                val err = UpdateState.Error(
                    "Unable to check for updates. Please verify your internet connection."
                )
                _updateState.value = err
                return@withContext err
            }

            // If manifest advertises a tag not yet reflected in /releases/latest, fetch its tag assets too
            val manifestTagRelease = manifestRelease
                ?.takeIf { it.versionName != ghRelease?.versionName }
                ?.let { rel ->
                    fetchStringUrl(
                        urlStr = UpdateVersionParser.githubReleaseByTagApi(rel.versionName),
                        acceptHeader = "application/vnd.github+json"
                    )?.let { UpdateVersionParser.parseGitHubReleaseJson(it, preferDebugApk = BuildConfig.DEBUG) }
                }

            var bestRelease = UpdateVersionParser.selectBestCandidate(ghRelease, manifestTagRelease, manifestRelease)
            if (bestRelease != null) {
                val candidates = UpdateVersionParser.buildCandidateDownloadUrls(
                    release = bestRelease,
                    tagRelease = manifestTagRelease,
                    latestRelease = ghRelease
                )
                val reachable = resolveFirstReachableUrl(candidates)
                if (reachable != null) {
                    bestRelease = bestRelease.copy(
                        apkDownloadUrl = reachable,
                        alternateApkUrls = candidates.filter { it != reachable }
                    )
                } else if (ghRelease != null &&
                    ghRelease.apkDownloadUrl.isNotBlank() &&
                    UpdateVersionParser.isUpdateNewer(
                        currentVersionName = getCurrentVersionName(),
                        currentVersionCode = getCurrentVersionCode(),
                        candidateVersionName = ghRelease.versionName,
                        candidateVersionCode = ghRelease.versionCode
                    ) &&
                    isUrlReachable(ghRelease.apkDownloadUrl)
                ) {
                    // Manifest tag is ahead of published GitHub Release assets; fall back to latest live release
                    bestRelease = ghRelease
                } else {
                    bestRelease = bestRelease.copy(
                        apkDownloadUrl = "",
                        alternateApkUrls = candidates
                    )
                }
            }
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
            val errMsg = "v${release.versionName} APK is still publishing on GitHub Releases. Please wait a couple minutes and retry, or open the release page."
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

            // Refresh GitHub release metadata in case assets finished publishing or filename differs
            val tagRel = fetchStringUrl(
                urlStr = UpdateVersionParser.githubReleaseByTagApi(release.versionName),
                acceptHeader = "application/vnd.github+json"
            )?.let { UpdateVersionParser.parseGitHubReleaseJson(it, preferDebugApk = BuildConfig.DEBUG) }

            val latestRel = fetchStringUrl(
                urlStr = UpdateVersionParser.GITHUB_RELEASES_API,
                acceptHeader = "application/vnd.github+json"
            )?.let { UpdateVersionParser.parseGitHubReleaseJson(it, preferDebugApk = BuildConfig.DEBUG) }

            val candidateUrls = UpdateVersionParser.buildCandidateDownloadUrls(
                release = release,
                tagRelease = tagRel,
                latestRelease = latestRel
            )
            if (candidateUrls.isEmpty()) {
                throw IllegalStateException("No valid download URL found for v${release.versionName}")
            }

            var activeConn: HttpURLConnection? = null
            var lastStatus = 404
            for (urlCandidate in candidateUrls) {
                val attempt = try {
                    openFollowingRedirects(urlCandidate)
                } catch (_: Exception) {
                    null
                } ?: continue

                val attemptStatus = attempt.responseCode
                if (attemptStatus in 200..299) {
                    activeConn = attempt
                    break
                } else {
                    lastStatus = attemptStatus
                    try { attempt.disconnect() } catch (_: Exception) {}
                    if (attemptStatus != 404 && attemptStatus != 410) {
                        throw IllegalStateException("Download failed with HTTP $attemptStatus")
                    }
                }
            }

            conn = activeConn ?: throw IllegalStateException("Download failed with HTTP $lastStatus")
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

            // Verify downloaded file is a genuine APK for com.limitcrosses.app and matches signing certificate
            @Suppress("DEPRECATION")
            val signFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val archiveInfo = try {
                context.packageManager.getPackageArchiveInfo(targetApk.absolutePath, signFlag)
                    ?: context.packageManager.getPackageArchiveInfo(targetApk.absolutePath, 0)
            } catch (_: Exception) {
                null
            }
            if (archiveInfo == null || archiveInfo.packageName != context.packageName) {
                targetApk.delete()
                throw IllegalStateException("Downloaded file is not a valid Limit Crosses APK package.")
            }

            val archiveVerCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                archiveInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                archiveInfo.versionCode.toLong()
            }
            val versionMismatchError = UpdateVersionParser.validateDownloadedArchiveVersion(
                currentVersionName = getCurrentVersionName(),
                currentVersionCode = getCurrentVersionCode(),
                targetVersionName = release.versionName,
                targetVersionCode = release.versionCode,
                archiveVersionName = archiveInfo.versionName,
                archiveVersionCode = archiveVerCode
            )
            if (versionMismatchError != null) {
                targetApk.delete()
                throw IllegalStateException(versionMismatchError)
            }

            val installedInfo = try {
                context.packageManager.getPackageInfo(context.packageName, signFlag)
            } catch (_: Exception) {
                null
            }
            val installedSigners = extractSigningSha256Set(installedInfo)
            val archiveSigners = extractSigningSha256Set(archiveInfo)
            if (installedSigners.isNotEmpty() && archiveSigners.isNotEmpty() && installedSigners.intersect(archiveSigners).isEmpty()) {
                targetApk.delete()
                throw IllegalStateException(
                    "Signing key mismatch: downloaded APK was signed with a different key than your installed release build (Android would reject with 'App not installed'). Add GitHub release signing secrets or install the matching APK cleanly."
                )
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

    private fun resolveFirstReachableUrl(urls: List<String>): String? {
        for (url in urls) {
            if (isUrlReachable(url)) return url
        }
        return null
    }

    private fun isUrlReachable(urlStr: String): Boolean {
        if (urlStr.isBlank()) return false
        var conn: HttpURLConnection? = null
        return try {
            conn = openFollowingRedirects(urlStr, method = "HEAD")
            val code = conn.responseCode
            if (code in 200..299) {
                true
            } else if (code == 405 || code == 403) {
                try { conn.disconnect() } catch (_: Exception) {}
                conn = openFollowingRedirects(urlStr, method = "GET", rangeHeader = "bytes=0-0")
                conn.responseCode in 200..299 || conn.responseCode == 206
            } else {
                false
            }
        } catch (_: Exception) {
            false
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    private fun openFollowingRedirects(
        startUrl: String,
        maxRedirects: Int = 6,
        method: String = "GET",
        rangeHeader: String? = null
    ): HttpURLConnection {
        var currentUrl = startUrl
        var redirects = 0
        while (redirects <= maxRedirects) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                instanceFollowRedirects = false
                connectTimeout = 15000
                readTimeout = 30000
                useCaches = false
                setRequestProperty("User-Agent", "LimitCrosses-Android/${getCurrentVersionName()}")
                if (rangeHeader != null) {
                    setRequestProperty("Range", rangeHeader)
                }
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

    private fun extractSigningSha256Set(pkgInfo: PackageInfo?): Set<String> {
        if (pkgInfo == null) return emptySet()
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val rawSigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.signingInfo?.apkContentsSigners
                    ?: pkgInfo.signingInfo?.signingCertificateHistory
                    ?: emptyArray()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.signatures ?: emptyArray()
            }
            rawSigs.map { sig ->
                md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
            }.toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }
}

package com.limitcrosses.app.platform.update

import org.json.JSONObject
import java.util.Locale

data class AppReleaseInfo(
    val versionName: String,
    val versionCode: Int = 0,
    val apkDownloadUrl: String = "",
    val releaseNotes: String = "",
    val releasePageUrl: String = "",
    val apkSizeBytes: Long = 0L,
    val publishedAt: String? = null,
    val alternateApkUrls: List<String> = emptyList()
)

object UpdateVersionParser {

    const val GITHUB_OWNER = "pankaj26-cmd"
    const val GITHUB_REPO = "limit-crosses"
    const val GITHUB_REPO_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"
    const val GITHUB_RELEASES_API = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val RAW_UPDATE_MANIFEST_URL = "https://raw.githubusercontent.com/$GITHUB_OWNER/$GITHUB_REPO/main/app-update.json"

    fun githubReleaseByTagApi(tag: String): String {
        val normalized = if (tag.startsWith("v", ignoreCase = true)) tag else "v$tag"
        return "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/tags/$normalized"
    }

    /**
     * Builds fallback APK download URLs when a manifest or primary asset URL fails (e.g. HTTP 404
     * due to mismatched debug/release filename or unpublished tag).
     */
    fun buildCandidateDownloadUrls(
        release: AppReleaseInfo,
        tagRelease: AppReleaseInfo? = null,
        latestRelease: AppReleaseInfo? = null
    ): List<String> {
        val candidates = linkedSetOf<String>()

        fun addWithVariantSibling(url: String) {
            val clean = url.trim()
            if (clean.isBlank()) return
            candidates += clean
            if (clean.endsWith("/LimitCrosses-release.apk", ignoreCase = true)) {
                candidates += clean.dropLast("LimitCrosses-release.apk".length) + "LimitCrosses-debug.apk"
            } else if (clean.endsWith("/LimitCrosses-debug.apk", ignoreCase = true)) {
                candidates += clean.dropLast("LimitCrosses-debug.apk".length) + "LimitCrosses-release.apk"
            }
        }

        // Prefer matching tag's real GitHub asset URLs first if primary fails or matches same version.
        // Never mix URLs from a different version (e.g., falling back from v2.3.0 to v2.2.2 APK).
        addWithVariantSibling(release.apkDownloadUrl)
        release.alternateApkUrls.forEach(::addWithVariantSibling)
        tagRelease
            ?.takeIf { compareVersions(it.versionName, release.versionName) == 0 }
            ?.let {
                addWithVariantSibling(it.apkDownloadUrl)
                it.alternateApkUrls.forEach(::addWithVariantSibling)
            }
        latestRelease
            ?.takeIf { compareVersions(it.versionName, release.versionName) == 0 }
            ?.let {
                addWithVariantSibling(it.apkDownloadUrl)
                it.alternateApkUrls.forEach(::addWithVariantSibling)
            }
        return candidates.toList()
    }

    /**
     * Validates that a downloaded APK archive is strictly newer than the currently installed app
     * and matches at least the requested target release version/build. Returns an error message or null if valid.
     */
    fun validateDownloadedArchiveVersion(
        currentVersionName: String,
        currentVersionCode: Int,
        targetVersionName: String,
        targetVersionCode: Int,
        archiveVersionName: String?,
        archiveVersionCode: Long
    ): String? {
        val cleanArchiveName = archiveVersionName.orEmpty().trim()
        val label = if (cleanArchiveName.isNotBlank()) "v$cleanArchiveName (build $archiveVersionCode)" else "build $archiveVersionCode"

        if (archiveVersionCode in 1L..currentVersionCode.toLong()) {
            return "Downloaded APK $label is not newer than installed v$currentVersionName (build $currentVersionCode)."
        }
        if (archiveVersionCode <= 0L && cleanArchiveName.isNotBlank() && compareVersions(cleanArchiveName, currentVersionName) <= 0) {
            return "Downloaded APK $label is not newer than installed v$currentVersionName."
        }
        if (targetVersionCode > 0 && archiveVersionCode in 1L until targetVersionCode.toLong()) {
            return "Downloaded APK $label is older than target update v$targetVersionName (build $targetVersionCode)."
        }
        if (cleanArchiveName.isNotBlank() && compareVersions(cleanArchiveName, targetVersionName) < 0) {
            return "Downloaded APK $label does not match target update v$targetVersionName."
        }
        return null
    }

    /**
     * Strips leading 'v'/'V' and pre-release/build suffixes, returning numeric segments.
     */
    fun normalizeVersionSegments(version: String): List<Int> {
        val cleaned = version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        if (cleaned.isBlank()) return listOf(0)
        return cleaned.split(".")
            .map { part -> part.filter { it.isDigit() }.toIntOrNull() ?: 0 }
            .ifEmpty { listOf(0) }
    }

    /**
     * Compares two semantic version strings (e.g., "1.0.10" > "1.0.9").
     * Returns > 0 if v1 > v2, < 0 if v1 < v2, or 0 if equal.
     */
    fun compareVersions(v1: String, v2: String): Int {
        val seg1 = normalizeVersionSegments(v1)
        val seg2 = normalizeVersionSegments(v2)
        val maxLen = maxOf(seg1.size, seg2.size)
        for (i in 0 until maxLen) {
            val a = seg1.getOrElse(i) { 0 }
            val b = seg2.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }

    /**
     * Returns true if the remote candidate release is strictly newer than the installed app.
     */
    fun isUpdateNewer(
        currentVersionName: String,
        currentVersionCode: Int,
        candidateVersionName: String,
        candidateVersionCode: Int
    ): Boolean {
        val cmp = compareVersions(candidateVersionName, currentVersionName)
        return when {
            cmp > 0 -> true
            cmp < 0 -> false
            else -> candidateVersionCode > 0 && candidateVersionCode > currentVersionCode
        }
    }

    /**
     * Parses a GitHub Releases API JSON response (GET /repos/{owner}/{repo}/releases/latest).
     */
    fun parseGitHubReleaseJson(jsonString: String, preferDebugApk: Boolean = false): AppReleaseInfo? {
        return try {
            val obj = JSONObject(jsonString)
            if (obj.optBoolean("draft", false)) return null
            val tagName = obj.optString("tag_name", "").trim()
            if (tagName.isBlank()) return null

            val cleanVersion = tagName.removePrefix("v").removePrefix("V")
            val body = obj.optString("body", "").trim()
            val htmlUrl = obj.optString("html_url", "$GITHUB_REPO_URL/releases")
            val publishedAt = obj.optString("published_at", "").takeIf { it.isNotBlank() }

            data class ApkAsset(val name: String, val url: String, val size: Long)
            val apkAssets = mutableListOf<ApkAsset>()
            val assets = obj.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val assetName = asset.optString("name", "")
                    val downloadUrl = asset.optString("browser_download_url", "").trim()
                    if (assetName.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                        apkAssets += ApkAsset(assetName, downloadUrl, asset.optLong("size", 0L))
                    }
                }
            }

            val chosen = if (preferDebugApk) {
                apkAssets.firstOrNull { it.name.contains("debug", ignoreCase = true) } ?: apkAssets.firstOrNull()
            } else {
                apkAssets.firstOrNull { it.name.contains("release", ignoreCase = true) }
                    ?: apkAssets.firstOrNull { !it.name.contains("debug", ignoreCase = true) }
                    ?: apkAssets.firstOrNull()
            }

            val apkUrl = chosen?.url.orEmpty()
            val apkSize = chosen?.size ?: 0L
            val alternates = apkAssets.map { it.url }.filter { it != apkUrl }

            // Optional versionCode extraction from release notes (e.g., "versionCode: 11" or "(Build 11)")
            val codeMatch = Regex("""(?:versionCode|build)\s*[:#]?\s*(\d+)""", RegexOption.IGNORE_CASE)
                .find(body)
            val parsedCode = codeMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

            AppReleaseInfo(
                versionName = cleanVersion,
                versionCode = parsedCode,
                apkDownloadUrl = apkUrl,
                releaseNotes = body.ifBlank { obj.optString("name", "New enhancement release") },
                releasePageUrl = htmlUrl,
                apkSizeBytes = apkSize,
                publishedAt = publishedAt,
                alternateApkUrls = alternates
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Parses the repository fallback app-update.json manifest.
     */
    fun parseUpdateManifestJson(jsonString: String): AppReleaseInfo? {
        return try {
            val obj = JSONObject(jsonString)
            val versionName = obj.optString("versionName", "").trim().removePrefix("v").removePrefix("V")
            if (versionName.isBlank()) return null
            val versionCode = obj.optInt("versionCode", 0)
            val apkUrl = obj.optString("apkUrl", "").trim()
            val releaseNotes = obj.optString("releaseNotes", "").trim()
            val releaseUrl = obj.optString("releaseUrl", "$GITHUB_REPO_URL/releases").trim()
            val apkSize = obj.optLong("apkSizeBytes", 0L)
            val publishedAt = obj.optString("publishedAt", "").takeIf { it.isNotBlank() }

            AppReleaseInfo(
                versionName = versionName,
                versionCode = versionCode,
                apkDownloadUrl = apkUrl,
                releaseNotes = releaseNotes.ifBlank { "New enhancement update available." },
                releasePageUrl = releaseUrl,
                apkSizeBytes = apkSize,
                publishedAt = publishedAt
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Picks the newer/best release candidate from multiple sources (e.g. GitHub Releases + raw manifest).
     */
    fun selectBestCandidate(vararg candidates: AppReleaseInfo?): AppReleaseInfo? {
        val valid = candidates.filterNotNull()
        if (valid.isEmpty()) return null
        return valid.reduce { best, next ->
            val cmp = compareVersions(next.versionName, best.versionName)
            when {
                cmp > 0 -> next
                cmp < 0 -> best
                next.versionCode > best.versionCode -> next.copy(
                    alternateApkUrls = (next.alternateApkUrls + listOfNotNull(best.apkDownloadUrl.takeIf { it.isNotBlank() }) + best.alternateApkUrls)
                        .distinct()
                        .filter { it != next.apkDownloadUrl }
                )
                next.versionCode < best.versionCode -> best.copy(
                    alternateApkUrls = (best.alternateApkUrls + listOfNotNull(next.apkDownloadUrl.takeIf { it.isNotBlank() }) + next.alternateApkUrls)
                        .distinct()
                        .filter { it != best.apkDownloadUrl }
                )
                next.apkDownloadUrl.isNotBlank() && best.apkDownloadUrl.isBlank() -> next
                else -> best.copy(
                    alternateApkUrls = (best.alternateApkUrls + listOfNotNull(next.apkDownloadUrl.takeIf { it.isNotBlank() }) + next.alternateApkUrls)
                        .distinct()
                        .filter { it != best.apkDownloadUrl }
                )
            }
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "Unknown size"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}

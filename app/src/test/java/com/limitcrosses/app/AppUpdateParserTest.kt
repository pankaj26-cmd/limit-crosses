package com.limitcrosses.app

import com.limitcrosses.app.platform.update.AppReleaseInfo
import com.limitcrosses.app.platform.update.UpdateVersionParser
import org.junit.Assert.*
import org.junit.Test

class AppUpdateParserTest {

    @Test
    fun testSemanticVersionComparison() {
        assertTrue(UpdateVersionParser.compareVersions("1.0.10", "1.0.9") > 0)
        assertTrue(UpdateVersionParser.compareVersions("v1.1.0", "1.0.99") > 0)
        assertTrue(UpdateVersionParser.compareVersions("2.0.0", "1.9.9") > 0)
        assertEquals(0, UpdateVersionParser.compareVersions("v1.0.9", "1.0.9"))
        assertTrue(UpdateVersionParser.compareVersions("1.0.8", "1.0.9") < 0)
    }

    @Test
    fun testIsUpdateNewer() {
        assertTrue(
            UpdateVersionParser.isUpdateNewer(
                currentVersionName = "1.0.9",
                currentVersionCode = 10,
                candidateVersionName = "1.0.10",
                candidateVersionCode = 11
            )
        )
        // Same versionName, higher build number (versionCode) -> newer
        assertTrue(
            UpdateVersionParser.isUpdateNewer(
                currentVersionName = "1.0.9",
                currentVersionCode = 10,
                candidateVersionName = "1.0.9",
                candidateVersionCode = 11
            )
        )
        // Equal versionName and versionCode -> not newer
        assertFalse(
            UpdateVersionParser.isUpdateNewer(
                currentVersionName = "1.0.9",
                currentVersionCode = 10,
                candidateVersionName = "1.0.9",
                candidateVersionCode = 10
            )
        )
        // Older versionName -> never trigger downgrade
        assertFalse(
            UpdateVersionParser.isUpdateNewer(
                currentVersionName = "1.0.9",
                currentVersionCode = 10,
                candidateVersionName = "1.0.8",
                candidateVersionCode = 9
            )
        )
    }

    @Test
    fun testParseGitHubReleaseJsonExtractsApkAsset() {
        val sampleJson = """
            {
              "tag_name": "v1.1.0",
              "name": "Limit Crosses v1.1.0",
              "draft": false,
              "html_url": "https://github.com/pankaj26-cmd/limit-crosses/releases/tag/v1.1.0",
              "published_at": "2026-12-08T12:00:00Z",
              "body": "VersionCode: 11\nAdded dark mode polish & faster usage sync.",
              "assets": [
                {
                  "name": "checksums.txt",
                  "size": 128,
                  "browser_download_url": "https://github.com/pankaj26-cmd/limit-crosses/releases/download/v1.1.0/checksums.txt"
                },
                {
                  "name": "LimitCrosses-debug.apk",
                  "size": 24052736,
                  "browser_download_url": "https://github.com/pankaj26-cmd/limit-crosses/releases/download/v1.1.0/LimitCrosses-debug.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = UpdateVersionParser.parseGitHubReleaseJson(sampleJson)
        assertNotNull(parsed)
        assertEquals("1.1.0", parsed!!.versionName)
        assertEquals(11, parsed.versionCode)
        assertEquals(
            "https://github.com/pankaj26-cmd/limit-crosses/releases/download/v1.1.0/LimitCrosses-debug.apk",
            parsed.apkDownloadUrl
        )
        assertEquals(24052736L, parsed.apkSizeBytes)
        assertTrue(parsed.releaseNotes.contains("Added dark mode polish"))
    }

    @Test
    fun testParseGitHubDraftReleaseReturnsNull() {
        val draftJson = """
            {
              "tag_name": "v1.2.0",
              "draft": true,
              "assets": []
            }
        """.trimIndent()

        assertNull(UpdateVersionParser.parseGitHubReleaseJson(draftJson))
    }

    @Test
    fun testParseUpdateManifestJson() {
        val manifestJson = """
            {
              "versionName": "1.0.9",
              "versionCode": 10,
              "apkUrl": "https://github.com/pankaj26-cmd/limit-crosses/releases/latest/download/LimitCrosses-debug.apk",
              "releaseNotes": "About & In-App Update feature added.",
              "releaseUrl": "https://github.com/pankaj26-cmd/limit-crosses/releases/latest",
              "apkSizeBytes": 24052736
            }
        """.trimIndent()

        val parsed = UpdateVersionParser.parseUpdateManifestJson(manifestJson)
        assertNotNull(parsed)
        assertEquals("1.0.9", parsed!!.versionName)
        assertEquals(10, parsed.versionCode)
        assertEquals(24052736L, parsed.apkSizeBytes)
    }

    @Test
    fun testSelectBestCandidatePrefersNewerOrApkAttached() {
        val relPageOnly = AppReleaseInfo(
            versionName = "1.1.0",
            versionCode = 11,
            apkDownloadUrl = "",
            releasePageUrl = "https://github.com/pankaj26-cmd/limit-crosses/releases/tag/v1.1.0"
        )
        val manifestWithApk = AppReleaseInfo(
            versionName = "1.1.0",
            versionCode = 11,
            apkDownloadUrl = "https://example.com/LimitCrosses.apk"
        )
        val older = AppReleaseInfo(
            versionName = "1.0.8",
            versionCode = 9,
            apkDownloadUrl = "https://example.com/old.apk"
        )

        val chosen = UpdateVersionParser.selectBestCandidate(relPageOnly, manifestWithApk, older)
        assertNotNull(chosen)
        assertEquals("1.1.0", chosen!!.versionName)
        assertEquals("https://example.com/LimitCrosses.apk", chosen.apkDownloadUrl)
    }

    @Test
    fun testFormatBytes() {
        assertEquals("512 B", UpdateVersionParser.formatBytes(512L))
        assertEquals("2 KB", UpdateVersionParser.formatBytes(2048L))
        assertEquals("22.9 MB", UpdateVersionParser.formatBytes(24052736L))
    }

    @Test
    fun testBuildCandidateDownloadUrlsAndVariantSelection() {
        val multiAssetJson = """
            {
              "tag_name": "v2.1.1",
              "draft": false,
              "assets": [
                {
                  "name": "LimitCrosses-debug.apk",
                  "size": 24744258,
                  "browser_download_url": "https://github.com/pankaj26-cmd/limit-crosses/releases/download/v2.1.1/LimitCrosses-debug.apk"
                },
                {
                  "name": "LimitCrosses-release.apk",
                  "size": 17992975,
                  "browser_download_url": "https://github.com/pankaj26-cmd/limit-crosses/releases/download/v2.1.1/LimitCrosses-release.apk"
                }
              ]
            }
        """.trimIndent()

        val releasePref = UpdateVersionParser.parseGitHubReleaseJson(multiAssetJson, preferDebugApk = false)!!
        assertEquals(
            "https://github.com/pankaj26-cmd/limit-crosses/releases/download/v2.1.1/LimitCrosses-release.apk",
            releasePref.apkDownloadUrl
        )
        assertEquals(1, releasePref.alternateApkUrls.size)

        val debugPref = UpdateVersionParser.parseGitHubReleaseJson(multiAssetJson, preferDebugApk = true)!!
        assertEquals(
            "https://github.com/pankaj26-cmd/limit-crosses/releases/download/v2.1.1/LimitCrosses-debug.apk",
            debugPref.apkDownloadUrl
        )

        val brokenManifest = AppReleaseInfo(
            versionName = "2.1.1",
            versionCode = 13,
            apkDownloadUrl = "https://github.com/pankaj26-cmd/limit-crosses/releases/latest/download/LimitCrosses-release.apk"
        )
        val candidates = UpdateVersionParser.buildCandidateDownloadUrls(
            release = brokenManifest,
            tagRelease = releasePref,
            latestRelease = debugPref
        )
        assertTrue(candidates.contains("https://github.com/pankaj26-cmd/limit-crosses/releases/latest/download/LimitCrosses-debug.apk"))
        assertTrue(candidates.contains("https://github.com/pankaj26-cmd/limit-crosses/releases/download/v2.1.1/LimitCrosses-release.apk"))
        assertTrue(candidates.contains("https://github.com/pankaj26-cmd/limit-crosses/releases/download/v2.1.1/LimitCrosses-debug.apk"))
    }

    @Test
    fun testBuildCandidateDownloadUrlsDoesNotFallbackToOlderReleaseVersion() {
        val targetV230 = AppReleaseInfo(
            versionName = "2.3.0",
            versionCode = 17,
            apkDownloadUrl = "https://github.com/pankaj26-cmd/limit-crosses/releases/download/v2.3.0/LimitCrosses-release.apk"
        )
        val liveV222 = AppReleaseInfo(
            versionName = "2.2.2",
            versionCode = 16,
            apkDownloadUrl = "https://github.com/pankaj26-cmd/limit-crosses/releases/download/v2.2.2/LimitCrosses-release.apk",
            alternateApkUrls = listOf("https://github.com/pankaj26-cmd/limit-crosses/releases/download/v2.2.2/LimitCrosses-debug.apk")
        )

        val candidates = UpdateVersionParser.buildCandidateDownloadUrls(
            release = targetV230,
            tagRelease = null,
            latestRelease = liveV222
        )

        assertFalse(candidates.any { it.contains("v2.2.2") })
        assertTrue(candidates.all { it.contains("v2.3.0") })
    }

    @Test
    fun testValidateDownloadedArchiveVersionPreventsSameOrStaleVersionInstall() {
        // Same version/build must be rejected (fixes installing v2.2.2 over v2.2.2 labeled as v2.3.0)
        val sameErr = UpdateVersionParser.validateDownloadedArchiveVersion(
            currentVersionName = "2.2.2",
            currentVersionCode = 16,
            targetVersionName = "2.3.0",
            targetVersionCode = 17,
            archiveVersionName = "2.2.2",
            archiveVersionCode = 16L
        )
        assertNotNull(sameErr)

        // Older than requested target even if newer than currently installed
        val targetMismatchErr = UpdateVersionParser.validateDownloadedArchiveVersion(
            currentVersionName = "2.2.0",
            currentVersionCode = 14,
            targetVersionName = "2.3.1",
            targetVersionCode = 18,
            archiveVersionName = "2.3.0",
            archiveVersionCode = 17L
        )
        assertNotNull(targetMismatchErr)

        // Genuine upgrade succeeds
        val validErr = UpdateVersionParser.validateDownloadedArchiveVersion(
            currentVersionName = "2.2.2",
            currentVersionCode = 16,
            targetVersionName = "2.3.1",
            targetVersionCode = 18,
            archiveVersionName = "2.3.1",
            archiveVersionCode = 18L
        )
        assertNull(validErr)
    }
}

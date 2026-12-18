package com.bistu.allthebistu.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun parseLatestRelease_returnsUpToDateForCurrentStableVersion() {
        val json = """
            {
              "tag_name": "stable-0.25",
              "name": "stable-0.25 (versionCode 69)",
              "draft": false,
              "prerelease": false,
              "body": "正式版说明",
              "html_url": "https://github.com/Azurite258/All-the-BISTU/releases/tag/stable-0.25",
              "assets": [
                {
                  "name": "All-the-BISTU-stable-0.25.apk",
                  "browser_download_url": "https://example.com/stable-0.25.apk",
                  "size": 11600000
                }
              ]
            }
        """.trimIndent()

        val result = AppUpdateParser.parseLatestRelease(
            jsonBody = json,
            currentVersionCode = 69,
            currentVersionName = "stable-0.25"
        )
        assertTrue(result is UpdateCheckResult.UpToDate)
    }

    @Test
    fun parseLatestRelease_ignoresPrereleaseAndDraft() {
        val preJson = """
            {
              "tag_name": "beta-0.26",
              "name": "beta-0.26 (vc70)",
              "draft": false,
              "prerelease": true,
              "body": "测试版",
              "assets": [
                { "name": "app.apk", "browser_download_url": "https://example.com/app.apk", "size": 100 }
              ]
            }
        """.trimIndent()
        val draftJson = preJson.replace("\"prerelease\": true", "\"draft\": true, \"prerelease\": false")

        assertTrue(AppUpdateParser.parseLatestRelease(preJson, 69, "stable-0.25") is UpdateCheckResult.UpToDate)
        assertTrue(AppUpdateParser.parseLatestRelease(draftJson, 69, "stable-0.25") is UpdateCheckResult.UpToDate)
    }

    @Test
    fun parseLatestRelease_detectsNewerVersionCodeSelectsReleaseApkAndParsesSha256() {
        val sha = "a".repeat(64)
        val json = """
            {
              "tag_name": "stable-0.26",
              "name": "All the BISTU 0.26",
              "draft": false,
              "prerelease": false,
              "body": "更新内容：\n- 自动追加笔记页\nversionCode: 70",
              "html_url": "https://github.com/Azurite258/All-the-BISTU/releases/tag/stable-0.26",
              "assets": [
                {
                  "name": "checksums.txt",
                  "browser_download_url": "https://example.com/checksums.txt",
                  "size": 256
                },
                {
                  "name": "All-the-BISTU-debug.apk",
                  "browser_download_url": "https://example.com/debug.apk",
                  "size": 12000000
                },
                {
                  "name": "All-the-BISTU-stable-0.26.apk",
                  "browser_download_url": "https://example.com/stable-0.26.apk",
                  "size": 11800000,
                  "digest": "sha256:$sha"
                }
              ]
            }
        """.trimIndent()

        val result = AppUpdateParser.parseLatestRelease(json, 69, "stable-0.25")
        assertTrue(result is UpdateCheckResult.Available)
        val release = (result as UpdateCheckResult.Available).release
        assertEquals("stable-0.26", release.tagName)
        assertEquals(70, release.versionCode)
        assertEquals("All-the-BISTU-stable-0.26.apk", release.asset.name)
        assertEquals(sha, release.asset.sha256)
    }

    @Test
    fun parseLatestRelease_fallsBackToSemverComparisonWhenVersionCodeAbsent() {
        val json = """
            {
              "tag_name": "v0.26.0",
              "name": "0.26.0",
              "draft": false,
              "prerelease": false,
              "body": "新特性",
              "assets": [
                {
                  "name": "All-the-BISTU-0.26.0.apk",
                  "browser_download_url": "https://example.com/0.26.0.apk",
                  "size": 1024
                }
              ]
            }
        """.trimIndent()

        val newer = AppUpdateParser.parseLatestRelease(json, 69, "stable-0.25")
        assertTrue(newer is UpdateCheckResult.Available)

        val same = AppUpdateParser.parseLatestRelease(json, 69, "stable-0.26.0")
        assertTrue(same is UpdateCheckResult.UpToDate)
    }

    @Test
    fun parseLatestRelease_returnsErrorWhenNoApkAssetPresent() {
        val json = """
            {
              "tag_name": "stable-0.26",
              "name": "stable-0.26 (vc70)",
              "draft": false,
              "prerelease": false,
              "body": "仅源码",
              "html_url": "https://github.com/Azurite258/All-the-BISTU/releases/tag/stable-0.26",
              "assets": [
                { "name": "notes.txt", "browser_download_url": "https://example.com/notes.txt", "size": 64 }
              ]
            }
        """.trimIndent()

        val result = AppUpdateParser.parseLatestRelease(json, 69, "stable-0.25")
        assertTrue(result is UpdateCheckResult.Error)
        assertEquals(
            "https://github.com/Azurite258/All-the-BISTU/releases/tag/stable-0.26",
            (result as UpdateCheckResult.Error).releasePageUrl
        )
    }

    @Test
    fun parseSha256Digest_validatesHexAndPrefix() {
        val hex = "0123456789abcdef".repeat(4)
        assertEquals(hex, AppUpdateParser.parseSha256Digest("sha256:${hex.uppercase()}"))
        assertEquals(hex, AppUpdateParser.parseSha256Digest(hex))
        assertNull(AppUpdateParser.parseSha256Digest("sha256:short"))
        assertNull(AppUpdateParser.parseSha256Digest("md5:$hex"))
        assertNull(AppUpdateParser.parseSha256Digest(null))
    }

    @Test
    fun shouldAutoCheck_respectsEnabledFlagAnd24HourCooldown() {
        val interval = AppUpdateParser.AUTO_CHECK_INTERVAL_MS
        assertFalse(AppUpdateParser.shouldAutoCheck(enabled = false, lastCheckedAtMs = 0L, nowMs = 1_000_000L))
        assertTrue(AppUpdateParser.shouldAutoCheck(enabled = true, lastCheckedAtMs = 0L, nowMs = 1_000_000L))
        assertFalse(
            AppUpdateParser.shouldAutoCheck(
                enabled = true,
                lastCheckedAtMs = 1_000_000L,
                nowMs = 1_000_000L + interval - 1_000L
            )
        )
        assertTrue(
            AppUpdateParser.shouldAutoCheck(
                enabled = true,
                lastCheckedAtMs = 1_000_000L,
                nowMs = 1_000_000L + interval
            )
        )
    }
}

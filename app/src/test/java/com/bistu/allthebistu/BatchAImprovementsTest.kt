package com.bistu.allthebistu

import com.bistu.allthebistu.ui.profile.DeveloperInfoFormatter
import com.bistu.allthebistu.ui.schedule.ScheduleRefreshPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2026-12-18 待办批次 A 纯逻辑单测：
 * - 课表启动刷新策略（缓存新鲜度判定与防重复刷新）
 * - 开发者模式设备信息与存储体积格式化
 */
class BatchAImprovementsTest {

    @Test
    fun scheduleRefreshPolicy_skipsNetworkWhenCacheIsFresh() {
        val now = 1_700_000_000_000L
        val fiveMinutesAgo = now - 5L * 60L * 1000L
        val twentyMinutesAgo = now - 20L * 60L * 1000L

        assertTrue(ScheduleRefreshPolicy.isCacheFresh(fiveMinutesAgo, now))
        assertFalse(ScheduleRefreshPolicy.isCacheFresh(twentyMinutesAgo, now))
        assertFalse(ScheduleRefreshPolicy.isCacheFresh(0L, now))
        assertFalse(ScheduleRefreshPolicy.isCacheFresh(now + 60_000L, now))

        // 未登录时不触发启动自动刷新
        assertFalse(
            ScheduleRefreshPolicy.shouldAutoRefreshOnStartup(
                isLoggedIn = false,
                hasCache = false,
                lastSyncAtMs = 0L,
                nowMs = now
            )
        )
        // 已登录但无缓存：必须刷新
        assertTrue(
            ScheduleRefreshPolicy.shouldAutoRefreshOnStartup(
                isLoggedIn = true,
                hasCache = false,
                lastSyncAtMs = 0L,
                nowMs = now
            )
        )
        // 已登录且缓存新鲜（<15分钟）：跳过启动强制转圈刷新
        assertFalse(
            ScheduleRefreshPolicy.shouldAutoRefreshOnStartup(
                isLoggedIn = true,
                hasCache = true,
                lastSyncAtMs = fiveMinutesAgo,
                nowMs = now
            )
        )
        // 已登录且缓存过期（>=15分钟）：触发后台刷新
        assertTrue(
            ScheduleRefreshPolicy.shouldAutoRefreshOnStartup(
                isLoggedIn = true,
                hasCache = true,
                lastSyncAtMs = twentyMinutesAgo,
                nowMs = now
            )
        )
    }

    @Test
    fun developerInfoFormatter_formatsBytesAndDeviceSummary() {
        assertEquals("0 B", DeveloperInfoFormatter.formatBytes(-5L))
        assertEquals("512 B", DeveloperInfoFormatter.formatBytes(512L))
        assertEquals("1.5 KB", DeveloperInfoFormatter.formatBytes(1536L))
        assertEquals("2.0 MB", DeveloperInfoFormatter.formatBytes(2L * 1024L * 1024L))

        val info = DeveloperInfoFormatter.formatDeviceInfo(
            versionName = "stable-0.25-hotfix-1218",
            versionCode = 70L,
            packageName = "com.bistu.allthebistu",
            manufacturer = "Google",
            model = "Pixel Tablet",
            androidRelease = "15",
            sdkInt = 35,
            widthClassLabel = "平板横屏 (Expanded)",
            screenWidthDp = 1280
        )
        assertTrue(info.contains("stable-0.25-hotfix-1218 (versionCode 70)"))
        assertTrue(info.contains("com.bistu.allthebistu"))
        assertTrue(info.contains("Android 15 (API 35)"))
        assertTrue(info.contains("Google Pixel Tablet"))
        assertTrue(info.contains("1280dp"))
    }
}

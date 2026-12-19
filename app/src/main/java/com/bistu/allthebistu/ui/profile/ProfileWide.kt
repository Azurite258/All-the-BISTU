package com.bistu.allthebistu.ui.profile

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import com.bistu.allthebistu.BuildConfig
import com.bistu.allthebistu.data.auth.TestAccount
import com.bistu.allthebistu.ui.adaptive.currentWindowWidthClass
import com.bistu.allthebistu.ui.login.AuthHolder
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.ai.AiConfig
import com.bistu.allthebistu.data.ai.AiProviders
import com.bistu.allthebistu.data.prefs.AppIconManager
import com.bistu.allthebistu.data.prefs.AppSettings
import com.bistu.allthebistu.data.prefs.CourseColorScheme
import com.bistu.allthebistu.data.prefs.CustomIconStore
import com.bistu.allthebistu.ui.icons.MonoIcons
import com.bistu.allthebistu.ui.theme.UiStyle
import com.bistu.allthebistu.ui.wide.HyperHeroBanner
import com.bistu.allthebistu.ui.wide.HyperIconBadge
import com.bistu.allthebistu.ui.wide.HyperKeyValueRow
import com.bistu.allthebistu.ui.wide.HyperSpecItem
import com.bistu.allthebistu.ui.wide.WideChip
import com.bistu.allthebistu.ui.wide.WideHairline
import com.bistu.allthebistu.ui.wide.WideSegmented
import com.bistu.allthebistu.ui.wide.WideSettingRow
import com.bistu.allthebistu.ui.wide.WideTabTransition
import com.bistu.allthebistu.ui.wide.WideTagChip
import com.bistu.allthebistu.ui.wide.WideTagKind
import com.bistu.allthebistu.ui.wide.rememberWideTokens
import com.bistu.allthebistu.ui.wide.wideBackdropShowsThrough
import com.bistu.allthebistu.ui.wide.wideCard
import com.bistu.allthebistu.ui.wide.wideTokens

internal enum class ProfileSection(
    val label: String,
    val keywords: String,
    val icon: ImageVector,
    val badgeColor: Color
) {
    OVERVIEW("我的应用", "概览 版本 状态 信息 设备", MonoIcons.Info, Color.Transparent),
    APPEARANCE("外观与风格", "界面 风格 主题 壁纸 字体 图标 配色", MonoIcons.Appearance, Color.Transparent),
    ACCOUNT("账号与同步", "教务 统一认证 超星 头像 昵称 登录", MonoIcons.Account, Color.Transparent),
    SCHEDULE("课表与提醒", "课前 提醒 闹钟 日历 作业", MonoIcons.Bell, Color.Transparent),
    AI("AI 与接口", "DeepSeek 模型 密钥 API Key 隐私", MonoIcons.AiConfig, Color.Transparent),
    DATA("数据与关于", "缓存 诊断 导出 快照 版本 开源", MonoIcons.Settings, Color.Transparent)
}

@Composable
internal fun ProfileWideScreen(
    settings: AppSettings,
    isLoggedIn: Boolean,
    chaoxingLoggedIn: Boolean = false,
    avatar: android.graphics.Bitmap?,
    isDark: Boolean,
    currentAppIcon: AppIconManager.Icon,
    onAppIconChange: (AppIconManager.Icon) -> Unit,
    customIcons: List<CustomIconStore.Item>,
    currentCustomId: String?,
    onPickCustomIcon: (Uri) -> Unit,
    onUseCustomIcon: (String) -> Unit,
    onRemoveCustomIcon: (String) -> Unit,
    onUiStyleChange: (Int) -> Unit,
    onThemeModeChange: (Int) -> Unit,
    onColorSchemeChange: (Int) -> Unit,
    onFontLevelChange: (Int) -> Unit,
    onAiChatSidebarChange: (Boolean) -> Unit = {},
    onWallpaperScrimChange: (Int) -> Unit,
    onOpenAccount: () -> Unit,
    onLogin: () -> Unit,
    onLogout: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenChaoxing: () -> Unit = {},
    onOpenReminders: () -> Unit,
    onExport: () -> Unit,
    onAbout: () -> Unit,
    checkingUpdate: Boolean = false,
    onCheckUpdate: () -> Unit = {},
    onAutoUpdateCheckChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var section by remember { mutableStateOf(ProfileSection.OVERVIEW) }
    var searchQuery by remember { mutableStateOf("") }
    var showWallpaper by remember { mutableStateOf(false) }
    var showAppIcons by remember { mutableStateOf(false) }
    var showDevDialog by remember { mutableStateOf(false) }
    var cacheTick by remember { mutableIntStateOf(0) }
    var cacheSize by remember { mutableStateOf(0L) }
    val t = rememberWideTokens(isDark = isDark)
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val version = remember { wideVersionName(context) }

    androidx.compose.runtime.LaunchedEffect(cacheTick) {
        cacheSize = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            dirSize(context.cacheDir)
        }
    }

    val q = searchQuery.trim()
    fun matches(item: ProfileSection): Boolean =
        q.isEmpty() || item.label.contains(q, ignoreCase = true) || item.keywords.contains(q, ignoreCase = true)

    Row(modifier = modifier.fillMaxSize()) {
        // ══════════════════════════════════════════════════════
        // 左侧导航栏（仿小米 HyperOS 平板设置左栏：大标题 + 搜索胶囊 + 分组白卡）
        // ══════════════════════════════════════════════════════
        Column(
            modifier = Modifier
                .width(332.dp)
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "设置",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = t.textPrimary,
                modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
            )

            // 胶囊搜索框：浅色用通透的白色玻璃胶囊，不再用灰底
            val searchShape = RoundedCornerShape(99.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(searchShape)
                    .background(
                        if (!t.isDark) {
                            Brush.horizontalGradient(
                                listOf(Color(0xD9FFFFFF), Color(0xB8F4F7FF))
                            )
                        } else {
                            SolidColor(t.searchBg)
                        }
                    )
                    .border(1.dp, if (!t.isDark) Color(0xA6FFFFFF) else Color.Transparent, searchShape)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = MonoIcons.Search,
                    contentDescription = null,
                    tint = if (!t.isDark) Color(0xCC007AFF) else t.textMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 14.sp, color = t.textPrimary),
                    cursorBrush = SolidColor(t.accent),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                "搜索设置项",
                                fontSize = 14.sp,
                                color = if (!t.isDark) Color(0xA63C3C43) else t.textMuted
                            )
                        }
                        inner()
                    }
                )
            }

            Spacer(Modifier.height(2.dp))

            // ── 第一组：账号 + 我的应用 + 外观与风格 ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wideCard(t)
                    .clip(RoundedCornerShape(t.cardRadius))
            ) {
                if (q.isEmpty()) {
                    HyperAccountRow(
                        avatar = avatar,
                        nickname = settings.nickname,
                        isLoggedIn = isLoggedIn,
                        onClick = { if (isLoggedIn) onOpenAccount() else onLogin() }
                    )
                }
                if (matches(ProfileSection.OVERVIEW)) {
                    HyperNavRow(
                        item = ProfileSection.OVERVIEW,
                        selected = section == ProfileSection.OVERVIEW,
                        trailingText = null,
                        onClick = { section = ProfileSection.OVERVIEW }
                    )
                }
                if (matches(ProfileSection.APPEARANCE)) {
                    HyperNavRow(
                        item = ProfileSection.APPEARANCE,
                        selected = section == ProfileSection.APPEARANCE,
                        trailingText = UiStyle.displayLabel(UiStyle.IOS, isTablet = true),
                        onClick = { section = ProfileSection.APPEARANCE }
                    )
                }
            }

            // ── 第二组：账号与同步 + 课表与提醒 + AI 与接口 ──
            val group2 = listOf(ProfileSection.ACCOUNT, ProfileSection.SCHEDULE, ProfileSection.AI)
                .filter(::matches)
            if (group2.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wideCard(t)
                        .clip(RoundedCornerShape(t.cardRadius))
                ) {
                    group2.forEach { item ->
                        val status = when (item) {
                            ProfileSection.ACCOUNT -> if (isLoggedIn) "BISTU" else "未登录"
                            ProfileSection.SCHEDULE -> if (settings.reminderEnabled) "已开启" else "已关闭"
                            ProfileSection.AI -> if (settings.hasAiKey) "已配置" else "未配置"
                            else -> null
                        }
                        HyperNavRow(
                            item = item,
                            selected = section == item,
                            trailingText = status,
                            onClick = { section = item }
                        )
                    }
                }
            }

            // ── 第三组：数据与关于 ──
            if (matches(ProfileSection.DATA)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wideCard(t)
                        .clip(RoundedCornerShape(t.cardRadius))
                ) {
                    HyperNavRow(
                        item = ProfileSection.DATA,
                        selected = section == ProfileSection.DATA,
                        trailingText = version,
                        onClick = { section = ProfileSection.DATA }
                    )
                }
            }
        }

        // 极细双栏分隔线
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(0.5.dp)
                .background(t.divider)
        )

        // ══════════════════════════════════════════════════════
        // 右侧详情区
        // ══════════════════════════════════════════════════════
        val rightScroll = rememberScrollState()
        val density = LocalDensity.current
        val heroCollapseThresholdPx = with(density) { 120.dp.toPx() }
        val showStickyTitle = section != ProfileSection.OVERVIEW || rightScroll.value > heroCollapseThresholdPx
        val stickyAlpha by animateFloatAsState(
            targetValue = if (showStickyTitle) 1f else 0f,
            animationSpec = tween(180),
            label = "stickyTitleAlpha"
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rightScroll)
                    .padding(bottom = 32.dp)
            ) {
                if (section == ProfileSection.OVERVIEW) {
                    // 仿小米 HyperOS 4 顶栏极光渐变 Hero（通栏铺顶，向上滚平滑过渡到居中标题栏）
                    HyperHeroBanner(
                        title = "All the BISTU",
                        subtitle = version,
                        height = 250.dp
                    )
                } else {
                    Spacer(Modifier.windowInsetsPadding(WindowInsets.statusBars))
                    Spacer(Modifier.height(56.dp))
                }

                WideTabTransition(targetState = section) { activeSection ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (activeSection) {
                            ProfileSection.OVERVIEW -> {
                                OverviewDetailContent(
                                    settings = settings,
                                    isLoggedIn = isLoggedIn,
                                    chaoxingLoggedIn = chaoxingLoggedIn,
                                    version = version,
                                    onJumpAppearance = { section = ProfileSection.APPEARANCE },
                                    onJumpAccount = { section = ProfileSection.ACCOUNT },
                                    onExport = onExport,
                                    onAbout = onAbout
                                )
                            }

                            ProfileSection.APPEARANCE -> {
                                WideSectionSubtitle("主题与显示")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wideCard(t)
                                    .padding(horizontal = 20.dp)
                            ) {
                                WideSettingRow(title = "主题模式") {
                                    WideSegmented(
                                        options = listOf("跟随系统" to 0, "浅色" to 1, "深色" to 2),
                                        selected = settings.themeMode,
                                        onSelect = onThemeModeChange
                                    )
                                }
                                WideSettingRow(title = "强调配色") {
                                    ColorDots(
                                        current = settings.colorScheme,
                                        isDark = isDark,
                                        onChange = onColorSchemeChange
                                    )
                                }
                                WideSettingRow(title = "字体档位") {
                                    WideSegmented(
                                        options = listOf("紧凑" to 0, "标准" to 1, "舒适" to 2),
                                        selected = settings.fontLevel,
                                        onSelect = onFontLevelChange
                                    )
                                }
                                WideSettingRow(title = "AI 对话列表") {
                                    WideSegmented(
                                        options = listOf("悬浮面板" to 0, "左侧栏" to 1),
                                        selected = if (settings.aiChatSidebarEnabled) 1 else 0,
                                        onSelect = { onAiChatSidebarChange(it == 1) }
                                    )
                                }
                                WideSettingRow(
                                    title = "全局壁纸与暗度",
                                    subtitle = if (showWallpaper) "拖动滑块调整蒙层暗度"
                                    else "默认画布 · 蒙层暗度 ${settings.wallpaperScrim}%"
                                ) {
                                    WideChip(
                                        text = if (showWallpaper) "收起" else "更换",
                                        onClick = { showWallpaper = !showWallpaper }
                                    )
                                }
                            }
                            if (showWallpaper) {
                                WallpaperBlock(
                                    scrim = settings.wallpaperScrim,
                                    onScrimChange = onWallpaperScrimChange
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wideCard(t)
                                    .padding(horizontal = 20.dp)
                            ) {
                                WideSettingRow(
                                    title = "桌面图标",
                                    subtitle = "切换桌面上的应用图标"
                                ) {
                                    WideChip(
                                        text = if (showAppIcons) "收起" else "更换",
                                        onClick = { showAppIcons = !showAppIcons }
                                    )
                                }
                            }
                            if (showAppIcons) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .wideCard(t)
                                        .padding(16.dp)
                                ) {
                                    AppIconSection(
                                        current = currentAppIcon,
                                        onSelect = onAppIconChange,
                                        customIcons = customIcons,
                                        currentCustomId = currentCustomId,
                                        onPickCustom = onPickCustomIcon,
                                        onUseCustom = onUseCustomIcon,
                                        onRemoveCustom = onRemoveCustomIcon
                                    )
                                }
                            }
                        }

                        ProfileSection.ACCOUNT -> {
                            WideSectionSubtitle("校园账号")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wideCard(t)
                                    .padding(horizontal = 20.dp)
                            ) {
                                WideSettingRow(
                                    title = "教务（统一认证）",
                                    subtitle = if (isLoggedIn) "已登录 · 账号密码只存在本机"
                                    else "未登录 · 点击右侧登录校园账号"
                                ) {
                                    WideChip(
                                        text = if (isLoggedIn) "退出" else "登录",
                                        primary = !isLoggedIn,
                                        onClick = if (isLoggedIn) onLogout else onLogin
                                    )
                                }
                                WideSettingRow(
                                    title = "超星学习通",
                                    subtitle = if (chaoxingLoggedIn) "已登录 · 作业与通知自动同步"
                                    else "未登录 · 登录后同步作业与考试"
                                ) {
                                    WideChip(text = if (chaoxingLoggedIn) "重登" else "登录", onClick = onOpenChaoxing)
                                }
                            }
                            WideSectionSubtitle("个人资料", modifier = Modifier.padding(top = 4.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wideCard(t)
                            ) {
                                HyperKeyValueRow(
                                    title = "昵称与头像",
                                    value = settings.nickname.ifBlank { "未设置" },
                                    onClick = onOpenAccount
                                )
                            }
                        }

                        ProfileSection.SCHEDULE -> {
                            WideSectionSubtitle("课表与作业提醒")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wideCard(t)
                                    .padding(horizontal = 20.dp)
                            ) {
                                WideSettingRow(
                                    title = "课前精确提醒",
                                    subtitle = if (settings.reminderEnabled) {
                                        "已开启 · 提前 ${settings.reminderAdvanceMinutes} 分钟"
                                    } else "已关闭"
                                ) {
                                    WideChip(
                                        text = if (settings.reminderEnabled) "调整" else "开启",
                                        primary = !settings.reminderEnabled,
                                        onClick = onOpenReminders
                                    )
                                }
                                WideSettingRow(
                                    title = "超星作业截止前提醒",
                                    subtitle = "截止前 6 小时 · 开启总提醒后自动生效，无法单独关闭"
                                ) {
                                    if (settings.reminderEnabled) {
                                        WideTagChip("已开启", kind = WideTagKind.Ok)
                                    } else {
                                        WideTagChip("已关闭")
                                    }
                                }
                                WideSettingRow(
                                    title = "写入系统日历",
                                    subtitle = if (settings.calendarSyncEnabled) "已开启 · 课程已写入本机日历"
                                    else "未开启"
                                ) {
                                    WideChip(text = "立即设置", onClick = onOpenReminders)
                                }
                            }
                        }

                        ProfileSection.AI -> {
                            val provider = AiProviders.ALL[AiProviders.matchOf(settings.aiConfig)]
                            val keyTitle = if (provider.name == "自定义") "AI API Key" else "${provider.name} API Key"
                            WideSectionSubtitle("AI 接口")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wideCard(t)
                                    .padding(horizontal = 20.dp)
                            ) {
                                WideSettingRow(
                                    title = keyTitle,
                                    subtitle = if (settings.hasAiKey) "已配置" else "未配置"
                                ) {
                                    WideChip(
                                        text = if (settings.hasAiKey) "修改" else "去配置",
                                        primary = true,
                                        onClick = onOpenAiSettings
                                    )
                                }
                                WideSettingRow(
                                    title = "模型",
                                    subtitle = settings.aiModel.ifBlank { AiConfig.DEFAULT_MODEL }
                                ) {
                                    WideChip(text = "更换", onClick = onOpenAiSettings)
                                }
                            }
                        }

                        ProfileSection.DATA -> {
                            WideSectionSubtitle("数据与关于")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wideCard(t)
                            ) {
                                HyperKeyValueRow(
                                    title = "应用缓存",
                                    value = "${formatBytes(cacheSize)} · 点击清理",
                                    onClick = {
                                        scope.launch {
                                            val freed = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                clearCache(context)
                                            }
                                            cacheTick++
                                            Toast.makeText(
                                                context,
                                                if (freed > 0) "已清理 ${formatBytes(freed)} 缓存" else "缓存已经是空的",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                                HyperKeyValueRow(
                                    title = "导出诊断快照",
                                    value = "日志 + 自动脱敏",
                                    onClick = onExport
                                )
                                HyperKeyValueRow(
                                    title = "当前版本",
                                    value = version,
                                    onClick = onAbout
                                )
                                HyperKeyValueRow(
                                    title = "检查更新",
                                    value = if (checkingUpdate) "正在检查…" else "GitHub Releases",
                                    onClick = { if (!checkingUpdate) onCheckUpdate() }
                                )
                                WideSettingRow(
                                    title = "启动时自动检查更新",
                                    subtitle = if (settings.autoUpdateCheck) "每 24 小时静默检查一次正式版" else "已关闭"
                                ) {
                                    WideChip(
                                        text = if (settings.autoUpdateCheck) "已开启" else "已关闭",
                                        primary = settings.autoUpdateCheck,
                                        height = 28.dp,
                                        onClick = { onAutoUpdateCheckChange(!settings.autoUpdateCheck) }
                                    )
                                }
                                HyperKeyValueRow(
                                    title = "开源仓库",
                                    value = "All-the-BISTU",
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse("https://github.com/Azurite258/All-the-BISTU")
                                                )
                                            )
                                        }.onFailure {
                                            Toast.makeText(context, "没有可用的浏览器", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                HyperKeyValueRow(
                                    title = "开发者模式",
                                    value = "诊断与存储信息",
                                    onClick = { showDevDialog = true }
                                )
                            }
                        }
                    }
                    }
                }
            }

            // 居中吸顶标题栏（仿小米设置滚动后浮现的「我的设备」顶栏）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(stickyAlpha)
                    .background(
                        if (!t.isDark && wideBackdropShowsThrough(t)) {
                            Color.Transparent
                        } else {
                            t.pageBg.copy(alpha = 0.94f)
                        }
                    )
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .height(52.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = section.label,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textPrimary
                )
            }
        }
    }

    if (showDevDialog) {
        var devStats by remember { mutableStateOf<Triple<Long, Long, Int>?>(null) }
        var devRefreshTick by remember { mutableIntStateOf(0) }
        val widthClass = currentWindowWidthClass()
        val screenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
        val versionCode = remember { versionCodeOf(context) }
        val deviceInfo = remember(version, versionCode, widthClass, screenWidthDp) {
            DeveloperInfoFormatter.formatDeviceInfo(
                versionName = version,
                versionCode = versionCode,
                packageName = context.packageName,
                manufacturer = Build.MANUFACTURER.orEmpty(),
                model = Build.MODEL.orEmpty(),
                androidRelease = Build.VERSION.RELEASE.orEmpty(),
                sdkInt = Build.VERSION.SDK_INT,
                widthClassLabel = widthClass.name,
                screenWidthDp = screenWidthDp
            )
        }
        androidx.compose.runtime.LaunchedEffect(devRefreshTick) {
            devStats = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val cSize = dirSize(context.cacheDir)
                val fSize = dirSize(context.filesDir)
                val nCount = runCatching {
                    java.io.File(context.filesDir, "notes").listFiles()
                        ?.count { it.isFile && it.name.endsWith(".json") } ?: 0
                }.getOrDefault(0)
                Triple(cSize, fSize, nCount)
            }
        }
        AlertDialog(
            onDismissRequest = { showDevDialog = false },
            title = { Text("开发者模式 · 诊断与调试") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(deviceInfo, fontSize = 12.5.sp, lineHeight = 18.sp)
                    Text("缓存目录：${devStats?.let { formatBytes(it.first) } ?: "计算中…"}", fontSize = 12.5.sp)
                    Text("数据目录：${devStats?.let { formatBytes(it.second) } ?: "计算中…"}", fontSize = 12.5.sp)
                    Text("笔记本文件：${devStats?.third?.let { "$it 个" } ?: "计算中…"}", fontSize = 12.5.sp)
                    Text(
                        "AI 模型：${if (settings.hasAiKey) "已配置（${settings.aiModel.ifBlank { AiConfig.DEFAULT_MODEL }}）" else "未配置"}",
                        fontSize = 12.5.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WideChip(
                            text = "复制信息",
                            onClick = { copyTextToClipboard(context, "dev_info", deviceInfo) }
                        )
                        WideChip(
                            text = "清理缓存",
                            onClick = {
                                scope.launch {
                                    val freed = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        clearCache(context)
                                    }
                                    cacheTick++
                                    devRefreshTick++
                                    Toast.makeText(
                                        context,
                                        if (freed > 0) "已清理 ${formatBytes(freed)} 缓存" else "缓存已经是空的",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WideChip(
                            text = "重建提醒",
                            onClick = {
                                rescheduleAllReminders(context)
                                Toast.makeText(context, "已重新排程课程、日程与作业提醒", Toast.LENGTH_SHORT).show()
                            }
                        )
                        WideChip(
                            text = "导出诊断",
                            onClick = {
                                showDevDialog = false
                                onExport()
                            }
                        )
                    }
                    if (BuildConfig.DEBUG && TestAccount.ENABLED) {
                        val isTest = AuthHolder.isTestSession
                        WideChip(
                            text = if (isTest) "退出演示模式（Debug）" else "进入演示模式（Debug）",
                            primary = !isTest,
                            onClick = {
                                if (isTest) {
                                    showDevDialog = false
                                    onLogout()
                                } else {
                                    AuthHolder.setTestSession(context, TestAccount.newProfile())
                                    Toast.makeText(context, "已进入演示数据模式", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDevDialog = false }) { Text("关闭") } }
        )
    }

}

private fun dirSize(dir: java.io.File?): Long {
    if (dir == null || !dir.exists()) return 0L
    return runCatching {
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)
}

private fun clearCache(context: Context): Long {
    val cache = context.cacheDir ?: return 0L
    var freed = 0L
    runCatching {
        cache.listFiles()?.forEach { child ->
            freed += dirSize(child)
            child.deleteRecursively()
        }
    }
    return freed
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(java.util.Locale.US, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

// ══════════════════════════════════════════════════════════════
// 右侧「我的应用」概览板块（仿小米「我的设备」三段式白卡布局）
// ══════════════════════════════════════════════════════════════

@Composable
private fun OverviewDetailContent(
    settings: AppSettings,
    isLoggedIn: Boolean,
    chaoxingLoggedIn: Boolean,
    version: String,
    onJumpAppearance: () -> Unit,
    onJumpAccount: () -> Unit,
    onExport: () -> Unit,
    onAbout: () -> Unit
) {
    val t = rememberWideTokens()
    val themeName = when (settings.themeMode) {
        1 -> "浅色"
        2 -> "深色"
        else -> "跟随系统"
    }
    val fontName = when (settings.fontLevel) {
        0 -> "紧凑"
        2 -> "舒适"
        else -> "标准"
    }
    val provider = AiProviders.ALL[AiProviders.matchOf(settings.aiConfig)]

    // ── 卡片 1：关键信息键值对（仿「设备名称 / 存储空间 / OS 版本」）──
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wideCard(t)
    ) {
        HyperKeyValueRow(
            title = "用户昵称",
            value = settings.nickname.ifBlank { if (isLoggedIn) "BISTU 同学" else "未登录" },
            onClick = onJumpAccount
        )
        HyperKeyValueRow(
            title = "界面风格",
            value = UiStyle.displayLabel(UiStyle.IOS, isTablet = true),
            onClick = onJumpAppearance
        )
        HyperKeyValueRow(
            title = "应用版本",
            value = version,
            showChevron = false
        )
    }

    // ── 卡片 2：状态参数双列网格（仿「小新 Pad 2024」硬件参数大卡）──
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wideCard(t)
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Text(
            text = "All the BISTU",
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = t.textPrimary
        )
        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            HyperSpecItem(
                value = if (isLoggedIn) "已连接 · 统一认证" else "未登录",
                label = "教务系统",
                modifier = Modifier.weight(1f)
            )
            HyperSpecItem(
                value = if (chaoxingLoggedIn) "已同步" else "未登录",
                label = "超星学习通",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            HyperSpecItem(
                value = if (settings.reminderEnabled) "提前 ${settings.reminderAdvanceMinutes} 分钟" else "已关闭",
                label = "课前提醒",
                modifier = Modifier.weight(1f)
            )
            HyperSpecItem(
                value = "$themeName · $fontName",
                label = "主题与字体",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            HyperSpecItem(
                value = if (settings.hasAiKey) provider.name else "未配置",
                label = "AI 计划引擎",
                modifier = Modifier.weight(1f)
            )
            HyperSpecItem(
                value = if (settings.calendarSyncEnabled) "已写入系统日历" else "仅本机提醒",
                label = "日历同步",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = "数据与隐私",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = t.textPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "本机离线存储  |  分享自动脱敏",
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = t.textPrimary
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "隐私保护机制",
            fontSize = 12.sp,
            color = if (!t.isDark) Color(0xA63C3C43) else t.textMuted
        )
    }

    // ── 卡片 3：快捷操作列表（仿「全部参数与信息 / 备份与恢复 / 维修模式」）──
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wideCard(t)
    ) {
        HyperKeyValueRow(
            title = "外观与界面风格",
            value = "",
            onClick = onJumpAppearance
        )
        HyperKeyValueRow(
            title = "导出诊断快照",
            value = "",
            onClick = onExport
        )
        HyperKeyValueRow(
            title = "关于与致谢",
            value = "",
            onClick = onAbout
        )
    }
}

// ══════════════════════════════════════════════════════════════
// 左栏组件
// ══════════════════════════════════════════════════════════════

@Composable
private fun HyperAccountRow(
    avatar: android.graphics.Bitmap?,
    nickname: String,
    isLoggedIn: Boolean,
    onClick: () -> Unit
) {
    val t = rememberWideTokens()
    val light = !t.isDark
    val displayName = nickname.ifBlank { if (isLoggedIn) "BISTU 同学" else "登录校园账号" }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(if (isLoggedIn || light) t.accentSoft else t.pill),
            contentAlignment = Alignment.Center
        ) {
            if (avatar != null) {
                Image(
                    bitmap = avatar.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(42.dp).clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = MonoIcons.Person,
                    contentDescription = null,
                    tint = if (isLoggedIn || light) t.accent else t.textMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
                color = t.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (isLoggedIn) "北京信息科技大学 · 已登录" else "享受课表同步与更多服务",
                fontSize = 12.sp,
                color = if (light) Color(0xA63C3C43) else t.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!isLoggedIn) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE53935))
            )
        }
    }
}

@Composable
private fun HyperNavRow(
    item: ProfileSection,
    selected: Boolean,
    trailingText: String?,
    onClick: () -> Unit
) {
    val t = rememberWideTokens()
    val light = !t.isDark
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .background(
                when {
                    selected && light -> Brush.horizontalGradient(
                        listOf(Color(0x2E007AFF), Color(0x08007AFF))
                    )
                    selected -> SolidColor(t.rowSelected)
                    else -> SolidColor(Color.Transparent)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HyperIconBadge(
            icon = item.icon,
            backgroundColor = when {
                light && selected -> Color(0x2E007AFF)
                light -> Color(0x14007AFF)
                else -> t.pill
            },
            iconTint = when {
                light -> t.accent
                selected -> t.textPrimary
                else -> t.textSecondary
            },
            size = 30.dp
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = item.label,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = t.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailingText,
                fontSize = 13.sp,
                color = if (light) Color(0xA63C3C43) else t.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ══════════════════════════════════════════════════════════════
// 右栏辅助组件
// ══════════════════════════════════════════════════════════════

@Composable
private fun WideSectionSubtitle(text: String, modifier: Modifier = Modifier) {
    val t = rememberWideTokens()
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = if (!t.isDark) Color(0xA63C3C43) else t.textMuted,
        modifier = modifier.padding(start = 6.dp)
    )
}

@Composable
private fun ColorDots(
    current: Int,
    isDark: Boolean,
    onChange: (Int) -> Unit
) {
    val t = rememberWideTokens(isDark = isDark)
    // 深色下降低圆点的饱和度，避免几颗高饱和色块在暗色卡片上过于扎眼
    val dots = if (isDark) listOf(
        Color(0xFF7193D6) to CourseColorScheme.FOLLOW_STYLE,
        Color(0xFFC98D5E) to CourseColorScheme.SCHOOL,
        Color(0xFF838BC6) to CourseColorScheme.MORANDI,
        Color(0xFF62A991) to CourseColorScheme.DOPAMINE
    ) else listOf(
        Color(0xFF2563EB) to CourseColorScheme.FOLLOW_STYLE,
        Color(0xFFFF6900) to CourseColorScheme.SCHOOL,
        Color(0xFF5E6AD2) to CourseColorScheme.MORANDI,
        Color(0xFF10B981) to CourseColorScheme.DOPAMINE
    )
    Row(horizontalArrangement = Arrangement.spacedBy(if (isDark) 12.dp else 10.dp)) {
        dots.forEach { (color, value) ->
            val selected = current == value
            Box(
                modifier = Modifier
                    .size(if (isDark) 20.dp else 22.dp)
                    .clip(CircleShape)
                    .then(
                        if (selected) Modifier.border(
                            width = if (isDark) 1.5.dp else 2.dp,
                            color = if (isDark) Color(0xB3FFFFFF) else t.textPrimary,
                            shape = CircleShape
                        ).padding(if (isDark) 3.5.dp else 3.dp)
                        else Modifier
                    )
                    .clip(CircleShape)
                    .background(color)
                    .clickable { onChange(value) }
            )
        }
    }
}

private fun wideVersionName(context: android.content.Context): String =
    runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "alpha-0.29-a"
    }.getOrDefault("alpha-0.29-a")

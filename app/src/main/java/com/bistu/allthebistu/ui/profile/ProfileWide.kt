package com.bistu.allthebistu.ui.profile

import android.net.Uri
import android.widget.Toast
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
    onWallpaperScrimChange: (Int) -> Unit,
    onOpenAccount: () -> Unit,
    onLogin: () -> Unit,
    onLogout: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onVisionModelChange: (String) -> Unit = {},
    onOpenReminders: () -> Unit,
    onExport: () -> Unit,
    onAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var section by remember { mutableStateOf(ProfileSection.OVERVIEW) }
    var searchQuery by remember { mutableStateOf("") }
    var showWallpaper by remember { mutableStateOf(false) }
    var showAppIcons by remember { mutableStateOf(false) }
    var showVisionDialog by remember { mutableStateOf(false) }
    val t = rememberWideTokens(isDark = isDark)
    val context = LocalContext.current
    val version = remember { wideVersionName(context) }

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

            // 胶囊搜索框（无硬边框）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(t.searchBg)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = MonoIcons.Search,
                    contentDescription = null,
                    tint = t.textMuted,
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
                            Text("搜索设置项", fontSize = 14.sp, color = t.textMuted)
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
                        trailingText = "iOS 液态玻璃",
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
                                WideSectionSubtitle("界面风格")
                                // 平板宽屏统一保留「iOS 液态玻璃」唯一视觉语言（手机端风格设置不受影响）
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .wideCard(t)
                                        .padding(horizontal = 20.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    StyleSwatchCard(
                                        style = UiStyle.IOS,
                                        isDark = isDark,
                                        selected = true,
                                        onClick = { onUiStyleChange(UiStyle.IOS) },
                                        modifier = Modifier.width(172.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "iOS 液态玻璃",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = t.textPrimary
                                            )
                                            WideTagChip("平板统一风格", kind = WideTagKind.Normal)
                                        }
                                        Text(
                                            text = "平板宽屏全页统一采用通透液态玻璃与黑白简笔图标体系，浅/深色跟随下方主题模式自动适配。",
                                            fontSize = 12.5.sp,
                                            lineHeight = 19.sp,
                                            color = t.textSecondary
                                        )
                                    }
                                }

                                WideSectionSubtitle("主题与显示", modifier = Modifier.padding(top = 6.dp))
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
                                    WideChip(text = "管理", onClick = onOpenAccount)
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
                            WideHint("课表、备注与隐藏改动只保存在本机，不会同步回教务系统。")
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
                                    subtitle = "截止前 6 小时 · 随课前提醒一起生效"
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
                            WideHint("提醒只在本机排闹钟，不联网；关掉之后已排的提醒会一起撤销。")
                        }

                        ProfileSection.AI -> {
                            val provider = AiProviders.ALL[AiProviders.matchOf(settings.aiConfig)]
                            val keyTitle = if (provider.name == "自定义") "AI API Key" else "${provider.name} API Key"
                            WideSectionSubtitle("AI 接口与隐私边界")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wideCard(t)
                                    .padding(horizontal = 20.dp)
                            ) {
                                WideSettingRow(
                                    title = keyTitle,
                                    subtitle = if (settings.hasAiKey) "已配置 · 密钥只保存在本机"
                                    else "未配置 · 配置后才能生成学习计划"
                                ) {
                                    WideChip(
                                        text = if (settings.hasAiKey) "修改密钥" else "去配置",
                                        primary = true,
                                        onClick = onOpenAiSettings
                                    )
                                }
                                WideSettingRow(
                                    title = "默认模型",
                                    subtitle = settings.aiModel.ifBlank { AiConfig.DEFAULT_MODEL }
                                ) {
                                    WideChip(text = "更换", onClick = onOpenAiSettings)
                                }
                                WideSettingRow(
                                    title = "视觉模型（圈画提问）",
                                    subtitle = settings.visionModel.ifBlank { "未配置 · 用于笔记圈画提问" }
                                ) {
                                    WideChip(
                                        text = if (settings.visionModel.isBlank()) "去配置" else "修改",
                                        onClick = { showVisionDialog = true }
                                    )
                                }
                                WideSettingRow(
                                    title = "隐私边界",
                                    subtitle = "待办与课表只在点「生成」时发给模型，其余数据不出本机"
                                ) {}
                            }
                            WideHint("密钥保存在本机设置里，换机要重新填。")
                        }

                        ProfileSection.DATA -> {
                            WideSectionSubtitle("数据与关于")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wideCard(t)
                            ) {
                                HyperKeyValueRow(
                                    title = "Room 离线缓存",
                                    value = "本机存储",
                                    showChevron = false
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
                                    title = "开源仓库",
                                    value = "All_the_BISTU",
                                    onClick = {
                                        Toast.makeText(
                                            context,
                                            "github.com/Azurite258/All_the_BISTU",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )
                            }
                            WideHint(
                                "诊断包里含最近的运行日志和接口原始响应，分享前会自动隐藏学号、姓名、" +
                                    "手机号、Cookie 与令牌，但仍只该发给可信的人。"
                            )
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
                    .background(t.pageBg.copy(alpha = 0.94f))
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

    if (showVisionDialog) {
        VisionModelDialog(
            initial = settings.visionModel,
            onDismiss = { showVisionDialog = false },
            onSave = { model ->
                onVisionModelChange(model)
                showVisionDialog = false
                Toast.makeText(
                    context,
                    if (model.isBlank()) "已清空视觉模型" else "已保存视觉模型：$model",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}

@Composable
private fun VisionModelDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val t = rememberWideTokens()
    var input by remember { mutableStateOf(initial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("视觉模型（圈画提问）") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "用于笔记页「圈画提问」发送图片；沿用当前的接口地址与 API Key。",
                    fontSize = 12.5.sp,
                    color = t.textSecondary
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.trim().take(80) },
                    singleLine = true,
                    placeholder = { Text("例如：qwen-vl-plus / gpt-4o") },
                    textStyle = TextStyle(fontSize = 14.sp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = t.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(input.trim()) }) {
                Text("保存")
            }
        },
        dismissButton = {
            Row {
                if (initial.isNotBlank() || input.isNotBlank()) {
                    TextButton(onClick = { onSave("") }) {
                        Text("清空")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("取消")
                }
            }
        }
    )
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
            value = "iOS 液态玻璃",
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
            color = t.textMuted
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
                .background(if (isLoggedIn) t.accentSoft else t.pill),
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
                    tint = if (isLoggedIn) t.accent else t.textMuted,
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
                color = t.textMuted,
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .background(if (selected) t.rowSelected else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HyperIconBadge(
            icon = item.icon,
            backgroundColor = t.pill,
            iconTint = if (selected) t.textPrimary else t.textSecondary,
            size = 30.dp
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = item.label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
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
                color = t.textMuted,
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
        color = t.textMuted,
        modifier = modifier.padding(start = 6.dp)
    )
}

@Composable
private fun WideHint(text: String) {
    val t = rememberWideTokens()
    Text(
        text = text,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        color = t.textMuted,
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}

@Composable
private fun StyleSwatchCard(
    style: Int,
    isDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens(isDark = isDark)
    val accent = remember(style, isDark) { wideTokens(style, isDark).accent }
    val shape = RoundedCornerShape(18.dp)
    val name = when (style) {
        UiStyle.IOS -> "iOS 液态玻璃"
        UiStyle.ORIGINAL -> "原版"
        else -> "极简"
    }
    val bgBrush = when (style) {
        UiStyle.IOS -> if (isDark) {
            Brush.linearGradient(listOf(Color(0xFF1E2A44), Color(0xFF3A2234)))
        } else {
            Brush.linearGradient(listOf(Color(0xFFD6E4FF), Color(0xFFFCE3F3)))
        }
        UiStyle.ORIGINAL -> Brush.linearGradient(
            listOf(if (isDark) Color(0xFF232C3A) else Color(0xFFEEF1F6), if (isDark) Color(0xFF232C3A) else Color(0xFFEEF1F6))
        )
        else -> Brush.linearGradient(
            listOf(if (isDark) Color(0xFF1A1A1A) else Color(0xFFF5F5F5), if (isDark) Color(0xFF1A1A1A) else Color(0xFFF5F5F5))
        )
    }

    Column(
        modifier = modifier
            .wideCard(t, shape = shape)
            .then(
                if (selected) Modifier.border(1.5.dp, t.accent, shape) else Modifier
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(bgBrush)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.52f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(accent)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.80f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0x48808080))
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = t.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                WideTagChip("当前")
            }
        }
    }
}

@Composable
private fun ColorDots(
    current: Int,
    isDark: Boolean,
    onChange: (Int) -> Unit
) {
    val t = rememberWideTokens(isDark = isDark)
    val dots = listOf(
        Color(0xFF2563EB) to CourseColorScheme.FOLLOW_STYLE,
        Color(0xFFFF6900) to CourseColorScheme.SCHOOL,
        Color(0xFF5E6AD2) to CourseColorScheme.MORANDI,
        Color(0xFF10B981) to CourseColorScheme.DOPAMINE
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        dots.forEach { (color, value) ->
            val selected = current == value
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .then(
                        if (selected) Modifier.border(2.dp, t.textPrimary, CircleShape).padding(3.dp)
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

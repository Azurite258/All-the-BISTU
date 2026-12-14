package com.bistu.allthebistu.ui.profile

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.prefs.AppIconManager
import com.bistu.allthebistu.data.prefs.AppSettings
import com.bistu.allthebistu.data.prefs.CourseColorScheme
import com.bistu.allthebistu.data.prefs.CustomIconStore
import com.bistu.allthebistu.ui.theme.UiStyle
import com.bistu.allthebistu.ui.wide.WideChip
import com.bistu.allthebistu.ui.wide.WideHairline
import com.bistu.allthebistu.ui.wide.WideSegmented
import com.bistu.allthebistu.ui.wide.WideSettingRow
import com.bistu.allthebistu.ui.wide.WideTagChip
import com.bistu.allthebistu.ui.wide.rememberWideTokens
import com.bistu.allthebistu.ui.wide.wideCard
import com.bistu.allthebistu.ui.wide.wideTokens

internal enum class ProfileSection(
    val label: String,
    val tagline: String
) {
    APPEARANCE("外观与风格", "界面风格 · 主题 · 壁纸"),
    ACCOUNT("账号与同步", "教务 SSO · 超星 · 本地改动"),
    SCHEDULE("课表与提醒", "课前提醒 · 日历同步"),
    AI("AI 与接口", "DeepSeek · 密钥本机存储"),
    DATA("数据与关于", "导出快照 · 版本信息")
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
    onOpenReminders: () -> Unit,
    onExport: () -> Unit,
    onAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var section by remember { mutableStateOf(ProfileSection.APPEARANCE) }
    var showWallpaper by remember { mutableStateOf(false) }
    var showAppIcons by remember { mutableStateOf(false) }
    val t = rememberWideTokens(isDark = isDark)
    val context = LocalContext.current

    Row(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // ── 左：账号卡 + 索引卡（300dp）──
        Column(
            modifier = Modifier.width(300.dp).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(t.cardGap)
        ) {
            WideAccountCard(
                avatar = avatar,
                nickname = settings.nickname,
                isLoggedIn = isLoggedIn,
                chaoxingLoggedIn = chaoxingLoggedIn,
                onClick = { if (isLoggedIn) onOpenAccount() else onLogin() }
            )
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f).wideCard(t).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ProfileSection.entries.forEachIndexed { index, item ->
                    SectionIndexRow(
                        index = index + 1,
                        label = item.label,
                        tagline = item.tagline,
                        selected = section == item,
                        onClick = { section = item }
                    )
                }
            }
        }

        // ── 右：当前分类内容 ──
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (section) {
                ProfileSection.APPEARANCE -> {
                    WideSectionSubtitle("界面风格（3 套统一 22dp 外圆角）")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        // 固定顺序：iOS 液态玻璃 / 原版 / 极简
                        listOf(UiStyle.IOS, UiStyle.ORIGINAL, UiStyle.MINIMAL).forEach { style ->
                            StyleSwatchCard(
                                style = style,
                                isDark = isDark,
                                selected = settings.uiStyle == style,
                                onClick = { onUiStyleChange(style) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    WideSectionSubtitle("主题与显示", modifier = Modifier.padding(top = 4.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth().wideCard(t).padding(horizontal = 18.dp)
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
                            else "默认光晕 · 蒙层暗度 ${settings.wallpaperScrim}%",
                            showDivider = false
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

                    WideSettingRow(
                        title = "桌面图标",
                        subtitle = "切换桌面上的应用图标",
                        modifier = Modifier.fillMaxWidth().wideCard(t).padding(horizontal = 18.dp),
                        showDivider = false
                    ) {
                        WideChip(
                            text = if (showAppIcons) "收起" else "更换",
                            onClick = { showAppIcons = !showAppIcons }
                        )
                    }
                    if (showAppIcons) {
                        Column(
                            modifier = Modifier.fillMaxWidth().wideCard(t).padding(12.dp)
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
                        modifier = Modifier.fillMaxWidth().wideCard(t).padding(horizontal = 18.dp)
                    ) {
                        WideSettingRow(
                            title = "教务（统一认证）",
                            subtitle = if (isLoggedIn) "已登录 · 账号密码只存在本机"
                            else "未登录 · 点右侧登录校园账号"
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
                            else "未登录 · 登录后同步作业与考试",
                            showDivider = false
                        ) {
                            WideChip(text = "管理", onClick = onOpenAccount)
                        }
                    }
                    WideSectionSubtitle("本地改动层（CoursePatch）")
                    Column(
                        modifier = Modifier.fillMaxWidth().wideCard(t).padding(horizontal = 18.dp)
                    ) {
                        WideSettingRow(
                            title = "昵称与头像",
                            subtitle = "点击右侧卡片修改个人信息",
                            showDivider = false
                        ) {
                            WideChip(text = settings.nickname.ifBlank { "未设置" }, onClick = onOpenAccount)
                        }
                    }
                    WideHint("课表、备注与隐藏改动只保存在本机，不会同步回教务系统。")
                }

                ProfileSection.SCHEDULE -> {
                    WideSectionSubtitle("课表与作业提醒")
                    Column(
                        modifier = Modifier.fillMaxWidth().wideCard(t).padding(horizontal = 18.dp)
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
                                WideTagChip("已开启", kind = com.bistu.allthebistu.ui.wide.WideTagKind.Ok)
                            } else {
                                WideTagChip("已关闭")
                            }
                        }
                        WideSettingRow(
                            title = "写入系统日历",
                            subtitle = if (settings.calendarSyncEnabled) "已开启 · 课程已写入本机日历"
                            else "未开启",
                            showDivider = false
                        ) {
                            WideChip(text = "立即设置", onClick = onOpenReminders)
                        }
                    }
                    WideHint("提醒只在本机排闹钟，不联网；关掉之后已排的提醒会一起撤销。")
                }

                ProfileSection.AI -> {
                    WideSectionSubtitle("AI 接口与隐私边界")
                    Column(
                        modifier = Modifier.fillMaxWidth().wideCard(t).padding(horizontal = 18.dp)
                    ) {
                        WideSettingRow(
                            title = "DeepSeek API Key",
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
                            subtitle = settings.aiModel.ifBlank { "deepseek-chat" }
                        ) {
                            WideChip(text = "更换", onClick = onOpenAiSettings)
                        }
                        WideSettingRow(
                            title = "隐私边界",
                            subtitle = "待办与课表只在点「生成」时发给模型，其余数据不出本机",
                            showDivider = false
                        ) {}
                    }
                    WideHint("密钥保存在本机设置里，换机要重新填。")
                }

                ProfileSection.DATA -> {
                    WideSectionSubtitle("数据与关于")
                    Column(
                        modifier = Modifier.fillMaxWidth().wideCard(t).padding(horizontal = 18.dp)
                    ) {
                        WideSettingRow(
                            title = "Room 离线缓存",
                            subtitle = "课表、作业、教材均保存在本机数据库"
                        ) {}
                        WideSettingRow(
                            title = "导出诊断信息",
                            subtitle = "日志 + 报文 · 自动脱敏"
                        ) {
                            WideChip(text = "导出快照", primary = true, onClick = onExport)
                        }
                        WideSettingRow(
                            title = "当前版本",
                            subtitle = wideVersionName(context)
                        ) {
                            WideChip(text = "关于与致谢", onClick = onAbout)
                        }
                        WideSettingRow(
                            title = "开源仓库",
                            subtitle = "github.com/Azurite258/All_the_BISTU",
                            showDivider = false
                        ) {
                            WideChip(
                                text = "开发者模式",
                                onClick = {
                                    Toast.makeText(context, "开发者模式还没做", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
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

// ══════════════════════════════════════════════════════════════
// 左列
// ══════════════════════════════════════════════════════════════

@Composable
private fun WideAccountCard(
    avatar: android.graphics.Bitmap?,
    nickname: String,
    isLoggedIn: Boolean,
    chaoxingLoggedIn: Boolean,
    onClick: () -> Unit
) {
    val t = rememberWideTokens()
    val displayName = nickname.ifBlank { if (isLoggedIn) "同学" else "未登录" }
    val initial = displayName.trim().take(1).ifBlank { "同" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wideCard(t)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(t.accent),
                contentAlignment = Alignment.Center
            ) {
                if (avatar != null) {
                    Image(
                        bitmap = avatar.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                    )
                } else {
                    Text(
                        text = initial,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = t.onAccent
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = t.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isLoggedIn) "北京信息科技大学 · 教务已登录" else "点这里登录校园账号",
                    fontSize = 11.5.sp,
                    color = if (isLoggedIn) t.textMuted else t.accentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        WideHairline()
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatusDot(if (isLoggedIn) "教务已连" else "教务未连", isLoggedIn)
            StatusDot(if (chaoxingLoggedIn) "超星已登" else "超星未登", chaoxingLoggedIn)
        }
    }
}

@Composable
private fun StatusDot(text: String, ok: Boolean) {
    val t = rememberWideTokens()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (ok) (if (t.isDark) Color(0xFF6EE7B7) else Color(0xFF059669)) else t.textMuted)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            fontSize = 11.5.sp,
            color = if (ok) (if (t.isDark) Color(0xFF6EE7B7) else Color(0xFF059669)) else t.textMuted
        )
    }
}

@Composable
private fun SectionIndexRow(
    index: Int,
    label: String,
    tagline: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val t = rememberWideTokens()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(t.innerRadius))
            .then(if (selected) Modifier.background(t.accentSoft) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) t.accent else t.pill),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = index.toString(),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) t.onAccent else t.textSecondary
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) t.accentText else t.textPrimary
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = tagline,
                fontSize = 11.5.sp,
                color = t.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ══════════════════════════════════════════════════════════════
// 右列组件
// ══════════════════════════════════════════════════════════════

@Composable
private fun WideSectionSubtitle(text: String, modifier: Modifier = Modifier) {
    val t = rememberWideTokens()
    Text(
        text = text,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = t.textMuted,
        modifier = modifier
    )
}

@Composable
private fun WideHint(text: String) {
    val t = rememberWideTokens()
    Text(
        text = text,
        fontSize = 11.sp,
        lineHeight = 17.sp,
        color = t.textMuted,
        modifier = Modifier.padding(horizontal = 4.dp)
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
    val shape = RoundedCornerShape(16.dp)
    val name = when (style) {
        UiStyle.IOS -> "iOS 液态玻璃"
        UiStyle.ORIGINAL -> "原版"
        else -> "极简"
    }
    val bgBrush = when (style) {
        UiStyle.IOS -> if (isDark) {
            Brush.linearGradient(listOf(Color(0xFF1E2A44), Color(0xFF3A2234)))
        } else {
            Brush.linearGradient(listOf(Color(0xFFDBEAFE), Color(0xFFFCE7F3)))
        }
        UiStyle.ORIGINAL -> Brush.linearGradient(
            listOf(if (isDark) Color(0xFF232C3A) else Color(0xFFEEF1F6), if (isDark) Color(0xFF232C3A) else Color(0xFFEEF1F6))
        )
        else -> Brush.linearGradient(
            listOf(if (isDark) Color(0xFF1A1A1A) else Color(0xFFF5F5F5), if (isDark) Color(0xFF1A1A1A) else Color(0xFFF5F5F5))
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) t.accentSoft else Color.Transparent)
            .padding(3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(t.cardSolid)
                .border(if (selected) 1.5.dp else 1.dp, if (selected) t.accent else t.divider, shape)
                .clickable(onClick = onClick)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(bgBrush)
                    .border(1.dp, Color(0x14000000), RoundedCornerShape(9.dp))
                    .padding(6.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.52f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.82f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0x52808080))
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = name,
                    fontSize = 12.5.sp,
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
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        dots.forEach { (color, value) ->
            val selected = current == value
            Box(
                modifier = Modifier
                    .size(18.dp)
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

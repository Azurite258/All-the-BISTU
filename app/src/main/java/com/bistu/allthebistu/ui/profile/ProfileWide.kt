package com.bistu.allthebistu.ui.profile

import android.net.Uri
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import android.widget.Toast
import com.bistu.allthebistu.data.prefs.AppSettings
import com.bistu.allthebistu.data.prefs.CustomIconStore
import com.bistu.allthebistu.data.prefs.AppIconManager
import com.bistu.allthebistu.ui.theme.LocalUiMetrics
import com.bistu.allthebistu.ui.theme.LocalUiStyle
import com.bistu.allthebistu.ui.theme.UiStyle
import com.bistu.allthebistu.ui.theme.pageBackgroundColor

/**
 * 宽屏「我的」页：左边一列分类索引，右边只渲染当前分类。
 *
 * 手机上是一长条往下滚（账号卡 → 外观 → 其他 → 退出登录），
 * 平板 1200dp 宽的时候照那样铺开，每行会被拉成一米长、右侧全是空白，
 * 而且要找「API Key」得滚半天。所以宽屏改成主从两栏：
 * 左列一眼能看到全部 5 个分类，右列只显示一类，滚都不用滚。
 *
 * 这一屏**不含**手机上的二级页（AppearanceScreen / UiStyleScreen）：
 * 宽屏把它们的设置项直接摊在右列，不再跳页。
 */
internal enum class ProfileSection(
    val label: String,
    val tagline: String
) {
    APPEARANCE("外观与风格", "界面风格 · 主题 · 壁纸"),
    ACCOUNT("账号与同步", "昵称头像 · 登录状态"),
    SCHEDULE("课表与提醒", "课前提醒 · 日历同步"),
    AI("AI 与接口", "DeepSeek · 密钥本机存储"),
    DATA("数据与关于", "诊断导出 · 版本信息")
}

@Composable
internal fun ProfileWideScreen(
    settings: AppSettings,
    isLoggedIn: Boolean,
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
    val metrics = LocalUiMetrics.current
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(pageBackgroundColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(
                start = metrics.pagePadding,
                end = metrics.pagePadding,
                top = 12.dp,
                bottom = 12.dp
            )
    ) {
        // ── 左：300dp 分类索引 ──
        Column(
            modifier = Modifier
                .width(300.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WideAccountCard(
                avatar = avatar,
                nickname = settings.nickname,
                isLoggedIn = isLoggedIn,
                onClick = { if (isLoggedIn) onOpenAccount() else onLogin() }
            )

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

        Spacer(Modifier.width(20.dp))

        // ── 右：当前分类的内容 ──
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (section) {
                ProfileSection.APPEARANCE -> {
                    WideSectionTitle("界面风格", "· 3 套，统一 22dp 外圆角")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // 当前在用的排第一：三张卡片里最先看到的就是「现在长这样」，
                        // 和设计稿里把当前风格放首位、其余按序排的读法一致。
                        val orderedStyles = remember(settings.uiStyle) {
                            listOf(settings.uiStyle) + UiStyle.all.filter { it != settings.uiStyle }
                        }
                        orderedStyles.forEach { style ->
                            StylePreviewCard(
                                style = style,
                                isDark = isDark,
                                selected = settings.uiStyle == style,
                                onClick = { onUiStyleChange(style) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    WideSectionTitle("主题与显示")
                    SurfaceCard {
                        SettingRowTitle("主题模式")
                        Spacer(Modifier.height(8.dp))
                        ThemeSegmented(
                            current = settings.themeMode,
                            onChange = onThemeModeChange
                        )
                        Spacer(Modifier.height(18.dp))
                        SettingRowTitle("课程颜色")
                        Spacer(Modifier.height(8.dp))
                        ColorSchemeRow(
                            current = settings.colorScheme,
                            isDark = isDark,
                            onChange = onColorSchemeChange
                        )
                        Spacer(Modifier.height(18.dp))
                        FontLevelBlock(
                            level = settings.fontLevel,
                            onChange = onFontLevelChange
                        )
                    }

                    WallpaperBlock(
                        scrim = settings.wallpaperScrim,
                        onScrimChange = onWallpaperScrimChange
                    )

                    WideSectionTitle("桌面图标")
                    SurfaceCard {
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

                ProfileSection.ACCOUNT -> {
                    WideSectionTitle("账号与同步")
                    SurfaceCard {
                        ActionRow(
                            title = "昵称与头像",
                            trailing = settings.nickname.ifBlank { "未设置" },
                            onClick = onOpenAccount
                        )
                        ActionRow(
                            title = "登录状态",
                            trailing = if (isLoggedIn) "已登录" else "未登录",
                            onClick = { if (isLoggedIn) onOpenAccount() else onLogin() }
                        )
                    }
                    WideHint(
                        "登录用的是学校统一认证，账号密码不会离开本机；" +
                            "课表原始数据只存在本地，不会上传到任何服务器。"
                    )
                    if (isLoggedIn) {
                        SurfaceCard {
                            ActionRow(
                                title = "退出登录",
                                trailing = "清除本机个人信息",
                                onClick = onLogout
                            )
                        }
                    }
                }

                ProfileSection.SCHEDULE -> {
                    WideSectionTitle("课表与提醒")
                    SurfaceCard {
                        ActionRow(
                            title = "课前提醒",
                            trailing = if (settings.reminderEnabled) {
                                "提前 ${settings.reminderAdvanceMinutes} 分钟"
                            } else {
                                "已关闭"
                            },
                            onClick = onOpenReminders
                        )
                        ActionRow(
                            title = "写入系统日历",
                            trailing = if (settings.calendarSyncEnabled) "已开启" else "未开启",
                            onClick = onOpenReminders
                        )
                    }
                    WideHint(
                        "提醒只在本机排闹钟，不联网；关掉之后已排的提醒会一起撤销。"
                    )
                }

                ProfileSection.AI -> {
                    WideSectionTitle("AI 与接口")
                    SurfaceCard {
                        ActionRow(
                            title = "API Key",
                            trailing = if (settings.hasAiKey) "已配置" else "未配置",
                            onClick = onOpenAiSettings
                        )
                        ActionRow(
                            title = "接口地址",
                            trailing = settings.aiBaseUrl,
                            onClick = onOpenAiSettings
                        )
                        ActionRow(
                            title = "模型",
                            trailing = settings.aiModel,
                            onClick = onOpenAiSettings
                        )
                    }
                    WideHint("密钥只保存在本机，换机要重新填。没配置时学习页的 AI 卡片点进去就是这个入口。")
                }

                ProfileSection.DATA -> {
                    WideSectionTitle("数据与关于")
                    SurfaceCard {
                        ActionRow(
                            title = "导出诊断信息",
                            trailing = "日志 + 报文 · 自动脱敏",
                            onClick = onExport
                        )
                        ActionRow(
                            title = "关于与致谢",
                            trailing = versionName(context),
                            onClick = onAbout
                        )
                        ActionRow(
                            title = "开发者模式",
                            trailing = "暂未开放",
                            onClick = {
                                Toast.makeText(context, "开发者模式还没做", Toast.LENGTH_SHORT).show()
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

// ══════════════════════════════════════════════════════════════
// 左列
// ══════════════════════════════════════════════════════════════

@Composable
private fun WideAccountCard(
    avatar: android.graphics.Bitmap?,
    nickname: String,
    isLoggedIn: Boolean,
    onClick: () -> Unit
) {
    val metrics = LocalUiMetrics.current
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(metrics.cardRadius))
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(UiStyle.accentSoft(LocalUiStyle.current, isDark)),
                contentAlignment = Alignment.Center
            ) {
                if (avatar != null) {
                    Image(
                        bitmap = avatar.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(44.dp).clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = UiStyle.accentText(LocalUiStyle.current, isDark),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = nickname.ifBlank { if (isLoggedIn) "同学" else "未登录" },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isLoggedIn) "教务已连接" else "点这里登录教务",
                    fontSize = 11.sp,
                    color = if (isLoggedIn) colors.onSurfaceVariant else colors.error
                )
            }
        }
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
    val colors = MaterialTheme.colorScheme
    val metrics = LocalUiMetrics.current
    val style = LocalUiStyle.current
    val isDark = colors.background.luminance() < 0.5f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(metrics.innerRadius))
            .then(
                if (selected) Modifier.background(colors.surface) else Modifier
            )
            .then(
                if (selected) {
                    Modifier.border(
                        width = 1.dp,
                        color = UiStyle.accent(style, isDark).copy(alpha = 0.45f),
                        shape = RoundedCornerShape(metrics.innerRadius)
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (selected) UiStyle.accentSoft(style, isDark)
                    else colors.onSurface.copy(alpha = 0.06f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = index.toString(),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) UiStyle.accentText(style, isDark) else colors.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = label,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = colors.onSurface
            )
            Text(
                text = tagline,
                fontSize = 10.5.sp,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ══════════════════════════════════════════════════════════════
// 右列
// ══════════════════════════════════════════════════════════════

@Composable
private fun WideSectionTitle(title: String, hint: String = "") {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = title,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (hint.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = hint,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WideHint(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        lineHeight = 17.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

/**
 * 一套风格的微缩预览卡。
 *
 * 预览只用**色板**表达差异（[UiStyle.swatch] 给出这套风格的 4 个代表色），
 * 不去还原每套的真实圆角/阴影——那种还原在 96dp 高的卡里根本看不出来，
 * 反而会让人以为选完就是这副小样。
 */
@Composable
private fun StylePreviewCard(
    style: Int,
    isDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val metrics = LocalUiMetrics.current
    val swatch = remember(style, isDark) { UiStyle.swatch(style, isDark) }
    val accent = UiStyle.accent(style, isDark)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(metrics.cardRadius))
            .background(colors.surface)
            .then(
                if (selected) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = accent,
                        shape = RoundedCornerShape(metrics.cardRadius)
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 三个色块：底色 / 主色 / 次色，横向铺满，作为这套风格的“指纹”
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            swatch.take(3).forEach { color ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(color)
                )
            }
        }
        Text(
            text = UiStyle.label(style),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = UiStyle.tagline(style),
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
            color = colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (selected) "当前使用" else "点击切换",
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) accent else colors.onSurfaceVariant
        )
    }
}

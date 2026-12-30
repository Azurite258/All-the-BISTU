package com.bistu.allthebistu.ui.wide

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.ui.icons.MonoIcons
import com.bistu.allthebistu.ui.theme.AppWallpaper
import com.bistu.allthebistu.ui.theme.LocalUiMetrics
import com.bistu.allthebistu.ui.theme.LocalUiStyle
import com.bistu.allthebistu.ui.theme.UiStyle
import com.bistu.allthebistu.ui.theme.LocalAccentColors
import com.bistu.allthebistu.ui.theme.glassEdge
import com.bistu.allthebistu.ui.theme.liquidGlassCardBrush
import com.bistu.allthebistu.ui.theme.liquidGlassEdge
import com.bistu.allthebistu.ui.theme.liquidGlassSheen

/**
 * 平板宽屏（Expanded，≥840dp）唯一轻透磨砂（Glassmorphism）设计令牌。
 *
 * 严格遵循 Apple HIG Materials 材质分层：
 * - **内容层（Content Layer）**：纯净系统分组底（浅 `#F2F2F7` / 深 `#000000`）+
 *   Inset Grouped 纯色面（浅 `#FFFFFF` / 深 `#1C1C1E`）+ 全铺画布（浅 `#FFFFFF` / 深 `#1C1C1E`）。
 *   内容层不用玻璃、不堆叠厚重描边。
 * - **控制层（Control / Chrome Layer）**：轻透磨砂悬浮胶囊与圆形按钮（半透明玻璃渐变 +
 *   极细顶部镜面高光棱线 + 柔和环境影），用于工具栏、导航滑块、输入胶囊、浮窗与弹出浮层。
 * - **色彩与字阶**：中性黑白灰为主，系统强调蓝（`#007AFF` / `#0A84FF`）极度克制，数值全等宽 `tnum`。
 */
data class WideTokens(
    val style: Int,
    val isDark: Boolean,
    val pageBg: Color,
    val cardSolid: Color,
    val cardGlass: Color,
    val noteCanvasBg: Color,
    val aiPaneBg: Color,
    val userBubbleBg: Color,
    val userBubbleText: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassElevatedTop: Color,
    val glassElevatedBottom: Color,
    val cardBorder: Color,
    val cardShadow: Color,
    val railBg: Color,
    val railBorder: Color,
    val railIndBg: Color,
    val railIndBorder: Color,
    val railIndShadow: Color,
    val railIndText: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentText: Color,
    val onAccent: Color,
    val danger: Color,
    val dangerSoft: Color,
    val ok: Color,
    val okSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val divider: Color,
    val pill: Color,
    val rowSelected: Color,
    val searchBg: Color,
    val gridLine: Color,
    val innerRadius: Dp,
    val courseRadius: Dp,
    val cardPad: Dp,
    val cardGap: Dp
) {
    val cardRadius: Dp = 18.dp
    val floatRadius: Dp = 26.dp
    val railRadius: Dp = 16.dp
    val pagePad: Dp = 24.dp
    val isIos: Boolean get() = true
    val isMinimal: Boolean get() = false
    val isGlass: Boolean get() = true
}

/**
 * 宽屏唯一令牌工厂：无论历史 `settings.uiStyle` 存何值，宽屏始终输出轻透磨砂（浅 / 深）。
 */
@Suppress("UNUSED_PARAMETER")
fun wideTokens(style: Int, isDark: Boolean): WideTokens = if (isDark) {
    WideTokens(
        style = UiStyle.IOS,
        isDark = true,
        pageBg = Color(0xFF000000),
        cardSolid = Color(0xFF1C1C1E),
        cardGlass = Color(0xCC242426),
        noteCanvasBg = Color(0xFF1C1C1E),
        aiPaneBg = Color(0xFF000000),
        userBubbleBg = Color(0xFF262629),
        userBubbleText = Color(0xFFF5F5F7),
        glassFillTop = Color(0xBA2E2E32),
        glassFillBottom = Color(0xA6202024),
        glassElevatedTop = Color(0xEB26262A),
        glassElevatedBottom = Color(0xE01A1A1E),
        cardBorder = Color(0x1EFFFFFF),
        cardShadow = Color(0x4D000000),
        railBg = Color(0xFF0A0A0C),
        railBorder = Color(0x18FFFFFF),
        railIndBg = Color(0xFF262629),
        railIndBorder = Color(0x28FFFFFF),
        railIndShadow = Color(0x33000000),
        railIndText = Color(0xFFFFFFFF),
        accent = Color(0xFF0A84FF),
        accentSoft = Color(0x240A84FF),
        accentText = Color(0xFF409CFF),
        onAccent = Color.White,
        danger = Color(0xFFFF6961),
        dangerSoft = Color(0x1FFF453A),
        ok = Color(0xFF30D158),
        okSoft = Color(0x1F30D158),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xA8EBEBF5),
        textMuted = Color(0xFF8E8E93),
        divider = Color(0x22FFFFFF),
        pill = Color(0xFF2C2C2E),
        rowSelected = Color(0xFF2C2C2E),
        searchBg = Color(0xFF1C1C1E),
        gridLine = Color(0x16FFFFFF),
        innerRadius = 12.dp,
        courseRadius = 12.dp,
        cardPad = 20.dp,
        cardGap = 16.dp
    )
} else {
    WideTokens(
        style = UiStyle.IOS,
        isDark = false,
        pageBg = Color(0xFFF2F2F7),
        cardSolid = Color(0xFFFFFFFF),
        cardGlass = Color(0xD1FFFFFF),
        noteCanvasBg = Color(0xFFFFFFFF),
        aiPaneBg = Color(0xFFF5F5F7),
        userBubbleBg = Color(0xFFE9E9EE),
        userBubbleText = Color(0xFF111111),
        glassFillTop = Color(0xD6FFFFFF),
        glassFillBottom = Color(0xB8F5F5F8),
        glassElevatedTop = Color(0xF5FFFFFF),
        glassElevatedBottom = Color(0xEAF5F5F8),
        cardBorder = Color(0x12000000),
        cardShadow = Color(0x14000000),
        railBg = Color(0xFFF7F7FA),
        railBorder = Color(0x12000000),
        railIndBg = Color(0xFFFFFFFF),
        railIndBorder = Color(0x14000000),
        railIndShadow = Color(0x14000000),
        railIndText = Color(0xFF000000),
        accent = Color(0xFF007AFF),
        accentSoft = Color(0x18007AFF),
        accentText = Color(0xFF007AFF),
        onAccent = Color.White,
        danger = Color(0xFFD93025),
        dangerSoft = Color(0x14D93025),
        ok = Color(0xFF188038),
        okSoft = Color(0x14188038),
        textPrimary = Color(0xFF000000),
        textSecondary = Color(0xCC3C3C43),
        textMuted = Color(0xA63C3C43),
        divider = Color(0x16000000),
        pill = Color(0xFFE6E9F8),
        rowSelected = Color(0xFFE6E9F8),
        searchBg = Color(0xFFE6E9F8),
        gridLine = Color(0x10000000),
        innerRadius = 12.dp,
        courseRadius = 12.dp,
        cardPad = 20.dp,
        cardGap = 16.dp
    )
}

@Composable
fun rememberWideTokens(isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f): WideTokens {
    val base = wideTokens(UiStyle.IOS, isDark)
    val accent = LocalAccentColors.current
    return base.copy(
        accent = accent.fill,
        accentSoft = accent.soft,
        accentText = accent.strong,
        onAccent = accent.onFill
    )
}

/**
 * 内容层纯净底色（iPadOS Content First）：
 * 去掉花哨的大面积彩斑光晕，让内容、字重、留白和悬浮轻透磨砂控件自然成为视觉主角。
 */
@Composable
fun WideBackdrop(modifier: Modifier = Modifier) {
    val t = rememberWideTokens()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(t.pageBg)
    )
}

/**
 * 宽屏页面是否应该「透明」，让根层的壁纸或浅色 [StyleGlow] 渐变完整透出来。
 *
 * 深色平板仍走 WideBackdrop 的纯色 pageBg，保持现有观感；
 * 浅色「轻透磨砂」与设置壁纸时，宽屏页面/侧栏不能再铺不透明的 pageBg/railBg，
 * 否则会把渐变切成一块块灰白空白色块。
 */
@Composable
fun wideBackdropShowsThrough(t: WideTokens = rememberWideTokens()): Boolean =
    LocalUiStyle.current == UiStyle.GLASMIO ||
        AppWallpaper.enabled || (!t.isDark && LocalUiMetrics.current.glowBackdrop)

@Composable
fun widePageBackground(): Color {
    val t = rememberWideTokens()
    return if (wideBackdropShowsThrough(t)) Color.Transparent else t.pageBg
}

/**
 * **内容层（Inset Grouped）表面**：分组容器。
 *
 * 当 [color] 仍是默认的 `t.cardSolid` 时，走和手机一致的液态玻璃：
 * 半透明渐变底 + 左上高光/右下蓝紫柔光 + 蓝紫边缘反光 + 彩色环境影；
 * 调用方显式传入自定义颜色时保持纯色平面，避免污染特殊卡片。
 */
@Composable
fun Modifier.wideCard(
    t: WideTokens = rememberWideTokens(),
    shape: Shape = RoundedCornerShape(t.cardRadius),
    color: Color = t.cardSolid
): Modifier {
    // 浅色默认卡片走液态玻璃；深色/自定义颜色保持无光感的平面纯色
    val liquid = !t.isDark && color == t.cardSolid
    if (liquid) {
        return this
            .shadow(
                elevation = if (t.isDark) 16.dp else 12.dp,
                shape = shape,
                clip = false,
                ambientColor = if (t.isDark) Color(0x1F2D5CFF) else Color(0x4D8FB5FF),
                spotColor = if (t.isDark) Color(0x1F6F5BFF) else Color(0x52B49CFF)
            )
            .clip(shape)
            .background(liquidGlassCardBrush(t.isDark))
            .liquidGlassSheen(t.isDark)
            .liquidGlassEdge(shape, t.isDark)
    }
    return this
        .then(
            if (!t.isDark) {
                Modifier.shadow(
                    elevation = 1.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color(0x0A000000),
                    spotColor = Color(0x0C000000)
                )
            } else Modifier
        )
        .clip(shape)
        .background(color)
        .then(
            // 深色模式下给默认卡片一圈很淡的发丝边，把卡片从纯黑底上「托」出来，避免大块死灰
            if (t.isDark && color == t.cardSolid) {
                Modifier.border(0.6.dp, Color(0x14FFFFFF), shape)
            } else Modifier
        )
}

/**
 * **控制层（轻透磨砂）表面**：严格只用于悬浮工具胶囊、圆形控制钮、输入胶囊、浮窗与弹出菜单。
 *
 * 高性能 Compose 实现（不每帧大范围模糊，保证 60fps 流畅）：
 * 柔和环境影 → 垂直微高光半透明玻璃渐变 → 顶部 0.75dp 镜面高光棱线。
 */
@Composable
fun Modifier.appleGlass(
    t: WideTokens = rememberWideTokens(),
    shape: Shape = RoundedCornerShape(999.dp),
    elevated: Boolean = false
): Modifier {
    val top = if (elevated) t.glassElevatedTop else t.glassFillTop
    val bottom = if (elevated) t.glassElevatedBottom else t.glassFillBottom
    val elevation = if (elevated) (if (t.isDark) 22.dp else 16.dp) else (if (t.isDark) 12.dp else 10.dp)
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = t.cardShadow,
            spotColor = t.cardShadow
        )
        .clip(shape)
        .background(Brush.verticalGradient(listOf(top, bottom)))
        .glassEdge(
            shape = shape,
            topAlpha = if (t.isDark) 0.16f else 0.88f,
            edgeAlpha = if (t.isDark) 0.05f else 0.12f,
            strokeWidth = 0.5.dp
        )
}

/**
 * iPadOS 26 语义分组悬浮玻璃胶囊：多个相关控制钮共享同一块圆角胶囊玻璃底面。
 */
@Composable
fun AppleGlassGroup(
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    horizontalPadding: Dp = 4.dp,
    spacing: Dp = 2.dp,
    content: @Composable RowScope.() -> Unit
) {
    val t = rememberWideTokens()
    Row(
        modifier = modifier
            .height(height)
            .appleGlass(t = t, shape = RoundedCornerShape(999.dp), elevated = false)
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content
    )
}

/**
 * Apple / iPadOS 圆形单色线条图标按钮。
 *
 * - `standaloneGlass = true`：独立悬浮轻透磨砂圆钮（如独立返回钮、圆形 AI 钮、圆形 + 钮）
 * - `standaloneGlass = false`：放进 [AppleGlassGroup] 内部，与同组按钮共享玻璃底面
 * - `prominent = true`：主行动突出态（浅色纯黑底白图标 / 深色纯白底黑图标，对标参考图发送钮）
 */
@Composable
fun AppleCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    prominent: Boolean = false,
    standaloneGlass: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 38.dp,
    iconSize: Dp = 19.dp,
    tintOverride: Color? = null
) {
    val t = rememberWideTokens()
    val prominentBg = if (t.isDark) Color(0xFFF5F5F7) else Color(0xFF111111)
    val prominentFg = if (t.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)

    val innerBg by animateColorAsState(
        targetValue = when {
            prominent -> if (enabled) prominentBg else prominentBg.copy(alpha = 0.22f)
            selected -> if (t.isDark) Color(0x2EFFFFFF) else Color(0x16000000)
            else -> Color.Transparent
        },
        animationSpec = tween(150),
        label = "appleCircleBg"
    )
    val fg = tintOverride ?: when {
        prominent -> prominentFg
        selected -> t.textPrimary
        else -> t.textPrimary.copy(alpha = 0.90f)
    }

    Box(
        modifier = modifier
            .widePressScale(enabled = enabled, pressedScale = 0.91f)
            .size(size)
            .then(
                if (standaloneGlass && !prominent) {
                    Modifier.appleGlass(t = t, shape = CircleShape, elevated = false)
                } else {
                    Modifier.clip(CircleShape)
                }
            )
            .background(innerBg)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) fg else t.textPrimary.copy(alpha = 0.28f),
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * 内嵌式极简提示 / 错误行：用小图标 + 小号灰/灰红字替代高饱和红/蓝大框。
 */
@Composable
fun AppleInlineNotice(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = MonoIcons.Warning,
    isError: Boolean = false,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    val t = rememberWideTokens()
    val tint = if (isError) t.danger else t.textSecondary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.padding(top = 1.dp).size(15.dp)
        )
        Text(
            text = text,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = tint,
            modifier = Modifier.weight(1f)
        )
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = t.accentText,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

/**
 * iPadOS Split View 风格分屏中缝：0.5dp 极细线 + 居中微型 4×34dp 胶囊指示条。
 * 可拖动：按住中缝横向拖动实时改变左右分栏宽度。
 */
@Composable
fun AppleSplitDivider(
    modifier: Modifier = Modifier,
    onDragDelta: (Float) -> Unit = {}
) {
    val t = rememberWideTokens()
    var dragging by remember { mutableStateOf(false) }
    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    Box(
        modifier = modifier
            .width(10.dp)
            .fillMaxHeight()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false }
                ) { change, dragAmount ->
                    change.consume()
                    latestOnDragDelta(dragAmount.x)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(0.5.dp)
                .fillMaxHeight()
                .background(t.divider)
        )
        Box(
            modifier = Modifier
                .width(if (dragging) 5.dp else 4.dp)
                .height(if (dragging) 42.dp else 34.dp)
                .clip(CircleShape)
                .background(t.textMuted.copy(alpha = if (dragging) 0.72f else 0.42f))
        )
    }
}

/**
 * 「我的」页顶部简洁 Hero（iPadOS 柔和中性渐变）。
 */
@Composable
fun HyperHeroBanner(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp
) {
    val t = rememberWideTokens()
    val showThrough = wideBackdropShowsThrough(t)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (!showThrough) {
                drawRect(color = t.pageBg)
            }
            // 深色模式不铺彩色光晕，保持纯黑克制；浅色用当前强调色淡光跟随强调配色
            if (!t.isDark) {
                val tint = t.accent.copy(alpha = 0.08f)
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(0f to tint, 1f to Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.25f),
                        radius = w * 0.55f
                    )
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = title,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = t.textPrimary,
                textAlign = TextAlign.Center
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontSize = 14.sp,
                        color = t.textMuted,
                        fontFeatureSettings = "tnum"
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** 设置左侧列表图标容器：极简中性单色线框图标 */
@Composable
fun HyperIconBadge(
    icon: ImageVector,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    iconTint: Color = Color.White,
    size: Dp = 30.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(9.dp))
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(size * 0.60f)
        )
    }
}

/** 参数网格项：上为等宽突出数值，下为克制标签 */
@Composable
fun HyperSpecItem(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null
) {
    val t = rememberWideTokens()
    Column(modifier = modifier) {
        Text(
            text = value,
            style = TextStyle(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
                color = valueColor ?: t.textPrimary,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = t.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** iPadOS Inset Grouped 键值对行：52dp 舒展行高 */
@Composable
fun HyperKeyValueRow(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val t = rememberWideTokens()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            color = t.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).padding(end = 16.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (value.isNotBlank()) {
                Text(
                    text = value,
                    style = TextStyle(
                        fontSize = 14.sp,
                        color = t.textMuted,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = MonoIcons.ChevronRight,
                    contentDescription = null,
                    tint = t.textMuted.copy(alpha = 0.65f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun WideSubTitle(text: String, modifier: Modifier = Modifier) {
    val t = rememberWideTokens()
    Text(
        text = text,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = t.textMuted,
        modifier = modifier
    )
}

@Composable
fun WideSideSub(
    text: String,
    modifier: Modifier = Modifier,
    weight: FontWeight? = null,
    maxLines: Int = 1
) {
    val t = rememberWideTokens()
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = weight,
        color = t.textMuted,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun WideHairline(modifier: Modifier = Modifier) {
    val t = rememberWideTokens()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(t.divider)
    )
}

/**
 * 胶囊按钮（iPadOS 风格）：
 * `primary = true` 仅用克制中性反色或系统蓝，全胶囊圆角 + 按压物理微缩。
 */
@Composable
fun WideChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    height: Dp = 34.dp,
    enabled: Boolean = true,
    color: Color? = null,
    leadingIcon: ImageVector? = null
) {
    val t = rememberWideTokens()
    val shape = RoundedCornerShape(999.dp)
    val bg by animateColorAsState(
        targetValue = when {
            primary -> t.accent
            t.isDark -> Color(0x0FFFFFFF)
            else -> t.pill
        },
        animationSpec = tween(160),
        label = "chipBg"
    )
    val fg = color ?: when {
        primary -> t.onAccent
        t.isDark -> t.textSecondary
        else -> t.textPrimary
    }
    val contentColor = if (enabled) fg else fg.copy(alpha = 0.36f)

    Row(
        modifier = modifier
            .widePressScale(enabled = enabled)
            .height(height)
            .clip(shape)
            .then(
                if (t.isDark && !primary) Modifier.border(0.5.dp, Color(0x1CFFFFFF), shape)
                else Modifier
            )
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = if (leadingIcon != null) 12.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = if (primary) FontWeight.Medium else FontWeight.Normal,
            color = contentColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** 轻量图标按钮（用于列表卡片与次级操作） */
@Composable
fun WideIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    primary: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 34.dp,
    iconSize: Dp = 18.dp,
    tintOverride: Color? = null
) {
    val t = rememberWideTokens()
    val bg by animateColorAsState(
        targetValue = when {
            primary -> t.accent
            selected -> t.accentSoft
            else -> t.pill
        },
        animationSpec = tween(150),
        label = "iconBtnBg"
    )
    val fg = tintOverride ?: when {
        primary -> t.onAccent
        selected -> t.accentText
        else -> t.textPrimary
    }
    Box(
        modifier = modifier
            .widePressScale(enabled = enabled, pressedScale = 0.92f)
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) fg else fg.copy(alpha = 0.34f),
            modifier = Modifier.size(iconSize)
        )
    }
}

enum class WideTagKind { Normal, Urgent, Ok }

/** 小标签：柔和低饱和胶囊 */
@Composable
fun WideTagChip(text: String, modifier: Modifier = Modifier, kind: WideTagKind = WideTagKind.Normal) {
    val t = rememberWideTokens()
    val (bg, fg) = when (kind) {
        WideTagKind.Normal -> t.pill to t.textSecondary
        WideTagKind.Urgent -> t.dangerSoft to t.danger
        WideTagKind.Ok -> t.okSoft to t.ok
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 3.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = fg,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

/** 筛选/建议胶囊：克制中性选中态 */
@Composable
fun WideFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val t = rememberWideTokens()
    val shape = RoundedCornerShape(999.dp)
    val selectedBg = if (t.isDark) Color(0xFFF5F5F7) else Color(0xFF111111)
    val selectedFg = if (t.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val bg by animateColorAsState(
        targetValue = if (selected) selectedBg else t.pill,
        animationSpec = tween(160),
        label = "filterPillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) selectedFg else t.textSecondary,
        animationSpec = tween(160),
        label = "filterPillFg"
    )
    Row(
        modifier = modifier
            .widePressScale()
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = text,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** 极简 Apple 风格居中空态（单色简笔图标 + 一句话 + 可选轻量行动按钮） */
@Composable
fun WideEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    val t = rememberWideTokens()
    WideEntrance(modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = t.textMuted,
                modifier = Modifier.size(34.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = t.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = t.textMuted,
                textAlign = TextAlign.Center
            )
            if (actionText != null && onAction != null) {
                Spacer(Modifier.height(8.dp))
                WideChip(
                    text = actionText,
                    primary = true,
                    height = 36.dp,
                    onClick = onAction
                )
            }
        }
    }
}

/** 进度条 */
@Composable
fun WideProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color? = null,
    height: Dp = 5.dp
) {
    val t = rememberWideTokens()
    val pct = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(t.pill)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(pct)
                .height(height)
                .clip(RoundedCornerShape(999.dp))
                .background(color ?: t.accent)
        )
    }
}

/** 浅底信息块：等宽数值 + 克制标签 */
@Composable
fun WideFieldBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
    valueSize: Int = 15,
    valueWeight: FontWeight = FontWeight.SemiBold,
    boxHeight: Dp? = null
) {
    val t = rememberWideTokens()
    val shape = RoundedCornerShape(t.innerRadius)
    Column(
        modifier = modifier
            .then(if (boxHeight != null) Modifier.height(boxHeight) else Modifier)
            .clip(shape)
            .background(t.pill.copy(alpha = 0.65f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = value,
            style = TextStyle(
                fontSize = valueSize.sp,
                fontWeight = valueWeight,
                color = valueColor ?: t.textPrimary,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(text = label, fontSize = 11.5.sp, color = t.textMuted, maxLines = 1)
    }
}

/** iPadOS 风格分段控件：胶囊轨道 + 纯色微浮选中块 */
@Composable
fun <T> WideSegmented(
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val outer = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(outer)
            .then(
                if (t.isDark) Modifier.border(0.5.dp, Color(0x1AFFFFFF), outer)
                else Modifier
            )
            .background(if (t.isDark) Color(0x0DFFFFFF) else t.pill)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (label, value) ->
            val active = value == selected
            val itemShape = RoundedCornerShape(999.dp)
            val textColor by animateColorAsState(
                targetValue = when {
                    active -> t.textPrimary
                    t.isDark -> t.textMuted
                    else -> t.textSecondary
                },
                animationSpec = tween(150),
                label = "segText"
            )
            Box(
                modifier = Modifier
                    .widePressScale(pressedScale = 0.96f)
                    .clip(itemShape)
                    .then(
                        if (active) {
                            if (t.isDark) {
                                Modifier.background(Color(0x26FFFFFF))
                            } else {
                                Modifier
                                    .shadow(1.5.dp, itemShape, clip = false, ambientColor = Color(0x18000000), spotColor = Color(0x18000000))
                                    .background(Color.White)
                            }
                        } else Modifier
                    )
                    .clickable { onSelect(value) }
                    .padding(horizontal = 13.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.5.sp,
                    fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/** 设置行：52dp 舒展行高，克制极细分隔线 */
@Composable
fun WideSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showDivider: Boolean = false,
    trailing: @Composable () -> Unit
) {
    val t = rememberWideTokens()
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = t.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = t.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            trailing()
        }
        if (showDivider) WideHairline()
    }
}

@Composable
fun WidePageModifier(modifier: Modifier = Modifier): Modifier {
    return modifier.fillMaxSize().background(widePageBackground())
}

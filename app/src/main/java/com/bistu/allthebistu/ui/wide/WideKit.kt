package com.bistu.allthebistu.ui.wide

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.ui.theme.UiStyle
import com.bistu.allthebistu.ui.theme.glassEdge

/**
 * 平板宽屏（Expanded，≥840dp）唯一视觉规范令牌 —— **iOS 液态玻璃（Liquid Glass）**。
 *
 * 设计体系摘要：
 * - **唯一风格**：平板宽屏不再分散为多套风格，无论 `settings.uiStyle` 存何值，宽屏层统一按
 *   iOS 液态玻璃浅/深色渲染（手机端与全局枚举完全保留不动）。
 * - **层次**：雾冷通透画布（浅 `#EEF2F8` / 深 `#090B10`）+ 极克制三层极光柔晕 +
 *   高通透玻璃卡片（`22dp` 圆角、上沿镜面高光棱线、柔和环境投影）。
 * - **排版**：页标题 `26–28sp`、卡片标题 `18–20sp`、正文 `14–15sp`、辅助 `12–13sp`，关键数值启用等宽 `tnum`。
 * - **动效**：按钮/胶囊/开关统一接入 [widePressScale] 物理微缩回弹与颜色缓动。
 */
data class WideTokens(
    val style: Int,
    val isDark: Boolean,
    val pageBg: Color,
    val cardSolid: Color,
    val cardGlass: Color,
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
    val cardRadius: Dp = 22.dp
    val railRadius: Dp = 16.dp
    val pagePad: Dp = 20.dp
    val isIos: Boolean get() = true
    val isMinimal: Boolean get() = false
    val isGlass: Boolean get() = true
}

/**
 * 宽屏唯一视觉令牌工厂：始终输出 iOS 液态玻璃（浅色 / 深色）。
 * 保留 `style` 参数仅用于兼容既有调用签名。
 */
@Suppress("UNUSED_PARAMETER")
fun wideTokens(style: Int, isDark: Boolean): WideTokens = if (isDark) {
    WideTokens(
        style = UiStyle.IOS,
        isDark = true,
        pageBg = Color(0xFF090B10),
        cardSolid = Color(0xFF1A1D25),
        cardGlass = Color(0xE81A1D25),
        cardBorder = Color(0x1CFFFFFF),
        cardShadow = Color(0x40000000),
        railBg = Color(0xE610131A),
        railBorder = Color(0x16FFFFFF),
        railIndBg = Color(0xFF222A3A),
        railIndBorder = Color(0x3893C5FD),
        railIndShadow = Color(0x28000000),
        railIndText = Color(0xFF93C5FD),
        accent = Color(0xFF4F8BFF),
        accentSoft = Color(0xFF1A2842),
        accentText = Color(0xFF93C5FD),
        onAccent = Color.White,
        danger = Color(0xFFFCA5A5),
        dangerSoft = Color(0x28F87171),
        ok = Color(0xFF6EE7B7),
        okSoft = Color(0x2634D399),
        textPrimary = Color(0xFFF5F7FA),
        textSecondary = Color(0xFFB4B9C6),
        textMuted = Color(0xFF8890A0),
        divider = Color(0x18FFFFFF),
        pill = Color(0xFF242833),
        rowSelected = Color(0xFF252A36),
        searchBg = Color(0xFF20242F),
        gridLine = Color(0x14FFFFFF),
        innerRadius = 14.dp,
        courseRadius = 12.dp,
        cardPad = 20.dp,
        cardGap = 14.dp
    )
} else {
    WideTokens(
        style = UiStyle.IOS,
        isDark = false,
        pageBg = Color(0xFFEEF2F8),
        cardSolid = Color(0xFFFFFFFF),
        cardGlass = Color(0xEEFFFFFF),
        cardBorder = Color(0x120F172A),
        cardShadow = Color(0x100F172A),
        railBg = Color(0xE8F3F6FB),
        railBorder = Color(0x140F172A),
        railIndBg = Color(0xFFFFFFFF),
        railIndBorder = Color(0x160F172A),
        railIndShadow = Color(0x120F172A),
        railIndText = Color(0xFF1D4ED8),
        accent = Color(0xFF2563EB),
        accentSoft = Color(0xFFE8F0FE),
        accentText = Color(0xFF1D4ED8),
        onAccent = Color.White,
        danger = Color(0xFFDC2626),
        dangerSoft = Color(0x18DC2626),
        ok = Color(0xFF059669),
        okSoft = Color(0x1810B981),
        textPrimary = Color(0xFF111827),
        textSecondary = Color(0xFF4B5563),
        textMuted = Color(0xFF7C8596),
        divider = Color(0x140F172A),
        pill = Color(0xFFEAF0F7),
        rowSelected = Color(0xFFE5ECF6),
        searchBg = Color(0xFFE6ECF5),
        gridLine = Color(0x100F172A),
        innerRadius = 14.dp,
        courseRadius = 12.dp,
        cardPad = 20.dp,
        cardGap = 14.dp
    )
}

@Composable
fun rememberWideTokens(isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f): WideTokens {
    return wideTokens(UiStyle.IOS, isDark)
}

/**
 * 宽屏页面底层：iOS 液态玻璃专属画布底色 + 三层极克制柔彩极光微晕。
 */
@Composable
fun WideBackdrop(modifier: Modifier = Modifier) {
    val t = rememberWideTokens()
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = t.pageBg)
        val w = size.width
        val h = size.height
        fun glow(cx: Float, cy: Float, radius: Float, color: Color, end: Float) {
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(0f to color, end to Color.Transparent),
                    center = Offset(cx, cy),
                    radius = radius
                )
            )
        }
        if (t.isDark) {
            glow(w * 0.14f, h * 0.04f, 660.dp.toPx(), Color(0xFF1D4ED8).copy(alpha = 0.17f), 0.68f)
            glow(w * 0.90f, h * 0.22f, 600.dp.toPx(), Color(0xFF6D28D9).copy(alpha = 0.13f), 0.64f)
            glow(w * 0.48f, h * 0.98f, 620.dp.toPx(), Color(0xFF0F766E).copy(alpha = 0.11f), 0.62f)
        } else {
            glow(w * 0.12f, h * 0.02f, 680.dp.toPx(), Color(0xFF93C5FD).copy(alpha = 0.22f), 0.66f)
            glow(w * 0.94f, h * 0.24f, 620.dp.toPx(), Color(0xFFFBCFE8).copy(alpha = 0.20f), 0.64f)
            glow(w * 0.44f, h * 1.02f, 640.dp.toPx(), Color(0xFFA7F3D0).copy(alpha = 0.16f), 0.62f)
        }
    }
}

/** 画布用颜色：当前宽屏液态玻璃页面底色 */
@Composable
fun widePageBackground(): Color = rememberWideTokens().pageBg

/**
 * iOS 液态玻璃宽屏卡片：22dp 流畅圆角、高通透半透明玻璃面、上沿镜面高光棱线、克制环境阴影。
 */
@Composable
fun Modifier.wideCard(
    t: WideTokens = rememberWideTokens(),
    shape: Shape = RoundedCornerShape(t.cardRadius),
    color: Color = t.cardGlass
): Modifier {
    return this
        .shadow(
            elevation = if (t.isDark) 4.dp else 3.dp,
            shape = shape,
            clip = false,
            ambientColor = t.cardShadow,
            spotColor = t.cardShadow
        )
        .clip(shape)
        .background(color)
        .glassEdge(
            shape = shape,
            topAlpha = if (t.isDark) 0.16f else 0.85f,
            edgeAlpha = if (t.isDark) 0.04f else 0.22f,
            strokeWidth = 0.8.dp
        )
}

/**
 * 顶部柔和极光 Hero 顶栏（液态玻璃氛围渐变）。
 */
@Composable
fun HyperHeroBanner(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    height: Dp = 200.dp
) {
    val t = rememberWideTokens()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(color = t.pageBg)

            fun blob(cx: Float, cy: Float, radius: Float, color: Color) {
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(0f to color, 0.72f to color.copy(alpha = 0.18f), 1f to Color.Transparent),
                        center = Offset(cx, cy),
                        radius = radius
                    )
                )
            }

            if (t.isDark) {
                blob(w * 0.22f, h * 0.28f, w * 0.56f, Color(0xFF3B4CCA).copy(alpha = 0.42f))
                blob(w * 0.78f, h * 0.24f, w * 0.54f, Color(0xFF9D4EDD).copy(alpha = 0.34f))
                blob(w * 0.55f, h * 0.62f, w * 0.50f, Color(0xFF1D4ED8).copy(alpha = 0.26f))
            } else {
                blob(w * 0.20f, h * 0.22f, w * 0.62f, Color(0xFFB7C6FF).copy(alpha = 0.78f))
                blob(w * 0.78f, h * 0.18f, w * 0.58f, Color(0xFFF6C1E3).copy(alpha = 0.72f))
                blob(w * 0.88f, h * 0.66f, w * 0.48f, Color(0xFFD6EEFF).copy(alpha = 0.68f))
                blob(w * 0.46f, h * 0.52f, w * 0.46f, Color(0xFFE0D4FF).copy(alpha = 0.52f))
            }

            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.58f to Color.Transparent,
                        0.88f to t.pageBg.copy(alpha = 0.78f),
                        1.0f to t.pageBg
                    )
                )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = title,
                fontSize = 32.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.5).sp,
                color = t.textPrimary,
                textAlign = TextAlign.Center
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = t.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * 设置左侧列表图标容器：30dp 圆角矩形中性单色底 + 黑白简笔线框图标。
 */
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
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(size * 0.58f)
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

/** 键值对设置行：54dp 舒展行高 */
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
            .heightIn(min = 54.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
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
                Text(
                    text = "›",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Normal,
                    color = t.textMuted.copy(alpha = 0.65f)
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
        fontWeight = FontWeight.Medium,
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

/** 液态玻璃柔和小按钮：支持按压微缩放、可选简笔前导图标 */
@Composable
fun WideChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    height: Dp = 32.dp,
    enabled: Boolean = true,
    color: Color? = null,
    leadingIcon: ImageVector? = null
) {
    val t = rememberWideTokens()
    val shape = RoundedCornerShape(11.dp)
    val bg by animateColorAsState(
        targetValue = if (primary) t.accent else t.pill,
        animationSpec = tween(160),
        label = "chipBg"
    )
    val fg = color ?: if (primary) t.onAccent else t.textPrimary
    val contentColor = if (enabled) fg else fg.copy(alpha = 0.38f)

    Row(
        modifier = modifier
            .widePressScale(enabled = enabled)
            .height(height)
            .clip(shape)
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = if (leadingIcon != null) 10.dp else 12.dp),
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

/** 液态玻璃图标按钮：用于工具栏、浮窗顶栏与输入区动作，自带按压弹簧 */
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
    iconSize: Dp = 17.dp,
    tintOverride: Color? = null
) {
    val t = rememberWideTokens()
    val shape = RoundedCornerShape(11.dp)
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
            .widePressScale(enabled = enabled, pressedScale = 0.93f)
            .size(size)
            .clip(shape)
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) fg else fg.copy(alpha = 0.35f),
            modifier = Modifier.size(iconSize)
        )
    }
}

enum class WideTagKind { Normal, Urgent, Ok }

/** 小标签：柔和圆角胶囊 */
@Composable
fun WideTagChip(text: String, modifier: Modifier = Modifier, kind: WideTagKind = WideTagKind.Normal) {
    val t = rememberWideTokens()
    val (bg, fg) = when (kind) {
        WideTagKind.Normal -> t.accentSoft to t.accentText
        WideTagKind.Urgent -> t.dangerSoft to t.danger
        WideTagKind.Ok -> t.okSoft to t.ok
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.5.dp),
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

/** 筛选/开关胶囊：带平滑颜色过渡与按压微缩 */
@Composable
fun WideFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val t = rememberWideTokens()
    val shape = RoundedCornerShape(99.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) t.accent else t.pill,
        animationSpec = tween(160),
        label = "filterPillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) t.onAccent else t.textSecondary,
        animationSpec = tween(160),
        label = "filterPillFg"
    )
    Row(
        modifier = modifier
            .widePressScale()
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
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

/** 统一空态组件（单色简笔图标圆徽 + 主副文案 + 可选主行动按钮） */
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
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(t.pill)
                    .border(0.75.dp, t.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = t.textSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                fontSize = 17.sp,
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
                Spacer(Modifier.height(6.dp))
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
    height: Dp = 6.dp
) {
    val t = rememberWideTokens()
    val pct = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(99.dp))
            .background(t.pill)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(pct)
                .height(height)
                .clip(RoundedCornerShape(99.dp))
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
            .background(t.pill)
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

/** 柔和液态玻璃分段控件：选中项纯白微浮 + 平滑颜色过渡 */
@Composable
fun <T> WideSegmented(
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val outer = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .clip(outer)
            .background(t.pill)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (label, value) ->
            val active = value == selected
            val itemShape = RoundedCornerShape(9.dp)
            val textColor by animateColorAsState(
                targetValue = if (active) t.textPrimary else t.textSecondary,
                animationSpec = tween(150),
                label = "segText"
            )
            Box(
                modifier = Modifier
                    .widePressScale(pressedScale = 0.96f)
                    .clip(itemShape)
                    .then(
                        if (active) Modifier
                            .shadow(1.5.dp, itemShape, clip = false, ambientColor = Color(0x16000000), spotColor = Color(0x16000000))
                            .background(t.cardSolid)
                        else Modifier
                    )
                    .clickable { onSelect(value) }
                    .padding(horizontal = 13.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/** 设置行：54dp 舒展行高，15sp 主标题，柔和极细分隔线 */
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
                .heightIn(min = 54.dp)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = t.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.5.sp,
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

/** 宽屏页面根容器统一底色 */
@Composable
fun WidePageModifier(modifier: Modifier = Modifier): Modifier {
    val t = rememberWideTokens()
    return modifier.fillMaxSize().background(t.pageBg)
}

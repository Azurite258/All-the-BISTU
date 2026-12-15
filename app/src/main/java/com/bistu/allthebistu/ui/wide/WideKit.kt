package com.bistu.allthebistu.ui.wide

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.ui.theme.LocalUiStyle
import com.bistu.allthebistu.ui.theme.UiStyle
import com.bistu.allthebistu.ui.theme.glassEdge

/**
 * 平板宽屏（Expanded，≥840dp）专用视觉令牌。
 *
 * 参考 Xiaomi HyperOS 4 平板端设计语言：
 * - 柔和中性画布底色（浅色 `#F6F6F6` / 深色 `#0B0B0D`）+ 纯净实底白卡（`20–22dp` 大圆角）
 * - 去重描边与重阴影，靠明度对比与克制留白建立层次
 * - 清晰舒展的排版阶梯（页标题 26–28sp / 卡片标题 20–22sp / 列表主文 15sp / 辅助 12.5–13.5sp）
 * - 与手机端 [UiStyle] 完全独立，不影响手机端像素。
 */
data class WideTokens(
    val style: Int,
    val isDark: Boolean,
    val pageBg: Color,
    val cardSolid: Color,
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
    val cardRadius: Dp = 20.dp
    val railRadius: Dp = 14.dp
    val pagePad: Dp = 20.dp
    val isIos: Boolean get() = style == UiStyle.IOS
    val isMinimal: Boolean get() = style == UiStyle.MINIMAL
    val isGlass: Boolean get() = style == UiStyle.IOS
}

private val IosCardLight = Color(0xFFFFFFFF)
private val IosCardDark = Color(0xFF1C1C1F)

fun wideTokens(style: Int, isDark: Boolean): WideTokens = when (UiStyle.sanitize(style)) {
    UiStyle.IOS -> if (isDark) WideTokens(
        style = UiStyle.IOS, isDark = true,
        pageBg = Color(0xFF0A0B0E), cardSolid = IosCardDark, cardBorder = Color(0x14FFFFFF),
        cardShadow = Color(0x33000000), railBg = Color(0xFF111216), railBorder = Color(0x12FFFFFF),
        railIndBg = Color(0xFF252834), railIndBorder = Color(0x2893C5FD), railIndShadow = Color.Transparent,
        railIndText = Color(0xFF93C5FD), accent = Color(0xFF3B82F6), accentSoft = Color(0xFF1A2740),
        accentText = Color(0xFF93C5FD), onAccent = Color.White,
        textPrimary = Color(0xFFF5F5F7), textSecondary = Color(0xFFAEAEB2), textMuted = Color(0xFF8E8E93),
        divider = Color(0x14FFFFFF), pill = Color(0xFF26262B), rowSelected = Color(0xFF28282D),
        searchBg = Color(0xFF232328), gridLine = Color(0x12FFFFFF),
        innerRadius = 14.dp, courseRadius = 12.dp, cardPad = 20.dp, cardGap = 14.dp
    ) else WideTokens(
        style = UiStyle.IOS, isDark = false,
        pageBg = Color(0xFFF6F6F8), cardSolid = IosCardLight, cardBorder = Color(0x0A000000),
        cardShadow = Color(0x080F172A), railBg = Color(0xFFF6F6F8), railBorder = Color(0x12000000),
        railIndBg = Color(0xFFEAECEF), railIndBorder = Color.Transparent, railIndShadow = Color.Transparent,
        railIndText = Color(0xFF1A1A1A), accent = Color(0xFF2A6FE0), accentSoft = Color(0xFFEAF1FD),
        accentText = Color(0xFF225EC4), onAccent = Color.White,
        textPrimary = Color(0xFF1A1A1A), textSecondary = Color(0xFF5C5C60), textMuted = Color(0xFF8E8E93),
        divider = Color(0x12000000), pill = Color(0xFFF0F0F3), rowSelected = Color(0xFFEBEBED),
        searchBg = Color(0xFFEAEAEF), gridLine = Color(0x0F000000),
        innerRadius = 14.dp, courseRadius = 12.dp, cardPad = 20.dp, cardGap = 14.dp
    )

    UiStyle.MINIMAL -> if (isDark) WideTokens(
        style = UiStyle.MINIMAL, isDark = true,
        pageBg = Color(0xFF0C0C0C), cardSolid = Color(0xFF1A1A1A), cardBorder = Color(0xFF262626),
        cardShadow = Color.Transparent, railBg = Color(0xFF101010), railBorder = Color(0xFF222222),
        railIndBg = Color(0xFF262626), railIndBorder = Color.Transparent, railIndShadow = Color.Transparent,
        railIndText = Color(0xFFFAFAFA), accent = Color(0xFFF4F4F5), accentSoft = Color(0xFF262626),
        accentText = Color(0xFFFAFAFA), onAccent = Color(0xFF111111),
        textPrimary = Color(0xFFF5F5F5), textSecondary = Color(0xFFB5B5BA), textMuted = Color(0xFF8E8E93),
        divider = Color(0xFF262626), pill = Color(0xFF242424), rowSelected = Color(0xFF262626),
        searchBg = Color(0xFF222222), gridLine = Color(0xFF222222),
        innerRadius = 10.dp, courseRadius = 8.dp, cardPad = 18.dp, cardGap = 12.dp
    ) else WideTokens(
        style = UiStyle.MINIMAL, isDark = false,
        pageBg = Color(0xFFF6F6F6), cardSolid = Color.White, cardBorder = Color(0x0D000000),
        cardShadow = Color.Transparent, railBg = Color(0xFFF6F6F6), railBorder = Color(0xFFE8E8EA),
        railIndBg = Color(0xFFEAEAEA), railIndBorder = Color.Transparent, railIndShadow = Color.Transparent,
        railIndText = Color(0xFF1A1A1A), accent = Color(0xFF1A1A1A), accentSoft = Color(0xFFEDEDEF),
        accentText = Color(0xFF1A1A1A), onAccent = Color.White,
        textPrimary = Color(0xFF1A1A1A), textSecondary = Color(0xFF5C5C60), textMuted = Color(0xFF8E8E93),
        divider = Color(0xFFECECEE), pill = Color(0xFFF0F0F2), rowSelected = Color(0xFFEBEBEB),
        searchBg = Color(0xFFEAEAEA), gridLine = Color(0xFFEDEDEF),
        innerRadius = 10.dp, courseRadius = 8.dp, cardPad = 18.dp, cardGap = 12.dp
    )

    else -> if (isDark) WideTokens(
        style = UiStyle.ORIGINAL, isDark = true,
        pageBg = Color(0xFF0E1117), cardSolid = Color(0xFF1A1F29), cardBorder = Color.Transparent,
        cardShadow = Color(0x38000000), railBg = Color(0xFF12161E), railBorder = Color(0x12FFFFFF),
        railIndBg = Color(0xFF2563EB), railIndBorder = Color.Transparent, railIndShadow = Color.Transparent,
        railIndText = Color.White, accent = Color(0xFF3B82F6), accentSoft = Color(0xFF1C2B44),
        accentText = Color(0xFF93C5FD), onAccent = Color.White,
        textPrimary = Color(0xFFF2F5F9), textSecondary = Color(0xFFB8C4D4), textMuted = Color(0xFF8B99AD),
        divider = Color(0xFF263040), pill = Color(0xFF232C3A), rowSelected = Color(0xFF253042),
        searchBg = Color(0xFF202836), gridLine = Color(0xFF232D3D),
        innerRadius = 14.dp, courseRadius = 14.dp, cardPad = 20.dp, cardGap = 14.dp
    ) else WideTokens(
        style = UiStyle.ORIGINAL, isDark = false,
        pageBg = Color(0xFFF5F6F8), cardSolid = Color.White, cardBorder = Color.Transparent,
        cardShadow = Color(0x0A0F172A), railBg = Color(0xFFF5F6F8), railBorder = Color(0xFFE8EBF0),
        railIndBg = Color(0xFFE8EDF5), railIndBorder = Color.Transparent, railIndShadow = Color.Transparent,
        railIndText = Color(0xFF2563EB), accent = Color(0xFF2A6FE0), accentSoft = Color(0xFFEAF1FD),
        accentText = Color(0xFF225EC4), onAccent = Color.White,
        textPrimary = Color(0xFF1A1A1A), textSecondary = Color(0xFF555E6B), textMuted = Color(0xFF8C939E),
        divider = Color(0xFFECEFF3), pill = Color(0xFFF0F2F6), rowSelected = Color(0xFFEAECEF),
        searchBg = Color(0xFFEAECEF), gridLine = Color(0xFFECEFF3),
        innerRadius = 14.dp, courseRadius = 14.dp, cardPad = 20.dp, cardGap = 14.dp
    )
}

@Composable
fun rememberWideTokens(isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f): WideTokens {
    val style = LocalUiStyle.current
    return wideTokens(style, isDark)
}

/**
 * 宽屏页面底层：干净的中性画布底色；iOS 风格叠加极克制的淡彩微光（不抢前景卡片层次）。
 */
@Composable
fun WideBackdrop(modifier: Modifier = Modifier) {
    val t = rememberWideTokens()
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = t.pageBg)
        if (!t.isIos) return@Canvas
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
            glow(w * 0.14f, h * 0.04f, 640.dp.toPx(), Color(0xFF1E3A8A).copy(alpha = 0.16f), 0.65f)
            glow(w * 0.92f, h * 0.22f, 580.dp.toPx(), Color(0xFF581C87).copy(alpha = 0.12f), 0.62f)
        } else {
            glow(w * 0.14f, h * 0.02f, 680.dp.toPx(), Color(0xFFA5B4FC).copy(alpha = 0.12f), 0.65f)
            glow(w * 0.92f, h * 0.20f, 620.dp.toPx(), Color(0xFFF9A8D4).copy(alpha = 0.10f), 0.62f)
        }
    }
}

/** 画布用颜色：当前宽屏设计稿里的页面底色（用于页面根容器） */
@Composable
fun widePageBackground(): Color = rememberWideTokens().pageBg

/**
 * HyperOS 风格宽屏卡片：20dp 流畅圆角、纯白实底、去重边框与重阴影，靠明度对比自然浮出。
 */
@Composable
fun Modifier.wideCard(
    t: WideTokens = rememberWideTokens(),
    shape: Shape = RoundedCornerShape(t.cardRadius),
    color: Color = t.cardSolid
): Modifier {
    var m: Modifier = this
    if (!t.isMinimal && t.cardShadow != Color.Transparent) {
        m = m.shadow(
            elevation = if (t.isDark) 2.dp else 1.5.dp,
            shape = shape,
            clip = false,
            ambientColor = t.cardShadow,
            spotColor = t.cardShadow
        )
    }
    m = m.clip(shape).background(color)
    if (t.isIos) {
        m = m.glassEdge(
            shape = shape,
            topAlpha = if (t.isDark) 0.12f else 0.72f,
            edgeAlpha = if (t.isDark) 0.03f else 0.16f,
            strokeWidth = 0.75.dp
        )
    } else if (t.isMinimal && t.cardBorder != Color.Transparent) {
        m = m.border(0.5.dp, t.cardBorder, shape)
    }
    return m
}

/**
 * 小米 HyperOS 4 标志性的「柔和极光渐变」Hero 顶栏。
 *
 * 浅色下是淡紫蓝 → 柔粉藕 → 冰蓝向页面 `#F6F6F8` 自然融出的氛围渐变；
 * 深色下是深靛蓝 → 暗紫红向深底融出。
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

            // 底部柔和融进页面底色，无硬接缝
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
 * 小米设置左侧列表图标：30dp 圆角矩形（9dp 圆角）彩底白图标。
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
            .clip(RoundedCornerShape(9.dp))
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

/**
 * 小米「我的设备」参数网格项：上为突出数值（15.5sp Medium）、下为克制标签（12sp Muted），无内框。
 */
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
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            color = valueColor ?: t.textPrimary,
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

/**
 * 小米「设备名称 / 存储空间 / OS 版本」式键值对行：
 * 54dp 舒展行高，左 15sp 主标题，右 14sp 次要值 + 柔和 `›`。
 */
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
                    fontSize = 14.sp,
                    color = t.textMuted,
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

/** 小标题（卡片上方或卡片内的小字） */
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

/** 柔和小按钮：无生硬边框，柔和灰底或强调色实底 */
@Composable
fun WideChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    height: Dp = 32.dp,
    enabled: Boolean = true,
    color: Color? = null
) {
    val t = rememberWideTokens()
    val shape = RoundedCornerShape(10.dp)
    val bg = if (primary) t.accent else t.pill
    val fg = color ?: if (primary) t.onAccent else t.textPrimary
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = if (primary) FontWeight.Medium else FontWeight.Normal,
            color = if (enabled) fg else fg.copy(alpha = 0.4f),
            maxLines = 1,
            softWrap = false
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
        WideTagKind.Urgent -> if (t.isDark) Color(0x2EF87171) to Color(0xFFFCA5A5)
        else Color(0x18DC2626) to Color(0xFFDC2626)
        WideTagKind.Ok -> if (t.isDark) Color(0x2634D399) to Color(0xFF6EE7B7)
        else Color(0x1810B981) to Color(0xFF059669)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** 筛选胶囊：无硬边框 */
@Composable
fun WideFilterPill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val t = rememberWideTokens()
    val shape = RoundedCornerShape(99.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) t.accent else t.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) t.onAccent else t.textSecondary,
            maxLines = 1,
            softWrap = false
        )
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

/** 浅底信息块：去掉生硬外框，提升数字与标签的层级对比 */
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
            fontSize = valueSize.sp,
            fontWeight = valueWeight,
            color = valueColor ?: t.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(text = label, fontSize = 11.5.sp, color = t.textMuted, maxLines = 1)
    }
}

/** 柔和分段控件：去外框，选中项纯白微浮 */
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
            Box(
                modifier = Modifier
                    .clip(itemShape)
                    .then(
                        if (active) Modifier
                            .shadow(1.5.dp, itemShape, clip = false, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
                            .background(t.cardSolid)
                        else Modifier
                    )
                    .clickable { onSelect(value) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                    color = if (active) t.textPrimary else t.textSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/** HyperOS 设置行：54dp 舒展行高，15sp 主标题，柔和极细分隔线 */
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

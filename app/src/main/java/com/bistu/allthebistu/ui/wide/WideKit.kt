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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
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
 * 数值逐项抄自 v3 设计稿的三套风格 × 浅/深（共 6 份）。与 [UiStyle] 里那套手机用配色
 * **完全独立**：手机端仍走原来的令牌，一个像素都不受影响。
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
    val gridLine: Color,
    val innerRadius: Dp,
    val courseRadius: Dp,
    val cardPad: Dp,
    val cardGap: Dp
) {
    val cardRadius: Dp = 22.dp
    val railRadius: Dp = 16.dp
    val pagePad: Dp = 18.dp
    val isIos: Boolean get() = style == UiStyle.IOS
    val isMinimal: Boolean get() = style == UiStyle.MINIMAL
    val isGlass: Boolean get() = style == UiStyle.IOS
}

private val IosCardLight = Color(0xFFFFFFFF)
private val IosCardDark = Color(0xFF1C1D24)

fun wideTokens(style: Int, isDark: Boolean): WideTokens = when (UiStyle.sanitize(style)) {
    UiStyle.IOS -> if (isDark) WideTokens(
        style = UiStyle.IOS, isDark = true,
        pageBg = Color(0xFF0D1117), cardSolid = IosCardDark, cardBorder = Color(0x1AFFFFFF),
        cardShadow = Color(0x57000000), railBg = Color(0xFF13161E), railBorder = Color(0x14FFFFFF),
        railIndBg = Color(0xFF262A38), railIndBorder = Color(0x4096A5FA), railIndShadow = Color(0x24FFFFFF),
        railIndText = Color(0xFF93C5FD), accent = Color(0xFF3B82F6), accentSoft = Color(0xFF1C2940),
        accentText = Color(0xFF93C5FD), onAccent = Color.White,
        textPrimary = Color(0xFFF3F4F6), textSecondary = Color(0xFFCBD5E1), textMuted = Color(0xFF94A3B8),
        divider = Color(0x14FFFFFF), pill = Color(0xFF242630), gridLine = Color(0x12FFFFFF),
        innerRadius = 18.dp, courseRadius = 12.dp, cardPad = 16.dp, cardGap = 14.dp
    ) else WideTokens(
        style = UiStyle.IOS, isDark = false,
        pageBg = Color(0xFFEEF2F8), cardSolid = IosCardLight, cardBorder = Color(0x121C1C1E),
        cardShadow = Color(0x0C0F172A), railBg = Color(0xFFF6F9FD), railBorder = Color(0x121C1C1E),
        railIndBg = Color.White, railIndBorder = Color(0x292563EB), railIndShadow = Color(0x1F2563EB),
        railIndText = Color(0xFF1D4ED8), accent = Color(0xFF2563EB), accentSoft = Color(0xFFEBF2FE),
        accentText = Color(0xFF1D4ED8), onAccent = Color.White,
        textPrimary = Color(0xFF111827), textSecondary = Color(0xFF4B5563), textMuted = Color(0xFF6B7280),
        divider = Color(0x121C1C1E), pill = Color(0xFFF2F5FA), gridLine = Color(0x0F1C1C1E),
        innerRadius = 18.dp, courseRadius = 12.dp, cardPad = 16.dp, cardGap = 14.dp
    )

    UiStyle.MINIMAL -> if (isDark) WideTokens(
        style = UiStyle.MINIMAL, isDark = true,
        pageBg = Color(0xFF111111), cardSolid = Color(0xFF1A1A1A), cardBorder = Color(0xFF2A2A2A),
        cardShadow = Color.Transparent, railBg = Color(0xFF151515), railBorder = Color(0xFF2A2A2A),
        railIndBg = Color(0xFFF4F4F5), railIndBorder = Color(0xFFF4F4F5), railIndShadow = Color.Transparent,
        railIndText = Color(0xFF111111), accent = Color(0xFFF4F4F5), accentSoft = Color(0xFF262626),
        accentText = Color(0xFFFAFAFA), onAccent = Color(0xFF111111),
        textPrimary = Color(0xFFFAFAFA), textSecondary = Color(0xFFD4D4D8), textMuted = Color(0xFF8E8E93),
        divider = Color(0xFF262626), pill = Color(0xFF222222), gridLine = Color(0xFF242424),
        innerRadius = 8.dp, courseRadius = 8.dp, cardPad = 14.dp, cardGap = 10.dp
    ) else WideTokens(
        style = UiStyle.MINIMAL, isDark = false,
        pageBg = Color(0xFFF5F5F5), cardSolid = Color.White, cardBorder = Color(0xFFE4E4E7),
        cardShadow = Color.Transparent, railBg = Color(0xFFFAFAFA), railBorder = Color(0xFFE4E4E7),
        railIndBg = Color(0xFF18181B), railIndBorder = Color(0xFF18181B), railIndShadow = Color.Transparent,
        railIndText = Color.White, accent = Color(0xFF18181B), accentSoft = Color(0xFFF0F0F2),
        accentText = Color(0xFF18181B), onAccent = Color.White,
        textPrimary = Color(0xFF18181B), textSecondary = Color(0xFF52525B), textMuted = Color(0xFF71717A),
        divider = Color(0xFFEAEAEF), pill = Color(0xFFF4F4F5), gridLine = Color(0xFFEDEDEF),
        innerRadius = 8.dp, courseRadius = 8.dp, cardPad = 14.dp, cardGap = 10.dp
    )

    else -> if (isDark) WideTokens(
        style = UiStyle.ORIGINAL, isDark = true,
        pageBg = Color(0xFF14171D), cardSolid = Color(0xFF1D232E), cardBorder = Color.Transparent,
        cardShadow = Color(0x59000000), railBg = Color(0xFF171C26), railBorder = Color.Transparent,
        railIndBg = Color(0xFF2563EB), railIndBorder = Color.Transparent, railIndShadow = Color(0x402563EB),
        railIndText = Color.White, accent = Color(0xFF3B82F6), accentSoft = Color(0xFF1E2D45),
        accentText = Color(0xFF93C5FD), onAccent = Color.White,
        textPrimary = Color(0xFFF1F5F9), textSecondary = Color(0xFFCBD5E1), textMuted = Color(0xFF94A3B8),
        divider = Color(0xFF283241), pill = Color(0xFF232C3A), gridLine = Color(0xFF252F3E),
        innerRadius = 14.dp, courseRadius = 14.dp, cardPad = 16.dp, cardGap = 12.dp
    ) else WideTokens(
        style = UiStyle.ORIGINAL, isDark = false,
        pageBg = Color(0xFFEEF1F6), cardSolid = Color.White, cardBorder = Color.Transparent,
        cardShadow = Color(0x0F0F172A), railBg = Color(0xFFF8FAFC), railBorder = Color.Transparent,
        railIndBg = Color(0xFF2563EB), railIndBorder = Color.Transparent, railIndShadow = Color(0x402563EB),
        railIndText = Color.White, accent = Color(0xFF2563EB), accentSoft = Color(0xFFE8F0FE),
        accentText = Color(0xFF1D4ED8), onAccent = Color.White,
        textPrimary = Color(0xFF1E293B), textSecondary = Color(0xFF475569), textMuted = Color(0xFF64748B),
        divider = Color(0xFFE2E8F0), pill = Color(0xFFF1F5F9), gridLine = Color(0xFFE8EDF3),
        innerRadius = 14.dp, courseRadius = 14.dp, cardPad = 16.dp, cardGap = 12.dp
    )
}

@Composable
fun rememberWideTokens(isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f): WideTokens {
    val style = LocalUiStyle.current
    return wideTokens(style, isDark)
}

/**
 * 宽屏页面底层：v3 的页面底色 + iOS 液态玻璃三层光晕。
 * 手机档继续用原来的 StyleGlow，不经过这里。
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
            glow(w * 0.12f, h * 0.02f, 680.dp.toPx(), Color(0xFF1E40AF).copy(alpha = 0.30f), 0.65f)
            glow(w * 0.96f, h * 0.26f, 620.dp.toPx(), Color(0xFF6B21A8).copy(alpha = 0.24f), 0.62f)
            glow(w * 0.44f, h * 1.06f, 660.dp.toPx(), Color(0xFF065F46).copy(alpha = 0.24f), 0.65f)
        } else {
            glow(w * 0.12f, h * 0.02f, 680.dp.toPx(), Color(0xFF60A5FA).copy(alpha = 0.25f), 0.65f)
            glow(w * 0.96f, h * 0.26f, 620.dp.toPx(), Color(0xFFF472B6).copy(alpha = 0.18f), 0.62f)
            glow(w * 0.44f, h * 1.06f, 660.dp.toPx(), Color(0xFF34D399).copy(alpha = 0.20f), 0.65f)
        }
    }
}

/** 画布用颜色：当前宽屏设计稿里的页面底色（用于页面根容器） */
@Composable
fun widePageBackground(): Color = rememberWideTokens().pageBg

/**
 * v3 卡片：22dp 圆角、实底、发丝描边、iOS 顶部冷/暖渐变 + 内高光。
 */
@Composable
fun Modifier.wideCard(
    t: WideTokens = rememberWideTokens(),
    shape: Shape = RoundedCornerShape(t.cardRadius),
    color: Color = t.cardSolid
): Modifier {
    var m: Modifier = this
    m = if (t.isMinimal) {
        m
    } else if (t.isIos) {
        m.shadow(
            elevation = 6.dp,
            shape = shape,
            clip = false,
            ambientColor = t.cardShadow,
            spotColor = t.cardShadow
        )
    } else {
        if (t.isDark) {
            m.shadow(4.dp, shape, clip = false, ambientColor = Color(0x59000000), spotColor = Color(0x59000000))
        } else {
            m.shadow(3.dp, shape, clip = false, ambientColor = Color(0x0F0F172A), spotColor = Color(0x0F0F172A))
        }
    }
    m = m.clip(shape).background(color)
    if (t.isIos) {
        m = m.background(
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (t.isDark) 0.05f else 0.07f),
                    Color.Transparent
                ),
                start = Offset(0f, 0f),
                end = Offset(900f, 700f)
            ),
            shape
        )
        m = m.border(1.dp, t.cardBorder, shape)
        m = m.glassEdge(
            shape = shape,
            topAlpha = if (t.isDark) 0.18f else 0.86f,
            edgeAlpha = if (t.isDark) 0.04f else 0.26f
        )
    } else if (t.isMinimal) {
        m = m.border(1.dp, t.cardBorder, shape)
    }
    return m
}

/** 小标题（卡片上方或卡片内的小字） */
@Composable
fun WideSubTitle(text: String, modifier: Modifier = Modifier) {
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
fun WideSideSub(
    text: String,
    modifier: Modifier = Modifier,
    weight: FontWeight? = null,
    maxLines: Int = 1
) {
    val t = rememberWideTokens()
    Text(
        text = text,
        fontSize = 11.5.sp,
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
            .height(1.dp)
            .background(t.divider)
    )
}

/** v3 btn-chip：默认灰底描边小按钮 / primary 强调底 */
@Composable
fun WideChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    height: Dp = 28.dp,
    enabled: Boolean = true,
    color: Color? = null
) {
    val t = rememberWideTokens()
    val shape = RoundedCornerShape(9.dp)
    val bg = if (primary) t.accent else t.pill
    val fg = color ?: if (primary) t.onAccent else t.textPrimary
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bg)
            .then(if (primary) Modifier else Modifier.border(1.dp, t.divider, shape))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (primary) FontWeight.Medium else FontWeight.Normal,
            color = if (enabled) fg else fg.copy(alpha = 0.4f),
            maxLines = 1,
            softWrap = false
        )
    }
}

enum class WideTagKind { Normal, Urgent, Ok }

/** v3 tag-chip：10.5sp 小标签 */
@Composable
fun WideTagChip(text: String, modifier: Modifier = Modifier, kind: WideTagKind = WideTagKind.Normal) {
    val t = rememberWideTokens()
    val (bg, fg) = when (kind) {
        WideTagKind.Normal -> t.accentSoft to t.accentText
        WideTagKind.Urgent -> if (t.isDark) Color(0x2EF87171) to Color(0xFFFCA5A5)
        else Color(0x1FDC2626) to Color(0xFFDC2626)
        WideTagKind.Ok -> if (t.isDark) Color(0x2634D399) to Color(0xFF6EE7B7)
        else Color(0x1F10B981) to Color(0xFF059669)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** v3 filter-pill */
@Composable
fun WideFilterPill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val t = rememberWideTokens()
    val shape = RoundedCornerShape(99.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) t.accent else t.pill)
            .then(if (selected) Modifier else Modifier.border(1.dp, t.divider, shape))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) t.onAccent else t.textSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** v3 progress-track + progress-fill */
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

/** v3 field-box：浅底小卡片（标签 + 值） */
@Composable
fun WideFieldBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
    valueSize: Int = 13,
    valueWeight: FontWeight = FontWeight.Medium,
    boxHeight: Dp? = null
) {
    val t = rememberWideTokens()
    val shape = RoundedCornerShape(t.innerRadius)
    Column(
        modifier = modifier
            .then(if (boxHeight != null) Modifier.height(boxHeight) else Modifier)
            .clip(shape)
            .background(t.pill)
            .border(1.dp, t.divider, shape)
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = label, fontSize = 10.5.sp, color = t.textMuted, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = valueSize.sp,
            fontWeight = valueWeight,
            color = valueColor ?: t.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** v3 seg-ctrl：浅底内嵌分段控件 */
@Composable
fun <T> WideSegmented(
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val outer = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .clip(outer)
            .background(t.pill)
            .border(1.dp, t.divider, outer)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (label, value) ->
            val active = value == selected
            val itemShape = RoundedCornerShape(7.dp)
            Box(
                modifier = Modifier
                    .clip(itemShape)
                    .then(
                        if (active) Modifier
                            .shadow(2.dp, itemShape, clip = false, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
                            .background(t.cardSolid)
                            .border(1.dp, t.cardBorder, itemShape)
                        else Modifier
                    )
                    .clickable { onSelect(value) }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) t.textPrimary else t.textSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/** v3 setting-row：48dp 行高，底部分隔线（由调用方控制最后一行） */
@Composable
fun WideSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showDivider: Boolean = true,
    trailing: @Composable () -> Unit
) {
    val t = rememberWideTokens()
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = t.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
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

/** 本地磁盘/系统返回：宽屏页面根容器统一底色 + 状态栏避让 */
@Composable
fun WidePageModifier(modifier: Modifier = Modifier): Modifier {
    val t = rememberWideTokens()
    return modifier.fillMaxSize().background(t.pageBg)
}

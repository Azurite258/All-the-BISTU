package com.bistu.allthebistu.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.bistu.allthebistu.data.prefs.AccentColor

/**
 * 全局强调色系统。
 *
 * 五个可选基础色保持用户给定的准确色值（#E8A2B8 / #B5A2DC / #8CBEDC / #91C7B1 / #E6C28B）。
 * 粉彩色直接压白字对比度不足，所以：
 * - 平板宽屏的填充型强调块（WideTokens.accent）用准确基础色 + 深墨色 onAccent；
 * - 文字/图标/按钮（Material primary、accentText）使用同色系加深（浅色）或提亮（深色）的可读变体。
 */
data class AccentColors(
    /** 五个准确基础色之一 */
    val fill: Color,
    /** 压在基础色上的深墨文字色 */
    val onFill: Color,
    /** 可读的强调色文字/图标：浅色模式加深、深色模式提亮 */
    val strong: Color,
    /** 强调色淡底（半透明基础色） */
    val soft: Color
)

object AppAccent {
    private val fillColors = listOf(
        Color(0xFFE8A2B8), // 粉
        Color(0xFFB5A2DC), // 紫
        Color(0xFF8CBEDC), // 蓝
        Color(0xFF91C7B1), // 绿
        Color(0xFFE6C28B)  // 橙
    )

    private val lightStrong = listOf(
        Color(0xFFB05475),
        Color(0xFF7460B5),
        Color(0xFF3F7A9F),
        Color(0xFF3F8168),
        Color(0xFF9E6B28)
    )

    private val darkStrong = listOf(
        Color(0xFFF2BBCB),
        Color(0xFFCDBDEE),
        Color(0xFFAED3E9),
        Color(0xFFB3DCC9),
        Color(0xFFF0D1A6)
    )

    private val inkOnPastel = Color(0xFF1E1820)

    val baseColors: List<Color> get() = fillColors

    fun sanitize(index: Int): Int = AccentColor.sanitize(index)

    fun baseColor(index: Int): Color = fillColors[sanitize(index)]

    fun colors(index: Int, isDark: Boolean): AccentColors {
        val i = sanitize(index)
        val base = fillColors[i]
        val strong = if (isDark) darkStrong[i] else lightStrong[i]
        return AccentColors(
            fill = base,
            onFill = inkOnPastel,
            strong = strong,
            soft = base.copy(alpha = if (isDark) 0.26f else 0.22f)
        )
    }

    /** 用选定强调色覆盖 Material ColorScheme 的强调相关槽位，保持其余底色/文字色不变 */
    fun applyToScheme(scheme: ColorScheme, index: Int, isDark: Boolean): ColorScheme {
        val a = colors(index, isDark)
        val onPrimary = if (isDark) inkOnPastel else Color.White
        return scheme.copy(
            primary = a.strong,
            onPrimary = onPrimary,
            primaryContainer = a.soft,
            onPrimaryContainer = a.strong,
            secondary = a.strong,
            onSecondary = onPrimary,
            secondaryContainer = a.soft,
            onSecondaryContainer = a.strong,
            surfaceTint = a.strong
        )
    }
}

val LocalAccentColors = staticCompositionLocalOf {
    AppAccent.colors(AccentColor.DEFAULT, false)
}

package com.bistu.allthebistu.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bistu.allthebistu.data.prefs.AccentColor
import com.bistu.allthebistu.data.prefs.ThemeMode
import com.bistu.allthebistu.ui.glasmio.AppGlasmioIconResolver
import com.bistu.allthebistu.ui.glasmio.GlasmioBackdropLayer
import com.bistu.allthebistu.ui.glasmio.GlasmioWallpaperPageState
import com.bistu.allthebistu.ui.glasmio.LocalGlasmioPageWallpaper
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import io.github.neoruaa.glasmio.core.glasmioTypography
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.icons.GlasmioIconProvider

/**
 * 应用主题。
 *
 * 两个正交维度：
 * - [themeMode] 决定明暗（跟随系统 / 浅 / 深）
 * - [uiStyle] 决定配色、圆角、层次（三套风格，见 [UiStyle]）
 *
 * 三套风格共用同一套页面结构，只换令牌——换风格不改布局，
 * 这样切换时才不会出现某一套独有的错位。
 *
 * @param themeMode 0=跟随系统 1=浅色 2=深色
 * @param uiStyle 界面风格，见 [UiStyle]；旧值迁移，非法值回落到默认风格
 * @param useDynamicColor 是否用 Material You 动态取色
 *        （默认关闭：动态取色会把风格配色整个盖掉，三套风格就没意义了）
 */
@Composable
fun Study1Theme(
    themeMode: Int = ThemeMode.SYSTEM,
    uiStyle: Int = UiStyle.DEFAULT,
    accentColor: Int = AccentColor.DEFAULT,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        else -> systemDark
    }

    val style = UiStyle.sanitize(uiStyle)

    // 平板/桌面宽屏（≥600dp）：卡片对齐 ui/wide 的纯色扁平样式（18dp 圆角、无渐变高光/描边）；
    // 手机 Compact（<600dp）保留原来的 iOS 玻璃渐变卡片不动。
    val widthDp = LocalConfiguration.current.screenWidthDp
    val baseMetrics = UiStyle.metrics(style)
    val metrics = if (style != UiStyle.GLASMIO && widthDp >= 600 && baseMetrics.cardStyle == CardStyle.GLASS) {
        baseMetrics.copy(
            cardRadius = 18.dp,
            innerRadius = 12.dp,
            courseRadius = 12.dp,
            pagePadding = 24.dp,
            cardPadding = 20.dp,
            cardGap = 16.dp,
            cardElevation = 0.dp,
            cardStyle = CardStyle.SHADOW
        )
    } else {
        baseMetrics
    }

    val baseColorScheme = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        UiStyle.colorScheme(style, darkTheme)
    }
    val accentColors = AppAccent.colors(accentColor, darkTheme)
    val colorScheme = AppAccent.applyToScheme(baseColorScheme, accentColor, darkTheme)

    val appContent: @Composable () -> Unit = {
        CompositionLocalProvider(
            LocalUiStyle provides style,
            LocalUiMetrics provides metrics,
            LocalAccentColors provides accentColors
        ) {
            if (style == UiStyle.GLASMIO) {
                // GlasmioTheme 已内置 MaterialTheme（glasmio 排版 + 形状 + 配色），
                // 这里不再套旧 Typography，否则 IosTypography 会读到旧字号。
                content()
            } else {
                MaterialTheme(
                    colorScheme = colorScheme,
                    typography = Typography,
                    shapes = UiStyle.shapes(style),
                    content = content
                )
            }
        }
    }

    if (style == UiStyle.GLASMIO) {
        // Only this style pays for the Glasmio layer stack. Glass controls must stay in the
        // host's overlay layer and may never be placed inside sampledContent, or the backdrop
        // would sample itself.
        //
        // 1:1 复刻 Glasmio 示例 APP：默认示例蓝（浅 #0088FF / 深 #0091FF），
        // 用户显式选了别的强调色时沿用用户色。
        val rawAccent = if (accentColor == AccentColor.DEFAULT) {
            if (darkTheme) Color(0xFF0091FF) else Color(0xFF0088FF)
        } else {
            accentColors.strong
        }
        // 深色玻璃叠在暗色流光上，强调色文字/图标统一提亮到 HSL 明度 ≥0.68 以保证可读性。
        val glasmioAccent = remember(darkTheme, rawAccent) {
            if (!darkTheme) rawAccent else {
                val hsl = FloatArray(3)
                androidx.core.graphics.ColorUtils.colorToHSL(rawAccent.toArgb(), hsl)
                hsl[2] = maxOf(hsl[2], 0.68f)
                Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
            }
        }
        val glasmioScheme = glasmioColorScheme(darkTheme, glasmioAccent)
        val glasmioColors = defaultGlassColors(darkTheme, glasmioAccent)
        // 手机端：浅色低 diffusion 保持通透，深色高 diffusion 引入烟熏黑 Tint 压暗底纹；平板维持默认不动。
        val glasmioAppearance = remember(widthDp, darkTheme) {
            if (widthDp < 600) {
                GlassAppearance(glassDiffusion = if (darkTheme) 0.76f else 0.22f)
            } else {
                GlassAppearance()
            }
        }
        val wallpaperPage = remember { GlasmioWallpaperPageState() }
        CompositionLocalProvider(LocalGlasmioPageWallpaper provides wallpaperPage) {
            GlasmioTheme(
                isDark = darkTheme,
                colorScheme = glasmioScheme,
                typography = glasmioTypography(),
                colors = glasmioColors,
                appearance = glasmioAppearance
            ) {
                GlasmioIconProvider(resolver = AppGlasmioIconResolver) {
                    GlasmioBackdropHost(
                        modifier = Modifier.fillMaxSize(),
                        sampledContent = { GlasmioBackdropLayer(darkTheme) },
                        overlayContent = { appContent() }
                    )
                }
            }
        }
    } else {
        appContent()
    }
}

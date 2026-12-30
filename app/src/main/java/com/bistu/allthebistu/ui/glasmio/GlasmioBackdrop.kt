package com.bistu.allthebistu.ui.glasmio

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.bistu.allthebistu.R
import io.github.neoruaa.glasmio.core.GlasmioTheme

/**
 * 当前 Glasmio 页面是否铺示例壁纸（Materials 页那种壁纸 + 玻璃）。
 * 根部的 GlasmioBackdropHost 采样它；其它页面保持示例的 groupedBackground 平底。
 */
class GlasmioWallpaperPageState {
    var wallpaper by mutableStateOf(false)
}

val LocalGlasmioPageWallpaper = staticCompositionLocalOf { GlasmioWallpaperPageState() }

/** 壁纸页进入组合时置 true，离开时还原成平底。 */
@Composable
fun RememberGlasmioWallpaperPage(enabled: Boolean = true) {
    val state = LocalGlasmioPageWallpaper.current
    DisposableEffect(enabled) {
        if (enabled) state.wallpaper = true
        onDispose { if (enabled) state.wallpaper = false }
    }
}

/**
 * The page beneath every Glasmio glass surface.
 *
 * 复刻 Glasmio 示例 APP：普通页是 groupedBackground 纯色平底（浅 #F2F2F6 / 深黑），
 * 只有壁纸页显示示例壁纸 ios27_wallpaper_light / dark。
 */
@Composable
fun GlasmioBackdropLayer(isDark: Boolean, modifier: Modifier = Modifier) {
    if (LocalGlasmioPageWallpaper.current.wallpaper) {
        Image(
            painter = painterResource(
                if (isDark) R.drawable.glasmio_wallpaper_dark else R.drawable.glasmio_wallpaper_light
            ),
            contentDescription = null,
            modifier = modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(GlasmioTheme.colors.groupedBackground)
        )
    }
}

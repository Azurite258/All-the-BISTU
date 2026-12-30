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
import com.bistu.allthebistu.ui.adaptive.currentWindowWidthClass
import io.github.neoruaa.glasmio.core.GlasmioTheme

/**
 * 旧版「仅壁纸页」标记保留兼容；手机端 Glasmio 已统一铺流光壁纸，不再逐页切换背景。
 */
class GlasmioWallpaperPageState {
    var wallpaper by mutableStateOf(false)
}

val LocalGlasmioPageWallpaper = staticCompositionLocalOf { GlasmioWallpaperPageState() }

@Composable
fun RememberGlasmioWallpaperPage(enabled: Boolean = true) {
    val state = LocalGlasmioPageWallpaper.current
    DisposableEffect(enabled) {
        if (enabled) state.wallpaper = true
        onDispose { if (enabled) state.wallpaper = false }
    }
}

/**
 * Glasmio 玻璃下方的采样源：手机端统一铺流光壁纸，让每张玻璃卡都有色彩与光影可折射；
 * 非手机宽度保持 groupedBackground 平底（平板布局已回退，不随手机改动）。
 */
@Composable
fun GlasmioBackdropLayer(isDark: Boolean, modifier: Modifier = Modifier) {
    if (!currentWindowWidthClass().usesNavRail) {
        Image(
            painter = painterResource(
                if (isDark) R.drawable.glasmio_bg_dark else R.drawable.glasmio_bg_light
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

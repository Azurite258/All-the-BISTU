package com.bistu.allthebistu.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 全局统一的「小横线」加载指示器。
 *
 * 一条低透明度短轨道，上面一段高亮短线段左右缓慢滑动；
 * 替代全仓库原先的圆形转圈与三点呼吸动画。
 */
@Composable
fun SmallLineLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    width: Dp = 22.dp,
    height: Dp = 3.dp
) {
    val transition = rememberInfiniteTransition(label = "smallLineLoading")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "smallLineProgress"
    )
    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .semantics { contentDescription = "加载中" }
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = color.copy(alpha = 0.20f),
            cornerRadius = radius
        )
        val segmentWidth = (size.width * 0.44f).coerceAtLeast(size.height)
        val x = (size.width - segmentWidth) * progress
        drawRoundRect(
            color = color,
            topLeft = Offset(x, 0f),
            size = Size(segmentWidth, size.height),
            cornerRadius = radius
        )
    }
}

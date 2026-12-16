package com.bistu.allthebistu.ui.wide

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.ui.icons.MonoIcons
import kotlinx.coroutines.delay

/**
 * 平板宽屏（iOS 液态玻璃）统一动效体系。
 *
 * 原则：
 * - 物理弹簧优先，曲线统一采用 Apple / HyperOS 常见的快起柔落曲线 `(0.22, 1, 0.36, 1)`
 * - 全程使用 GPU `graphicsLayer` 属性动画，避免触发不必要的布局重测，保持 60fps 丝滑
 * - 自动读取系统 `ANIMATOR_DURATION_SCALE`：当用户在无障碍设置关闭动画时优雅降级为即时切换
 */
object WideMotion {
    val EaseStandard = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseExit = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    /** 轻脆弹簧：按压回弹、导航滑块、开关药丸 */
    fun <T> springSnappy(visibilityThreshold: T? = null) = spring(
        dampingRatio = 0.80f,
        stiffness = 460f,
        visibilityThreshold = visibilityThreshold
    )

    /** 流体弹簧：停靠分屏让位、浮窗吸附、右侧抽屉展开 */
    fun <T> springFluid(visibilityThreshold: T? = null) = spring(
        dampingRatio = 0.84f,
        stiffness = 310f,
        visibilityThreshold = visibilityThreshold
    )

    /** 柔和弹簧：卡片/消息入场、内容形变 */
    fun <T> springGentle(visibilityThreshold: T? = null) = spring(
        dampingRatio = 0.88f,
        stiffness = 240f,
        visibilityThreshold = visibilityThreshold
    )
}

/** 检测系统是否开启了动画（关闭时返回 false，自动降级为无延迟过渡） */
@Composable
fun rememberWideMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }
}

/**
 * 优雅的物理按压微缩反馈（仅作用于宽屏组件）：
 * 手指/触控笔按下时柔顺缩至 [pressedScale]，松手弹簧回弹，不干扰外层 `clickable` 事件分发。
 */
fun Modifier.widePressScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.972f
): Modifier = composed {
    if (!enabled) return@composed this
    val motionEnabled = rememberWideMotionEnabled()
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && motionEnabled) pressedScale else 1f,
        animationSpec = if (motionEnabled) WideMotion.springSnappy() else tween(0),
        label = "widePressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
}

/**
 * 宽屏一级 Tab 切换转场：柔和淡入 + 轻微上浮 + 微缩放到 1.0，退出轻快不拖沓。
 */
@Composable
fun <T> WideTabTransition(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    val motionEnabled = rememberWideMotionEnabled()
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            if (!motionEnabled) {
                ContentTransform(EnterTransition.None, ExitTransition.None)
            } else {
                (fadeIn(animationSpec = tween(220, easing = WideMotion.EaseStandard)) +
                    slideInVertically(
                        animationSpec = tween(260, easing = WideMotion.EaseStandard),
                        initialOffsetY = { (it * 0.018f).toInt().coerceAtMost(24) }
                    ) +
                    scaleIn(
                        initialScale = 0.988f,
                        animationSpec = tween(260, easing = WideMotion.EaseStandard)
                    )) togetherWith
                    fadeOut(animationSpec = tween(130, easing = WideMotion.EaseExit))
            }
        },
        label = "wideTabTransition",
        content = { state -> content(state) }
    )
}

/**
 * 卡片/消息温和入场动效（淡入 + 轻微上移）。
 */
@Composable
fun WideEntrance(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val motionEnabled = rememberWideMotionEnabled()
    var visible by remember { mutableStateOf(!motionEnabled) }
    LaunchedEffect(Unit) {
        if (motionEnabled) {
            if (delayMillis > 0) delay(delayMillis.toLong())
            visible = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (motionEnabled) tween(220, easing = WideMotion.EaseStandard) else tween(0),
        label = "wideEntranceAlpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 14f,
        animationSpec = if (motionEnabled) WideMotion.springGentle() else tween(0),
        label = "wideEntranceY"
    )
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offsetY
        }
    ) {
        content()
    }
}

/**
 * AI「思考中…」液态三点呼吸脉冲动效。
 */
@Composable
fun WideThinkingDots(
    color: Color,
    modifier: Modifier = Modifier,
    dotSize: Dp = 6.dp
) {
    val motionEnabled = rememberWideMotionEnabled()
    if (!motionEnabled) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.7f))
                )
            }
        }
        return
    }

    val infinite = rememberInfiniteTransition(label = "thinkingDots")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "thinkingPhase"
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0..2) {
            val dist = kotlin.math.abs(phase - (i + 0.5f)).coerceAtMost(1.5f)
            val norm = (1f - dist / 1.5f).coerceIn(0f, 1f)
            val scale = 0.72f + 0.38f * norm
            val dotAlpha = 0.32f + 0.68f * norm
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = dotAlpha
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

/**
 * 浮窗拖向屏幕左边缘时的「吸附分屏预览槽」（带柔光呼吸）。
 */
@Composable
fun WideDockGhostPreview(
    width: Dp,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val motionEnabled = rememberWideMotionEnabled()
    val pulse = if (motionEnabled) {
        val infinite = rememberInfiniteTransition(label = "dockPulse")
        infinite.animateFloat(
            initialValue = 0.65f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dockPulseAlpha"
        ).value
    } else 0.9f

    val shape = RoundedCornerShape(t.cardRadius)
    Box(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
            .padding(start = 12.dp, top = 10.dp, bottom = 12.dp)
            .clip(shape)
            .background(t.accent.copy(alpha = 0.12f * pulse))
            .border(1.5.dp, t.accent.copy(alpha = 0.55f * pulse), shape),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.alpha(0.95f)
        ) {
            Icon(
                imageVector = MonoIcons.DockLeft,
                contentDescription = null,
                tint = t.accentText,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = "松手停靠左侧分屏",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = t.accentText
            )
        }
    }
}

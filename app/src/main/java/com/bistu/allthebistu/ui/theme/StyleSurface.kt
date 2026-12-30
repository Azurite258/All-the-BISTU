package com.bistu.allthebistu.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bistu.allthebistu.ui.adaptive.currentWindowWidthClass
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.navigationGlassBackground
import io.github.neoruaa.glasmio.glass.rememberNavigationInnerShadows
import kotlinx.coroutines.launch

/**
 * 卡片底：按当前界面风格决定「阴影 / 圆角 / 描边 / 顶部内高光」。
 *
 * 方向稿里六套风格分层手段不同（见 [CardStyle]），而这三件事原来散落在每个页面的
 * `.clip().background()` 里各写一遍，结果就是「只有颜色跟着换了」。统一走这里。
 *
 * 用法：
 * ```
 * Column(Modifier.fillMaxWidth().styleCard().padding(16.dp)) { … }
 * ```
 */
@Composable
fun Modifier.styleCard(
    shape: Shape = RoundedCornerShape(LocalUiMetrics.current.cardRadius),
    color: Color = defaultCardColor(),
    borderColor: Color = defaultCardBorderColor(),
): Modifier {
    val m = LocalUiMetrics.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isTablet = currentWindowWidthClass().usesNavRail
    val baseColor = defaultCardColor()
    // 平板浅色默认卡片走液态玻璃，带半透明渐变、彩光投影和蓝紫/高光边缘；
    // 手机端保持原有 iOS 卡片配色与质感不再改动；深色保持无光感的扁平深灰卡片。
    val liquid = !isDark && isTablet && m.glowBackdrop && color == baseColor
    // Glasmio 手机端：默认卡片统一升级为原生 Liquid Glass 材质（折射 + 高光 + 内阴影 + 按压弹性），
    // 只替换 Modifier 绘制链，不改调用方的布局层级；平板与旧三套外观保持原路径。
    if (LocalUiStyle.current == UiStyle.GLASMIO && !isTablet && color == baseColor) {
        return this.glasmioGlassCardSurface(shape)
    }
    return this
        .then(
            if (liquid && m.usesShadow) {
                Modifier.shadow(
                    elevation = if (m.cardElevation > 0.dp) m.cardElevation else 8.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = if (isDark) Color(0x1F2D5CFF) else Color(0x478FB5FF),
                    spotColor = if (isDark) Color(0x1F6F5BFF) else Color(0x4DB49CFF)
                )
            } else if (m.usesShadow && m.cardElevation > 0.dp) {
                // Compose 的阴影只有一个 elevation，方向稿的 box-shadow 是两层，
                // 取大范围那层的量级；两个色都压得克制，深色主题里不会糊成一圈灰晕
                Modifier.shadow(
                    elevation = m.cardElevation,
                    shape = shape,
                    clip = false,
                    ambientColor = Color(0x1F000000),
                    spotColor = Color(0x33000000)
                )
            } else {
                Modifier
            }
        )
        .then(
            if (liquid) {
                Modifier
                    .clip(shape)
                    .background(liquidGlassCardBrush(isDark))
                    .liquidGlassSheen(isDark)
                    .liquidGlassEdge(shape, isDark)
            } else {
                Modifier.clip(shape).background(color)
            }
        )
        .then(
            // 卡片底是不透明的（见 defaultCardColor 的注释），这里再叠一层极淡的冷/暖渐变，
            // 模拟「透出一点环境光」。它是一条平滑的线性渐变，且 alpha 只有 5%~7%，
            // 即使背景怎么变，也不会在卡片里形成能看见的台阶 —— 这就是和 alpha 混合的区别。
            if (!liquid && !isDark && m.cardStyle == CardStyle.GLASS) {
                Modifier.background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFFD3E4FF).copy(alpha = 0.07f),
                            Color.Transparent,
                            Color(0xFFFFDAEE).copy(alpha = 0.05f)
                        )
                    ),
                    shape
                )
            } else {
                Modifier
            }
        )
        .then(if (!liquid && m.usesBorder) Modifier.border(1.dp, borderColor, shape) else Modifier)
        .then(
            // 轻透磨砂的「厚度」全靠这一条内高光：`inset 0 1px 0 rgba(255,255,255,.94)`。
            // 0.19-i 一度压到 0.55，玻璃立刻变得像塑料板，退回到 0.86/0.26。
            // 深色下仍然压暗，否则卡片四周会发光。
            if (!liquid && !isDark && m.cardStyle == CardStyle.GLASS) {
                Modifier.glassEdge(
                    shape = shape,
                    topAlpha = 0.86f,
                    edgeAlpha = 0.26f
                )
            } else {
                Modifier
            }
        )
}

/**
 * Glasmio 手机卡片玻璃底：与 GlassSurface 同源的 navigationGlassBackground 材质。
 * 按压通过 Initial pass 被动观察（不消费事件，不影响子按钮/滚动），超过 touchSlop 视为滚动取消按压。
 */
private fun Modifier.glasmioGlassCardSurface(shape: Shape): Modifier = composed {
    val colors = GlasmioTheme.colors
    val backdrop = LocalGlassBackdrop.current
    val innerShadows = rememberNavigationInnerShadows(true)
    val scope = rememberCoroutineScope()
    val pressProgress = remember { Animatable(0f) }
    val pressState = remember(pressProgress) {
        derivedStateOf { pressProgress.value.coerceIn(-0.3f, 1.2f) }
    }
    val pressLayer: GraphicsLayerScope.() -> Unit = remember(pressProgress) {
        {
            val s = 1f - 0.022f * pressProgress.value.coerceIn(-0.3f, 1f)
            scaleX = s
            scaleY = s
        }
    }
    this
        .graphicsLayer(pressLayer)
        .pointerInput(Unit) {
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val upJob = scope.launch {
                    pressProgress.animateTo(
                        1f,
                        spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)
                    )
                }
                var tracking = true
                while (tracking) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed ||
                        (change.position - down.position).getDistance() > touchSlop
                    ) {
                        tracking = false
                    }
                }
                upJob.cancel()
                scope.launch {
                    pressProgress.animateTo(
                        0f,
                        spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow)
                    )
                }
            }
        }
        .navigationGlassBackground(
            backdrop = backdrop,
            shape = { shape },
            containerColor = colors.container,
            navigationMaterial = true,
            innerShadows = innerShadows,
            isDark = colors.isDark,
            pressProgressState = pressState
        )
}

/**
 * 顶部亮线 + 底部弱反光。
 *
 * CSS 的 `inset` 阴影在 Compose 里没有对应能力，用一条竖直渐变的**描边**模拟：
 * 上沿接近纯白、下沿只有 28% 白 —— 视觉上就是「一块有厚度的玻璃」。
 *
 * **描边必须跟着容器的真实轮廓走**（取 `shape.createOutline`）：早先这里固定用
 * `cardRadius`（22dp）画，而底栏是 60~64dp 高的胶囊（圆角 30~32dp），
 * 于是直边贴着容器、拐角却按小半径拐弯 —— 表现就是「直边和曲线的高光不均匀」。
 * 现在四个角各自由真实轮廓减去半个描边宽度，任何形状都不会再错位。
 */
fun Modifier.glassEdge(
    shape: Shape,
    topAlpha: Float = 0.94f,
    edgeAlpha: Float = 0.28f,
    strokeWidth: Dp = 1.dp
): Modifier = drawWithContent {
    drawContent()
    val w = strokeWidth.toPx()
    if (w <= 0f) return@drawWithContent
    // 亮度曲线：上沿最亮 → 12% 高度处落到「保底亮度」→ 到底部再压一档。
    //
    // 早先是从上沿一路渐变到「中段全透明」，在卡片上不明显（圆角只有 22dp），
    // 但底栏是 60~64dp 的胶囊，左右两个大圆弧正好穿过中段 —— 那段线直接淡没了，
    // 看起来就是「直边有高光、拐角没有」。
    val brush = Brush.verticalGradient(
        0f to Color.White.copy(alpha = topAlpha),
        0.12f to Color.White.copy(alpha = edgeAlpha),
        1f to Color.White.copy(alpha = edgeAlpha * 0.6f)
    )
    when (val outline = shape.createOutline(size, layoutDirection, this)) {
        is androidx.compose.ui.graphics.Outline.Rounded -> {
            val r = outline.roundRect
            // 内缩半个线宽，让 1dp 的线正好压在容器边缘内侧，不会被裁掉一半
            val inset = androidx.compose.ui.geometry.RoundRect(
                left = r.left + w / 2f,
                top = r.top + w / 2f,
                right = r.right - w / 2f,
                bottom = r.bottom - w / 2f,
                topLeftCornerRadius = r.topLeftCornerRadius.insetBy(w),
                topRightCornerRadius = r.topRightCornerRadius.insetBy(w),
                bottomRightCornerRadius = r.bottomRightCornerRadius.insetBy(w),
                bottomLeftCornerRadius = r.bottomLeftCornerRadius.insetBy(w)
            )
            val path = androidx.compose.ui.graphics.Path().apply { addRoundRect(inset) }
            drawPath(path, brush, style = Stroke(width = w))
        }
        is androidx.compose.ui.graphics.Outline.Generic ->
            drawPath(outline.path, brush, style = Stroke(width = w))
        else -> Unit
    }
}

/** 圆角半径跟着描边内缩，且不允许变成负数（小圆角时退化成直角，而不是抛异常） */
private fun CornerRadius.insetBy(strokeWidth: Float) = CornerRadius(
    (x - strokeWidth / 2f).coerceAtLeast(0f),
    (y - strokeWidth / 2f).coerceAtLeast(0f)
)

/**
 * 液态玻璃卡片底色：半透明渐变，顶部偏白、底部带蓝紫/青色环境光。
 */
@Composable
fun liquidGlassCardBrush(isDark: Boolean): Brush = Brush.linearGradient(
    colors = if (isDark) {
        listOf(
            Color(0xF51E1E21),
            Color(0xF31C1C1E),
            Color(0xF21C1B21)
        )
    } else {
        listOf(
            Color(0xFDFDFFFF),
            Color(0xFAFAFEFF),
            Color(0xF7F6FAFF)
        )
    }
)

/**
 * 卡片内部光晕：左上角高光 + 右下角蓝紫柔光。
 */
fun Modifier.liquidGlassSheen(isDark: Boolean): Modifier = drawBehind {
    val maxDim = maxOf(size.width, size.height)
    if (maxDim <= 0f) return@drawBehind
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.035f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.12f, 0f),
            radius = maxDim * 0.95f
        )
    )
    val aura = if (isDark) Color(0xFF9A82FF) else Color(0xFFB49CFF)
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                aura.copy(alpha = if (isDark) 0.045f else 0.09f),
                Color.Transparent
            ),
            center = Offset(size.width, size.height),
            radius = maxDim * 0.85f
        )
    )
}

/**
 * 液态玻璃边缘光：左上白高光，右下蓝紫反光，替代单调的纯白内描边。
 */
fun Modifier.liquidGlassEdge(
    shape: Shape,
    isDark: Boolean,
    strokeWidth: Dp = 1.dp
): Modifier = drawWithContent {
    drawContent()
    val w = strokeWidth.toPx()
    if (w <= 0f) return@drawWithContent
    val brush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.04f),
                Color(0xFFB9A2FF).copy(alpha = 0.08f),
                Color(0xFF8CC8FF).copy(alpha = 0.06f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.94f),
                Color.White.copy(alpha = 0.40f),
                Color(0xFFC9B4FF).copy(alpha = 0.50f),
                Color(0xFFBED8FF).copy(alpha = 0.40f)
            )
        },
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )
    when (val outline = shape.createOutline(size, layoutDirection, this)) {
        is androidx.compose.ui.graphics.Outline.Rounded -> {
            val r = outline.roundRect
            val inset = androidx.compose.ui.geometry.RoundRect(
                left = r.left + w / 2f,
                top = r.top + w / 2f,
                right = r.right - w / 2f,
                bottom = r.bottom - w / 2f,
                topLeftCornerRadius = r.topLeftCornerRadius.insetBy(w),
                topRightCornerRadius = r.topRightCornerRadius.insetBy(w),
                bottomRightCornerRadius = r.bottomRightCornerRadius.insetBy(w),
                bottomLeftCornerRadius = r.bottomLeftCornerRadius.insetBy(w)
            )
            val path = androidx.compose.ui.graphics.Path().apply { addRoundRect(inset) }
            drawPath(path, brush, style = Stroke(width = w))
            // 右下角光泽描边：整段圆角弧线发亮，并向右侧和底边延出长条渐隐高光，浅色底上也有湿润反光
            val rad = minOf(inset.bottomRightCornerRadius.x, inset.bottomRightCornerRadius.y)
            if (rad > w) {
                val cornerX = inset.right - rad
                val cornerY = inset.bottom - rad
                val glossStrength = if (isDark) 0.20f else 0.96f
                val glossTint = if (isDark) Color(0xFFB9E2FF) else Color(0xFFEDF5FF)
                val arcRectTopLeft = Offset(cornerX - rad, cornerY - rad)
                val arcSize = Size(rad * 2f, rad * 2f)
                val glossBrush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0.00f to glossTint.copy(alpha = glossStrength * 0.28f),
                        0.055f to Color.White.copy(alpha = glossStrength * 0.90f),
                        0.125f to Color.White.copy(alpha = glossStrength),
                        0.20f to Color.White.copy(alpha = glossStrength * 0.94f),
                        0.25f to glossTint.copy(alpha = glossStrength * 0.36f),
                        1f to Color.Transparent
                    ),
                    center = Offset(cornerX, cornerY)
                )
                // 外层柔光 + 内层锐亮
                drawArc(
                    brush = glossBrush,
                    startAngle = 0f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = arcRectTopLeft,
                    size = arcSize,
                    alpha = if (isDark) 0.42f else 0.50f,
                    style = Stroke(width = w * 2.8f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = glossBrush,
                    startAngle = 0f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = arcRectTopLeft,
                    size = arcSize,
                    style = Stroke(width = w * 1.35f, cap = StrokeCap.Round)
                )
                // 圆角两侧沿边延出长段渐隐亮边，外层柔光 + 内层锐亮，让光泽贯穿右下角两侧
                val tailColor = glossTint.copy(alpha = glossStrength * 0.84f)
                val brightEnd = Color.White.copy(alpha = glossStrength * 0.98f)
                val rightTail = minOf(maxOf(rad * 5.0f, inset.height * 0.30f), inset.height * 0.48f)
                val bottomTail = minOf(maxOf(rad * 5.0f, inset.width * 0.28f), inset.width * 0.48f)
                val fadeStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.16f to glossTint.copy(alpha = glossStrength * 0.26f),
                    0.52f to tailColor,
                    0.86f to brightEnd,
                    1.0f to brightEnd
                )
                listOf(
                    Pair(Offset(inset.right, cornerY - rightTail), Offset(inset.right, cornerY)),
                    Pair(Offset(cornerX - bottomTail, inset.bottom), Offset(cornerX, inset.bottom))
                ).forEach { (tailStart, tailEnd) ->
                    val tailBrush = Brush.linearGradient(
                        colorStops = fadeStops,
                        start = tailStart,
                        end = tailEnd
                    )
                    drawLine(
                        brush = tailBrush,
                        start = tailStart,
                        end = tailEnd,
                        alpha = if (isDark) 0.42f else 0.46f,
                        strokeWidth = w * 2.8f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        brush = tailBrush,
                        start = tailStart,
                        end = tailEnd,
                        strokeWidth = w * 1.45f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        is androidx.compose.ui.graphics.Outline.Generic ->
            drawPath(outline.path, brush, style = Stroke(width = w))
        else -> Unit
    }
}

/**
 * 把半透明色合成到页面底色上，得到一个不透明版本。
 *
 * iOS 的 `--surface` / `--surface-2` 是半透明白（`rgba(255,255,255,.55)`），
 * 铺在卡片上正好能透出底下的光晕，这是想要的效果；
 * 但**浮层**（登录提示条、弹窗、菜单）不能透 —— 一透就能看见下面滚动的课表，
 * 字压在格子上完全没法读。这两个场景必须用合成后的实色。
 */
@Composable
fun opaqueSurface(base: Color): Color {
    if (base.alpha >= 0.999f) return base
    val bg = MaterialTheme.colorScheme.background
    return Color(
        red = base.red * base.alpha + bg.red * (1f - base.alpha),
        green = base.green * base.alpha + bg.green * (1f - base.alpha),
        blue = base.blue * base.alpha + bg.blue * (1f - base.alpha),
        alpha = 1f
    )
}

/**
 * 卡片体色 —— **全 App 的卡片都从这里取**，不允许各页面自己写。
 *
 * ⚠️ 玻璃卡片**必须是不透明的**（0.20-b 的结论，2026-10-31 又被验证了一次）。
 *
 * 历史来回走了三趟，别再走第四趟：
 *
 * 1. 0.19-i 之前直接用 `surface`（iOS 是白 55%）—— 页面光晕是一大片径向渐变，卡片一透就把它
 *    原样透进来：同一张卡上半截 217、下半截 214，差 3 个色阶，手机上看着像卡里嵌了块白斑 / 重影。
 * 2. 0.20 系改成 [opaqueSurface] 混成实色 —— 干净了。但当时生活页三张卡还是 Material3 `Card`
 *    （`containerColor = surface`），和课表卡并排一看是两种材质，所以有了下面第 3 步。
 * 3. 0.20-c（`085f8e7`，10-31 09:40）把玻璃卡换成 `Color.White.copy(alpha = 0.62 / 0.085)` 的
 *    **半透明**白，想让卡片"更通透"。结果光晕照样透进来，**白色重影当天就回来了**
 *    （用户 10-31 16:48 报「卡片页出现白色重影」）。
 *
 * 所以现在：回到 0.20-b 的 [opaqueSurface]，透明度这件事彻底不谈。
 * 「通透感」不靠 alpha 撑 —— 靠三层：`styleCard` 里极淡的冷/暖线性渐变（平滑渐变不会成台阶）、
 * `glassEdge` 上沿高光 + 底沿反光、发丝描边。这三样才是轻透磨砂的辨识点。
 *
 * 要改通透度，就改 `styleCard` 那层线性渐变的 alpha，**不要动这里的 alpha**。
 */
@Composable
fun cardBodyColor(): Color {
    val surface = MaterialTheme.colorScheme.surface
    return when {
        // 壁纸分支保持 0.20-b 原样：照片明暗不可控，只能让 surface 自己透（课表网格卡另有 0.40 分支）
        AppWallpaper.enabled -> surface
        LocalUiMetrics.current.glowBackdrop -> opaqueSurface(surface)
        else -> surface
    }
}

/**
 * 页面底部要让给悬浮底栏的高度。
 *
 * [UiMetrics.contentBottom] 只算了底栏**本身**（`dockHeight + dockMarginBottom + cardGap`），
 * 而底栏外面还套了一层 `windowInsetsPadding(WindowInsets.navigationBars)` ——
 * 手势条那 24~48dp 不在里面。页面直接拿 `contentBottom` 当底部留白就会少算这一段，
 * 表现是列表最后一行钻进药丸底下、甚至从药丸下面漏出来（0.20-c 用户截图报的就是这个）。
 */
@Composable
fun rememberContentBottomInset(extra: Dp = 0.dp): Dp {
    val nav = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    return LocalUiMetrics.current.contentBottom + nav + extra
}

/** 卡片默认底色。统一走 [cardBodyColor]，不再有第二套取色逻辑。 */
@Composable
private fun defaultCardColor(): Color = cardBodyColor()

/**
 * 卡片默认底色（对外）。
 *
 * 账号卡要在「不是默认底色」的情况下（登录后是主色蓝）仍套同一套材质，
 * 只好把默认值拿出来；直接写死颜色的话，六套风格一换就又对不上了。
 */
@Composable
fun defaultCardSurfaceColor(): Color = defaultCardColor()

/**
 * 玻璃件的「分界线」色。
 *
 * 浅色用**极淡的深色**、深色用**极淡的白色**。它是用来和背景划清界限的，
 * 不是高光 —— 高光交给 [glassEdge]。两者混用过一次（都给了白），
 * 结果每一张卡片和圆钮外面都套了两条白线，看着就是白色重影。
 */
@Composable
fun glassHairlineColor(): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (isDark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color(0xFF1C1C1E).copy(alpha = 0.07f)
    }
}

/**
 * 卡片默认描边色。
 *
 * ⚠️ iOS 玻璃卡片**不能再用白色描边**。之前这里是 `rgba(255,255,255,.66)`，
 * 而下面 `glassEdge` 又会在同一圈内侧再画一条 94% 白的内高光 ——
 * 两条白线并排，在浅色页面上一眼就是「双线 / 白色重影」。
 *
 * 现在分工：描边只负责和背景划清界限，玻璃的厚度感全部交给 `glassEdge` 那一条。
 */
@Composable
private fun defaultCardBorderColor(): Color =
    if (LocalUiMetrics.current.glowBackdrop) {
        glassHairlineColor()
    } else {
        MaterialTheme.colorScheme.outline
    }

/**
 * 页面背景的彩色光晕（目前只有轻透磨砂用）。
 *
 * 轻透磨砂的前提是**底下得有颜色可透**。只写半透明 + 模糊，透出来的是一片白，
 * 看起来就是「白色卡片」，跟普通浅色主题没区别。所以这里铺三层径向色晕
 * （蓝 / 粉 / 绿），玻璃才有东西可以折射。
 *
 * 深色模式不再叠加光晕，直接铺主题底色，保持无光感的纯深色界面。
 */
@Composable
fun StyleGlow(modifier: Modifier = Modifier) {
    val m = LocalUiMetrics.current
    if (!m.glowBackdrop) return

    val base = MaterialTheme.colorScheme.background
    val isDark = base.luminance() < 0.5f
    val isTablet = currentWindowWidthClass().usesNavRail
    // 手机恢复昨天的浅蓝/浅粉/浅绿柔光；平板用更轻薄克制的蓝紫青雾霭
    val glowA = if (isTablet) Color(0xFFD8E5FF) else Color(0xFFD3E4FF)
    val glowB = if (isTablet) Color(0xFFE1D4FF) else Color(0xFFFFDAEE)
    val glowC = if (isTablet) Color(0xFFD6EEF9) else Color(0xFFD9F2E2)
    val glowD = if (isTablet) Color(0xFFECE0FF) else Color(0xFFECE0FF)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // 先铺底色：光晕是叠在主题背景上的，不能只画三个渐变（边缘会露出下层 surface 的白）
        drawRect(color = base)

        // 深色直接铺主题底色，不叠加任何径向光晕，保持无光感
        if (isDark) return@Canvas

        fun glow(cx: Float, cy: Float, radius: Float, color: Color) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(color, color.copy(alpha = 0f)),
                    center = Offset(cx, cy),
                    radius = radius
                )
            )
        }

        // 手机沿用方向稿的三团柔光；平板保留蓝紫青四团但更轻
        if (isTablet) {
            glow(w * 0.08f, h * 0.02f, w * 1.08f, glowA)
            glow(w * 0.90f, h * 0.18f, w * 0.98f, glowB)
            glow(w * 0.24f, h * 1.04f, w * 1.18f, glowC)
            glow(w * 0.80f, h * 0.92f, w * 0.95f, glowD)
        } else {
            glow(w * 0.12f, h * 0.02f, w * 1.18f, glowA)
            glow(w * 0.96f, h * 0.26f, w * 1.10f, glowB)
            glow(w * 0.44f, h * 1.06f, w * 1.28f, glowC)
        }
    }
}

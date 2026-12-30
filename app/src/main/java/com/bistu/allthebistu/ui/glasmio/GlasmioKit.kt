package com.bistu.allthebistu.ui.glasmio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bistu.allthebistu.ui.components.SmallLineLoadingIndicator
import com.bistu.allthebistu.ui.icons.MonoIcons
import com.bistu.allthebistu.ui.theme.LocalUiMetrics
import com.bistu.allthebistu.ui.theme.rememberContentBottomInset
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosCardGroupSpacing
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding

/**
 * Glasmio 外观各页共用的页面骨架与玻璃控件包装。
 *
 * 只有 `UiStyle.GLASMIO` 分支才走到这里；其它三套外观仍走各自原来的 composable，
 * 这里统一用 [LocalGlassColors]/[GlasmioTheme.colors] 取色，保证深浅色跟随主题。
 */

val GlasmioCardShape: Shape
    @Composable get() = ContinuousRoundedRectangle(LocalUiMetrics.current.cardRadius)

/** 页面主体的滚动列：透明底（露出根部的 GlasmioBackdropHost），自动让出状态栏与底部导航栏。 */
@Composable
fun GlasmioPageColumn(
    modifier: Modifier = Modifier,
    horizontal: Dp = IosPageHorizontalPadding,
    spacing: Dp = IosCardGroupSpacing,
    top: Dp = 4.dp,
    bottomExtra: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val bottom = rememberContentBottomInset(extra = bottomExtra)
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(start = horizontal, end = horizontal, top = top, bottom = bottom),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content
    )
}

/** 大标题行：左侧标题 + 副标题，右侧圆形玻璃操作按钮（示例 APP 的 largeTitle 样式）。 */
@Composable
fun GlasmioLargeTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val colors = GlasmioTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 6.dp)
        ) {
            Text(
                text = title,
                style = IosTypography.largeTitle,
                fontWeight = FontWeight.Bold,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = IosTypography.footnote,
                    color = colors.secondaryContent,
                    modifier = Modifier.padding(top = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = trailing
        )
    }
}

/**
 * 示例 APP 的白色圆角卡片（GlasmioCard）：普通页的默认卡片。
 * 需要贴在壁纸上的玻璃卡片改用 [GlassSurfaceCard]。
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = GlasmioCardShape,
    emphasis: GlassEmphasis = GlassEmphasis.Regular,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 18.dp,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable ColumnScope.() -> Unit
) {
    GlasmioCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            contentAlignment = contentAlignment
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content
            )
        }
    }
}

/** 壁纸页（Materials 式）上的大玻璃卡片：采样并模糊壁纸。 */
@Composable
fun GlassSurfaceCard(
    modifier: Modifier = Modifier,
    shape: Shape = ContinuousRoundedRectangle(32.dp),
    material: NavigationGlassMaterial = NavigationGlassMaterial.RegularLarge,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 20.dp,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = shape,
        onClick = onClick,
        contentAlignment = contentAlignment,
        material = material
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/** 玻璃圆形图标按钮（44dp，与 Glasmio 控件尺度一致）。 */
@Composable
fun GlassIconButton(
    symbol: SfSymbol,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = GlasmioTheme.colors.content,
    iconSize: Dp = 20.dp
) {
    GlasmioIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        size = LocalUiMetrics.current.iconButtonSize
    ) {
        io.github.neoruaa.glasmio.icons.SfIcon(
            symbol = symbol,
            contentDescription = contentDescription,
            tint = tint,
            size = iconSize
        )
    }
}

/** [GlassIconButton] 的字符串重载：systemName 走 [AppGlasmioIconResolver]，映射到项目自带的 MonoIcons。 */
@Composable
fun GlassIconButton(
    systemName: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = GlasmioTheme.colors.content,
    iconSize: Dp = 20.dp
) {
    GlasmioIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        size = LocalUiMetrics.current.iconButtonSize
    ) {
        SfIcon(
            systemName = systemName,
            contentDescription = contentDescription,
            tint = tint,
            size = iconSize
        )
    }
}

/**
 * 通用 Glasmio 底部 Sheet：顶部工具栏（标题 + 关闭）+ 带安全内边距的可滚动内容列。
 *
 * [LocalGlasmioSheetContentPadding] 由 GlasmioBottomSheet 按顶部栏高度和底部 inset 算好，
 * 内容不套它就会画到标题栏底下。
 */
@Composable
fun GlasmioSheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    fitContent: Boolean = true,
    scrollable: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        skipPartiallyExpanded = true,
        fitContent = fitContent,
        title = title,
        topBar = {
            GlasmioSheetTopToolbar(
                title = title,
                actions = {
                    actions()
                    GlasmioSheetToolbarButton(onClick = onDismiss) {
                        SfIcon(SfSymbol.Close, "关闭", size = 18.dp)
                    }
                }
            )
        }
    ) {
        val sheetPadding = LocalGlasmioSheetContentPadding.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(sheetPadding)
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            content = content
        )
    }
}

/** 玻璃胶囊文字按钮。文字色默认跟随 GlasmioButton 提供的内容色（Prominent 为白，Regular 为正文色）。 */
@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    emphasis: GlassEmphasis = GlassEmphasis.Regular,
    size: GlasmioButtonSize = GlasmioButtonSize.Medium,
    contentColor: Color = Color.Unspecified
) {
    GlasmioButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        emphasis = emphasis,
        size = size
    ) {
        Text(
            text = text,
            style = IosTypography.subheadline,
            fontWeight = FontWeight.Medium,
            color = if (contentColor == Color.Unspecified) LocalContentColor.current else contentColor,
            maxLines = 1
        )
    }
}

/** 小胶囊标签（「沙河馆」「今天」这类），跟随玻璃主题取色。 */
@Composable
fun GlassTag(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = GlasmioTheme.colors.accent
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = IosTypography.caption2,
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1
        )
    }
}

/**
 * 纯占位加载态：沿用全 App 统一的 [SmallLineLoadingIndicator] 小横线，
 * 绝不把带文案的加载提示替换成小横线。
 */
@Composable
fun GlasmioLoadingLine(
    modifier: Modifier = Modifier,
    color: Color = GlasmioTheme.colors.accent,
    width: Dp = 24.dp,
    height: Dp = 3.dp
) {
    SmallLineLoadingIndicator(color = color, width = width, height = height, modifier = modifier)
}

/** 文字操作入口（弱化的纯文字按钮，用于卡片内「刷新」「去预约」这类次级动作）。 */
@Composable
fun GlasmioTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = GlasmioTheme.colors.accent
) {
    Text(
        text = text,
        style = IosTypography.subheadline,
        fontWeight = FontWeight.Medium,
        color = if (enabled) color else GlasmioTheme.colors.tertiaryContent,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    )
}

/** 保留 Material 的 [LinearProgressIndicator]，只把配色换成 GlassColors。 */
@Composable
fun GlasmioLinearProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = GlasmioTheme.colors.accent
) {
    LinearProgressIndicator(
        progress = { fraction.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp)),
        color = color,
        trackColor = GlasmioTheme.colors.secondaryContent.copy(alpha = 0.18f)
    )
}

/** 通用居中提示块（空态 / 错误文案）。 */
@Composable
fun GlasmioInlineNotice(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
    color: Color = GlasmioTheme.colors.secondaryContent
) {
    Text(
        text = text,
        style = IosTypography.subheadline,
        color = color,
        textAlign = textAlign,
        modifier = modifier
    )
}

/** 玻璃卡片里的图标 + 文字行（用于校园卡、课本入口这类带图标的引导条）。 */
@Composable
fun GlasmioLeadingIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = GlasmioTheme.colors.accent,
    size: Dp = 22.dp
) {
    androidx.compose.material3.Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.padding(end = 10.dp).width(size).height(size)
    )
}

/** 一段可复用的间距。 */
@Composable
fun GlasmioVSpace(height: Dp) {
    Spacer(Modifier.height(height))
}

/** 可选中的小胶囊（楼栋 / 节次 / 星期这类单选 chip）。 */
@Composable
fun GlasmioChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GlasmioTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) colors.accent.copy(alpha = 0.16f)
                else colors.secondaryContent.copy(alpha = 0.08f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = IosTypography.subheadline,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colors.accent else colors.content,
            maxLines = 1
        )
    }
}

/** 玻璃输入框：浅色半透明底 + BasicTextField，返回键完成输入。 */
@Composable
fun GlasmioInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    val colors = GlasmioTheme.colors
    Box(
        modifier = modifier
            .clip(ContinuousRoundedRectangle(12.dp))
            .background(colors.elevatedBackground)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = IosTypography.body,
                color = colors.tertiaryContent,
                maxLines = 1
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = TextStyle(
                fontSize = IosTypography.body.fontSize,
                color = colors.content
            ),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Done else ImeAction.Default),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

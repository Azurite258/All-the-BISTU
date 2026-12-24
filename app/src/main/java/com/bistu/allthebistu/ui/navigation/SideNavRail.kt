package com.bistu.allthebistu.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.prefs.AvatarStore
import com.bistu.allthebistu.ui.adaptive.currentWindowWidthClass
import com.bistu.allthebistu.ui.icons.MonoIcons
import com.bistu.allthebistu.ui.theme.liquidGlassCardBrush
import com.bistu.allthebistu.ui.theme.liquidGlassEdge
import com.bistu.allthebistu.ui.theme.liquidGlassSheen
import com.bistu.allthebistu.ui.wide.WideMotion
import com.bistu.allthebistu.ui.wide.wideBackdropShowsThrough
import com.bistu.allthebistu.ui.wide.WideTokens
import com.bistu.allthebistu.ui.wide.rememberWideMotionEnabled
import com.bistu.allthebistu.ui.wide.rememberWideTokens
import com.bistu.allthebistu.ui.wide.widePressScale

/**
 * 平板宽屏卡（≥600dp）的左侧导航竖栏，按 v3 设计稿重做：
 * 全屏高 76dp 直角栏（不再是悬浮胶囊），rail 底色 + 右边框，
 * 顶部 20dp、底部 16dp；5 个 60×62 的竖排项，选中滑块 16dp 圆角带 0.22s 过渡。
 *
 * 「我的」这一格画用户头像（没设头像退回人形图标），不加收起按钮。
 */
@Composable
fun SideNavRail(
    currentTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val showThrough = wideBackdropShowsThrough(t)
    val lightGlassRail = showThrough && !t.isDark
    val isExpanded = currentWindowWidthClass().isExpanded
    // 「笔记」与「AI 提问」仅对平板宽屏（≥840dp Expanded）开放；Medium 过渡档维持原有 5 项
    val tabs = if (isExpanded) {
        MainTab.entries
    } else {
        MainTab.entries.filter { it != MainTab.NOTES && it != MainTab.AI_CHAT }
    }
    val activeIndex = tabs.indexOf(currentTab).coerceAtLeast(0)
    val itemHeight = 62.dp
    val gap = 6.dp
    val motionEnabled = rememberWideMotionEnabled()
    val sliderY by animateDpAsState(
        targetValue = (itemHeight + gap) * activeIndex,
        animationSpec = if (motionEnabled) WideMotion.springSnappy() else tween(0),
        label = "railSlider"
    )

    Box(
        modifier = modifier
            .width(76.dp)
            .fillMaxHeight()
            .then(
                when {
                    !showThrough -> Modifier.background(t.railBg)
                    t.isDark -> Modifier
                    // 浅色渐变上给侧栏一层半透明磨砂玻璃承载，不再是裸透明空条
                    else -> Modifier.background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xB8FFFFFF),
                                Color(0x8AFFFFFF),
                                Color(0x9EF3F7FF)
                            )
                        )
                    )
                }
            )
    ) {
        // 极细 0.5dp 右分隔线，接近小米设置双栏的克制分隔
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(0.5.dp)
                .background(if (lightGlassRail) Color(0x1C000000) else t.railBorder)
        )
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 24.dp, bottom = 16.dp)
                .width(76.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.width(60.dp)) {
                // 选中滑块：轻透磨砂微浮圆角滑块，弹簧跟随 activeIndex
                val sliderShape = RoundedCornerShape(t.railRadius)
                Box(
                    modifier = Modifier
                        .offset(y = sliderY)
                        .width(60.dp)
                        .height(itemHeight)
                        .then(
                            if (lightGlassRail) {
                                Modifier
                                    .shadow(
                                        elevation = 4.dp,
                                        shape = sliderShape,
                                        clip = false,
                                        ambientColor = Color(0x338FB5FF),
                                        spotColor = Color(0x33B4A8FF)
                                    )
                                    .clip(sliderShape)
                                    .background(liquidGlassCardBrush(false))
                                    .liquidGlassSheen(false)
                                    .liquidGlassEdge(sliderShape, false)
                            } else {
                                Modifier
                                    .then(
                                        if (t.railIndShadow != Color.Transparent) {
                                            Modifier.shadow(
                                                elevation = 3.dp,
                                                shape = sliderShape,
                                                clip = false,
                                                ambientColor = t.railIndShadow,
                                                spotColor = t.railIndShadow
                                            )
                                        } else Modifier
                                    )
                                    .clip(sliderShape)
                                    .background(t.railIndBg)
                                    .then(
                                        if (t.railIndBorder != Color.Transparent) {
                                            Modifier.border(0.6.dp, t.railIndBorder, sliderShape)
                                        } else Modifier
                                    )
                            }
                        )
                )
                Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(gap)) {
                    tabs.forEach { tab ->
                        val selected = tab == currentTab
                        RailItem(
                            tab = tab,
                            selected = selected,
                            t = t,
                            onClick = { onTabSelected(tab) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RailItem(
    tab: MainTab,
    selected: Boolean,
    t: WideTokens,
    onClick: () -> Unit
) {
    val motionEnabled = rememberWideMotionEnabled()
    val lightAccent = !t.isDark && wideBackdropShowsThrough(t)
    val contentColor by animateColorAsState(
        targetValue = when {
            selected && lightAccent -> t.accentText
            selected -> t.railIndText
            lightAccent -> Color(0xCC3C3C43)
            else -> t.textMuted
        },
        animationSpec = tween(160),
        label = "railItemColor"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.07f else 1f,
        animationSpec = if (motionEnabled) WideMotion.springSnappy() else tween(0),
        label = "railIconScale"
    )
    Column(
        modifier = Modifier
            .widePressScale(pressedScale = 0.94f)
            .width(60.dp)
            .height(62.dp)
            .clip(RoundedCornerShape(t.railRadius))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        Box(modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale }) {
            if (tab == MainTab.PROFILE) {
                RailAvatar(
                    tint = contentColor,
                    selected = selected,
                    ring = if (lightAccent) t.accentText else t.railIndText,
                    fallbackBg = t.pill
                )
            } else {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = contentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = tab.label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun RailAvatar(
    tint: Color,
    selected: Boolean,
    ring: Color,
    fallbackBg: Color
) {
    val context = LocalContext.current
    val bitmap = remember(selected) {
        runCatching { AvatarStore.load(context)?.asImageBitmap() }.getOrNull()
    }
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .then(if (selected) Modifier.border(1.5.dp, ring, CircleShape) else Modifier)
            .then(if (bitmap == null) Modifier.background(fallbackBg, CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "我的",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(20.dp).clip(CircleShape)
            )
        } else {
            Icon(
                imageVector = MonoIcons.Person,
                contentDescription = "我的",
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

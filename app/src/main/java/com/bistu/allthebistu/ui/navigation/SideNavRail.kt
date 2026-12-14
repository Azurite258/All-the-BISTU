package com.bistu.allthebistu.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.prefs.AvatarStore
import com.bistu.allthebistu.ui.wide.WideTokens
import com.bistu.allthebistu.ui.wide.rememberWideTokens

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
    val tabs = MainTab.entries
    val activeIndex = tabs.indexOf(currentTab).coerceAtLeast(0)
    val itemHeight = 62.dp
    val gap = 6.dp
    val sliderY by animateDpAsState(
        targetValue = (itemHeight + gap) * activeIndex,
        animationSpec = tween(durationMillis = 220, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "railSlider"
    )

    Box(
        modifier = modifier
            .width(76.dp)
            .fillMaxHeight()
            .background(t.railBg)
    ) {
        // 右边框画在容器最右侧，只占 1dp，不吃内容宽度
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(1.dp)
                .background(t.railBorder)
        )
        Column(
            modifier = Modifier
                .padding(top = 20.dp, bottom = 16.dp)
                .width(76.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.width(60.dp)) {
                // 选中滑块：绝对定位在 track 里，跟着 activeIndex 平移
                Box(
                    modifier = Modifier
                        .offset(y = sliderY)
                        .width(60.dp)
                        .height(itemHeight)
                        .clip(RoundedCornerShape(t.railRadius))
                        .then(
                            if (!t.isMinimal) Modifier.shadow(
                                elevation = 2.dp,
                                shape = RoundedCornerShape(t.railRadius),
                                clip = false,
                                ambientColor = t.railIndShadow,
                                spotColor = t.railIndShadow
                            ) else Modifier
                        )
                        .background(t.railIndBg)
                        .then(
                            if (t.railIndBorder != Color.Transparent) {
                                Modifier.border(1.dp, t.railIndBorder, RoundedCornerShape(t.railRadius))
                            } else Modifier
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
    val contentColor by animateColorAsState(
        targetValue = if (selected) t.railIndText else t.textMuted,
        animationSpec = tween(160),
        label = "railItemColor"
    )
    Column(
        modifier = Modifier
            .width(60.dp)
            .height(62.dp)
            .clip(RoundedCornerShape(t.railRadius))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        if (tab == MainTab.PROFILE) {
            RailAvatar(tint = contentColor, selected = selected, ring = t.railIndText, fallbackBg = t.pill)
        } else {
            Icon(
                imageVector = tab.icon,
                contentDescription = tab.label,
                tint = contentColor,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = tab.label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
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
                imageVector = Icons.Filled.Person,
                contentDescription = "我的",
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

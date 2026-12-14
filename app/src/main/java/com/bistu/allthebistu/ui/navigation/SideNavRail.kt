package com.bistu.allthebistu.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.prefs.AvatarStore
import com.bistu.allthebistu.ui.theme.DockPill
import com.bistu.allthebistu.ui.theme.LocalUiMetrics
import com.bistu.allthebistu.ui.theme.LocalUiStyle
import com.bistu.allthebistu.ui.theme.UiStyle
import com.bistu.allthebistu.ui.theme.styleCard

/**
 * 平板用的左侧导航竖栏（≥ 600dp 时替代 [FloatingBottomBar]）。
 *
 * 为什么不直接复用底栏：
 *  - 横屏平板最大的稀缺资源是**高度**。底栏高 60dp + 底部留白 14dp，横屏 720dp 的窗口里
 *    等于白扔 10%；搬到左侧只吃宽度，横向本来就富余。
 *  - 底栏那套「药丸跟手横拖切页」的手势在竖栏上没有对应直觉，硬搬过来只会让人误触，
 *    所以这里只保留点按。
 *
 * 视觉上刻意沿用底栏的令牌（surface/描边/圆角/选中块颜色都读同一份 UiMetrics + DockPill），
 * 这样切换档位时导航看起来是「同一个东西换了个位置」，而不是两套 UI。
 */
@Composable
fun SideNavRail(
    currentTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val metrics = LocalUiMetrics.current
    val uiStyle = LocalUiStyle.current

    // 和底栏一样：明暗按页面底色判断，不能用 surface（iOS 的 surface 是半透明白）
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)

    val accentColor = UiStyle.accent(uiStyle, isDarkSurface)
    val accentText = UiStyle.accentText(uiStyle, isDarkSurface)
    val greyPill = if (isDarkSurface) Color(0xFF2A2A2A) else Color(0xFFEDEDED)
    val greyPillText = if (isDarkSurface) Color(0xFFEDEDED) else Color(0xFF111111)

    val pillColor = when (metrics.dockPill) {
        DockPill.SOLID_ACCENT -> accentColor
        DockPill.GREY -> greyPill
        DockPill.GLASS_WHITE -> Color.White.copy(alpha = 0.92f)
        else -> Color.Transparent
    }
    val pillTextColor = when (metrics.dockPill) {
        DockPill.SOLID_ACCENT -> Color.White
        DockPill.GREY -> greyPillText
        else -> accentText
    }

    // 竖栏比底栏窄：底栏一格是 (屏宽 - 两侧 12) / 4，竖栏固定 76dp 已经够放图标+两字标签
    val railWidth = 76.dp
    val itemHeight = 62.dp
    val shape = RoundedCornerShape(metrics.dockRadius)

    Column(
        modifier = modifier
            .padding(
                start = metrics.dockMarginH,
                top = metrics.dockMarginBottom,
                bottom = metrics.dockMarginBottom
            )
            .width(railWidth)
            .then(
                if (metrics.dockGlass) {
                    // 玻璃风格和卡片走同一份实现，见 FloatingBottomBar 里的同一段理由
                    Modifier.styleCard(shape = shape)
                } else {
                    Modifier
                        .shadow(
                            elevation = 14.dp,
                            shape = shape,
                            clip = false,
                            ambientColor = Color(0x22000000),
                            spotColor = Color(0x33000000)
                        )
                        .background(surfaceColor, shape)
                        .border(0.5.dp, hairline, shape)
                }
            )
            .fillMaxHeight()
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 五项竖向居中：课表 / 学习 / 课本 / 生活 / 我的。
        // 「我的」这一格画头像而不是 Person 图标，既和设计稿的项目数一致，
        // 又能把用户自己设的头像用上。
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MainTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val contentColor by animateColorAsState(
                    targetValue = if (selected) pillTextColor else onSurfaceVariant,
                    animationSpec = tween(durationMillis = 160),
                    label = "railContentColor"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .clip(RoundedCornerShape(metrics.innerRadius))
                        .then(
                            if (selected && metrics.dockPill != DockPill.NONE) {
                                Modifier.background(pillColor)
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onTabSelected(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (tab == MainTab.PROFILE) {
                            RailAvatar(selected = selected, size = 22.dp)
                        } else {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tab.label,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * 侧栏里的头像。
 *
 * 为什么是头像而不是一个 Person 图标：左下角这块是屏幕上唯一「属于用户」的位置，
 * 放自己的头像一眼就是「我的」；没设头像时退回人形图标，不加任何新交互。
 */
@Composable
private fun RailAvatar(
    selected: Boolean,
    size: androidx.compose.ui.unit.Dp
) {
    val context = LocalContext.current
    // 在「我的」页换过头像后，切回别的 tab 会重新读一次文件（几十 KB，代价可忽略）
    val bitmap = remember(selected) {
        runCatching { AvatarStore.load(context)?.asImageBitmap() }.getOrNull()
    }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val ringColor = if (selected) Color.White else UiStyle.accent(LocalUiStyle.current, isDark)

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .then(if (selected) Modifier.border(1.5.dp, ringColor, CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "我的",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(size)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = "我的",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(size * 0.55f)
                )
            }
        }
    }
}

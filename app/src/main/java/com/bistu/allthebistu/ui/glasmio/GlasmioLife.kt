package com.bistu.allthebistu.ui.glasmio

import android.content.ClipData
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.R
import com.bistu.allthebistu.data.card.PortalCardApi
import com.bistu.allthebistu.data.library.LibrarySeatApi
import com.bistu.allthebistu.ui.life.EmptyRoomCard
import com.bistu.allthebistu.ui.life.LibrarySeatCard
import com.bistu.allthebistu.ui.login.AuthHolder
import com.bistu.allthebistu.ui.theme.LocalUiMetrics
import com.bistu.allthebistu.ui.theme.rememberContentBottomInset
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.progressiveBlurBackdrop
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding

private val GoldTop = Color(0xFFF9C24A)
private val GoldBottom = Color(0xFFDF7A1C)
private val BadgeRed = Color(0xFF8E1B1B)

/**
 * 生活页的 Glasmio 版本。数据与回调全部由 [com.bistu.allthebistu.ui.LifeScreen] 传入，
 * 这里只负责 Liquid Glass 布局（手机单列）。
 */
@Composable
fun GlasmioLifeScreen(
    isLoggedIn: Boolean,
    overview: PortalCardApi.Overview?,
    loading: Boolean,
    onLogin: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDetail: () -> Unit,
    showRaw: Boolean,
    onShowRaw: () -> Unit,
    onDismissRaw: () -> Unit,
    showElectricNotice: Boolean,
    onDismissElectricNotice: () -> Unit,
    onGoWeChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = GlasmioTheme.colors
    val bottom = rememberContentBottomInset(extra = 24.dp)
    val horizontal = 16.dp

    val scrollState = rememberScrollState()
    val headerBlurBackdrop = LocalGlassBackdrop.current
    val headerBlurActive by remember { derivedStateOf { scrollState.value > 8 } }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(scrollState)
                .padding(start = horizontal, end = horizontal, top = 6.dp, bottom = bottom),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GlasmioLargeTitle(
                title = "生活",
                subtitle = "沙河校区 · 实时参考",
                scrollState = scrollState,
                trailing = {
                    if (isLoggedIn) {
                        if (loading) {
                            GlasmioLoadingLine(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                width = 22.dp
                            )
                        } else {
                            GlassIconButton(
                                symbol = SfSymbol.ArrowClockwise,
                                contentDescription = "刷新",
                                onClick = onRefresh,
                                iconSize = 18.dp
                            )
                        }
                    }
                }
            )

            val rawEntry: @Composable () -> Unit = {
                if (isLoggedIn && overview != null) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        GlasmioTextAction(
                            text = "查看原始数据",
                            onClick = onShowRaw,
                            color = colors.secondaryContent
                        )
                    }
                }
            }

            CampusSectionGlass(
                isLoggedIn = isLoggedIn,
                overview = overview,
                loading = loading,
                onLogin = onLogin,
                onOpenDetail = onOpenDetail
            )
            LibrarySeatCard()
            EmptyRoomCard()
            rawEntry()
        }

        // 顶部渐进模糊 + compact 小标题：随滚动淡入（示例 PinnedPage 的顶栏行为）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .progressiveBlurBackdrop(
                    backdrop = headerBlurBackdrop,
                    active = headerBlurActive,
                    alpha = { (scrollState.value / 110f).coerceIn(0f, 1f) }
                )
        )
        Text(
            text = "生活",
            style = IosTypography.headline,
            fontWeight = FontWeight.SemiBold,
            color = colors.content,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 10.dp)
                .graphicsLayer {
                    alpha = ((scrollState.value - 90f) / 50f).coerceIn(0f, 1f)
                }
        )
    }

    GlasmioAlertDialog(
        onDismissRequest = onDismissElectricNotice,
        title = "关于电费",
        message = "我们试过几种办法，想把宿舍电费也放进来，但暂时还没能做到——" +
            "电费余额只显示在微信企业号的「信息科大E卡通」里，" +
            "那套验证只认微信，App 这边进不去。\n\n" +
            "与其摆一个不准的数字，不如先不摆。\n\n" +
            "要看电费：微信 → 通讯录 → 我的企业 → 信息科大E卡通 → 购电入口。",
        visible = showElectricNotice,
        buttons = listOf(
            GlasmioAlertButtonSpec(
                label = "知道了",
                onClick = onDismissElectricNotice,
                role = GlasmioAlertButtonRole.Cancel
            ),
            GlasmioAlertButtonSpec(
                label = "去微信看看",
                onClick = {
                    onDismissElectricNotice()
                    onGoWeChat()
                }
            )
        )
    )

    GlasmioAlertDialog(
        onDismissRequest = onDismissRaw,
        title = "原始响应",
        visible = showRaw && overview != null,
        buttons = listOf(
            GlasmioAlertButtonSpec(
                label = "复制",
                onClick = { overview?.let { copyToClipboard(context, it.rawText()) } }
            ),
            GlasmioAlertButtonSpec(
                label = "关闭",
                onClick = onDismissRaw,
                role = GlasmioAlertButtonRole.Cancel
            )
        )
    ) {
        SelectionContainer {
            Text(
                text = overview?.rawText().orEmpty(),
                fontSize = 9.sp,
                lineHeight = 13.sp,
                fontFamily = FontFamily.Monospace,
                color = colors.secondaryContent,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            )
        }
    }
}

@Composable
private fun CampusSectionGlass(
    isLoggedIn: Boolean,
    overview: PortalCardApi.Overview?,
    loading: Boolean,
    onLogin: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val colors = GlasmioTheme.colors
    if (!isLoggedIn) {
        GlassSurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "登录后查看校园卡",
                style = IosTypography.headline,
                color = colors.content
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "消费数据来自信息门户，只覆盖当月，需要先登录一次。",
                style = IosTypography.subheadline,
                color = colors.secondaryContent
            )
            Spacer(Modifier.height(14.dp))
            GlassPillButton(
                text = "去登录",
                onClick = onLogin,
                emphasis = GlassEmphasis.Prominent,
                size = GlasmioButtonSize.Medium
            )
        }
    } else {
        CampusGlassCard(overview = overview, loading = loading, onClick = onOpenDetail)
        overview?.error?.let { err ->
            Text(
                text = err,
                style = IosTypography.caption1,
                color = colors.destructive,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun CampusGlassCard(
    overview: PortalCardApi.Overview?,
    loading: Boolean,
    onClick: () -> Unit
) {
    val monthText = when {
        overview == null || overview.error != null -> "--"
        else -> PortalCardApi.formatMoney(overview.monthSpent)
    }
    val shape = ContinuousRoundedRectangle(32.dp)
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        emphasis = GlassEmphasis.Regular,
        onClick = onClick,
        contentAlignment = Alignment.TopStart
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.linearGradient(listOf(GoldTop, GoldBottom)))
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.ic_school_badge),
                    contentDescription = "校徽",
                    modifier = Modifier.size(32.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_school_name),
                        contentDescription = "北京信息科技大学",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .height(19.dp)
                            .aspectRatio(8.43f)
                    )
                    Text(
                        text = "BEIJING INFORMATION SCIENCE & TECHNOLOGY UNIVERSITY",
                        fontSize = 4.5.sp,
                        lineHeight = 5.sp,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(BadgeRed)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "学生卡",
                        fontSize = 10.sp,
                        color = Color.White
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = "本月消费",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                    Text(
                        text = monthText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(Modifier.weight(0.62f))
                Column {
                    Text(
                        text = "网费充值",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                    Text(
                        text = overview?.networkTopUp?.let { PortalCardApi.formatMoney(it.amount) } ?: "--",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
                Spacer(Modifier.weight(1f))
            }

            Text(
                text = buildString {
                    append(
                        overview?.records?.firstOrNull()?.let {
                            "门户只提供当月数据 · 流水同步至 ${shortTime(it.time)}"
                        } ?: "门户只提供当月数据"
                    )
                    append("\n")
                    append("实时余额请在微信企业号「信息科大E卡通」查看")
                },
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                color = Color.White.copy(alpha = 0.76f),
                modifier = Modifier.padding(top = 10.dp)
            )

            Spacer(Modifier.height(13.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.22f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "校园卡状态：${overview?.status?.ifBlank { "正常" } ?: "--"}",
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.95f)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "有效期 ${overview?.expiry?.ifBlank { "--" } ?: "--"}",
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.95f)
                )
            }
        }
    }
}

/** 图书馆座位卡的 Glasmio 布局；状态与刷新逻辑仍在 [com.bistu.allthebistu.ui.life.LibrarySeatCard] 里。 */
@Composable
fun GlasmioLibrarySeatCard(
    modifier: Modifier = Modifier,
    snap: LibrarySeatApi.Snapshot?,
    loading: Boolean,
    availableFraction: Float,
    updatedText: String,
    onRefresh: () -> Unit,
    onOpenReservation: () -> Unit
) {
    val colors = GlasmioTheme.colors
    GlassSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onOpenReservation
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "图书馆座位",
                style = IosTypography.headline,
                color = colors.content
            )
            Spacer(Modifier.width(6.dp))
            GlassTag("沙河馆")
            Spacer(Modifier.weight(1f))
            if (loading) {
                GlasmioLoadingLine(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    width = 20.dp
                )
            } else {
                GlasmioTextAction(text = "刷新", onClick = onRefresh)
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            if (snap == null) {
                Box(
                    modifier = Modifier.height(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlasmioLoadingLine(width = 36.dp, height = 4.dp)
                }
            } else {
                Text(
                    text = if (snap.error != null) "--" else snap.available.toString(),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.accent,
                    lineHeight = 34.sp
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = "空座",
                style = IosTypography.subheadline,
                fontWeight = FontWeight.Medium,
                color = colors.secondaryContent,
                modifier = Modifier.padding(bottom = 5.dp)
            )
            Spacer(Modifier.weight(1f))
            if (snap != null && snap.error == null) {
                Text(
                    text = "已占 ${(snap.occupancy * 100).toInt()}%",
                    style = IosTypography.footnote,
                    color = colors.secondaryContent,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(colors.secondaryContent.copy(alpha = 0.20f))
        ) {
            if (!availableFraction.isNaN() && availableFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(availableFraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.accent)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when {
                    snap?.error != null -> snap.error
                    snap != null -> updatedText
                    else -> "正在查座位余量…"
                },
                style = IosTypography.footnote,
                lineHeight = 18.sp,
                color = if (snap?.error != null) colors.destructive else colors.secondaryContent,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "去预约",
                style = IosTypography.footnote,
                fontWeight = FontWeight.Medium,
                color = colors.accent
            )
        }
    }
}

/** 空教室入口卡的 Glasmio 布局；点开的是 [GlasmioEmptyRoomSheet]。 */
@Composable
fun GlasmioEmptyRoomCard(
    modifier: Modifier = Modifier,
    onOpen: () -> Unit
) {
    val colors = GlasmioTheme.colors
    GlassSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onOpen
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "空教室",
                    style = IosTypography.headline,
                    color = colors.content
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (AuthHolder.isLoggedIn) {
                        "按教学楼查这个时段哪些教室空着"
                    } else {
                        "登录后可用（要问教务系统）"
                    },
                    style = IosTypography.footnote,
                    lineHeight = 18.sp,
                    color = colors.secondaryContent
                )
            }
            Spacer(Modifier.width(10.dp))
            GlassTag("查询")
        }
    }
}

/**
 * 空教室查询 Sheet 的 Glasmio 布局。
 * 教室清单、并发拉课表、缓存与筛选全部留在 EmptyRoomCard.kt 的 EmptyRoomSheet 里。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlasmioEmptyRoomSheet(
    onDismiss: () -> Unit,
    dateSubtitle: String,
    buildings: List<String>,
    building: String,
    onBuildingChange: (String) -> Unit,
    sectionIndex: Int,
    onSectionChange: (Int) -> Unit,
    loadingDirectory: Boolean,
    roomsEmpty: Boolean,
    busy: Boolean,
    progress: Pair<Int, Int>,
    weekOfTarget: Int?,
    emptyRooms: List<String>,
    lessonsCount: Int,
    error: String?,
    sectionRanges: List<Pair<Int, Int>>
) {
    val colors = GlasmioTheme.colors
    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        skipPartiallyExpanded = true,
        fitContent = true,
        title = "空教室",
        topBar = {
            GlasmioSheetTopToolbar(
                title = "空教室",
                actions = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) {
                        SfIcon(symbol = SfSymbol.Close, contentDescription = "关闭")
                    }
                }
            )
        }
    ) {
        val sheetPadding = LocalGlasmioSheetContentPadding.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(sheetPadding)
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = dateSubtitle,
                style = IosTypography.footnote,
                color = colors.secondaryContent
            )

            if (buildings.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    buildings.forEach { b ->
                        GlasmioChoicePill(
                            label = b,
                            selected = building == b,
                            onClick = { onBuildingChange(b) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sectionRanges.forEachIndexed { i, range ->
                    GlasmioChoicePill(
                        label = "${range.first}-${range.second} 节",
                        selected = sectionIndex == i,
                        onClick = { onSectionChange(i) }
                    )
                }
            }

            when {
                loadingDirectory -> Row(verticalAlignment = Alignment.CenterVertically) {
                    GlasmioLoadingLine(width = 20.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "正在取教室清单…",
                        style = IosTypography.footnote,
                        color = colors.secondaryContent
                    )
                }

                roomsEmpty -> Text(
                    text = "教室清单没取到，所以算不出空教室。原因见下方。",
                    style = IosTypography.footnote,
                    lineHeight = 18.sp,
                    color = colors.secondaryContent
                )

                busy -> Column {
                    Text(
                        text = "正在查课表 ${progress.first}/${progress.second} 间…",
                        style = IosTypography.footnote,
                        color = colors.secondaryContent
                    )
                    Spacer(Modifier.height(8.dp))
                    GlasmioLinearProgress(
                        fraction = if (progress.second <= 0) 0f
                        else progress.first.toFloat() / progress.second
                    )
                }

                weekOfTarget == null -> Text(
                    text = "今天不在教学周内，没有课表可比。",
                    style = IosTypography.footnote,
                    color = colors.secondaryContent
                )

                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "共 ${emptyRooms.size} 间空着" +
                            if (building.isNotBlank()) "（$building · $lessonsCount 间已查）" else "",
                        style = IosTypography.footnote,
                        color = colors.secondaryContent
                    )
                    if (emptyRooms.isEmpty()) {
                        GlasmioInlineNotice("这个时段这栋楼的教室都排满了。换个节次或教学楼试试。")
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            emptyRooms.forEach { room ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.accent.copy(alpha = 0.14f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = room,
                                        style = IosTypography.subheadline,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (error != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ContinuousRoundedRectangle(14.dp))
                        .background(colors.destructive.copy(alpha = 0.12f))
                        .padding(14.dp)
                ) {
                    Text(
                        text = error,
                        style = IosTypography.footnote,
                        lineHeight = 18.sp,
                        color = colors.destructive
                    )
                }
            }
        }
    }
}

@Composable
private fun GlasmioChoicePill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = GlasmioTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) colors.accent.copy(alpha = 0.16f)
                else colors.secondaryContent.copy(alpha = 0.08f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = IosTypography.subheadline,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colors.accent else colors.content
        )
    }
}

/** 一卡通明细页的 Glasmio 布局。 */
@Composable
fun GlasmioCardDetailScreen(
    overview: PortalCardApi.Overview,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = GlasmioTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                symbol = SfSymbol.ChevronBack,
                contentDescription = "返回",
                onClick = onBack,
                iconSize = 18.dp
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "一卡通明细",
                style = IosTypography.title3,
                fontWeight = FontWeight.SemiBold,
                color = colors.content
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LocalUiMetrics.current.pagePadding)
                .padding(top = 4.dp, bottom = rememberContentBottomInset(extra = 12.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "本月消费",
                            style = IosTypography.footnote,
                            color = colors.secondaryContent
                        )
                        Text(
                            text = PortalCardApi.formatMoney(overview.monthSpent),
                            style = IosTypography.title2,
                            fontWeight = FontWeight.Bold,
                            color = colors.content
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "网费充值",
                            style = IosTypography.footnote,
                            color = colors.secondaryContent
                        )
                        Text(
                            text = overview.networkTopUp?.let {
                                PortalCardApi.formatMoney(it.amount)
                            } ?: "--",
                            style = IosTypography.headline,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.content
                        )
                    }
                }
            }

            Text(
                text = buildString {
                    append("当月流水 · ${overview.records.size} 笔")
                    overview.records.firstOrNull()?.let {
                        append(" · 同步至 ${shortTime(it.time)}")
                    }
                },
                style = IosTypography.footnote,
                color = colors.secondaryContent,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Text(
                text = "每笔下面显示的是交易后的卡内余额；实时余额请到微信企业号「信息科大E卡通」查看。",
                style = IosTypography.caption1,
                lineHeight = 16.sp,
                color = colors.secondaryContent.copy(alpha = 0.8f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            if (overview.records.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "本月还没有消费记录",
                            style = IosTypography.subheadline,
                            color = colors.secondaryContent
                        )
                    }
                }
            } else {
                GlasmioGroupedList {
                    overview.records.forEachIndexed { index, r ->
                        GlasmioListRow(
                            title = r.merchant,
                            subtitle = buildString {
                                append(shortTime(r.time))
                                if (r.balance.isFinite()) {
                                    append(" · 交易后余额 ")
                                    append(PortalCardApi.formatMoney(r.balance))
                                }
                            },
                            showTopSeparator = index > 0,
                            trailing = {
                                Text(
                                    text = PortalCardApi.formatMoney(r.amount, withSign = true),
                                    style = IosTypography.subheadline,
                                    fontWeight = FontWeight.Medium,
                                    color = if (r.amount > 0) colors.accent else colors.content
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun shortTime(raw: String): String {
    val m = Regex("""(\d{4})-(\d{2})-(\d{2})[ T](\d{2}):(\d{2})""").find(raw)
    return if (m != null) {
        "${m.groupValues[2]}-${m.groupValues[3]} ${m.groupValues[4]}:${m.groupValues[5]}"
    } else {
        raw
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("portal_card", text))
}

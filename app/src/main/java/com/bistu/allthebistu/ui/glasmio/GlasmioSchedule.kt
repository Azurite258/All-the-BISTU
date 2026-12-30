package com.bistu.allthebistu.ui.glasmio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.Course
import com.bistu.allthebistu.data.ScheduleData
import com.bistu.allthebistu.data.Source
import com.bistu.allthebistu.data.patch.CoursePatches
import com.bistu.allthebistu.data.prefs.AppSettings
import com.bistu.allthebistu.ui.schedule.CourseActions
import com.bistu.allthebistu.ui.schedule.CourseColors
import com.bistu.allthebistu.ui.schedule.CourseDetailSheet
import com.bistu.allthebistu.ui.schedule.DateUtils
import com.bistu.allthebistu.ui.schedule.LoadErrorText
import com.bistu.allthebistu.ui.schedule.ScheduleGrid
import com.bistu.allthebistu.ui.schedule.ScheduleGridHeader
import com.bistu.allthebistu.ui.schedule.ScheduleUiState
import com.bistu.allthebistu.ui.schedule.TERM_START_DATE
import com.bistu.allthebistu.ui.theme.LocalUiMetrics
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 课表页的 Glasmio 版本（手机端）。
 *
 * 数据加载态沿用 [ScheduleUiState]，课程网格直接复用 [ScheduleGrid]（课程块配色走 GLASMIO 的 HSL 参数），
 * 外层是通栏玻璃卡片 + 玻璃周次条。
 */
@Composable
fun GlasmioScheduleScreen(
    uiState: ScheduleUiState,
    settings: AppSettings,
    isDark: Boolean,
    onRefresh: () -> Unit,
    onAddEvent: () -> Unit,
    onReminderSettings: () -> Unit,
    onOpenLogin: () -> Unit,
    modifier: Modifier = Modifier,
    actions: CourseActions = CourseActions()
) {
    val result = uiState.loadResult
    when {
        uiState.isLoading && result == null -> GlasmioScheduleLoading(modifier)
        result?.data != null -> GlasmioScheduleContent(
            data = result.data,
            source = result.source,
            timestamp = result.timestamp,
            error = result.error,
            isDark = isDark,
            settings = settings,
            patches = uiState.patches,
            actions = actions,
            isLoggedIn = uiState.isLoggedIn,
            isRefreshing = uiState.isRefreshing,
            autoLoginHint = uiState.autoLoginHint,
            onRefresh = onRefresh,
            onAddEvent = onAddEvent,
            onReminderSettings = onReminderSettings,
            onOpenLogin = onOpenLogin,
            modifier = modifier
        )
        else -> GlasmioScheduleError(result?.error, onRefresh, modifier)
    }
}

@Composable
private fun GlasmioScheduleLoading(modifier: Modifier = Modifier) {
    val colors = GlasmioTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlasmioLoadingLine(width = 36.dp, height = 4.dp)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "正在加载课表…",
                    style = IosTypography.subheadline,
                    color = colors.secondaryContent
                )
            }
        }
    }
}

@Composable
private fun GlasmioScheduleError(
    error: Throwable?,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GlasmioTheme.colors
    val horizontal = 16.dp
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = horizontal, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        GlasmioLargeTitle(title = "课表", subtitle = "加载失败")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "加载失败",
                style = IosTypography.title3,
                fontWeight = FontWeight.SemiBold,
                color = colors.destructive
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = error?.message ?: "未知错误",
                style = IosTypography.subheadline,
                color = colors.content
            )
            Spacer(Modifier.height(14.dp))
            GlassPillButton(
                text = "重试",
                onClick = onRefresh,
                emphasis = GlassEmphasis.Prominent
            )
            if (error != null) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = error.stackTraceToString().take(2000),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = colors.secondaryContent
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlasmioScheduleContent(
    data: ScheduleData,
    source: Source,
    timestamp: Long,
    error: Throwable?,
    isDark: Boolean,
    settings: AppSettings,
    patches: CoursePatches,
    actions: CourseActions,
    isLoggedIn: Boolean,
    isRefreshing: Boolean,
    autoLoginHint: String?,
    onRefresh: () -> Unit,
    onAddEvent: () -> Unit,
    onReminderSettings: () -> Unit,
    onOpenLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GlasmioTheme.colors
    val m = LocalUiMetrics.current
    val weekRange = data.displayWeekRange
    val todayWeek = remember(data.termCode, data.termWeeks.size, weekRange) {
        DateUtils.displayWeek(termWeeks = data.termWeeks, termStartDate = TERM_START_DATE, weekRange = weekRange)
    }
    var currentWeek by rememberSaveable(data.termCode, data.termWeeks.size) { mutableIntStateOf(todayWeek) }
    var selectedCourse by remember { mutableStateOf<Course?>(null) }
    var detailCourse by remember { mutableStateOf<Course?>(null) }
    LaunchedEffect(selectedCourse) {
        if (selectedCourse != null) detailCourse = selectedCourse
    }
    var errorDetail by remember { mutableStateOf<Throwable?>(null) }
    var lastError by remember { mutableStateOf<Throwable?>(null) }
    LaunchedEffect(errorDetail) {
        if (errorDetail != null) lastError = errorDetail
    }
    LaunchedEffect(error, source, isLoggedIn) {
        if (isLoggedIn && source == Source.ASSETS && error != null) errorDetail = error
    }
    val paletteIndex = remember(data.courses) {
        CourseColors.paletteIndexFor(data.courses.map { it.name })
    }

    val weeks = remember(weekRange) { weekRange.toList() }
    val pagerState = rememberPagerState(
        initialPage = (currentWeek - weekRange.first).coerceIn(0, weeks.lastIndex),
        pageCount = { weeks.size }
    )
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            val w = weeks.getOrNull(page) ?: return@collect
            if (w != currentWeek) currentWeek = w
        }
    }
    LaunchedEffect(currentWeek) {
        val target = (currentWeek - weekRange.first).coerceIn(0, weeks.lastIndex)
        if (target != pagerState.currentPage) pagerState.animateScrollToPage(target)
    }

    val statusText = buildString {
        append(glasmioSourceLabel(source, timestamp))
        if (isLoggedIn) {
            append(
                when {
                    source == Source.ASSETS -> " · 同步失败"
                    source == Source.CACHE && error != null -> " · 未能刷新"
                    else -> " · 已登录"
                }
            )
        }
    }
    val isCurrentWeek = currentWeek == remember(data) {
        DateUtils.displayWeek(termWeeks = data.termWeeks, termStartDate = TERM_START_DATE, weekRange = weekRange)
    }
    val termWeek = data.termWeekOf(currentWeek)

    val vScroll = rememberScrollState()
    val pullState = rememberPullToRefreshState()

    val renderCourseDetail: @Composable (Course) -> Unit = { course ->
        CourseDetailSheet(
            course = course,
            currentWeek = currentWeek,
            patches = patches,
            colorScheme = settings.colorScheme,
            isDark = isDark,
            paletteIndex = paletteIndex[course.name],
            onDismiss = { selectedCourse = null },
            onSaveNote = { scope, week, text -> actions.onSaveNote(course, scope, week, text) },
            onHide = { scope, week -> actions.onHide(course, scope, week) },
            onEdit = { day, begin, end, room, teacher ->
                actions.onEdit(course, day, begin, end, room, teacher)
            },
            onClone = { day, begin -> actions.onClone(course, day, begin) },
            onRemoveClone = { actions.onRemoveClone(course) },
            onReset = { actions.onReset(course) },
            glasmioVisible = selectedCourse != null
        )
    }

    // 网格玻璃板：表头固定 + 横向翻周 + 纵向滚节次
    val gridCard: @Composable (Modifier) -> Unit = { gridModifier ->
        GlassSurface(
            modifier = gridModifier,
            shape = ContinuousRoundedRectangle(26.dp),
            contentAlignment = Alignment.TopStart
        ) {
            if (data.courses.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "本学期还没有排课",
                        style = IosTypography.headline,
                        color = colors.content
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "教务系统里这个学期暂时没有课程。排课后下拉刷新就会出现。",
                        style = IosTypography.footnote,
                        color = colors.secondaryContent,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScheduleGridHeader(
                        data = data,
                        weekNumber = currentWeek,
                        todayDayOfWeek = DateUtils.todayDayOfWeek(),
                        termStartDate = TERM_START_DATE
                    )
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        overscrollEffect = null
                    ) { page ->
                        val weekNumber = weeks.getOrNull(page) ?: return@HorizontalPager
                        Box(modifier = Modifier.verticalScroll(vScroll)) {
                            ScheduleGrid(
                                data = data,
                                weekNumber = weekNumber,
                                todayDayOfWeek = DateUtils.todayDayOfWeek(),
                                colorScheme = settings.colorScheme,
                                isDark = isDark,
                                termStartDate = TERM_START_DATE,
                                fontLevel = settings.fontLevel,
                                paletteIndex = paletteIndex,
                                onCourseClick = { selectedCourse = it },
                                showHeader = false
                            )
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp)
    ) {
        GlasmioLargeTitle(
            title = "课表",
            subtitle = statusText,
            modifier = Modifier.padding(top = 6.dp),
            trailing = {
                GlassIconButton("plus", "添加日程", onAddEvent)
                GlassIconButton("bell", "日程提醒", onReminderSettings)
            }
        )
        if (!isLoggedIn && !autoLoginHint.isNullOrBlank()) {
            Text(
                text = "$autoLoginHint · 点此登录",
                style = IosTypography.caption1,
                color = colors.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(top = 4.dp, start = 4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onOpenLogin)
            )
        }
        Spacer(Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pullToRefresh(
                    isRefreshing = isRefreshing,
                    state = pullState,
                    enabled = !vScroll.canScrollBackward,
                    onRefresh = onRefresh
                )
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlasmioWeekSelector(
                    currentWeek = currentWeek,
                    weekRange = weekRange,
                    courseCount = data.coursesInWeek(currentWeek).count { it.isArranged },
                    termWeek = termWeek,
                    isCurrentWeek = isCurrentWeek,
                    onWeekChange = { currentWeek = it }
                )
                gridCard(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = m.contentBottom)
                )
            }
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter)
            )
            var wasRefreshing by remember { mutableStateOf(false) }
            LaunchedEffect(isRefreshing) {
                if (wasRefreshing && !isRefreshing) {
                    pullState.animateToHidden()
                }
                wasRefreshing = isRefreshing
            }
        }
    }

    val errForDialog = lastError
    GlasmioAlertDialog(
        onDismissRequest = { errorDetail = null },
        title = "同步失败",
        message = errForDialog?.let { LoadErrorText.describe(it) + "\n\n" + LoadErrorText.detail(it) },
        visible = errorDetail != null,
        buttons = listOf(
            GlasmioAlertButtonSpec(
                label = if (errForDialog != null && LoadErrorText.needsRelogin(errForDialog)) "重新登录" else "重试",
                onClick = {
                    errorDetail = null
                    if (errForDialog != null && LoadErrorText.needsRelogin(errForDialog)) onOpenLogin() else onRefresh()
                }
            ),
            GlasmioAlertButtonSpec(
                label = if (errForDialog != null && LoadErrorText.needsRelogin(errForDialog)) "稍后" else "关闭",
                onClick = { errorDetail = null },
                role = GlasmioAlertButtonRole.Cancel
            )
        )
    )

    detailCourse?.let { renderCourseDetail(it) }
}

/** 玻璃周次条：上一周 /「第 N 周 · M 节课」+ 日期范围 / 下一周。 */
@Composable
private fun GlasmioWeekSelector(
    currentWeek: Int,
    weekRange: IntRange,
    courseCount: Int,
    termWeek: com.bistu.allthebistu.data.TermWeek?,
    isCurrentWeek: Boolean,
    onWeekChange: (Int) -> Unit
) {
    val colors = GlasmioTheme.colors
    val m = LocalUiMetrics.current
    val weekDateRange = remember(currentWeek, termWeek) {
        if (termWeek != null) {
            val s = termWeek.startDate.takeIf { it.length >= 10 }?.substring(5)
            val e = termWeek.endDate.takeIf { it.length >= 10 }?.substring(5)
            if (s != null && e != null) "$s ~ $e" else null
        } else {
            runCatching {
                val dates = DateUtils.weekDates(TERM_START_DATE, currentWeek)
                if (dates.size == 7) "${dates[0].substring(5)} ~ ${dates[6].substring(5)}" else null
            }.getOrNull()
        }
    }
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 10.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassIconButton(
                systemName = "chevron.left",
                contentDescription = "上一周",
                onClick = { onWeekChange(currentWeek - 1) },
                enabled = currentWeek > weekRange.first,
                iconSize = 15.dp,
                tint = if (currentWeek > weekRange.first) colors.accent else colors.tertiaryContent
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "第 $currentWeek 周",
                        style = IosTypography.headline,
                        fontWeight = FontWeight.Bold,
                        color = colors.content
                    )
                    if (!isCurrentWeek) {
                        Text(
                            text = "（非本周）",
                            style = IosTypography.caption2,
                            color = colors.secondaryContent,
                            modifier = Modifier.padding(start = 2.dp, bottom = 1.dp)
                        )
                    }
                    Text(
                        text = " · $courseCount 节课",
                        style = IosTypography.headline,
                        fontWeight = FontWeight.Bold,
                        color = colors.accent,
                        modifier = Modifier.padding(start = 1.dp)
                    )
                }
                if (weekDateRange != null) {
                    Text(
                        text = weekDateRange,
                        style = IosTypography.caption1,
                        color = colors.secondaryContent,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
            }
            GlassIconButton(
                systemName = "chevron.right",
                contentDescription = "下一周",
                onClick = { onWeekChange(currentWeek + 1) },
                enabled = currentWeek < weekRange.last,
                iconSize = 15.dp,
                tint = if (currentWeek < weekRange.last) colors.accent else colors.tertiaryContent
            )
        }
    }
}

/** 宽屏右栏：玻璃版「本周概览」。 */
internal fun glasmioSourceLabel(source: Source, timestamp: Long): String {
    val timeStr = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(timestamp))
    return when (source) {
        Source.CACHE -> "本地缓存 · $timeStr"
        Source.ASSETS -> "示例数据 · $timeStr"
        Source.NETWORK -> "已同步 · $timeStr"
        Source.ERROR -> "加载出错"
    }
}

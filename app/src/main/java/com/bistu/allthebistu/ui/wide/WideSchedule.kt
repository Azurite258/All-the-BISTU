package com.bistu.allthebistu.ui.wide

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.Course
import com.bistu.allthebistu.data.ExamArrangement
import com.bistu.allthebistu.data.ScheduleData
import com.bistu.allthebistu.data.chaoxing.ChaoxingWork
import com.bistu.allthebistu.data.prefs.AppSettings
import com.bistu.allthebistu.ui.schedule.DateUtils
import com.bistu.allthebistu.ui.schedule.NextClass
import com.bistu.allthebistu.ui.schedule.OverviewSummary
import com.bistu.allthebistu.ui.schedule.PeriodTimes
import com.bistu.allthebistu.ui.schedule.TERM_START_DATE
import com.bistu.allthebistu.ui.schedule.clockText
import com.bistu.allthebistu.ui.schedule.countdownText
import com.bistu.allthebistu.ui.schedule.daysLeftText
import com.bistu.allthebistu.ui.schedule.dueText
import com.bistu.allthebistu.ui.schedule.parseHourMinute
import com.bistu.allthebistu.ui.theme.LocalUiStyle
import com.bistu.allthebistu.ui.theme.UiStyle
import java.util.Calendar
import java.util.Locale

private val SLOT_HEIGHT = 56.dp
private val TIME_COL_WIDTH = 42.dp
private val DAY_HEADER_HEIGHT = 40.dp
private val TT_HEADER_HEIGHT = 52.dp

/**
 * 宽屏课表页（1280×720dp 的设计稿基准）。
 *
 * 左卡 798dp 课表 + 14dp 间距 + 右侧 356dp 概览/详情，外面 18dp 内边距。
 * 手机分支完全不经过这里。
 */
@Composable
internal fun WideScheduleScreen(
    data: ScheduleData,
    currentWeek: Int,
    todayWeek: Int = currentWeek,
    weekRange: IntRange,
    onWeekChange: (Int) -> Unit,
    todayDayOfWeek: Int,
    settings: AppSettings,
    isDark: Boolean,
    paletteIndex: Map<String, Int>,
    overviewSummary: OverviewSummary,
    nextClass: NextClass?,
    selectedCourse: Course?,
    onSelectCourse: (Course?) -> Unit,
    onRefresh: () -> Unit,
    onAddEvent: () -> Unit,
    onOpenWorks: (Int) -> Unit = {},
    renderDetail: @Composable (Course) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens(isDark)
    var weekPickerOpen by remember { mutableStateOf(false) }
    val dates = weekDates(data, currentWeek, TERM_START_DATE)
    val monthText = dates.firstOrNull()?.let { DateUtils.monthOf(it) }
        ?.let { "${it.toIntOrNull() ?: it}月" } ?: ""
    val dayNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

    Row(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = t.pagePad, end = t.pagePad, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(t.cardGap)
    ) {
        // ── 左：课表卡 ──
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .wideCard(t)
        ) {
            // 头部
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TT_HEADER_HEIGHT)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = monthText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = t.textPrimary
                )
                Spacer(Modifier.width(10.dp))
                WideChip(
                    text = "第 $currentWeek / ${weekRange.last} 周 ${if (weekPickerOpen) "▴" else "▾"}",
                    primary = weekPickerOpen,
                    onClick = { weekPickerOpen = !weekPickerOpen }
                )
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    WideChip("‹", onClick = { if (currentWeek > weekRange.first) onWeekChange(currentWeek - 1) }, enabled = currentWeek > weekRange.first)
                    WideChip("›", onClick = { if (currentWeek < weekRange.last) onWeekChange(currentWeek + 1) }, enabled = currentWeek < weekRange.last)
                }
                if (currentWeek != todayWeek && todayWeek in weekRange) {
                    Spacer(Modifier.width(6.dp))
                    WideChip(
                        text = "回本周",
                        onClick = {
                            onWeekChange(todayWeek)
                            weekPickerOpen = false
                        }
                    )
                }
                Spacer(Modifier.weight(1f))
                WideChip("↻", onClick = onRefresh)
                Spacer(Modifier.width(6.dp))
                WideChip("+ 日程", onClick = onAddEvent, primary = true)
            }
            if (weekPickerOpen) {
                WideHairline()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (w in weekRange) {
                        val label = if (w == todayWeek) "第${w}周·今" else "第${w}周"
                        WideChip(
                            text = label,
                            primary = w == currentWeek,
                            height = 26.dp,
                            onClick = {
                                onWeekChange(w)
                                weekPickerOpen = false
                            }
                        )
                    }
                }
            }
            WideHairline()

            // 星期行 + 网格（超宽屏下居中，避免右侧留白）
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.TopCenter
            ) {
                val dayW: Dp = ((maxWidth - TIME_COL_WIDTH) / 7).coerceAtMost(108.dp)
                val totalW = TIME_COL_WIDTH + dayW * 7
                Column(modifier = Modifier.width(totalW)) {
                    // 星期表头
                    Row(modifier = Modifier.height(DAY_HEADER_HEIGHT)) {
                        Box(modifier = Modifier.width(TIME_COL_WIDTH).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            Text("节次", fontSize = 10.sp, color = t.textMuted)
                        }
                        Box(modifier = Modifier.width(dayW * 7).fillMaxHeight()) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                for (d in 0 until 7) {
                                    val dow = d + 1
                                    val isToday = dow == todayDayOfWeek
                                    val date = dates.getOrNull(d).orEmpty()
                                    val md = date.split("-").let { p ->
                                        if (p.size >= 3) "${p[1].toIntOrNull() ?: p[1]}/${p[2].toIntOrNull() ?: p[2]}" else ""
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(dayW)
                                            .fillMaxHeight()
                                            .drawBehind {
                                                if (d < 6) drawLine(t.gridLine, Offset(size.width, 0f), Offset(size.width, size.height), 1f)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.fillMaxHeight()
                                        ) {
                                            Text(
                                                text = dayNames[d],
                                                fontSize = 11.sp,
                                                lineHeight = 13.sp,
                                                fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (isToday) t.accentText else t.textSecondary
                                            )
                                            if (md.isNotEmpty()) {
                                                Box(
                                                    modifier = Modifier
                                                        .height(16.dp)
                                                        .clip(RoundedCornerShape(99.dp))
                                                        .background(if (isToday) t.accent else Color.Transparent)
                                                        .padding(horizontal = 6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = md,
                                                        fontSize = 10.5.sp,
                                                        lineHeight = 12.sp,
                                                        color = if (isToday) t.onAccent else t.textMuted
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    WideHairline()

                    // 课表主体（可滚动）
                    val vScroll = rememberScrollState()
                    Box(modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(vScroll)) {
                        WideScheduleGridBody(
                            data = data,
                            weekNumber = currentWeek,
                            todayDayOfWeek = todayDayOfWeek,
                            termStartDate = TERM_START_DATE,
                            settings = settings,
                            isDark = isDark,
                            paletteIndex = paletteIndex,
                            dayW = dayW,
                            selectedCourse = selectedCourse,
                            onCourseClick = onSelectCourse
                        )
                    }
                }
            }
        }

        // ── 右：概览 / 原地详情 ──
        Box(
            modifier = Modifier
                .width(356.dp)
                .fillMaxHeight()
                .wideCard(t)
        ) {
            val detail = selectedCourse
            if (detail != null) {
                renderDetail(detail)
            } else {
                WideScheduleOverview(
                    summary = overviewSummary,
                    nextClass = nextClass,
                    currentWeek = currentWeek,
                    totalWeeks = weekRange.last,
                    todayDayOfWeek = todayDayOfWeek,
                    onOpenWorks = onOpenWorks
                )
            }
        }
    }
}

private fun weekDates(data: ScheduleData, weekNumber: Int, termStartDate: String): List<String> {
    val tw = data.termWeekOf(weekNumber)
    return if (tw != null) {
        DateUtils.weekDates(tw.startDate, 1)
    } else {
        DateUtils.weekDates(termStartDate, weekNumber)
    }
}

@Composable
private fun WideScheduleGridBody(
    data: ScheduleData,
    weekNumber: Int,
    todayDayOfWeek: Int,
    termStartDate: String,
    settings: AppSettings,
    isDark: Boolean,
    paletteIndex: Map<String, Int>,
    dayW: Dp,
    selectedCourse: Course?,
    onCourseClick: (Course) -> Unit
) {
    val t = rememberWideTokens(isDark)
    val style = settings.uiStyle
    val periods = PeriodTimes.ALL
    val totalHeight = SLOT_HEIGHT * periods.size
    val courses = data.coursesInWeek(weekNumber)

    Row(modifier = Modifier.height(totalHeight)) {
        // 节次列
        Column(modifier = Modifier.width(TIME_COL_WIDTH).height(totalHeight)) {
            periods.forEach { time ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SLOT_HEIGHT)
                        .drawBehind {
                            drawLine(t.gridLine, Offset(0f, size.height), Offset(size.width, size.height), 1f)
                            drawLine(t.gridLine, Offset(size.width, 0f), Offset(size.width, size.height), 1f)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(time.period.toString(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = t.textSecondary)
                        Text(time.startTime, fontSize = 9.5.sp, lineHeight = 11.sp, color = t.textMuted)
                        Text(time.endTime, fontSize = 9.5.sp, lineHeight = 11.sp, color = t.textMuted)
                    }
                }
            }
        }
        // 7 天
        Box(modifier = Modifier.width(dayW * 7).height(totalHeight)) {
            Column(modifier = Modifier.fillMaxSize()) {
                periods.forEach {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(SLOT_HEIGHT)
                            .drawBehind {
                                drawLine(t.gridLine, Offset(0f, size.height), Offset(size.width, size.height), 1f)
                            }
                    )
                }
            }
            // 今天列浅底
            if (todayDayOfWeek in 1..7) {
                Box(
                    modifier = Modifier
                        .offset(x = dayW * (todayDayOfWeek - 1))
                        .width(dayW)
                        .fillMaxHeight()
                        .background(if (t.isDark) t.accent.copy(alpha = 0.04f) else t.accent.copy(alpha = 0.05f))
                )
            }
            // 竖线
            Box(
                modifier = Modifier.fillMaxSize().drawBehind {
                    val step = dayW.toPx()
                    for (i in 1..6) drawLine(t.gridLine, Offset(step * i, 0f), Offset(step * i, size.height), 1f)
                }
            )
            // 课块
            courses.filter { it.isInWeek(weekNumber) && it.isArranged }.forEach { course ->
                val day = course.dayOfWeek
                if (day in 1..7) {
                    val span = (course.endSection - course.beginSection + 1).coerceAtLeast(1)
                    val active = selectedCourse != null && selectedCourse.name == course.name &&
                        selectedCourse.dayOfWeek == course.dayOfWeek &&
                        selectedCourse.beginSection == course.beginSection
                    WideCourseBlock(
                        course = course,
                        inWeek = true,
                        isActive = active,
                        colorIndex = (paletteIndex[course.name] ?: 0) % 6,
                        style = style,
                        isDark = isDark,
                        onClick = { onCourseClick(course) },
                        modifier = Modifier
                            .offset(x = dayW * (day - 1) + 3.dp, y = SLOT_HEIGHT * (course.beginSection - 1) + 2.dp)
                            .width(dayW - 6.dp)
                            .height(SLOT_HEIGHT * span - 4.dp)
                    )
                }
            }
        }
    }
}

private val WIDE_HUES = listOf(214, 172, 34, 262, 344, 234)

/** v3 六色课程块。 */
@Composable
internal fun WideCourseBlock(
    course: Course,
    inWeek: Boolean,
    isActive: Boolean,
    colorIndex: Int,
    style: Int,
    isDark: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens(isDark)
    val h = WIDE_HUES[colorIndex.coerceIn(0, 5)].toFloat()
    val bg: Color
    val fg: Color
    if (!inWeek) {
        bg = t.pill
        fg = t.textMuted
    } else {
        // 宽屏统一按轻透磨砂色板渲染
        val l = when (colorIndex.coerceIn(0, 5)) {
            0 -> 0.88f; 1 -> 0.87f; 2 -> 0.88f; 3 -> 0.90f; 4 -> 0.90f; else -> 0.90f
        }
        if (isDark) {
            bg = Color.hsl(h, 0.25f, 0.26f)
            fg = Color.hsl(h, 0.60f, 0.92f)
        } else {
            bg = Color.hsl(h, when (colorIndex.coerceIn(0, 5)) {
                0 -> 0.72f; 1 -> 0.60f; 2 -> 0.78f; 3 -> 0.64f; 4 -> 0.68f; else -> 0.66f
            }, l)
            fg = Color.hsl(
                h,
                when (colorIndex.coerceIn(0, 5)) {
                    0 -> 0.52f; 1 -> 0.54f; 2 -> 0.58f; 3 -> 0.48f; 4 -> 0.50f; else -> 0.48f
                },
                when (colorIndex.coerceIn(0, 5)) {
                    0 -> 0.24f; 1 -> 0.22f; 2 -> 0.24f; 3 -> 0.26f; 4 -> 0.26f; else -> 0.26f
                }
            )
        }
    }
    val shape = RoundedCornerShape(t.courseRadius)
    val borderColor = when {
        isActive -> t.accent
        !inWeek -> t.textMuted.copy(alpha = 0.6f)
        isDark -> Color.hsl(h, 0.50f, 0.80f).copy(alpha = 0.16f)
        else -> Color.hsl(h, 0.48f, 0.32f).copy(alpha = 0.14f)
    }
    Box(
        modifier = modifier
            .alpha(if (inWeek) 1f else 0.78f)
            .clip(shape)
            .background(bg)
            .then(
                if (!inWeek) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            color = borderColor,
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                            ),
                            cornerRadius = CornerRadius(t.courseRadius.toPx(), t.courseRadius.toPx())
                        )
                    }
                } else if (isActive) {
                    Modifier.border(2.dp, t.accent, shape)
                } else {
                    Modifier.border(1.dp, borderColor, shape)
                }
            )
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        contentAlignment = Alignment.TopStart
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = course.name,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 14.sp,
                color = fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (course.room.isNotBlank()) {
                Text(
                    text = course.room,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    color = fg.copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WideScheduleOverview(
    summary: OverviewSummary,
    nextClass: NextClass?,
    currentWeek: Int,
    totalWeeks: Int,
    todayDayOfWeek: Int,
    onOpenWorks: (Int) -> Unit = {}
) {
    val t = rememberWideTokens()
    val dayName = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
        .getOrElse(todayDayOfWeek - 1) { "周一" }
    val now = System.currentTimeMillis()
    val dayMs = 24L * 60 * 60 * 1000

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        // 标题行
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text("本周概览", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = t.textPrimary)
            Spacer(Modifier.weight(1f))
            Text("$dayName · 第 $currentWeek/$totalWeeks 周", fontSize = 11.5.sp, color = t.textMuted)
        }
        Spacer(Modifier.height(8.dp))

        // Hero
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (nextClass?.isRunning == true) "正在上课" else "下一节课",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = t.textMuted
            )
            Spacer(Modifier.weight(1f))
            val chipText = listOfNotNull(
                nextClass?.sectionText?.takeIf { it.isNotBlank() },
                nextClass?.startTime?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (chipText.isNotBlank()) WideTagChip(chipText)
        }
        if (nextClass == null) {
            Spacer(Modifier.height(8.dp))
            Text("今天没有课了", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = t.accentText)
            Spacer(Modifier.height(6.dp))
        } else {
            Text(
                text = if (nextClass.isRunning) countdownText(0L) else countdownText(nextClass.startsInMillis),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                lineHeight = 35.sp,
                color = t.accentText,
                modifier = Modifier.padding(top = 2.dp, bottom = 0.dp)
            )
            Text(
                text = nextClass.courseName,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = t.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = listOfNotNull(
                nextClass.room.takeIf { it.isNotBlank() },
                nextClass.teacher.takeIf { it.isNotBlank() },
                if (nextClass.startTime.isNotBlank() && nextClass.endTime.isNotBlank()) {
                    "${nextClass.startTime}–${nextClass.endTime}"
                } else null
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(meta, fontSize = 11.5.sp, color = t.textMuted, modifier = Modifier.padding(top = 1.dp))
            }
            val frac = if (nextClass.isRunning) classProgress(nextClass) else 0f
            WideProgress(frac, modifier = Modifier.padding(top = 7.dp))
        }
        Spacer(Modifier.height(8.dp))
        WideHairline()

        // KPI
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                Text("超星待交作业", fontSize = 11.5.sp, color = t.textMuted)
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 2.dp, bottom = 0.dp)) {
                    Text(summary.pendingCountText, fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp, color = t.textPrimary)
                    if (summary.hasReport) {
                        Spacer(Modifier.width(2.dp))
                        Text("项", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = t.textMuted)
                    }
                }
                val work = summary.nearestWork
                val urgent = work?.dueAt != null && work.dueAt - now < dayMs
                val caption = when {
                    !summary.hasReport -> "超星未同步"
                    work == null -> "暂无待交作业"
                    else -> dueText(work.dueAt, now)
                }
                Text(
                    text = caption,
                    fontSize = 11.sp,
                    fontWeight = if (urgent) FontWeight.Medium else FontWeight.Normal,
                    color = if (urgent) Color(0xFFDC2626) else t.textMuted
                )
            }
            Box(modifier = Modifier.width(1.dp).height(56.dp).background(t.divider))
            Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                Text("最近考试", fontSize = 11.5.sp, color = t.textMuted)
                val exam = summary.nearestExam
                val days = exam?.let { ((it.startAt - now) / dayMs).toInt() }
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 2.dp, bottom = 0.dp)) {
                    Text(
                        text = when {
                            exam == null -> "0"
                            days != null && days <= 0 -> "今天"
                            else -> "${days ?: 0}"
                        },
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 28.sp,
                        color = t.textPrimary
                    )
                    if (exam != null && days != null && days > 0) {
                        Spacer(Modifier.width(2.dp))
                        Text("天后", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = t.textMuted)
                    }
                }
                Text(
                    text = exam?.let { "${it.courseName} · ${dateShort(it.startAt)}" } ?: "暂无考试",
                    fontSize = 11.sp,
                    color = t.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        WideHairline()

        // 下区（可滚动）
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                "即将截止",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = t.textMuted,
                letterSpacing = 0.3.sp,
                modifier = Modifier.padding(bottom = 1.dp)
            )
            if (summary.upcomingWorks.isEmpty()) {
                Text("暂无待交作业", fontSize = 12.sp, color = t.textMuted, modifier = Modifier.padding(vertical = 4.dp))
            } else {
                summary.upcomingWorks.forEach { w ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = w.title,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = t.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (w.courseName.isNotBlank()) {
                                Text(w.courseName, fontSize = 11.5.sp, color = t.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        val text = dueText(w.dueAt, now)
                        val urgent = w.dueAt != null && w.dueAt - now < dayMs
                        if (urgent) WideTagChip(text, kind = WideTagKind.Urgent)
                        else Text(text, fontSize = 11.5.sp, color = t.textMuted)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenWorks(1) }
                    .padding(bottom = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "近期考试",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textMuted,
                    letterSpacing = 0.3.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "全部",
                    fontSize = 11.sp,
                    color = t.accentText
                )
            }
            if (summary.allExams.isEmpty()) {
                Text("暂无考试安排", fontSize = 12.sp, color = t.textMuted, modifier = Modifier.padding(vertical = 4.dp))
            } else {
                summary.allExams.forEach { e ->
                    val finished = e.isFinished(now)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = e.courseName,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (finished) t.textMuted else t.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val dateText = if (e.startAt > 0L) dateShort(e.startAt) else null
                            val sub = listOfNotNull(
                                dateText,
                                e.examType.takeIf { it.isNotBlank() },
                                e.room.takeIf { it.isNotBlank() }?.let { r ->
                                    if (e.seatNo.isNotBlank()) "$r · ${e.seatNo}座" else r
                                }
                            ).joinToString(" · ")
                            if (sub.isNotBlank()) {
                                Text(sub, fontSize = 11.5.sp, color = t.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (finished) "已结束" else daysLeftText(e.startAt, now),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (finished) t.textMuted else t.textPrimary
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        // 底部状态条
        WideHairline(modifier = Modifier.padding(top = 6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("本周 ${summary.weekCourseCount} 节", fontSize = 11.sp, color = t.textMuted)
            Spacer(Modifier.weight(1f))
            Text(
                if (summary.syncAt > 0L) "同步于 ${clockText(summary.syncAt)}" else "超星未同步",
                fontSize = 11.sp,
                color = t.textMuted
            )
        }
    }
}

private fun classProgress(next: NextClass): Float {
    if (!next.isRunning) return 0f
    val start = parseHourMinute(next.startTime) ?: return 0f
    val end = parseHourMinute(next.endTime) ?: return 0f
    if (end <= start) return 0f
    val cal = Calendar.getInstance()
    val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    return ((nowMin - start).toFloat() / (end - start)).coerceIn(0f, 1f)
}

private fun dateShort(epochMillis: Long): String {
    val cal = Calendar.getInstance()
    cal.timeInMillis = epochMillis
    return "${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.DAY_OF_MONTH)}"
}

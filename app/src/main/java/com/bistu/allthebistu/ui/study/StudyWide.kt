package com.bistu.allthebistu.ui.study

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.Course
import com.bistu.allthebistu.data.ExamArrangement
import com.bistu.allthebistu.data.StudyReport
import com.bistu.allthebistu.data.chaoxing.ChaoxingWork
import com.bistu.allthebistu.data.chaoxing.SyncReport
import com.bistu.allthebistu.data.event.UserEvent
import com.bistu.allthebistu.ui.ai.AiPlanEntryCard
import com.bistu.allthebistu.ui.schedule.daysLeftText
import com.bistu.allthebistu.ui.schedule.dueText
import com.bistu.allthebistu.ui.theme.cardPadding
import com.bistu.allthebistu.ui.theme.pageBackgroundColor
import com.bistu.allthebistu.ui.theme.styleCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 学习页的宽屏版本（窗口宽度 >= 840dp）。
 *
 * 为什么单独一个文件、而不是把 [StudyScreen] 改出一堆 if：
 * 手机版是一根竖着滚的长棍，宽屏是「左待办 60% / 右时间线 40%」两块并排，
 * 两者的层次关系不一样。塞在一个函数里会变成十几处 `if (wide)`，
 * 以后加东西容易漏改一边。这里共用 [AgendaSlot] 与时间线行，
 * 数据来源完全一致，只是排法不同。
 *
 * 手机档根本不会调到这里（见 StudyScreen 开头的分支），所以不存在回归风险。
 */
@Composable
internal fun StudyWideScreen(
    week: Int,
    totalWeeks: Int,
    agenda: List<AgendaSlot>,
    todayCourses: List<Course>,
    nowMinutes: Int,
    paletteIndex: Map<String, Int>,
    report: StudyReport?,
    chaoxing: SyncReport?,
    exams: List<ExamArrangement>,
    colorScheme: Int,
    isDark: Boolean,
    onOpenAiPlan: () -> Unit = {},
    onOpenWorks: () -> Unit = {},
    onOpenExams: () -> Unit = {},
    onOpenNotices: () -> Unit = {},
    onSync: () -> Unit = {},
    onEventClick: (UserEvent) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val padding = com.bistu.allthebistu.ui.theme.LocalUiMetrics.current.pagePadding

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBackgroundColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = padding, end = padding, top = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "学习",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "第 $week / $totalWeeks 周",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            StudyKpiBar(
                report = report,
                unread = chaoxing?.unreadNotices,
                onOpenNotices = onOpenNotices,
                onSync = onSync
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(Modifier.fillMaxSize()) {
            TodoCard(
                works = chaoxing?.pendingWorks.orEmpty(),
                exams = exams,
                hasReport = chaoxing != null,
                onOpenWorks = onOpenWorks,
                onOpenExams = onOpenExams,
                modifier = Modifier.weight(1.45f).fillMaxHeight()
            )

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f).fillMaxHeight()) {
                TodayTimelineCard(
                    agenda = agenda,
                    todayCourses = todayCourses,
                    nowMinutes = nowMinutes,
                    paletteIndex = paletteIndex,
                    colorScheme = colorScheme,
                    isDark = isDark,
                    onEventClick = onEventClick,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                AiPlanEntryCard(onClick = onOpenAiPlan)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/** 顶部右侧那条「已修学分 / 未读通知 / 同步」的横向信息条 */
@Composable
private fun StudyKpiBar(
    report: StudyReport?,
    unread: Int?,
    onOpenNotices: () -> Unit,
    onSync: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface.copy(alpha = 0.72f))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KpiItem(
            label = "已修学分",
            // 拿不到学业报告时不要写 0：那是「不知道」，不是「零学分」
            value = if (report == null) "—" else "${trimNumber(report.creditsEarned)}/${trimNumber(report.creditsRequired)}"
        )
        KpiDivider()
        KpiItem(
            label = "未读通知",
            value = unread?.toString() ?: "—",
            modifier = Modifier.clickable(onClick = onOpenNotices)
        )
        KpiDivider()
        Text(
            text = "↻ 同步",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onSync)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun KpiItem(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun KpiDivider() {
    Box(
        Modifier
            .width(1.dp)
            .height(14.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    )
}

/** 118.5 这种，小数点后是 0 就不显示 */
private fun trimNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)

/**
 * 左栏「待办任务」。
 *
 * 只读两种来源：超星的待交作业（[SyncReport.pendingWorks]）和教务/超星的考试。
 * 没同步过超星时（[hasReport] = false）不显示 0 门作业，而是提示去同步。
 */
@Composable
private fun TodoCard(
    works: List<ChaoxingWork>,
    exams: List<ExamArrangement>,
    hasReport: Boolean,
    onOpenWorks: () -> Unit,
    onOpenExams: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    // 0 = 全部, 1 = 只要作业, 2 = 只要考试
    var filter by remember { mutableIntStateOf(0) }
    val now = remember { System.currentTimeMillis() }
    val upcomingExams = remember(exams) { exams.filter { it.hasTime && it.startAt > System.currentTimeMillis() }.sortedBy { it.startAt } }

    Column(
        modifier = modifier
            .styleCard()
            .cardPadding()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "待办任务",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackground
            )
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterPill("全部 ${works.size + upcomingExams.size}", filter == 0) { filter = 0 }
                FilterPill("超星作业 ${works.size}", filter == 1) { filter = 1 }
                FilterPill("考试安排 ${upcomingExams.size}", filter == 2) { filter = 2 }
            }
        }

        Spacer(Modifier.height(12.dp))

        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
            if (filter != 2) {
                if (!hasReport) {
                    EmptyHint("还没同步超星学习通", "点右上角「↻ 同步」，作业和通知才会出现在这里")
                } else if (works.isEmpty()) {
                    EmptyHint("没有待交作业", "同步于最近一次打开学习页时")
                } else {
                    val urgent = works.filter { (it.dueAt ?: Long.MAX_VALUE) - now < DAY_MILLIS }
                    val later = works.filter { (it.dueAt ?: Long.MAX_VALUE) - now >= DAY_MILLIS }
                    if (urgent.isNotEmpty()) {
                        GroupTitle("今天 / 紧急")
                        urgent.forEach { WorkRow(it, now) }
                    }
                    if (later.isNotEmpty()) {
                        GroupTitle("本周内")
                        later.forEach { WorkRow(it, now) }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "查看全部作业 ›",
                        fontSize = 11.5.sp,
                        color = colors.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenWorks)
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    )
                }
            }

            if (filter != 1) {
                GroupTitle("教务与超星考试")
                if (upcomingExams.isEmpty()) {
                    EmptyHint("近期没有排定的考试", "教务发布考场后会出现在这里")
                } else {
                    upcomingExams.take(6).forEach { ExamRow(it, now) }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "查看全部考试 ›",
                        fontSize = 11.5.sp,
                        color = colors.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenExams)
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FilterPill(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = text,
        fontSize = 11.5.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.primary else colors.surfaceVariant.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

@Composable
private fun GroupTitle(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

private const val DAY_MILLIS = 24L * 60 * 60 * 1000

/** 一条待交作业：左侧色条 + 标题/课程 + 右侧剩余时间与「未交」 */
@Composable
private fun WorkRow(work: ChaoxingWork, now: Long) {
    val colors = MaterialTheme.colorScheme
    val urgent = (work.dueAt ?: Long.MAX_VALUE) - now < DAY_MILLIS
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (urgent) colors.error else colors.primary)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = work.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = work.courseName,
                fontSize = 11.sp,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = dueText(work.dueAt, now),
            fontSize = 11.5.sp,
            fontWeight = if (urgent) FontWeight.Medium else FontWeight.Normal,
            color = if (urgent) colors.error else colors.onSurfaceVariant
        )
        Spacer(Modifier.width(8.dp))
        TagPill("未交", colors.primary)
    }
}

/** 一条考试：课程名 + 类型 / 时间地点 / 剩余天数 + 来源 */
@Composable
private fun ExamRow(exam: ExamArrangement, now: Long) {
    val colors = MaterialTheme.colorScheme
    val whenText = remember(exam.startAt) { examDateText(exam.startAt) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.primary)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = if (exam.examType.isBlank()) exam.courseName else "${exam.courseName}（${exam.examType}）",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(
                    whenText,
                    exam.room.takeIf { it.isNotBlank() },
                    exam.seatNo.takeIf { it.isNotBlank() }?.let { "$it 座" }
                ).joinToString(" · "),
                fontSize = 11.sp,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = daysLeftText(exam.startAt, now),
            fontSize = 11.5.sp,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.width(8.dp))
        TagPill(if (exam.examType.isBlank()) "考试" else exam.examType.take(2), colors.primary)
    }
}

@Composable
private fun TagPill(text: String, color: Color) {
    Text(
        text = text,
        fontSize = 10.sp,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun EmptyHint(title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = body,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/** 右栏「今日时间线」：和手机版共用同一批行 */
@Composable
private fun TodayTimelineCard(
    agenda: List<AgendaSlot>,
    todayCourses: List<Course>,
    nowMinutes: Int,
    paletteIndex: Map<String, Int>,
    colorScheme: Int,
    isDark: Boolean,
    onEventClick: (UserEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .styleCard()
            .cardPadding()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "今日时间线",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "${agenda.size} 项安排",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))

        if (agenda.isEmpty()) {
            EmptyHint("今天没有课", "可以在课表页「+ 日程」里安排点自己的事")
        } else {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
                agenda.forEachIndexed { index, slot ->
                    val isLast = index == agenda.lastIndex
                    when (slot) {
                        is AgendaSlot.CourseSlot -> TimelineRow(
                            course = slot.course,
                            state = stateOf(slot.course, todayCourses, nowMinutes),
                            colorHex = slot.course.colorHex,
                            paletteIndex = paletteIndex[slot.course.name],
                            colorScheme = colorScheme,
                            isDark = isDark,
                            isLast = isLast,
                            nowMinutes = nowMinutes
                        )

                        is AgendaSlot.EventSlot -> EventTimelineRow(
                            event = slot.event,
                            isLast = isLast,
                            onClick = { onEventClick(slot.event) }
                        )
                    }
                }
            }
        }
    }
}

private fun examDateText(epochMillis: Long): String =
    if (epochMillis <= 0L) "" else SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(Date(epochMillis))

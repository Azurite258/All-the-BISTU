package com.bistu.allthebistu.ui.study

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.Course
import com.bistu.allthebistu.data.ExamArrangement
import com.bistu.allthebistu.data.StudyReport
import com.bistu.allthebistu.data.ai.AiClient
import com.bistu.allthebistu.data.ai.AiConfig
import com.bistu.allthebistu.data.ai.AiResult
import com.bistu.allthebistu.data.ai.PlanDraft
import com.bistu.allthebistu.data.ai.StudyPlanner
import com.bistu.allthebistu.ui.wide.WideProgress
import kotlinx.coroutines.launch
import com.bistu.allthebistu.data.chaoxing.ChaoxingWork
import com.bistu.allthebistu.data.chaoxing.SyncReport
import com.bistu.allthebistu.data.event.EventTag
import com.bistu.allthebistu.data.event.Repeat
import com.bistu.allthebistu.data.event.UserEvent
import com.bistu.allthebistu.ui.schedule.daysLeftText
import com.bistu.allthebistu.ui.schedule.dueText
import com.bistu.allthebistu.ui.schedule.sectionLabel
import com.bistu.allthebistu.ui.wide.appleGlass
import com.bistu.allthebistu.ui.wide.rememberWideTokens
import com.bistu.allthebistu.ui.wide.wideCard
import com.bistu.allthebistu.ui.wide.WideChip
import com.bistu.allthebistu.ui.wide.WideFilterPill
import com.bistu.allthebistu.ui.wide.WideHairline
import com.bistu.allthebistu.ui.wide.WideTagChip
import com.bistu.allthebistu.ui.wide.WideTagKind
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DAY_MILLIS = 24L * 60 * 60 * 1000

/**
 * 宽屏（≥840dp）学习页，版式按 v3 设计稿：
 * 顶栏 + 行内 KPI 胶囊；左侧待办任务大卡；右侧今日时间线 + AI 计划建议同一张卡。
 * 手机档不会进入这里。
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
    onAddEvent: () -> Unit = {},
    chaoxingLoggedIn: Boolean = false,
    onOpenChaoxing: () -> Unit = {},
    onReloginChaoxing: () -> Unit = {},
    onOpenAiSettings: () -> Unit = {},
    aiConfig: AiConfig = AiConfig(),
    onSavePlan: (List<PlanDraft>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val context = LocalContext.current
    var showReport by remember { mutableStateOf(false) }
    val unread = chaoxing?.unreadNotices
    val creditsText = report?.let {
        "${trimNumber(it.creditsEarned)}/${trimNumber(it.creditsRequired)}"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 24.dp)
            .padding(top = 14.dp, bottom = 16.dp)
    ) {
        // ── iPadOS 顶栏：大标题 + 周次 + 悬浮 Liquid Glass KPI 胶囊 ──
        Row(
            modifier = Modifier.fillMaxWidth().height(50.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "学习",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = t.textPrimary
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "第 $week / $totalWeeks 周",
                fontSize = 13.5.sp,
                color = t.textMuted,
                modifier = Modifier.align(Alignment.Bottom).padding(bottom = 6.dp)
            )
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .height(42.dp)
                    .appleGlass(t = t, shape = RoundedCornerShape(999.dp), elevated = false)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("已修", fontSize = 12.5.sp, color = t.textMuted)
                Text(
                    creditsText ?: "—",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textPrimary
                )
                if (creditsText != null) Text("学分", fontSize = 12.5.sp, color = t.textMuted)
                Box(Modifier.width(0.5.dp).height(14.dp).background(t.divider))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onOpenNotices() }
                ) {
                    Text("未读通知", fontSize = 12.5.sp, color = t.textMuted)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        unread?.toString() ?: "—",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = t.textPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(t.accentSoft)
                        .clickable { showReport = true }
                        .padding(horizontal = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("学业报告 ›", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = t.accentText)
                }
                WideChip(
                    text = if (chaoxingLoggedIn) "超星重登" else "超星登录",
                    onClick = if (chaoxingLoggedIn) onReloginChaoxing else onOpenChaoxing,
                    height = 28.dp
                )
                WideChip(text = "↻ 同步", onClick = onSync, height = 28.dp)
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(t.cardGap)
        ) {
            StudyTodoCard(
                works = chaoxing?.pendingWorks.orEmpty(),
                exams = exams,
                hasReport = chaoxing != null,
                syncAt = chaoxing?.finishedAt ?: 0L,
                onOpenWorks = onOpenWorks,
                onOpenExams = onOpenExams,
                modifier = Modifier.weight(1.45f).fillMaxHeight()
            )

            StudyRightCard(
                agenda = agenda,
                todayCourses = todayCourses,
                nowMinutes = nowMinutes,
                onEventClick = onEventClick,
                onAddEvent = onAddEvent,
                onOpenAiPlan = onOpenAiPlan,
                todoItems = buildList {
                    chaoxing?.pendingWorks.orEmpty().take(5).forEach { add(it.title) }
                    exams.filter { it.hasTime && it.startAt > System.currentTimeMillis() }
                        .take(3).forEach { add(it.courseName) }
                },
                aiConfig = aiConfig,
                onOpenAiSettings = onOpenAiSettings,
                onSavePlan = onSavePlan,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }

    if (showReport) {
        val rpt = report
        AlertDialog(
            onDismissRequest = { showReport = false },
            title = { Text("学业报告") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (rpt == null) {
                        Text("学业报告还没同步，点顶部「↻ 同步」拉取一次。", fontSize = 13.sp)
                    } else {
                        Text(
                            "已修 ${trimNumber(rpt.creditsEarned)} / ${trimNumber(rpt.creditsRequired)} 学分",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        WideProgress(fraction = rpt.earnedProgress)
                        Text(
                            "已选 ${trimNumber(rpt.creditsSelection)} 学分" +
                                if (rpt.fetchedAt > 0L) " · 更新于 " +
                                    SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(Date(rpt.fetchedAt))
                                else "",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (rpt.categories.isNotEmpty()) {
                            WideHairline()
                            rpt.categories.forEach { c ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(c.name, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    Text(
                                        "${trimNumber(c.earned)} / ${trimNumber(c.required)}",
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showReport = false }) { Text("知道了") } }
        )
    }
}

@Composable
private fun StudyTodoCard(
    works: List<ChaoxingWork>,
    exams: List<ExamArrangement>,
    hasReport: Boolean,
    syncAt: Long,
    onOpenWorks: () -> Unit,
    onOpenExams: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    var filter by remember { mutableIntStateOf(0) }
    val now = remember { System.currentTimeMillis() }
    val upcomingExams = remember(exams) {
        exams.filter { it.hasTime && it.startAt > System.currentTimeMillis() }.sortedBy { it.startAt }
    }
    val urgentWorks = works.filter { (it.dueAt ?: Long.MAX_VALUE) - now < DAY_MILLIS }
    val laterWorks = works.filter { !((it.dueAt ?: Long.MAX_VALUE) - now < DAY_MILLIS) }

    Column(
        modifier = modifier
            .wideCard(t)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("待办任务", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = t.textPrimary)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WideFilterPill("全部 ${works.size + upcomingExams.size}", filter == 0, onClick = { filter = 0 })
                WideFilterPill("超星作业 ${works.size}", filter == 1, onClick = { filter = 1 })
                WideFilterPill("考试安排 ${upcomingExams.size}", filter == 2, onClick = { filter = 2 })
            }
        }
        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            if (filter != 2) {
                if (!hasReport) {
                    EmptyHint("还没有超星报告", "去「同步」拉一次作业列表")
                } else if (works.isEmpty()) {
                    EmptyHint("没有待交作业", "超星上目前没有未提交的任务")
                } else {
                    if (urgentWorks.isNotEmpty()) {
                        GroupTitle("今天 / 紧急")
                        urgentWorks.forEach { WorkRow(it, now, onClick = onOpenWorks) }
                    }
                    if (laterWorks.isNotEmpty()) {
                        GroupTitle("本周内")
                        laterWorks.forEach { WorkRow(it, now, onClick = onOpenWorks) }
                    }
                }
            }
            if (filter != 1) {
                Spacer(Modifier.height(6.dp))
                GroupTitle("教务与超星考试")
                if (upcomingExams.isEmpty()) {
                    EmptyHint("暂无考试安排", "教务发布后会出现在这里")
                } else {
                    upcomingExams.take(8).forEach { ExamRow(it, now, onClick = onOpenExams) }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        WideHairline(Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(10.dp))
        val syncText = if (syncAt > 0) {
            "超星上次同步 ${clockText(syncAt)}"
        } else {
            "超星尚未同步"
        }
        Text(
            "$syncText · 作业截止前 6 小时自动提醒（长按切换账号）",
            fontSize = 11.sp,
            color = t.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GroupTitle(text: String) {
    val t = rememberWideTokens()
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = t.textMuted,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
    )
}

@Composable
private fun WorkRow(work: ChaoxingWork, now: Long, onClick: () -> Unit) {
    val t = rememberWideTokens()
    val urgent = (work.dueAt ?: Long.MAX_VALUE) - now < DAY_MILLIS
    val bar = if (urgent) Color(0xFFDC2626) else Color(0xFF3B82F6)
    Column(modifier = Modifier.fillMaxWidth().clickable { onClick() }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.width(3.dp).height(32.dp).clip(RoundedCornerShape(2.dp)).background(bar))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    work.title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(work.courseName, fontSize = 11.5.sp, color = t.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    dueText(work.dueAt, now),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (urgent) Color(0xFFDC2626) else t.textSecondary
                )
                WideTagChip("未交", kind = if (urgent) WideTagKind.Urgent else WideTagKind.Normal)
            }
        }
        WideHairline()
    }
}

@Composable
private fun ExamRow(exam: ExamArrangement, now: Long, onClick: () -> Unit) {
    val t = rememberWideTokens()
    val sub = listOfNotNull(
        exam.examType.takeIf { it.isNotBlank() },
        exam.room.takeIf { it.isNotBlank() },
        exam.seatNo.takeIf { it.isNotBlank() }?.let { "$it 座" }
    ).joinToString(" · ")
    Column(modifier = Modifier.fillMaxWidth().clickable { onClick() }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.width(3.dp).height(32.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF6366F1)))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    exam.courseName,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (sub.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(sub, fontSize = 11.5.sp, color = t.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    daysLeftText(exam.startAt, now),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textPrimary
                )
                WideTagChip(exam.examType.take(2).ifBlank { "考试" })
            }
        }
        WideHairline()
    }
}

@Composable
private fun EmptyHint(title: String, body: String) {
    val t = rememberWideTokens()
    Column(Modifier.padding(vertical = 16.dp)) {
        Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = t.textPrimary)
        Spacer(Modifier.height(2.dp))
        Text(body, fontSize = 11.5.sp, color = t.textMuted)
    }
}

@Composable
private fun StudyRightCard(
    agenda: List<AgendaSlot>,
    todayCourses: List<Course>,
    nowMinutes: Int,
    onEventClick: (UserEvent) -> Unit,
    onAddEvent: () -> Unit,
    onOpenAiPlan: () -> Unit,
    todoItems: List<String>,
    aiConfig: AiConfig,
    onOpenAiSettings: () -> Unit,
    onSavePlan: (List<PlanDraft>) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var aiLoading by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf<String?>(null) }
    var aiDrafts by remember { mutableStateOf<List<PlanDraft>>(emptyList()) }
    var aiSelected by remember { mutableStateOf<Set<Int>>(emptySet()) }

    fun generateAi() {
        if (aiLoading) return
        if (!aiConfig.configured) {
            aiError = "未配置 API Key，去「我的 → AI 与接口」填写后再试"
            return
        }
        if (todoItems.isEmpty()) {
            aiError = "暂时没有待办作业或考试可以排计划"
            return
        }
        aiLoading = true
        aiError = null
        scope.launch {
            val now = System.currentTimeMillis()
            val quarter = 15 * 60_000L
            val startAt = (((now + 5 * 60_000L) + quarter - 1) / quarter) * quarter
            val result = AiClient.chat(
                config = aiConfig,
                system = StudyPlanner.shortSystemPrompt(),
                user = StudyPlanner.shortUserPrompt(todoItems.joinToString("、"), startAt, 60, ""),
                maxTokens = 900
            )
            when (result) {
                is AiResult.Err -> {
                    aiError = result.message
                    aiDrafts = emptyList()
                }
                is AiResult.Ok -> {
                    val parsed = StudyPlanner.parse(result.text, now).take(3)
                    if (parsed.isEmpty()) {
                        aiError = "AI 没有返回可用的计划条目，请重试"
                    } else {
                        aiDrafts = parsed
                        aiSelected = parsed.indices.toSet()
                    }
                }
            }
            aiLoading = false
        }
    }
    Column(
        modifier = modifier
            .wideCard(t)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("今日时间线", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = t.textPrimary)
            Spacer(Modifier.weight(1f))
            WideChip("+ 日程", onClick = onAddEvent)
        }
        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (agenda.isEmpty()) {
                EmptyHint("今天没有课", "也没有自定义日程，点右上角「+ 日程」加一条")
            } else {
                agenda.forEachIndexed { index, slot ->
                    when (slot) {
                        is AgendaSlot.CourseSlot -> {
                            val c = slot.course
                            val state = stateOf(c, todayCourses, nowMinutes)
                            WideTimelineRow(
                                time = c.beginTime,
                                title = c.name,
                                subtitle = listOfNotNull(
                                    c.room.takeIf { it.isNotBlank() },
                                    c.teacher.takeIf { it.isNotBlank() },
                                    "${c.beginTime}–${c.endTime}"
                                ).joinToString(" · "),
                                past = state == ClassState.DONE,
                                active = state == ClassState.RUNNING,
                                isLast = index == agenda.lastIndex,
                                onClick = null
                            )
                        }
                        is AgendaSlot.EventSlot -> {
                            val e = slot.event
                            val end = e.endMinutes
                            val past = end != null && nowMinutes > end
                            val active = e.startMinutes <= nowMinutes && !past
                            WideTimelineRow(
                                time = e.startClock,
                                title = e.title,
                                subtitle = buildString {
                                    append("${e.startClock} – ${e.endClock}")
                                    if (e.repeat != Repeat.NONE) append(" · ${Repeat.nameOf(e.repeat)}")
                                    if (e.tag != EventTag.CLASS) append(" · ${EventTag.nameOf(e.tag)}")
                                },
                                past = past,
                                active = active,
                                isLast = index == agenda.lastIndex,
                                onClick = { onEventClick(e) }
                            )
                        }
                    }
                }
            }
        }

        WideHairline(Modifier.padding(top = 4.dp, bottom = 12.dp))

        // ── AI 计划建议区：真实调用 AI 生成建议，可勾选后写入今日日程 ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("AI 计划建议", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = t.textPrimary)
            Spacer(Modifier.weight(1f))
            WideChip("配置", onClick = onOpenAiSettings, height = 24.dp)
        }
        Spacer(Modifier.height(6.dp))
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (aiDrafts.isEmpty()) {
                val hint = aiError ?: when {
                    !aiConfig.configured -> "配置 API Key 后可一键生成学习计划建议"
                    todoItems.isEmpty() -> "今天没有待办作业或考试"
                    else -> "点下方「生成建议」让 AI 安排今天的学习时段"
                }
                Text(
                    text = hint,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = if (aiError != null) MaterialTheme.colorScheme.error else t.textMuted,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                if (!aiConfig.configured) {
                    WideChip("去配置", onClick = onOpenAiSettings, height = 26.dp)
                }
            } else {
                aiDrafts.forEachIndexed { idx, draft ->
                    val checked = idx in aiSelected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                aiSelected = if (checked) aiSelected - idx else aiSelected + idx
                            }
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (checked) t.accent else Color.Transparent)
                                .border(1.5.dp, if (checked) t.accent else t.textMuted, RoundedCornerShape(5.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (checked) Text("✓", fontSize = 12.sp, color = t.onAccent)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                draft.title,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = t.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(Date(draft.startAt))} · ${draft.durationMinutes} 分钟",
                                fontSize = 11.sp,
                                color = t.textMuted
                            )
                        }
                    }
                }
                aiError?.let {
                    Text(it, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (aiDrafts.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (aiSelected.isEmpty()) t.pill else t.accent)
                        .clickable(enabled = aiSelected.isNotEmpty()) {
                            val picked = aiDrafts.filterIndexed { idx, _ -> idx in aiSelected }
                            onSavePlan(picked)
                            Toast.makeText(context, "已写入 ${picked.size} 项日程", Toast.LENGTH_SHORT).show()
                            aiDrafts = emptyList()
                            aiSelected = emptySet()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "写入已选 ${aiSelected.size} 项到日程",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (aiSelected.isEmpty()) t.textMuted else t.onAccent
                    )
                }
                WideChip(
                    text = if (aiLoading) "生成中…" else "重新生成",
                    onClick = { generateAi() },
                    height = 34.dp,
                    enabled = !aiLoading
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (aiLoading || !aiConfig.configured) t.pill else t.accent)
                        .clickable(enabled = !aiLoading) {
                            if (aiConfig.configured) generateAi() else onOpenAiSettings()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (aiLoading) "生成中…" else if (aiConfig.configured) "生成建议" else "去配置 AI",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (aiLoading || !aiConfig.configured) t.textMuted else t.onAccent
                    )
                }
                WideChip("打开 AI 计划", onClick = onOpenAiPlan, height = 34.dp)
            }
        }
    }
}

@Composable
private fun AiInfoRow(title: String, subtitle: String, t: com.bistu.allthebistu.ui.wide.WideTokens) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(t.accent)
        )
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = t.textPrimary)
            Text(subtitle, fontSize = 11.sp, color = t.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WideTimelineRow(
    time: String,
    title: String,
    subtitle: String,
    past: Boolean,
    active: Boolean,
    isLast: Boolean,
    onClick: (() -> Unit)?
) {
    val t = rememberWideTokens()
    val rowModifier = Modifier
        .fillMaxWidth()
        .alpha(if (past) 0.52f else 1f)
        .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    Row(
        modifier = rowModifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = time,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) t.accentText else t.textSecondary,
            textAlign = TextAlign.End,
            modifier = Modifier.width(42.dp).padding(top = 1.dp)
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier.width(14.dp).fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!isLast) {
                Box(
                    Modifier
                        .width(1.5.dp)
                        .fillMaxHeight()
                        .padding(top = 8.dp)
                        .background(t.divider)
                )
            }
            Box(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .size(if (active) 15.dp else 9.dp)
                    .clip(CircleShape)
                    .background(if (active) t.accentSoft else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (active) 9.dp else 7.dp)
                        .clip(CircleShape)
                        .background(if (active) t.accent else t.textMuted)
                        .border(if (active) 0.dp else 1.dp, t.cardSolid, CircleShape)
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f).padding(bottom = 2.dp)) {
            Text(
                title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = t.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(subtitle, fontSize = 11.5.sp, color = t.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun trimNumber(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else "%.1f".format(value)

private fun clockText(epochMillis: Long): String =
    if (epochMillis <= 0L) "" else SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(epochMillis))

private fun examDateText(epochMillis: Long): String =
    SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(Date(epochMillis))

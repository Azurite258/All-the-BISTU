package com.bistu.allthebistu.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.ui.theme.LocalUiMetrics
import com.bistu.allthebistu.ui.theme.cardBodyColor
import com.bistu.allthebistu.ui.theme.glassHairlineColor
import com.bistu.allthebistu.ui.theme.styleCard
import java.util.Calendar

/**
 * 课表右栏「本周概览」。
 *
 * 只在宽屏（≥840dp，见 [com.bistu.allthebistu.ui.adaptive.WindowWidthClass.Expanded]）出现。
 * 手机上整块不参与组合，所以这里的任何尺寸都不影响手机。
 *
 * 设计口径：右栏是「今天还剩什么」的快照，不是第二个课表。
 *  - Hero 只放下一节课（或「今天没课了」）；
 *  - KPI 两个：待交作业、最近考试；
 *  - 下面两个小列表各最多两条，点标题跳到对应清单。
 */
@Composable
fun ScheduleOverviewCard(
    summary: OverviewSummary,
    nextClass: NextClass?,
    onOpenWorks: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val metrics = LocalUiMetrics.current
    val shape = RoundedCornerShape(metrics.cardRadius)
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .styleCard(shape = shape, color = cardBodyColor())
    ) {
    // 720dp 高的横屏平板，卡片实际只有 460dp 左右；三条各两行会顶出卡片底边，
    // 最后一行被切一半看起来像 bug。矮屏只留一条，靠「全部」还能看到剩下的。
    val dense = maxHeight < 520.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = if (dense) 14.dp else 16.dp)
    ) {
        // ── Hero：下一节课 ──
        Text(
            text = if (nextClass?.isRunning == true) "正在上课" else "下一节课",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        if (nextClass == null) {
            Text(
                text = "今天没有课了",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = onSurface
            )
        } else {
            Text(
                text = if (nextClass.isRunning) "已开始" else countdownText(nextClass.startsInMillis),
                fontSize = if (dense) 26.sp else 30.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = nextClass.courseName,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    if (nextClass.room.isNotBlank()) append(nextClass.room)
                    if (nextClass.startTime.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(nextClass.startTime)
                        if (nextClass.endTime.isNotBlank()) append(" - ${nextClass.endTime}")
                    }
                },
                fontSize = 12.sp,
                color = onSurfaceVariant
            )
        }

        Spacer(Modifier.height(if (dense) 10.dp else 14.dp))
        PanelDivider()
        Spacer(Modifier.height(if (dense) 8.dp else 12.dp))

        // ── 两个 KPI ──
        Row(modifier = Modifier.fillMaxWidth()) {
            KpiBlock(
                label = "超星待交",
                value = summary.pendingCountText,
                unit = if (summary.hasReport) "项" else "",
                valueColor = if (summary.pendingCount > 0) MaterialTheme.colorScheme.primary else onSurface,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            KpiBlock(
                label = "最近考试",
                value = summary.nearestExam?.let { daysLeftText(it.startAt) } ?: "—",
                unit = "",
                valueColor = onSurface,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(if (dense) 8.dp else 12.dp))
        PanelDivider()
        Spacer(Modifier.height(if (dense) 8.dp else 12.dp))

        // ── 即将截止 ──
        SectionHeader(
            title = "即将截止",
            action = if (summary.hasReport) "全部 ${summary.pendingCount}" else null,
            onAction = { onOpenWorks(0) }
        )
        if (summary.upcomingWorks.isEmpty()) {
            EmptyLine(if (summary.hasReport) "没有待交作业" else "还没同步超星")
        } else {
            summary.upcomingWorks.take(if (dense) 1 else 2).forEach { w ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = w.title,
                            fontSize = 13.sp,
                            color = onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = w.courseName,
                            fontSize = 11.sp,
                            color = onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    val overdue = w.dueAt != null && w.dueAt <= System.currentTimeMillis()
                    Text(
                        text = dueText(w.dueAt),
                        fontSize = 11.sp,
                        fontWeight = if (overdue) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (overdue) MaterialTheme.colorScheme.error else onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(if (dense) 8.dp else 12.dp))
        PanelDivider()
        Spacer(Modifier.height(if (dense) 8.dp else 12.dp))

        // ── 近期考试 ──
        SectionHeader(
            title = "近期考试",
            action = if (summary.upcomingExams.isNotEmpty()) "全部" else null,
            onAction = { onOpenWorks(1) }
        )
        if (summary.upcomingExams.isEmpty()) {
            EmptyLine("暂无考试安排")
        } else {
            summary.upcomingExams.take(if (dense) 1 else 2).forEach { e ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = e.courseName,
                            fontSize = 13.sp,
                            color = onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                e.examType.takeIf { it.isNotBlank() },
                                e.room.takeIf { it.isNotBlank() },
                                e.timeText.takeIf { it.isNotBlank() }
                            ).joinToString(" · "),
                            fontSize = 11.sp,
                            color = onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = daysLeftText(e.startAt),
                        fontSize = 11.sp,
                        color = onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(if (dense) 10.dp else 16.dp))

        // ── 底栏 ──
        Text(
            text = buildString {
                append("本周 ${summary.weekCourseCount} 节")
                if (summary.syncAt > 0L) append(" · 超星同步于 ${clockText(summary.syncAt)}")
                else append(" · 超星未同步")
            },
            fontSize = 11.sp,
            color = onSurfaceVariant
        )
    }
    }
}

/**
 * 右栏固定宽度。
 *
 * 设计稿给的是 `flex:1 + min-width:340`，但我们不能让右栏吃掉课表的空间：
 * 课表宽度是 798dp 死的，右栏定宽反而更稳，1280dp 下正好剩 356。
 */
internal val OverviewPanelWidth = 356.dp

@Composable
private fun KpiBlock(
    label: String,
    value: String,
    unit: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = valueColor)
            if (unit.isNotBlank()) {
                Spacer(Modifier.width(2.dp))
                Text(text = unit, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String?, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (action != null) {
            Text(
                text = action,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable(onClick = onAction)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun EmptyLine(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 6.dp)
    )
}

@Composable
private fun PanelDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(glassHairlineColor())
    )
}

/** "08:10" 这种时刻，用在底栏「同步于」 */
internal fun clockText(epochMillis: Long): String {
    val cal = Calendar.getInstance()
    cal.timeInMillis = epochMillis
    fun two(v: Int) = if (v < 10) "0$v" else v.toString()
    return "${two(cal.get(Calendar.HOUR_OF_DAY))}:${two(cal.get(Calendar.MINUTE))}"
}

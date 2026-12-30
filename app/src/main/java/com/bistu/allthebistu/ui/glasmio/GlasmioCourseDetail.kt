package com.bistu.allthebistu.ui.glasmio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bistu.allthebistu.data.Course
import com.bistu.allthebistu.data.patch.PatchScope
import com.bistu.allthebistu.ui.components.WheelPicker
import com.bistu.allthebistu.ui.schedule.PeriodTimes
import com.bistu.allthebistu.ui.schedule.formatWeeks
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonLayout
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow

private const val GLASMIO_MAX_SECTION = 14
private val GlasmioDayNames = listOf("一", "二", "三", "四", "五", "六", "日")

private fun glasmioCourseTimeRange(course: Course): String? {
    if (course.beginTime.isNotBlank() && course.endTime.isNotBlank()) {
        return "${course.beginTime} - ${course.endTime}"
    }
    val start = PeriodTimes.of(course.beginSection)?.startTime
    val end = PeriodTimes.of(course.endSection)?.endTime
    return if (start != null && end != null) "$start - $end" else null
}

@Composable
fun GlasmioCourseDetailBody(
    course: Course,
    currentWeek: Int,
    accent: Color,
    hasPatch: Boolean,
    noteText: String,
    onNoteChange: (String) -> Unit,
    noteScope: Int,
    onNoteScopeChange: (Int) -> Unit,
    onReset: () -> Unit,
    onEdit: () -> Unit,
    onClone: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GlasmioTheme.colors
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 24.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.name,
                    style = IosTypography.title3,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = buildString {
                    if (course.code.isNotBlank()) append(course.code)
                    if (course.isClone) {
                        if (isNotEmpty()) append(" · ")
                        append("本机复制")
                    }
                }
                if (sub.isNotBlank()) {
                    Text(text = sub, style = IosTypography.caption1, color = colors.secondaryContent)
                }
            }
            if (hasPatch) {
                GlasmioTextAction(text = "恢复原样", onClick = onReset)
            }
        }

        GlasmioGroupedList {
            GlasmioListRow(
                title = formatWeeks(course.weeks),
                systemName = "calendar",
                showTopSeparator = false
            )
            GlasmioListRow(
                title = "第 ${course.beginSection} - ${course.endSection} 节",
                detail = glasmioCourseTimeRange(course),
                systemName = "clock"
            )
            GlasmioListRow(
                title = buildString {
                    append(course.room.ifBlank { "未安排教室" })
                    if (course.campus.isNotBlank()) append("（${course.campus}）")
                },
                systemName = "location"
            )
            GlasmioListRow(
                title = course.teacher.ifBlank { "未标注教师" },
                systemName = "person"
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SfIcon(systemName = "pencil", contentDescription = null, size = 16.dp, tint = colors.secondaryContent)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "备注",
                    style = IosTypography.subheadline,
                    color = colors.secondaryContent,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlasmioChoicePill(
                        label = "仅本周",
                        selected = noteScope == PatchScope.WEEK,
                        onClick = { onNoteScopeChange(PatchScope.WEEK) }
                    )
                    GlasmioChoicePill(
                        label = "所有周",
                        selected = noteScope == PatchScope.ALL,
                        onClick = { onNoteScopeChange(PatchScope.ALL) }
                    )
                }
            }
            GlasmioInputField(
                value = noteText,
                onValueChange = onNoteChange,
                placeholder = if (noteScope == PatchScope.WEEK) "第 $currentWeek 周备注（可不填）" else "备注（可不填）",
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassPillButton(
                text = "编辑",
                onClick = onEdit,
                modifier = Modifier.weight(1f),
                emphasis = GlassEmphasis.Prominent,
                size = GlasmioButtonSize.Large
            )
            GlassIconButton(systemName = "doc.on.doc", contentDescription = "复制到其他时段", onClick = onClone, tint = colors.accent)
            GlassIconButton(systemName = "trash", contentDescription = "删除这门课", onClick = onDelete, tint = colors.destructive)
        }

        Text(
            text = "以上改动只存在本机，不会同步到教务系统",
            style = IosTypography.caption2,
            color = colors.tertiaryContent,
            modifier = Modifier.padding(start = 2.dp)
        )
    }
}

@Composable
fun GlasmioCourseEditSheet(
    course: Course,
    onDismiss: () -> Unit,
    onSave: (day: Int, begin: Int, end: Int, room: String, teacher: String) -> Unit,
    visible: Boolean = true
) {
    val colors = GlasmioTheme.colors
    var day by remember { mutableStateOf(course.dayOfWeek.coerceIn(1, 7)) }
    var begin by remember { mutableStateOf(course.beginSection.coerceIn(1, GLASMIO_MAX_SECTION)) }
    var end by remember { mutableStateOf(course.endSection.coerceIn(begin, GLASMIO_MAX_SECTION)) }
    var room by remember { mutableStateOf(course.room) }
    var teacher by remember { mutableStateOf(course.teacher) }
    LaunchedEffect(visible) {
        if (visible) {
            day = course.dayOfWeek.coerceIn(1, 7)
            val b = course.beginSection.coerceIn(1, GLASMIO_MAX_SECTION)
            begin = b
            end = course.endSection.coerceIn(b, GLASMIO_MAX_SECTION)
            room = course.room
            teacher = course.teacher
        }
    }

    GlasmioSheet(title = "编辑课程", onDismiss = onDismiss, visible = visible) {
        Text(
            text = course.name,
            style = IosTypography.footnote,
            color = colors.secondaryContent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        GlasmioFieldLabel("星期")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlasmioDayNames.forEachIndexed { index, label ->
                val value = index + 1
                GlasmioChoicePill(
                    label = label,
                    selected = value == day,
                    onClick = { day = value },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        GlasmioFieldLabel("节次")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "开始",
                    style = IosTypography.caption1,
                    color = colors.secondaryContent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                WheelPicker(
                    index = begin - 1,
                    count = GLASMIO_MAX_SECTION,
                    onIndexChange = {
                        begin = it + 1
                        if (end < begin) end = begin
                    },
                    formatter = { "第 ${it + 1} 节" },
                    itemHeight = 34.dp,
                    visibleItems = 3
                )
            }
            Text(
                text = "至",
                style = IosTypography.footnote,
                color = colors.secondaryContent,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "结束",
                    style = IosTypography.caption1,
                    color = colors.secondaryContent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                WheelPicker(
                    index = end - begin,
                    count = GLASMIO_MAX_SECTION - begin + 1,
                    onIndexChange = { end = begin + it },
                    formatter = { "第 ${begin + it} 节" },
                    itemHeight = 34.dp,
                    visibleItems = 3
                )
            }
        }
        GlasmioFieldLabel("教室")
        GlasmioInputField(value = room, onValueChange = { room = it }, placeholder = "例如 XXD-202(智)", modifier = Modifier.fillMaxWidth())
        GlasmioFieldLabel("教师")
        GlasmioInputField(value = teacher, onValueChange = { teacher = it }, placeholder = "例如 雷丙寅", modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(4.dp))
        GlassPillButton(
            text = "保存",
            onClick = { onSave(day, begin, end, room, teacher) },
            modifier = Modifier.fillMaxWidth(),
            emphasis = GlassEmphasis.Prominent,
            size = GlasmioButtonSize.Large
        )
        Text(text = "只改本机课表，教务系统不会变", style = IosTypography.caption2, color = colors.tertiaryContent)
    }
}

@Composable
fun GlasmioCourseCloneSheet(
    course: Course,
    onDismiss: () -> Unit,
    onConfirm: (day: Int, begin: Int) -> Unit,
    visible: Boolean = true
) {
    val colors = GlasmioTheme.colors
    var day by remember { mutableStateOf(course.dayOfWeek.coerceIn(1, 7)) }
    var begin by remember {
        mutableStateOf(
            (course.beginSection + course.sectionCount)
                .coerceIn(1, (GLASMIO_MAX_SECTION - course.sectionCount + 1).coerceAtLeast(1))
        )
    }
    LaunchedEffect(visible) {
        if (visible) {
            day = course.dayOfWeek.coerceIn(1, 7)
            begin = (course.beginSection + course.sectionCount)
                .coerceIn(1, (GLASMIO_MAX_SECTION - course.sectionCount + 1).coerceAtLeast(1))
        }
    }
    val end = (begin + course.sectionCount - 1).coerceAtMost(GLASMIO_MAX_SECTION)

    GlasmioSheet(title = "复制到", onDismiss = onDismiss, visible = visible) {
        Text(
            text = "${course.name} · 共 ${course.sectionCount} 节",
            style = IosTypography.footnote,
            color = colors.secondaryContent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        GlasmioFieldLabel("星期")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlasmioDayNames.forEachIndexed { index, label ->
                val value = index + 1
                GlasmioChoicePill(
                    label = label,
                    selected = value == day,
                    onClick = { day = value },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        GlasmioFieldLabel("开始节次")
        WheelPicker(
            index = begin - 1,
            count = (GLASMIO_MAX_SECTION - course.sectionCount + 1).coerceAtLeast(1),
            onIndexChange = { begin = it + 1 },
            formatter = { "第 ${it + 1} 节" },
            itemHeight = 36.dp,
            visibleItems = 3
        )
        Text(
            text = "从第 $begin 节排到第 $end 节，周次和这门课一致",
            style = IosTypography.caption1,
            color = colors.secondaryContent
        )
        Spacer(Modifier.height(4.dp))
        GlassPillButton(
            text = "复制到这里",
            onClick = { onConfirm(day, begin) },
            modifier = Modifier.fillMaxWidth(),
            emphasis = GlassEmphasis.Prominent,
            size = GlasmioButtonSize.Large
        )
    }
}

@Composable
fun GlasmioChoiceDialog(
    title: String,
    message: String,
    options: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
    visible: Boolean = true
) {
    GlasmioAlertDialog(
        onDismissRequest = onDismiss,
        title = title,
        message = message,
        visible = visible,
        buttonLayout = GlasmioAlertButtonLayout.Stacked,
        buttons = options.map { (label, action) ->
            GlasmioAlertButtonSpec(label = label, onClick = action, role = GlasmioAlertButtonRole.Destructive)
        } + GlasmioAlertButtonSpec(label = "取消", onClick = onDismiss, role = GlasmioAlertButtonRole.Cancel)
    )
}

@Composable
private fun GlasmioFieldLabel(text: String) {
    Text(
        text = text,
        style = IosTypography.caption1,
        fontWeight = FontWeight.Medium,
        color = GlasmioTheme.colors.secondaryContent
    )
}

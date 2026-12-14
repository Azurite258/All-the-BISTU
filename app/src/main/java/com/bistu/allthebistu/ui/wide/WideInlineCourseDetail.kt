package com.bistu.allthebistu.ui.wide

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.Course
import com.bistu.allthebistu.data.patch.PatchScope

private val dayLabels = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

/** 宽屏右栏原地课程详情（v3 设计稿版式）。手机抽屉不走这里。 */
@Composable
internal fun WideInlineCourseDetail(
    course: Course,
    currentWeek: Int,
    hasPatch: Boolean,
    noteText: String,
    onNoteChange: (String) -> Unit,
    noteScope: Int,
    onNoteScopeChange: (Int) -> Unit,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onClone: () -> Unit,
    onDelete: () -> Unit,
    onReset: () -> Unit
) {
    val t = rememberWideTokens()
    val day = dayLabels.getOrElse(course.dayOfWeek - 1) { "周?" }
    val timeText = buildString {
        append(day)
        append(" 第 ")
        append(course.beginSection)
        if (course.endSection != course.beginSection) {
            append("–")
            append(course.endSection)
        }
        append(" 节")
    }
    val roomText = course.room.ifBlank { "未安排教室" }
    val teacherText = course.teacher.ifBlank { "未标注教师" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WideChip(text = "← 返回概览", onClick = onClose)
            Spacer(Modifier.weight(1f))
            WideTagChip(text = "第 $currentWeek 周")
        }
        Spacer(Modifier.height(12.dp))

        Text(
            text = course.name,
            fontSize = 18.sp,
            lineHeight = 23.sp,
            fontWeight = FontWeight.Bold,
            color = t.textPrimary,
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
            Spacer(Modifier.height(3.dp))
            Text(text = sub, fontSize = 11.sp, lineHeight = 15.sp, color = t.textMuted)
        }
        Spacer(Modifier.height(12.dp))

        // 2×2 信息格
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WideFieldBox(
                label = "时间节次",
                value = timeText,
                modifier = Modifier.weight(1f)
            )
            WideFieldBox(
                label = "教室",
                value = roomText,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WideFieldBox(
                label = "教师",
                value = teacherText,
                modifier = Modifier.weight(1f)
            )
            WideFieldBox(
                label = "改动层",
                value = if (hasPatch) "CoursePatch 仅本地" else "教务原始数据",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))

        // 本地备注（真实防抖落盘，作用域仍可选仅本周 / 所有周）
        val noteShape = RoundedCornerShape(t.innerRadius)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(noteShape)
                .background(t.pill)
                .border(1.dp, t.divider, noteShape)
                .padding(horizontal = 11.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "本地备注",
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    color = t.textMuted
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "仅本周",
                    fontSize = 10.sp,
                    fontWeight = if (noteScope == PatchScope.WEEK) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (noteScope == PatchScope.WEEK) t.accentText else t.textMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onNoteScopeChange(PatchScope.WEEK) }
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
                Text(
                    text = "所有周",
                    fontSize = 10.sp,
                    fontWeight = if (noteScope != PatchScope.WEEK) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (noteScope != PatchScope.WEEK) t.accentText else t.textMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onNoteScopeChange(PatchScope.ALL) }
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
            Spacer(Modifier.height(3.dp))
            BasicTextField(
                value = noteText,
                onValueChange = onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = t.textPrimary
                ),
                cursorBrush = SolidColor(t.accent),
                decorationBox = { inner ->
                    if (noteText.isEmpty()) {
                        Text(
                            text = "点击添加本地备注…",
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = t.textMuted
                        )
                    }
                    inner()
                }
            )
        }
        Spacer(Modifier.height(14.dp))

        // 底部 2×2 操作
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailActionButton(
                text = "编辑时段",
                primary = true,
                modifier = Modifier.weight(1f),
                onClick = onEdit,
                t = t
            )
            DetailActionButton(
                text = "复制",
                modifier = Modifier.weight(1f),
                onClick = onClone,
                t = t
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailActionButton(
                text = "删除",
                danger = true,
                modifier = Modifier.weight(1f),
                onClick = onDelete,
                t = t
            )
            DetailActionButton(
                text = "恢复原样",
                enabled = hasPatch,
                modifier = Modifier.weight(1f),
                onClick = onReset,
                t = t
            )
        }
    }
}

@Composable
private fun DetailActionButton(
    text: String,
    t: WideTokens,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true,
    height: androidx.compose.ui.unit.Dp = 34.dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    val bg = when {
        primary -> t.accent
        else -> t.pill
    }
    val fg = when {
        !enabled -> t.textMuted.copy(alpha = 0.55f)
        primary -> t.onAccent
        danger -> if (t.isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
        else -> t.textPrimary
    }
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bg)
            .then(if (primary) Modifier else Modifier.border(1.dp, t.divider, shape))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (primary) FontWeight.Medium else FontWeight.Normal,
            color = fg,
            maxLines = 1
        )
    }
}

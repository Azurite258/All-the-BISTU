package com.bistu.allthebistu.ui.study

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.chaoxing.SyncReport
import com.bistu.allthebistu.data.chaoxing.WorkStatus
import com.bistu.allthebistu.ui.components.SmallLineLoadingIndicator
import com.bistu.allthebistu.ui.theme.CardChevron
import com.bistu.allthebistu.ui.theme.CardSpec
import com.bistu.allthebistu.ui.theme.cardPadding
import com.bistu.allthebistu.ui.theme.styleCard

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 学习页上的「超星学习通」卡片。
 *
 * 这里**就是**超星的唯一入口，没有中间页：
 * 没登录 → 点一下直接进网页登录；登录过 → 点一下进作业/考试清单，长按换号。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChaoxingEntryCard(
    loggedIn: Boolean,
    syncing: Boolean,
    progress: String,
    report: SyncReport?,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    /** 点「查看全部」→ 打开作业清单页 */
    onOpenWorks: () -> Unit = {},
    /** 未登录那张卡上的「考试」→ 直接落在考试页签（教务的数据，和超星登录无关） */
    onOpenExams: () -> Unit = onOpenWorks,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val pending = remember(report) { report?.pendingWorks.orEmpty() }

    // ── 未登录：清晰展示标题、说明与登录动作（去掉旧「测试中」标签） ──
    if (!loggedIn) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .styleCard()
                .clickable(onClick = onClick)
                .cardPadding(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "超星学习通",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "登录后同步课程作业与通知",
                    fontSize = CardSpec.subtitleSize,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            CardChevron(enabled = true)
        }
        return
    }

    val statusMeta = remember(syncing, report) { chaoxingHeaderStatus(syncing, report) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .styleCard()
            .combinedClickable(
                enabled = !syncing,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .cardPadding()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "超星学习通",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            Spacer(Modifier.weight(1f))
            if (statusMeta != null) {
                if (syncing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        SmallLineLoadingIndicator(
                            color = colors.onSurfaceVariant,
                            width = 14.dp,
                            height = 2.dp
                        )
                        Text(
                            text = statusMeta.text,
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                } else {
                    Text(
                        text = statusMeta.text,
                        fontSize = 11.sp,
                        fontWeight = if (statusMeta.isError) FontWeight.Medium else FontWeight.Normal,
                        color = if (statusMeta.isError) colors.error else colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        val sub = subtitle(syncing, progress, report)
        if (sub != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = sub,
                fontSize = CardSpec.metaSize,
                color = if ((report?.fatal != null || report?.noticeError != null) && !syncing) {
                    colors.error
                } else {
                    colors.onSurfaceVariant
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 待交作业直接列在这张卡上，最多 3 条
        if (!syncing && report?.fatal == null && pending.isNotEmpty()) {
            Spacer(Modifier.height(9.dp))
            pending.take(3).forEach { work ->
                val isOverdue = work.dueAt != null && work.dueAt < System.currentTimeMillis()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${work.courseName} · ${work.title}",
                        fontSize = 11.5.sp,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = shortRemain(work.remainText),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isOverdue) colors.error else colors.primary
                    )
                }
            }
        }

        if (!syncing) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenWorks)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "查看全部作业与考试",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.primary,
                    modifier = Modifier.weight(1f)
                )
                CardChevron(enabled = true)
            }
        }
    }
}

private data class ChaoxingStatusBadge(val text: String, val isError: Boolean)

private fun chaoxingHeaderStatus(syncing: Boolean, report: SyncReport?): ChaoxingStatusBadge? = when {
    syncing -> ChaoxingStatusBadge("同步中", isError = false)
    report == null -> null
    report.fatal != null -> ChaoxingStatusBadge("同步失败", isError = true)
    else -> {
        val parts = buildList {
            if (report.pendingCount > 0) add("待交 ${report.pendingCount}")
            val unread = report.unreadNotices ?: 0
            if (unread > 0) add("未读 $unread")
            if (isEmpty()) add("暂无待交")
            if (report.finishedAt > 0L) add(formatSyncClock(report.finishedAt))
        }
        ChaoxingStatusBadge(parts.joinToString(" · "), isError = false)
    }
}

private fun subtitle(
    syncing: Boolean,
    progress: String,
    report: SyncReport?,
): String? = when {
    syncing -> progress.ifBlank { "正在同步作业与通知" }
    report == null -> "已登录 · 点一下同步作业（长按换号）"
    report.fatal != null -> "同步没成功：${report.fatal}（点一下重新登录）"
    report.noticeError != null -> "通知同步部分失败：${report.noticeError}"
    else -> null
}

private fun formatSyncClock(ts: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(ts))

/** "剩余90小时37分钟" → "90小时37分钟"，卡片上省两个字的宽度 */
private fun shortRemain(raw: String): String = raw.removePrefix("剩余").trim()

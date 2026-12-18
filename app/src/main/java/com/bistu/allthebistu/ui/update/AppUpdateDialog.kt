package com.bistu.allthebistu.ui.update

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bistu.allthebistu.data.update.AppUpdater
import com.bistu.allthebistu.data.update.UpdateRelease
import com.bistu.allthebistu.ui.icons.MonoIcons
import com.bistu.allthebistu.ui.wide.AppleCircleButton
import com.bistu.allthebistu.ui.wide.AppleInlineNotice
import com.bistu.allthebistu.ui.wide.WideChip
import com.bistu.allthebistu.ui.wide.WideProgress
import com.bistu.allthebistu.ui.wide.appleGlass
import com.bistu.allthebistu.ui.wide.rememberWideTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private sealed interface DownloadPhase {
    data object Idle : DownloadPhase
    data class Downloading(val downloaded: Long, val total: Long) : DownloadPhase
    data class ReadyToInstall(val file: File) : DownloadPhase
    data class Failed(val message: String) : DownloadPhase
}

/**
 * 应用内更新弹窗（自动按端适配）：
 * - 平板宽屏（isExpanded == true）：轻透磨砂悬浮卡片 + WideTokens + WideChip + AppleInlineNotice
 * - 手机端（Compact / Medium）：原生 Material3 AlertDialog，完全贴合手机端视觉
 */
@Composable
fun AppUpdateDialog(
    release: UpdateRelease,
    currentVersionName: String,
    isExpanded: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var phase by remember(release.tagName) { mutableStateOf<DownloadPhase>(DownloadPhase.Idle) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var downloadedBytes by remember(release.tagName) { mutableLongStateOf(0L) }
    var totalBytes by remember(release.tagName) { mutableLongStateOf(release.asset.sizeBytes) }

    DisposableEffect(Unit) {
        onDispose { downloadJob?.cancel() }
    }

    fun triggerInstall(apkFile: File) {
        if (!AppUpdater.canInstallPackages(context)) {
            Toast.makeText(context, "请先在系统设置中允许安装未知应用，再返回点击安装", Toast.LENGTH_LONG).show()
            AppUpdater.openUnknownSourcesSettings(context)
            return
        }
        AppUpdater.launchApkInstaller(context, apkFile).onFailure { err ->
            phase = DownloadPhase.Failed("无法拉起系统安装器：${err.message ?: "请尝试手动下载"}")
        }
    }

    fun startDownload() {
        downloadJob?.cancel()
        downloadedBytes = 0L
        totalBytes = release.asset.sizeBytes
        phase = DownloadPhase.Downloading(0L, release.asset.sizeBytes)
        downloadJob = scope.launch {
            val result = AppUpdater.downloadAndVerify(
                context = context,
                release = release,
                onProgress = { dl, total ->
                    withContext(Dispatchers.Main.immediate) {
                        downloadedBytes = dl
                        totalBytes = total
                        phase = DownloadPhase.Downloading(dl, total)
                    }
                }
            )
            result.onSuccess { file ->
                phase = DownloadPhase.ReadyToInstall(file)
                triggerInstall(file)
            }.onFailure { err ->
                phase = DownloadPhase.Failed(err.message ?: "下载失败，请重试或前往浏览器手动下载")
            }
        }
    }

    fun cancelAndDismiss() {
        downloadJob?.cancel()
        onDismiss()
    }

    if (isExpanded) {
        WideUpdateDialogContent(
            release = release,
            currentVersionName = currentVersionName,
            phase = phase,
            downloadedBytes = downloadedBytes,
            totalBytes = totalBytes,
            onDownload = ::startDownload,
            onInstall = ::triggerInstall,
            onOpenReleasePage = { AppUpdater.openReleasePage(context, release.htmlUrl) },
            onDismiss = ::cancelAndDismiss
        )
    } else {
        PhoneUpdateDialogContent(
            release = release,
            currentVersionName = currentVersionName,
            phase = phase,
            downloadedBytes = downloadedBytes,
            totalBytes = totalBytes,
            onDownload = ::startDownload,
            onInstall = ::triggerInstall,
            onOpenReleasePage = { AppUpdater.openReleasePage(context, release.htmlUrl) },
            onDismiss = ::cancelAndDismiss
        )
    }
}

@Composable
private fun WideUpdateDialogContent(
    release: UpdateRelease,
    currentVersionName: String,
    phase: DownloadPhase,
    downloadedBytes: Long,
    totalBytes: Long,
    onDownload: () -> Unit,
    onInstall: (File) -> Unit,
    onOpenReleasePage: () -> Unit,
    onDismiss: () -> Unit
) {
    val t = rememberWideTokens()
    val cardShape = RoundedCornerShape(24.dp)
    Dialog(
        onDismissRequest = { if (phase !is DownloadPhase.Downloading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 380.dp, max = 480.dp)
                .appleGlass(t = t, shape = cardShape, elevated = true)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "发现新版本",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = t.textPrimary
                    )
                    Text(
                        text = "$currentVersionName → ${release.tagName}" +
                            if (release.asset.sizeBytes > 0L) " · ${formatUpdateBytes(release.asset.sizeBytes)}" else "",
                        fontSize = 12.5.sp,
                        color = t.textMuted
                    )
                }
                AppleCircleButton(
                    icon = MonoIcons.Close,
                    contentDescription = "关闭",
                    size = 32.dp,
                    iconSize = 16.dp,
                    onClick = onDismiss
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp, max = 220.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(t.cardSolid)
                    .border(0.5.dp, t.cardBorder, RoundedCornerShape(14.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = release.notes,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = t.textSecondary
                )
            }

            when (phase) {
                is DownloadPhase.Idle -> {
                    Text(
                        text = "下载完成后将调起系统安装器（需允许安装未知应用）。",
                        fontSize = 12.sp,
                        color = t.textMuted
                    )
                }
                is DownloadPhase.Downloading -> {
                    val fraction = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WideProgress(fraction = fraction)
                        Text(
                            text = if (totalBytes > 0L) {
                                "正在下载… ${formatUpdateBytes(downloadedBytes)} / ${formatUpdateBytes(totalBytes)}（${(fraction * 100).toInt()}%）"
                            } else {
                                "正在下载… ${formatUpdateBytes(downloadedBytes)}"
                            },
                            fontSize = 12.sp,
                            color = t.textMuted
                        )
                    }
                }
                is DownloadPhase.ReadyToInstall -> {
                    AppleInlineNotice(
                        text = "安装包校验通过，点击下方按钮立即安装（需允许安装未知应用）",
                        icon = MonoIcons.Check,
                        isError = false
                    )
                }
                is DownloadPhase.Failed -> {
                    AppleInlineNotice(
                        text = phase.message,
                        icon = MonoIcons.Warning,
                        isError = true
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WideChip(
                    text = "浏览器手动下载",
                    height = 34.dp,
                    onClick = onOpenReleasePage
                )
                Spacer(Modifier.weight(1f))
                WideChip(
                    text = if (phase is DownloadPhase.Downloading) "取消下载" else "稍后",
                    height = 34.dp,
                    onClick = onDismiss
                )
                when (phase) {
                    is DownloadPhase.Idle -> WideChip(
                        text = "下载更新",
                        primary = true,
                        height = 34.dp,
                        onClick = onDownload
                    )
                    is DownloadPhase.Downloading -> WideChip(
                        text = "下载中…",
                        primary = true,
                        enabled = false,
                        height = 34.dp,
                        onClick = {}
                    )
                    is DownloadPhase.ReadyToInstall -> WideChip(
                        text = "立即安装",
                        primary = true,
                        height = 34.dp,
                        onClick = { onInstall(phase.file) }
                    )
                    is DownloadPhase.Failed -> WideChip(
                        text = "重试",
                        primary = true,
                        height = 34.dp,
                        onClick = onDownload
                    )
                }
            }
        }
    }
}

@Composable
private fun PhoneUpdateDialogContent(
    release: UpdateRelease,
    currentVersionName: String,
    phase: DownloadPhase,
    downloadedBytes: Long,
    totalBytes: Long,
    onDownload: () -> Unit,
    onInstall: (File) -> Unit,
    onOpenReleasePage: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = { if (phase !is DownloadPhase.Downloading) onDismiss() },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("发现新版本 ${release.tagName}", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "当前 $currentVersionName" +
                        if (release.asset.sizeBytes > 0L) " · ${formatUpdateBytes(release.asset.sizeBytes)}" else "",
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = release.notes,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = colors.onSurfaceVariant
                )
                when (phase) {
                    is DownloadPhase.Idle -> {
                        Text(
                            text = "下载完成后将调起系统安装器（需允许安装未知应用）。",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                    is DownloadPhase.Downloading -> {
                        val fraction = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
                        if (totalBytes > 0L) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "正在下载… ${formatUpdateBytes(downloadedBytes)} / ${formatUpdateBytes(totalBytes)}（${(fraction * 100).toInt()}%）",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariant
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "正在下载… ${formatUpdateBytes(downloadedBytes)}",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    is DownloadPhase.ReadyToInstall -> {
                        Text(
                            text = "校验通过，点「立即安装」继续（需允许安装未知应用）。",
                            fontSize = 12.5.sp,
                            color = colors.primary
                        )
                    }
                    is DownloadPhase.Failed -> {
                        Text(
                            text = phase.message,
                            fontSize = 12.5.sp,
                            color = colors.error
                        )
                    }
                }
                TextButton(
                    onClick = onOpenReleasePage,
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text("打不开？前往 GitHub 手动下载", fontSize = 12.5.sp)
                }
            }
        },
        confirmButton = {
            when (phase) {
                is DownloadPhase.Idle -> TextButton(onClick = onDownload) { Text("下载更新") }
                is DownloadPhase.Downloading -> TextButton(onClick = {}, enabled = false) { Text("下载中…") }
                is DownloadPhase.ReadyToInstall -> TextButton(onClick = { onInstall(phase.file) }) { Text("立即安装") }
                is DownloadPhase.Failed -> TextButton(onClick = onDownload) { Text("重试") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (phase is DownloadPhase.Downloading) "取消下载" else "稍后")
            }
        }
    )
}

private fun formatUpdateBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

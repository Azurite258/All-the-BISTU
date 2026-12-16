package com.bistu.allthebistu.ui.wide

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.ai.AiAttachmentStore
import com.bistu.allthebistu.data.ai.AiChatHistoryTrimmer
import com.bistu.allthebistu.data.ai.AiChatMessage
import com.bistu.allthebistu.data.ai.AiChatStore
import com.bistu.allthebistu.data.ai.AiClient
import com.bistu.allthebistu.data.ai.AiConfig
import com.bistu.allthebistu.data.ai.AiResult
import com.bistu.allthebistu.data.prefs.AppSettings
import com.bistu.allthebistu.ui.icons.MonoIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val DEFAULT_SYSTEM_PROMPT =
    "你是北京信息科技大学学生的学习与日常提问助手，回答清晰、准确、简洁。"

/** 待发送的图片附件（已压缩落盘，支持多张） */
data class PendingImageAttachment(
    val path: String,
    val preview: ImageBitmap,
    val isLasso: Boolean = false
)

/**
 * 统一的拍照 + 系统相册多图选择器（无需相机/存储运行时权限）。
 */
internal class AiImagePickerHandle(
    val launchCamera: () -> Unit,
    val launchGallery: () -> Unit
)

@Composable
internal fun rememberAiImagePickers(
    sessionTag: String,
    currentCount: Int,
    onAttachmentReady: (PendingImageAttachment) -> Unit
): AiImagePickerHandle {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestCount by rememberUpdatedState(currentCount)
    val latestCallback by rememberUpdatedState(onAttachmentReady)
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val remaining = (AiAttachmentStore.MAX_IMAGES_PER_MESSAGE - latestCount).coerceAtLeast(0)
        if (remaining <= 0) {
            Toast.makeText(
                context,
                "单条消息最多附加 ${AiAttachmentStore.MAX_IMAGES_PER_MESSAGE} 张图片",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val toImport = uris.take(remaining)
        if (uris.size > remaining) {
            Toast.makeText(
                context,
                "已取前 $remaining 张（单条最多 ${AiAttachmentStore.MAX_IMAGES_PER_MESSAGE} 张）",
                Toast.LENGTH_SHORT
            ).show()
        }
        scope.launch {
            var imported = 0
            for (uri in toImport) {
                val savedPath = AiAttachmentStore.importFromUri(context, uri, sessionTag)
                if (savedPath != null) {
                    val bmp = withContext(Dispatchers.IO) {
                        AiAttachmentStore.loadThumbnailBitmap(savedPath)
                    }?.asImageBitmap()
                    if (bmp != null) {
                        latestCallback(PendingImageAttachment(path = savedPath, preview = bmp))
                        imported++
                    }
                }
            }
            if (imported == 0) {
                Toast.makeText(context, "图片读取失败，请换一张试试", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        val tempFile = pendingCameraFile
        pendingCameraUri = null
        pendingCameraFile = null
        if (success && uri != null) {
            scope.launch {
                val savedPath = AiAttachmentStore.importFromUri(context, uri, sessionTag)
                tempFile?.delete()
                if (savedPath != null) {
                    val bmp = withContext(Dispatchers.IO) {
                        AiAttachmentStore.loadThumbnailBitmap(savedPath)
                    }?.asImageBitmap()
                    if (bmp != null) {
                        latestCallback(PendingImageAttachment(path = savedPath, preview = bmp))
                    }
                } else {
                    Toast.makeText(context, "照片处理失败，请重试", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            tempFile?.delete()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(AiAttachmentStore.MAX_IMAGES_PER_MESSAGE)
    ) { uris ->
        importUris(uris)
    }

    return remember(sessionTag) {
        AiImagePickerHandle(
            launchCamera = {
                if (latestCount >= AiAttachmentStore.MAX_IMAGES_PER_MESSAGE) {
                    Toast.makeText(
                        context,
                        "单条消息最多附加 ${AiAttachmentStore.MAX_IMAGES_PER_MESSAGE} 张图片",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    runCatching {
                        val (uri, file) = AiAttachmentStore.createCameraOutput(context)
                        pendingCameraUri = uri
                        pendingCameraFile = file
                        cameraLauncher.launch(uri)
                    }.onFailure {
                        Toast.makeText(context, "无法打开系统相机：${it.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            launchGallery = {
                if (latestCount >= AiAttachmentStore.MAX_IMAGES_PER_MESSAGE) {
                    Toast.makeText(
                        context,
                        "单条消息最多附加 ${AiAttachmentStore.MAX_IMAGES_PER_MESSAGE} 张图片",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    runCatching {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }.onFailure {
                        Toast.makeText(context, "无法打开系统相册：${it.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }
}

/**
 * 平板宽屏独立「AI 提问」页面（侧栏第 6 项，iOS 液态玻璃统一风格）。
 *
 * 支持多轮上下文、拍照/相册多图提问（走 visionModel）、本地持久化与清空同时清附件。
 */
@Composable
fun WideAiChatScreen(
    settings: AppSettings,
    onOpenAiSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { AiChatStore(File(context.filesDir, "ai_chat_main.json")) }

    var messages by remember { mutableStateOf<List<AiChatMessage>>(emptyList()) }
    var inputText by remember { mutableStateOf("") }
    var pendingAttachments by remember { mutableStateOf<List<PendingImageAttachment>>(emptyList()) }
    var sending by remember { mutableStateOf(false) }

    LaunchedEffect(store) {
        messages = store.load()
    }

    val imagePickers = rememberAiImagePickers(
        sessionTag = AiAttachmentStore.SESSION_MAIN,
        currentCount = pendingAttachments.size,
        onAttachmentReady = { att ->
            pendingAttachments = (pendingAttachments + att).take(AiAttachmentStore.MAX_IMAGES_PER_MESSAGE)
        }
    )

    val modelLabel = settings.aiModel.ifBlank { AiConfig.DEFAULT_MODEL }
    val visionLabel = settings.visionModel.trim()

    fun sendCurrent() {
        val rawText = inputText.trim()
        val atts = pendingAttachments
        if (sending) return
        if (rawText.isEmpty() && atts.isEmpty()) return

        val finalText = if (rawText.isEmpty() && atts.isNotEmpty()) "请解释图片中的内容" else rawText
        inputText = ""
        pendingAttachments = emptyList()

        val userMsg = AiChatMessage(
            role = AiChatMessage.ROLE_USER,
            content = finalText,
            imagePaths = atts.map { it.path }
        )
        val afterUser = messages + userMsg
        messages = afterUser

        // 带图消息必须配置视觉模型，不调用文本模型、不编造回答
        if (atts.isNotEmpty() && visionLabel.isEmpty()) {
            val failed = afterUser + AiChatMessage(
                role = AiChatMessage.ROLE_ASSISTANT,
                content = "",
                error = "未配置视觉模型，请到 我的 → AI 与接口 填写"
            )
            messages = failed
            scope.launch { store.save(failed) }
            return
        }

        if (!settings.hasAiKey) {
            val failed = afterUser + AiChatMessage(
                role = AiChatMessage.ROLE_ASSISTANT,
                content = "",
                error = "未配置 API Key，请先点击上方「去配置」完成填写"
            )
            messages = failed
            scope.launch { store.save(failed) }
            return
        }

        sending = true
        scope.launch {
            try {
                store.save(afterUser)
                val trimmed = AiChatHistoryTrimmer.trim(afterUser)
                val hasImagesInContext = trimmed.any { it.hasImage }
                val effectiveMessages = if (hasImagesInContext && visionLabel.isEmpty()) {
                    trimmed.map { it.withoutImages() }
                } else {
                    trimmed
                }
                val modelOverride = if (hasImagesInContext && visionLabel.isNotEmpty()) visionLabel else null

                val result = AiClient.chatMessages(
                    config = settings.aiConfig,
                    messages = effectiveMessages,
                    system = DEFAULT_SYSTEM_PROMPT,
                    modelOverride = modelOverride
                )
                val next = when (result) {
                    is AiResult.Ok -> afterUser + AiChatMessage(
                        role = AiChatMessage.ROLE_ASSISTANT,
                        content = result.text
                    )
                    is AiResult.Err -> {
                        val errText = if (result.detail.isNotBlank()) {
                            "${result.message}\n${result.detail}"
                        } else {
                            result.message
                        }
                        afterUser + AiChatMessage(
                            role = AiChatMessage.ROLE_ASSISTANT,
                            content = "",
                            error = errText
                        )
                    }
                }
                messages = next
                store.save(next)
            } finally {
                sending = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ── 液态玻璃顶栏 ──
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "AI 提问",
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp,
                color = t.textPrimary
            )
            Spacer(Modifier.weight(1f))
            WideTagChip(text = modelLabel)
            if (visionLabel.isNotEmpty()) {
                WideTagChip(text = "视觉 · $visionLabel", kind = WideTagKind.Ok)
            }
            WideChip(
                text = "清空对话",
                leadingIcon = MonoIcons.Delete,
                enabled = !sending && (messages.isNotEmpty() || pendingAttachments.isNotEmpty()),
                onClick = {
                    messages = emptyList()
                    pendingAttachments = emptyList()
                    scope.launch {
                        store.clear()
                        AiAttachmentStore.clearSession(context, AiAttachmentStore.SESSION_MAIN)
                    }
                    Toast.makeText(context, "已清空对话与附件", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // ── 主对话液态玻璃卡 ──
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .wideCard(t)
                .padding(18.dp)
        ) {
            AiChatPanel(
                messages = messages,
                sending = sending,
                thinkingLabel = "思考中…",
                inputText = inputText,
                onInputChange = { inputText = it },
                onSend = { sendCurrent() },
                hasApiKey = settings.hasAiKey,
                onOpenAiSettings = onOpenAiSettings,
                compact = false,
                placeholderText = if (pendingAttachments.isNotEmpty()) {
                    "输入关于图片的问题（留空默认解释图片）…"
                } else {
                    "输入你的问题，支持多轮追问或上传图片…"
                },
                pendingAttachments = pendingAttachments,
                onRemoveAttachment = { att ->
                    pendingAttachments = pendingAttachments.filterNot { it.path == att.path }
                    AiAttachmentStore.deleteFileQuietly(att.path)
                },
                onLaunchCamera = imagePickers.launchCamera,
                onLaunchGallery = imagePickers.launchGallery
            )
        }
    }
}

/**
 * 共享液态玻璃聊天面板：供独立「AI 提问」页与笔记页 AI 浮窗 / 左侧停靠面板共用。
 */
@Composable
internal fun AiChatPanel(
    messages: List<AiChatMessage>,
    sending: Boolean,
    thinkingLabel: String = "思考中…",
    inputText: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    hasApiKey: Boolean,
    onOpenAiSettings: () -> Unit,
    compact: Boolean,
    placeholderText: String = "输入问题…",
    pendingAttachments: List<PendingImageAttachment> = emptyList(),
    onRemoveAttachment: ((PendingImageAttachment) -> Unit)? = null,
    onRedrawLasso: (() -> Unit)? = null,
    onLaunchCamera: (() -> Unit)? = null,
    onLaunchGallery: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val listState = rememberLazyListState()
    var showImageMenu by remember { mutableStateOf(false) }

    LaunchedEffect(messages.size, sending) {
        val total = messages.size + (if (sending) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
    ) {
        // 未配置 API Key 引导条
        if (!hasApiKey) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(t.innerRadius))
                    .background(t.accentSoft)
                    .border(0.5.dp, t.accent.copy(alpha = 0.22f), RoundedCornerShape(t.innerRadius))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = MonoIcons.AiConfig,
                    contentDescription = null,
                    tint = t.accentText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "尚未配置 API Key，配置后即可提问。",
                    fontSize = if (compact) 12.sp else 13.sp,
                    color = t.accentText,
                    modifier = Modifier.weight(1f)
                )
                WideChip(
                    text = "去配置",
                    primary = true,
                    height = 28.dp,
                    onClick = onOpenAiSettings
                )
            }
        }

        // ── 消息列表 ──
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (messages.isEmpty() && !sending) {
                WideEmptyState(
                    icon = MonoIcons.AiChat,
                    title = if (compact) "即圈即问，或直接提问" else "有什么可以帮你的？",
                    subtitle = if (compact) {
                        "点「即圈即问」画一圈自动向视觉模型提问，也可拍照或传图追问"
                    } else {
                        "支持多轮上下文追问、拍照与相册传图，所有记录保存在本机"
                    },
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        WideEntrance {
                            ChatMessageBubble(
                                msg = msg,
                                t = t,
                                compact = compact
                            )
                        }
                    }
                    if (sending) {
                        item(key = "thinking") {
                            WideEntrance {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Start
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(t.pill)
                                            .border(0.5.dp, t.cardBorder, RoundedCornerShape(16.dp))
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        WideThinkingDots(color = t.accent)
                                        Text(
                                            text = thinkingLabel,
                                            fontSize = if (compact) 12.5.sp else 13.5.sp,
                                            color = t.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── 待发送多图缩略图附件栏 ──
        if (pendingAttachments.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(t.pill.copy(alpha = 0.85f))
                    .border(0.5.dp, t.cardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "已附加 ${pendingAttachments.size} / ${AiAttachmentStore.MAX_IMAGES_PER_MESSAGE} 张图片",
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = t.textSecondary,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Spacer(Modifier.weight(1f))
                    if (onRedrawLasso != null && pendingAttachments.any { it.isLasso }) {
                        Text(
                            text = "重画圈选",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = t.accentText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onRedrawLasso)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pendingAttachments, key = { it.path }) { att ->
                        Box(modifier = Modifier.size(width = 74.dp, height = 56.dp)) {
                            Image(
                                bitmap = att.preview,
                                contentDescription = "待发送图片",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(0.5.dp, t.divider, RoundedCornerShape(10.dp))
                            )
                            if (onRemoveAttachment != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .clickable { onRemoveAttachment(att) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = MonoIcons.Close,
                                        contentDescription = "移除图片",
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        WideHairline()

        // ── 底部输入栏：图片菜单（拍照/相册）+ 多行输入 + 发送 ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onLaunchCamera != null || onLaunchGallery != null) {
                Box {
                    WideIconButton(
                        icon = MonoIcons.Gallery,
                        contentDescription = "拍照或选择图片",
                        enabled = !sending,
                        size = if (compact) 40.dp else 44.dp,
                        iconSize = 19.dp,
                        onClick = { showImageMenu = true }
                    )
                    DropdownMenu(
                        expanded = showImageMenu,
                        onDismissRequest = { showImageMenu = false },
                        containerColor = t.cardSolid
                    ) {
                        if (onLaunchCamera != null) {
                            DropdownMenuItem(
                                text = { Text("拍照提问", fontSize = 13.5.sp, color = t.textPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = MonoIcons.Camera,
                                        contentDescription = null,
                                        tint = t.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showImageMenu = false
                                    onLaunchCamera()
                                }
                            )
                        }
                        if (onLaunchGallery != null) {
                            DropdownMenuItem(
                                text = { Text("从相册选择", fontSize = 13.5.sp, color = t.textPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = MonoIcons.Gallery,
                                        contentDescription = null,
                                        tint = t.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showImageMenu = false
                                    onLaunchGallery()
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = onInputChange,
                enabled = !sending,
                minLines = 1,
                maxLines = if (compact) 3 else 4,
                placeholder = {
                    Text(
                        text = placeholderText,
                        fontSize = if (compact) 12.5.sp else 13.5.sp,
                        color = t.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                textStyle = TextStyle(
                    fontSize = if (compact) 13.sp else 14.sp,
                    color = t.textPrimary,
                    lineHeight = if (compact) 18.sp else 20.sp
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = t.searchBg,
                    unfocusedContainerColor = t.searchBg,
                    disabledContainerColor = t.searchBg.copy(alpha = 0.6f),
                    focusedBorderColor = t.accent,
                    unfocusedBorderColor = Color.Transparent,
                    disabledBorderColor = Color.Transparent,
                    cursorColor = t.accent
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = if (compact) 40.dp else 46.dp)
            )

            val canSend = !sending && (inputText.isNotBlank() || pendingAttachments.isNotEmpty())
            WideIconButton(
                icon = MonoIcons.Send,
                contentDescription = "发送",
                primary = true,
                enabled = canSend,
                size = if (compact) 40.dp else 44.dp,
                iconSize = 18.dp,
                onClick = onSend
            )
        }
    }
}

@Composable
private fun ChatMessageBubble(
    msg: AiChatMessage,
    t: WideTokens,
    compact: Boolean
) {
    val alignment = if (msg.isUser) Arrangement.End else Arrangement.Start
    val bubbleBg = if (msg.isUser) t.accent else t.pill
    val textColor = if (msg.isUser) t.onAccent else t.textPrimary
    val maxBubbleWidth = if (compact) 290.dp else 720.dp

    // 支持新版多图路径与兼容旧版 Base64 缩略图
    val bitmaps = remember(msg.imagePaths, msg.imageBase64) {
        buildList {
            msg.imagePaths.forEach { path ->
                AiAttachmentStore.loadThumbnailBitmap(path)?.asImageBitmap()?.let { add(it) }
            }
            msg.imageBase64?.let { b64 ->
                decodeBase64ToImageBitmap(b64)?.let { add(it) }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = alignment
    ) {
        Column(
            modifier = Modifier.widthIn(max = maxBubbleWidth),
            horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (msg.content.isNotBlank() || bitmaps.isNotEmpty()) {
                val shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (msg.isUser) 18.dp else 6.dp,
                    bottomEnd = if (msg.isUser) 6.dp else 18.dp
                )
                Column(
                    modifier = Modifier
                        .clip(shape)
                        .background(bubbleBg)
                        .then(
                            if (!msg.isUser) Modifier.border(0.5.dp, t.cardBorder, shape)
                            else Modifier
                        )
                        .padding(
                            horizontal = if (compact) 12.dp else 15.dp,
                            vertical = if (compact) 9.dp else 11.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (bitmaps.isNotEmpty()) {
                        if (bitmaps.size == 1) {
                            Image(
                                bitmap = bitmaps[0],
                                contentDescription = "提问图片",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .widthIn(max = if (compact) 220.dp else 320.dp)
                                    .heightIn(max = if (compact) 150.dp else 220.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(bitmaps.size) { idx ->
                                    Image(
                                        bitmap = bitmaps[idx],
                                        contentDescription = "提问图片",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = if (compact) 92.dp else 120.dp, height = if (compact) 72.dp else 92.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        }
                    }
                    if (msg.content.isNotBlank()) {
                        SelectionContainer {
                            Text(
                                text = msg.content,
                                fontSize = if (compact) 13.sp else 14.sp,
                                lineHeight = if (compact) 19.sp else 21.sp,
                                color = textColor
                            )
                        }
                    }
                }
            }

            if (!msg.error.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(t.dangerSoft)
                        .border(0.5.dp, t.danger.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = msg.error,
                        fontSize = if (compact) 11.5.sp else 12.5.sp,
                        lineHeight = 17.sp,
                        color = t.danger
                    )
                }
            }
        }
    }
}

internal fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? = runCatching {
    val bytes = Base64.decode(base64, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()

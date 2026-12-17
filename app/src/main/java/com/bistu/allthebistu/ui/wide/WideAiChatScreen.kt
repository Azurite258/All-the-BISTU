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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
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
import com.bistu.allthebistu.data.ai.AiConversation
import com.bistu.allthebistu.data.ai.AiConversationStore
import com.bistu.allthebistu.data.ai.AiProviders
import com.bistu.allthebistu.data.ai.AiResult
import com.bistu.allthebistu.data.ai.AiThinking
import com.bistu.allthebistu.data.prefs.AppSettings
import com.bistu.allthebistu.ui.icons.MonoIcons
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val MAIN_AI_SUGGESTIONS = emptyList<String>()

/** 待发送的图片附件（已压缩落盘，支持多张） */
data class PendingImageAttachment(
    val path: String,
    val preview: ImageBitmap,
    val isLasso: Boolean = false
)

/** 统一的拍照 + 系统相册多图选择器（无需相机/存储运行时权限） */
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
 * 平板宽屏独立「AI 提问」页（Apple / iPadOS ChatGPT 极简风格）。
 *
 * - 无外层大卡片框：深色纯黑 / 浅色分组灰直接承载阅读流
 * - 居中舒适阅读列（最大宽 780dp），用户中性右对齐圆角气泡，AI 无气泡纯文本
 * - 底部一条悬浮 Liquid Glass 毛玻璃输入胶囊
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
    val convStore = remember { AiConversationStore(context) }

    var conversations by remember { mutableStateOf(convStore.list()) }
    var currentConvId by remember { mutableStateOf(convStore.currentId()) }
    var showConversations by remember { mutableStateOf(false) }
    var sidebarOpen by remember { mutableStateOf(true) }

    val store = remember(currentConvId) { AiChatStore(convStore.fileOf(currentConvId)) }
    val currentConv = conversations.firstOrNull { it.id == currentConvId }

    var messages by remember { mutableStateOf<List<AiChatMessage>>(emptyList()) }
    var inputText by remember { mutableStateOf("") }
    var pendingAttachments by remember { mutableStateOf<List<PendingImageAttachment>>(emptyList()) }
    var sending by remember { mutableStateOf(false) }
    var selectedModel by rememberSaveable {
        mutableStateOf(settings.aiModel.ifBlank { AiConfig.DEFAULT_MODEL })
    }
    var thinkingLevel by rememberSaveable { mutableStateOf(AiThinking.DEFAULT) }

    LaunchedEffect(currentConvId) {
        messages = store.load()
    }
    // 设置里换了服务商/模型时，输入栏的模型选择跟着回到当前配置的模型
    LaunchedEffect(settings.aiBaseUrl, settings.aiModel) {
        selectedModel = settings.aiModel.ifBlank { AiConfig.DEFAULT_MODEL }
    }

    fun switchToConversation(targetId: String) {
        if (sending || targetId == currentConvId) return
        val prevStore = store
        val prevMessages = messages
        // 丢弃未发出的临时待发附件
        pendingAttachments.forEach { AiAttachmentStore.deleteFileQuietly(it.path) }
        pendingAttachments = emptyList()
        inputText = ""
        scope.launch { prevStore.save(prevMessages) }
        convStore.setCurrent(targetId)
        currentConvId = targetId
        conversations = convStore.list()
    }

    fun createNewConversation() {
        if (sending) return
        val prevStore = store
        val prevMessages = messages
        pendingAttachments.forEach { AiAttachmentStore.deleteFileQuietly(it.path) }
        pendingAttachments = emptyList()
        inputText = ""
        scope.launch { prevStore.save(prevMessages) }
        val fresh = convStore.create()
        currentConvId = fresh.id
        messages = emptyList()
        conversations = convStore.list()
    }

    fun deleteConversation(conv: AiConversation) {
        if (sending) return
        val deletingCurrent = conv.id == currentConvId
        scope.launch {
            val nextId = convStore.delete(conv.id)
            conversations = convStore.list()
            if (deletingCurrent) {
                pendingAttachments.forEach { AiAttachmentStore.deleteFileQuietly(it.path) }
                pendingAttachments = emptyList()
                inputText = ""
                currentConvId = nextId
                messages = AiChatStore(convStore.fileOf(nextId)).load()
            }
            Toast.makeText(context, "已删除对话", Toast.LENGTH_SHORT).show()
        }
    }

    val imagePickers = rememberAiImagePickers(
        sessionTag = convStore.sessionTagOf(currentConvId),
        currentCount = pendingAttachments.size,
        onAttachmentReady = { att ->
            pendingAttachments = (pendingAttachments + att).take(AiAttachmentStore.MAX_IMAGES_PER_MESSAGE)
        }
    )

    val providerIndex = AiProviders.matchOf(settings.aiConfig)
    val provider = AiProviders.ALL[providerIndex]
    val availableModels = remember(providerIndex, settings.aiModel, selectedModel) {
        val preset = provider.models.ifEmpty {
            listOf(settings.aiModel.ifBlank { AiConfig.DEFAULT_MODEL })
        }
        if (selectedModel in preset) preset else preset + selectedModel
    }
    val modelLabel = selectedModel.ifBlank { settings.aiModel.ifBlank { AiConfig.DEFAULT_MODEL } }
    val subtitleLabel = remember(currentConv?.title, modelLabel) {
        val convTitle = currentConv?.title?.takeIf { it.isNotBlank() && it != "新对话" }
        if (convTitle != null) "$convTitle · $modelLabel" else modelLabel
    }

    fun sendText(overrideText: String? = null) {
        val rawText = (overrideText ?: inputText).trim()
        val atts = pendingAttachments
        if (sending) return
        if (rawText.isEmpty() && atts.isEmpty()) return

        val finalText = rawText
        inputText = ""
        pendingAttachments = emptyList()

        val targetConvId = currentConvId
        val targetStore = store
        val userMsg = AiChatMessage(
            role = AiChatMessage.ROLE_USER,
            content = finalText,
            imagePaths = atts.map { it.path }
        )
        val afterUser = messages + userMsg
        messages = afterUser

        convStore.touch(targetConvId, firstText = finalText, hasImages = atts.isNotEmpty())
        conversations = convStore.list()

        if (!settings.hasAiKey) {
            val failed = afterUser + AiChatMessage(
                role = AiChatMessage.ROLE_ASSISTANT,
                content = "",
                error = "未配置 API Key，请前往 我的 → AI 与接口 填写"
            )
            messages = failed
            scope.launch { targetStore.save(failed) }
            return
        }

        sending = true
        scope.launch {
            try {
                targetStore.save(afterUser)
                val trimmed = AiChatHistoryTrimmer.trim(afterUser)

                val result = AiClient.chatMessages(
                    config = settings.aiConfig,
                    messages = trimmed,
                    system = null,
                    modelOverride = selectedModel,
                    thinking = thinkingLevel
                )
                val next = when (result) {
                    is AiResult.Ok -> afterUser + AiChatMessage(
                        role = AiChatMessage.ROLE_ASSISTANT,
                        content = result.text,
                        reasoning = result.reasoning.takeIf { it.isNotBlank() }
                    )
                    is AiResult.Err -> {
                        val errText = if (result.detail.isNotBlank()) {
                            "${result.message}（${result.detail}）"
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
                if (currentConvId == targetConvId) {
                    messages = next
                }
                targetStore.save(next)
                convStore.touch(targetConvId)
                conversations = convStore.list()
            } finally {
                sending = false
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(t.aiPaneBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            if (settings.aiChatSidebarEnabled && sidebarOpen) {
                AiConversationSidebar(
                    conversations = conversations,
                    currentId = currentConvId,
                    onSelect = { switchToConversation(it.id) },
                    onCreate = {
                        createNewConversation()
                        Toast.makeText(context, "已新建对话", Toast.LENGTH_SHORT).show()
                    },
                    onDelete = { deleteConversation(it) },
                    onCollapse = { sidebarOpen = false },
                    modifier = Modifier
                        .width(268.dp)
                        .fillMaxHeight()
                )
                Spacer(Modifier.width(16.dp))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.TopCenter
            ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            // ── iPadOS 极简顶栏（wrapContentHeight 彻底避免副标题裁切，与正文同宽 720dp 对齐）──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "AI 提问",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        color = t.textPrimary
                    )
                    Text(
                        text = subtitleLabel,
                        fontSize = 12.5.sp,
                        color = t.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                AppleGlassGroup(height = 44.dp, horizontalPadding = 4.dp) {
                    AppleCircleButton(
                        icon = MonoIcons.AiChat,
                        contentDescription = "对话列表",
                        enabled = !sending,
                        size = 38.dp,
                        iconSize = 18.dp,
                        onClick = {
                            if (settings.aiChatSidebarEnabled) {
                                sidebarOpen = !sidebarOpen
                            } else {
                                conversations = convStore.list()
                                showConversations = true
                            }
                        }
                    )
                    AppleCircleButton(
                        icon = MonoIcons.Add,
                        contentDescription = "新建对话",
                        enabled = !sending,
                        size = 38.dp,
                        iconSize = 18.dp,
                        onClick = {
                            createNewConversation()
                            Toast.makeText(context, "已新建对话", Toast.LENGTH_SHORT).show()
                        }
                    )
                    AppleCircleButton(
                        icon = MonoIcons.Delete,
                        contentDescription = "清空当前对话",
                        enabled = !sending && (messages.isNotEmpty() || pendingAttachments.isNotEmpty()),
                        size = 38.dp,
                        iconSize = 18.dp,
                        onClick = {
                            val clearTargetId = currentConvId
                            val clearStore = store
                            val oldMsgs = messages
                            val oldAtts = pendingAttachments
                            messages = emptyList()
                            pendingAttachments = emptyList()
                            convStore.resetTitle(clearTargetId)
                            conversations = convStore.list()
                            scope.launch {
                                clearStore.clear()
                                oldMsgs.forEach { m ->
                                    m.imagePaths.forEach { AiAttachmentStore.deleteFileQuietly(it) }
                                }
                                oldAtts.forEach { AiAttachmentStore.deleteFileQuietly(it.path) }
                                AiAttachmentStore.clearSession(context, convStore.sessionTagOf(clearTargetId))
                            }
                            Toast.makeText(context, "已清空当前对话与附件", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            AiChatPanel(
                messages = messages,
                sending = sending,
                thinkingLabel = "思考中…",
                inputText = inputText,
                onInputChange = { inputText = it },
                onSend = { sendText() },
                onSuggestionClick = { sendText(it) },
                suggestions = MAIN_AI_SUGGESTIONS,
                hasApiKey = settings.hasAiKey,
                onOpenAiSettings = onOpenAiSettings,
                compact = false,
                placeholderText = if (pendingAttachments.isNotEmpty()) "询问关于图片的问题…" else "发消息…",
                pendingAttachments = pendingAttachments,
                onRemoveAttachment = { att ->
                    pendingAttachments = pendingAttachments.filterNot { it.path == att.path }
                    AiAttachmentStore.deleteFileQuietly(att.path)
                },
                onLaunchCamera = imagePickers.launchCamera,
                onLaunchGallery = imagePickers.launchGallery,
                modelProviderName = provider.name,
                selectedModel = selectedModel,
                availableModels = availableModels,
                onModelSelect = { selectedModel = it },
                thinkingLevel = thinkingLevel,
                onThinkingSelect = { thinkingLevel = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
            }
        }
    }

    if (showConversations) {
        AiConversationsDialog(
            conversations = conversations,
            currentId = currentConvId,
            onDismiss = { showConversations = false },
            onSelect = { conv ->
                switchToConversation(conv.id)
                showConversations = false
            },
            onCreate = {
                createNewConversation()
                showConversations = false
                Toast.makeText(context, "已新建对话", Toast.LENGTH_SHORT).show()
            },
            onDelete = { conv -> deleteConversation(conv) }
        )
    }
}

@Composable
private fun AiConversationSidebar(
    conversations: List<AiConversation>,
    currentId: String,
    onSelect: (AiConversation) -> Unit,
    onCreate: () -> Unit,
    onDelete: (AiConversation) -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val timeFmt = remember { SimpleDateFormat("M/d HH:mm", Locale.CHINA) }
    Column(
        modifier = modifier
            .appleGlass(t, shape = RoundedCornerShape(24.dp), elevated = true)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "对话列表",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = t.textPrimary,
                modifier = Modifier.weight(1f)
            )
            AppleCircleButton(
                icon = MonoIcons.Add,
                contentDescription = "新建对话",
                size = 32.dp,
                iconSize = 15.dp,
                onClick = onCreate
            )
            Spacer(Modifier.width(6.dp))
            AppleCircleButton(
                icon = MonoIcons.ChevronLeft,
                contentDescription = "收起列表",
                size = 32.dp,
                iconSize = 15.dp,
                onClick = onCollapse
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(conversations, key = { it.id }) { conv ->
                val selected = conv.id == currentId
                val rowShape = RoundedCornerShape(14.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(if (selected) t.accentSoft else t.cardSolid.copy(alpha = 0.65f))
                        .border(
                            width = 0.5.dp,
                            color = if (selected) t.accent.copy(alpha = 0.35f) else t.cardBorder,
                            shape = rowShape
                        )
                        .clickable { onSelect(conv) }
                        .padding(start = 11.dp, end = 4.dp, top = 9.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = conv.title,
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) t.accentText else t.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (conv.updatedAt > 0L) {
                            Text(
                                text = timeFmt.format(Date(conv.updatedAt)),
                                fontSize = 11.sp,
                                color = t.textMuted
                            )
                        }
                    }
                    AppleCircleButton(
                        icon = MonoIcons.Delete,
                        contentDescription = "删除对话",
                        size = 30.dp,
                        iconSize = 14.dp,
                        onClick = { onDelete(conv) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AiConversationsDialog(
    conversations: List<AiConversation>,
    currentId: String,
    onDismiss: () -> Unit,
    onSelect: (AiConversation) -> Unit,
    onCreate: () -> Unit,
    onDelete: (AiConversation) -> Unit
) {
    val t = rememberWideTokens()
    val timeFmt = remember { SimpleDateFormat("M/d HH:mm", Locale.CHINA) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 340.dp, max = 440.dp)
                .heightIn(max = 540.dp)
                .appleGlass(t, shape = RoundedCornerShape(24.dp), elevated = true)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "对话列表",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                WideChip(
                    text = "+ 新建对话",
                    primary = true,
                    height = 30.dp,
                    onClick = onCreate
                )
                Spacer(Modifier.width(6.dp))
                AppleCircleButton(
                    icon = MonoIcons.Close,
                    contentDescription = "关闭",
                    size = 32.dp,
                    iconSize = 16.dp,
                    onClick = onDismiss
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(conversations, key = { it.id }) { conv ->
                    val selected = conv.id == currentId
                    val rowShape = RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(if (selected) t.accentSoft else t.cardSolid.copy(alpha = 0.65f))
                            .border(
                                width = 0.5.dp,
                                color = if (selected) t.accent.copy(alpha = 0.35f) else t.cardBorder,
                                shape = rowShape
                            )
                            .clickable { onSelect(conv) }
                            .padding(start = 12.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = conv.title,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) t.accentText else t.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (conv.updatedAt > 0L) {
                                Text(
                                    text = timeFmt.format(Date(conv.updatedAt)),
                                    fontSize = 11.5.sp,
                                    color = t.textMuted
                                )
                            }
                        }
                        AppleCircleButton(
                            icon = MonoIcons.Delete,
                            contentDescription = "删除对话",
                            size = 32.dp,
                            iconSize = 15.dp,
                            onClick = { onDelete(conv) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Apple / iPadOS ChatGPT 风格共享聊天面板：
 * 供独立「AI 提问」页、笔记左边缘停靠面板与半透明 AI 浮窗三处复用。
 *
 * - 无嵌套卡片、无红蓝大提示框
 * - 用户消息右对齐中性圆角气泡；AI 回答左对齐无气泡纯文本
 * - 底部一条悬浮 Liquid Glass 输入胶囊（圆形 + 菜单 / 无框输入 / 圆形上箭头发送）
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiChatPanel(
    messages: List<AiChatMessage>,
    sending: Boolean,
    thinkingLabel: String = "思考中…",
    inputText: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onSuggestionClick: ((String) -> Unit)? = null,
    suggestions: List<String> = emptyList(),
    hasApiKey: Boolean,
    onOpenAiSettings: () -> Unit,
    compact: Boolean,
    placeholderText: String = "发消息…",
    pendingAttachments: List<PendingImageAttachment> = emptyList(),
    onRemoveAttachment: ((PendingImageAttachment) -> Unit)? = null,
    onRedrawLasso: (() -> Unit)? = null,
    onRequestInstantLasso: (() -> Unit)? = null,
    onRequestAttachLasso: (() -> Unit)? = null,
    onLaunchCamera: (() -> Unit)? = null,
    onLaunchGallery: (() -> Unit)? = null,
    modelProviderName: String? = null,
    selectedModel: String? = null,
    availableModels: List<String> = emptyList(),
    onModelSelect: ((String) -> Unit)? = null,
    thinkingLevel: String? = null,
    onThinkingSelect: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val listState = rememberLazyListState()
    var showPlusMenu by remember { mutableStateOf(false) }

    LaunchedEffect(messages.size, sending) {
        val total = messages.size + (if (sending) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
    ) {
        // 未配 API Key：内嵌一行轻提示 + 文字入口，不画蓝色大方框
        if (!hasApiKey) {
            AppleInlineNotice(
                text = "尚未配置 API Key",
                icon = MonoIcons.Warning,
                isError = false,
                actionText = "去配置",
                onAction = onOpenAiSettings,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // ── 对话正文区（无边框直接铺在底色上）──
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (messages.isEmpty() && !sending) {
                WideEntrance(modifier = Modifier.align(Alignment.Center)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = if (compact) "随时提问，或直接圈画笔记" else "有什么可以帮你的？",
                            fontSize = if (compact) 16.sp else 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = t.textPrimary
                        )
                        if (suggestions.isNotEmpty() && onSuggestionClick != null) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                suggestions.forEach { s ->
                                    Box(
                                        modifier = Modifier
                                            .widePressScale()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(t.pill.copy(alpha = if (t.isDark) 0.75f else 0.85f))
                                            .clickable { onSuggestionClick(s) }
                                            .padding(horizontal = 13.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = s,
                                            fontSize = if (compact) 12.sp else 13.sp,
                                            color = t.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 18.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        WideEntrance {
                            AppleChatMessageItem(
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
                                    modifier = Modifier.padding(start = 2.dp, top = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    WideThinkingDots(color = t.textMuted, dotSize = 5.dp)
                                    Text(
                                        text = thinkingLabel,
                                        fontSize = 13.sp,
                                        color = t.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
                // 顶部柔和渐隐遮罩，杜绝消息滚到顶沿被生硬腰斩
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(14.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    (if (compact) Color.Transparent else t.aiPaneBg),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
        }

        // ── 待发附件缩略图条（轻量紧贴输入胶囊上方，无大框包裹）──
        if (pendingAttachments.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(pendingAttachments, key = { it.path }) { att ->
                    Box(modifier = Modifier.size(width = 66.dp, height = 52.dp)) {
                        Image(
                            bitmap = att.preview,
                            contentDescription = "待发图片",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .border(0.5.dp, t.divider, RoundedCornerShape(12.dp))
                        )
                        if (onRemoveAttachment != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.68f))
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
                if (onRedrawLasso != null && pendingAttachments.any { it.isLasso }) {
                    item(key = "redraw") {
                        Text(
                            text = "重画",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = t.accentText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(t.pill)
                                .clickable(onClick = onRedrawLasso)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // ── 底部悬浮 Liquid Glass 输入胶囊（严格对标 apple-ref.jpg）──
        val hasMenuActions = onLaunchCamera != null || onLaunchGallery != null ||
            onRequestInstantLasso != null || onRequestAttachLasso != null
        val canSend = !sending && (inputText.isNotBlank() || pendingAttachments.isNotEmpty())
        val hasModelPicker = selectedModel != null && onModelSelect != null

        @Composable
        fun ComposerInput(modifier: Modifier) {
            Box(
                modifier = modifier
                    .heightIn(min = 36.dp, max = if (compact) 84.dp else 112.dp)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    enabled = !sending,
                    textStyle = TextStyle(
                        fontSize = if (compact) 14.sp else 15.sp,
                        lineHeight = if (compact) 20.sp else 21.sp,
                        color = t.textPrimary
                    ),
                    cursorBrush = SolidColor(t.accent),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (inputText.isEmpty()) {
                            Text(
                                text = placeholderText,
                                fontSize = if (compact) 14.sp else 15.sp,
                                color = t.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        inner()
                    }
                )
            }
        }

        if (hasModelPicker) {
            // 两行式输入框：上行正文，下行操作条（+ / 模型 / 思考 / 发送），对标桌面 Agent
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .appleGlass(t = t, shape = RoundedCornerShape(24.dp), elevated = true)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ComposerInput(Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (hasMenuActions) {
                        AiComposerPlusMenuButton(
                            t = t,
                            sending = sending,
                            expanded = showPlusMenu,
                            onExpandedChange = { showPlusMenu = it },
                            onRequestInstantLasso = onRequestInstantLasso,
                            onRequestAttachLasso = onRequestAttachLasso,
                            onLaunchCamera = onLaunchCamera,
                            onLaunchGallery = onLaunchGallery
                        )
                    }
                    if (onRequestInstantLasso != null) {
                        AppleCircleButton(
                            icon = MonoIcons.InstantAsk,
                            contentDescription = "即圈即问",
                            enabled = !sending,
                            size = 36.dp,
                            iconSize = 17.dp,
                            onClick = onRequestInstantLasso
                        )
                    }

                    // 模型选择器：显示「服务商 / 当前模型」
                    var modelMenuOpen by remember { mutableStateOf(false) }
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !sending) { modelMenuOpen = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = listOfNotNull(
                                    modelProviderName?.takeIf { it.isNotBlank() },
                                    selectedModel
                                ).joinToString(" / "),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = t.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 210.dp)
                            )
                            Text("▾", fontSize = 11.sp, color = t.textMuted)
                        }
                        DropdownMenu(
                            expanded = modelMenuOpen,
                            onDismissRequest = { modelMenuOpen = false },
                            containerColor = t.cardSolid
                        ) {
                            availableModels.forEach { id ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = id,
                                            fontSize = 13.sp,
                                            fontWeight = if (id == selectedModel) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (id == selectedModel) t.accentText else t.textPrimary
                                        )
                                    },
                                    trailingIcon = if (id == selectedModel) {
                                        {
                                            Icon(
                                                MonoIcons.Check,
                                                contentDescription = null,
                                                tint = t.accent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        modelMenuOpen = false
                                        onModelSelect?.invoke(id)
                                    }
                                )
                            }
                        }
                    }

                    // 思考强度选择器
                    if (thinkingLevel != null && onThinkingSelect != null) {
                        var thinkingMenuOpen by remember { mutableStateOf(false) }
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !sending) { thinkingMenuOpen = true }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "思考：${AiThinking.labelOf(thinkingLevel)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = t.textPrimary
                                )
                                Text("▾", fontSize = 11.sp, color = t.textMuted)
                            }
                            DropdownMenu(
                                expanded = thinkingMenuOpen,
                                onDismissRequest = { thinkingMenuOpen = false },
                                containerColor = t.cardSolid
                            ) {
                                AiThinking.ALL.forEach { (label, value) ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                fontSize = 13.sp,
                                                fontWeight = if (value == thinkingLevel) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (value == thinkingLevel) t.accentText else t.textPrimary
                                            )
                                        },
                                        trailingIcon = if (value == thinkingLevel) {
                                            {
                                                Icon(
                                                    MonoIcons.Check,
                                                    contentDescription = null,
                                                    tint = t.accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            thinkingMenuOpen = false
                                            onThinkingSelect(value)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    AppleCircleButton(
                        icon = MonoIcons.Send,
                        contentDescription = "发送",
                        prominent = true,
                        enabled = canSend,
                        size = 36.dp,
                        iconSize = 17.dp,
                        onClick = onSend
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .appleGlass(t = t, shape = RoundedCornerShape(24.dp), elevated = true)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (hasMenuActions) {
                    AiComposerPlusMenuButton(
                        t = t,
                        sending = sending,
                        expanded = showPlusMenu,
                        onExpandedChange = { showPlusMenu = it },
                        onRequestInstantLasso = onRequestInstantLasso,
                        onRequestAttachLasso = onRequestAttachLasso,
                        onLaunchCamera = onLaunchCamera,
                        onLaunchGallery = onLaunchGallery
                    )
                }

                // 笔记内 AI 面板保留一个零占用的一键「即圈即问」轻圆钮
                if (onRequestInstantLasso != null) {
                    AppleCircleButton(
                        icon = MonoIcons.InstantAsk,
                        contentDescription = "即圈即问",
                        enabled = !sending,
                        size = 36.dp,
                        iconSize = 17.dp,
                        onClick = onRequestInstantLasso
                    )
                }

                ComposerInput(Modifier.weight(1f))

                AppleCircleButton(
                    icon = MonoIcons.Send,
                    contentDescription = "发送",
                    prominent = true,
                    enabled = canSend,
                    size = 36.dp,
                    iconSize = 17.dp,
                    onClick = onSend
                )
            }
        }
    }
}

@Composable
private fun AiComposerPlusMenuButton(
    t: WideTokens,
    sending: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onRequestInstantLasso: (() -> Unit)?,
    onRequestAttachLasso: (() -> Unit)?,
    onLaunchCamera: (() -> Unit)?,
    onLaunchGallery: (() -> Unit)?
) {
    Box {
        AppleCircleButton(
            icon = MonoIcons.Add,
            contentDescription = "更多提问与图片选项",
            enabled = !sending,
            size = 36.dp,
            iconSize = 18.dp,
            onClick = { onExpandedChange(true) }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            containerColor = t.cardSolid
        ) {
            if (onRequestInstantLasso != null) {
                DropdownMenuItem(
                    text = { Text("即圈即问（松手自动发送）", fontSize = 13.5.sp, color = t.textPrimary) },
                    leadingIcon = {
                        Icon(MonoIcons.InstantAsk, null, tint = t.textPrimary, modifier = Modifier.size(18.dp))
                    },
                    onClick = {
                        onExpandedChange(false)
                        onRequestInstantLasso()
                    }
                )
            }
            if (onRequestAttachLasso != null) {
                DropdownMenuItem(
                    text = { Text("圈画截屏作为附件", fontSize = 13.5.sp, color = t.textPrimary) },
                    leadingIcon = {
                        Icon(MonoIcons.Lasso, null, tint = t.textPrimary, modifier = Modifier.size(18.dp))
                    },
                    onClick = {
                        onExpandedChange(false)
                        onRequestAttachLasso()
                    }
                )
            }
            if (onLaunchCamera != null) {
                DropdownMenuItem(
                    text = { Text("拍照提问", fontSize = 13.5.sp, color = t.textPrimary) },
                    leadingIcon = {
                        Icon(MonoIcons.Camera, null, tint = t.textPrimary, modifier = Modifier.size(18.dp))
                    },
                    onClick = {
                        onExpandedChange(false)
                        onLaunchCamera()
                    }
                )
            }
            if (onLaunchGallery != null) {
                DropdownMenuItem(
                    text = { Text("从相册选择", fontSize = 13.5.sp, color = t.textPrimary) },
                    leadingIcon = {
                        Icon(MonoIcons.Gallery, null, tint = t.textPrimary, modifier = Modifier.size(18.dp))
                    },
                    onClick = {
                        onExpandedChange(false)
                        onLaunchGallery()
                    }
                )
            }
        }
    }
}

/**
 * 对话单条消息排版（对标 `apple-ref.jpg` 左半边）：
 * - 用户：靠右对齐中性圆角气泡（深灰 `#262629` / 浅灰 `#E9E9EE`），图片紧贴上方
 * - AI：靠左对齐**无气泡纯文本**，宽行距舒适易读
 * - 错误：内嵌小号灰红文字 + 小图标，不用大红框
 */
@Composable
private fun AppleChatMessageItem(
    msg: AiChatMessage,
    t: WideTokens,
    compact: Boolean
) {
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

    if (msg.isUser) {
        val maxBubbleWidth = if (compact) 252.dp else 520.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            // 图文合一放进同一个中性圆角用户气泡，杜绝孤立亮块堆叠
            Column(
                modifier = Modifier
                    .widthIn(max = maxBubbleWidth)
                    .clip(RoundedCornerShape(18.dp))
                    .background(t.userBubbleBg)
                    .padding(
                        horizontal = if (bitmaps.isNotEmpty()) 9.dp else if (compact) 14.dp else 16.dp,
                        vertical = if (bitmaps.isNotEmpty()) 9.dp else if (compact) 9.dp else 10.dp
                    ),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (bitmaps.isNotEmpty()) {
                    if (bitmaps.size == 1) {
                        Image(
                            bitmap = bitmaps[0],
                            contentDescription = "提问图片",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .widthIn(max = if (compact) 220.dp else 280.dp)
                                .heightIn(max = if (compact) 136.dp else 200.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(bitmaps.size) { idx ->
                                Image(
                                    bitmap = bitmaps[idx],
                                    contentDescription = "提问图片",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = if (compact) 84.dp else 112.dp, height = if (compact) 66.dp else 86.dp)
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
                            fontSize = if (compact) 14.sp else 15.sp,
                            lineHeight = if (compact) 20.sp else 22.sp,
                            color = t.userBubbleText,
                            modifier = if (bitmaps.isNotEmpty()) Modifier.padding(horizontal = 4.dp) else Modifier
                        )
                    }
                }
            }
        }
    } else {
        // AI 回复：无气泡、无外框，直接排版在纯净背景上
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!msg.reasoning.isNullOrBlank()) {
                var showReasoning by remember(msg.id) { mutableStateOf(false) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showReasoning = !showReasoning }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (showReasoning) "▾" else "▸",
                            fontSize = 13.sp,
                            color = t.textMuted
                        )
                        Text(
                            text = "深度思考",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = t.textSecondary
                        )
                    }
                    if (showReasoning) {
                        SelectionContainer {
                            Text(
                                text = msg.reasoning.trim(),
                                fontSize = if (compact) 12.sp else 13.sp,
                                lineHeight = if (compact) 18.sp else 20.sp,
                                color = t.textSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(t.cardSolid)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
            if (msg.content.isNotBlank()) {
                AiMathMarkdown(
                    markdown = msg.content,
                    color = t.textPrimary,
                    compact = compact
                )
            }
            if (!msg.error.isNullOrBlank()) {
                AppleInlineNotice(
                    text = msg.error,
                    icon = MonoIcons.Warning,
                    isError = true
                )
            }
        }
    }
}

internal fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? = runCatching {
    val bytes = Base64.decode(base64, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()

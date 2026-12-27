package com.bistu.allthebistu.ui.wide

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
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
import com.bistu.allthebistu.data.ai.AiStreamControl
import com.bistu.allthebistu.data.ai.AiThinking
import com.bistu.allthebistu.data.ai.buildStoppedAssistantReply
import com.bistu.allthebistu.data.prefs.AppSettings
import com.bistu.allthebistu.ui.components.SmallLineLoadingIndicator
import com.bistu.allthebistu.ui.icons.MonoIcons
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val MAIN_AI_SUGGESTIONS = emptyList<String>()

/** 仅独立「AI 提问」页使用的很淡冷白背景渐变（不影响其他宽屏页面） */
internal val WIDE_AI_CHAT_LIGHT_BG_ARGB: LongArray =
    longArrayOf(0xFFF7FBFF, 0xFFFCFAFF, 0xFFF6FCFF)
private val WIDE_AI_CHAT_LIGHT_BG_COLORS: List<Color> =
    WIDE_AI_CHAT_LIGHT_BG_ARGB.map { Color(it) }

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
 * - 底部一条悬浮轻透磨砂输入胶囊
 */
/** 独立「AI 提问」页整屏背景（由 MainActivity 铺在最外层，覆盖底部导航栏区域与侧栏底部） */
@Composable
internal fun WideAiChatBackdrop(modifier: Modifier = Modifier) {
    val t = rememberWideTokens()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (t.isDark) SolidColor(t.pageBg)
                else Brush.verticalGradient(colors = WIDE_AI_CHAT_LIGHT_BG_COLORS)
            )
    )
}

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
    var activeStreamControl by remember { mutableStateOf<AiStreamControl?>(null) }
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

    val providerIndex = remember(settings.aiBaseUrl, settings.aiModel) {
        val exact = AiProviders.matchOf(settings.aiConfig)
        if (AiProviders.ALL[exact].models.isNotEmpty()) {
            exact
        } else {
            val base = AiConfig.sanitizeBaseUrl(settings.aiConfig.baseUrl)
            AiProviders.ALL.indexOfFirst { it.models.isNotEmpty() && it.baseUrl == base }
                .takeIf { it >= 0 } ?: exact
        }
    }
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

        val assistantId = AiChatMessage.newMessageId()
        val replyContent = StringBuilder()
        val replyReasoning = StringBuilder()
        val control = AiStreamControl()
        activeStreamControl = control

        sending = true
        scope.launch {
            try {
                targetStore.save(afterUser)
                val trimmed = AiChatHistoryTrimmer.trim(afterUser)

                suspend fun publishStreaming() {
                    if (control.isStopRequested) return
                    val contentNow = replyContent.toString()
                    val reasoningNow = replyReasoning.toString()
                    withContext(Dispatchers.Main.immediate) {
                        if (currentConvId == targetConvId && !control.isStopRequested) {
                            messages = afterUser + AiChatMessage(
                                id = assistantId,
                                role = AiChatMessage.ROLE_ASSISTANT,
                                content = contentNow,
                                reasoning = reasoningNow.takeIf { it.isNotBlank() }
                            )
                        }
                    }
                }

                val result = AiClient.chatMessages(
                    config = settings.aiConfig,
                    messages = trimmed,
                    system = null,
                    modelOverride = selectedModel,
                    thinking = thinkingLevel,
                    onReasoningDelta = { delta ->
                        if (!control.isStopRequested) {
                            replyReasoning.append(delta)
                            publishStreaming()
                        }
                    },
                    onContentDelta = { delta ->
                        if (!control.isStopRequested) {
                            replyContent.append(delta)
                            publishStreaming()
                        }
                    },
                    onCall = { call -> control.attach(call) }
                )
                val next = if (control.isStopRequested) {
                    buildStoppedAssistantReply(
                        base = afterUser,
                        assistantId = assistantId,
                        content = replyContent.toString(),
                        reasoning = replyReasoning.toString()
                    )
                } else when (result) {
                    is AiResult.Ok -> afterUser + AiChatMessage(
                        id = assistantId,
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
                            id = assistantId,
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
                if (activeStreamControl === control) activeStreamControl = null
                sending = false
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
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
                thinkingLabel = "思考中",
                inputText = inputText,
                onInputChange = { inputText = it },
                onSend = { sendText() },
                onStop = { activeStreamControl?.stop() },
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
 * - 底部一条悬浮轻透磨砂输入胶囊（圆形 + 菜单 / 无框输入 / 圆形上箭头发送）
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiChatPanel(
    messages: List<AiChatMessage>,
    sending: Boolean,
    thinkingLabel: String = "思考中",
    inputText: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: (() -> Unit)? = null,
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

    val streamingMessageId = if (sending) {
        messages.lastOrNull()?.takeIf { !it.isUser }?.id
    } else {
        null
    }

    val density = androidx.compose.ui.platform.LocalDensity.current
    val nearBottomThresholdPx = remember(density) { with(density) { 72.dp.toPx().toInt() } }
    // 用户是否主动跟随底部：只有手动拖回底部、新发送或点「跳到底部」才重新开启；
    // 用户上滑/惯性滑动期间暂停自动追底，避免和手势抢滚动。
    var followBottom by remember { mutableStateOf(true) }
    var lastUserMessageId by remember { mutableStateOf<String?>(null) }
    var dragActive by remember { mutableStateOf(false) }
    var userScrollSession by remember { mutableStateOf(false) }

    fun currentIsNearBottom(): Boolean {
        val info = listState.layoutInfo
        val lastVisible = info.visibleItemsInfo.lastOrNull()
        return AiChatScrollPolicy.isNearBottom(
            lastVisibleItemIndex = lastVisible?.index ?: -1,
            lastVisibleItemOffset = lastVisible?.offset ?: 0,
            lastVisibleItemSize = lastVisible?.size ?: 0,
            viewportEndOffset = info.viewportEndOffset,
            totalItemsCount = info.totalItemsCount,
            thresholdPx = nearBottomThresholdPx,
            afterContentPadding = info.afterContentPadding
        )
    }

    suspend fun scrollToTrueBottom(animated: Boolean) {
        val info = listState.layoutInfo
        val total = info.totalItemsCount
        if (total <= 0) return
        val lastVisible = info.visibleItemsInfo.lastOrNull()
        if (lastVisible != null && lastVisible.index >= total - 1) {
            val delta = (lastVisible.offset + lastVisible.size + info.afterContentPadding) - info.viewportEndOffset
            if (delta > 0) {
                if (animated) listState.animateScrollBy(delta.toFloat())
                else listState.scrollBy(delta.toFloat())
            }
        } else {
            // 还没滚到最后一项：直接定位到列表末端（LazyColumn 会钳制到最大滚动位置）
            listState.scrollToItem(index = total - 1, scrollOffset = Int.MAX_VALUE / 2)
        }
    }

    // 只把用户手指拖动 / 惯性滑动当作接管滚动；程序自动追底不算
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    dragActive = true
                    userScrollSession = true
                    // 用户一上手立刻停止追底，避免快速 fling 期间被自动拉回底部
                    followBottom = false
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> dragActive = false
                else -> Unit
            }
        }
    }

    LaunchedEffect(listState, nearBottomThresholdPx) {
        snapshotFlow {
            Triple(listState.isScrollInProgress, dragActive, currentIsNearBottom())
        }.collectLatest { (inProgress, dragging, _) ->
            if (userScrollSession) {
                if (inProgress || dragging) {
                    followBottom = false
                } else {
                    // drag 结束到 fling 启动之间可能有一帧“看似停止”，等稳定后再判定；
                    // 快速上滑 fling 若在等待内恢复会取消本次判定，不会被拉回底部。
                    delay(180)
                    val settled = !listState.isScrollInProgress && !dragActive
                    if (settled) {
                        followBottom = currentIsNearBottom()
                        userScrollSession = false
                    } else {
                        followBottom = false
                    }
                }
            }
        }
    }

    // 布局驱动追底：流式原生 Text 增高、完成后切换 Markdown WebView 高度回调、占位项等
    // 任何布局变化都会重新贴底；用户接管滚动期间严格跳过。
    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()
            ChatListLayoutKey(
                totalItemsCount = info.totalItemsCount,
                lastIndex = last?.index ?: -1,
                lastOffset = last?.offset ?: 0,
                lastSize = last?.size ?: 0,
                viewportEndOffset = info.viewportEndOffset,
                afterContentPadding = info.afterContentPadding
            )
        }.collect {
            if (followBottom && !userScrollSession && !listState.isScrollInProgress) {
                scrollToTrueBottom(animated = false)
            }
        }
    }

    // 新发出用户消息：开启跟随并主动滚到底
    LaunchedEffect(messages.size, sending) {
        val latestUser = messages.lastOrNull()?.takeIf { it.isUser }?.id
        val isNewUserSend = latestUser != null && latestUser != lastUserMessageId
        if (isNewUserSend) {
            lastUserMessageId = latestUser
            followBottom = true
            scrollToTrueBottom(animated = true)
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
                                compact = compact,
                                streaming = msg.id == streamingMessageId
                            )
                        }
                    }
                    if (sending && streamingMessageId == null) {
                        item(key = "thinking") {
                            WideEntrance {
                                Row(
                                    modifier = Modifier.padding(start = 2.dp, top = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    SmallLineLoadingIndicator(
                                        color = t.textMuted,
                                        width = 22.dp,
                                        height = 2.5.dp
                                    )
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
                                    (if (compact) Color.Transparent else if (t.isDark) t.pageBg else Color(WIDE_AI_CHAT_LIGHT_BG_ARGB[0])),
                                    Color.Transparent
                                )
                            )
                        )
                )
                // 一键到底：不在底部时悬浮在右下角，点一下回到底部并恢复自动跟随
                val canScrollForward by remember { derivedStateOf { listState.canScrollForward } }
                if (messages.isNotEmpty() && canScrollForward) {
                    val scope = rememberCoroutineScope()
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 10.dp, bottom = 12.dp)
                            .shadow(8.dp, CircleShape, clip = false)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(t.cardSolid.copy(alpha = if (t.isDark) 0.94f else 0.97f))
                            .border(0.75.dp, t.cardBorder, CircleShape)
                            .clickable {
                                followBottom = true
                                scope.launch { scrollToTrueBottom(animated = true) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = MonoIcons.ChevronDown,
                            contentDescription = "跳到底部",
                            tint = t.textPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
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

        // ── 底部悬浮轻透磨砂输入胶囊（严格对标 apple-ref.jpg）──
        val hasMenuActions = onLaunchCamera != null || onLaunchGallery != null ||
            onRequestInstantLasso != null || onRequestAttachLasso != null
        val canSend = !sending && (inputText.isNotBlank() || pendingAttachments.isNotEmpty())
        val hasModelPicker = selectedModel != null && onModelSelect != null

        if (hasModelPicker) {
            // DSH 风格输入框：扁平深色圆角卡片，上行输入，下行左侧 +、右侧模型/思考与发送
            val composerShape = RoundedCornerShape(22.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .appleGlass(t = t, shape = composerShape, elevated = true),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp, max = 120.dp)
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputChange,
                        enabled = !sending,
                        textStyle = TextStyle(
                            fontSize = if (compact) 14.sp else 15.5.sp,
                            lineHeight = if (compact) 20.sp else 22.sp,
                            color = t.textPrimary
                        ),
                        cursorBrush = SolidColor(t.accent),
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (inputText.isEmpty()) {
                                Text(
                                    text = placeholderText,
                                    fontSize = if (compact) 14.sp else 15.5.sp,
                                    color = t.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            inner()
                        }
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                            size = 34.dp,
                            iconSize = 16.dp,
                            onClick = onRequestInstantLasso
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    // 统一模型 + 推理等级选择器（1:1 复刻示例：底栏 [模型名 + 彩色等级 + ⌄]，点开浮层含模型行与发光推理等级滑条）
                    ModelAndEffortPopoverControl(
                        selectedModel = selectedModel,
                        modelProviderName = modelProviderName,
                        availableModels = availableModels,
                        thinkingLevel = thinkingLevel,
                        enabled = !sending,
                        t = t,
                        onModelSelect = onModelSelect,
                        onThinkingSelect = onThinkingSelect
                    )

                    // DSH 风格圆形发送 / 停止按钮
                    AiComposerSendStopButton(
                        t = t,
                        sending = sending,
                        canSend = canSend,
                        onSend = onSend,
                        onStop = onStop
                    )
                }
            }
        } else {
            // 笔记内 AI：DSH 风格玻璃输入卡片（上行输入、下行左侧 + / 右侧发送）
            val composerShape = RoundedCornerShape(22.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .appleGlass(t = t, shape = composerShape, elevated = true)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp, max = if (compact) 84.dp else 112.dp)
                        .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 2.dp),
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                            size = 34.dp,
                            iconSize = 16.dp,
                            onClick = onRequestInstantLasso
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    // DSH 风格圆形发送 / 停止按钮（与主 AI 页一致，accent / pill 两态）
                    AiComposerSendStopButton(
                        t = t,
                        sending = sending,
                        canSend = canSend,
                        onSend = onSend,
                        onStop = onStop
                    )
                }
            }
        }
    }
}

/** 发送键：空闲时显示发送箭头（可发送才点亮），AI 输出中临时变为停止键（点击中止生成） */
@Composable
private fun AiComposerSendStopButton(
    t: WideTokens,
    sending: Boolean,
    canSend: Boolean,
    onSend: () -> Unit,
    onStop: (() -> Unit)?
) {
    if (sending) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(t.accent)
                .then(if (onStop != null) Modifier.clickable { onStop() } else Modifier)
                .semantics { contentDescription = "停止生成" },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = MonoIcons.Stop,
                contentDescription = "停止生成",
                tint = t.onAccent,
                modifier = Modifier.size(17.dp)
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (canSend) t.accent else t.pill)
                .then(if (canSend) Modifier.clickable(onClick = onSend) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = MonoIcons.Send,
                contentDescription = "发送",
                tint = if (canSend) t.onAccent else t.textMuted,
                modifier = Modifier.size(17.dp)
            )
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
    compact: Boolean,
    streaming: Boolean = false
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
                val reasoningPending = streaming && msg.content.isBlank()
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
                        if (reasoningPending) {
                            SmallLineLoadingIndicator(
                                color = t.textMuted,
                                width = 18.dp,
                                height = 2.5.dp
                            )
                        }
                        Text(
                            text = if (reasoningPending) "深度思考中" else "深度思考",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = t.textSecondary
                        )
                    }
                    if (showReasoning) {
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
            if (msg.content.isNotBlank()) {
                if (streaming) {
                    // 流式输出期间不要每个 token 重载 WebView / 重置估算高度：
                    // 直接用原生 Text 逐字渲染，避免高度反复伸缩造成列表跳动和延迟显示。
                    Text(
                        text = msg.content,
                        fontSize = if (compact) 14.sp else 15.sp,
                        lineHeight = if (compact) 21.5.sp else 23.sp,
                        color = t.textPrimary,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    AiMathMarkdown(
                        markdown = msg.content,
                        color = t.textPrimary,
                        compact = compact
                    )
                }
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

private fun effortDisplayLabel(level: String?): String = when (AiThinking.sanitize(level)) {
    AiThinking.OFF -> "Off"
    AiThinking.LOW -> "Low"
    AiThinking.HIGH -> "High"
    AiThinking.MAX -> "Max"
    else -> "High"
}

private fun effortAccentColor(level: String?, isDark: Boolean): Color = when (AiThinking.sanitize(level)) {
    AiThinking.OFF -> if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
    AiThinking.LOW -> Color(0xFF4D93F8)
    AiThinking.HIGH -> Color(0xFF6C77F7)
    AiThinking.MAX -> Color(0xFF8B5CF6)
    else -> Color(0xFF6C77F7)
}

private data class StarParticle(
    val yFrac: Float,
    val phase: Float,
    val brightness: Float,
    val durationSec: Float
)

private fun starHash01(index: Int, salt: Int): Float {
    val value = ((index + 1).toLong() * salt.toLong() * 2654435761L) and 0xFFFFFFFFL
    return (((value ushr 8) % 1000L).toFloat()) / 1000f
}

/**
 * 与 dsh-codex-effort-slider 2.0.4 完全一致的 22 颗低差异黄金比星空粒子表：
 * 相位按黄金比铺开、相位相邻粒子纵向至少间隔 3 槽，每颗亮度/大小与横穿时长略有错峰。
 */
private val EFFORT_STAR_PARTICLES: List<StarParticle> = run {
    val count = 22
    val golden = 0.6180339887498949
    val phases = DoubleArray(count) { i -> ((i + 1) * golden) % 1.0 }
    val byPhase = (0 until count).sortedBy { phases[it] }
    var slots: List<Int>? = null
    for (salt in 71 until 4000) {
        val candidate = (0 until count).sortedWith { a, b ->
            val ha = starHash01(a, salt)
            val hb = starHash01(b, salt)
            if (ha == hb) a.compareTo(b) else ha.compareTo(hb)
        }
        var ok = true
        for (k in 1 until count) {
            if (kotlin.math.abs(candidate[k] - candidate[k - 1]) < 3) {
                ok = false
                break
            }
        }
        if (ok) {
            slots = candidate
            break
        }
    }
    val finalSlots = slots ?: List(count) { (it * 5) % count }
    val yFracs = FloatArray(count)
    for (rank in 0 until count) {
        yFracs[byPhase[rank]] = (0.08f + (finalSlots[rank].toFloat() / (count - 1)) * 0.84f)
    }
    List(count) { i ->
        val b = 0.5f + 0.5f * starHash01(i, 61)
        val spread = 0.92f + 0.16f * starHash01(i, 29)
        val jitter = starHash01(i, 53) * 0.03f
        StarParticle(
            yFrac = yFracs[i],
            phase = ((phases[i].toFloat() + jitter) % 1f),
            brightness = b,
            durationSec = 2.0f * spread
        )
    }
}

private fun lerpColorRgb(from: Color, to: Color, t: Float): Color {
    val k = t.coerceIn(0f, 1f)
    return Color(
        red = from.red + (to.red - from.red) * k,
        green = from.green + (to.green - from.green) * k,
        blue = from.blue + (to.blue - from.blue) * k,
        alpha = 1f
    )
}

private fun effortEnergyFor(pct: Float): Float =
    ((pct.coerceIn(0f, 1f) - (1f / 3f)) / (2f / 3f)).coerceIn(0f, 1f)

private fun effortSpeedFor(pct: Float): Float =
    (3f * pct.coerceIn(0f, 1f) - 1f).coerceIn(0.55f, 2.0f)

private fun effortFillEndColor(pct: Float): Color {
    val p = pct.coerceIn(0f, 1f)
    val cBlue = Color(0xFF4D93F8)
    val cViolet = Color(0xFF9333EA)
    val cDeep = Color(0xFF4C1D95)
    return when {
        p <= 1f / 3f -> cBlue
        p <= 2f / 3f -> lerpColorRgb(cBlue, cViolet, (p - 1f / 3f) / (1f / 3f))
        else -> lerpColorRgb(cViolet, cDeep, (p - 2f / 3f) / (1f / 3f))
    }
}

private data class ModelDisplayInfo(
    val name: String,
    val badge: String? = null
)

/** 模型 ID → DSH 风格展示名与可选版本徽标 */
private fun modelDisplay(id: String): ModelDisplayInfo {
    val preset = mapOf(
        "deepseek-flash" to ModelDisplayInfo("DeepSeek-V4.1-Flash", "1214"),
        "deepseek-v4.1-flash" to ModelDisplayInfo("DeepSeek-V4.1-Flash", "1214"),
        "deepseek-v4.1-flash-fast" to ModelDisplayInfo("DeepSeek-V4.1-Flash-Fast"),
        "deepseek-v4-pro" to ModelDisplayInfo("DeepSeek-V4-Pro"),
        "glm-5.4" to ModelDisplayInfo("GLM-5.4"),
        "glm-5.3" to ModelDisplayInfo("GLM-5.3"),
        "glm-5.3-flash" to ModelDisplayInfo("GLM-5.3-Flash"),
        "kimi-k3.1-pro" to ModelDisplayInfo("Kimi-K3.1-Pro"),
        "kimi-k3" to ModelDisplayInfo("Kimi-K3"),
        "mimo-v2.6-pro" to ModelDisplayInfo("MiMo-V2.6-Pro"),
        "mimo-v2.6-flash" to ModelDisplayInfo("MiMo-V2.6-Flash"),
        "minimax-m4" to ModelDisplayInfo("MiniMax-M4"),
        "minimax-m3.1-flash" to ModelDisplayInfo("MiniMax-M3.1-Flash"),
        "longcat-2.5" to ModelDisplayInfo("LongCat-2.5"),
        "step-5" to ModelDisplayInfo("Step-5"),
        "hy4" to ModelDisplayInfo("Hy4"),
        "qwen-plus" to ModelDisplayInfo("Qwen-Plus"),
        "qwen-turbo" to ModelDisplayInfo("Qwen-Turbo"),
        "qwen-max" to ModelDisplayInfo("Qwen-Max"),
        "qwen-long" to ModelDisplayInfo("Qwen-Long")
    )
    preset[id]?.let { return it }
    val pretty = id.split("-").joinToString("-") { part ->
        part.replaceFirstChar { ch -> ch.uppercaseChar() }
    }
    return ModelDisplayInfo(pretty)
}

/**
 * 1:1 复刻示例图：
 * - 收起态：输入框右下角「模型名 + 彩色推理等级(Off/Low/High/Max) + ⌄」
 * - 展开态：上方弹出深色圆角卡片，上栏「模型  <当前模型> ›」，下栏带彩色描边的「推理等级  <等级> ›」+ 粗圆角发光粒子滑条与白色圆角方钮
 */
@Composable
private fun ModelAndEffortPopoverControl(
    selectedModel: String,
    modelProviderName: String? = null,
    availableModels: List<String>,
    thinkingLevel: String?,
    enabled: Boolean,
    t: WideTokens,
    onModelSelect: ((String) -> Unit)?,
    onThinkingSelect: ((String) -> Unit)?
) {
    var popoverOpen by remember { mutableStateOf(false) }
    var pickingModel by remember { mutableStateOf(false) }
    var modelQuery by remember { mutableStateOf("") }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val tierColor = effortAccentColor(thinkingLevel, t.isDark)
    val tierLabel = effortDisplayLabel(thinkingLevel)
    val selectedInfo = modelDisplay(selectedModel)

    Box {
        // 底栏统一触发器（例如：deepseek-flash  High  ⌄）
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = enabled) {
                    pickingModel = false
                    popoverOpen = !popoverOpen
                }
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .semantics {
                    contentDescription = if (thinkingLevel != null) {
                        "$selectedModel 推理等级 $tierLabel"
                    } else {
                        selectedModel
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selectedInfo.badge != null) {
                Text(
                    text = selectedInfo.badge,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (t.isDark) Color(0xFF6EA8FF) else t.accentText,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (t.isDark) Color(0xFF1E2C45) else t.accentSoft)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            Text(
                text = selectedInfo.name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Normal,
                color = t.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 190.dp)
            )
            if (thinkingLevel != null && onThinkingSelect != null) {
                Text(
                    text = tierLabel,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = tierColor,
                    maxLines = 1
                )
            }
            Text(
                text = if (popoverOpen) "⌃" else "⌄",
                fontSize = 12.sp,
                color = t.textMuted
            )
        }

        if (popoverOpen) {
            val yOffsetPx = with(density) { (-46).dp.roundToPx() }
            val xOffsetPx = with(density) { 8.dp.roundToPx() }
            Popup(
                alignment = Alignment.BottomEnd,
                offset = IntOffset(x = xOffsetPx, y = yOffsetPx),
                onDismissRequest = {
                    popoverOpen = false
                    pickingModel = false
                },
                properties = PopupProperties(focusable = true)
            ) {
                val outerShape = RoundedCornerShape(18.dp)
                val outerBg = if (t.isDark) Color(0xFF232327) else Color(0xFFFFFFFF)
                val outerBorder = if (t.isDark) Color.White.copy(alpha = 0.11f) else t.cardBorder
                Column(
                    modifier = Modifier
                        .width(304.dp)
                        .shadow(20.dp, outerShape, clip = false)
                        .clip(outerShape)
                        .background(outerBg)
                        .border(1.dp, outerBorder, outerShape)
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (pickingModel) {
                        // DSH 模型选择浮层：搜索 + 分组标题 + 展示名/徽标 + 选中对勾 + 细滚动条
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, end = 8.dp, top = 3.dp, bottom = 1.dp)
                            ) {
                                BasicTextField(
                                    value = modelQuery,
                                    onValueChange = { modelQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(fontSize = 14.5.sp, color = t.textPrimary),
                                    cursorBrush = SolidColor(t.accent),
                                    modifier = Modifier.fillMaxWidth(),
                                    decorationBox = { inner ->
                                        if (modelQuery.isEmpty()) {
                                            Text(
                                                text = "搜索模型...",
                                                fontSize = 14.5.sp,
                                                color = t.textMuted,
                                                maxLines = 1
                                            )
                                        }
                                        inner()
                                    }
                                )
                            }
                            val filteredModels = availableModels.filter { id ->
                                if (modelQuery.isBlank()) true else {
                                    val info = modelDisplay(id)
                                    info.name.contains(modelQuery.trim(), ignoreCase = true) ||
                                        id.contains(modelQuery.trim(), ignoreCase = true)
                                }
                            }
                            val scrollState = rememberScrollState()
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 350.dp)
                            ) {
                                val viewportHeight = maxHeight
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(scrollState)
                                        .padding(bottom = 4.dp)
                                ) {
                                    if (filteredModels.isEmpty()) {
                                        Text(
                                            text = "没有找到匹配的模型",
                                            fontSize = 13.sp,
                                            color = t.textMuted,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                        )
                                    } else {
                                        val groupTitle = when (val p = modelProviderName) {
                                            null, "" -> "模型"
                                            "DeepSeek" -> "DeepSeek 账号"
                                            else -> p
                                        }
                                        Text(
                                            text = groupTitle,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = t.textMuted,
                                            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 1.dp, bottom = 1.dp)
                                        )
                                        filteredModels.forEach { id ->
                                            val info = modelDisplay(id)
                                            val active = id == selectedModel
                                            val rowBg = when {
                                                active && t.isDark -> Color(0xFF2E2E32)
                                                active -> Color(0xFFECECEF)
                                                else -> Color.Transparent
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 1.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(rowBg)
                                                    .clickable {
                                                        onModelSelect?.invoke(id)
                                                        modelQuery = ""
                                                        pickingModel = false
                                                        popoverOpen = false
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = info.name,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = t.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (info.badge != null) {
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = info.badge,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (t.isDark) Color(0xFF6EA8FF) else t.accentText,
                                                        maxLines = 1,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .background(if (t.isDark) Color(0xFF1E2C45) else t.accentSoft)
                                                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                                    )
                                                }
                                                if (active) {
                                                    Spacer(Modifier.width(7.dp))
                                                    Icon(
                                                        imageVector = MonoIcons.Check,
                                                        contentDescription = "当前模型",
                                                        tint = if (t.isDark) Color(0xFFE5E5EA) else t.textSecondary,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (scrollState.maxValue > 0) {
                                    val totalDp = with(density) { scrollState.maxValue.toDp() } + viewportHeight
                                    val thumbHeight = (viewportHeight * (viewportHeight / totalDp)).coerceAtLeast(36.dp)
                                    val progress = scrollState.value.toFloat() / scrollState.maxValue
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 4.dp, end = 4.dp)
                                            .offset(y = (viewportHeight - thumbHeight) * progress)
                                            .width(3.5.dp)
                                            .height(thumbHeight)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(
                                                if (t.isDark) Color.White.copy(alpha = 0.28f)
                                                else Color.Black.copy(alpha = 0.20f)
                                            )
                                    )
                                }
                            }
                        }
                    } else {
                        // 上栏：模型行（左「模型」，右「模型名 ›」）
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    modelQuery = ""
                                    pickingModel = true
                                }
                                .padding(horizontal = 7.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "模型",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = t.textPrimary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = selectedInfo.name,
                                fontSize = 13.5.sp,
                                color = t.textSecondary,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(3.dp))
                            Icon(
                                imageVector = MonoIcons.ChevronRight,
                                contentDescription = null,
                                tint = t.textMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        // 下栏：带当前等级彩色描边的「推理等级」子卡片 + 发光粒子滑条
                        if (thinkingLevel != null && onThinkingSelect != null) {
                            val subShape = RoundedCornerShape(14.dp)
                            val isOff = AiThinking.sanitize(thinkingLevel) == AiThinking.OFF
                            val subBg = if (t.isDark) Color(0xFF1E1E22) else t.pill.copy(alpha = 0.55f)
                            val subBorder = tierColor.copy(alpha = if (isOff) 0.35f else 0.72f)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(subShape)
                                    .background(subBg)
                                    .border(1.2.dp, subBorder, subShape)
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val entries = AiThinking.ALL
                                            val idx = entries.indexOfFirst { it.second == thinkingLevel }
                                                .takeIf { it >= 0 } ?: 0
                                            onThinkingSelect(entries[(idx + 1) % entries.size].second)
                                        },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "推理等级",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = t.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = tierLabel,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = tierColor
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Icon(
                                        imageVector = MonoIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = t.textMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                EffortSparkleSlider(
                                    thinkingLevel = thinkingLevel,
                                    t = t,
                                    onSelect = onThinkingSelect
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 1:1 复刻 dsh-codex-effort-slider 2.0.4 的粗圆角发光粒子推理等级滑条：
 * - 蓝(#4D93F8) → 紫(#9333EA) → 深紫(#4C1D95) 连续渐变 + 最高档紫色星云能量层
 * - 22 颗黄金比星尘粒子从右向左连续横穿流动（速度随档位 0.55×~2× 平滑变化，单调时间积分绝不回退）
 * - 2.4s 周期斜向白色扫光 + 白色圆角方钮，支持点击跳转与连续跟手拖动
 */
@Composable
private fun EffortSparkleSlider(
    thinkingLevel: String,
    t: WideTokens,
    onSelect: (String) -> Unit
) {
    val entries = AiThinking.ALL
    val lastIdx = (entries.size - 1).coerceAtLeast(1)
    val currentIndex = entries.indexOfFirst { it.second == thinkingLevel }
        .takeIf { it >= 0 } ?: entries.indexOfFirst { it.second == AiThinking.DEFAULT }.coerceAtLeast(0)
    val targetFraction = currentIndex.toFloat() / lastIdx.toFloat()

    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val snappedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 520f),
        label = "effortSparkleThumb"
    )
    val liveFraction = dragFraction ?: snappedFraction
    val energy = effortEnergyFor(liveFraction)
    val speedFactor = effortSpeedFor(liveFraction)

    // 单调累加的星尘时间积分器（对应原版 playbackRate 缩放，调速时粒子相位连续、绝不回退）
    var starClockSec by remember { mutableFloatStateOf(0f) }
    var sweepClockSec by remember { mutableFloatStateOf(0f) }
    val latestSpeed by rememberUpdatedState(speedFactor)
    val latestEnergy by rememberUpdatedState(energy)
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                    if (latestEnergy > 0.001f) {
                        starClockSec += dt * latestSpeed
                        sweepClockSec = (sweepClockSec + dt) % 2.4f
                    }
                }
                lastNanos = now
            }
        }
    }

    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestLevel by rememberUpdatedState(thinkingLevel)
    val isOff = liveFraction < 0.05f
    val trackBorderColor = effortAccentColor(thinkingLevel, t.isDark).copy(alpha = if (isOff) 0.25f else 0.48f)

    fun fracAt(x: Float, width: Float, thumbWidthPx: Float): Float {
        val usable = (width - thumbWidthPx).coerceAtLeast(1f)
        return ((x - thumbWidthPx / 2f) / usable).coerceIn(0f, 1f)
    }

    fun commitFraction(frac: Float) {
        val idx = kotlin.math.round(frac * lastIdx).toInt().coerceIn(0, lastIdx)
        val value = entries[idx].second
        if (value != latestLevel) latestOnSelect(value)
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .semantics {
                contentDescription = "推理等级滑条 ${effortDisplayLabel(thinkingLevel)}"
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    commitFraction(fracAt(offset.x, size.width.toFloat(), 36.dp.toPx()))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val f = fracAt(offset.x, size.width.toFloat(), 36.dp.toPx())
                        dragFraction = f
                        commitFraction(f)
                    },
                    onDragEnd = {
                        dragFraction?.let { commitFraction(it) }
                        dragFraction = null
                    },
                    onDragCancel = {
                        dragFraction = null
                    }
                ) { change, _ ->
                    change.consume()
                    val f = fracAt(change.position.x, size.width.toFloat(), 36.dp.toPx())
                    dragFraction = f
                    commitFraction(f)
                }
            }
    ) {
        val trackRadius = 14.dp.toPx()
        val thumbW = 36.dp.toPx()
        val thumbH = size.height
        val thumbRadius = 13.dp.toPx()
        val maxThumbLeft = (size.width - thumbW).coerceAtLeast(0f)
        val thumbLeft = maxThumbLeft * liveFraction
        val fillRight = (thumbLeft + thumbW * 0.65f).coerceIn(0f, size.width)

        val trackPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(Offset.Zero, size),
                    cornerRadius = CornerRadius(trackRadius, trackRadius)
                )
            )
        }

        // 1) 轨道底色
        drawRoundRect(
            color = if (t.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f),
            cornerRadius = CornerRadius(trackRadius, trackRadius)
        )

        // 2) 裁剪到圆角轨道内部绘制蓝→紫渐变、能量星云层、扫光与 22 颗流动星尘粒子
        clipPath(trackPath) {
            if (fillRight > 1f) {
                // 基础填充：左端恒蓝(#4D93F8) → 右端随位置蓝→紫→深紫
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF4D93F8), effortFillEndColor(liveFraction)),
                        startX = 0f,
                        endX = fillRight.coerceAtLeast(1f)
                    ),
                    topLeft = Offset.Zero,
                    size = Size(fillRight, size.height)
                )

                // 能量星云层（High 档 0.5 透明度渐入，Max 档 1.0 全亮）
                if (energy > 0.001f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.00f to Color(0xFF3B1178).copy(alpha = energy),
                                0.30f to Color(0xFF6D28D9).copy(alpha = energy),
                                0.62f to Color(0xFF9333EA).copy(alpha = energy),
                                1.00f to Color(0xFFC084FC).copy(alpha = energy)
                            ),
                            startX = 0f,
                            endX = fillRight.coerceAtLeast(1f)
                        ),
                        topLeft = Offset.Zero,
                        size = Size(fillRight, size.height)
                    )

                    // 2.4s 周期右→左斜向扫光（.ces-energy__sweep）
                    val sweepProgress = sweepClockSec / 2.4f
                    val sweepCenter = size.width * (1.3f - 1.6f * sweepProgress)
                    val sweepHalf = size.width * 0.28f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.28f * energy),
                                Color.Transparent
                            ),
                            start = Offset(sweepCenter - sweepHalf, 0f),
                            end = Offset(sweepCenter + sweepHalf, size.height)
                        ),
                        topLeft = Offset.Zero,
                        size = Size(fillRight, size.height)
                    )

                    // 22 颗黄金比星尘粒子（从右向左连续横穿，两端 6% 柔和淡入淡出）
                    val visibleCount = kotlin.math.round(energy * EFFORT_STAR_PARTICLES.size).toInt()
                        .coerceIn(0, EFFORT_STAR_PARTICLES.size)
                    val layerAlpha = 0.6f + 0.4f * energy
                    val starColor = if (t.isDark) Color(0xFFF5F3FF) else Color.White
                    val glowColor = if (t.isDark) Color(0xFFD8B4FE) else Color.White

                    for (i in 0 until visibleCount) {
                        val sp = EFFORT_STAR_PARTICLES[i]
                        val p = ((starClockSec / sp.durationSec) + sp.phase) % 1f
                        val edgeFade = when {
                            p < 0.06f -> p / 0.06f
                            p > 0.94f -> (1f - p) / 0.06f
                            else -> 1f
                        }
                        val x = size.width * (1f - p)
                        if (x > fillRight) continue
                        val y = size.height * sp.yFrac
                        val alpha = (sp.brightness * layerAlpha * edgeFade).coerceIn(0f, 1f)
                        val r = (1.6f * sp.brightness).dp.toPx()

                        drawCircle(
                            color = glowColor.copy(alpha = alpha * 0.42f),
                            radius = r * 2.2f,
                            center = Offset(x, y)
                        )
                        drawCircle(
                            color = starColor.copy(alpha = alpha),
                            radius = r,
                            center = Offset(x, y)
                        )
                    }
                }
            }

            // 3) 4 个档位刻度小圆点
            val dotRadius = 2.0.dp.toPx()
            val cy = size.height / 2f
            for (i in 0..lastIdx) {
                val fx = i.toFloat() / lastIdx.toFloat()
                val cx = thumbW / 2f + maxThumbLeft * fx
                val reached = fx <= liveFraction + 0.01f
                if (!reached) {
                    drawCircle(
                        color = if (t.isDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.22f),
                        radius = dotRadius,
                        center = Offset(cx, cy)
                    )
                } else {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.50f),
                        radius = dotRadius,
                        center = Offset(cx, cy)
                    )
                }
            }
        }

        // 4) 轨道细描边
        drawRoundRect(
            color = trackBorderColor,
            cornerRadius = CornerRadius(trackRadius, trackRadius),
            style = Stroke(width = 1.dp.toPx())
        )

        // 5) 白色圆角方钮（带柔和阴影）
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.24f),
            topLeft = Offset(thumbLeft - 0.5.dp.toPx(), 1.dp.toPx()),
            size = Size(thumbW + 1.dp.toPx(), thumbH),
            cornerRadius = CornerRadius(thumbRadius, thumbRadius)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(thumbLeft, 0f),
            size = Size(thumbW, thumbH),
            cornerRadius = CornerRadius(thumbRadius, thumbRadius)
        )
    }
}

/**
 * AI 聊天列表自动跟随滚动的纯判定逻辑（与 Compose 解耦，便于单测）。
 *
 * 只有当最后一条消息的「真正底部」距离视口底部不超过 [thresholdPx] 时才认为用户在底部附近；
 * 当流式「深度思考」展开且高度超出视口时，用户上翻到思维链中间或顶部时 [distanceToBottom] > [thresholdPx]，
 * 会立即返回 false，停止自动滚动。
 */
internal object AiChatScrollPolicy {
    fun isNearBottom(
        lastVisibleItemIndex: Int,
        lastVisibleItemOffset: Int,
        lastVisibleItemSize: Int,
        viewportEndOffset: Int,
        totalItemsCount: Int,
        thresholdPx: Int,
        afterContentPadding: Int = 0
    ): Boolean {
        if (totalItemsCount <= 0) return true
        if (lastVisibleItemIndex < totalItemsCount - 1) return false
        // 列表底部还有 contentPadding，真实贴底时最后一项底边会停在视口底部上方 afterContentPadding 处
        val itemBottom = lastVisibleItemOffset + lastVisibleItemSize + afterContentPadding
        val distanceToBottom = itemBottom - viewportEndOffset
        return distanceToBottom <= thresholdPx
    }
}

/** LazyColumn 布局指纹：用于在流式 Text 增高 / Markdown 高度回调后重新贴底 */
private data class ChatListLayoutKey(
    val totalItemsCount: Int,
    val lastIndex: Int,
    val lastOffset: Int,
    val lastSize: Int,
    val viewportEndOffset: Int,
    val afterContentPadding: Int
)

internal fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? = runCatching {
    val bytes = Base64.decode(base64, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()

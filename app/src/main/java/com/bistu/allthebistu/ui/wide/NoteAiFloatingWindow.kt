package com.bistu.allthebistu.ui.wide

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.ai.AiAttachmentStore
import com.bistu.allthebistu.data.ai.AiChatHistoryTrimmer
import com.bistu.allthebistu.data.ai.AiChatMessage
import com.bistu.allthebistu.data.ai.AiChatStore
import com.bistu.allthebistu.data.ai.AiClient
import com.bistu.allthebistu.data.ai.AiConfig
import com.bistu.allthebistu.data.ai.AiResult
import com.bistu.allthebistu.data.ai.AiStreamControl
import com.bistu.allthebistu.data.ai.buildStoppedAssistantReply
import com.bistu.allthebistu.data.notes.NoteGeometry
import com.bistu.allthebistu.data.notes.NotePoint
import com.bistu.allthebistu.data.prefs.AppSettings
import com.bistu.allthebistu.ui.icons.MonoIcons
import com.bistu.allthebistu.ui.theme.glassEdge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private val NOTE_AI_SUGGESTIONS = emptyList<String>()

/** 笔记页 AI 面板的三种展示形态 */
internal enum class NoteAiMode {
    CLOSED,
    FLOATING,
    DOCKED_LEFT
}

/** 圈画选区模式：生成附件 vs 即圈即问（松手立即发送） */
internal enum class LassoRequestMode {
    ATTACH_ONLY,
    INSTANT_ASK
}

/**
 * 笔记页 AI 浮窗与左边缘停靠分屏共享的会话控制器。
 * 浮窗 ↔ 停靠切换时消息、输入草稿、待发多图附件 100% 保留。
 */
@Stable
internal class NoteAiSessionController(
    private val context: Context,
    private val store: AiChatStore,
    private val scope: CoroutineScope
) {
    var messages by mutableStateOf<List<AiChatMessage>>(emptyList())
        private set
    var inputText by mutableStateOf("")
    var pendingAttachments by mutableStateOf<List<PendingImageAttachment>>(emptyList())
        private set
    var sending by mutableStateOf(false)
        private set
    var thinkingLabel by mutableStateOf("思考中…")
        private set

    private var loaded = false
    private var streamControl: AiStreamControl? = null

    /** 用户点「停止」：取消当前 SSE Call，保留已生成的部分思考/正文 */
    fun stop() {
        streamControl?.stop()
    }

    fun loadIfNeeded() {
        if (loaded) return
        loaded = true
        scope.launch {
            messages = store.load()
        }
    }

    fun addAttachment(att: PendingImageAttachment) {
        pendingAttachments = (pendingAttachments + att).take(AiAttachmentStore.MAX_IMAGES_PER_MESSAGE)
    }

    fun removeAttachment(att: PendingImageAttachment) {
        pendingAttachments = pendingAttachments.filterNot { it.path == att.path }
        AiAttachmentStore.deleteFileQuietly(att.path)
    }

    fun clearAll() {
        if (sending) return
        messages = emptyList()
        pendingAttachments = emptyList()
        scope.launch {
            store.clear()
            AiAttachmentStore.clearSession(context, AiAttachmentStore.SESSION_NOTE_FLOAT)
        }
        Toast.makeText(context, "已清空笔记 AI 对话与附件", Toast.LENGTH_SHORT).show()
    }

    fun send(
        settings: AppSettings,
        overrideText: String? = null,
        instantAttachment: PendingImageAttachment? = null
    ) {
        if (sending) return
        val isInstant = instantAttachment != null
        val allAttachments = if (instantAttachment != null) {
            (pendingAttachments + instantAttachment).take(AiAttachmentStore.MAX_IMAGES_PER_MESSAGE)
        } else {
            pendingAttachments
        }
        val rawText = (overrideText ?: inputText).trim()
        if (rawText.isEmpty() && allAttachments.isEmpty()) return

        val finalText = rawText

        inputText = ""
        pendingAttachments = emptyList()

        val userMsg = AiChatMessage(
            role = AiChatMessage.ROLE_USER,
            content = finalText,
            imagePaths = allAttachments.map { it.path }
        )
        val afterUser = messages + userMsg
        messages = afterUser

        if (!settings.hasAiKey) {
            val failed = afterUser + AiChatMessage(
                role = AiChatMessage.ROLE_ASSISTANT,
                content = "",
                error = "未配置 API Key，请前往 我的 → AI 与接口 填写"
            )
            messages = failed
            scope.launch { store.save(failed) }
            return
        }

        val assistantId = AiChatMessage.newMessageId()
        val replyContent = StringBuilder()
        val replyReasoning = StringBuilder()
        val control = AiStreamControl()
        streamControl = control

        thinkingLabel = if (isInstant) "已圈选 · 思考中…" else "思考中…"
        sending = true
        scope.launch {
            try {
                store.save(afterUser)
                val trimmed = AiChatHistoryTrimmer.trim(afterUser)

                suspend fun publishStreaming() {
                    if (control.isStopRequested) return
                    val contentNow = replyContent.toString()
                    val reasoningNow = replyReasoning.toString()
                    withContext(Dispatchers.Main.immediate) {
                        messages = afterUser + AiChatMessage(
                            id = assistantId,
                            role = AiChatMessage.ROLE_ASSISTANT,
                            content = contentNow,
                            reasoning = reasoningNow.takeIf { it.isNotBlank() }
                        )
                    }
                }

                val result = AiClient.chatMessages(
                    config = settings.aiConfig,
                    messages = trimmed,
                    system = null,
                    modelOverride = null,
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
                messages = next
                store.save(next)
            } finally {
                if (streamControl === control) streamControl = null
                sending = false
                thinkingLabel = "思考中…"
            }
        }
    }
}

@Composable
internal fun rememberNoteAiSession(): NoteAiSessionController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { AiChatStore(File(context.filesDir, "ai_chat_note_float.json")) }
    val controller = remember(store) { NoteAiSessionController(context, store, scope) }
    LaunchedEffect(controller) { controller.loadIfNeeded() }
    return controller
}

/** 左侧停靠分屏面板宽度：精简至 312dp（约 24.4% 屏宽），把绝大部分面积留给手写画布 */
internal val NOTE_DOCKED_PANEL_WIDTH = 312.dp

/** 左侧停靠分屏 AI 面板与浮窗共用的浅玻璃底/反光渐变色（浅色带淡蓝紫青背景色） */
internal val NOTE_AI_GLASS_LIGHT_ARGB: LongArray =
    longArrayOf(0xFFEDF5FF, 0xFFF8F3FF, 0xFFEDF9FF)
private val NOTE_AI_GLASS_LIGHT_COLORS: List<Color> =
    NOTE_AI_GLASS_LIGHT_ARGB.map { Color(it) }
private val NOTE_AI_GLASS_DARK_COLORS: List<Color> =
    listOf(Color(0xFF171B24), Color(0xFF101218), Color(0xFF161B23))

/**
 * 笔记 AI 问答（左侧停靠边栏 / 浮窗）专用浅玻璃表面：
 * 在轻透白玻璃基础上加一点淡蓝紫青背景色与斜向反光/顶部高光棱线，深色保持可读。
 */
@Composable
internal fun Modifier.noteAiGlassSurface(
    t: WideTokens = rememberWideTokens(),
    shape: Shape
): Modifier = this
    .shadow(
        elevation = if (t.isDark) 22.dp else 16.dp,
        shape = shape,
        clip = false,
        ambientColor = t.cardShadow,
        spotColor = t.cardShadow
    )
    .clip(shape)
    .background(
        Brush.linearGradient(
            colors = if (t.isDark) NOTE_AI_GLASS_DARK_COLORS else NOTE_AI_GLASS_LIGHT_COLORS
        )
    )
    .drawBehind {
        // 左上来光的斜向反光带
        drawRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color.White.copy(alpha = if (t.isDark) 0.14f else 0.55f),
                    0.28f to Color.White.copy(alpha = if (t.isDark) 0.05f else 0.16f),
                    0.56f to Color.Transparent
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width * 0.9f, size.height * 0.55f)
            )
        )
        // 顶部边缘镜面高光
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (t.isDark) 0.10f else 0.30f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = (size.height * 0.16f).coerceAtLeast(1f)
            )
        )
        // 底部轻微环境反射
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = if (t.isDark) 0.04f else 0.15f)
                ),
                start = Offset(0f, size.height * 0.62f),
                end = Offset(size.width, size.height)
            )
        )
    }
    .glassEdge(
        shape = shape,
        topAlpha = if (t.isDark) 0.55f else 0.98f,
        edgeAlpha = if (t.isDark) 0.14f else 0.24f,
        strokeWidth = 0.85.dp
    )

/** 笔记 AI 问答的小按钮玻璃胶囊：高光描边 + 内部细腻玻璃渐变与斜向反光 */
@Composable
internal fun Modifier.noteAiPillGlass(
    t: WideTokens = rememberWideTokens(),
    shape: Shape = CircleShape
): Modifier = this
    .shadow(
        elevation = if (t.isDark) 8.dp else 5.dp,
        shape = shape,
        clip = false,
        ambientColor = t.cardShadow,
        spotColor = t.cardShadow
    )
    .clip(shape)
    .background(
        Brush.verticalGradient(
            if (t.isDark) {
                listOf(Color(0x40FFFFFF), Color(0x22FFFFFF), Color(0x14FFFFFF))
            } else {
                listOf(Color(0xF2FFFFFF), Color(0xCCFFFFFF), Color(0x99EAF6FF))
            }
        )
    )
    .drawBehind {
        // 内部玻璃反光：左上来光斜向亮带 + 顶部细高光
        drawRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color.White.copy(alpha = if (t.isDark) 0.30f else 0.85f),
                    0.45f to Color.White.copy(alpha = if (t.isDark) 0.08f else 0.20f),
                    1f to Color.Transparent
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height * 0.95f)
            )
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (t.isDark) 0.18f else 0.42f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = (size.height * 0.5f).coerceAtLeast(1f)
            )
        )
    }
    .border(
        width = 0.9.dp,
        brush = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (t.isDark) 0.60f else 1f),
                Color.White.copy(alpha = if (t.isDark) 0.16f else 0.45f)
            )
        ),
        shape = shape
    )
    .glassEdge(
        shape = shape,
        topAlpha = if (t.isDark) 0.55f else 1f,
        edgeAlpha = if (t.isDark) 0.14f else 0.25f,
        strokeWidth = 0.6.dp
    )

/** 笔记左侧停靠 AI 边栏与手写画布衔接处的玻璃圆角 */
internal val NOTE_AI_DOCKED_GLASS_SHAPE = RoundedCornerShape(
    topStart = 0.dp,
    topEnd = 24.dp,
    bottomEnd = 24.dp,
    bottomStart = 0.dp
)

/**
 * 轻透磨砂半透明 AI 浮窗：
 * - 圆角 26dp、顶部拖拽胶囊 + 极简无堆砌头部
 * - 向左拖至距左边缘 <= 36dp 触发预览光晕槽，松手丝滑停靠分屏
 */
@Composable
internal fun NoteAiFloatingWindow(
    session: NoteAiSessionController,
    settings: AppSettings,
    onRequestLasso: (LassoRequestMode) -> Unit,
    onDockLeft: () -> Unit,
    onDockPreviewChange: (Boolean) -> Unit,
    onOpenAiSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val density = LocalDensity.current
    var minimized by remember { mutableStateOf(false) }

    val imagePickers = rememberAiImagePickers(
        sessionTag = AiAttachmentStore.SESSION_NOTE_FLOAT,
        currentCount = session.pendingAttachments.size,
        onAttachmentReady = { session.addAttachment(it) }
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val parentWidthPx = with(density) { maxWidth.toPx() }
        val parentHeightPx = with(density) { maxHeight.toPx() }
        val marginPx = with(density) { 14.dp.toPx() }
        val dockTriggerPx = with(density) { 36.dp.toPx() }

        val winWidthDp = if (minimized) 216.dp else 356.dp
        val winHeightDp = if (minimized) 52.dp else 492.dp
        val winWidthPx = with(density) { winWidthDp.toPx() }
        val winHeightPx = with(density) { winHeightDp.toPx() }

        var offsetX by remember {
            mutableFloatStateOf((parentWidthPx - winWidthPx - marginPx * 2).coerceAtLeast(marginPx))
        }
        var offsetY by remember {
            mutableFloatStateOf(with(density) { 82.dp.toPx() })
        }

        val maxX = (parentWidthPx - winWidthPx - marginPx).coerceAtLeast(marginPx)
        val maxY = (parentHeightPx - winHeightPx - marginPx).coerceAtLeast(marginPx)
        val clampedX = offsetX.coerceIn(marginPx, maxX)
        val clampedY = offsetY.coerceIn(marginPx, maxY)
        if (clampedX != offsetX) offsetX = clampedX
        if (clampedY != offsetY) offsetY = clampedY

        val shape = RoundedCornerShape(t.floatRadius)

        Column(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .size(width = winWidthDp, height = winHeightDp)
                .noteAiGlassSurface(t = t, shape = shape)
        ) {
            // ── 顶部可拖动把手与极简头栏 ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(parentWidthPx, parentHeightPx, minimized) {
                        var nearLeft = false
                        detectDragGestures(
                            onDragEnd = {
                                onDockPreviewChange(false)
                                if (nearLeft) onDockLeft()
                                nearLeft = false
                            },
                            onDragCancel = {
                                onDockPreviewChange(false)
                                nearLeft = false
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            val curMaxX = (parentWidthPx - winWidthPx - marginPx).coerceAtLeast(marginPx)
                            val curMaxY = (parentHeightPx - winHeightPx - marginPx).coerceAtLeast(marginPx)
                            offsetX = (offsetX + dragAmount.x).coerceIn(0f, curMaxX)
                            offsetY = (offsetY + dragAmount.y).coerceIn(marginPx, curMaxY)
                            val nowNear = offsetX <= dockTriggerPx
                            if (nowNear != nearLeft) {
                                nearLeft = nowNear
                                onDockPreviewChange(nowNear)
                            }
                        }
                    }
                    .padding(top = 6.dp, start = 14.dp, end = 10.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // iPadOS 风格顶部拖拽小胶囊
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(t.textMuted.copy(alpha = 0.35f))
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "AI 助手",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = t.textPrimary
                    )
                    Spacer(Modifier.weight(1f))
                    Box(modifier = Modifier.noteAiPillGlass(t = t), contentAlignment = Alignment.Center) {
                        AppleCircleButton(
                            icon = MonoIcons.DockLeft,
                            contentDescription = "停靠左侧分屏",
                            size = 32.dp,
                            iconSize = 16.dp,
                            onClick = onDockLeft
                        )
                    }
                    Box(modifier = Modifier.noteAiPillGlass(t = t), contentAlignment = Alignment.Center) {
                        AppleCircleButton(
                            icon = if (minimized) MonoIcons.Expand else MonoIcons.Minimize,
                            contentDescription = if (minimized) "展开浮窗" else "收起浮窗",
                            size = 32.dp,
                            iconSize = 16.dp,
                            onClick = { minimized = !minimized }
                        )
                    }
                    Box(modifier = Modifier.noteAiPillGlass(t = t), contentAlignment = Alignment.Center) {
                        AppleCircleButton(
                            icon = MonoIcons.Delete,
                            contentDescription = "清空对话",
                            enabled = !session.sending && (session.messages.isNotEmpty() || session.pendingAttachments.isNotEmpty()),
                            size = 32.dp,
                            iconSize = 15.dp,
                            onClick = { session.clearAll() }
                        )
                    }
                    Box(modifier = Modifier.noteAiPillGlass(t = t), contentAlignment = Alignment.Center) {
                        AppleCircleButton(
                            icon = MonoIcons.Close,
                            contentDescription = "关闭浮窗",
                            size = 32.dp,
                            iconSize = 16.dp,
                            onClick = onClose
                        )
                    }
                }
            }

            if (!minimized) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                ) {
                    AiChatPanel(
                        messages = session.messages,
                        sending = session.sending,
                        thinkingLabel = session.thinkingLabel,
                        inputText = session.inputText,
                        onInputChange = { session.inputText = it },
                        onSend = { session.send(settings) },
                        onStop = { session.stop() },
                        onSuggestionClick = { session.send(settings, overrideText = it) },
                        suggestions = NOTE_AI_SUGGESTIONS,
                        hasApiKey = settings.hasAiKey,
                        onOpenAiSettings = onOpenAiSettings,
                        compact = true,
                        placeholderText = "发消息…",
                        pendingAttachments = session.pendingAttachments,
                        onRemoveAttachment = { session.removeAttachment(it) },
                        onRedrawLasso = { onRequestLasso(LassoRequestMode.ATTACH_ONLY) },
                        onRequestInstantLasso = null,
                        onRequestAttachLasso = { onRequestLasso(LassoRequestMode.ATTACH_ONLY) },
                        onLaunchCamera = imagePickers.launchCamera,
                        onLaunchGallery = imagePickers.launchGallery
                    )
                }
            }
        }
    }
}

/**
 * 左侧停靠分屏 AI 面板（对标 `apple-ref.jpg` 左半边 iPad ChatGPT）：
 * - 纯黑（深色）/ 系统浅灰（浅色）底色，无外层卡片框、无多余方块按钮行
 * - 顶栏仅留标题 + 模型小字 + 极轻圆形控制钮（恢复浮窗 / 清空 / 收起），右拖 >56dp 也可解除停靠
 */
@Composable
internal fun NoteAiDockedPanel(
    session: NoteAiSessionController,
    settings: AppSettings,
    onRequestLasso: (LassoRequestMode) -> Unit,
    onUndockToFloat: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    panelWidth: Dp = NOTE_DOCKED_PANEL_WIDTH
) {
    val t = rememberWideTokens()
    val density = LocalDensity.current
    val undockThresholdPx = with(density) { 56.dp.toPx() }
    val modelLabel = settings.aiModel.ifBlank {
        settings.aiModel.ifBlank { AiConfig.DEFAULT_MODEL }
    }

    val imagePickers = rememberAiImagePickers(
        sessionTag = AiAttachmentStore.SESSION_NOTE_FLOAT,
        currentCount = session.pendingAttachments.size,
        onAttachmentReady = { session.addAttachment(it) }
    )

    Column(
        modifier = modifier
            .width(panelWidth)
            .fillMaxHeight()
            .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 12.dp)
    ) {
        // ── 极简顶栏（高度 44dp + 顶部 10dp 严格对齐右侧笔记悬浮胶囊的同一水平基线）──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerInput(Unit) {
                    var totalDx = 0f
                    detectDragGestures(
                        onDragStart = { totalDx = 0f },
                        onDragEnd = {
                            if (totalDx > undockThresholdPx) onUndockToFloat()
                            totalDx = 0f
                        },
                        onDragCancel = { totalDx = 0f }
                    ) { change, dragAmount ->
                        change.consume()
                        totalDx += dragAmount.x
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI 助手",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = modelLabel,
                    fontSize = 11.sp,
                    color = t.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(modifier = Modifier.noteAiPillGlass(t = t), contentAlignment = Alignment.Center) {
                    AppleCircleButton(
                        icon = MonoIcons.UndockFloat,
                        contentDescription = "恢复浮窗",
                        size = 32.dp,
                        iconSize = 15.dp,
                        onClick = onUndockToFloat
                    )
                }
                Box(modifier = Modifier.noteAiPillGlass(t = t), contentAlignment = Alignment.Center) {
                    AppleCircleButton(
                        icon = MonoIcons.Delete,
                        contentDescription = "清空对话",
                        enabled = !session.sending && (session.messages.isNotEmpty() || session.pendingAttachments.isNotEmpty()),
                        size = 32.dp,
                        iconSize = 15.dp,
                        onClick = { session.clearAll() }
                    )
                }
                Box(modifier = Modifier.noteAiPillGlass(t = t), contentAlignment = Alignment.Center) {
                    AppleCircleButton(
                        icon = MonoIcons.Close,
                        contentDescription = "收起面板",
                        size = 32.dp,
                        iconSize = 15.dp,
                        onClick = onClose
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AiChatPanel(
                messages = session.messages,
                sending = session.sending,
                thinkingLabel = session.thinkingLabel,
                inputText = session.inputText,
                onInputChange = { session.inputText = it },
                onSend = { session.send(settings) },
                onStop = { session.stop() },
                onSuggestionClick = { session.send(settings, overrideText = it) },
                suggestions = NOTE_AI_SUGGESTIONS,
                hasApiKey = settings.hasAiKey,
                onOpenAiSettings = onOpenAiSettings,
                compact = true,
                placeholderText = "发消息…",
                pendingAttachments = session.pendingAttachments,
                onRemoveAttachment = { session.removeAttachment(it) },
                onRedrawLasso = { onRequestLasso(LassoRequestMode.ATTACH_ONLY) },
                onRequestInstantLasso = null,
                onRequestAttachLasso = { onRequestLasso(LassoRequestMode.ATTACH_ONLY) },
                onLaunchCamera = imagePickers.launchCamera,
                onLaunchGallery = imagePickers.launchGallery
            )
        }
    }
}

/**
 * 极简圈选覆盖层（支持「即圈即问」与「圈画附件」）。
 */
@Composable
internal fun LassoCaptureOverlay(
    screenshot: ImageBitmap,
    mode: LassoRequestMode,
    onCaptured: (PendingImageAttachment) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var lassoPoints by remember { mutableStateOf<List<NotePoint>>(emptyList()) }
    var processing by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            bitmap = screenshot,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(processing) {
                    if (processing) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val pts = mutableListOf(
                            NotePoint(
                                x = (down.position.x / w).coerceIn(0f, 1f),
                                y = (down.position.y / h).coerceIn(0f, 1f)
                            )
                        )
                        lassoPoints = pts.toList()

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            val nx = (change.position.x / w).coerceIn(0f, 1f)
                            val ny = (change.position.y / h).coerceIn(0f, 1f)
                            val last = pts.last()
                            if (kotlin.math.hypot((nx - last.x).toDouble(), (ny - last.y).toDouble()) > 0.004) {
                                pts.add(NotePoint(nx, ny))
                                lassoPoints = pts.toList()
                            }
                        }

                        val rect = NoteGeometry.computeLassoBoundingBox(pts)
                        if (rect == null) {
                            lassoPoints = emptyList()
                            Toast.makeText(context, "圈选区域太小，请重新圈画", Toast.LENGTH_SHORT).show()
                        } else {
                            processing = true
                            scope.launch {
                                val attachment = cropAndSaveLasso(
                                    context = context,
                                    source = screenshot,
                                    leftNorm = rect.left,
                                    topNorm = rect.top,
                                    rightNorm = rect.right,
                                    bottomNorm = rect.bottom
                                )
                                processing = false
                                if (attachment != null) {
                                    onCaptured(attachment)
                                } else {
                                    lassoPoints = emptyList()
                                    Toast.makeText(context, "裁剪失败，请重试", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.28f))

            if (lassoPoints.size >= 2) {
                val path = Path().apply {
                    moveTo(lassoPoints[0].x * size.width, lassoPoints[0].y * size.height)
                    for (i in 1 until lassoPoints.size) {
                        lineTo(lassoPoints[i].x * size.width, lassoPoints[i].y * size.height)
                    }
                }
                drawPath(
                    path = path,
                    color = t.accent.copy(alpha = 0.30f),
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = t.accent,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                val box = NoteGeometry.computeLassoBoundingBox(lassoPoints)
                if (box != null) {
                    val left = box.left * size.width
                    val top = box.top * size.height
                    val bw = box.width * size.width
                    val bh = box.height * size.height
                    drawRect(
                        color = t.accent.copy(alpha = 0.12f),
                        topLeft = Offset(left, top),
                        size = Size(bw, bh)
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.92f),
                        topLeft = Offset(left, top),
                        size = Size(bw, bh),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                        )
                    )
                }
            }
        }

        // 顶部极简轻透磨砂提示胶囊
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp)
                .appleGlass(t = t, shape = RoundedCornerShape(999.dp), elevated = true)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (mode == LassoRequestMode.INSTANT_ASK) MonoIcons.InstantAsk else MonoIcons.Lasso,
                contentDescription = null,
                tint = t.textPrimary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = when {
                    processing -> "正在裁剪选区…"
                    mode == LassoRequestMode.INSTANT_ASK -> "画一圈松手即刻提问"
                    else -> "画一圈框选笔记内容"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = t.textPrimary
            )
            if (lassoPoints.isNotEmpty() && !processing) {
                WideChip(text = "重画", height = 28.dp, onClick = { lassoPoints = emptyList() })
            }
            WideChip(text = "取消", height = 28.dp, enabled = !processing, onClick = onCancel)
        }
    }
}

private suspend fun cropAndSaveLasso(
    context: Context,
    source: ImageBitmap,
    leftNorm: Float,
    topNorm: Float,
    rightNorm: Float,
    bottomNorm: Float
): PendingImageAttachment? {
    val cropped = withContext(Dispatchers.Default) {
        runCatching {
            val srcBitmap = source.asAndroidBitmap()
            val sw = srcBitmap.width
            val sh = srcBitmap.height
            if (sw <= 1 || sh <= 1) return@runCatching null

            val x = (leftNorm * sw).roundToInt().coerceIn(0, sw - 1)
            val y = (topNorm * sh).roundToInt().coerceAtLeast(0).coerceIn(0, sh - 1)
            val right = (rightNorm * sw).roundToInt().coerceIn(x + 1, sw)
            val bottom = (bottomNorm * sh).roundToInt().coerceIn(y + 1, sh)
            val cropW = (right - x).coerceAtLeast(1)
            val cropH = (bottom - y).coerceAtLeast(1)

            Bitmap.createBitmap(srcBitmap, x, y, cropW, cropH)
        }.getOrNull()
    } ?: return null

    val savedPath = AiAttachmentStore.saveCroppedPng(
        context = context,
        bitmap = cropped,
        sessionTag = AiAttachmentStore.SESSION_NOTE_FLOAT,
        maxLongEdge = 1024
    )
    if (savedPath == null) {
        cropped.recycle()
        return null
    }
    val preview = withContext(Dispatchers.IO) {
        AiAttachmentStore.loadThumbnailBitmap(savedPath)
    }?.asImageBitmap() ?: cropped.asImageBitmap()
    cropped.recycle()
    return PendingImageAttachment(path = savedPath, preview = preview, isLasso = true)
}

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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.ai.AiAttachmentStore
import com.bistu.allthebistu.data.ai.AiChatHistoryTrimmer
import com.bistu.allthebistu.data.ai.AiChatMessage
import com.bistu.allthebistu.data.ai.AiChatStore
import com.bistu.allthebistu.data.ai.AiClient
import com.bistu.allthebistu.data.ai.AiResult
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

private const val NOTE_FLOAT_SYSTEM_PROMPT =
    "你是课堂笔记学习助手，擅长结合学生圈选或上传的板书、习题与手写笔记图片解答问题，回答简明清晰。"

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
 * 笔记页 AI 浮窗与左停靠分屏共享的会话控制器。
 *
 * 提升到 [NotebookDetailView] 层，确保在「浮窗 ↔ 左边缘停靠」切换过程中：
 * 消息列表、输入草稿、待发图片附件、发送状态 100% 原地保留不丢失。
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

    /**
     * 发送当前输入（支持普通文本、拍照/相册多图、圈画附件，以及「即圈即问」一键直发）。
     */
    fun send(
        settings: AppSettings,
        instantAttachment: PendingImageAttachment? = null
    ) {
        if (sending) return
        val isInstant = instantAttachment != null
        val allAttachments = if (instantAttachment != null) {
            (pendingAttachments + instantAttachment).take(AiAttachmentStore.MAX_IMAGES_PER_MESSAGE)
        } else {
            pendingAttachments
        }
        val rawText = inputText.trim()
        if (rawText.isEmpty() && allAttachments.isEmpty()) return

        val finalText = when {
            rawText.isNotEmpty() -> rawText
            isInstant || allAttachments.any { it.isLasso } -> "请解释圈出的内容"
            else -> "请解释图片中的内容"
        }

        inputText = ""
        pendingAttachments = emptyList()

        val userMsg = AiChatMessage(
            role = AiChatMessage.ROLE_USER,
            content = finalText,
            imagePaths = allAttachments.map { it.path }
        )
        val afterUser = messages + userMsg
        messages = afterUser

        val visionModel = settings.visionModel.trim()
        // 带图消息必须校验视觉模型：未配置直接标红失败，绝不调用文本模型、绝不编造回答
        if (allAttachments.isNotEmpty() && visionModel.isEmpty()) {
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
                error = "未配置 API Key，请先配置后再提问"
            )
            messages = failed
            scope.launch { store.save(failed) }
            return
        }

        thinkingLabel = if (isInstant) "已圈选 · 思考中…" else "思考中…"
        sending = true
        scope.launch {
            try {
                store.save(afterUser)
                val trimmed = AiChatHistoryTrimmer.trim(afterUser)
                val hasImagesInContext = trimmed.any { it.hasImage }
                val effectiveMessages = if (hasImagesInContext && visionModel.isEmpty()) {
                    trimmed.map { it.withoutImages() }
                } else {
                    trimmed
                }
                val modelOverride = if (hasImagesInContext && visionModel.isNotEmpty()) {
                    visionModel
                } else {
                    null
                }

                val result = AiClient.chatMessages(
                    config = settings.aiConfig,
                    messages = effectiveMessages,
                    system = NOTE_FLOAT_SYSTEM_PROMPT,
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

/** 左侧停靠面板的固定宽度 */
internal val NOTE_DOCKED_PANEL_WIDTH = 368.dp

/**
 * 笔记页 AI 半透明液态玻璃浮窗：
 * - 尺寸 372×500dp（最小化 220×48dp），拖动标题栏自由移动，自动边界钳制
 * - 拖至靠近屏幕左边缘（<= 32dp）时亮起吸附预览槽，松手自动停靠为左侧全高分屏面板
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
        val marginPx = with(density) { 12.dp.toPx() }
        val dockTriggerPx = with(density) { 36.dp.toPx() }

        val winWidthDp = if (minimized) 226.dp else 376.dp
        val winHeightDp = if (minimized) 48.dp else 500.dp
        val winWidthPx = with(density) { winWidthDp.toPx() }
        val winHeightPx = with(density) { winHeightDp.toPx() }

        var offsetX by remember {
            mutableFloatStateOf((parentWidthPx - winWidthPx - marginPx * 2).coerceAtLeast(marginPx))
        }
        var offsetY by remember {
            mutableFloatStateOf(with(density) { 84.dp.toPx() })
        }

        val maxX = (parentWidthPx - winWidthPx - marginPx).coerceAtLeast(marginPx)
        val maxY = (parentHeightPx - winHeightPx - marginPx).coerceAtLeast(marginPx)
        val clampedX = offsetX.coerceIn(marginPx, maxX)
        val clampedY = offsetY.coerceIn(marginPx, maxY)
        if (clampedX != offsetX) offsetX = clampedX
        if (clampedY != offsetY) offsetY = clampedY

        val shape = RoundedCornerShape(22.dp)
        val bgColor = t.cardSolid.copy(alpha = 0.90f)

        Column(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .size(width = winWidthDp, height = winHeightDp)
                .shadow(
                    elevation = 18.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color(0x28000000),
                    spotColor = Color(0x38000000)
                )
                .clip(shape)
                .background(bgColor)
                .glassEdge(
                    shape = shape,
                    topAlpha = if (t.isDark) 0.20f else 0.90f,
                    edgeAlpha = if (t.isDark) 0.06f else 0.26f,
                    strokeWidth = 0.9.dp
                )
        ) {
            // ── 顶部可拖动标题栏（向左拖至左边缘自动吸附停靠）──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .pointerInput(parentWidthPx, parentHeightPx, minimized) {
                        var nearLeft = false
                        detectDragGestures(
                            onDragEnd = {
                                onDockPreviewChange(false)
                                if (nearLeft) {
                                    onDockLeft()
                                }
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
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 18.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(t.accent.copy(alpha = 0.8f))
                )
                Icon(
                    imageVector = MonoIcons.AiChat,
                    contentDescription = null,
                    tint = t.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "AI 助手",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textPrimary
                )
                Spacer(Modifier.weight(1f))
                WideIconButton(
                    icon = MonoIcons.DockLeft,
                    contentDescription = "停靠左侧分屏",
                    size = 30.dp,
                    iconSize = 15.dp,
                    onClick = onDockLeft
                )
                WideIconButton(
                    icon = if (minimized) MonoIcons.Expand else MonoIcons.Minimize,
                    contentDescription = if (minimized) "展开浮窗" else "收起浮窗",
                    size = 30.dp,
                    iconSize = 15.dp,
                    onClick = { minimized = !minimized }
                )
                WideIconButton(
                    icon = MonoIcons.Close,
                    contentDescription = "关闭浮窗",
                    size = 30.dp,
                    iconSize = 15.dp,
                    onClick = onClose
                )
            }

            if (!minimized) {
                WideHairline()
                NoteAiActionStrip(
                    session = session,
                    settings = settings,
                    onRequestLasso = onRequestLasso
                )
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
                        hasApiKey = settings.hasAiKey,
                        onOpenAiSettings = onOpenAiSettings,
                        compact = true,
                        placeholderText = if (session.pendingAttachments.isNotEmpty()) {
                            "输入关于图片的问题（可留空）"
                        } else {
                            "拖至左边缘可分屏停靠…"
                        },
                        pendingAttachments = session.pendingAttachments,
                        onRemoveAttachment = { session.removeAttachment(it) },
                        onRedrawLasso = { onRequestLasso(LassoRequestMode.ATTACH_ONLY) },
                        onLaunchCamera = imagePickers.launchCamera,
                        onLaunchGallery = imagePickers.launchGallery
                    )
                }
            }
        }
    }
}

/**
 * 左边缘停靠态（类分屏）AI 面板：
 * - 左侧全高液态玻璃栏，与右侧笔记区自适应分屏
 * - 顶栏支持点击「恢复浮窗」或向右拖离 >56dp 解除停靠
 * - 与浮窗共用同一个 [NoteAiSessionController]，切换零丢失
 */
@Composable
internal fun NoteAiDockedPanel(
    session: NoteAiSessionController,
    settings: AppSettings,
    onRequestLasso: (LassoRequestMode) -> Unit,
    onUndockToFloat: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val density = LocalDensity.current
    val undockThresholdPx = with(density) { 56.dp.toPx() }

    val imagePickers = rememberAiImagePickers(
        sessionTag = AiAttachmentStore.SESSION_NOTE_FLOAT,
        currentCount = session.pendingAttachments.size,
        onAttachmentReady = { session.addAttachment(it) }
    )

    Column(
        modifier = modifier
            .width(NOTE_DOCKED_PANEL_WIDTH)
            .fillMaxHeight()
            .wideCard(t, color = t.cardSolid.copy(alpha = 0.94f))
    ) {
        // ── 停靠态顶栏（向右拖动可解除停靠）──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .pointerInput(Unit) {
                    var totalDx = 0f
                    detectDragGestures(
                        onDragStart = { totalDx = 0f },
                        onDragEnd = {
                            if (totalDx > undockThresholdPx) {
                                onUndockToFloat()
                            }
                            totalDx = 0f
                        },
                        onDragCancel = { totalDx = 0f }
                    ) { change, dragAmount ->
                        change.consume()
                        totalDx += dragAmount.x
                    }
                }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = MonoIcons.AiChat,
                contentDescription = null,
                tint = t.accentText,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI 助手",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = "已左侧停靠 · 右拖可恢复浮窗",
                    fontSize = 11.sp,
                    color = t.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            WideIconButton(
                icon = MonoIcons.UndockFloat,
                contentDescription = "恢复浮窗",
                size = 32.dp,
                iconSize = 16.dp,
                onClick = onUndockToFloat
            )
            WideIconButton(
                icon = MonoIcons.Close,
                contentDescription = "关闭面板",
                size = 32.dp,
                iconSize = 16.dp,
                onClick = onClose
            )
        }

        WideHairline()

        NoteAiActionStrip(
            session = session,
            settings = settings,
            onRequestLasso = onRequestLasso
        )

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
                hasApiKey = settings.hasAiKey,
                onOpenAiSettings = onOpenAiSettings,
                compact = true,
                placeholderText = if (session.pendingAttachments.isNotEmpty()) {
                    "输入关于图片的问题（可留空）"
                } else {
                    "输入问题，或点上方「即圈即问」…"
                },
                pendingAttachments = session.pendingAttachments,
                onRemoveAttachment = { session.removeAttachment(it) },
                onRedrawLasso = { onRequestLasso(LassoRequestMode.ATTACH_ONLY) },
                onLaunchCamera = imagePickers.launchCamera,
                onLaunchGallery = imagePickers.launchGallery
            )
        }
    }
}

/** 浮窗与停靠面板共用的顶部快捷操作条：即圈即问 + 圈画附件 + 清空 */
@Composable
private fun NoteAiActionStrip(
    session: NoteAiSessionController,
    settings: AppSettings,
    onRequestLasso: (LassoRequestMode) -> Unit
) {
    val t = rememberWideTokens()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        WideChip(
            text = "即圈即问",
            leadingIcon = MonoIcons.InstantAsk,
            primary = true,
            height = 30.dp,
            enabled = !session.sending,
            onClick = { onRequestLasso(LassoRequestMode.INSTANT_ASK) }
        )
        WideChip(
            text = "圈画",
            leadingIcon = MonoIcons.Lasso,
            height = 30.dp,
            enabled = !session.sending,
            onClick = { onRequestLasso(LassoRequestMode.ATTACH_ONLY) }
        )
        Spacer(Modifier.weight(1f))
        val vModel = settings.visionModel.trim()
        Text(
            text = if (vModel.isNotEmpty()) vModel else "未设视觉模型",
            fontSize = 11.sp,
            color = t.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        WideIconButton(
            icon = MonoIcons.Delete,
            contentDescription = "清空对话",
            enabled = !session.sending && (session.messages.isNotEmpty() || session.pendingAttachments.isNotEmpty()),
            size = 30.dp,
            iconSize = 15.dp,
            onClick = { session.clearAll() }
        )
    }
}

/**
 * 圈画选区覆盖层（同时支持「圈画提问」与「即圈即问」）。
 *
 * 截取不含 AI 浮窗的底层 `GraphicsLayer` 快照，用户自由圈选后计算外接矩形裁剪、
 * 缩放到长边 <= 1024px 的 PNG 落盘到 `AiAttachmentStore` 并返回 [PendingImageAttachment]。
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
            drawRect(color = Color.Black.copy(alpha = 0.30f))

            if (lassoPoints.size >= 2) {
                val path = Path().apply {
                    moveTo(lassoPoints[0].x * size.width, lassoPoints[0].y * size.height)
                    for (i in 1 until lassoPoints.size) {
                        lineTo(lassoPoints[i].x * size.width, lassoPoints[i].y * size.height)
                    }
                }
                // 外柔光 + 清晰蓝线
                drawPath(
                    path = path,
                    color = t.accent.copy(alpha = 0.28f),
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = t.accent,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                val box = NoteGeometry.computeLassoBoundingBox(lassoPoints)
                if (box != null) {
                    val left = box.left * size.width
                    val top = box.top * size.height
                    val bw = box.width * size.width
                    val bh = box.height * size.height
                    drawRect(
                        color = t.accent.copy(alpha = 0.14f),
                        topLeft = Offset(left, top),
                        size = Size(bw, bh)
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.9f),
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

        // 顶部液态玻璃悬浮操作胶囊
        val barShape = RoundedCornerShape(99.dp)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp)
                .shadow(14.dp, barShape, clip = false, ambientColor = Color(0x28000000), spotColor = Color(0x38000000))
                .clip(barShape)
                .background(t.cardSolid.copy(alpha = 0.94f))
                .border(0.75.dp, t.cardBorder, barShape)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (mode == LassoRequestMode.INSTANT_ASK) MonoIcons.InstantAsk else MonoIcons.Lasso,
                contentDescription = null,
                tint = t.accentText,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = when {
                    processing -> "正在裁剪选区…"
                    mode == LassoRequestMode.INSTANT_ASK -> "即圈即问 · 画一圈松手自动提问"
                    else -> "圈画提问 · 画一圈框选笔记内容"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = t.textPrimary
            )
            WideChip(
                text = "重画",
                height = 28.dp,
                enabled = !processing && lassoPoints.isNotEmpty(),
                onClick = { lassoPoints = emptyList() }
            )
            WideChip(
                text = "取消",
                height = 28.dp,
                enabled = !processing,
                onClick = onCancel
            )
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

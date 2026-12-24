package com.bistu.allthebistu.ui.wide

import android.graphics.Bitmap
import android.graphics.Paint
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.notes.NoteBottomAutoAppendTracker
import com.bistu.allthebistu.data.notes.NoteDefaults
import com.bistu.allthebistu.data.notes.NoteGeometry
import com.bistu.allthebistu.data.notes.NotePage
import com.bistu.allthebistu.data.notes.NotePoint
import com.bistu.allthebistu.data.notes.NoteStore
import com.bistu.allthebistu.data.notes.NoteStroke
import com.bistu.allthebistu.data.notes.Notebook
import com.bistu.allthebistu.data.notes.NotebookSummary
import com.bistu.allthebistu.data.notes.PageUndoRedoStack
import com.bistu.allthebistu.data.prefs.AppSettings
import com.bistu.allthebistu.ui.icons.MonoIcons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot

private enum class NoteTool { PEN, ERASER }

private enum class PenThickness(val label: String, val widthNorm: Float, val dotDp: Int) {
    THIN("细", NoteDefaults.STROKE_WIDTH_THIN, 6),
    MEDIUM("中", NoteDefaults.STROKE_WIDTH_MEDIUM, 10),
    THICK("粗", NoteDefaults.STROKE_WIDTH_THICK, 14)
}

/** 跨页书写时某一页上的笔迹片段；落笔结束后按页分别提交为 NoteStroke */
private class CrossPageSegment(val pageId: String) {
    val points = ArrayList<NotePoint>(64)
    var widthSum: Float = 0f
    var widthCount: Int = 0
    val widthNorm: Float get() = if (widthCount > 0) widthSum / widthCount else NoteDefaults.STROKE_WIDTH_MEDIUM
}

/** 编辑防抖保存间隔：1.2s，避免连续落笔时高频全量序列化写盘 */
private const val AUTO_SAVE_DEBOUNCE_MS = 1200L

/**
 * 平板宽屏一级功能「笔记」（Apple Notes / Freeform 原生风格，仅平板宽屏可见）。
 */
@Composable
fun WideNotesScreen(
    settings: AppSettings,
    onOpenAiSettings: () -> Unit,
    onFingerDrawChange: (Boolean) -> Unit = {},
    onImmersiveChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { NoteStore(File(context.filesDir, "notes")) }

    var summaries by remember { mutableStateOf<List<NotebookSummary>>(emptyList()) }
    var activeNotebookId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeNotebook by remember { mutableStateOf<Notebook?>(null) }
    var listRefreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(listRefreshTick) {
        summaries = store.listSummaries()
    }

    LaunchedEffect(activeNotebookId) {
        val id = activeNotebookId
        activeNotebook = if (id != null) store.load(id) else null
    }

    val opened = activeNotebook
    val isDetailOpen = activeNotebookId != null && opened != null
    LaunchedEffect(isDetailOpen) {
        onImmersiveChange(isDetailOpen)
    }
    DisposableEffect(Unit) {
        onDispose { onImmersiveChange(false) }
    }

    if (isDetailOpen && opened != null) {
        NotebookDetailView(
            initialNotebook = opened,
            store = store,
            settings = settings,
            onOpenAiSettings = onOpenAiSettings,
            onFingerDrawChange = onFingerDrawChange,
            onBack = {
                activeNotebookId = null
                activeNotebook = null
                listRefreshTick++
            },
            modifier = modifier
        )
    } else {
        NotesListView(
            summaries = summaries,
            onCreate = { title, coverColor ->
                scope.launch {
                    val created = store.create(title = title, coverColorArgb = coverColor)
                    activeNotebook = created
                    activeNotebookId = created.id
                    listRefreshTick++
                }
            },
            onOpen = { summary ->
                activeNotebookId = summary.id
            },
            onDelete = { summary ->
                scope.launch {
                    store.delete(summary.id)
                    listRefreshTick++
                    Toast.makeText(context, "已删除《${summary.title}》", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = modifier
        )
    }
}

// ══════════════════════════════════════════════════════════════
// 页面 1：笔记本列表（iPadOS 大标题 + Inset Grouped 纯色列表卡片）
// ══════════════════════════════════════════════════════════════

@Composable
private fun NotesListView(
    summaries: List<NotebookSummary>,
    onCreate: (title: String, coverColor: Long) -> Unit,
    onOpen: (NotebookSummary) -> Unit,
    onDelete: (NotebookSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(widePageBackground())
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(50.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "笔记",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = t.textPrimary
            )
            Text(
                text = "${summaries.size} 本",
                style = TextStyle(
                    fontSize = 14.sp,
                    color = t.textMuted,
                    fontFeatureSettings = "tnum"
                )
            )
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .widePressScale()
                    .height(40.dp)
                    .appleGlass(t = t, shape = RoundedCornerShape(999.dp), elevated = false)
                    .clickable { showCreateDialog = true }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = MonoIcons.Add,
                    contentDescription = null,
                    tint = t.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "新建笔记",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = t.textPrimary
                )
            }
        }

        if (summaries.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WideEmptyState(
                    icon = MonoIcons.Notes,
                    title = "还没有笔记",
                    subtitle = "",
                    actionText = "新建笔记",
                    onAction = { showCreateDialog = true }
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                summaries.chunked(3).forEachIndexed { rowIdx, rowItems ->
                    WideEntrance(delayMillis = (rowIdx * 40).coerceAtMost(160)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            rowItems.forEach { item ->
                                NotebookSummaryCard(
                                    summary = item,
                                    onClick = { onOpen(item) },
                                    onDelete = { onDelete(item) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showCreateDialog) {
        CreateNotebookDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, cover ->
                showCreateDialog = false
                onCreate(title, cover)
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotebookSummaryCard(
    summary: NotebookSummary,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val coverColor = Color(summary.coverColorArgb)
    val timeLabel = remember(summary.updatedAt) { formatNoteTime(summary.updatedAt) }

    Column(
        modifier = modifier
            .widePressScale()
            .wideCard(t)
            .combinedClickable(onClick = onClick, onLongClick = onDelete)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NotePageThumbnailPreview(
            notebookId = summary.id,
            updatedAt = summary.updatedAt,
            strokes = summary.firstPageStrokes,
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 极简竖色标
            Box(
                modifier = Modifier
                    .size(width = 5.dp, height = 36.dp)
                    .clip(CircleShape)
                    .background(coverColor)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = summary.title,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${summary.pageCount} 页 · $timeLabel",
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = t.textMuted,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AppleCircleButton(
                icon = MonoIcons.Delete,
                contentDescription = "删除笔记本",
                size = 32.dp,
                iconSize = 16.dp,
                tintOverride = t.textMuted,
                onClick = onDelete
            )
        }
    }
}

/**
 * 笔记本卡片首页缩略预览（仅用于平板宽屏列表页）：
 * - 有笔迹时对首页笔迹按抽稀缓存轻量化渲染（遵循主题自适应墨色，按 A4 页面比例铺满缩略区宽度，
 *   垂直方向围绕首页笔迹范围取景，避免左右大片留白）；
 * - 无笔迹时显示简洁的空白纸面占位，避免卡片空洞或高耗时重绘。
 */
@Composable
private fun NotePageThumbnailPreview(
    notebookId: String,
    updatedAt: Long,
    strokes: List<NoteStroke>,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val hasInk = remember(notebookId, updatedAt, strokes.size) {
        NoteGeometry.hasPreviewInk(strokes)
    }
    val sampledStrokes = remember(notebookId, updatedAt, strokes.size) {
        if (!hasInk) emptyList()
        else strokes.take(120).mapNotNull { stroke ->
            if (stroke.points.isEmpty()) null
            else stroke.copy(points = NoteGeometry.thumbnailStrokePoints(stroke.points, maxPointsPerStroke = 48))
        }
    }
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(t.noteCanvasBg)
            .border(0.5.dp, t.cardBorder, shape),
        contentAlignment = Alignment.Center
    ) {
        if (!hasInk) {
            // 简洁空白纸面占位：淡色横线提示 + 右下角轻量文字
            Canvas(modifier = Modifier.fillMaxSize()) {
                val lineColor = t.textMuted.copy(alpha = if (t.isDark) 0.14f else 0.16f)
                val padX = size.width * 0.12f
                for (i in 1..3) {
                    val y = size.height * (0.26f * i)
                    drawLine(
                        color = lineColor,
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1f
                    )
                }
            }
            Text(
                text = "空白页",
                fontSize = 11.5.sp,
                color = t.textMuted.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // 按 A4 页面比例铺满缩略区宽度，垂直方向围绕首页笔迹范围取景，避免左右大片留白
                val pad = 8f
                val availW = (size.width - pad * 2f).coerceAtLeast(1f)
                val availH = (size.height - pad * 2f).coerceAtLeast(1f)
                val pageHeight = availW / NoteDefaults.A4_ASPECT_RATIO
                val visibleFrac = (availH / pageHeight).coerceIn(0f, 1f)

                var minY = 1f
                var maxY = 0f
                sampledStrokes.forEach { stroke ->
                    stroke.points.forEach { point ->
                        val y = point.y.coerceIn(0f, 1f)
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    }
                }
                val topY = if (visibleFrac >= 1f) {
                    0f
                } else {
                    val centerY = (minY + maxY) * 0.5f
                    (centerY - visibleFrac * 0.5f).coerceIn(0f, 1f - visibleFrac)
                }

                fun mapPoint(point: NotePoint): Offset {
                    val x = pad + point.x.coerceIn(0f, 1f) * availW
                    val y = pad + (point.y.coerceIn(0f, 1f) - topY) * pageHeight
                    return Offset(x, y)
                }

                clipRect(
                    left = pad,
                    top = pad,
                    right = pad + availW,
                    bottom = pad + availH
                ) {
                    val reusablePath = Path()
                    sampledStrokes.forEach { stroke ->
                        val pts = stroke.points
                        val inkColor = Color(
                            NoteGeometry.displayStrokeColorArgb(
                                storedArgb = stroke.colorArgb,
                                isDarkCanvas = t.isDark
                            )
                        )
                        val strokePx = (stroke.widthNorm * availW).coerceIn(1.2f, 4.5f)
                        if (pts.size == 1) {
                            drawCircle(
                                color = inkColor,
                                radius = (strokePx * 0.6f).coerceAtLeast(1f),
                                center = mapPoint(pts[0])
                            )
                        } else {
                            reusablePath.reset()
                            val start = mapPoint(pts[0])
                            reusablePath.moveTo(start.x, start.y)
                            for (i in 1 until pts.size) {
                                val p = mapPoint(pts[i])
                                reusablePath.lineTo(p.x, p.y)
                            }
                            drawPath(
                                path = reusablePath,
                                color = inkColor,
                                style = Stroke(
                                    width = strokePx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateNotebookDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, coverColor: Long) -> Unit
) {
    val t = rememberWideTokens()
    val defaultTitle = remember {
        val dateStr = SimpleDateFormat("MM-dd", Locale.CHINA).format(Date())
        "未命名笔记 $dateStr"
    }
    var title by remember { mutableStateOf(defaultTitle) }
    var coverColor by remember { mutableLongStateOf(NoteDefaults.COVER_COLORS.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = t.cardSolid,
        shape = RoundedCornerShape(22.dp),
        title = { Text("新建笔记", fontWeight = FontWeight.SemiBold, color = t.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(40) },
                    singleLine = true,
                    placeholder = { Text("输入标题") },
                    textStyle = TextStyle(fontSize = 15.sp, color = t.textPrimary),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = t.pill,
                        unfocusedContainerColor = t.pill,
                        focusedBorderColor = t.accent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NoteDefaults.COVER_COLORS.forEach { argb ->
                        val selected = argb == coverColor
                        val sizeDp by animateDpAsState(
                            targetValue = if (selected) 28.dp else 22.dp,
                            animationSpec = WideMotion.springSnappy(),
                            label = "coverDot"
                        )
                        Box(
                            modifier = Modifier
                                .size(sizeDp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .then(
                                    if (selected) Modifier.border(2.dp, t.textPrimary, CircleShape)
                                    else Modifier
                                )
                                .clickable { coverColor = argb }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title.ifBlank { defaultTitle }, coverColor) }) {
                Text("创建", color = t.accentText, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = t.textSecondary) }
        }
    )
}

// ══════════════════════════════════════════════════════════════
// 页面 2：全铺画布详情（Apple Notes / Freeform 风格）
// ══════════════════════════════════════════════════════════════

@Composable
private fun NotebookDetailView(
    initialNotebook: Notebook,
    store: NoteStore,
    settings: AppSettings,
    onOpenAiSettings: () -> Unit,
    onFingerDrawChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val motionEnabled = rememberWideMotionEnabled()

    var notebook by remember(initialNotebook.id) { mutableStateOf(initialNotebook) }
    var dirtyVersion by remember(initialNotebook.id) { mutableIntStateOf(0) }
    var savedVersion by remember(initialNotebook.id) { mutableIntStateOf(0) }
    val latestNotebook by rememberUpdatedState(notebook)
    val latestDirtyVersion by rememberUpdatedState(dirtyVersion)
    val latestSavedVersion by rememberUpdatedState(savedVersion)

    // 工具状态：默认墨色跟随主题对比色（深色默认白墨，浅色默认黑墨）
    var tool by remember { mutableStateOf(NoteTool.PEN) }
    var penColorArgb by remember(t.isDark) { mutableLongStateOf(NoteDefaults.defaultPenColor(t.isDark)) }
    var penThickness by remember { mutableStateOf(PenThickness.MEDIUM) }
    var showPenPopover by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var isWritingActive by remember { mutableStateOf(false) }
    val fingerDrawEnabled = settings.noteFingerDrawEnabled

    // 跨页书写：各页画布在 root 中的实时矩形、跨页墨迹层坐标原点与分段笔迹
    val pageBounds = remember(initialNotebook.id) { mutableMapOf<String, Rect>() }
    val overlayOrigin = remember { arrayOf(Offset.Zero) }
    val crossPageSegments = remember(initialNotebook.id) { mutableListOf<CrossPageSegment>() }
    val crossPageActive = remember { booleanArrayOf(false) }
    val crossPageFromPageId = remember { arrayOfNulls<String>(1) }
    var crossPageColorArgb by remember { mutableLongStateOf(NoteDefaults.INK_BLACK) }
    var crossPageTick by remember { mutableIntStateOf(0) }

    val historyByPage = remember(initialNotebook.id) {
        mutableStateMapOf<String, PageUndoRedoStack>()
    }
    var historyTick by remember { mutableIntStateOf(0) }

    // ── AI 浮窗 / 左边缘停靠分屏共享会话 + 圈画 / 即圈即问 ──
    val aiSession = rememberNoteAiSession()
    var aiMode by rememberSaveable { mutableStateOf(NoteAiMode.CLOSED) }
    var showDockGhost by remember { mutableStateOf(false) }
    var preLassoMode by remember { mutableStateOf(NoteAiMode.FLOATING) }
    var lassoMode by remember { mutableStateOf(LassoRequestMode.ATTACH_ONLY) }
    var capturedScreen by remember { mutableStateOf<ImageBitmap?>(null) }
    val captureLayer = rememberGraphicsLayer()

    val currentPageIndex by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex.coerceIn(0, (notebook.pages.size - 1).coerceAtLeast(0))
        }
    }
    val currentPage = notebook.pages.getOrNull(currentPageIndex)
    val currentStack = currentPage?.let { historyByPage.getOrPut(it.id) { PageUndoRedoStack() } }
    val canUndo = remember(historyTick, currentPage?.id) { currentStack?.canUndo == true }
    val canRedo = remember(historyTick, currentPage?.id) { currentStack?.canRedo == true }

    // 工具栏不再随书写变暗/回亮（每次落笔和抬笔都会切换 alpha，造成顶部文字持续闪烁）

    val saveScope = remember { CoroutineScope(SupervisorJob() + Dispatchers.IO) }

    fun persistNow() {
        val snapshot = latestNotebook
        savedVersion = latestDirtyVersion
        saveScope.launch { store.save(snapshot) }
    }

    LaunchedEffect(dirtyVersion) {
        if (dirtyVersion > savedVersion) {
            delay(AUTO_SAVE_DEBOUNCE_MS)
            if (latestDirtyVersion > latestSavedVersion) {
                persistNow()
            }
        }
    }

    DisposableEffect(initialNotebook.id) {
        onDispose {
            if (latestDirtyVersion > latestSavedVersion) {
                persistNow()
            }
        }
    }

    fun exitDetail() {
        if (latestDirtyVersion > latestSavedVersion) {
            persistNow()
        }
        onBack()
    }

    BackHandler {
        when {
            capturedScreen != null -> {
                capturedScreen = null
                aiMode = preLassoMode
            }
            showPenPopover -> showPenPopover = false
            aiMode != NoteAiMode.CLOSED -> aiMode = NoteAiMode.CLOSED
            else -> exitDetail()
        }
    }

    fun mutatePage(pageId: String, recordHistory: Boolean, transform: (List<NoteStroke>) -> List<NoteStroke>) {
        val idx = notebook.pages.indexOfFirst { it.id == pageId }
        if (idx < 0) return
        val oldStrokes = notebook.pages[idx].strokes
        val newStrokes = transform(oldStrokes)
        if (newStrokes == oldStrokes) return
        if (recordHistory) {
            historyByPage.getOrPut(pageId) { PageUndoRedoStack() }.recordBeforeChange(oldStrokes)
            historyTick++
        }
        val updatedPages = notebook.pages.toMutableList()
        updatedPages[idx] = updatedPages[idx].copy(strokes = newStrokes)
        notebook = notebook.copy(
            pages = updatedPages,
            updatedAt = System.currentTimeMillis()
        )
        dirtyVersion++
    }

    // ── 跨页书写：当前页指针越界后把剩余笔迹交给跨页层，按页分段并提交 ──
    fun pageAtRoot(root: Offset): Pair<String, Rect>? {
        for (page in notebook.pages) {
            val rect = pageBounds[page.id] ?: continue
            if (root.x >= rect.left && root.x <= rect.right &&
                root.y >= rect.top && root.y <= rect.bottom
            ) {
                return page.id to rect
            }
        }
        return null
    }

    fun moveCrossPage(root: Offset, widthNorm: Float) {
        if (!crossPageActive[0]) return
        val (pageId, rect) = pageAtRoot(root) ?: return
        val w = rect.width.coerceAtLeast(1f)
        val h = rect.height.coerceAtLeast(1f)
        val nx = ((root.x - rect.left) / w).coerceIn(0f, 1f)
        val ny = ((root.y - rect.top) / h).coerceIn(0f, 1f)
        var seg = crossPageSegments.lastOrNull()?.takeIf { it.pageId == pageId }
        if (seg == null) {
            val prevId = crossPageSegments.lastOrNull()?.pageId ?: crossPageFromPageId[0]
            val prevIdx = notebook.pages.indexOfFirst { it.id == prevId }
            val newIdx = notebook.pages.indexOfFirst { it.id == pageId }
            seg = CrossPageSegment(pageId)
            crossPageSegments.add(seg)
            if (prevIdx >= 0 && newIdx >= 0 && newIdx != prevIdx) {
                // 跨过页缝时从目标页的上沿/下沿接上，避免笔画从半空突然开始
                val edgeY = if (newIdx > prevIdx) 0f else 1f
                seg.points.add(NotePoint(nx, edgeY))
                seg.widthSum += widthNorm
                seg.widthCount += 1
            }
        }
        val last = seg.points.lastOrNull()
        val farEnough = last == null ||
            hypot(((nx - last.x) * w).toDouble(), ((ny - last.y) * h).toDouble()) >= 1.5
        if (farEnough) {
            seg.points.add(NotePoint(nx, ny))
            seg.widthSum += widthNorm
            seg.widthCount += 1
            crossPageTick++
        }
    }

    fun beginCrossPage(fromPageId: String, root: Offset, colorArgb: Long, widthNorm: Float) {
        crossPageSegments.clear()
        crossPageFromPageId[0] = fromPageId
        crossPageColorArgb = colorArgb
        crossPageActive[0] = true
        crossPageTick++
        moveCrossPage(root, widthNorm)
    }

    fun endCrossPage(commit: Boolean) {
        if (!crossPageActive[0]) return
        crossPageActive[0] = false
        val finished = crossPageSegments.toList()
        val color = crossPageColorArgb
        crossPageSegments.clear()
        crossPageFromPageId[0] = null
        crossPageTick++
        if (!commit) return
        finished.forEach { seg ->
            if (seg.points.isEmpty()) return@forEach
            val stroke = NoteStroke(
                id = NoteStore.newId(),
                colorArgb = color,
                widthNorm = seg.widthNorm,
                points = ArrayList(seg.points)
            )
            mutatePage(seg.pageId, recordHistory = true) { it + stroke }
        }
    }

    fun performUndo() {
        val page = currentPage ?: return
        val stack = historyByPage[page.id] ?: return
        val prev = stack.undo(page.strokes) ?: return
        historyTick++
        mutatePage(page.id, recordHistory = false) { prev }
    }

    fun performRedo() {
        val page = currentPage ?: return
        val stack = historyByPage[page.id] ?: return
        val next = stack.redo(page.strokes) ?: return
        historyTick++
        mutatePage(page.id, recordHistory = false) { next }
    }

    fun addPage(autoAppend: Boolean = false) {
        val newPage = NotePage(id = NoteStore.newId())
        val updated = notebook.pages + newPage
        notebook = notebook.copy(pages = updated, updatedAt = System.currentTimeMillis())
        dirtyVersion++
        if (autoAppend) {
            Toast.makeText(context, "已自动添加第 ${updated.size} 页", Toast.LENGTH_SHORT).show()
            scope.launch {
                withFrameNanos { }
                listState.animateScrollBy(140f)
            }
        } else {
            scope.launch { listState.animateScrollToItem(updated.lastIndex) }
        }
    }

    val density = LocalDensity.current
    val autoAppendTracker = remember(density) {
        NoteBottomAutoAppendTracker(
            thresholdPx = with(density) { 56.dp.toPx() },
            cooldownMs = 700L
        )
    }
    fun isAtLastPageBottom(): Boolean {
        val info = listState.layoutInfo
        if (info.totalItemsCount <= 0) return false
        val lastVisible = info.visibleItemsInfo.lastOrNull() ?: return false
        return lastVisible.index >= notebook.pages.lastIndex && !listState.canScrollForward
    }
    val bottomAutoAppendNestedScroll = remember(autoAppendTracker) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput) {
                    val pullUpPx = (-available.y).coerceAtLeast(0f)
                    if (autoAppendTracker.onOverscroll(
                            unconsumedPullUpPx = pullUpPx,
                            isAtLastPageBottom = isAtLastPageBottom(),
                            nowMs = System.currentTimeMillis()
                        )
                    ) {
                        addPage(autoAppend = true)
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                autoAppendTracker.onGestureEnd()
                return Velocity.Zero
            }
        }
    }

    fun deleteCurrentPage() {
        if (notebook.pages.size <= 1) {
            Toast.makeText(context, "最后一页不可删除", Toast.LENGTH_SHORT).show()
            return
        }
        val targetIdx = currentPageIndex
        val removed = notebook.pages[targetIdx]
        historyByPage.remove(removed.id)
        val updated = notebook.pages.filterIndexed { i, _ -> i != targetIdx }
        notebook = notebook.copy(pages = updated, updatedAt = System.currentTimeMillis())
        dirtyVersion++
        historyTick++
        Toast.makeText(context, "已删除第 ${targetIdx + 1} 页", Toast.LENGTH_SHORT).show()
    }

    fun clearCurrentPage() {
        val page = currentPage ?: return
        if (page.strokes.isEmpty()) return
        mutatePage(page.id, recordHistory = true) { emptyList() }
        Toast.makeText(context, "已清空第 ${currentPageIndex + 1} 页", Toast.LENGTH_SHORT).show()
    }

    fun startLassoCapture(mode: LassoRequestMode) {
        showPenPopover = false
        showMoreMenu = false
        preLassoMode = if (aiMode == NoteAiMode.CLOSED) NoteAiMode.FLOATING else aiMode
        lassoMode = mode
        if (aiMode == NoteAiMode.FLOATING) {
            aiMode = NoteAiMode.CLOSED
        }
        scope.launch {
            withFrameNanos { }
            runCatching {
                captureLayer.toImageBitmap()
            }.onSuccess { bmp ->
                capturedScreen = bmp
            }.onFailure { e ->
                aiMode = preLassoMode
                Toast.makeText(context, "截屏失败：${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(t.noteCanvasBg)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // ── 左侧停靠分屏态 AI 面板（312dp 纯净底 + Split View 极细分隔中缝）──
            AnimatedVisibility(
                visible = aiMode == NoteAiMode.DOCKED_LEFT,
                enter = if (motionEnabled) {
                    expandHorizontally(animationSpec = WideMotion.springFluid()) + fadeIn(tween(180))
                } else fadeIn(tween(0)),
                exit = if (motionEnabled) {
                    shrinkHorizontally(animationSpec = WideMotion.springFluid()) + fadeOut(tween(120))
                } else fadeOut(tween(0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(t.aiPaneBg)
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    NoteAiDockedPanel(
                        session = aiSession,
                        settings = settings,
                        onRequestLasso = { startLassoCapture(it) },
                        onUndockToFloat = { aiMode = NoteAiMode.FLOATING },
                        onOpenAiSettings = onOpenAiSettings,
                        onClose = { aiMode = NoteAiMode.CLOSED }
                    )
                    AppleSplitDivider()
                }
            }

            // ── 右侧全铺满画布区（从边缘铺满四边，手写面积最大化）──
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(t.noteCanvasBg)
            ) {
                // GraphicsLayer 记录带纸面底色的全铺画布，保证圈选 PNG 自带实底色、跨主题永不隐形
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            captureLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(captureLayer)
                        }
                        .background(t.noteCanvasBg)
                ) {
                    // 连续全铺书写页列（顶留极简安全空隙避开悬浮胶囊；最后一页底部继续上滑自动追加空白页）
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(bottomAutoAppendNestedScroll),
                        contentPadding = PaddingValues(top = 68.dp, bottom = 48.dp)
                    ) {
                        itemsIndexed(notebook.pages, key = { _, page -> page.id }) { index, page ->
                            DisposableEffect(page.id) {
                                onDispose { pageBounds.remove(page.id) }
                            }
                            Column(modifier = Modifier.fillMaxWidth()) {
                                NoteFullBleedPageCanvas(
                                    page = page,
                                    isDarkCanvas = t.isDark,
                                    tool = tool,
                                    fingerDrawEnabled = fingerDrawEnabled,
                                    penColorArgb = penColorArgb,
                                    penWidthNorm = penThickness.widthNorm,
                                    onBoundsChanged = { id, rect -> pageBounds[id] = rect },
                                    onCrossPageBegin = { fromId, root, color, width ->
                                        beginCrossPage(fromId, root, color, width)
                                    },
                                    onCrossPageMove = { root, width -> moveCrossPage(root, width) },
                                    onCrossPageEnd = { commit -> endCrossPage(commit) },
                                    onWritingActiveChange = { active ->
                                        isWritingActive = active
                                        if (active && showPenPopover) showPenPopover = false
                                    },
                                    onTwoFingerScroll = { deltaY ->
                                        val requested = -deltaY
                                        val consumed = listState.dispatchRawDelta(requested)
                                        val unconsumedPullUp = (requested - consumed).coerceAtLeast(0f)
                                        if (unconsumedPullUp > 0f) {
                                            if (autoAppendTracker.onOverscroll(
                                                    unconsumedPullUpPx = unconsumedPullUp,
                                                    isAtLastPageBottom = isAtLastPageBottom(),
                                                    nowMs = System.currentTimeMillis()
                                                )
                                            ) {
                                                addPage(autoAppend = true)
                                            }
                                        } else if (deltaY > 2f) {
                                            autoAppendTracker.onGestureEnd()
                                        }
                                    },
                                    onTwoFingerScrollEnd = { autoAppendTracker.onGestureEnd() },
                                    onCommitStroke = { stroke ->
                                        mutatePage(page.id, recordHistory = true) { it + stroke }
                                    },
                                    onCommitErase = { beforeStrokes, afterStrokes ->
                                        historyByPage.getOrPut(page.id) { PageUndoRedoStack() }.recordBeforeChange(beforeStrokes)
                                        historyTick++
                                        mutatePage(page.id, recordHistory = false) { afterStrokes }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // 分页用极克制发丝线 + 小号页码暗示，不画漂浮卡片框
                                if (index < notebook.pages.lastIndex) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 28.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(Modifier.weight(1f).height(0.5.dp).background(t.divider))
                                        Text(
                                            text = "第 ${index + 2} 页",
                                            style = TextStyle(
                                                fontSize = 11.sp,
                                                color = t.textMuted.copy(alpha = 0.7f),
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                        Box(Modifier.weight(1f).height(0.5.dp).background(t.divider))
                                    }
                                }
                            }
                        }
                    }

                    // 跨页书写实时墨迹层：覆盖在页列上方，跟随指针跨越页缝；本身不接收触摸
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { overlayOrigin[0] = it.positionInRoot() }
                    ) {
                        val tick = crossPageTick
                        if (tick >= 0 && crossPageSegments.isNotEmpty()) {
                            val origin = overlayOrigin[0]
                            val color = Color(
                                NoteGeometry.displayStrokeColorArgb(crossPageColorArgb, t.isDark)
                            )
                            crossPageSegments.forEach { seg ->
                                val rect = pageBounds[seg.pageId] ?: return@forEach
                                val pts = seg.points
                                if (pts.isEmpty()) return@forEach
                                val left = rect.left - origin.x
                                val top = rect.top - origin.y
                                val w = rect.width
                                val h = rect.height
                                if (w <= 0f || h <= 0f) return@forEach
                                val strokePx = (seg.widthNorm * w).coerceAtLeast(1.5f)
                                if (pts.size == 1) {
                                    drawCircle(
                                        color = color,
                                        radius = strokePx * 0.55f,
                                        center = Offset(left + pts[0].x * w, top + pts[0].y * h)
                                    )
                                } else {
                                    val path = Path()
                                    path.moveTo(left + pts[0].x * w, top + pts[0].y * h)
                                    for (i in 1 until pts.lastIndex) {
                                        val cx = left + pts[i].x * w
                                        val cy = top + pts[i].y * h
                                        val nx = left + pts[i + 1].x * w
                                        val ny = top + pts[i + 1].y * h
                                        path.quadraticTo(cx, cy, (cx + nx) * 0.5f, (cy + ny) * 0.5f)
                                    }
                                    val last = pts.last()
                                    path.lineTo(left + last.x * w, top + last.y * h)
                                    drawPath(
                                        path = path,
                                        color = color,
                                        style = Stroke(
                                            width = strokePx,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // ── 顶部悬浮轻透磨砂分组胶囊工具栏（严格对标 apple-ref.jpg 右上角）──
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 左组：独立圆形返回钮 + 轻量标题/页码（点标题可改名）
                        AppleCircleButton(
                            icon = MonoIcons.ArrowBack,
                            contentDescription = "返回笔记列表",
                            standaloneGlass = true,
                            size = 42.dp,
                            iconSize = 19.dp,
                            onClick = { exitDetail() }
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showRenameDialog = true }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = notebook.title,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = t.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("${currentPageIndex + 1} / ${notebook.pages.size} 页")
                                    if (fingerDrawEnabled) append(" · 手指书写")
                                },
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    color = t.textMuted,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )
                        }

                        Spacer(Modifier.weight(1f))

                        // 中组：核心书写共享轻透磨砂胶囊（笔 / 橡皮 / 撤销 / 重做）
                        AppleGlassGroup(height = 44.dp, horizontalPadding = 5.dp, spacing = 3.dp) {
                            // 笔按钮（底部 12×2.5dp 细微墨色胶囊指示，取代突兀圆点补丁）
                            Box(contentAlignment = Alignment.Center) {
                                AppleCircleButton(
                                    icon = MonoIcons.Pen,
                                    contentDescription = "手写笔与调色",
                                    selected = tool == NoteTool.PEN,
                                    size = 38.dp,
                                    iconSize = 18.dp,
                                    onClick = {
                                        if (tool == NoteTool.PEN) {
                                            showPenPopover = !showPenPopover
                                        } else {
                                            tool = NoteTool.PEN
                                            showPenPopover = false
                                        }
                                    }
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 4.dp)
                                        .size(width = 12.dp, height = 2.5.dp)
                                        .clip(CircleShape)
                                        .background(Color(NoteGeometry.displayStrokeColorArgb(penColorArgb, t.isDark)))
                                )
                            }

                            AppleCircleButton(
                                icon = MonoIcons.Eraser,
                                contentDescription = "整条橡皮",
                                selected = tool == NoteTool.ERASER,
                                size = 38.dp,
                                iconSize = 19.dp,
                                onClick = {
                                    tool = NoteTool.ERASER
                                    showPenPopover = false
                                }
                            )

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .width(0.5.dp)
                                    .height(20.dp)
                                    .background(t.divider)
                            )

                            AppleCircleButton(
                                icon = MonoIcons.Undo,
                                contentDescription = "撤销",
                                enabled = canUndo,
                                size = 38.dp,
                                iconSize = 18.dp,
                                onClick = { performUndo() }
                            )
                            AppleCircleButton(
                                icon = MonoIcons.Redo,
                                contentDescription = "重做",
                                enabled = canRedo,
                                size = 38.dp,
                                iconSize = 18.dp,
                                onClick = { performRedo() }
                            )
                        }

                        // 右组：「…」收纳次级操作 + 独立 AI 开关
                        Box {
                            AppleCircleButton(
                                icon = MonoIcons.MoreHoriz,
                                contentDescription = "更多笔记操作",
                                standaloneGlass = true,
                                size = 42.dp,
                                iconSize = 20.dp,
                                onClick = {
                                    showPenPopover = false
                                    showMoreMenu = true
                                }
                            )
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                containerColor = t.cardSolid
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (fingerDrawEnabled) "手指书写：已开启" else "手指书写：已关闭",
                                            fontSize = 14.sp,
                                            color = t.textPrimary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = MonoIcons.FingerTouch,
                                            contentDescription = null,
                                            tint = if (fingerDrawEnabled) t.accentText else t.textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = if (fingerDrawEnabled) {
                                        {
                                            Icon(
                                                imageVector = MonoIcons.Check,
                                                contentDescription = null,
                                                tint = t.accentText,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        val next = !fingerDrawEnabled
                                        showMoreMenu = false
                                        onFingerDrawChange(next)
                                        Toast.makeText(
                                            context,
                                            if (next) "已开启手指书写（双指滑动翻页）" else "已关闭手指书写（仅手写笔落墨）",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("添加一页", fontSize = 14.sp, color = t.textPrimary) },
                                    leadingIcon = {
                                        Icon(MonoIcons.AddPage, null, tint = t.textPrimary, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        addPage()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("清空当前页", fontSize = 14.sp, color = t.textPrimary) },
                                    leadingIcon = {
                                        Icon(MonoIcons.ClearAll, null, tint = t.textPrimary, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        clearCurrentPage()
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "删除当前页",
                                            fontSize = 14.sp,
                                            color = if (notebook.pages.size > 1) t.danger else t.textMuted
                                        )
                                    },
                                    enabled = notebook.pages.size > 1,
                                    leadingIcon = {
                                        Icon(
                                            MonoIcons.Delete,
                                            null,
                                            tint = if (notebook.pages.size > 1) t.danger else t.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        deleteCurrentPage()
                                    }
                                )
                            }
                        }

                        AppleCircleButton(
                            icon = MonoIcons.AiChat,
                            contentDescription = if (aiMode == NoteAiMode.CLOSED) "打开 AI 助手" else "收起 AI 助手",
                            standaloneGlass = true,
                            selected = aiMode != NoteAiMode.CLOSED,
                            size = 42.dp,
                            iconSize = 19.dp,
                            onClick = {
                                showPenPopover = false
                                aiMode = if (aiMode == NoteAiMode.CLOSED) NoteAiMode.FLOATING else NoteAiMode.CLOSED
                            }
                        )
                    }

                    // ── 点「笔」展开的悬浮轻透磨砂调色 + 细/中/粗小浮层（不常驻占位）──
                    AnimatedVisibility(
                        visible = showPenPopover && !isWritingActive,
                        enter = if (motionEnabled) {
                            fadeIn(tween(150)) + scaleIn(initialScale = 0.94f, animationSpec = WideMotion.springSnappy())
                        } else fadeIn(tween(0)),
                        exit = if (motionEnabled) {
                            fadeOut(tween(110)) + scaleOut(targetScale = 0.95f, animationSpec = tween(110))
                        } else fadeOut(tween(0)),
                        modifier = Modifier.align(Alignment.End).padding(end = 94.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .appleGlass(t = t, shape = RoundedCornerShape(999.dp), elevated = true)
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 6 色圆点（克制低饱和色盘，选中态双环镂空，黑白圆点带极细对比环防隐身）
                            NoteDefaults.PEN_COLORS.forEach { argb ->
                                val selected = penColorArgb == argb
                                val dotSize by animateDpAsState(
                                    targetValue = if (selected) 24.dp else 20.dp,
                                    animationSpec = WideMotion.springSnappy(),
                                    label = "penPopoverColor"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(dotSize + 4.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (selected) {
                                                Modifier.border(
                                                    1.5.dp,
                                                    t.textPrimary.copy(alpha = 0.72f),
                                                    CircleShape
                                                )
                                            } else Modifier
                                        )
                                        .clickable {
                                            penColorArgb = argb
                                            tool = NoteTool.PEN
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(dotSize - 2.dp)
                                            .clip(CircleShape)
                                            .background(Color(argb))
                                            .border(0.75.dp, t.textPrimary.copy(alpha = 0.22f), CircleShape)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .width(0.5.dp)
                                    .height(20.dp)
                                    .background(t.divider)
                            )

                            // 细 / 中 / 粗三档笔触圆点
                            PenThickness.entries.forEach { level ->
                                val selected = penThickness == level
                                Box(
                                    modifier = Modifier
                                        .widePressScale(pressedScale = 0.90f)
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) t.pill else Color.Transparent)
                                        .clickable {
                                            penThickness = level
                                            tool = NoteTool.PEN
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(level.dotDp.dp)
                                            .clip(CircleShape)
                                            .background(t.textPrimary)
                                    )
                                }
                            }
                        }
                    }
                }

                // ── 圈画 / 即圈即问覆盖层（精准覆盖笔记全铺区，不含 AI 面板）──
                capturedScreen?.let { shot ->
                    LassoCaptureOverlay(
                        screenshot = shot,
                        mode = lassoMode,
                        onCaptured = { attachment ->
                            val currentLassoMode = lassoMode
                            capturedScreen = null
                            aiMode = preLassoMode
                            // 圈完只作为附件放进输入框，由用户自己写要 AI 做什么，绝不自动发送
                            aiSession.addAttachment(attachment)
                        },
                        onCancel = {
                            capturedScreen = null
                            aiMode = preLassoMode
                        }
                    )
                }
            }
        }

        // ── 左边缘吸附预览槽 ──
        AnimatedVisibility(
            visible = showDockGhost && aiMode == NoteAiMode.FLOATING && capturedScreen == null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            WideDockGhostPreview(width = NOTE_DOCKED_PANEL_WIDTH)
        }

        // ── 半透明轻透磨砂 AI 浮窗 ──
        AnimatedVisibility(
            visible = aiMode == NoteAiMode.FLOATING && capturedScreen == null,
            enter = if (motionEnabled) {
                fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = WideMotion.springSnappy())
            } else fadeIn(tween(0)),
            exit = if (motionEnabled) {
                fadeOut(tween(130)) + scaleOut(targetScale = 0.94f, animationSpec = tween(130))
            } else fadeOut(tween(0))
        ) {
            NoteAiFloatingWindow(
                session = aiSession,
                settings = settings,
                onRequestLasso = { startLassoCapture(it) },
                onDockLeft = {
                    showDockGhost = false
                    aiMode = NoteAiMode.DOCKED_LEFT
                },
                onDockPreviewChange = { showDockGhost = it },
                onOpenAiSettings = onOpenAiSettings,
                onClose = {
                    showDockGhost = false
                    aiMode = NoteAiMode.CLOSED
                }
            )
        }
    }

    if (showRenameDialog) {
        RenameNotebookDialog(
            initialTitle = notebook.title,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newTitle ->
                showRenameDialog = false
                if (newTitle.isNotBlank() && newTitle != notebook.title) {
                    notebook = notebook.copy(title = newTitle, updatedAt = System.currentTimeMillis())
                    dirtyVersion++
                }
            }
        )
    }
}

@Composable
private fun RenameNotebookDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val t = rememberWideTokens()
    var title by remember { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = t.cardSolid,
        shape = RoundedCornerShape(22.dp),
        title = { Text("重命名笔记", fontWeight = FontWeight.SemiBold, color = t.textPrimary) },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(40) },
                singleLine = true,
                textStyle = TextStyle(fontSize = 15.sp, color = t.textPrimary),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = t.pill,
                    unfocusedContainerColor = t.pill,
                    focusedBorderColor = t.accent,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title.trim()) }) {
                Text("保存", color = t.accentText, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = t.textSecondary) }
        }
    )
}

/**
 * 全铺满画布单页（无白纸卡片框、无宽边距、主题跟随深/浅画布 + 主题自适应对比墨色）：
 * - Committed Ink：离屏 ARGB_8888 位图烘焙，画布宽随停靠分屏改变时自动按归一化坐标重烘焙对齐
 * - Wet Ink：可变 ArrayList + 增量 Path + 手写笔压感
 * - 交互：默认仅手写笔落墨、手指原生滚页；手指书写开启后单指落墨、双指取消笔迹并交由列表滚动
 */
@Composable
private fun NoteFullBleedPageCanvas(
    page: NotePage,
    isDarkCanvas: Boolean,
    tool: NoteTool,
    fingerDrawEnabled: Boolean,
    penColorArgb: Long,
    penWidthNorm: Float,
    onBoundsChanged: (String, Rect) -> Unit,
    onCrossPageBegin: (fromPageId: String, rootPos: Offset, colorArgb: Long, widthNorm: Float) -> Unit,
    onCrossPageMove: (rootPos: Offset, widthNorm: Float) -> Unit,
    onCrossPageEnd: (commit: Boolean) -> Unit,
    onWritingActiveChange: (Boolean) -> Unit,
    onTwoFingerScroll: (deltaY: Float) -> Unit,
    onTwoFingerScrollEnd: () -> Unit,
    onCommitStroke: (NoteStroke) -> Unit,
    onCommitErase: (beforeStrokes: List<NoteStroke>, afterStrokes: List<NoteStroke>) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestPage by rememberUpdatedState(page)
    val latestTool by rememberUpdatedState(tool)
    val latestFingerDraw by rememberUpdatedState(fingerDrawEnabled)
    val latestColor by rememberUpdatedState(penColorArgb)
    val latestWidth by rememberUpdatedState(penWidthNorm)
    val latestTwoFingerScroll by rememberUpdatedState(onTwoFingerScroll)
    val latestTwoFingerScrollEnd by rememberUpdatedState(onTwoFingerScrollEnd)
    val latestWritingCb by rememberUpdatedState(onWritingActiveChange)
    val latestBoundsCb by rememberUpdatedState(onBoundsChanged)
    val latestCrossBegin by rememberUpdatedState(onCrossPageBegin)
    val latestCrossMove by rememberUpdatedState(onCrossPageMove)
    val latestCrossEnd by rememberUpdatedState(onCrossPageEnd)
    val pageBoundsRef = remember(page.id) { arrayOf(Rect.Zero) }

    var erasingIds by remember(page.id) { mutableStateOf<Set<String>>(emptySet()) }

    val bakedHolder = remember(page.id) { CommittedInkCache() }
    DisposableEffect(page.id) {
        onDispose { bakedHolder.release() }
    }

    val wetPoints = remember(page.id) { ArrayList<NotePoint>(128) }
    val wetPath = remember(page.id) { Path() }
    var wetWidthNorm by remember(page.id) { mutableFloatStateOf(penWidthNorm) }
    var wetColorArgb by remember(page.id) { mutableLongStateOf(penColorArgb) }
    var wetTick by remember(page.id) { mutableIntStateOf(0) }

    fun clearWetInk() {
        if (wetPoints.isNotEmpty()) {
            wetPoints.clear()
            wetPath.reset()
            wetTick++
        }
    }

    Canvas(
        modifier = modifier
            .aspectRatio(NoteDefaults.A4_ASPECT_RATIO)
            .onGloballyPositioned { coords ->
                val origin = coords.positionInRoot()
                val rect = Rect(
                    origin.x,
                    origin.y,
                    origin.x + coords.size.width,
                    origin.y + coords.size.height
                )
                pageBoundsRef[0] = rect
                latestBoundsCb(page.id, rect)
            }
            .pointerInput(page.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val isStylus = down.type == PointerType.Stylus
                    if (!NoteGeometry.shouldAcceptInkPointer(isStylus, latestFingerDraw, activePointerCount = 1)) {
                        return@awaitEachGesture
                    }

                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val startX = (down.position.x / w).coerceIn(0f, 1f)
                    val startY = (down.position.y / h).coerceIn(0f, 1f)

                    if (latestTool == NoteTool.PEN) {
                        down.consume()
                        latestWritingCb(true)
                        wetPoints.clear()
                        wetPath.reset()
                        wetPoints.add(NotePoint(startX, startY))
                        wetPath.moveTo(startX * w, startY * h)
                        wetColorArgb = latestColor
                        var pressureSum = if (isStylus && down.pressure > 0f) down.pressure else 0f
                        var pressureCount = if (isStylus && down.pressure > 0f) 1 else 0
                        wetWidthNorm = if (isStylus) {
                            NoteGeometry.pressureAdjustedWidth(latestWidth, down.pressure)
                        } else {
                            latestWidth
                        }
                        wetTick++

                        var cancelledByMultiTouch = false
                        var lastTwoFingerY: Float? = null
                        var handedOffToCrossPage = false

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedChanges = event.changes.filter { it.pressed }

                                if (!isStylus && pressedChanges.size > 1) {
                                    if (!cancelledByMultiTouch) {
                                        cancelledByMultiTouch = true
                                        if (handedOffToCrossPage) {
                                            latestCrossEnd(false)
                                            handedOffToCrossPage = false
                                        }
                                        clearWetInk()
                                        lastTwoFingerY = pressedChanges.map { it.position.y }.average().toFloat()
                                    } else {
                                        val avgY = pressedChanges.map { it.position.y }.average().toFloat()
                                        val prevY = lastTwoFingerY
                                        if (prevY != null) {
                                            latestTwoFingerScroll(avgY - prevY)
                                        }
                                        lastTwoFingerY = avgY
                                    }
                                    pressedChanges.forEach { it.consume() }
                                    continue
                                }

                                if (cancelledByMultiTouch) {
                                    if (pressedChanges.isEmpty()) break
                                    lastTwoFingerY = null
                                    continue
                                }

                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                change.consume()

                                val pageRect = pageBoundsRef[0]
                                val rootPos = Offset(
                                    pageRect.left + change.position.x,
                                    pageRect.top + change.position.y
                                )

                                if (handedOffToCrossPage) {
                                    val wNow = if (isStylus && change.pressure > 0f) {
                                        NoteGeometry.pressureAdjustedWidth(latestWidth, change.pressure)
                                    } else {
                                        latestWidth
                                    }
                                    latestCrossMove(rootPos, wNow)
                                    continue
                                }

                                if (change.position.y < 0f || change.position.y > h) {
                                    // 笔尖越过当前页：把当前页剩余部分收边并提交，余下交给跨页墨迹层
                                    val edgeX = (change.position.x / w).coerceIn(0f, 1f)
                                    val edgeY = if (change.position.y > h) 1f else 0f
                                    val lastWet = wetPoints.last()
                                    val edgeDist = hypot(
                                        ((edgeX - lastWet.x) * w).toDouble(),
                                        ((edgeY - lastWet.y) * h).toDouble()
                                    )
                                    if (edgeDist >= 0.5) {
                                        val px = edgeX * w
                                        val py = edgeY * h
                                        if (wetPoints.size == 1) {
                                            wetPath.lineTo(px, py)
                                        } else {
                                            val prevX = lastWet.x * w
                                            val prevY = lastWet.y * h
                                            wetPath.quadraticTo(prevX, prevY, (prevX + px) * 0.5f, (prevY + py) * 0.5f)
                                        }
                                        wetPoints.add(NotePoint(edgeX, edgeY))
                                        wetTick++
                                    }
                                    val finalWidth = if (isStylus && pressureCount > 0) {
                                        NoteGeometry.pressureAdjustedWidth(latestWidth, pressureSum / pressureCount)
                                    } else {
                                        latestWidth
                                    }
                                    val committed = NoteStroke(
                                        id = NoteStore.newId(),
                                        colorArgb = wetColorArgb,
                                        widthNorm = finalWidth,
                                        points = ArrayList(wetPoints)
                                    )
                                    val colorNow = wetColorArgb
                                    clearWetInk()
                                    onCommitStroke(committed)
                                    handedOffToCrossPage = true
                                    latestCrossBegin(page.id, rootPos, colorNow, finalWidth)
                                    continue
                                }

                                val nx = (change.position.x / w).coerceIn(0f, 1f)
                                val ny = (change.position.y / h).coerceIn(0f, 1f)
                                val last = wetPoints.last()
                                val distPx = hypot(((nx - last.x) * w).toDouble(), ((ny - last.y) * h).toDouble())
                                if (distPx >= 1.5) {
                                    val px = nx * w
                                    val py = ny * h
                                    if (wetPoints.size == 1) {
                                        wetPath.lineTo(px, py)
                                    } else {
                                        val prevX = last.x * w
                                        val prevY = last.y * h
                                        wetPath.quadraticTo(prevX, prevY, (prevX + px) * 0.5f, (prevY + py) * 0.5f)
                                    }
                                    wetPoints.add(NotePoint(nx, ny))
                                    if (isStylus && change.pressure > 0f) {
                                        pressureSum += change.pressure
                                        pressureCount++
                                        wetWidthNorm = NoteGeometry.pressureAdjustedWidth(
                                            latestWidth,
                                            pressureSum / pressureCount
                                        )
                                    }
                                    wetTick++
                                }
                            }
                        } finally {
                            latestWritingCb(false)
                            if (handedOffToCrossPage) {
                                latestCrossEnd(true)
                            } else if (!cancelledByMultiTouch && wetPoints.isNotEmpty()) {
                                val finalWidth = if (isStylus && pressureCount > 0) {
                                    NoteGeometry.pressureAdjustedWidth(latestWidth, pressureSum / pressureCount)
                                } else {
                                    latestWidth
                                }
                                val committed = NoteStroke(
                                    id = NoteStore.newId(),
                                    colorArgb = wetColorArgb,
                                    widthNorm = finalWidth,
                                    points = ArrayList(wetPoints)
                                )
                                clearWetInk()
                                onCommitStroke(committed)
                            } else {
                                clearWetInk()
                            }
                            if (cancelledByMultiTouch) latestTwoFingerScrollEnd()
                        }
                    } else {
                        down.consume()
                        latestWritingCb(true)
                        val beforeStrokes = latestPage.strokes
                        val hitSet = LinkedHashSet<String>()
                        hitSet.addAll(NoteGeometry.findHitStrokeIds(beforeStrokes, startX, startY))
                        if (hitSet.isNotEmpty()) {
                            erasingIds = hitSet.toSet()
                        }

                        var cancelledByMultiTouch = false
                        var lastTwoFingerY: Float? = null

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedChanges = event.changes.filter { it.pressed }

                                if (!isStylus && pressedChanges.size > 1) {
                                    if (!cancelledByMultiTouch) {
                                        cancelledByMultiTouch = true
                                        erasingIds = emptySet()
                                        hitSet.clear()
                                        lastTwoFingerY = pressedChanges.map { it.position.y }.average().toFloat()
                                    } else {
                                        val avgY = pressedChanges.map { it.position.y }.average().toFloat()
                                        val prevY = lastTwoFingerY
                                        if (prevY != null) {
                                            latestTwoFingerScroll(avgY - prevY)
                                        }
                                        lastTwoFingerY = avgY
                                    }
                                    pressedChanges.forEach { it.consume() }
                                    continue
                                }

                                if (cancelledByMultiTouch) {
                                    if (pressedChanges.isEmpty()) break
                                    lastTwoFingerY = null
                                    continue
                                }

                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                change.consume()
                                val nx = (change.position.x / w).coerceIn(0f, 1f)
                                val ny = (change.position.y / h).coerceIn(0f, 1f)
                                val newlyHit = NoteGeometry.findHitStrokeIds(beforeStrokes, nx, ny)
                                if (newlyHit.isNotEmpty() && hitSet.addAll(newlyHit)) {
                                    erasingIds = hitSet.toSet()
                                }
                            }
                        } finally {
                            latestWritingCb(false)
                            if (!cancelledByMultiTouch && hitSet.isNotEmpty()) {
                                val remaining = beforeStrokes.filterNot { it.id in hitSet }
                                onCommitErase(beforeStrokes, remaining)
                            }
                            erasingIds = emptySet()
                            if (cancelledByMultiTouch) latestTwoFingerScrollEnd()
                        }
                    }
                }
            }
    ) {
        // 在绘制阶段读取 erasingIds，橡皮拖动命中新笔迹时直接令本 Canvas 失效重绘（即时预览）
        val hiddenNow = erasingIds
        val widthPx = size.width.toInt()
        val heightPx = size.height.toInt()
        val bakedNow = if (widthPx > 0 && heightPx > 0) {
            bakedHolder.imageFor(
                strokes = page.strokes,
                hiddenIds = hiddenNow,
                widthPx = widthPx,
                heightPx = heightPx,
                isDarkCanvas = isDarkCanvas
            )
        } else {
            null
        }
        if (bakedNow != null) {
            drawImage(bakedNow)
        }

        val tick = wetTick
        if (tick >= 0 && wetPoints.isNotEmpty()) {
            val strokePx = (wetWidthNorm * size.width).coerceAtLeast(1.5f)
            val color = Color(NoteGeometry.displayStrokeColorArgb(wetColorArgb, isDarkCanvas))
            if (wetPoints.size == 1) {
                drawCircle(
                    color = color,
                    radius = strokePx * 0.55f,
                    center = Offset(wetPoints[0].x * size.width, wetPoints[0].y * size.height)
                )
            } else {
                drawPath(
                    path = wetPath,
                    color = color,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

private class CommittedInkCache {
    private var bitmap: Bitmap? = null
    private var imageBitmap: ImageBitmap? = null
    private var androidCanvas: android.graphics.Canvas? = null
    private var cachedStrokes: List<NoteStroke>? = null
    private var cachedHiddenIds: Set<String>? = null
    private var cachedWidthPx: Int = -1
    private var cachedHeightPx: Int = -1
    private var cachedDark: Boolean? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val reusablePath = android.graphics.Path()

    /** 绘制阶段入口：仅在笔迹/擦除隐藏集/尺寸/主题变化时重烘焙，拖动橡皮时命中变化立即复写位图。 */
    fun imageFor(
        strokes: List<NoteStroke>,
        hiddenIds: Set<String>,
        widthPx: Int,
        heightPx: Int,
        isDarkCanvas: Boolean
    ): ImageBitmap? {
        if (widthPx <= 0 || heightPx <= 0) return null
        if (strokes === cachedStrokes &&
            hiddenIds == cachedHiddenIds &&
            widthPx == cachedWidthPx &&
            heightPx == cachedHeightPx &&
            isDarkCanvas == cachedDark
        ) {
            return imageBitmap
        }
        val result = bake(strokes, hiddenIds, widthPx, heightPx, isDarkCanvas)
        cachedStrokes = strokes
        cachedHiddenIds = hiddenIds
        cachedWidthPx = widthPx
        cachedHeightPx = heightPx
        cachedDark = isDarkCanvas
        return result
    }

    fun bake(
        strokes: List<NoteStroke>,
        hiddenIds: Set<String>,
        widthPx: Int,
        heightPx: Int,
        isDarkCanvas: Boolean
    ): ImageBitmap? {
        if (widthPx <= 0 || heightPx <= 0) return null
        val cur = bitmap
        if (cur == null || cur.isRecycled || cur.width != widthPx || cur.height != heightPx) {
            cur?.takeIf { !it.isRecycled }?.recycle()
            val fresh = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            bitmap = fresh
            imageBitmap = fresh.asImageBitmap()
            androidCanvas = android.graphics.Canvas(fresh)
        }
        val target = bitmap ?: return null
        val canvas = androidCanvas ?: return null
        target.eraseColor(android.graphics.Color.TRANSPARENT)

        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        for (stroke in strokes) {
            if (stroke.id in hiddenIds) continue
            val pts = stroke.points
            if (pts.isEmpty()) continue
            val strokePx = (stroke.widthNorm * w).coerceAtLeast(1.5f)
            val argb = NoteGeometry.displayStrokeColorArgb(stroke.colorArgb, isDarkCanvas).toInt()
            if (pts.size == 1) {
                dotPaint.color = argb
                canvas.drawCircle(pts[0].x * w, pts[0].y * h, strokePx * 0.55f, dotPaint)
            } else {
                paint.color = argb
                paint.strokeWidth = strokePx
                reusablePath.reset()
                reusablePath.moveTo(pts[0].x * w, pts[0].y * h)
                if (pts.size == 2) {
                    reusablePath.lineTo(pts[1].x * w, pts[1].y * h)
                } else {
                    for (i in 1 until pts.size - 1) {
                        val cx = pts[i].x * w
                        val cy = pts[i].y * h
                        val nx = pts[i + 1].x * w
                        val ny = pts[i + 1].y * h
                        reusablePath.quadTo(cx, cy, (cx + nx) * 0.5f, (cy + ny) * 0.5f)
                    }
                    val last = pts.last()
                    reusablePath.lineTo(last.x * w, last.y * h)
                }
                canvas.drawPath(reusablePath, paint)
            }
        }
        return imageBitmap
    }

    fun release() {
        bitmap?.takeIf { !it.isRecycled }?.recycle()
        bitmap = null
        imageBitmap = null
        androidCanvas = null
        cachedStrokes = null
        cachedHiddenIds = null
        cachedWidthPx = -1
        cachedHeightPx = -1
        cachedDark = null
    }
}

private fun formatNoteTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    return SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(timestamp))
}

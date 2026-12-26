package com.bistu.allthebistu.ui.wide

import android.graphics.Bitmap
import android.graphics.ImageDecoder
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.notes.NoteBottomAutoAppendTracker
import com.bistu.allthebistu.data.notes.NoteDefaults
import com.bistu.allthebistu.data.notes.NoteGeometry
import com.bistu.allthebistu.data.notes.NotePage
import com.bistu.allthebistu.data.notes.NotePaperStyle
import com.bistu.allthebistu.data.notes.NotePaperTint
import com.bistu.allthebistu.data.notes.NotePoint
import com.bistu.allthebistu.data.notes.NoteStore
import com.bistu.allthebistu.data.notes.NoteStroke
import com.bistu.allthebistu.data.notes.Notebook
import com.bistu.allthebistu.data.notes.NotebookSummary
import com.bistu.allthebistu.data.notes.PageUndoRedoStack
import com.bistu.allthebistu.data.prefs.AppSettings
import com.bistu.allthebistu.ui.icons.MonoIcons
import com.bistu.allthebistu.ui.theme.glassEdge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    var showPaperDialog by remember { mutableStateOf(false) }
    var paperUrl by remember { mutableStateOf("") }
    var importingPaper by remember { mutableStateOf(false) }
    var paperImportError by remember { mutableStateOf<String?>(null) }
    var paperImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var isWritingActive by remember { mutableStateOf(false) }

    LaunchedEffect(notebook.paperCustomFile) {
        val fileName = notebook.paperCustomFile
        paperImage = if (fileName.isNullOrBlank()) {
            null
        } else {
            decodePaperImage(store.paperFile(fileName))
        }
    }

    fun updatePaper(
        style: String = notebook.paperStyle,
        tint: String = notebook.paperTint,
        customFile: String? = notebook.paperCustomFile
    ) {
        val normalizedStyle = NotePaperStyle.normalize(style)
        val hasCustom = !customFile.isNullOrBlank()
        val effectiveStyle = if (normalizedStyle == NotePaperStyle.CUSTOM && !hasCustom) {
            NotePaperStyle.BLANK
        } else normalizedStyle
        val normalizedTint = NotePaperTint.normalize(tint)
        if (notebook.paperStyle == effectiveStyle &&
            notebook.paperTint == normalizedTint &&
            notebook.paperCustomFile == customFile
        ) return
        notebook = notebook.copy(
            paperStyle = effectiveStyle,
            paperTint = normalizedTint,
            paperCustomFile = customFile,
            updatedAt = System.currentTimeMillis()
        )
        dirtyVersion++
    }

    fun importPaperFromNetwork() {
        if (importingPaper) return
        val raw = paperUrl.trim()
        if (raw.isEmpty()) {
            paperImportError = "请输入图片链接"
            return
        }
        importingPaper = true
        paperImportError = null
        scope.launch {
            val result = store.importPaperFromUrl(raw)
            importingPaper = false
            result.onSuccess { fileName ->
                paperUrl = ""
                paperImportError = null
                updatePaper(style = NotePaperStyle.CUSTOM, customFile = fileName)
                Toast.makeText(context, "已导入自定义纸张", Toast.LENGTH_SHORT).show()
            }.onFailure { error ->
                paperImportError = error.message ?: "导入失败，请检查链接"
            }
        }
    }
    val fingerDrawEnabled = settings.noteFingerDrawEnabled
    val latestFingerDrawEnabled by rememberUpdatedState(fingerDrawEnabled)
    val latestTool by rememberUpdatedState(tool)
    val latestPenColor by rememberUpdatedState(penColorArgb)
    val latestPenWidth by rememberUpdatedState(penThickness.widthNorm)
    var dockedPanelWidthDp by rememberSaveable { mutableFloatStateOf(312f) }

    // 跨页书写：各页画布在 root 中的实时矩形、视口/覆盖层坐标原点与分段笔迹
    val pageBounds = remember(initialNotebook.id) { mutableMapOf<String, Rect>() }
    val viewportOrigin = remember { arrayOf(Offset.Zero) }
    val viewportSize = remember { arrayOf(IntSize.Zero) }
    val topBarBottomRoot = remember { floatArrayOf(0f) }
    val overlayOrigin = remember { arrayOf(Offset.Zero) }
    // 笔尖靠近视口上下边缘时的自动滚动状态（真机连续跨页书写关键）
    var edgeScrollActive by remember { mutableStateOf(false) }
    var edgeScrollSpeed by remember { mutableFloatStateOf(0f) }
    val latestPointerRoot = remember { arrayOf(Offset.Zero) }
    val latestPointerWidth = remember { floatArrayOf(NoteDefaults.STROKE_WIDTH_MEDIUM) }
    val crossPageSegments = remember(initialNotebook.id) { mutableListOf<CrossPageSegment>() }
    val crossPageActive = remember { booleanArrayOf(false) }
    val crossPageFromPageId = remember { arrayOfNulls<String>(1) }
    var crossPageColorArgb by remember { mutableLongStateOf(NoteDefaults.INK_BLACK) }
    var crossPageTick by remember { mutableIntStateOf(0) }
    val erasingByPage = remember(initialNotebook.id) { mutableStateMapOf<String, Set<String>>() }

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
            val prevSeg = crossPageSegments.lastOrNull()
            val prevId = prevSeg?.pageId ?: crossPageFromPageId[0]
            val prevIdx = notebook.pages.indexOfFirst { it.id == prevId }
            val newIdx = notebook.pages.indexOfFirst { it.id == pageId }
            seg = CrossPageSegment(pageId)
            crossPageSegments.add(seg)
            if (prevIdx >= 0 && newIdx >= 0 && newIdx != prevIdx) {
                val prevLast = prevSeg?.points?.lastOrNull()
                val px = prevLast?.x ?: nx
                val py = prevLast?.y ?: if (newIdx > prevIdx) 1f else 0f
                // 按上一页末点与当前页当前点的连线，插值出页缝处的准确 x；
                // 并把上一页段补到页边、新页段从同一点开始，保证无缝且不位移。
                val anchorX = if (newIdx > prevIdx) {
                    val remainPrev = (1f - py).coerceAtLeast(0f)
                    val intoNew = ny.coerceIn(0f, 1f)
                    val denom = remainPrev + intoNew
                    if (denom > 1e-5f) px + (nx - px) * (remainPrev / denom) else nx
                } else {
                    val remainPrev = py.coerceAtLeast(0f)
                    val intoNew = (1f - ny).coerceAtLeast(0f)
                    val denom = remainPrev + intoNew
                    if (denom > 1e-5f) px + (nx - px) * (remainPrev / denom) else nx
                }.coerceIn(0f, 1f)
                if (prevSeg != null && prevLast != null) {
                    val prevEdgeY = if (newIdx > prevIdx) 1f else 0f
                    if (kotlin.math.abs(prevLast.y - prevEdgeY) > 1e-4f) {
                        prevSeg.points.add(NotePoint(anchorX, prevEdgeY))
                    }
                }
                val newEdgeY = if (newIdx > prevIdx) 0f else 1f
                seg.points.add(NotePoint(anchorX, newEdgeY))
                seg.widthSum += widthNorm
                seg.widthCount += 1
                crossPageTick++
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

    fun addPage(autoAppend: Boolean = false, animateScroll: Boolean = true) {
        val newPage = NotePage(id = NoteStore.newId())
        val updated = notebook.pages + newPage
        notebook = notebook.copy(pages = updated, updatedAt = System.currentTimeMillis())
        dirtyVersion++
        if (autoAppend) {
            Toast.makeText(context, "已自动添加第 ${updated.size} 页", Toast.LENGTH_SHORT).show()
            if (animateScroll) {
                scope.launch {
                    withFrameNanos { }
                    listState.animateScrollBy(140f)
                }
            }
        } else if (animateScroll) {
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

    // ── 真机连续跨页/长页书写：笔尖在视口上下边缘停留时自动滚动并持续出墨 ──
    val edgeZonePx = with(density) { 112.dp.toPx() }
    val edgeMaxSpeedPx = with(density) { 12.dp.toPx() }

    fun updateEdgeScroll(rootY: Float) {
        val viewTop = viewportOrigin[0].y
        val viewBottom = viewTop + viewportSize[0].height
        val topStart = topBarBottomRoot[0] + edgeZonePx
        val bottomStart = viewBottom - edgeZonePx
        edgeScrollSpeed = when {
            rootY >= bottomStart -> {
                val fraction = ((rootY - bottomStart) / edgeZonePx).coerceIn(0f, 1f)
                edgeMaxSpeedPx * (0.25f + 0.75f * fraction)
            }
            rootY <= topStart -> {
                val fraction = ((topStart - rootY) / edgeZonePx).coerceIn(0f, 1f)
                -edgeMaxSpeedPx * (0.25f + 0.75f * fraction)
            }
            else -> 0f
        }
    }

    LaunchedEffect(edgeScrollActive) {
        if (!edgeScrollActive) return@LaunchedEffect
        var lastAppendAt = 0L
        while (edgeScrollActive) {
            val speed = edgeScrollSpeed
            if (speed == 0f || !edgeScrollActive) {
                withFrameNanos { }
                continue
            }
            val consumed = listState.scrollBy(speed)
            // 下一帧布局完成、pageBounds 更新后再按同一笔尖位置续墨
            withFrameNanos { }
            if (!edgeScrollActive) break
            moveCrossPage(latestPointerRoot[0], latestPointerWidth[0])
            if (speed > 0f && consumed < speed * 0.25f && !listState.canScrollForward) {
                val now = System.currentTimeMillis()
                if (now - lastAppendAt >= 650L) {
                    lastAppendAt = now
                    addPage(autoAppend = true, animateScroll = false)
                    withFrameNanos { }
                }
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(if (t.isDark) Color.Black else Color.White)
    ) {
        // 分屏面板宽度可拖动：默认 312dp，左栏不小于 248dp，右侧画布至少保留 380dp
        val dockedMinWidth = 248.dp
        val dockedMaxWidth = (maxWidth - 380.dp).coerceAtLeast(dockedMinWidth)
        val dockedPanelWidth = dockedPanelWidthDp.dp.coerceIn(dockedMinWidth, dockedMaxWidth)

        Row(modifier = Modifier.fillMaxSize()) {
            // ── 左侧停靠分屏态 AI 面板（可拖动分隔条调整宽度 + Split View 极细分隔中缝）──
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
                        .noteAiGlassSurface(t = t, shape = NOTE_AI_DOCKED_GLASS_SHAPE)
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    NoteAiDockedPanel(
                        session = aiSession,
                        settings = settings,
                        onRequestLasso = { startLassoCapture(it) },
                        onUndockToFloat = { aiMode = NoteAiMode.FLOATING },
                        onOpenAiSettings = onOpenAiSettings,
                        onClose = { aiMode = NoteAiMode.CLOSED },
                        panelWidth = dockedPanelWidth
                    )
                    AppleSplitDivider(
                        onDragDelta = { dxPx ->
                            val next = dockedPanelWidthDp + dxPx / density.density
                            dockedPanelWidthDp = next.coerceIn(dockedMinWidth.value, dockedMaxWidth.value)
                        }
                    )
                }
            }

            // ── 右侧全铺满画布区（从边缘铺满四边，手写面积最大化）──
            val topBarHeight = 56.dp
            val canvasTopPadding = with(density) {
                WindowInsets.statusBars.getTop(this).toDp()
            } + topBarHeight

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // GraphicsLayer 记录带纸面背景的完整画布，保证圈选 PNG 自带底图、跨主题永不隐形
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned {
                            viewportOrigin[0] = it.positionInRoot()
                            viewportSize[0] = it.size
                        }
                        .pointerInput(Unit) {
                            // 视口级统一书写指针：笔迹不再受单页 Canvas 边界裁剪/取消，可连续跨页并实时显示
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val isStylus = down.type == PointerType.Stylus
                                if (!NoteGeometry.shouldAcceptInkPointer(
                                        isStylus = isStylus,
                                        fingerDrawEnabled = latestFingerDrawEnabled,
                                        activePointerCount = 1
                                    )
                                ) {
                                    return@awaitEachGesture
                                }
                                val origin0 = viewportOrigin[0]
                                val downRoot = Offset(origin0.x + down.position.x, origin0.y + down.position.y)
                                if (downRoot.y <= topBarBottomRoot[0]) return@awaitEachGesture
                                val hit = pageAtRoot(downRoot) ?: return@awaitEachGesture

                                down.consume()
                                isWritingActive = true
                                if (showPenPopover) showPenPopover = false

                                val penMode = latestTool == NoteTool.PEN
                                val baseWidth = latestPenWidth
                                var cancelledByMultiTouch = false
                                var lastTwoFingerY: Float? = null
                                var cancelLiveInk: () -> Unit = {}
                                var commitLiveInk: () -> Unit = {}
                                var eraseAtRoot: (Offset) -> Unit = {}

                                if (penMode) {
                                    val colorNow = latestPenColor
                                    val startWidth = if (isStylus && down.pressure > 0f) {
                                        NoteGeometry.pressureAdjustedWidth(baseWidth, down.pressure)
                                    } else baseWidth
                                    latestPointerRoot[0] = downRoot
                                    latestPointerWidth[0] = startWidth
                                    beginCrossPage(hit.first, downRoot, colorNow, startWidth)
                                    edgeScrollActive = true
                                    updateEdgeScroll(downRoot.y)
                                    cancelLiveInk = {
                                        edgeScrollActive = false
                                        edgeScrollSpeed = 0f
                                        endCrossPage(commit = false)
                                    }
                                    commitLiveInk = {
                                        edgeScrollActive = false
                                        edgeScrollSpeed = 0f
                                        endCrossPage(commit = true)
                                    }
                                } else {
                                    val beforeByPage = notebook.pages.associate { it.id to it.strokes }
                                    val hitByPage = mutableMapOf<String, MutableSet<String>>()
                                    eraseAtRoot = { root ->
                                        val located = pageAtRoot(root)
                                        if (located != null) {
                                            val pageId = located.first
                                            val rect = located.second
                                            val before = beforeByPage[pageId]
                                            if (before != null) {
                                                val nx = ((root.x - rect.left) / rect.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                val ny = ((root.y - rect.top) / rect.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                val newly = NoteGeometry.findHitStrokeIds(before, nx, ny)
                                                if (newly.isNotEmpty()) {
                                                    val hits = hitByPage.getOrPut(pageId) { LinkedHashSet() }
                                                    if (hits.addAll(newly)) {
                                                        erasingByPage[pageId] = hits.toSet()
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    eraseAtRoot(downRoot)
                                    cancelLiveInk = {
                                        hitByPage.clear()
                                        erasingByPage.clear()
                                    }
                                    commitLiveInk = {
                                        hitByPage.forEach { (pageId, hitIds) ->
                                            val before = beforeByPage[pageId]
                                            if (before != null && hitIds.isNotEmpty()) {
                                                historyByPage.getOrPut(pageId) { PageUndoRedoStack() }
                                                    .recordBeforeChange(before)
                                                historyTick++
                                                mutatePage(pageId, recordHistory = false) { strokes ->
                                                    strokes.filterNot { it.id in hitIds }
                                                }
                                            }
                                        }
                                        erasingByPage.clear()
                                    }
                                }

                                try {
                                    while (true) {
                                        // Initial 阶段先于子节点消费笔迹，防止 LazyColumn 滚动组件抢走手写笔事件
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val pressedChanges = event.changes.filter { it.pressed }

                                        // 非手写笔多指：取消本次落墨/擦除，转为双指拖动滚动列表并保留底部自动加页
                                        if (!isStylus && pressedChanges.size > 1) {
                                            if (!cancelledByMultiTouch) {
                                                cancelledByMultiTouch = true
                                                cancelLiveInk()
                                                lastTwoFingerY = pressedChanges.map { it.position.y }.average().toFloat()
                                            } else {
                                                val avgY = pressedChanges.map { it.position.y }.average().toFloat()
                                                val prevY = lastTwoFingerY
                                                if (prevY != null) {
                                                    val deltaY = avgY - prevY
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
                                        event.changes.forEach { it.consume() }

                                        val originNow = viewportOrigin[0]
                                        val wNow = if (penMode) {
                                            if (isStylus && change.pressure > 0f) {
                                                NoteGeometry.pressureAdjustedWidth(baseWidth, change.pressure)
                                            } else baseWidth
                                        } else 0f

                                        // 处理 Android 合并的历史采样点，避免快速斜向滑动丢中间轨迹
                                        if (penMode) {
                                            change.historical.forEach { hc ->
                                                val histRoot = Offset(
                                                    originNow.x + hc.position.x,
                                                    originNow.y + hc.position.y
                                                )
                                                moveCrossPage(histRoot, wNow)
                                            }
                                        }

                                        val rootPos = Offset(
                                            originNow.x + change.position.x,
                                            originNow.y + change.position.y
                                        )

                                        // 抬笔（ACTION_UP）也带最终坐标：先补上最后一段再结束，避免斜向甩笔缺一截
                                        if (!change.pressed) {
                                            if (penMode) {
                                                latestPointerRoot[0] = rootPos
                                                latestPointerWidth[0] = wNow
                                                moveCrossPage(rootPos, wNow)
                                            } else {
                                                eraseAtRoot(rootPos)
                                            }
                                            break
                                        }

                                        if (penMode) {
                                            latestPointerRoot[0] = rootPos
                                            latestPointerWidth[0] = wNow
                                            moveCrossPage(rootPos, wNow)
                                            updateEdgeScroll(rootPos.y)
                                        } else {
                                            eraseAtRoot(rootPos)
                                        }
                                    }
                                } finally {
                                    isWritingActive = false
                                    edgeScrollActive = false
                                    edgeScrollSpeed = 0f
                                    if (cancelledByMultiTouch) {
                                        cancelLiveInk()
                                        autoAppendTracker.onGestureEnd()
                                    } else {
                                        commitLiveInk()
                                    }
                                }
                            }
                        }
                        .drawWithContent {
                            captureLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(captureLayer)
                        }
                ) {
                    // 手写区域绝不叠透明/粉彩桌面：纯纸色满铺，纸张直接贴齐画布四边
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = !isWritingActive,
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(bottomAutoAppendNestedScroll),
                        contentPadding = PaddingValues(top = canvasTopPadding, bottom = 16.dp)
                    ) {
                        itemsIndexed(notebook.pages, key = { _, page -> page.id }) { index, page ->
                            DisposableEffect(page.id) {
                                onDispose { pageBounds.remove(page.id) }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                            ) {
                                NoteFullBleedPageCanvas(
                                    page = page,
                                    isDarkCanvas = t.isDark,
                                    paperStyle = notebook.paperStyle,
                                    paperTint = notebook.paperTint,
                                    paperImage = paperImage,
                                    hiddenStrokeIds = erasingByPage[page.id] ?: emptySet(),
                                    onBoundsChanged = { id, rect -> pageBounds[id] = rect },
                                    modifier = Modifier.fillMaxWidth()
                                )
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

                // ── 顶部低调遮罩：与纸面同色的白/黑半透明渐变，无圆角、无彩色光晕、无阴影 ──
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                topBarBottomRoot[0] = coords.positionInRoot().y + coords.size.height
                            }
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0f to if (t.isDark) Color(0xFA000000) else Color(0xFAFFFFFF),
                                        0.80f to if (t.isDark) Color(0xF2000000) else Color(0xF2FFFFFF),
                                        0.93f to if (t.isDark) Color(0xB3000000) else Color(0xB3FFFFFF),
                                        1f to Color.Transparent
                                    )
                                )
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .height(topBarHeight)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                        // 左组：独立圆形返回钮 + 轻量标题/页码（点标题可改名，长标题省略不挤压右侧工具）
                        AppleCircleButton(
                            icon = MonoIcons.ArrowBack,
                            contentDescription = "返回笔记列表",
                            size = 36.dp,
                            iconSize = 18.dp,
                            onClick = { exitDetail() }
                        )

                        Spacer(Modifier.width(6.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showRenameDialog = true }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = notebook.title,
                                fontSize = 14.sp,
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
                                    fontSize = 11.sp,
                                    color = t.textMuted,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )
                        }

                        // 右组工具整体靠右上角对齐，保留右侧安全留白与组间呼吸感
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {

                        // 书写工具组：直接平铺在整条玻璃顶栏上（笔 / 橡皮 / 撤销 / 重做）
                        // 笔按钮（底部 12×2.5dp 细微墨色胶囊指示，取代突兀圆点补丁）
                        Box(contentAlignment = Alignment.Center) {
                                AppleCircleButton(
                                    icon = MonoIcons.Pen,
                                    contentDescription = "手写笔与调色",
                                    selected = tool == NoteTool.PEN,
                                    size = 36.dp,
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
                                size = 36.dp,
                                iconSize = 18.dp,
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
                                size = 36.dp,
                                iconSize = 18.dp,
                                onClick = { performUndo() }
                            )
                            AppleCircleButton(
                                icon = MonoIcons.Redo,
                                contentDescription = "重做",
                                enabled = canRedo,
                                size = 36.dp,
                                iconSize = 18.dp,
                                onClick = { performRedo() }
                            )

                            // 右组：「…」收纳次级操作 + 独立 AI 开关
                            Box {
                                AppleCircleButton(
                                    icon = MonoIcons.MoreHoriz,
                                    contentDescription = "更多笔记操作",
                                    size = 36.dp,
                                    iconSize = 18.dp,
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
                                    text = { Text("纸张样式与颜色", fontSize = 14.sp, color = t.textPrimary) },
                                    leadingIcon = {
                                        Icon(
                                            MonoIcons.Gallery,
                                            null,
                                            tint = t.textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        paperImportError = null
                                        showPaperDialog = true
                                    }
                                )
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
                            selected = aiMode != NoteAiMode.CLOSED,
                            size = 36.dp,
                            iconSize = 18.dp,
                            onClick = {
                                showPenPopover = false
                                aiMode = if (aiMode == NoteAiMode.CLOSED) NoteAiMode.FLOATING else NoteAiMode.CLOSED
                            }
                        )
                        } // end right tools Row
                    } // end glass bar Row

                } // end glass bar Column

                // ── 点「笔」展开的悬浮轻透磨砂调色 + 细/中/粗小浮层（挂于玻璃顶栏下方，不占位）──
                androidx.compose.animation.AnimatedVisibility(
                    visible = showPenPopover && !isWritingActive,
                    enter = if (motionEnabled) {
                        fadeIn(tween(150)) + scaleIn(initialScale = 0.94f, animationSpec = WideMotion.springSnappy())
                    } else fadeIn(tween(0)),
                    exit = if (motionEnabled) {
                        fadeOut(tween(110)) + scaleOut(targetScale = 0.95f, animationSpec = tween(110))
                    } else fadeOut(tween(0)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(
                            top = with(density) {
                                WindowInsets.statusBars.getTop(this).toDp()
                            } + topBarHeight + 8.dp,
                            end = 18.dp
                        )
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
            WideDockGhostPreview(width = dockedPanelWidth)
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

    if (showPaperDialog) {
        PaperStyleDialog(
            currentStyle = notebook.paperStyle,
            currentTint = notebook.paperTint,
            hasCustom = !notebook.paperCustomFile.isNullOrBlank(),
            customImage = paperImage,
            url = paperUrl,
            onUrlChange = {
                paperUrl = it
                paperImportError = null
            },
            importing = importingPaper,
            importError = paperImportError,
            onImport = { importPaperFromNetwork() },
            onSelectStyle = { style -> updatePaper(style = style) },
            onSelectTint = { tint -> updatePaper(tint = tint) },
            onDismiss = { showPaperDialog = false }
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
 * 纸张样式弹窗：内置底纹（空白/横线/点阵/方格）、纸张底色主题、网络图片导入自定义纸张。
 */
@Composable
private fun PaperStyleDialog(
    currentStyle: String,
    currentTint: String,
    hasCustom: Boolean,
    customImage: ImageBitmap?,
    url: String,
    onUrlChange: (String) -> Unit,
    importing: Boolean,
    importError: String?,
    onImport: () -> Unit,
    onSelectStyle: (String) -> Unit,
    onSelectTint: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val t = rememberWideTokens()
    val normalizedStyle = NotePaperStyle.normalize(currentStyle)
    val normalizedTint = NotePaperTint.normalize(currentTint)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = t.cardSolid,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = MonoIcons.Gallery,
                    contentDescription = null,
                    tint = t.accentText,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "纸张样式",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "底纹样式",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = t.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NotePaperStyle.PRESETS.forEach { style ->
                            PaperStyleChoice(
                                label = NotePaperStyle.label(style),
                                selected = normalizedStyle == style,
                                onClick = { onSelectStyle(style) },
                                modifier = Modifier.weight(1f)
                            ) {
                                PaperPatternPreview(style = style, tint = normalizedTint, customImage = null)
                            }
                        }
                        PaperStyleChoice(
                            label = if (hasCustom) "自定义" else "待导入",
                            selected = normalizedStyle == NotePaperStyle.CUSTOM && hasCustom,
                            enabled = hasCustom,
                            onClick = { onSelectStyle(NotePaperStyle.CUSTOM) },
                            modifier = Modifier.weight(1f)
                        ) {
                            if (customImage != null) {
                                Image(
                                    bitmap = customImage,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(t.pill.copy(alpha = 0.55f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = MonoIcons.Gallery,
                                        contentDescription = null,
                                        tint = t.textMuted,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "纸张颜色",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = t.textSecondary
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = NotePaperTint.label(normalizedTint),
                            fontSize = 12.sp,
                            color = t.accentText,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NotePaperTint.PRESETS.forEach { tint ->
                            val selected = normalizedTint == tint
                            val paperColor = Color(NotePaperTint.paperArgb(tint, t.isDark))
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable { onSelectTint(tint) }
                                    .then(
                                        if (selected) Modifier.border(2.dp, t.accentText, CircleShape)
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(paperColor)
                                        .border(
                                            0.75.dp,
                                            if (t.isDark) Color.White.copy(alpha = 0.18f)
                                            else Color.Black.copy(alpha = 0.10f),
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                    Text(
                        text = "颜色适用于内置底纹；自定义图片按原图色彩显示。",
                        fontSize = 11.5.sp,
                        color = t.textMuted
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "从网络导入纸张",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = t.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = url,
                            onValueChange = { onUrlChange(it.take(600)) },
                            singleLine = true,
                            enabled = !importing,
                            placeholder = {
                                Text(
                                    text = "https://…/paper.png",
                                    fontSize = 13.sp,
                                    color = t.textMuted.copy(alpha = 0.75f)
                                )
                            },
                            textStyle = TextStyle(fontSize = 13.sp, color = t.textPrimary),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = t.pill,
                                unfocusedContainerColor = t.pill,
                                disabledContainerColor = t.pill.copy(alpha = 0.6f),
                                focusedBorderColor = t.accent,
                                unfocusedBorderColor = Color.Transparent,
                                disabledBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (importing || url.isBlank()) t.pill
                                    else t.accent
                                )
                                .clickable(enabled = !importing && url.isNotBlank(), onClick = onImport)
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (importing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = t.onAccent,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "导入",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (url.isBlank()) t.textMuted else t.onAccent
                                )
                            }
                        }
                    }
                    if (importError != null) {
                        Text(
                            text = importError,
                            fontSize = 12.sp,
                            color = t.danger
                        )
                    }
                    Text(
                        text = "支持 PNG / JPG / WebP 图片链接（https）。导入后会保存到本地，可反复选用。",
                        fontSize = 11.5.sp,
                        color = t.textMuted
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("完成", color = t.accentText, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun PaperStyleChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    preview: @Composable () -> Unit
) {
    val t = rememberWideTokens()
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                when {
                    selected -> t.accentSoft
                    else -> t.pill.copy(alpha = 0.5f)
                }
            )
            .border(
                width = if (selected) 1.5.dp else 0.75.dp,
                color = if (selected) t.accent else t.divider,
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(0.5.dp, t.divider, RoundedCornerShape(8.dp))
        ) {
            preview()
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                !enabled -> t.textMuted
                selected -> t.accentText
                else -> t.textPrimary
            },
            maxLines = 1
        )
    }
}

@Composable
private fun PaperPatternPreview(
    style: String,
    tint: String,
    customImage: ImageBitmap?
) {
    val t = rememberWideTokens()
    if (style == NotePaperStyle.CUSTOM && customImage != null) {
        Image(
            bitmap = customImage,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        return
    }
    val paperColor = Color(NotePaperTint.paperArgb(tint, t.isDark))
    val lineColor = Color(NotePaperTint.lineArgb(tint, t.isDark))
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(color = paperColor)
        val w = size.width
        val h = size.height
        when (NotePaperStyle.normalize(style)) {
            NotePaperStyle.LINED -> {
                for (i in 1..5) {
                    val y = h * i / 6f
                    drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.4f)
                }
            }
            NotePaperStyle.DOTTED -> {
                for (row in 1..4) {
                    for (col in 1..5) {
                        drawCircle(
                            color = lineColor,
                            radius = 1.6f,
                            center = Offset(w * col / 6f, h * row / 5f)
                        )
                    }
                }
            }
            NotePaperStyle.GRID -> {
                for (col in 1..4) {
                    val x = w * col / 5f
                    drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                }
                for (row in 1..4) {
                    val y = h * row / 5f
                    drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                }
            }
        }
    }
}

/**
 * 全铺满画布单页（纯渲染 + 上报位置）：
 * - 纸张底纹/自定义纸张为底，墨迹离屏烘焙叠加在上方
 * - 书写/橡皮/跨页手势统一由 NotebookDetailView 视口级 pointerInput 处理，本 Canvas 不再持有手势
 */
@Composable
private fun NoteFullBleedPageCanvas(
    page: NotePage,
    isDarkCanvas: Boolean,
    paperStyle: String,
    paperTint: String,
    paperImage: ImageBitmap?,
    hiddenStrokeIds: Set<String>,
    onBoundsChanged: (String, Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val latestBoundsCb by rememberUpdatedState(onBoundsChanged)
    val bakedHolder = remember(page.id) { CommittedInkCache() }
    DisposableEffect(page.id) {
        onDispose { bakedHolder.release() }
    }
    val normalizedStyle = NotePaperStyle.normalize(paperStyle)
    val paperColor = Color(NotePaperTint.paperArgb(paperTint, isDarkCanvas))
    val lineColor = Color(NotePaperTint.lineArgb(paperTint, isDarkCanvas))

    Box(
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
                latestBoundsCb(page.id, rect)
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val widthPx = size.width.toInt()
            val heightPx = size.height.toInt()
            if (widthPx <= 0 || heightPx <= 0) return@Canvas
            drawRect(color = paperColor)
            if (normalizedStyle == NotePaperStyle.CUSTOM && paperImage != null) {
                drawImage(
                    image = paperImage,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(widthPx, heightPx)
                )
            } else {
                drawPaperPattern(normalizedStyle, lineColor)
            }
            val bakedNow = bakedHolder.imageFor(
                strokes = page.strokes,
                hiddenIds = hiddenStrokeIds,
                widthPx = widthPx,
                heightPx = heightPx,
                isDarkCanvas = isDarkCanvas
            )
            if (bakedNow != null) {
                drawImage(bakedNow)
            }
        }
    }
}

private fun DrawScope.drawPaperPattern(style: String, lineColor: Color) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    when (NotePaperStyle.normalize(style)) {
        NotePaperStyle.LINED -> {
            val spacing = h / 28f
            val stroke = (w * 0.0011f).coerceIn(1f, 2.2f)
            var y = spacing * 2f
            while (y < h - spacing * 0.3f) {
                drawLine(lineColor, Offset(0f, y), Offset(w, y), stroke)
                y += spacing
            }
        }
        NotePaperStyle.DOTTED -> {
            val step = w / 15f
            val radius = (w * 0.0022f).coerceIn(1.2f, 3.2f)
            var y = step
            while (y < h) {
                var x = step
                while (x < w) {
                    drawCircle(lineColor, radius, Offset(x, y))
                    x += step
                }
                y += step
            }
        }
        NotePaperStyle.GRID -> {
            val step = w / 16f
            val stroke = (w * 0.00085f).coerceIn(0.8f, 2f)
            var x = step
            while (x < w) {
                drawLine(lineColor, Offset(x, 0f), Offset(x, h), stroke)
                x += step
            }
            var y = step
            while (y < h) {
                drawLine(lineColor, Offset(0f, y), Offset(w, y), stroke)
                y += step
            }
        }
    }
}

private suspend fun decodePaperImage(file: File): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        if (!file.exists()) return@runCatching null
        val source = ImageDecoder.createSource(file)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val width = info.size.width
            val height = info.size.height
            val maxSide = maxOf(width, height)
            if (maxSide > 2048) {
                val scale = 2048f / maxSide
                decoder.setTargetSize(
                    (width * scale).toInt().coerceAtLeast(1),
                    (height * scale).toInt().coerceAtLeast(1)
                )
            }
        }.asImageBitmap()
    }.getOrNull()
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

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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/** 编辑防抖保存间隔：1.2s，避免连续落笔时高频全量序列化写盘 */
private const val AUTO_SAVE_DEBOUNCE_MS = 1200L

/**
 * 平板宽屏一级功能「笔记」入口（iOS 液态玻璃统一风格，仅平板宽屏可见）。
 *
 * 包含：
 * - 页面 1：笔记本列表（新建 / 打开 / 长按或单色垃圾桶按钮直接删 + Toast）
 * - 页面 2：分页 A4 手写画布（committed 离屏位图烘焙 + wet 增量 Path + 手写笔压感、
 *   默认仅笔书写 + 持久化手指书写开关 + 双指取消落墨交滚动、按页撤销重做、整条橡皮、
 *   AI 半透明浮窗 ↔ 左边缘停靠分屏、拍照/相册上传、圈画提问、即圈即问）
 */
@Composable
fun WideNotesScreen(
    settings: AppSettings,
    onOpenAiSettings: () -> Unit,
    onFingerDrawChange: (Boolean) -> Unit = {},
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
    if (activeNotebookId != null && opened != null) {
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
// 页面 1：笔记本列表（iOS 液态玻璃样板）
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
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ── 顶栏 ──
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "笔记",
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp,
                color = t.textPrimary
            )
            WideTagChip(text = "共 ${summaries.size} 本")
            Spacer(Modifier.weight(1f))
            WideChip(
                text = "新建笔记本",
                leadingIcon = MonoIcons.Add,
                primary = true,
                height = 36.dp,
                onClick = { showCreateDialog = true }
            )
        }

        if (summaries.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WideEmptyState(
                    icon = MonoIcons.Notes,
                    title = "还没有笔记本",
                    subtitle = "新建一本 A4 纸笔记本，默认手写笔直接落墨、手指顺滑翻页，支持左停靠 AI 与即圈即问。",
                    actionText = "新建笔记本",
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
                    WideEntrance(delayMillis = (rowIdx * 45).coerceAtMost(180)) {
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
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 封面色块 + 书脊细节
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 56.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(coverColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.20f)
                        .fillMaxHeight()
                        .background(Color.Black.copy(alpha = 0.16f))
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                    text = "共 ${summary.pageCount} 页 · $timeLabel",
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = t.textMuted,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        WideHairline()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "点击书写 · 长按删除",
                fontSize = 11.5.sp,
                color = t.textMuted
            )
            WideIconButton(
                icon = MonoIcons.Delete,
                contentDescription = "删除笔记本",
                size = 30.dp,
                iconSize = 15.dp,
                tintOverride = t.danger,
                onClick = onDelete
            )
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
        title = { Text("新建笔记本", fontWeight = FontWeight.SemiBold, color = t.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(40) },
                    singleLine = true,
                    placeholder = { Text("输入笔记本标题") },
                    textStyle = TextStyle(fontSize = 14.sp, color = t.textPrimary),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = t.searchBg,
                        unfocusedContainerColor = t.searchBg,
                        focusedBorderColor = t.accent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "封面颜色",
                    fontSize = 12.5.sp,
                    color = t.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NoteDefaults.COVER_COLORS.forEach { argb ->
                        val selected = argb == coverColor
                        val sizeDp by animateDpAsState(
                            targetValue = if (selected) 30.dp else 26.dp,
                            animationSpec = WideMotion.springSnappy(),
                            label = "coverDot"
                        )
                        Box(
                            modifier = Modifier
                                .size(sizeDp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .then(
                                    if (selected) Modifier.border(2.5.dp, t.textPrimary, CircleShape)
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
                Text("创建", color = t.accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = t.textSecondary) }
        }
    )
}

// ══════════════════════════════════════════════════════════════
// 页面 2：笔记本详情（分页画布 + 左边缘停靠分屏 + 浮窗 + 即圈即问）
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

    // 工具状态（默认仅笔书写；fingerDrawEnabled 持久化在 DataStore）
    var tool by remember { mutableStateOf(NoteTool.PEN) }
    var penColorArgb by remember { mutableLongStateOf(NoteDefaults.PEN_COLORS.first()) }
    var thickPen by remember { mutableStateOf(false) }
    val fingerDrawEnabled = settings.noteFingerDrawEnabled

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

    fun addPage() {
        val newPage = NotePage(id = NoteStore.newId())
        val updated = notebook.pages + newPage
        notebook = notebook.copy(pages = updated, updatedAt = System.currentTimeMillis())
        dirtyVersion++
        scope.launch { listState.animateScrollToItem(updated.lastIndex) }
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

    fun startLassoCapture(mode: LassoRequestMode) {
        preLassoMode = if (aiMode == NoteAiMode.CLOSED) NoteAiMode.FLOATING else aiMode
        lassoMode = mode
        // 浮窗态时先隐藏浮窗；停靠态时 captureLayer 仅包右侧笔记区，本身不含停靠面板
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

    Box(modifier = modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxSize()) {
            // ── 左侧停靠分屏态 AI 面板（流畅弹簧展开/收起，与右侧笔记区自动让位）──
            AnimatedVisibility(
                visible = aiMode == NoteAiMode.DOCKED_LEFT,
                enter = if (motionEnabled) {
                    expandHorizontally(animationSpec = WideMotion.springFluid()) + fadeIn(tween(180))
                } else fadeIn(tween(0)),
                exit = if (motionEnabled) {
                    shrinkHorizontally(animationSpec = WideMotion.springFluid()) + fadeOut(tween(120))
                } else fadeOut(tween(0))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(start = 14.dp, top = 10.dp, bottom = 12.dp)
                ) {
                    NoteAiDockedPanel(
                        session = aiSession,
                        settings = settings,
                        onRequestLasso = { startLassoCapture(it) },
                        onUndockToFloat = { aiMode = NoteAiMode.FLOATING },
                        onOpenAiSettings = onOpenAiSettings,
                        onClose = { aiMode = NoteAiMode.CLOSED }
                    )
                }
            }

            // ── 右侧笔记主区（GraphicsLayer 仅记录此区域：浮窗与停靠面板均不会混入截屏）──
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            captureLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(captureLayer)
                        }
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(start = 14.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // ── 液态玻璃工具栏（黑白简笔图标统一规范）──
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wideCard(t)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WideIconButton(
                            icon = MonoIcons.ArrowBack,
                            contentDescription = "返回笔记本列表",
                            size = 34.dp,
                            onClick = { exitDetail() }
                        )

                        Column(modifier = Modifier.widthIn(min = 76.dp, max = 160.dp)) {
                            Text(
                                text = notebook.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = t.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "第 ${currentPageIndex + 1} / ${notebook.pages.size} 页",
                                style = TextStyle(
                                    fontSize = 11.5.sp,
                                    color = t.textMuted,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )
                        }

                        // 中间可横向滚动的工具组（停靠分屏收窄时自动优雅滚览不挤压）
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            WideIconButton(
                                icon = MonoIcons.Pen,
                                contentDescription = "手写笔",
                                selected = tool == NoteTool.PEN,
                                onClick = { tool = NoteTool.PEN }
                            )
                            WideIconButton(
                                icon = MonoIcons.Eraser,
                                contentDescription = "整条橡皮",
                                selected = tool == NoteTool.ERASER,
                                onClick = { tool = NoteTool.ERASER }
                            )

                            // 5 色圆点（选中弹性放大 + 高亮环）
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 2.dp)
                            ) {
                                NoteDefaults.PEN_COLORS.forEach { argb ->
                                    val selected = tool == NoteTool.PEN && penColorArgb == argb
                                    val dotSize by animateDpAsState(
                                        targetValue = if (selected) 24.dp else 19.dp,
                                        animationSpec = WideMotion.springSnappy(),
                                        label = "penColorDot"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(dotSize)
                                            .clip(CircleShape)
                                            .background(Color(argb))
                                            .then(
                                                if (selected) Modifier.border(2.5.dp, t.accent, CircleShape)
                                                else Modifier.border(0.75.dp, t.divider, CircleShape)
                                            )
                                            .clickable {
                                                penColorArgb = argb
                                                tool = NoteTool.PEN
                                            }
                                    )
                                }
                            }

                            WideSegmented(
                                options = listOf("细" to false, "粗" to true),
                                selected = thickPen,
                                onSelect = {
                                    thickPen = it
                                    tool = NoteTool.PEN
                                }
                            )

                            WideFilterPill(
                                text = if (fingerDrawEnabled) "手指书写: 开" else "手指书写: 关",
                                leadingIcon = MonoIcons.FingerTouch,
                                selected = fingerDrawEnabled,
                                onClick = {
                                    val next = !fingerDrawEnabled
                                    onFingerDrawChange(next)
                                    Toast.makeText(
                                        context,
                                        if (next) "已开启手指书写（双指滑动翻页）" else "已关闭手指书写（仅手写笔落墨，手指翻页）",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )

                            WideIconButton(
                                icon = MonoIcons.Undo,
                                contentDescription = "撤销",
                                enabled = canUndo,
                                onClick = { performUndo() }
                            )
                            WideIconButton(
                                icon = MonoIcons.Redo,
                                contentDescription = "重做",
                                enabled = canRedo,
                                onClick = { performRedo() }
                            )
                            WideIconButton(
                                icon = MonoIcons.AddPage,
                                contentDescription = "添加一页",
                                onClick = { addPage() }
                            )
                            WideIconButton(
                                icon = MonoIcons.Delete,
                                contentDescription = "删除当前页",
                                enabled = notebook.pages.size > 1,
                                tintOverride = if (notebook.pages.size > 1) t.danger else null,
                                onClick = { deleteCurrentPage() }
                            )
                        }

                        // 右侧 AI 助手开关
                        WideChip(
                            text = if (aiMode == NoteAiMode.CLOSED) "AI" else "收起 AI",
                            leadingIcon = MonoIcons.AiChat,
                            primary = aiMode == NoteAiMode.CLOSED,
                            height = 34.dp,
                            onClick = {
                                aiMode = if (aiMode == NoteAiMode.CLOSED) NoteAiMode.FLOATING else NoteAiMode.CLOSED
                            }
                        )
                    }

                    // ── 竖向多页 A4 白纸画布（停靠分屏时自动居中缩放，归一化坐标重烘焙零跑位）──
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        itemsIndexed(notebook.pages, key = { _, page -> page.id }) { index, page ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp)
                            ) {
                                NoteA4PageCanvas(
                                    page = page,
                                    tool = tool,
                                    fingerDrawEnabled = fingerDrawEnabled,
                                    penColorArgb = penColorArgb,
                                    penWidthNorm = if (thickPen) NoteDefaults.STROKE_WIDTH_THICK else NoteDefaults.STROKE_WIDTH_THIN,
                                    onTwoFingerScroll = { deltaY ->
                                        listState.dispatchRawDelta(-deltaY)
                                    },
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
                                Text(
                                    text = "第 ${index + 1} / ${notebook.pages.size} 页",
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        color = t.textMuted,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                        }
                    }
                }

                // ── 圈画 / 即圈即问覆盖层（精准覆盖被 captureLayer 截取的笔记区，停靠态也能无缝直圈！）──
                capturedScreen?.let { shot ->
                    LassoCaptureOverlay(
                        screenshot = shot,
                        mode = lassoMode,
                        onCaptured = { attachment ->
                            val currentLassoMode = lassoMode
                            capturedScreen = null
                            aiMode = preLassoMode
                            if (currentLassoMode == LassoRequestMode.INSTANT_ASK) {
                                aiSession.send(settings = settings, instantAttachment = attachment)
                            } else {
                                aiSession.addAttachment(attachment)
                            }
                        },
                        onCancel = {
                            capturedScreen = null
                            aiMode = preLassoMode
                        }
                    )
                }
            }
        }

        // ── 左边缘吸附预览光晕槽（拖近左边缘时呼吸显现）──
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

        // ── 半透明 AI 浮窗（带柔和缩放淡入退出）──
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
}

/**
 * 单页固定 A4 比例白纸画布（双层墨迹架构）：
 * - Committed Ink：已落定笔迹烘焙进离屏 `ARGB_8888` Bitmap，画布宽度随停靠分屏变化时按归一化坐标自动重烘焙对齐
 * - Wet Ink：可变 `ArrayList<NotePoint>` + 增量 `Path`，支持 `PointerType.Stylus` 压感线宽
 * - 交互：默认仅手写笔落墨、手指原生滚页；开启「手指书写」后单指落墨、双指取消落墨交滚动
 */
@Composable
private fun NoteA4PageCanvas(
    page: NotePage,
    tool: NoteTool,
    fingerDrawEnabled: Boolean,
    penColorArgb: Long,
    penWidthNorm: Float,
    onTwoFingerScroll: (deltaY: Float) -> Unit,
    onCommitStroke: (NoteStroke) -> Unit,
    onCommitErase: (beforeStrokes: List<NoteStroke>, afterStrokes: List<NoteStroke>) -> Unit,
    modifier: Modifier = Modifier
) {
    val paperShape = RoundedCornerShape(16.dp)
    val latestPage by rememberUpdatedState(page)
    val latestTool by rememberUpdatedState(tool)
    val latestFingerDraw by rememberUpdatedState(fingerDrawEnabled)
    val latestColor by rememberUpdatedState(penColorArgb)
    val latestWidth by rememberUpdatedState(penWidthNorm)
    val latestTwoFingerScroll by rememberUpdatedState(onTwoFingerScroll)

    var canvasSize by remember(page.id) { mutableStateOf(IntSize.Zero) }
    var erasingIds by remember(page.id) { mutableStateOf<Set<String>>(emptySet()) }

    val bakedHolder = remember(page.id) { CommittedInkCache() }
    DisposableEffect(page.id) {
        onDispose { bakedHolder.release() }
    }
    val bakedImage: ImageBitmap? = remember(page.strokes, erasingIds, canvasSize) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) {
            null
        } else {
            bakedHolder.bake(
                strokes = page.strokes,
                hiddenIds = erasingIds,
                widthPx = canvasSize.width,
                heightPx = canvasSize.height
            )
        }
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

    Box(
        modifier = modifier
            .aspectRatio(NoteDefaults.A4_ASPECT_RATIO)
            .shadow(
                elevation = 5.dp,
                shape = paperShape,
                clip = false,
                ambientColor = Color(0x1A0F172A),
                spotColor = Color(0x220F172A)
            )
            .clip(paperShape)
            .background(Color.White)
            .border(0.5.dp, Color(0x160F172A), paperShape)
            .onSizeChanged { newSize ->
                if (newSize != canvasSize) {
                    canvasSize = newSize
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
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

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressedChanges = event.changes.filter { it.pressed }

                                    if (!isStylus && pressedChanges.size > 1) {
                                        if (!cancelledByMultiTouch) {
                                            cancelledByMultiTouch = true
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
                                if (!cancelledByMultiTouch && wetPoints.isNotEmpty()) {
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
                            }
                        } else {
                            down.consume()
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
                                erasingIds = emptySet()
                                if (!cancelledByMultiTouch && hitSet.isNotEmpty()) {
                                    val remaining = beforeStrokes.filterNot { it.id in hitSet }
                                    onCommitErase(beforeStrokes, remaining)
                                }
                            }
                        }
                    }
                }
        ) {
            if (bakedImage != null) {
                drawImage(bakedImage)
            }

            val tick = wetTick
            if (tick >= 0 && wetPoints.isNotEmpty()) {
                val strokePx = (wetWidthNorm * size.width).coerceAtLeast(1.5f)
                val color = Color(wetColorArgb)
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
}

private class CommittedInkCache {
    private var bitmap: Bitmap? = null
    private var imageBitmap: ImageBitmap? = null
    private var androidCanvas: android.graphics.Canvas? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val reusablePath = android.graphics.Path()

    fun bake(
        strokes: List<NoteStroke>,
        hiddenIds: Set<String>,
        widthPx: Int,
        heightPx: Int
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
            val argb = stroke.colorArgb.toInt()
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
    }
}

private fun formatNoteTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    return SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(timestamp))
}

package com.bistu.allthebistu.ui.wide

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.textbook.Textbook
import com.bistu.allthebistu.ui.icons.MonoIcons

private val BOOK_COLORS = listOf(
    0xFF3B82F6, 0xFF14B8A6, 0xFFF59E0B, 0xFF8B5CF6, 0xFFF43F5E, 0xFF6366F1
)

private fun bookColor(book: Textbook): Color =
    Color(BOOK_COLORS[(book.title.hashCode() and 0x7fffffff) % BOOK_COLORS.size])

private fun pagesText(book: Textbook): String {
    val total = book.pageCount
    return if (total > 0) {
        val cur = (if (book.lastPage > 0) book.lastPage + 1 else 0).coerceIn(0, total)
        "P.$cur / $total"
    } else book.pageLabel
}

@Composable
internal fun WideTextbookLibrary(
    textbooks: List<Textbook>,
    importingName: String,
    importDone: Int,
    importTotal: Int,
    onImport: (List<android.net.Uri>) -> Unit,
    onOpen: (Textbook) -> Unit,
    onDelete: (Textbook) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> if (uris.isNotEmpty()) onImport(uris) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ── iPadOS 大标题顶栏 ──
        Row(
            modifier = Modifier.fillMaxWidth().height(50.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "电子课本",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = t.textPrimary
            )
            Spacer(Modifier.width(12.dp))
            Text("${textbooks.size} 本 PDF", fontSize = 13.5.sp, color = t.textMuted)
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .width(232.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(t.searchBg)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = MonoIcons.Search,
                    contentDescription = null,
                    tint = t.textMuted,
                    modifier = Modifier.size(16.dp)
                )
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 13.5.sp, color = t.textPrimary),
                    cursorBrush = SolidColor(t.accent),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text("搜索书名或课程", fontSize = 13.5.sp, color = t.textMuted)
                        }
                        inner()
                    }
                )
            }
            Spacer(Modifier.width(10.dp))
            Row(
                modifier = Modifier
                    .widePressScale()
                    .height(40.dp)
                    .appleGlass(t = t, shape = RoundedCornerShape(999.dp), elevated = false)
                    .clickable { picker.launch(arrayOf("application/pdf")) }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = MonoIcons.Add,
                    contentDescription = null,
                    tint = t.textPrimary,
                    modifier = Modifier.size(17.dp)
                )
                Text("导入 PDF", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = t.textPrimary)
            }
        }

        // ── 导入进度 ──
        if (importingName.isNotEmpty() || importTotal > 0) {
            Column(
                modifier = Modifier.fillMaxWidth().wideCard(t).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (importingName.isNotEmpty()) "正在导入：$importingName"
                    else "导入完成 $importDone / $importTotal",
                    fontSize = 12.sp,
                    color = t.textSecondary,
                    maxLines = 1
                )
                WideProgress(
                    fraction = if (importTotal > 0) importDone.toFloat() / importTotal else 0f
                )
            }
        }

        val filtered = remember(textbooks, query) {
            val q = query.trim()
            if (q.isEmpty()) textbooks
            else textbooks.filter {
                it.title.contains(q, ignoreCase = true) || it.courseName.contains(q, ignoreCase = true)
            }
        }

        if (textbooks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WideEmptyState(
                    icon = MonoIcons.Textbook,
                    title = "还没有教材",
                    subtitle = "把上课要用的 PDF 教材导进来，系统会按文件名自动归到对应课程下。",
                    actionText = "选择 PDF 导入",
                    onAction = { picker.launch(arrayOf("application/pdf")) }
                )
            }
        } else if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("没有匹配的课本", fontSize = 13.sp, color = t.textMuted)
            }
        } else {
            val recent = remember(filtered) {
                filtered.filter { it.lastPage > 0 }.sortedByDescending { it.lastPage }.take(3)
            }
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (recent.isNotEmpty()) {
                    Text(
                        "最近阅读",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = t.textMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        recent.forEach { book ->
                            RecentBookCard(
                                book = book,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpen(book) },
                                onLongClick = {
                                    onDelete(book)
                                    Toast.makeText(context, "已删除《${book.title}》", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                        repeat(3 - recent.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(6.dp))
                }

                Text(
                    "按课程归类（点击打开双页阅读器）",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textMuted
                )
                val rows = filtered.chunked(3)
                rows.forEach { rowBooks ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        rowBooks.forEach { book ->
                            CourseBookCard(
                                book = book,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpen(book) },
                                onLongClick = {
                                    onDelete(book)
                                    Toast.makeText(context, "已删除《${book.title}》", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                        repeat(3 - rowBooks.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentBookCard(
    book: Textbook,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val tint = bookColor(book)
    Column(
        modifier = modifier
            .widePressScale()
            .wideCard(t)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tint)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "上次读到 ${pagesText(book)}",
                    fontSize = 11.5.sp,
                    color = t.textMuted,
                    maxLines = 1
                )
            }
        }
        WideProgress(fraction = book.progress, color = tint)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CourseBookCard(
    book: Textbook,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    Column(
        modifier = modifier
            .widePressScale()
            .wideCard(t)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            WideTagChip(book.courseName.ifBlank { "未分类" })
            Text(pagesText(book), fontSize = 11.5.sp, color = t.textMuted)
        }
        Text(
            text = book.title,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = t.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

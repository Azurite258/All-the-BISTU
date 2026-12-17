package com.bistu.allthebistu.ui.wide

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.textbook.Textbook
import com.bistu.allthebistu.ui.icons.MonoIcons
import com.bistu.allthebistu.ui.textbook.PdfBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 宽屏阅读器（v3 设计稿版式）：浅色底、顶部返回条、双页/单页可切换、底部胶囊工具栏。 */
@Composable
internal fun WideTextbookReader(
    textbook: Textbook,
    book: PdfBook,
    onBack: () -> Unit,
    onProgress: (page: Int) -> Unit
) {
    val t = rememberWideTokens()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dualPage by remember { mutableStateOf(true) }
    val pagesPerRow = if (dualPage) 2 else 1
    val safeTotal = book.pageCount.coerceAtLeast(1)
    val itemCount = ((book.pageCount + pagesPerRow - 1) / pagesPerRow).coerceAtLeast(1)

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (textbook.lastPage / 2)
            .coerceIn(0, ((book.pageCount + 1) / 2 - 1).coerceAtLeast(0))
    )
    var jumpOpen by remember { mutableStateOf(false) }
    var jumpInput by remember { mutableStateOf("") }
    var bookmarkOpen by remember { mutableStateOf(false) }
    var bookmarks by remember { mutableStateOf(loadBookmarks(context, textbook.id)) }

    val firstPage = (listState.firstVisibleItemIndex * pagesPerRow + 1).coerceIn(1, safeTotal)
    val lastPageShown = (firstPage + pagesPerRow - 1).coerceIn(1, safeTotal)

    LaunchedEffect(listState, pagesPerRow) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collectLatest { idx ->
                delay(800)
                onProgress((idx * pagesPerRow).coerceAtMost((book.pageCount - 1).coerceAtLeast(0)))
            }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // ── 顶栏 46dp：返回书架 + 居中书名/页码（点击跳页）──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .background(t.cardSolid)
            ) {
                WideChip(
                    text = "← 返回书架",
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 18.dp)
                )
                val pageSpan = if (dualPage && lastPageShown > firstPage) {
                    "P.$firstPage–$lastPageShown"
                } else {
                    "P.$firstPage"
                }
                Text(
                    text = "${textbook.title} · $pageSpan / $safeTotal",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = t.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { jumpInput = ""; jumpOpen = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(t.divider)
                )
            }

            // ── 舞台：双页并排（每页最大 520dp）或单页放大（最大 760dp） ──
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val gap = 12.dp
                val sidePad = 24.dp
                val pageWidth = if (dualPage) {
                    ((maxWidth - sidePad * 2 - gap) / 2).coerceAtMost(520.dp)
                } else {
                    (maxWidth - sidePad * 2).coerceAtMost(760.dp)
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 76.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    items(count = itemCount, key = { "$dualPage-$it" }) { itemIndex ->
                        if (dualPage) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(gap),
                                modifier = Modifier.padding(horizontal = sidePad)
                            ) {
                                for (offset in 0 until 2) {
                                    val page = itemIndex * 2 + offset
                                    if (page < book.pageCount) {
                                        WidePdfPage(book = book, pageIndex = page, width = pageWidth)
                                    } else {
                                        Spacer(Modifier.width(pageWidth))
                                    }
                                }
                            }
                        } else {
                            if (itemIndex < book.pageCount) {
                                WidePdfPage(book = book, pageIndex = itemIndex, width = pageWidth)
                            }
                        }
                    }
                }
            }
        }

        // ── 底部居中悬浮 Liquid Glass 胶囊工具栏 ──
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
                .appleGlass(t = t, shape = RoundedCornerShape(999.dp), elevated = true)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val prevEnabled = listState.firstVisibleItemIndex > 0
            val nextEnabled = listState.firstVisibleItemIndex < itemCount - 1
            WideChip(
                text = "上一页",
                enabled = prevEnabled,
                onClick = {
                    scope.launch {
                        val target = (listState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                        listState.animateScrollToItem(target)
                    }
                }
            )
            WideChip(
                text = "下一页",
                enabled = nextEnabled,
                onClick = {
                    scope.launch {
                        val target = (listState.firstVisibleItemIndex + 1).coerceAtMost(itemCount - 1)
                        listState.animateScrollToItem(target)
                    }
                }
            )
            WideChip(
                text = if (dualPage) "双页模式" else "单页模式",
                primary = dualPage,
                onClick = {
                    val curZeroBased = (listState.firstVisibleItemIndex * pagesPerRow)
                        .coerceIn(0, (book.pageCount - 1).coerceAtLeast(0))
                    val nextDual = !dualPage
                    val nextPerRow = if (nextDual) 2 else 1
                    val nextCount = ((book.pageCount + nextPerRow - 1) / nextPerRow).coerceAtLeast(1)
                    val nextIdx = (curZeroBased / nextPerRow).coerceIn(0, nextCount - 1)
                    dualPage = nextDual
                    scope.launch { listState.scrollToItem(nextIdx) }
                }
            )
            WideChip(
                text = if (bookmarks.isEmpty()) "书签" else "书签 ${bookmarks.size}",
                onClick = { bookmarkOpen = true }
            )
        }
    }

    if (bookmarkOpen) {
        AlertDialog(
            onDismissRequest = { bookmarkOpen = false },
            title = { Text("书签") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WideChip(
                        text = "＋ 收藏当前第 $firstPage 页",
                        primary = true,
                        onClick = {
                            if (firstPage !in bookmarks) {
                                bookmarks = (bookmarks + firstPage).sorted()
                                saveBookmarks(context, textbook.id, bookmarks)
                                Toast.makeText(context, "已加入书签：第 $firstPage 页", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "这一页已经在书签里了", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                    if (bookmarks.isEmpty()) {
                        Text("还没有书签，点上面按钮收藏当前页。", fontSize = 12.5.sp, color = t.textMuted)
                    } else {
                        bookmarks.forEach { page ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val idx = (((page - 1) / pagesPerRow)
                                            .coerceIn(0, itemCount - 1))
                                        scope.launch { listState.scrollToItem(idx) }
                                        bookmarkOpen = false
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "第 $page 页",
                                    fontSize = 13.5.sp,
                                    modifier = Modifier.weight(1f),
                                    color = t.textPrimary
                                )
                                Text(
                                    text = "删除",
                                    fontSize = 12.sp,
                                    color = t.accentText,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            bookmarks = bookmarks.filterNot { it == page }
                                            saveBookmarks(context, textbook.id, bookmarks)
                                            Toast.makeText(context, "已删除第 $page 页书签", Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { bookmarkOpen = false }) { Text("关闭") } }
        )
    }

    if (jumpOpen) {
        AlertDialog(
            onDismissRequest = { jumpOpen = false },
            title = { Text("跳到第几页") },
            text = {
                OutlinedTextField(
                    value = jumpInput,
                    onValueChange = { s -> jumpInput = s.filter { it.isDigit() }.take(5) },
                    singleLine = true,
                    placeholder = { Text("1 ~ ${book.pageCount}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    jumpInput.toIntOrNull()?.let { target ->
                        val page = target.coerceIn(1, safeTotal)
                        scope.launch {
                            listState.scrollToItem(((page - 1) / pagesPerRow).coerceIn(0, itemCount - 1))
                        }
                    }
                    jumpOpen = false
                }) { Text("跳转") }
            },
            dismissButton = {
                TextButton(onClick = { jumpOpen = false }) { Text("取消") }
            }
        )
    }
}

private fun loadBookmarks(context: Context, bookId: String): List<Int> =
    context.getSharedPreferences("reader_bookmarks", Context.MODE_PRIVATE)
        .getString(bookId, "")
        .orEmpty()
        .split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .distinct()
        .sorted()

private fun saveBookmarks(context: Context, bookId: String, pages: List<Int>) {
    context.getSharedPreferences("reader_bookmarks", Context.MODE_PRIVATE)
        .edit()
        .putString(bookId, pages.distinct().sorted().joinToString(","))
        .apply()
}

@Composable
private fun WidePdfPage(book: PdfBook, pageIndex: Int, width: Dp) {
    val density = LocalDensity.current
    val widthPx = with(density) { width.roundToPx() }
    val ratio = remember(pageIndex) { book.ratioOf(pageIndex) }
    var bitmap by remember(pageIndex, widthPx) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(pageIndex, widthPx) {
        bitmap = withContext(Dispatchers.Default) { book.render(pageIndex, widthPx) }
    }

    Box(
        modifier = Modifier
            .width(width)
            .aspectRatio(1f / ratio)
            .shadow(5.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
    ) {
        bitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "第 ${pageIndex + 1} 页",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

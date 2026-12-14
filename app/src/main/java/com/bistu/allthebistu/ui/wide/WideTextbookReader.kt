package com.bistu.allthebistu.ui.wide

import android.graphics.Bitmap
import android.widget.Toast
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
import com.bistu.allthebistu.ui.textbook.PdfBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 宽屏阅读器（v3 设计稿版式）：浅色底、顶部返回条、双页并排、底部胶囊工具栏。 */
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
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (textbook.lastPage / 2)
            .coerceIn(0, ((book.pageCount + 1) / 2 - 1).coerceAtLeast(0))
    )
    var jumpOpen by remember { mutableStateOf(false) }
    var jumpInput by remember { mutableStateOf("") }

    val safeTotal = book.pageCount.coerceAtLeast(1)
    val firstPage = (listState.firstVisibleItemIndex * 2 + 1).coerceIn(1, safeTotal)
    val lastPageShown = (firstPage + 1).coerceIn(1, safeTotal)

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collectLatest { idx ->
                delay(800)
                onProgress((idx * 2).coerceAtMost(book.pageCount - 1))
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
                Text(
                    text = "${textbook.title} · P.$firstPage–$lastPageShown / $safeTotal",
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

            // ── 舞台：双页并排，每页最大 520dp ──
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val gap = 12.dp
                val sidePad = 24.dp
                val pageWidth = ((maxWidth - sidePad * 2 - gap) / 2).coerceAtMost(520.dp)
                val itemCount = (book.pageCount + 1) / 2
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 76.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    items(count = itemCount, key = { it }) { itemIndex ->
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
                    }
                }
            }
        }

        // ── 底部居中胶囊工具栏 ──
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .shadow(4.dp, RoundedCornerShape(99.dp))
                .clip(RoundedCornerShape(99.dp))
                .background(t.cardSolid)
                .border(1.dp, t.cardBorder, RoundedCornerShape(99.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val prevEnabled = listState.firstVisibleItemIndex > 0
            val nextEnabled = listState.firstVisibleItemIndex < (book.pageCount + 1) / 2 - 1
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
                        val last = ((book.pageCount + 1) / 2 - 1).coerceAtLeast(0)
                        val target = (listState.firstVisibleItemIndex + 1).coerceAtMost(last)
                        listState.animateScrollToItem(target)
                    }
                }
            )
            WideChip(
                text = "双页模式",
                primary = true,
                onClick = { Toast.makeText(context, "当前就是双页模式", Toast.LENGTH_SHORT).show() }
            )
            WideChip(
                text = "书签",
                onClick = {
                    onProgress((firstPage - 1).coerceIn(0, book.pageCount - 1))
                    Toast.makeText(context, "已记下：第 $firstPage 页", Toast.LENGTH_SHORT).show()
                }
            )
        }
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
                        val page = target.coerceIn(1, book.pageCount)
                        scope.launch {
                            listState.scrollToItem(((page - 1) / 2).coerceIn(0, ((book.pageCount + 1) / 2 - 1).coerceAtLeast(0)))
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

package com.bistu.allthebistu.ui.wide

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bistu.allthebistu.data.ScheduleRepository
import com.bistu.allthebistu.data.TermWeek
import com.bistu.allthebistu.data.auth.JwxtApi
import com.bistu.allthebistu.data.card.PortalCardApi
import com.bistu.allthebistu.data.classroom.EmptyRoomFinder
import com.bistu.allthebistu.data.classroom.RoomDirectoryApi
import com.bistu.allthebistu.data.db.AppDatabase
import com.bistu.allthebistu.data.db.toTermWeek
import com.bistu.allthebistu.data.library.LibrarySeatApi
import com.bistu.allthebistu.ui.components.SmallLineLoadingIndicator
import com.bistu.allthebistu.ui.login.AuthHolder
import com.bistu.allthebistu.ui.schedule.DateUtils
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun WideLifeScreen(
    isLoggedIn: Boolean,
    overview: PortalCardApi.Overview?,
    loading: Boolean,
    onLogin: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ── iPadOS 大标题行 ──
        Row(
            modifier = Modifier.height(50.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "生活",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = t.textPrimary
            )
            Spacer(Modifier.width(12.dp))
            Text(
                "沙河校区 · 实时参考",
                fontSize = 13.5.sp,
                color = t.textMuted,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(t.cardGap)
        ) {
            // ── 左列 38%：一卡通 + 图书馆 ──
            Column(
                modifier = Modifier.weight(38f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(t.cardGap)
            ) {
                CampusCard(
                    isLoggedIn = isLoggedIn,
                    overview = overview,
                    loading = loading,
                    onLogin = onLogin,
                    onClick = { if (overview != null) onOpenDetail() }
                )
                LibraryCard(modifier = Modifier.fillMaxWidth().weight(1f))
            }

            // ── 右列 62%：空教室 ──
            EmptyRoomWide(
                isLoggedIn = isLoggedIn,
                onLogin = onLogin,
                modifier = Modifier.weight(62f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun LabeledBox(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color? = null) {
    val t = rememberWideTokens()
    // 仿小米「我的设备」参数项：数值在上、标签在下，去掉多余内框，呼吸感更强
    Column(
        modifier = modifier.padding(vertical = 4.dp)
    ) {
        Text(
            value,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor ?: t.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(label, fontSize = 12.sp, color = t.textMuted)
    }
}

@Composable
private fun CampusCard(
    isLoggedIn: Boolean,
    overview: PortalCardApi.Overview?,
    loading: Boolean,
    onLogin: () -> Unit,
    onClick: () -> Unit
) {
    val t = rememberWideTokens()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wideCard(t)
            .clip(RoundedCornerShape(t.cardRadius))
            .clickable(onClick = { if (isLoggedIn) onClick() else onLogin() })
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("一卡通", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = t.textPrimary)
            Spacer(Modifier.width(8.dp))
            Text("当月流水", fontSize = 12.5.sp, color = t.textMuted)
            Spacer(Modifier.weight(1f))
            if (loading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmallLineLoadingIndicator(
                        color = t.textMuted,
                        width = 18.dp,
                        height = 2.5.dp
                    )
                    Text("加载中", fontSize = 12.sp, color = t.textMuted)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LabeledBox(
                label = "本月消费",
                value = overview?.let { PortalCardApi.formatMoney(it.monthSpent) } ?: "--",
                modifier = Modifier.weight(1f)
            )
            LabeledBox(
                label = "网费充值",
                value = overview?.networkTopUp?.let { PortalCardApi.formatMoney(it.amount) } ?: "--",
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            text = if (isLoggedIn) "实时余额请见微信「信息科大 E 卡通」" else "登录后查看本月消费与网费充值",
            fontSize = 12.sp,
            color = t.textMuted
        )
        val records = overview?.records.orEmpty().take(2)
        if (records.isNotEmpty()) {
            Column {
                records.forEachIndexed { idx, record ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = record.merchant.ifBlank { "校园卡消费" },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = t.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    append(record.time)
                                    if (record.balance != 0.0) {
                                        if (record.balance.isFinite()) {
                                            append(" · 余额 ")
                                            append(PortalCardApi.formatMoney(record.balance))
                                        }
                                    }
                                },
                                fontSize = 12.sp,
                                color = t.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = PortalCardApi.formatMoney(record.amount, withSign = true),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = t.textPrimary
                        )
                    }
                    if (idx < records.lastIndex) WideHairline()
                }
            }
        }
    }
}

@Composable
private fun LibraryCard(modifier: Modifier = Modifier) {
    val t = rememberWideTokens()
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf<LibrarySeatApi.Snapshot?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refreshTick by remember { mutableStateOf(0) }

    LaunchedEffect(refreshTick) {
        loading = true
        snapshot = runCatching { LibrarySeatApi.fetch() }.getOrNull()
        loading = false
    }

    Column(
        modifier = modifier
            .wideCard(t)
            .clip(RoundedCornerShape(t.cardRadius))
            .clickable {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LibrarySeatApi.MOBILE_HOME)))
                }
            }
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("图书馆空座", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = t.textPrimary)
            Spacer(Modifier.weight(1f))
            if (loading) {
                Row(
                    modifier = Modifier.height(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmallLineLoadingIndicator(
                        color = t.textMuted,
                        width = 18.dp,
                        height = 2.5.dp
                    )
                    Text("查询中", fontSize = 12.sp, color = t.textMuted)
                }
            } else {
                WideChip(
                    text = "刷新",
                    height = 28.dp,
                    onClick = { refreshTick++ }
                )
            }
        }
        val snap = snapshot
        if (loading && snap == null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallLineLoadingIndicator(color = t.textMuted, width = 20.dp, height = 2.5.dp)
                Text("正在查询座位", fontSize = 13.sp, color = t.textMuted)
            }
        } else if (snap == null) {
            Text("暂时查不到图书馆座位数据，点击右上角重试或点击卡片前往预约页", fontSize = 13.sp, color = t.textMuted)
        } else {
            val total = snap.available + snap.used
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                HyperSpecItem(
                    value = "${snap.available} 座",
                    label = "沙河馆剩余空座",
                    modifier = Modifier.weight(1f)
                )
                HyperSpecItem(
                    value = "${if (total > 0) (snap.used * 100 / total) else 0}%",
                    label = "当前占用率（共 $total 座）",
                    modifier = Modifier.weight(1f)
                )
            }
            WideProgress(fraction = if (total > 0) snap.used.toFloat() / total else 0f)
            Text(
                text = "点击卡片前往图书馆座位预约页",
                fontSize = 12.sp,
                color = t.textMuted
            )
        }
    }
}

// ══════════════════════════════════════════════════════════════
// 空教室（真实数据，内联版）
// ══════════════════════════════════════════════════════════════

private val WIDE_SECTION_RANGES = com.bistu.allthebistu.ui.life.SECTION_RANGES

private fun wideCacheKey(termCode: String, code: String) =
    com.bistu.allthebistu.ui.life.cacheKey(termCode, code)

private fun wideErrorText(e: Exception): String = e.message?.takeIf { it.isNotBlank() }
    ?: e.javaClass.simpleName

@Composable
private fun EmptyRoomWide(
    isLoggedIn: Boolean,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberWideTokens()
    val context = LocalContext.current

    var termCode by remember { mutableStateOf("") }
    var termWeeks by remember { mutableStateOf<List<TermWeek>>(emptyList()) }
    var rooms by remember { mutableStateOf<List<RoomDirectoryApi.Room>>(emptyList()) }
    var building by remember { mutableStateOf("") }
    var lessons by remember {
        mutableStateOf<Map<String, List<EmptyRoomFinder.RoomLesson>>>(emptyMap())
    }
    var loadingDirectory by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0 to 0) }
    var error by remember { mutableStateOf<String?>(null) }
    var sectionIndex by remember { mutableIntStateOf(2) } // 默认第 5-6 节

    LaunchedEffect(isLoggedIn) {
        if (!isLoggedIn) return@LaunchedEffect
        val auth = AuthHolder.auth
        if (auth == null) {
            error = "还没登录，先去「我的」登录一次"
            return@LaunchedEffect
        }
        loadingDirectory = true
        try {
            val dao = AppDatabase.get(context).scheduleDao()
            val meta = dao.getLatestMeta()
            termCode = meta?.termCode ?: ScheduleRepository.DEFAULT_TERM
            termWeeks = dao.getTermWeeks(termCode).map { it.toTermWeek() }
            val page = JwxtApi(auth).fetchRoomDirectory(termCode)
            val supported = RoomDirectoryApi.filterSupported(page.rooms)
            rooms = supported
            building = RoomDirectoryApi.groupByBuilding(supported).keys.firstOrNull().orEmpty()
        } catch (e: Exception) {
            error = wideErrorText(e)
        } finally {
            loadingDirectory = false
        }
    }

    LaunchedEffect(building, termCode, isLoggedIn) {
        val auth = AuthHolder.auth ?: return@LaunchedEffect
        if (building.isBlank() || termCode.isBlank()) return@LaunchedEffect
        val targets = rooms.filter { it.building == building }
        if (targets.isEmpty()) return@LaunchedEffect
        val missing = targets.filter { com.bistu.allthebistu.ui.life.RoomLessonCache.get(wideCacheKey(termCode, it.code)) == null }
        if (missing.isEmpty()) {
            lessons = targets.associate {
                it.name to (com.bistu.allthebistu.ui.life.RoomLessonCache.get(wideCacheKey(termCode, it.code)) ?: emptyList())
            }
            return@LaunchedEffect
        }
        busy = true
        error = null
        progress = 0 to missing.size
        val api = JwxtApi(auth)
        val sem = Semaphore(6)
        var done = 0
        val failed = java.util.Collections.synchronizedList(ArrayList<String>())
        try {
            coroutineScope {
                missing.map { room ->
                    async {
                        sem.withPermit {
                            val key = wideCacheKey(termCode, room.code)
                            runCatching {
                                api.fetchRoomTimetable(termCode, room.code, room.name)
                            }.onSuccess {
                                com.bistu.allthebistu.ui.life.RoomLessonCache.put(key, it)
                            }.onFailure {
                                if (it is kotlinx.coroutines.CancellationException) throw it
                                failed += room.name
                            }
                            done++
                            progress = done to missing.size
                        }
                    }
                }.awaitAll()
            }
            lessons = targets.associate {
                it.name to (com.bistu.allthebistu.ui.life.RoomLessonCache.get(wideCacheKey(termCode, it.code)) ?: emptyList())
            }
            if (failed.isNotEmpty()) {
                error = "有 ${failed.size} 间教室没查到（${failed.take(3).joinToString("、")}…），结果可能偏多，仅供参考"
            }
        } catch (e: Exception) {
            error = wideErrorText(e)
        } finally {
            busy = false
        }
    }

    val weekNow = remember(termWeeks) {
        DateUtils.currentWeekOfTermWeeks(termWeeks, DateUtils.todayIso())
    }
    val dayNow = remember { DateUtils.todayDayOfWeek() }
    val weekdayName = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
        .getOrElse(dayNow - 1) { "周一" }
    val range = WIDE_SECTION_RANGES[sectionIndex.coerceIn(WIDE_SECTION_RANGES.indices)]
    val emptyRooms = remember(lessons, weekNow, dayNow, sectionIndex) {
        if (weekNow == null) emptyList()
        else EmptyRoomFinder.findEmpty(
            lessons = lessons.values.flatten(),
            allRooms = lessons.keys.toList(),
            week = weekNow,
            dayOfWeek = dayNow,
            fromSection = range.first,
            toSection = range.second
        )
    }
    val roomInfo = remember(rooms) { rooms.associateBy { it.name } }
    val buildings = remember(rooms) { RoomDirectoryApi.groupByBuilding(rooms).keys.toList() }

    Column(
        modifier = modifier.wideCard(t).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("空教室查询", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = t.textPrimary)
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isLoggedIn) buildString {
                    if (building.isNotBlank()) append(building)
                    append(" · 第 ${range.first}–${range.second} 节")
                    if (!loadingDirectory && !busy && weekNow != null) append(" · 共 ${emptyRooms.size} 间空闲")
                } else "登录后查询",
                fontSize = 11.5.sp,
                color = t.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            WideTagChip("今天 · $weekdayName")
        }

        if (!isLoggedIn) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("登录教务后查询空教室", fontSize = 13.sp, color = t.textSecondary)
                    Spacer(Modifier.height(10.dp))
                    WideChip("去登录", onClick = onLogin, primary = true)
                }
            }
            return@Column
        }

        if (buildings.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                buildings.forEach { b ->
                    WideFilterPill(b, building == b, onClick = { building = b })
                }
            }
        }

        // 节次矩阵：8 列 × 2 行（1–16 节，与手机端一致）
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0 until 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (col in 0 until 8) {
                        val section = row * 8 + col + 1
                        val selected = (section - 1) / 2 == sectionIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) t.accent else t.pill)
                                .border(1.dp, if (selected) Color.Transparent else t.divider, RoundedCornerShape(8.dp))
                                .clickable { sectionIndex = ((section - 1) / 2).coerceIn(0, 7) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "第${section}节",
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) t.onAccent else t.textSecondary
                            )
                        }
                    }
                }
            }
        }

        WideHairline()

        when {
            loadingDirectory -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallLineLoadingIndicator(color = t.textMuted, width = 20.dp, height = 2.5.dp)
                Text("正在取教室清单", fontSize = 12.sp, color = t.textMuted)
            }
            rooms.isEmpty() && error != null -> ErrorBox(error!!)
            busy -> Column {
                Text("正在查课表 ${progress.first}/${progress.second} 间", fontSize = 12.sp, color = t.textMuted)
                Spacer(Modifier.height(8.dp))
                WideProgress(fraction = if (progress.second > 0) progress.first.toFloat() / progress.second else 0f)
            }
            weekNow == null -> Text("今天不在教学周内，没有课表可比。", fontSize = 12.sp, color = t.textMuted)
            else -> {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (emptyRooms.isEmpty()) {
                        Text(
                            "这个时段这栋楼的教室都排满了。换个节次或教学楼试试。",
                            fontSize = 12.sp,
                            color = t.textMuted
                        )
                    }
                    emptyRooms.chunked(3).forEach { rowRooms ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowRooms.forEach { name ->
                                val info = roomInfo[name]
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(t.innerRadius))
                                        .background(t.pill)
                                        .border(1.dp, t.divider, RoundedCornerShape(t.innerRadius))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = t.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        WideTagChip(
                                            "第${range.first}–${range.second}节空闲",
                                            kind = WideTagKind.Ok
                                        )
                                    }
                                    val sub = buildString {
                                        if (info != null && info.seats > 0) append("${info.seats}座")
                                        if (info != null && info.type.isNotBlank()) {
                                            if (isNotEmpty()) append(" · ")
                                            append(info.type)
                                        }
                                        if (isEmpty()) append("空闲")
                                    }
                                    Text(sub, fontSize = 11.5.sp, color = t.textMuted)
                                }
                            }
                            repeat(3 - rowRooms.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }

        if (error != null && rooms.isNotEmpty()) {
            ErrorBox(error!!)
        }
    }
}

@Composable
private fun ErrorBox(text: String) {
    val t = rememberWideTokens()
    Text(
        text = text,
        fontSize = 11.5.sp,
        lineHeight = 17.sp,
        color = if (t.isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x14DC2626))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    )
}

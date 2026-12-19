package com.bistu.allthebistu

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.bistu.allthebistu.data.Source
import com.bistu.allthebistu.data.auth.TestAccount
import com.bistu.allthebistu.data.prefs.AppFontScale
import com.bistu.allthebistu.data.prefs.AppIconManager
import com.bistu.allthebistu.data.prefs.CustomIconStore
import com.bistu.allthebistu.data.prefs.IgnoredWorksStore
import com.bistu.allthebistu.data.prefs.LauncherShortcut
import com.bistu.allthebistu.data.prefs.AppSettings
import com.bistu.allthebistu.data.ai.PlanDraft
import com.bistu.allthebistu.data.event.EventStore
import com.bistu.allthebistu.data.event.UserEvent
import com.bistu.allthebistu.data.prefs.SettingsStore
import com.bistu.allthebistu.data.prefs.ThemeMode
import com.bistu.allthebistu.data.reminder.CourseCalendarSync
import com.bistu.allthebistu.data.reminder.CourseReminderScheduler
import com.bistu.allthebistu.data.reminder.EventReminderScheduler
import com.bistu.allthebistu.data.reminder.ReminderPlanner
import com.bistu.allthebistu.data.reminder.WorkReminderScheduler
import com.bistu.allthebistu.data.textbook.Textbook
import com.bistu.allthebistu.data.textbook.TextbookImporter
import com.bistu.allthebistu.data.textbook.TextbookStore
import com.bistu.allthebistu.data.chaoxing.ChaoxingApi
import com.bistu.allthebistu.data.chaoxing.ChaoxingSession
import com.bistu.allthebistu.data.chaoxing.ChaoxingStore
import com.bistu.allthebistu.data.chaoxing.SyncReport
import com.bistu.allthebistu.data.chaoxing.SyncReportMerge
import com.bistu.allthebistu.ui.LifeScreen
import com.bistu.allthebistu.ui.ai.AiPlanScreen
import com.bistu.allthebistu.ui.ai.ApiKeySheet
import com.bistu.allthebistu.ui.event.EventEditorSheet
import com.bistu.allthebistu.ui.profile.ProfileScreen
import com.bistu.allthebistu.ui.reminder.ReminderSettingsSheet
import com.bistu.allthebistu.ui.study.StudyScreen
import com.bistu.allthebistu.ui.chaoxing.ChaoxingLoginActivity
import com.bistu.allthebistu.ui.chaoxing.ChaoxingWebActivity
import com.bistu.allthebistu.ui.chaoxing.ChaoxingWorksScreen
import com.bistu.allthebistu.ui.textbook.TextbookLibraryScreen
import com.bistu.allthebistu.ui.textbook.TextbookReaderScreen
import com.bistu.allthebistu.ui.login.AuthHolder
import com.bistu.allthebistu.ui.login.NativeLoginActivity
import com.bistu.allthebistu.ui.adaptive.ContentMaxWidth
import com.bistu.allthebistu.ui.adaptive.WideContentMaxWidth
import com.bistu.allthebistu.ui.adaptive.currentWindowWidthClass
import com.bistu.allthebistu.ui.navigation.FloatingBottomBar
import com.bistu.allthebistu.ui.navigation.MainTab
import com.bistu.allthebistu.ui.navigation.SideNavRail
import com.bistu.allthebistu.ui.schedule.CourseActions
import com.bistu.allthebistu.ui.schedule.DateUtils
import com.bistu.allthebistu.ui.schedule.ScheduleScreen
import com.bistu.allthebistu.ui.schedule.ScheduleViewModel
import com.bistu.allthebistu.ui.theme.AppWallpaper
import com.bistu.allthebistu.ui.theme.HyperSpacing
import com.bistu.allthebistu.ui.theme.LocalUiMetrics
import com.bistu.allthebistu.ui.theme.styleCard
import com.bistu.allthebistu.ui.theme.Study1Theme
import com.bistu.allthebistu.ui.theme.StyleGlow
import com.bistu.allthebistu.ui.theme.opaqueSurface
import com.bistu.allthebistu.ui.theme.WallpaperBackdrop
import com.bistu.allthebistu.ui.wide.WideAiChatScreen
import com.bistu.allthebistu.ui.wide.WideBackdrop
import com.bistu.allthebistu.ui.wide.WideNotesScreen
import com.bistu.allthebistu.ui.wide.WideTabTransition
import com.bistu.allthebistu.ui.schedule.TERM_START_DATE as TERM_START_OF_TERM
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 应用唯一入口。
 *
 * 这一层现在只做三件事：
 *  1. 装主题、读设置
 *  2. 在 4 个 Tab 之间切换 + 悬浮导航
 *  3. 处理登录引导条、设置页、占位提示这些「跨 Tab 的界面骨架」
 *
 * 课表的数据与状态都在 [ScheduleViewModel] 里，不再堆在 Activity 中。
 */
class MainActivity : ComponentActivity() {

    /**
     * 课表状态持有者。
     *
     * 用 Activity 作用域：旋屏、切换深色模式都会经历重组甚至重建，
     * ViewModel 能把这些场景下的课表数据和加载状态都保住，不重新请求网络。
     */
    private val scheduleViewModel: ScheduleViewModel by lazy {
        ViewModelProvider(this)[ScheduleViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val settingsStore = remember { SettingsStore(context) }
            val settings by settingsStore.settings.collectAsState(initial = AppSettings())

            val outerWidthClass = currentWindowWidthClass()
            val effectiveThemeMode = ThemeMode.effective(settings.themeMode, outerWidthClass.usesNavRail)
            val darkTheme = when (effectiveThemeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                else -> isSystemInDarkTheme()
            }

            Study1Theme(
                themeMode = effectiveThemeMode,
                uiStyle = settings.uiStyle
            ) {
                // 全局字体缩放：把「字体档位」翻译成 fontScale 乘到系统的 fontScale 上。
                // 用 CompositionLocal 而不是逐个改 sp，是因为全项目有几百处 fontSize，
                // 逐个改既不现实也必然会漏；这样一处覆盖，所有 sp 一起生效。
                val baseDensity = LocalDensity.current
                val appDensity = remember(
                    baseDensity.density,
                    baseDensity.fontScale,
                    settings.fontLevel
                ) {
                    Density(
                        density = baseDensity.density,
                        fontScale = baseDensity.fontScale * AppFontScale.of(settings.fontLevel)
                    )
                }
                CompositionLocalProvider(LocalDensity provides appDensity) {
                    // 平板/桌面档深色走 WideBackdrop 纯底；平板浅色与手机 Compact 共用 StyleGlow 渐变
                    val wideBackdrop =
                        outerWidthClass.usesNavRail && darkTheme && !AppWallpaper.enabled
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        // 设了壁纸就把底色让出来，交给下面的 WallpaperBackdrop；
                        // 深色宽屏背景由 WideBackdrop 自己铺满，Surface 也必须是透明的
                        color = if (AppWallpaper.enabled || wideBackdrop) Color.Transparent
                        else MaterialTheme.colorScheme.surface
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            WallpaperBackdrop(scrim = settings.wallpaperScrim)
                            // 没设壁纸时，让风格自己的背景层（iOS 的彩色光晕）铺上来。
                            // 壁纸优先：用户既然选了图，就不该再叠一层色晕改它的颜色。
                            if (!AppWallpaper.enabled) {
                                if (wideBackdrop) WideBackdrop() else StyleGlow()
                            }
                            AppRoot(
                                viewModel = scheduleViewModel,
                                settings = settings,
                                settingsStore = settingsStore
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRoot(
    viewModel: ScheduleViewModel,
    settings: AppSettings,
    settingsStore: SettingsStore
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()

    // 壁纸文件在私有目录里，启动时读一次（之后由外观页维护）
    LaunchedEffect(Unit) { AppWallpaper.refresh(context) }

    // ── 纯界面状态：不属于课表数据，留在 Compose 里 ──
    var currentTab by rememberSaveable { mutableStateOf(MainTab.SCHEDULE) }
    // 顶栏「添加日程」「日程提醒」的提示弹窗（功能尚未实现，先给明确反馈）
    var pendingFeature by remember { mutableStateOf<String?>(null) }
    // 课程提醒设置弹窗（顶栏和「我的」页两个入口共用同一个）
    var showReminderSheet by remember { mutableStateOf(false) }
    // 自定义日程：存储 + 编辑面板
    val eventStore = remember { EventStore.getInstance(context) }
    val events by eventStore.events.collectAsState()

    // ── 电子课本：教材库 + 阅读器 ──
    // 书文件放私有目录 files/textbooks/，JSON 只存索引（见 TextbookStore 注释）
    val textbookStore = remember { TextbookStore(File(context.filesDir, "textbooks")) }
    val textbooks by textbookStore.textbooks.collectAsState()
    val textbookImporter = remember { TextbookImporter(context, textbookStore) }
    var showTextbooks by rememberSaveable { mutableStateOf(false) }
    var readingTextbook by remember { mutableStateOf<Textbook?>(null) }
    var importingName by remember { mutableStateOf("") }
    var importDone by remember { mutableStateOf(0) }
    var importTotal by remember { mutableStateOf(0) }

    // ── 超星学习通：登录态 + 同步结果（入口只有学习页那张卡，没有中间页）──
    val chaoxingSession = remember { ChaoxingSession(context) }
    val chaoxingSessionLoggedIn by chaoxingSession.loggedIn.collectAsState()
    // 测试账号没有超星会话，但界面按「已登录」渲染，数据全部来自 TestAccount
    val isTestAccount = AuthHolder.isTestSession
    val chaoxingLoggedIn = chaoxingSessionLoggedIn || isTestAccount
    val chaoxingAccountId by chaoxingSession.accountId.collectAsState()
    var lastChaoxingAccountId by remember { mutableStateOf(chaoxingAccountId) }
    var chaoxingSyncJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    androidx.compose.runtime.DisposableEffect(chaoxingSession) {
        onDispose { chaoxingSession.close() }
    }
    // 仅 Debug 转储考试页面原文；正式构建只记诊断摘要。
    val chaoxingApi = remember {
        ChaoxingApi(
            session = chaoxingSession,
            dumpHtml = if (BuildConfig.DEBUG) {
                { name, html ->
                    runCatching {
                        val dir = File(context.filesDir, "ChaoxingDumps").apply { mkdirs() }
                        File(dir, "$name.html").writeText(html)
                    }.onFailure { com.bistu.allthebistu.data.log.AppLog.w("ChaoxingDump", "保存考试页面原文失败") }
                }
            } else null
        )
    }
    val chaoxingStore = remember { ChaoxingStore(context) }
    // 登录是点卡片触发的 → 登录页一返回就自动同步，不用再点一次
    var awaitingChaoxingLogin by rememberSaveable { mutableStateOf(false) }
    var chaoxingSyncing by remember { mutableStateOf(false) }
    var chaoxingProgress by remember { mutableStateOf("") }
    var chaoxingReport by remember {
        mutableStateOf(if (AuthHolder.isTestSession) TestAccount.chaoxingReport() else null)
    }
    // 用户长按「忽略」掉的作业键。只影响展示：同步、缓存、提醒用的仍是完整数据，
    // 所以恢复（或换账号）时不需要重新同步一遍 20 门课
    var ignoredWorkKeys by remember { mutableStateOf(IgnoredWorksStore.keys(context)) }
    val chaoxingVisible = remember(chaoxingReport, ignoredWorkKeys) {
        chaoxingReport?.withoutIgnored(ignoredWorkKeys)
    }
    // 作业/考试/通知清单二级页；worksInitialTab 决定进去落在哪个页签
    var showWorks by rememberSaveable { mutableStateOf(false) }
    var worksInitialTab by rememberSaveable { mutableStateOf(0) }
    fun openWorks(tab: Int) {
        worksInitialTab = tab
        showWorks = true
    }

    // 先把上次同步结果顶上去：进程被系统回收、手机重启之后，
    // 卡片不该退回「—」再让人干等二三十秒
    LaunchedEffect(Unit) {
        // 只有「还登着」才把上次的缓存顶上去：退出登录后缓存会被 UserDataCleaner 清掉，
        // 但万一 Cookie 是被外部清掉的（换机、清数据），也不该把上一个账号的作业显示出来
        if (chaoxingReport == null && chaoxingSessionLoggedIn && !AuthHolder.isTestSession) {
            val cached = withContext(Dispatchers.IO) { chaoxingStore.load() }
            if (chaoxingSessionLoggedIn) chaoxingReport = cached
        }
        // 启动时补一次作业提醒重排：AlarmManager 里的闹钟不跨进程死亡存活，
        // 上次排的也可能已经过期（作业交了 / 时间过了）
        WorkReminderScheduler.rescheduleAsync(context)
    }
    var editorOpen by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<UserEvent?>(null) }
    // API Key 设置抽屉：AI 学习计划页和「我的」页两处入口共用一个
    var showApiKeySheet by remember { mutableStateOf(false) }
    // AI 学习计划二级页（学习页那张小卡片点进来）
    // 用 rememberSaveable：Activity 被重建（旋转、切深色、系统回收）时这一页不该自己退出去，
    // 用户正在编辑的计划跟着一起没才最难受
    var showAiPlan by rememberSaveable { mutableStateOf(false) }
    // 滑块去抖任务：拖动时每跨一档都会回调，不能每次都写库 + 重排闹钟
    var advanceJob by remember { mutableStateOf<Job?>(null) }

    // 桌面图标：以系统 alias 状态为准（用户也可能在别处改），不用 SharedPreferences 存一份
    var appIcon by remember { mutableStateOf(AppIconManager.current(context)) }
    // 自定义图标：图片存在 files/custom_icons，真正的「换图标」靠桌面快捷方式
    val customIconStore = remember { CustomIconStore(context) }
    var customIcons by remember { mutableStateOf(customIconStore.list()) }
    var currentCustomId by remember { mutableStateOf(customIconStore.currentId()) }

    // 入口兜底：一个 launcher 入口都没生效时（换过旧预设、或那个 alias 已随版本删掉），
    // 桌面就看不到 App 了。启动时修回「安卓」，只在异常态触发，正常情况什么都不做。
    LaunchedEffect(Unit) {
        if (!AppIconManager.isHealthy(context)) {
            AppIconManager.apply(context, AppIconManager.Icon.ANDROID)
            appIcon = AppIconManager.current(context)
        }
    }

    /** 跳转登录页（登录成功后 AuthHolder 会变，下面的 LaunchedEffect 会自动刷新课表） */
    fun openLogin() {
        viewModel.dismissLoginPrompt()
        context.startActivity(Intent(context, NativeLoginActivity::class.java))
    }

    /**
     * 把 AI 生成、用户勾中的计划写进日程。
     *
     * 一条条 save 而不是批量写入：EventStore.save 内部有 Mutex + 原子落盘，
     * 单条写入失败不会连带其他几条 —— 生成 6 条坏 1 条时，用户还能拿到 5 条。
     */
    fun savePlan(drafts: List<PlanDraft>) {
        if (drafts.isEmpty()) return
        scope.launch {
            drafts.forEach { draft ->
                eventStore.save(
                    UserEvent(
                        title = draft.title,
                        startAt = draft.startAt,
                        endAt = draft.endAt,
                        tag = draft.tag,
                        note = draft.note
                    )
                )
            }
            // 新日程要立刻排进提醒窗口，否则得等下次冷启动才生效
            EventReminderScheduler.rescheduleAsync(context)
            toast(context, "已加入 ${drafts.size} 条日程")
        }
    }

    /**
     * 导入教材。
     *
     * 逐本处理、单本失败不影响其它：一批 5 本坏 1 本，用户还能拿到 4 本。
     * 课程名从课表里取，用来按文件名自动归类（匹配不上就进"未分类"）。
     */
    fun importTextbooks(uris: List<Uri>) {
        if (uris.isEmpty()) return
        scope.launch {
            val courses = uiState.loadResult?.data?.courses
                ?.map { it.name }?.distinct().orEmpty()
            importTotal = uris.size
            importDone = 0
            var okCount = 0
            val failures = mutableListOf<String>()

            uris.forEachIndexed { index, uri ->
                importingName = "第 ${index + 1} / ${uris.size} 本"
                when (val result = textbookImporter.import(uri, courses)) {
                    is TextbookImporter.Result.Success -> {
                        textbookStore.save(result.textbook)
                        okCount++
                    }
                    is TextbookImporter.Result.Failure -> failures += "${result.name}（${result.reason}）"
                }
                importDone = index + 1
            }

            importingName = ""
            toast(context, if (failures.isEmpty()) "已导入 $okCount 本教材" else "导入 $okCount 本，失败 ${failures.size} 本")
            if (failures.isNotEmpty()) toast(context, failures.first())
            // 进度条留 2.5 秒再收，一闪而过会让人以为没执行
            delay(2500)
            importTotal = 0
            importDone = 0
        }
    }

    /**
     * 触发一次超星同步（诊断用）。
     *
     * 同步是串行 + 限速的，一门课几百毫秒，十几门课要十几秒——
     * 所以丢到协程里跑，界面上显示进度，绝不阻塞主线程。
     */
    fun syncChaoxing() {
        if (chaoxingSyncing) return
        // 测试账号没有真实会话：这里的「同步」= 重新生成一份本地示例数据，
        // 效果是剩余时间刷新一遍，也能验证三档筛选与逾期分组
        if (AuthHolder.isTestSession) {
            chaoxingReport = TestAccount.chaoxingReport()
            toast(context, "测试账号：已重新生成示例数据")
            return
        }
        val startFingerprint = chaoxingSession.sessionFingerprint()
        chaoxingSyncJob = scope.launch {
            chaoxingSyncing = true
            chaoxingProgress = "准备中…"
            val fresh = runCatching {
                chaoxingApi.syncAll { text -> chaoxingProgress = text }
            }.getOrElse { e ->
                if (e is kotlinx.coroutines.CancellationException) throw e
                SyncReport(
                    startedAt = System.currentTimeMillis(),
                    finishedAt = System.currentTimeMillis(),
                    fatal = "同步崩了：${e.message}"
                )
            }
            chaoxingProgress = ""
            chaoxingSyncing = false

            // 同步途中若已退出或换号，丢弃旧账号结果
            if (!chaoxingSession.loggedIn.value || chaoxingSession.sessionFingerprint() != startFingerprint) {
                return@launch
            }

            if (fresh.fatal != null) {
                // Cookie 过期 / 网络挂了：**不要**拿一份空报告把缓存里 50 条作业冲掉。
                // 保留上次结果 + Toast 说明，比让用户看着一片「—」重登一次更友好。
                toast(context, fresh.fatal)
                return@launch
            }

            // 考试和通知都是独立一趟拉的，失败时别把上次缓存清掉。
            // 具体规则（失败 / 部分成功 / 真没通知）集中在 SyncReportMerge，有单测钉住。
            val merged = SyncReportMerge.merge(fresh, chaoxingReport)
            chaoxingReport = merged
            withContext(Dispatchers.IO) { chaoxingStore.save(merged) }
            // 作业表变了 → 提醒跟着重排（交掉的会自动剔除）
            WorkReminderScheduler.rescheduleAsync(context)
        }
    }

    // 登录页返回、登录态翻转 → 立刻同步一次。
    // 只在「本次是点卡片去登录的」时候触发，避免每次打开 App 都自动打一遍网络。
    // 反过来：登录态没了（退出登录 / 清号）→ 内存里的报告必须一起清，
    // 光清磁盘不够，卡片是直接渲染 SyncReport 的，不清就还挂着上一个人的作业。
    LaunchedEffect(chaoxingLoggedIn, chaoxingAccountId) {
        if (!chaoxingLoggedIn) {
            chaoxingSyncJob?.cancel()
            chaoxingSyncing = false
            chaoxingProgress = ""
            chaoxingReport = null
            lastChaoxingAccountId = null
        } else {
            val switched = lastChaoxingAccountId != null &&
                chaoxingAccountId != null &&
                lastChaoxingAccountId != chaoxingAccountId
            if (switched) {
                // 长按换号：清掉上一个超星账号的缓存与转储，避免串号合并
                chaoxingSyncJob?.cancel()
                chaoxingSyncing = false
                chaoxingProgress = ""
                chaoxingReport = null
                withContext(Dispatchers.IO) {
                    chaoxingStore.clear()
                    File(context.filesDir, "ChaoxingDumps").deleteRecursively()
                }
                WorkReminderScheduler.cancelAll(context)
            }
            lastChaoxingAccountId = chaoxingAccountId
            if (awaitingChaoxingLogin || switched) {
                awaitingChaoxingLogin = false
                syncChaoxing()
            }
        }
    }

    // 每次打开 App 刷一次超星数据。
    //
    // 用户的要求是「别在我点开学习页/点作业的时候才刷，等太久」，所以把刷新统一收到启动：
    // 冷启动时后台跑一次同步，界面先显示上次缓存。rememberSaveable 保证只在
    // Activity 首次创建时触发（旋屏之类的重建不会再打一遍网络），进程被杀后重开算新的一次。
    var startupChaoxingSynced by rememberSaveable { mutableStateOf(false) }
    // 只按「进入界面那一刻的登录态」判断：登录页返回后的那次同步由 awaitingChaoxingLogin 负责，
    // 这里再跟着 chaoxingLoggedIn 变一次就会重复跑两遍全量同步
    val chaoxingLoggedInAtStart = remember { chaoxingLoggedIn }
    LaunchedEffect(Unit) {
        if (chaoxingLoggedInAtStart && !startupChaoxingSynced && !isTestAccount) {
            startupChaoxingSynced = true
            if (chaoxingReport?.fatal == null) syncChaoxing()
        }
    }

    // 测试账号进出时补一份 / 清掉本地假数据
    LaunchedEffect(isTestAccount) {
        if (isTestAccount) chaoxingReport = TestAccount.chaoxingReport()
    }

    // AuthHolder.isLoggedIn 是 Compose 状态：从登录页返回后这里能立刻观察到变化
    val authLoggedIn = AuthHolder.isLoggedIn
    LaunchedEffect(authLoggedIn) { viewModel.onAuthChanged(authLoggedIn) }
    // 课表从网络刷新成功 → 把系统日历那份也跟着更新。
    // 不更新的话，用户改了课、换了教室，日历里还是开学时那份 —— 比不同步更糟。
    // 只在 NETWORK 来源时触发：缓存命中、示例数据都不算「课表变了」。
    LaunchedEffect(uiState.loadResult?.timestamp) {
        val result = uiState.loadResult
        if (result?.source == Source.NETWORK) {
            CourseCalendarSync.syncIfEnabled(context)
        }
    }

    // ── 深色模式 ──
    val systemDark = isSystemInDarkTheme()
    val isDark = when (ThemeMode.effective(settings.themeMode, currentWindowWidthClass().usesNavRail)) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        else -> systemDark
    }
    // 平板宽屏下实时同步状态栏文字浅/深色，杜绝「App 暗色但状态栏黑字」的反色冲突
    val view = LocalView.current
    val wideScreenNow = currentWindowWidthClass().isExpanded

    // ── 应用内更新（GitHub Releases 正式版检查 + 24h 低频静默自动检查）──
    var checkingUpdate by remember { mutableStateOf(false) }
    var pendingUpdateRelease by remember { mutableStateOf<com.bistu.allthebistu.data.update.UpdateRelease?>(null) }
    var autoCheckDispatched by remember { mutableStateOf(false) }
    val currentAppVersion = remember { com.bistu.allthebistu.data.update.AppUpdater.currentVersionInfo(context) }

    fun runUpdateCheck(manual: Boolean) {
        if (checkingUpdate) return
        checkingUpdate = true
        scope.launch {
            try {
                val (vc, vn) = currentAppVersion
                val result = com.bistu.allthebistu.data.update.AppUpdater.checkLatest(vc, vn)
                if (result !is com.bistu.allthebistu.data.update.UpdateCheckResult.Error) {
                    settingsStore.markUpdateChecked()
                }
                when (result) {
                    is com.bistu.allthebistu.data.update.UpdateCheckResult.Available -> {
                        pendingUpdateRelease = result.release
                    }
                    is com.bistu.allthebistu.data.update.UpdateCheckResult.UpToDate -> {
                        if (manual) {
                            toast(context, "当前已是最新版本（$vn）")
                        }
                    }
                    is com.bistu.allthebistu.data.update.UpdateCheckResult.Error -> {
                        if (manual) {
                            val hint = if (result.detail.isNotBlank()) "${result.message}（${result.detail}）" else result.message
                            toast(context, hint)
                        }
                    }
                }
            } finally {
                checkingUpdate = false
            }
        }
    }

    LaunchedEffect(settings.autoUpdateCheck, settings.lastUpdateCheckAt) {
        if (autoCheckDispatched) return@LaunchedEffect
        val shouldRun = com.bistu.allthebistu.data.update.AppUpdateParser.shouldAutoCheck(
            enabled = settings.autoUpdateCheck,
            lastCheckedAtMs = settings.lastUpdateCheckAt,
            nowMs = System.currentTimeMillis()
        )
        if (shouldRun) {
            autoCheckDispatched = true
            runUpdateCheck(manual = false)
        }
    }

    pendingUpdateRelease?.let { release ->
        com.bistu.allthebistu.ui.update.AppUpdateDialog(
            release = release,
            currentVersionName = currentAppVersion.second,
            isExpanded = wideScreenNow,
            onDismiss = { pendingUpdateRelease = null }
        )
    }

    SideEffect {
        if (wideScreenNow) {
            val window = (context as? android.app.Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
            }
        }
    }

    // 未实现功能的统一提示，避免点了没反应
    pendingFeature?.let { feature ->
        AlertDialog(
            onDismissRequest = { pendingFeature = null },
            title = { Text(feature) },
            text = { Text("这个功能还在开发中。") },
            confirmButton = {
                TextButton(onClick = { pendingFeature = null }) { Text("知道了") }
            }
        )
    }

    // ── 主框架：内容区 + 悬浮导航栏 ──
    // 未登录时底部还会浮一条「还没登录」引导条，它压在页面之上。
    // 先把它的真实高度量出来，再从内容区底部扣掉，否则它会把课表卡最后
    // 一两行盖掉（看起来像课表被裁断了），也会盖住各页滚到底的内容。
    // 笔记与 AI 提问页不依赖教务登录，不显示底部登录引导条（避免压住画布、浮窗输入框或圈画选区）
    val showLoginPrompt = uiState.showLoginPrompt &&
        !uiState.isLoggedIn &&
        currentTab != MainTab.NOTES &&
        currentTab != MainTab.AI_CHAT
    var loginBarHeightPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val baseMetrics = LocalUiMetrics.current
    val contentMetrics = remember(baseMetrics, showLoginPrompt, loginBarHeightPx) {
        if (showLoginPrompt && loginBarHeightPx > 0) {
            // 空隙同样用 cardGap：页面上四道缝（标题 / 周次卡 / 课表卡 / 引导条）
            // 必须一样宽。这里以前写死 8dp，比其余的 cardGap 窄一截，
            // 卡片下沿看着就是「贴着」引导条。
            baseMetrics.copy(extraBottom = with(density) { loginBarHeightPx.toDp() } + baseMetrics.cardGap)
        } else {
            baseMetrics
        }
    }

    // ── 平板：底部悬浮栏换左侧竖栏（见 ui/adaptive/WindowSize.kt 的尺寸表）──
    // 卡片半径、描边、选中块颜色都还是同一份 UiMetrics，所以切换档位时导航只是「换了个位置」。
    val widthClass = currentWindowWidthClass()
    // 窗口缩出平板宽屏（<840dp）时，自动退回课表页，确保手机端/中档不会停留在宽屏专属功能页
    LaunchedEffect(widthClass.isExpanded, currentTab) {
        if (!widthClass.isExpanded && (currentTab == MainTab.NOTES || currentTab == MainTab.AI_CHAT)) {
            currentTab = MainTab.SCHEDULE
        }
    }
    // 侧栏在 Row 里自己占宽，内容区就不该再为底栏让出底部空间了；
    // 未登录引导条那份 extraBottom 得留着，它仍然浮在底部。
    val contentMetricsForLayout = if (widthClass.usesNavRail) {
        // 侧栏档底栏不在了，高度那部分让出来；边距留着，否则卡片会贴到屏幕底边
        contentMetrics.copy(dockHeight = 0.dp)
    } else {
        contentMetrics
    }

    // 宽屏下每个 tab 都要吃满 1200dp：课表是「798 网格 + 356 概览栏」，
    // 学习是「60/40 双栏」，「我的」是「300 索引 + 内容」。840dp 装不下任何一套。
    // 手机档（Compact）根本不进这个分支，仍然是原来的单列铺满。
    // 宽屏下笔记与 AI 提问铺满侧栏右侧全部宽度（最大化手写面积）；其余页限宽 1200dp
    val contentMaxWidth = when {
        widthClass.isExpanded && (currentTab == MainTab.NOTES || currentTab == MainTab.AI_CHAT) ->
            androidx.compose.ui.unit.Dp.Unspecified
        widthClass.isExpanded -> WideContentMaxWidth
        else -> ContentMaxWidth
    }

    // 笔记全铺画布打开时沉浸收起左侧 76dp 导航栏，把手写与停靠分屏面积最大化
    var noteImmersive by remember { mutableStateOf(false) }
    LaunchedEffect(currentTab) {
        if (currentTab != MainTab.NOTES && noteImmersive) {
            noteImmersive = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxSize()) {

            if (widthClass.usesNavRail) {
                AnimatedVisibility(
                    visible = !(widthClass.isExpanded && currentTab == MainTab.NOTES && noteImmersive),
                    enter = expandHorizontally(com.bistu.allthebistu.ui.wide.WideMotion.springFluid()) + fadeIn(),
                    exit = shrinkHorizontally(com.bistu.allthebistu.ui.wide.WideMotion.springFluid()) + fadeOut()
                ) {
                    SideNavRail(
                        currentTab = currentTab,
                        onTabSelected = { currentTab = it },
                        modifier = Modifier.fillMaxHeight()
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    // 侧栏档没有悬浮底栏挡在下面，内容会一直铺到手势导航条下面，
                    // 卡片圆角贴着屏幕边、文字压在手势条上。这里让一块系统手势区。
                    .then(
                        if (widthClass.usesNavRail && !(widthClass.isExpanded && currentTab == MainTab.NOTES && noteImmersive)) {
                            Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        } else {
                            Modifier
                        }
                    ),
                // 宽屏限宽：横屏 1280dp 时卡片会被拉成一整条，一行两端隔着大半个屏幕。
                // 居中摆一块「纸」，两侧留白；手机 / 小平板本来就窄，等于没限制。
                // 课表页是例外：它要装「798 网格 + 356 概览栏」，840dp 会把两栏一起挤扁。
                contentAlignment = Alignment.TopCenter
            ) {
            Box(
                modifier = Modifier
                    .widthIn(max = contentMaxWidth)
                    .fillMaxHeight()
            ) {

        // AI 计划二级页 / 教材库 / 阅读器 / 超星清单打开时**不渲染**底下这套：玻璃风格的页面背景是透明的
        // （靠根部的 StyleGlow 铺色），留着底下那层就会两层糊在一起
        if (!showAiPlan && !showTextbooks && !showWorks && readingTextbook == null) {

        CompositionLocalProvider(LocalUiMetrics provides contentMetricsForLayout) {
            // 仅平板宽屏（≥840dp）启用优雅的页面切换转场；手机/中档保持原样直出，零改动
            val renderTab: @Composable (MainTab) -> Unit = { tab ->
                when (tab) {
                MainTab.SCHEDULE -> ScheduleScreen(
                    uiState = uiState,
                    settings = settings,
                    isDark = isDark,
                    onRefresh = viewModel::refresh,
                    onAddEvent = {
                        // 默认接「现在之后」的时间，用户改两下就能存
                        editingEvent = null
                        editorOpen = true
                    },
                    onReminderSettings = { showReminderSheet = true },
                    onOpenLogin = { openLogin() },
                    actions = CourseActions(
                        onSaveNote = viewModel::saveNote,
                        onHide = viewModel::hideCourse,
                        onEdit = viewModel::editCourse,
                        onClone = viewModel::cloneCourse,
                        onRemoveClone = viewModel::removeClone,
                        onReset = viewModel::resetCourse
                    ),
                    // 宽屏右栏的概览卡：手机档不渲染这一栏，传 null 省一次重算
                    report = if (widthClass.isExpanded) chaoxingVisible else null,
                    exams = uiState.exams,
                    onOpenWorks = { index -> openWorks(index) }
                )

                MainTab.STUDY -> StudyScreen(
                    uiState = uiState,
                    colorScheme = settings.colorScheme,
                    isDark = isDark,
                    events = events,
                    onEventClick = { event ->
                        editingEvent = event
                        editorOpen = true
                    },
                    onAddEvent = {
                        editingEvent = null
                        editorOpen = true
                    },
                    onOpenAiPlan = { showAiPlan = true },
                    onOpenTextbooks = { showTextbooks = true },
                    textbookCount = textbooks.size,
                    onOpenChaoxing = {
                        // 点卡片只做一件事：进作业列表。
                        //
                        // 以前已登录时点它就顺手跑一次全量同步（22 门课挨个拉），
                        // 用户只是想看「还有啥要交」，却要等半分钟 —— 反馈很明确：很烦。
                        // 现在刷新的时机只有一个：打开 App 时（见下面的启动同步）。
                        // 上次整体失败（Cookie 过期等）仍按未登录处理，否则点进去也是空的。
                        val needLogin = !chaoxingLoggedIn || chaoxingReport?.fatal != null
                        if (needLogin) {
                            awaitingChaoxingLogin = true
                            ChaoxingLoginActivity.start(context)
                        } else {
                            openWorks(0)
                        }
                    },
                    onReloginChaoxing = {
                        awaitingChaoxingLogin = true
                        ChaoxingLoginActivity.start(context)
                    },
                    onOpenWorks = { openWorks(0) },
                    onOpenExams = { openWorks(1) },
                    onOpenNotices = { openWorks(2) },
                    chaoxingLoggedIn = chaoxingLoggedIn,
                    chaoxingSyncing = chaoxingSyncing,
                    chaoxingProgress = chaoxingProgress,
                    chaoxingReport = chaoxingVisible
                )

                MainTab.LIFE -> LifeScreen()

                // 笔记 / AI 提问：仅平板宽屏（≥840dp）可见
                MainTab.NOTES -> if (widthClass.isExpanded) {
                    WideNotesScreen(
                        settings = settings,
                        onOpenAiSettings = { showApiKeySheet = true },
                        onFingerDrawChange = { enabled ->
                            scope.launch { settingsStore.setNoteFingerDrawEnabled(enabled) }
                        },
                        onImmersiveChange = { immersive -> noteImmersive = immersive }
                    )
                }

                MainTab.AI_CHAT -> if (widthClass.isExpanded) {
                    WideAiChatScreen(
                        settings = settings,
                        onOpenAiSettings = { showApiKeySheet = true }
                    )
                }

                // 课本：只有平板侧栏会选到这一格（手机底部栏已过滤）。
                // 手机上的课本仍是「学习」页点进来的二级页，走下面那段覆盖层，
                // 两边共用同一个页面，只是这里不画返回箭头。
                MainTab.TEXTBOOK -> TextbookLibraryScreen(
                    textbooks = textbooks,
                    importingName = importingName,
                    importDone = importDone,
                    importTotal = importTotal,
                    onImport = { uris -> importTextbooks(uris) },
                    onOpen = { book -> readingTextbook = book },
                    onDelete = { book -> scope.launch { textbookStore.delete(book.id) } },
                    onBack = { currentTab = MainTab.STUDY },
                    showBack = false
                )

                MainTab.PROFILE -> ProfileScreen(
                    settings = settings,
                    isLoggedIn = uiState.isLoggedIn,
                    chaoxingLoggedIn = chaoxingLoggedIn,
                    onUiStyleChange = { style -> scope.launch { settingsStore.setUiStyle(style) } },
                    onThemeModeChange = { mode -> scope.launch { settingsStore.setThemeMode(mode) } },
                    onColorSchemeChange = { scheme -> scope.launch { settingsStore.setColorScheme(scheme) } },
                    onFontLevelChange = { level -> scope.launch { settingsStore.setFontLevel(level) } },
                    onAiChatSidebarChange = { enabled ->
                        scope.launch { settingsStore.setAiChatSidebarEnabled(enabled) }
                    },
                    onNicknameChange = { name -> scope.launch { settingsStore.setNickname(name) } },
                    onWallpaperScrimChange = { v ->
                        scope.launch { settingsStore.setWallpaperScrim(v) }
                    },
                    currentAppIcon = appIcon,
                    onAppIconChange = { icon ->
                        // 不能只比图标值：全部 alias 被禁用时 current() 也会兜底成「经典」，
                        // 那样点当前项会被跳过，用户就再也没法把入口修回来
                        if (icon != appIcon || !AppIconManager.isHealthy(context)) {
                            // 切 alias 会重建桌面图标，部分 launcher 会顺带把 App 进程收掉，
                            // 所以不 scope.launch —— 这是同步系统调用，必须当场做完
                            if (AppIconManager.apply(context, icon)) {
                                appIcon = icon
                                toast(context, "已切换，回桌面看新图标")
                            } else {
                                // 失败时系统状态可能已回滚，重新读一次，别让选中态和桌面不一致
                                appIcon = AppIconManager.current(context)
                                toast(context, "切换失败，这台设备可能限制了桌面图标修改")
                            }
                        }
                    },
                    customIcons = customIcons,
                    currentCustomId = currentCustomId,
                    onPickCustomIcon = { uri ->
                        scope.launch {
                            val item = withContext(Dispatchers.IO) { customIconStore.add(uri) }
                            customIcons = customIconStore.list()
                            currentCustomId = customIconStore.currentId()
                            if (item == null) {
                                toast(context, "这张图读不出来，换一张试试")
                            } else {
                                val bmp = withContext(Dispatchers.IO) {
                                    customIconStore.loadBitmap(item, 288)
                                }
                                val ok = bmp != null && LauncherShortcut.apply(context, bmp, item.id)
                                toast(
                                    context,
                                    if (ok) "已更新桌面图标，回桌面看看"
                                    else "这台设备的桌面不支持自定义图标"
                                )
                            }
                        }
                    },
                    onUseCustomIcon = { id ->
                        scope.launch {
                            customIconStore.markUsed(id)
                            currentCustomId = customIconStore.currentId()
                            val item = customIconStore.list().firstOrNull { it.id == id }
                            val bmp = item?.let {
                                withContext(Dispatchers.IO) { customIconStore.loadBitmap(it, 288) }
                            }
                            val ok = bmp != null && LauncherShortcut.apply(context, bmp, item.id)
                            toast(
                                context,
                                if (ok) "已更新桌面图标" else "这台设备的桌面不支持自定义图标"
                            )
                        }
                    },
                    onRemoveCustomIcon = { id ->
                        scope.launch {
                            withContext(Dispatchers.IO) { customIconStore.remove(id) }
                            customIcons = customIconStore.list()
                            currentCustomId = customIconStore.currentId()
                            toast(context, "已删除这张图标")
                        }
                    },
                    onLogin = { openLogin() },
                    onLogout = { viewModel.logout() },
                    onOpenAiSettings = { showApiKeySheet = true },
                    onOpenChaoxing = {
                        awaitingChaoxingLogin = true
                        ChaoxingLoginActivity.start(context)
                    },
                    onOpenReminders = { showReminderSheet = true },
                    checkingUpdate = checkingUpdate,
                    onCheckUpdate = { runUpdateCheck(manual = true) },
                    onAutoUpdateCheckChange = { enabled ->
                        scope.launch { settingsStore.setAutoUpdateCheck(enabled) }
                    }
                )
            }
            }
            if (widthClass.isExpanded) {
                WideTabTransition(targetState = currentTab) { tab -> renderTab(tab) }
            } else {
                renderTab(currentTab)
            }
        }

        // 未登录 → 每次启动在底部提示一次（不记忆、不打扰已登录用户）
        // 这里写全限定名：外层多了个 Row 之后，`AnimatedVisibility` 会优先解析成
        // RowScope 的那个扩展（把子项当行内元素排），我们要的是普通的浮层版本
        androidx.compose.animation.AnimatedVisibility(
            visible = showLoginPrompt,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(if (widthClass.isExpanded) Alignment.BottomEnd else Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(
                    end = if (widthClass.isExpanded) 20.dp else 0.dp,
                    bottom = if (widthClass.isExpanded) 14.dp else baseMetrics.contentBottom
                )
        ) {
            if (widthClass.isExpanded) {
                com.bistu.allthebistu.ui.wide.WideLoginPromptBar(
                    onLogin = { openLogin() },
                    onDismiss = { viewModel.dismissLoginPrompt() }
                )
            } else {
                LoginPromptBar(
                    onLogin = { openLogin() },
                    onDismiss = { viewModel.dismissLoginPrompt() },
                    onHeightChange = { loginBarHeightPx = it }
                )
            }
        }

        // 悬浮导航栏（底部加 insets，避开手势导航条/虚拟按键）
        // 平板上不画：导航已经在左侧竖栏里了
        if (!widthClass.usesNavRail) {
            FloatingBottomBar(
                currentTab = currentTab,
                onTabSelected = { currentTab = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            )
        }

            }
        }

        // AI 学习计划二级页：替代上面那一整套（含底栏），不是叠在上面
        // 放在这里（而不是学 tab 内部）是因为学习页本身是可滚动的 Column，
        // 在里面套一层全屏页还得处理滚动冲突和返回手势，不如在根层盖一页干净。
        if (showAiPlan) {
            val aiData = uiState.loadResult?.data
            val aiWeek = remember(aiData) {
                aiData?.let {
                    DateUtils.displayWeek(
                        termWeeks = it.termWeeks,
                        termStartDate = TERM_START_OF_TERM,
                        weekRange = it.displayWeekRange
                    )
                } ?: 1
            }
            AiPlanScreen(
                courses = aiData?.courses.orEmpty(),
                week = aiWeek,
                todayDow = DateUtils.todayDayOfWeek(),
                config = settings.aiConfig,
                studyNote = settings.aiStudyNote,
                // 页内已经防抖过（停手 600ms 才回调），这里直接落库
                onStudyNoteChange = { text ->
                    scope.launch { settingsStore.setAiStudyNote(text) }
                },
                onOpenSettings = { showApiKeySheet = true },
                onBack = { showAiPlan = false },
                onSavePlan = { drafts -> savePlan(drafts) }
            )
        }

        // ── 作业 / 考试清单（全屏，盖住学习页）──
        if (showWorks) {
            ChaoxingWorksScreen(
                report = chaoxingVisible,
                loggedIn = chaoxingLoggedIn,
                syncing = chaoxingSyncing,
                syncProgress = chaoxingProgress,
                // 考试页签只显示教务考试安排（用户口径：考试数据来自学校，不是超星）
                jwxtExams = uiState.exams,
                jwxtExamsLoading = uiState.examLoading,
                jwxtExamsError = uiState.examError,
                jwxtExamsFetchedAt = uiState.examFetchedAt,
                jwxtLoggedIn = uiState.isLoggedIn,
                onBack = { showWorks = false },
                onSync = { syncChaoxing() },
                onRefreshJwxtExams = { viewModel.refreshExams() },
                onOpenWork = { work ->
                    val url = ChaoxingWebActivity.normalizeUrl(work.detailUrl)
                    if (url == null) {
                        toast(context, "这条作业没有详情链接")
                    } else {
                        ChaoxingWebActivity.start(context, url, work.title)
                    }
                },
                ignoredCount = ignoredWorkKeys.size,
                onIgnoreWork = { work ->
                    val next = ignoredWorkKeys + work.ignoreKey
                    ignoredWorkKeys = next
                    IgnoredWorksStore.save(context, next)
                    toast(context, "已忽略这条作业，可在筛选行右侧恢复")
                },
                onRestoreIgnored = {
                    ignoredWorkKeys = emptySet()
                    IgnoredWorksStore.clear(context)
                    toast(context, "已恢复全部忽略的作业")
                },
                onOpenNotice = { notice ->
                    val url = ChaoxingWebActivity.normalizeUrl(notice.url)
                    if (url == null) toast(context, "这条通知没有详情链接")
                    else ChaoxingWebActivity.start(context, url, notice.title)
                },
                initialTab = worksInitialTab
            )
        }

        // ── 电子课本：教材库（列表）──
        if (showTextbooks && readingTextbook == null) {
            TextbookLibraryScreen(
                textbooks = textbooks,
                importingName = importingName,
                importDone = importDone,
                importTotal = importTotal,
                onImport = { uris -> importTextbooks(uris) },
                onOpen = { book -> readingTextbook = book },
                onDelete = { book -> scope.launch { textbookStore.delete(book.id) } },
                onBack = { showTextbooks = false }
            )
        }

        // ── 电子课本：阅读器（全屏，盖住教材库）──
        readingTextbook?.let { book ->
            TextbookReaderScreen(
                textbook = book,
                file = textbookStore.fileOf(book),
                onBack = { readingTextbook = null },
                onProgress = { page ->
                    scope.launch { textbookStore.updateProgress(book.id, page) }
                }
            )
        }
            }
        }
    }

    // ── 课程提醒设置 ──
    // 顶栏和「我的」页两个入口共用这一个弹窗，避免两处 UI 各写一遍、
    // 以后改文案还得改两个地方
    if (showReminderSheet) {
        ReminderSettingsSheet(
            settings = settings,
            onDismiss = { showReminderSheet = false },
            onEnabledChange = { enabled ->
                scope.launch {
                    settingsStore.setReminderEnabled(enabled)
                    if (enabled) {
                        CourseReminderScheduler.rescheduleAsync(context)
                        EventReminderScheduler.rescheduleAsync(context)
                        toast(context, "已开启，未来两周的课和日程会按设置提前提醒")
                    } else {
                        CourseReminderScheduler.cancelAll(context)
                        EventReminderScheduler.cancelAll(context)
                        toast(context, "已关闭课程提醒")
                    }
                }
            },
            onAdvanceChange = { minutes ->
                // 拖滑块时每跨一档都会回调。写 DataStore、撤销+重排闹钟、
                // 重写整套日历事件都是重活，等手指停下来再做
                advanceJob?.cancel()
                advanceJob = scope.launch {
                    delay(ADVANCE_DEBOUNCE_MS)
                    settingsStore.setReminderAdvanceMinutes(minutes)
                    CourseReminderScheduler.rescheduleAsync(context)
                    EventReminderScheduler.rescheduleAsync(context)
                    // 提前量变了，日历里每条事件的 VALARM 也得跟着改，否则两边说法不一致
                    if (settings.calendarSyncEnabled) {
                        CourseCalendarSync.sync(context, ReminderPlanner.sanitizeAdvance(minutes))
                    }
                }
            },
            onCalendarSyncChange = { enabled ->
                scope.launch {
                    settingsStore.setCalendarSyncEnabled(enabled)
                    if (enabled) {
                        val result = CourseCalendarSync.sync(context, settings.reminderAdvanceMinutes)
                        toast(
                            context,
                            if (result.ok) {
                                "已写入系统日历：${result.eventCount} 条课程"
                            } else {
                                "同步失败：${result.reason}"
                            }
                        )
                    } else {
                        val cleared = CourseCalendarSync.clear(context)
                        toast(context, "已清掉日历里的 $cleared 条课程")
                    }
                }
            }
        )
    }

    // ── API Key 设置 ──
    // 学习页 AI 卡片的「去设置」和「我的 → API Key 设置」都落到这里
    if (showApiKeySheet) {
        ApiKeySheet(
            initial = settings.aiConfig,
            onDismiss = { showApiKeySheet = false },
            onSave = { apiKey, baseUrl, model ->
                scope.launch {
                    settingsStore.setAiConfig(apiKey, baseUrl, model)
                    toast(context, if (apiKey.isBlank()) "已清除密钥" else "已保存，可以去生成学习计划了")
                }
                showApiKeySheet = false
            }
        )
    }

    // ── 自定义日程：新建 / 编辑 ──
    // 顶栏「+」和「学习」页里点某条日程共用这一个面板：
    // editingEvent 为 null 就是新建，否则是编辑（面板右上角会多一个「删除」）
    if (editorOpen) {
        EventEditorSheet(
            initial = editingEvent,
            onDismiss = { editorOpen = false },
            onSave = { event ->
                scope.launch {
                    eventStore.save(event)
                    // 存完立刻重排日程提醒：否则要等下次冷启动才生效
                    EventReminderScheduler.rescheduleAsync(context)
                    toast(
                        context,
                        if (event.id.isBlank()) "已添加「${event.title}」" else "已保存「${event.title}」"
                    )
                }
                editorOpen = false
            },
            onDelete = { event ->
                scope.launch {
                    eventStore.delete(event.id)
                    EventReminderScheduler.rescheduleAsync(context)
                }
                editorOpen = false
                toast(context, "已删除「${event.title}」")
            }
        )
    }
}

/** 提前量滑块的落盘去抖：拖动过程中不写盘，停手后一次性生效 */
private const val ADVANCE_DEBOUNCE_MS = 400L

private fun toast(context: android.content.Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

/**
 * 底部登录引导条（未登录时展示一次）。
 *
 * 视觉上要能看出是「浮在课表上方的一层」，但底色和课表卡片一样都是纯白时
 * 会糊成一片，所以这里用两件事拉开层次（HyperOS 不靠阴影，靠色差和描边）：
 *  1. 底色换成 surfaceVariant，比卡片深一档
 *  2. 加 0.5dp 发丝描边，给边缘一个明确的边界
 */
@Composable
private fun LoginPromptBar(
    onLogin: () -> Unit,
    onDismiss: () -> Unit,
    onHeightChange: (Int) -> Unit = {}
) {
    // 圆角跟卡片令牌走（26.29）：所有卡片一律 22dp，和小米设置一致
    val shape = RoundedCornerShape(LocalUiMetrics.current.cardRadius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 高度上报给 MainActivity：内容区要按这个高度缩短，卡片才不会被盖住
            .onSizeChanged { onHeightChange(it.height) }
            .padding(horizontal = HyperSpacing.pageHorizontal)
            // 和其它卡片**同一套材质**：底色 + 环境渐变 + 发丝描边 + 上沿内高光 + 阴影。
            //
            // 以前这里是「不透明底色 + 不要描边」的手写实现，理由是「靠投影和位置区分就够了」。
            // 实际看下来它夹在一堆有高光的卡片中间，边缘是死平的，一眼就是另一套材质（用户反馈）。
            // styleCard 的底色本身就不透明（见 defaultCardColor 的注释），浮层该有的隔离不会被破坏。
            .styleCard(shape = shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "还没登录",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "登录后可同步真实课表，要去登录吗？",
                fontSize = 11.sp,
                maxLines = 2,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        TextButton(onClick = onDismiss) {
            Text("稍后", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Button(
            onClick = onLogin,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text("去登录", fontSize = 13.sp)
        }
    }
}

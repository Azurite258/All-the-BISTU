package com.bistu.allthebistu.ui.schedule

import com.bistu.allthebistu.data.Course
import com.bistu.allthebistu.data.ExamArrangement
import com.bistu.allthebistu.data.chaoxing.ChaoxingWork

/**
 * 课表右栏「本周概览」的一次性快照。
 *
 * 单独建一个不可变的 data class，而不是让 Composable 直接读 [SyncReport] 和 exams 列表：
 *  - 右栏在平板宽度下是常驻的，每周切页都会重组，这里算一次就够了；
 *  - 口径（哪些算「待交」、考试要不要过滤掉已结束的）只在 [buildOverviewSummary] 里写一遍，
 *    卡片、测试、以后的小组件都取同一份，不会各算各的。
 */
data class OverviewSummary(
    /** 待交作业条数（已过截止但状态还是未交的也算，界面会单独标红） */
    val pendingCount: Int = 0,
    /** 最早到期的那条作业，用于 Hero 上方的一行提示 */
    val nearestWork: ChaoxingWork? = null,
    /** 即将截止列表，最多三条（宽屏右栏放得下且还能露出近期考试；手机端面板自行截到两条） */
    val upcomingWorks: List<ChaoxingWork> = emptyList(),
    /** 最近一场还没开考的教务考试 */
    val nearestExam: ExamArrangement? = null,
    /** 近期考试列表，最多两条 */
    val upcomingExams: List<ExamArrangement> = emptyList(),
    /** 本学期全部教务考试（含已考完的），按开考时间升序，供右栏完整列出 */
    val allExams: List<ExamArrangement> = emptyList(),
    /** 当前这一周排了几节课（只数已排课的） */
    val weekCourseCount: Int = 0,
    /** 超星上次同步完成的时刻；0 表示没同步过 */
    val syncAt: Long = 0L,
    /** 有没有拿到过超星报告（没登录 / 没同步时为 false，KPI 显示「—」而不是 0） */
    val hasReport: Boolean = false,
) {
    /** 作业数文案：没报告时显示「—」，不能让用户以为「0 条」 */
    val pendingCountText: String get() = if (hasReport) pendingCount.toString() else "—"

    /** 最近考试的副标题：没考试时给一句人话，而不是空白 */
    val examSubtitle: String?
        get() = when {
            nearestExam == null -> null
            else -> nearestExam.let { e ->
                if (e.examType.isNotBlank()) "${e.courseName} · ${e.examType}" else e.courseName
            }
        }
}

/** 一天 / 一小时的毫秒数，写在这里避免各处重复 */
private const val HOUR_MS = 60L * 60L * 1000L
private const val DAY_MS = 24L * HOUR_MS

/**
 * 右栏 Hero 上「下一节课」。
 *
 * 只保留界面需要的字段，而不是把整个 [Course] 传下去：
 * 右栏不负责展示课程代码、周次那些东西，少传一点就少一处口径。
 */
data class NextClass(
    val courseName: String,
    val room: String,
    /** "09:50"，取不到时间时为空串 */
    val startTime: String,
    val endTime: String,
    /** 距离上课还有多久；正在上课时为 0 */
    val startsInMillis: Long,
    /** 现在正在上这节课 */
    val isRunning: Boolean,
    /** 教师名，用于右栏副标题；空串表示没这门课的信息 */
    val teacher: String = "",
    /** "第 3–5 节"；课程没排节次时为空串 */
    val sectionText: String = "",
)

/**
 * 从待交作业 + 教务考试 + 本周节数算出右栏要的那一份数据。
 *
 * 只收「已经排好序的待交作业」而不是整份 [SyncReport]：
 *  - 右栏只关心这一条链路，不想要 courses 那层壳，测试里也不用造整门课；
 *  - 排序口径 [SyncReport.pendingWorks] 已经定好了，这里不再排一遍。
 *
 * @param pendingWorks 待交作业；**null 表示没拿到过超星报告**（没登录 / 没同步过），
 *   和「拿到了但一条都没有」（空列表）要在界面上区分开
 * @param now 判定「已过期 / 还没开始」用的当前时刻，测试里传固定值
 */
fun buildOverviewSummary(
    pendingWorks: List<ChaoxingWork>?,
    exams: List<ExamArrangement>,
    weekCourseCount: Int,
    now: Long = System.currentTimeMillis(),
    syncAt: Long = 0L,
): OverviewSummary {
    val pending = pendingWorks.orEmpty()
    // 已开考或没时间字段的考试不进「近期考试」：教务一学期就给几场，
    // 把考完的留在最上面会让右栏长期显示一场早就结束的考试。
    val futureExams = exams
        .filter { it.hasTime && it.startAt > now }
        .sortedBy { it.startAt }

    return OverviewSummary(
        pendingCount = pending.size,
        nearestWork = pending.firstOrNull(),
        upcomingWorks = pending.take(3),
        nearestExam = futureExams.firstOrNull(),
        upcomingExams = futureExams.take(2),
        allExams = exams.sortedWith(compareBy({ if (it.hasTime) 0 else 1 }, { it.startAt })),
        weekCourseCount = weekCourseCount,
        syncAt = syncAt,
        hasReport = pendingWorks != null,
    )
}

/**
 * 「还有 42 分钟」这种倒计时文案。
 *
 * 分档是为了不出现「还有 0 分钟后」：28 秒时显示「不到 1 分钟」比「0 分钟」诚实。
 */
fun countdownText(millis: Long): String = when {
    millis <= 0L -> "正在进行"
    millis < 60_000L -> "不到 1 分钟"
    millis < HOUR_MS -> "${millis / 60_000L} 分钟后"
    millis < DAY_MS -> "${millis / HOUR_MS} 小时后"
    else -> "${millis / DAY_MS} 天后"
}

/** 作业截止文案：已过期单独给一句，不然「剩 -3 小时」很怪 */
fun dueText(dueAt: Long?, now: Long = System.currentTimeMillis()): String = when {
    dueAt == null -> "无截止时间"
    dueAt <= now -> "已截止"
    dueAt - now < HOUR_MS -> "剩 ${((dueAt - now) / 60_000L).coerceAtLeast(1L)} 分钟"
    dueAt - now < DAY_MS -> "剩 ${(dueAt - now) / HOUR_MS} 小时"
    else -> "剩 ${(dueAt - now) / DAY_MS} 天"
}

/** 考试还剩几天：不用「还剩 216 小时」，按天说才对得上人的直觉 */
fun daysLeftText(startAt: Long, now: Long = System.currentTimeMillis()): String {
    val diff = startAt - now
    return when {
        diff <= 0L -> "已开考"
        diff < DAY_MS -> "今天"
        else -> "${diff / DAY_MS} 天后"
    }
}

// ── 下一节课 ────────────────────────────────────────────────────────────────

/** "09:50" → 590（当天第几分钟）；格式不对返回 null */
internal fun parseHourMinute(text: String): Int? {
    val parts = text.trim().split(':')
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

/** 一节课的起止分钟数：优先用课程自带时间，没有就查节次表 */
internal fun courseMinutes(course: Course): Pair<Int, Int>? {
    val start = parseHourMinute(course.beginTime) ?: PeriodTimes.of(course.beginSection)?.let { parseHourMinute(it.startTime) }
    val end = parseHourMinute(course.endTime) ?: PeriodTimes.of(course.endSection)?.let { parseHourMinute(it.endTime) }
    return if (start != null && end != null) start to end else null
}

/**
 * 今天（或指定星期）还没上完的第一节课。
 *
 * 口径：
 *  - 只算这一周真的有课的（[Course.isInWeek]），否则会把上周的课当成「即将开始」；
 *  - 「正在上」优先于「下一节」：上课中显示`正在进行`比显示下午那节更有用；
 *  - 今天已经全上完 → null，右栏换回「今天没课了」的文案。
 *
 * @param minuteOfDay 当前时刻在当天的分钟数（0..1439），由调用方用日历算好传入，方便测试
 */
fun findNextClass(
    courses: List<Course>,
    dayOfWeek: Int,
    weekNumber: Int,
    minuteOfDay: Int,
): NextClass? {
    val today = courses
        .filter { it.dayOfWeek == dayOfWeek && it.isInWeek(weekNumber) && it.isArranged }
        .mapNotNull { course ->
            val range = courseMinutes(course) ?: return@mapNotNull null
            Triple(course, range.first, range.second)
        }
        .sortedBy { it.second }

    val running = today.firstOrNull { minuteOfDay >= it.second && minuteOfDay < it.third }
    if (running != null) {
        return NextClass(
            courseName = running.first.name,
            room = running.first.room,
            startTime = running.first.beginTime.ifBlank { PeriodTimes.of(running.first.beginSection)?.startTime.orEmpty() },
            endTime = running.first.endTime.ifBlank { PeriodTimes.of(running.first.endSection)?.endTime.orEmpty() },
            startsInMillis = 0L,
            isRunning = true,
            teacher = running.first.teacher,
            sectionText = sectionLabel(running.first),
        )
    }

    val upcoming = today.firstOrNull { it.second > minuteOfDay } ?: return null
    return NextClass(
        courseName = upcoming.first.name,
        room = upcoming.first.room,
        startTime = upcoming.first.beginTime.ifBlank { PeriodTimes.of(upcoming.first.beginSection)?.startTime.orEmpty() },
        endTime = upcoming.first.endTime.ifBlank { PeriodTimes.of(upcoming.first.endSection)?.endTime.orEmpty() },
        startsInMillis = (upcoming.second - minuteOfDay).toLong() * 60_000L,
        isRunning = false,
        teacher = upcoming.first.teacher,
        sectionText = sectionLabel(upcoming.first),
    )
}

/**
 * "第 3–5 节"（单节时写「第 3 节」）；课程没排节次时返回空串。
 * 右栏概览卡右上角那个芯片要的就是这两个信息：节次 + 起始时间。
 */
internal fun sectionLabel(course: Course): String {
    val b = course.beginSection
    val e = course.endSection
    if (b < 1) return ""
    return if (e > b) "第 $b–$e 节" else "第 $b 节"
}

/** 当前时刻在当天的分钟数（本地时区） */fun minuteOfDayNow(now: Long = System.currentTimeMillis()): Int {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = now
    return cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
}

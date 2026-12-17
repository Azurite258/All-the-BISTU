package com.bistu.allthebistu.ui.schedule

import com.bistu.allthebistu.data.ExamArrangement
import com.bistu.allthebistu.data.chaoxing.ChaoxingWork
import com.bistu.allthebistu.data.chaoxing.WorkStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 课表右栏概览的口径。
 *
 * 这里守的是「右栏不能骗人」：
 *  - 没同步过超星 → 作业数显示「—」，不能显示 0（用户会以为真没作业）；
 *  - 考完的考试不能继续占着「近期考试」；
 *  - 倒计时/截止文案的分档边界不能出现「0 分钟后」「剩 -3 小时」。
 */
class ScheduleOverviewTest {

    private val hour = 60L * 60L * 1000L
    private val day = 24L * hour
    private val now = 1_800_000_000_000L

    private fun work(title: String, dueAt: Long?, status: WorkStatus = WorkStatus.PENDING) = ChaoxingWork(
        courseName = "高等数学",
        title = title,
        status = status,
        statusText = status.label,
        remainText = "",
        dueAt = dueAt,
    )

    private fun exam(name: String, startAt: Long) = ExamArrangement(courseName = name, startAt = startAt)

    @Test
    fun `没有超星报告时作业数显示横线而不是 0`() {
        val summary = buildOverviewSummary(pendingWorks = null, exams = emptyList(), weekCourseCount = 18, now = now)
        assertEquals("—", summary.pendingCountText)
        assertFalse(summary.hasReport)
        assertEquals(18, summary.weekCourseCount)
        assertNull(summary.nearestWork)
    }

    @Test
    fun `拿到报告但一条待交都没有时显示 0`() {
        val summary = buildOverviewSummary(pendingWorks = emptyList(), exams = emptyList(), weekCourseCount = 0, now = now)
        assertEquals("0", summary.pendingCountText)
        assertTrue(summary.hasReport)
    }

    @Test
    fun `待交作业按传入顺序取前三条并带上最近一条`() {
        val a = work("作业 A", now + 2 * hour)
        val b = work("作业 B", now + 5 * hour)
        val c = work("作业 C", now + 9 * hour)
        val d = work("作业 D", now + 12 * hour)
        val e = work("作业 E", now + 15 * hour)
        val f = work("作业 F", now + 18 * hour)
        val summary = buildOverviewSummary(
            pendingWorks = listOf(a, b, c, d, e, f),
            exams = emptyList(),
            weekCourseCount = 0,
            now = now,
        )
        assertEquals(6, summary.pendingCount)
        assertEquals(a, summary.nearestWork)
        assertEquals(listOf(a, b, c), summary.upcomingWorks)
    }

    @Test
    fun `考完的考试不进近期考试`() {
        val past = exam("已考完", now - day)
        val soon = exam("数字电路", now + 9 * day)
        val summary = buildOverviewSummary(
            pendingWorks = emptyList(),
            exams = listOf(past, soon),
            weekCourseCount = 0,
            now = now,
        )
        assertEquals(soon, summary.nearestExam)
        assertEquals(listOf(soon), summary.upcomingExams)
        assertEquals(listOf(past, soon), summary.allExams)
    }

    @Test
    fun `没有时间字段的考试被丢掉`() {
        val noTime = ExamArrangement(courseName = "时间待定")
        val summary = buildOverviewSummary(
            pendingWorks = emptyList(),
            exams = listOf(noTime),
            weekCourseCount = 0,
            now = now,
        )
        assertNull(summary.nearestExam)
    }

    @Test
    fun `考试副标题在考场类型为空时只给课程名`() {
        val withType = exam("数字电路", now + day).copy(examType = "期末考试")
        val summary = buildOverviewSummary(
            pendingWorks = emptyList(),
            exams = listOf(withType),
            weekCourseCount = 0,
            now = now,
        )
        assertEquals("数字电路 · 期末考试", summary.examSubtitle)
    }

    @Test
    fun `倒计时分四档且不出现 0 分钟`() {
        assertEquals("正在进行", countdownText(0L))
        assertEquals("正在进行", countdownText(-5_000L))
        assertEquals("不到 1 分钟", countdownText(28_000L))
        assertEquals("42 分钟后", countdownText(42 * 60_000L))
        assertEquals("3 小时后", countdownText(3 * hour))
        assertEquals("2 天后", countdownText(2 * day))
    }

    @Test
    fun `截止文案在过期后不再显示负数`() {
        assertEquals("无截止时间", dueText(null, now))
        assertEquals("已截止", dueText(now - hour, now))
        assertEquals("剩 30 分钟", dueText(now + 30 * 60_000L, now))
        assertEquals("剩 6 小时", dueText(now + 6 * hour, now))
        assertEquals("剩 3 天", dueText(now + 3 * day, now))
    }

    @Test
    fun `考试剩余天数按天说`() {
        assertEquals("已开考", daysLeftText(now - hour, now))
        assertEquals("今天", daysLeftText(now + 5 * hour, now))
        assertEquals("9 天后", daysLeftText(now + 9 * day, now))
    }

    // ── 下一节课 ────────────────────────────────────────────────────────────

    private fun course(
        name: String,
        day: Int,
        begin: Int,
        end: Int,
        beginTime: String = "",
        endTime: String = "",
        room: String = "教三 305",
        weeks: Set<Int> = setOf(12),
    ) = com.bistu.allthebistu.data.Course(
        name = name,
        code = "",
        credit = "",
        teacher = "",
        room = room,
        campus = "",
        weeks = weeks,
        dayOfWeek = day,
        beginSection = begin,
        endSection = end,
        beginTime = beginTime,
        endTime = endTime,
        colorHex = "",
    )

    @Test
    fun `时间文本解析`() {
        assertEquals(590, parseHourMinute("09:50"))
        assertEquals(0, parseHourMinute("00:00"))
        assertNull(parseHourMinute(""))
        assertNull(parseHourMinute("9"))
        assertNull(parseHourMinute("25:00"))
        assertNull(parseHourMinute("aa:bb"))
    }

    @Test
    fun `正在上课时优先返回正在上的那节`() {
        val c = course("高等数学", day = 3, begin = 1, end = 2)
        val next = findNextClass(listOf(c), dayOfWeek = 3, weekNumber = 12, minuteOfDay = 8 * 60 + 20)
        assertEquals("高等数学", next?.courseName)
        assertTrue(next!!.isRunning)
        assertEquals(0L, next.startsInMillis)
    }

    @Test
    fun `下一节课给的是最近一节还没开始的`() {
        val c1 = course("高等数学", day = 3, begin = 1, end = 2)
        val c3 = course("大学英语", day = 3, begin = 3, end = 4, room = "WLC-204")
        // 09:40：第 1-2 节 08:00-09:35 已结束，第 3 节 09:50 还有 10 分钟
        val next = findNextClass(listOf(c1, c3), dayOfWeek = 3, weekNumber = 12, minuteOfDay = 9 * 60 + 40)
        assertEquals("大学英语", next?.courseName)
        assertEquals("WLC-204", next?.room)
        assertEquals("09:50", next?.startTime)
        assertEquals(10L * 60_000L, next?.startsInMillis)
        assertFalse(next!!.isRunning)
    }

    @Test
    fun `今天的课上完了返回 null`() {
        val c = course("高等数学", day = 3, begin = 1, end = 2)
        assertNull(findNextClass(listOf(c), dayOfWeek = 3, weekNumber = 12, minuteOfDay = 20 * 60))
    }

    @Test
    fun `别的星期、别的周次、未排课的都不算`() {
        val otherDay = course("周二课", day = 2, begin = 6, end = 7)
        val otherWeek = course("上周课", day = 3, begin = 6, end = 7, weeks = setOf(11))
        val notArranged = course("未排课", day = 0, begin = 0, end = 0)
        assertNull(
            findNextClass(
                listOf(otherDay, otherWeek, notArranged),
                dayOfWeek = 3,
                weekNumber = 12,
                minuteOfDay = 8 * 60,
            )
        )
    }

    @Test
    fun `课程自带时间优先于节次表`() {
        val c = course("临时调整", day = 3, begin = 3, end = 4, beginTime = "10:10", endTime = "11:00")
        val next = findNextClass(listOf(c), dayOfWeek = 3, weekNumber = 12, minuteOfDay = 9 * 60)
        assertEquals("10:10", next?.startTime)
        assertEquals(70L * 60_000L, next?.startsInMillis)
    }
}

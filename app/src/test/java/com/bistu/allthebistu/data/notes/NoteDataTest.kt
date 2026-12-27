package com.bistu.allthebistu.data.notes

import com.bistu.allthebistu.ui.navigation.MainTab
import com.bistu.allthebistu.ui.navigation.sideNavRailTabs
import com.bistu.allthebistu.ui.theme.UiStyle
import com.bistu.allthebistu.ui.wide.wideTokens
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class NoteDataTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun mainTab_bottomBarStillHasFourTabsAndRailHasSeven() {
        val bottomTabs = MainTab.entries.filter { it.showInBottomBar }
        assertEquals(
            listOf(MainTab.SCHEDULE, MainTab.STUDY, MainTab.LIFE, MainTab.PROFILE),
            bottomTabs
        )
        assertEquals(
            listOf(
                MainTab.SCHEDULE,
                MainTab.STUDY,
                MainTab.TEXTBOOK,
                MainTab.LIFE,
                MainTab.NOTES,
                MainTab.AI_CHAT,
                MainTab.PROFILE
            ),
            MainTab.entries
        )
    }

    @Test
    fun sideNavRail_showsAllSevenTabsIncludingNotesAndAiChat() {
        val tabs = sideNavRailTabs()
        assertEquals(7, tabs.size)
        assertEquals(MainTab.entries, tabs)
        assertTrue(MainTab.NOTES in tabs)
        assertTrue(MainTab.AI_CHAT in tabs)
    }

    @Test
    fun hitTestStroke_detectsSegmentHitAndMiss() {
        val stroke = NoteStroke(
            id = "s1",
            colorArgb = 0xFF1E293B,
            widthNorm = NoteDefaults.STROKE_WIDTH_THIN,
            points = listOf(NotePoint(0.1f, 0.2f), NotePoint(0.5f, 0.2f))
        )
        assertTrue(NoteGeometry.hitTestStroke(stroke, 0.3f, 0.21f))
        assertFalse(NoteGeometry.hitTestStroke(stroke, 0.3f, 0.35f))
    }

    @Test
    fun pageUndoRedoStack_worksAndClearsRedoOnNewAction() {
        val stack = PageUndoRedoStack()
        val s1 = NoteStroke("1", 0xFF000000, 0.003f, listOf(NotePoint(0.1f, 0.1f)))
        val s2 = NoteStroke("2", 0xFF000000, 0.003f, listOf(NotePoint(0.2f, 0.2f)))

        assertFalse(stack.canUndo)
        assertFalse(stack.canRedo)

        stack.recordBeforeChange(emptyList())
        val afterFirst = listOf(s1)
        assertTrue(stack.canUndo)

        val undone = stack.undo(afterFirst)
        assertEquals(emptyList<NoteStroke>(), undone)
        assertTrue(stack.canRedo)

        val redone = stack.redo(emptyList())
        assertEquals(afterFirst, redone)
        assertFalse(stack.canRedo)

        // 撤销后新写入应清空 redo 栈
        stack.undo(afterFirst)
        assertTrue(stack.canRedo)
        stack.recordBeforeChange(emptyList())
        assertFalse(stack.canRedo)
        assertEquals(listOf(s2).size, 1)
    }

    @Test
    fun computeLassoBoundingBox_andScaledDimensions() {
        assertNull(NoteGeometry.computeLassoBoundingBox(listOf(NotePoint(0.5f, 0.5f), NotePoint(0.505f, 0.505f))))

        val box = NoteGeometry.computeLassoBoundingBox(
            listOf(NotePoint(0.2f, 0.3f), NotePoint(0.6f, 0.3f), NotePoint(0.6f, 0.8f), NotePoint(0.2f, 0.8f)),
            paddingNorm = 0.01f
        )
        assertNotNull(box)
        assertEquals(0.19f, box!!.left, 0.001f)
        assertEquals(0.29f, box.top, 0.001f)
        assertEquals(0.61f, box.right, 0.001f)
        assertEquals(0.81f, box.bottom, 0.001f)

        assertEquals(1024 to 512, NoteGeometry.scaledDimensions(2048, 1024, 1024))
        assertEquals(800 to 600, NoteGeometry.scaledDimensions(800, 600, 1024))
    }

    @Test
    fun inkPointerGate_defaultStylusOnlyAndFingerDrawMultiTouchCancel() {
        // 默认关闭手指书写：只有手写笔允许，手指单指/双指均拒绝
        assertTrue(NoteGeometry.shouldAcceptInkPointer(isStylus = true, fingerDrawEnabled = false, activePointerCount = 1))
        assertFalse(NoteGeometry.shouldAcceptInkPointer(isStylus = false, fingerDrawEnabled = false, activePointerCount = 1))
        assertFalse(NoteGeometry.shouldAcceptInkPointer(isStylus = false, fingerDrawEnabled = false, activePointerCount = 2))

        // 开启手指书写：单指允许，双指拒绝（交回滚动）
        assertTrue(NoteGeometry.shouldAcceptInkPointer(isStylus = false, fingerDrawEnabled = true, activePointerCount = 1))
        assertFalse(NoteGeometry.shouldAcceptInkPointer(isStylus = false, fingerDrawEnabled = true, activePointerCount = 2))
        // 手写笔在任何模式下都允许
        assertTrue(NoteGeometry.shouldAcceptInkPointer(isStylus = true, fingerDrawEnabled = true, activePointerCount = 1))
    }

    @Test
    fun pressureAdjustedWidth_handlesInvalidAndNormalPressure() {
        val base = NoteDefaults.STROKE_WIDTH_THIN
        assertEquals(base, NoteGeometry.pressureAdjustedWidth(base, 0f), 0.00001f)
        assertEquals(base, NoteGeometry.pressureAdjustedWidth(base, Float.NaN), 0.00001f)
        val light = NoteGeometry.pressureAdjustedWidth(base, 0.2f)
        val heavy = NoteGeometry.pressureAdjustedWidth(base, 1.0f)
        assertTrue(light < heavy)
        assertTrue(light >= base * 0.75f - 0.0001f)
        assertTrue(heavy <= base * 1.50f + 0.0001f)
    }

    @Test
    fun wideTokens_alwaysUsesUnifiedFrostedGlassStyle() {
        val iosLight = wideTokens(UiStyle.IOS, isDark = false)
        val minimalLight = wideTokens(UiStyle.MINIMAL, isDark = false)
        val origDark = wideTokens(UiStyle.ORIGINAL, isDark = true)
        val iosDark = wideTokens(UiStyle.IOS, isDark = true)

        assertEquals(iosLight, minimalLight)
        assertEquals(iosDark, origDark)
        assertEquals(UiStyle.IOS, minimalLight.style)
        assertEquals(UiStyle.IOS, origDark.style)
    }

    @Test
    fun displayStrokeColor_adaptsNeutralInkToCanvasThemeAndPreservesColors() {
        // 深色画布下：纯黑及旧默认 Slate-800 (#1E293B) 均自动提亮为纯白，防止深色画布隐身
        assertEquals(NoteDefaults.INK_WHITE, NoteGeometry.displayStrokeColorArgb(NoteDefaults.INK_BLACK, isDarkCanvas = true))
        assertEquals(NoteDefaults.INK_WHITE, NoteGeometry.displayStrokeColorArgb(0xFF1E293B, isDarkCanvas = true))
        // 浅色画布下：纯白墨迹自动反转为深墨黑
        assertEquals(NoteDefaults.INK_BLACK, NoteGeometry.displayStrokeColorArgb(NoteDefaults.INK_WHITE, isDarkCanvas = false))
        // 彩色墨迹在浅/深色下保持原色
        assertEquals(0xFF3A82F6, NoteGeometry.displayStrokeColorArgb(0xFF3A82F6, isDarkCanvas = true))
        assertEquals(0xFFE5534B, NoteGeometry.displayStrokeColorArgb(0xFFE5534B, isDarkCanvas = false))
        // 主题默认墨色取对比色
        assertEquals(NoteDefaults.INK_WHITE, NoteDefaults.defaultPenColor(isDark = true))
        assertEquals(NoteDefaults.INK_BLACK, NoteDefaults.defaultPenColor(isDark = false))
    }

    @Test
    fun noteStore_createSaveLoadAndDeleteRoundTrip() = runBlocking {
        val store = NoteStore(tempFolder.newFolder("notes"))
        val created = store.create("高数课堂笔记", 0xFF3B82F6, now = 1000L)
        val stroke = NoteStroke(
            id = "st1",
            colorArgb = 0xFFDC2626,
            widthNorm = NoteDefaults.STROKE_WIDTH_THICK,
            points = listOf(NotePoint(0.1f, 0.2f), NotePoint(0.4f, 0.6f))
        )
        val updated = created.copy(
            updatedAt = 2000L,
            pages = listOf(created.pages.first().copy(strokes = listOf(stroke)), NotePage("p2"))
        )
        store.save(updated)

        val summaries = store.listSummaries()
        assertEquals(1, summaries.size)
        assertEquals("高数课堂笔记", summaries.first().title)
        assertEquals(2, summaries.first().pageCount)
        assertEquals(1, summaries.first().firstPageStrokes.size)
        assertEquals("st1", summaries.first().firstPageStrokes.first().id)

        val loaded = store.load(created.id)
        assertNotNull(loaded)
        assertEquals(2, loaded!!.pages.size)
        assertEquals(1, loaded.pages.first().strokes.size)
        assertEquals(0xFFDC2626, loaded.pages.first().strokes.first().colorArgb)

        assertTrue(store.delete(created.id))
        assertNull(store.load(created.id))
        assertTrue(store.listSummaries().isEmpty())
    }

    @Test
    fun bottomAutoAppendTracker_triggersOncePerGestureOnlyAtLastPageBottom() {
        val tracker = NoteBottomAutoAppendTracker(thresholdPx = 80f, cooldownMs = 500L)

        // 中间页（不在最后一页底部）永不触发
        assertFalse(tracker.onOverscroll(120f, isAtLastPageBottom = false, nowMs = 1000L))

        // 最后一页底部累计不足阈值时不触发
        assertFalse(tracker.onOverscroll(40f, isAtLastPageBottom = true, nowMs = 1050L))
        // 达到阈值触发一次
        assertTrue(tracker.onOverscroll(45f, isAtLastPageBottom = true, nowMs = 1100L))
        // 同一手势内即使继续上拉也不重复追加
        assertFalse(tracker.onOverscroll(120f, isAtLastPageBottom = true, nowMs = 1200L))

        // 手势结束但仍在冷却期内，不触发
        tracker.onGestureEnd()
        assertFalse(tracker.onOverscroll(100f, isAtLastPageBottom = true, nowMs = 1400L))

        // 冷却期过后的下一次手势正常触发
        assertTrue(tracker.onOverscroll(90f, isAtLastPageBottom = true, nowMs = 1700L))
    }

    @Test
    fun thumbnailHelpers_detectInkDecimatePointsAndClampCoordinates() {
        assertFalse(NoteGeometry.hasPreviewInk(emptyList()))
        assertFalse(NoteGeometry.hasPreviewInk(listOf(NoteStroke("empty", 0xFF000000, 0.003f, emptyList()))))
        val densePoints = (0..200).map { i -> NotePoint(i / 200f, (i % 50) / 50f) }
        val stroke = NoteStroke("dense", 0xFF000000, 0.003f, densePoints)
        assertTrue(NoteGeometry.hasPreviewInk(listOf(stroke)))

        // 抽稀保留首尾点且不超过上限
        val sampled = NoteGeometry.thumbnailStrokePoints(densePoints, maxPointsPerStroke = 32)
        assertEquals(32, sampled.size)
        assertEquals(densePoints.first(), sampled.first())
        assertEquals(densePoints.last(), sampled.last())

        // 点数不足上限时原样返回
        val shortPts = listOf(NotePoint(0.1f, 0.2f), NotePoint(0.8f, 0.9f))
        assertEquals(shortPts, NoteGeometry.thumbnailStrokePoints(shortPts, maxPointsPerStroke = 32))

        // 归一化点映射到像素矩形并安全裁剪越界值
        val (x1, y1) = NoteGeometry.mapNormalizedPointToRect(NotePoint(0.5f, 0.25f), 200f, 100f, padPx = 10f)
        assertEquals(100f, x1, 0.01f)
        assertEquals(30f, y1, 0.01f)
        val (xClamp, yClamp) = NoteGeometry.mapNormalizedPointToRect(NotePoint(-0.5f, 1.8f), 200f, 100f, padPx = 10f)
        assertEquals(10f, xClamp, 0.01f)
        assertEquals(90f, yClamp, 0.01f)
    }
}

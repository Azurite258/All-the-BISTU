package com.bistu.allthebistu.ui.adaptive

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 断点的边界值。
 *
 * 这类「按窗口宽度切布局」的代码最容易犯的错是边界写成 `<=` 还是 `<` 不一致，
 * 结果是 600dp 整时手机方案和平板方案都不生效（或者同时生效）。
 * 所以这里把三档的两个边界（600、840）上下各测一格。
 */
class WindowSizeTest {

    @Test
    fun `手机宽度落在 Compact`() {
        assertEquals(WindowWidthClass.Compact, windowWidthClassOf(360.dp))
        assertEquals(WindowWidthClass.Compact, windowWidthClassOf(411.dp))
        assertEquals(WindowWidthClass.Compact, windowWidthClassOf(599.dp))
    }

    @Test
    fun `600dp 起是 Medium`() {
        assertEquals(WindowWidthClass.Medium, windowWidthClassOf(600.dp))
        assertEquals(WindowWidthClass.Medium, windowWidthClassOf(800.dp))
        assertEquals(WindowWidthClass.Medium, windowWidthClassOf(839.dp))
    }

    @Test
    fun `840dp 起是 Expanded`() {
        assertEquals(WindowWidthClass.Expanded, windowWidthClassOf(840.dp))
        // 1920x1080 @ 240dpi、2160x1440 @ 320dpi 都是这一档
        assertEquals(WindowWidthClass.Expanded, windowWidthClassOf(1080.dp))
        assertEquals(WindowWidthClass.Expanded, windowWidthClassOf(1280.dp))
    }

    @Test
    fun `只有手机档保留底部悬浮栏`() {
        assertFalse(WindowWidthClass.Compact.usesNavRail)
        assertTrue(WindowWidthClass.Medium.usesNavRail)
        assertTrue(WindowWidthClass.Expanded.usesNavRail)
    }

    @Test
    fun `只有 Expanded 算宽屏`() {
        assertFalse(WindowWidthClass.Compact.isExpanded)
        assertFalse(WindowWidthClass.Medium.isExpanded)
        assertTrue(WindowWidthClass.Expanded.isExpanded)
    }

    @Test
    fun `宽度为 0 时不会崩也不会误判成平板`() {
        assertEquals(WindowWidthClass.Compact, windowWidthClassOf(0.dp))
    }

    @Test
    fun `抽屉宽度上限高于任何手机宽度`() {
        // 手机上抽屉必须仍然铺满整屏。只要上限比最宽的手机（411dp）大，
        // widthIn 在手机档就不会截断，手机端零变化。改小了这个测试会先红。
        assertTrue(SheetMaxWidth > 411.dp)
        assertEquals(640.dp, SheetMaxWidth)
    }

    @Test
    fun `内容区限宽只在宽屏生效`() {
        // 840dp 必须大于任何手机和小平板竖屏宽度（411 / 600），否则手机被截断；
        // 同时又不能大于 Expanded 下界太多，不然横屏两侧留白过宽
        assertTrue(ContentMaxWidth > 600.dp)
        assertEquals(840.dp, ContentMaxWidth)
        assertEquals(ExpandedWidth, ContentMaxWidth)
    }
}

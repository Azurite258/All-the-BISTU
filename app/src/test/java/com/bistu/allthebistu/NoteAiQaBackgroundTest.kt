package com.bistu.allthebistu

import androidx.compose.ui.graphics.toArgb
import com.bistu.allthebistu.data.notes.NotePaperTint
import com.bistu.allthebistu.ui.theme.UiStyle
import com.bistu.allthebistu.ui.wide.NOTE_AI_GLASS_LIGHT_ARGB
import com.bistu.allthebistu.ui.wide.WIDE_AI_CHAT_LIGHT_BG_ARGB
import com.bistu.allthebistu.ui.wide.wideTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteAiQaBackgroundTest {

    private fun argbOf(color: androidx.compose.ui.graphics.Color): Long =
        color.toArgb().toLong() and 0xFFFFFFFFL

    private fun argb(value: Long): IntArray = intArrayOf(
        ((value ushr 24) and 0xFF).toInt(),
        ((value ushr 16) and 0xFF).toInt(),
        ((value ushr 8) and 0xFF).toInt(),
        (value and 0xFF).toInt()
    )

    private fun alpha(argb: Long): Int = ((argb ushr 24) and 0xFF).toInt()
    private fun red(argb: Long): Int = ((argb ushr 16) and 0xFF).toInt()
    private fun green(argb: Long): Int = ((argb ushr 8) and 0xFF).toInt()
    private fun blue(argb: Long): Int = (argb and 0xFF).toInt()

    @Test
    fun existingAppleGlassTokensAreLightTranslucentAndGradient() {
        val light = wideTokens(UiStyle.IOS, isDark = false)
        val top = argbOf(light.glassElevatedTop)
        val bottom = argbOf(light.glassElevatedBottom)
        assertNotEquals("浅色玻璃上下必须有渐变差异", top, bottom)
        listOf(top, bottom).forEach { argb ->
            assertTrue("浅玻璃必须保留透明/半透感", alpha(argb) in 0xE0..0xFF)
            assertTrue("浅玻璃应接近白色：r=${red(argb)} g=${green(argb)} b=${blue(argb)}",
                red(argb) >= 240 && green(argb) >= 240 && blue(argb) >= 240)
        }
        val dark = wideTokens(UiStyle.IOS, isDark = true)
        val darkTop = argbOf(dark.glassElevatedTop)
        assertTrue("深色玻璃更暗但保留轻透渐变",
            red(darkTop) < 0x40 && alpha(darkTop) < 0xFF)
        assertFalse(dark.glassElevatedTop == dark.glassElevatedBottom)
    }

    @Test
    fun defaultPaperIsPureWhiteInLightAndPureBlackInDark() {
        assertEquals(0xFFFFFFFFL, NotePaperTint.paperArgb(NotePaperTint.AUTO, isDark = false))
        assertEquals(0xFF000000L, NotePaperTint.paperArgb(NotePaperTint.AUTO, isDark = true))
    }

    @Test
    fun standaloneAiChatLightBackgroundIsMuchLighterAndSubtle() {
        val stops = WIDE_AI_CHAT_LIGHT_BG_ARGB
        assertTrue(stops.size >= 3)
        assertTrue(stops.toSet().size == stops.size)
        stops.forEach { stop ->
            val (a, r, g, b) = argb(stop)
            assertEquals(255, a)
            assertTrue("独立 AI 页背景应很浅：$r,$g,$b", r >= 244 && g >= 244 && b >= 244)
            // 与旧粉彩相比亮度更接近白色，同时保留可感知的冷色调
            assertTrue("应有轻微冷色倾向", maxOf(r, g, b) - minOf(r, g, b) >= 2)
        }
    }

    @Test
    fun noteAiGlassHasVisiblePastelTintAndLightBase() {
        val stops = NOTE_AI_GLASS_LIGHT_ARGB
        assertTrue(stops.size >= 3)
        assertTrue(stops.toSet().size == stops.size)
        stops.forEach { stop ->
            val (a, r, g, b) = argb(stop)
            assertEquals(255, a)
            assertTrue("玻璃背景仍要很浅保证文字清晰：$r,$g,$b", r >= 236 && g >= 238 && b >= 244)
            assertTrue("应带一点淡彩色而不是纯白", maxOf(r, g, b) - minOf(r, g, b) >= 6)
        }
    }
}

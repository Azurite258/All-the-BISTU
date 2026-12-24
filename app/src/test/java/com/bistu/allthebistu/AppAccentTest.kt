package com.bistu.allthebistu

import com.bistu.allthebistu.data.prefs.AccentColor
import com.bistu.allthebistu.ui.theme.AppAccent
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppAccentTest {

    @Test
    fun `五个强调色使用指定色值`() {
        val expected = listOf(
            0xFFE8A2B8, 0xFFB5A2DC, 0xFF8CBEDC, 0xFF91C7B1, 0xFFE6C28B
        )
        assertEquals(AccentColor.COUNT, expected.size)
        expected.forEachIndexed { index, argb ->
            assertEquals(Color(argb.toInt()), AppAccent.baseColor(index))
            assertEquals(Color(argb.toInt()), AppAccent.colors(index, isDark = false).fill)
            assertEquals(Color(argb.toInt()), AppAccent.colors(index, isDark = true).fill)
        }
    }

    @Test
    fun `强调色索引会收敛到有效范围且默认粉色`() {
        assertEquals(0, AccentColor.DEFAULT)
        assertEquals(0, AccentColor.sanitize(-3))
        assertEquals(4, AccentColor.sanitize(99))
        assertEquals(AppAccent.baseColor(0), AppAccent.baseColor(-1))
        assertEquals(AppAccent.baseColor(4), AppAccent.baseColor(99))
    }

    @Test
    fun `可读强调色随明暗切换且填充色使用深墨字`() {
        for (i in 0 until AccentColor.COUNT) {
            val light = AppAccent.colors(i, isDark = false)
            val dark = AppAccent.colors(i, isDark = true)
            assertTrue(light.strong != dark.strong)
            assertEquals(Color(0xFF1E1820), light.onFill)
            assertEquals(Color(0xFF1E1820), dark.onFill)
        }
    }
}

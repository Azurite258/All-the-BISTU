package com.bistu.allthebistu

import com.bistu.allthebistu.data.notes.NotePaperStyle
import com.bistu.allthebistu.data.notes.NotePaperTint
import com.bistu.allthebistu.data.notes.NotePage
import com.bistu.allthebistu.data.notes.NoteStore
import com.bistu.allthebistu.data.notes.Notebook
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class NotePaperTest {

    @Test
    fun `纸张样式与颜色规范化处理未知值`() {
        assertEquals(NotePaperStyle.LINED, NotePaperStyle.normalize("  LINED "))
        assertEquals(NotePaperStyle.DOTTED, NotePaperStyle.normalize("dotted"))
        assertEquals(NotePaperStyle.GRID, NotePaperStyle.normalize("grid"))
        assertEquals(NotePaperStyle.CUSTOM, NotePaperStyle.normalize("custom"))
        assertEquals(NotePaperStyle.BLANK, NotePaperStyle.normalize("unknown"))
        assertEquals(NotePaperStyle.BLANK, NotePaperStyle.normalize(null))
        assertEquals("横线", NotePaperStyle.label(NotePaperStyle.LINED))
        assertEquals("空白", NotePaperStyle.label("??"))

        assertEquals(NotePaperTint.WARM, NotePaperTint.normalize("WARM"))
        assertEquals(NotePaperTint.GRAPHITE, NotePaperTint.normalize("graphite"))
        assertEquals(NotePaperTint.AUTO, NotePaperTint.normalize(null))
        assertEquals("自动", NotePaperTint.label("bad"))
        assertEquals(7, NotePaperTint.PRESETS.size)
    }

    @Test
    fun `纸张底色与底纹色在浅深色主题下都有区分`() {
        for (tint in NotePaperTint.PRESETS) {
            val lightPaper = NotePaperTint.paperArgb(tint, isDark = false)
            val darkPaper = NotePaperTint.paperArgb(tint, isDark = true)
            assertNotEquals("浅深色纸张底色应不同: $tint", lightPaper, darkPaper)
            assertNotEquals(
                "底纹色不能和纸张底色完全相同: $tint",
                lightPaper,
                NotePaperTint.lineArgb(tint, isDark = false)
            )
            assertNotEquals(
                "深色底纹色不能和纸张底色完全相同: $tint",
                darkPaper,
                NotePaperTint.lineArgb(tint, isDark = true)
            )
            // 浅色纸张应偏亮、深色纸张应偏暗
            assertTrue((lightPaper ushr 16 and 0xFF) > 0xE0)
            assertTrue((darkPaper ushr 16 and 0xFF) < 0x50)
        }
    }

    @Test
    fun `旧版笔记本JSON缺少纸张字段时回落默认值`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val oldJson = """
            {
              "id":"book001",
              "title":"旧笔记",
              "coverColorArgb":-1,
              "createdAt":1,
              "updatedAt":2,
              "pages":[{"id":"p1","strokes":[]}]
            }
        """.trimIndent()
        val decoded = json.decodeFromString<Notebook>(oldJson)
        assertEquals(NotePaperStyle.BLANK, decoded.paperStyle)
        assertEquals(NotePaperTint.AUTO, decoded.paperTint)
        assertNull(decoded.paperCustomFile)

        val custom = Notebook(
            id = "book002",
            title = "纸张",
            coverColorArgb = 0xFF3A3A3C,
            createdAt = 1,
            updatedAt = 2,
            pages = listOf(NotePage(id = "p2")),
            paperStyle = NotePaperStyle.CUSTOM,
            paperTint = NotePaperTint.SKY,
            paperCustomFile = "paper_abc.paper"
        )
        val roundTrip = json.decodeFromString<Notebook>(json.encodeToString(custom))
        assertEquals(custom, roundTrip)
    }

    @Test
    fun `NoteStore持久化纸张样式并安全化自定义文件名`() = runBlocking {
        val dir = Files.createTempDirectory("note-paper-test").toFile()
        try {
            val store = NoteStore(dir)
            val book = store.create("纸张测试")
            assertEquals(NotePaperStyle.BLANK, book.paperStyle)
            assertEquals(NotePaperTint.AUTO, book.paperTint)
            assertNull(book.paperCustomFile)

            val updated = book.copy(
                paperStyle = NotePaperStyle.GRID,
                paperTint = NotePaperTint.MINT,
                paperCustomFile = "paper_test.paper"
            )
            store.save(updated)
            val loaded = store.load(book.id)
            assertEquals(updated, loaded)

            val safe = store.paperFile("../../evil.png")
            assertEquals(dir.canonicalFile, safe.parentFile.canonicalFile)
            assertTrue(safe.name.none { it == '/' || it == '\\' })
            assertTrue(safe.name.startsWith("..") && safe.name.endsWith("evil.png"))
        } finally {
            dir.deleteRecursively()
        }
    }
}

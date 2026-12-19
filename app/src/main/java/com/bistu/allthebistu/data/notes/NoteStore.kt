package com.bistu.allthebistu.data.notes

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/**
 * 笔记本本地 JSON 存储。
 *
 * 每个笔记本独立存于 `<rootDir>/<id>.json`，避免一本大笔记拖慢其他笔记的保存；
 * 写入采用「临时文件 → 覆盖替换」保证断电或进程被杀时不产生半截 JSON。
 */
class NoteStore(private val rootDir: File) {

    private val mutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun listSummaries(): List<NotebookSummary> = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!rootDir.exists()) return@withLock emptyList()
            rootDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                .orEmpty()
                .mapNotNull { file ->
                    runCatching {
                        val book = json.decodeFromString<Notebook>(file.readText(Charsets.UTF_8))
                        NotebookSummary(
                            id = book.id,
                            title = book.title,
                            coverColorArgb = book.coverColorArgb,
                            pageCount = book.pages.size.coerceAtLeast(1),
                            updatedAt = book.updatedAt,
                            firstPageStrokes = book.pages.firstOrNull()?.strokes.orEmpty()
                        )
                    }.getOrNull()
                }
                .sortedByDescending { it.updatedAt }
        }
    }

    suspend fun load(id: String): Notebook? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val file = fileOf(id)
            if (!file.exists()) return@withLock null
            runCatching {
                val parsed = json.decodeFromString<Notebook>(file.readText(Charsets.UTF_8))
                if (parsed.pages.isEmpty()) {
                    parsed.copy(pages = listOf(NotePage(id = newId())))
                } else {
                    parsed
                }
            }.getOrNull()
        }
    }

    suspend fun create(
        title: String,
        coverColorArgb: Long = NoteDefaults.COVER_COLORS.first(),
        now: Long = System.currentTimeMillis()
    ): Notebook {
        val cleanTitle = title.trim().ifEmpty { "未命名笔记" }
        val notebook = Notebook(
            id = newId(),
            title = cleanTitle,
            coverColorArgb = coverColorArgb,
            createdAt = now,
            updatedAt = now,
            pages = listOf(NotePage(id = newId()))
        )
        save(notebook)
        return notebook
    }

    suspend fun save(notebook: Notebook) = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!rootDir.exists()) rootDir.mkdirs()
            val target = fileOf(notebook.id)
            val tmp = File(rootDir, "${safeFileName(notebook.id)}.json.tmp")
            val text = json.encodeToString(notebook)
            tmp.writeText(text, Charsets.UTF_8)
            if (target.exists() && !tmp.renameTo(target)) {
                target.writeText(text, Charsets.UTF_8)
                tmp.delete()
            } else if (!target.exists()) {
                if (!tmp.renameTo(target)) {
                    target.writeText(text, Charsets.UTF_8)
                    tmp.delete()
                }
            }
        }
    }

    suspend fun delete(id: String): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val file = fileOf(id)
            if (file.exists()) file.delete() else false
        }
    }

    private fun fileOf(id: String): File = File(rootDir, "${safeFileName(id)}.json")

    private fun safeFileName(id: String): String =
        id.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    companion object {
        fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(16)
    }
}

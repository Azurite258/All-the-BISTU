package com.bistu.allthebistu.data.notes

import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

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

    /**
     * 从网络图片链接导入自定义纸张底纹。
     *
     * 仅接受 HTTPS，限制 10 MB 并校验图片可解码，成功后保存到笔记目录，返回本地文件名供
     * [Notebook.paperCustomFile] 持久化引用。
     */
    suspend fun importPaperFromUrl(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = rawUrl.trim()
            require(url.startsWith("https://", ignoreCase = true)) { "请输入 https:// 开头的图片链接" }
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 AllTheBISTU")
                .build()
            paperHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("下载失败（HTTP ${response.code}）")
                val body = response.body ?: error("网络响应为空")
                if (body.contentLength() > MAX_PAPER_BYTES) error("图片过大（上限 10 MB）")
                val bytes = body.byteStream().use { input ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_PAPER_BYTES) error("图片过大（上限 10 MB）")
                        out.write(buffer, 0, read)
                    }
                    out.toByteArray()
                }
                if (bytes.isEmpty()) error("图片内容为空")
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    error("链接内容不是可识别的图片")
                }
                if (!rootDir.exists()) rootDir.mkdirs()
                val fileName = "paper_${newId()}.paper"
                File(rootDir, fileName).writeBytes(bytes)
                fileName
            }
        }
    }

    /** 自定义纸张底纹图片的本地文件（文件名由 [importPaperFromUrl] 生成并做安全化）。 */
    fun paperFile(name: String): File = File(rootDir, safePaperName(name))

    private fun fileOf(id: String): File = File(rootDir, "${safeFileName(id)}.json")

    private fun safeFileName(id: String): String =
        id.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    private fun safePaperName(name: String): String =
        name.replace(Regex("[^a-zA-Z0-9_.-]"), "_")

    private val paperHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    companion object {
        private const val MAX_PAPER_BYTES = 10 * 1024 * 1024

        fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(16)
    }
}

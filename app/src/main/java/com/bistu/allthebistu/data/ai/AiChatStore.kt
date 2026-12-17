package com.bistu.allthebistu.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/**
 * AI 对话单条消息，用于独立「AI 提问」页和笔记 AI 浮窗/停靠面板。
 *
 * @property role `"user"` 或 `"assistant"`
 * @property content 文本内容
 * @property error 非 null 时表示该条/该轮请求失败，UI 红色如实展示真实原因
 * @property imageBase64 兼容旧版单图 PNG 纯 Base64（不含 data URI 前缀）
 * @property imagePaths 新版多图本地持久化路径列表（重启后加载缩略图，发送时再读盘编码）
 */
@Serializable
data class AiChatMessage(
    val id: String = newMessageId(),
    val role: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val error: String? = null,
    val imageBase64: String? = null,
    val imagePaths: List<String> = emptyList(),
    /** 思考模型返回的推理过程（reasoning_content），老数据没有该字段时为 null */
    val reasoning: String? = null
) {
    val isUser: Boolean get() = role == ROLE_USER
    val hasImage: Boolean get() = imagePaths.isNotEmpty() || !imageBase64.isNullOrBlank()
    val imageCount: Int get() = imagePaths.size + (if (!imageBase64.isNullOrBlank()) 1 else 0)

    /** 剥离所有图片引用（用于无视觉模型时回退到纯文本追问） */
    fun withoutImages(): AiChatMessage = copy(imageBase64 = null, imagePaths = emptyList())

    companion object {
        const val ROLE_USER = "user"
        const val ROLE_ASSISTANT = "assistant"

        fun newMessageId(): String = UUID.randomUUID().toString().replace("-", "").take(16)
    }
}

/**
 * 多轮上下文裁剪纯函数：
 * 1. 过滤掉失败占位消息（`error != null`）和空消息；
 * 2. 限制最近消息条数与总文本字符数，防止上下文爆 token；
 * 3. 多模态图片总数最多保留最近 [maxImages] 张（兼容 `imagePaths` 与旧 `imageBase64`），
 *    超出的较早图片被剥离而保留其文本内容。
 */
object AiChatHistoryTrimmer {

    fun trim(
        messages: List<AiChatMessage>,
        maxMessages: Int = 20,
        maxTotalChars: Int = 24_000,
        maxImages: Int = 4
    ): List<AiChatMessage> {
        val valid = messages.filter {
            it.error == null && (it.content.isNotBlank() || it.hasImage)
        }
        if (valid.isEmpty()) return emptyList()

        val selected = ArrayList<AiChatMessage>(minOf(valid.size, maxMessages))
        var chars = 0
        var imagesKept = 0

        for (i in valid.lastIndex downTo 0) {
            if (selected.size >= maxMessages) break
            val msg = valid[i]
            val msgChars = msg.content.length
            if (selected.isNotEmpty() && chars + msgChars > maxTotalChars) break
            chars += msgChars

            val normalized = if (msg.hasImage) {
                val budget = (maxImages - imagesKept).coerceAtLeast(0)
                if (budget == 0) {
                    msg.withoutImages()
                } else {
                    val keptPaths = msg.imagePaths.takeLast(budget)
                    val remainingBudget = budget - keptPaths.size
                    val keptBase64 = if (remainingBudget > 0 && !msg.imageBase64.isNullOrBlank()) {
                        msg.imageBase64
                    } else {
                        null
                    }
                    imagesKept += keptPaths.size + (if (keptBase64 != null) 1 else 0)
                    msg.copy(imagePaths = keptPaths, imageBase64 = keptBase64)
                }
            } else {
                msg
            }
            selected.add(normalized)
        }
        selected.reverse()
        return selected
    }
}

/**
 * 对话历史本地 JSON 文件存储。
 *
 * 独立「AI 提问」页与笔记浮窗/停靠面板各自传不同的 [file]，会话天然隔离。
 */
class AiChatStore(private val file: File) {

    private val mutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun load(): List<AiChatMessage> = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!file.exists()) return@withLock emptyList()
            runCatching {
                json.decodeFromString<List<AiChatMessage>>(file.readText(Charsets.UTF_8))
            }.getOrDefault(emptyList())
        }
    }

    suspend fun save(messages: List<AiChatMessage>) = withContext(Dispatchers.IO + NonCancellable) {
        mutex.withLock {
            file.parentFile?.let { if (!it.exists()) it.mkdirs() }
            val tmp = File(file.parentFile, "${file.name}.tmp")
            val text = json.encodeToString(messages)
            tmp.writeText(text, Charsets.UTF_8)
            if (file.exists() && !tmp.renameTo(file)) {
                file.writeText(text, Charsets.UTF_8)
                tmp.delete()
            } else if (!file.exists()) {
                if (!tmp.renameTo(file)) {
                    file.writeText(text, Charsets.UTF_8)
                    tmp.delete()
                }
            }
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO + NonCancellable) {
        mutex.withLock {
            if (file.exists()) file.delete()
        }
    }
}

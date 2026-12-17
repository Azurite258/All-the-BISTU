package com.bistu.allthebistu.data.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** AI 提问页的一次会话（不同对话页） */
data class AiConversation(
    val id: String,
    val title: String,
    val updatedAt: Long
)

/**
 * 多会话索引的纯函数逻辑，方便 JVM 单测直接验证。
 */
internal object AiConversationIndex {
    const val DEFAULT_TITLE = "新对话"
    const val IMAGE_TITLE = "图片对话"
    const val LEGACY_TITLE = "历史对话"

    fun parse(raw: String?): List<AiConversation> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = ArrayList<AiConversation>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isBlank()) continue
            out.add(
                AiConversation(
                    id = id,
                    title = o.optString("title").ifBlank { DEFAULT_TITLE },
                    updatedAt = o.optLong("updatedAt")
                )
            )
        }
        return out.sortedByDescending { it.updatedAt }
    }

    fun serialize(all: List<AiConversation>): String {
        val arr = JSONArray()
        all.forEach { c ->
            arr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("title", c.title)
                    .put("updatedAt", c.updatedAt)
            )
        }
        return arr.toString()
    }

    fun deriveTitle(currentTitle: String, firstText: String?, hasImages: Boolean): String {
        if (currentTitle != DEFAULT_TITLE) return currentTitle
        val cleaned = firstText.orEmpty().trim().replace(Regex("\\s+"), " ")
        if (cleaned.isNotEmpty()) return cleaned.take(24)
        return if (hasImages) IMAGE_TITLE else DEFAULT_TITLE
    }

    fun touch(
        all: List<AiConversation>,
        id: String,
        firstText: String? = null,
        hasImages: Boolean = false,
        now: Long = System.currentTimeMillis()
    ): List<AiConversation> {
        val idx = all.indexOfFirst { it.id == id }
        if (idx < 0) return all
        val old = all[idx]
        val updated = old.copy(
            title = deriveTitle(old.title, firstText, hasImages),
            updatedAt = now
        )
        return all.toMutableList().apply { this[idx] = updated }.sortedByDescending { it.updatedAt }
    }

    /**
     * 删除指定会话，返回（更新后的列表，更新后的 currentId）。
     * - 删除非当前会话时保持当前会话不变；
     * - 删掉最后一个会话时自动创建一个新的「新对话」。
     */
    fun delete(
        all: List<AiConversation>,
        currentId: String?,
        deleteId: String,
        newIdGenerator: () -> String = { UUID.randomUUID().toString().replace("-", "").take(12) },
        now: Long = System.currentTimeMillis()
    ): Pair<List<AiConversation>, String> {
        val remaining = all.filterNot { it.id == deleteId }
        if (remaining.isEmpty()) {
            val fresh = AiConversation(id = newIdGenerator(), title = DEFAULT_TITLE, updatedAt = now)
            return listOf(fresh) to fresh.id
        }
        val nextCurrent = if (currentId != null && currentId != deleteId && remaining.any { it.id == currentId }) {
            currentId
        } else {
            remaining.first().id
        }
        return remaining to nextCurrent
    }
}

/**
 * 「AI 提问」多会话索引：对话列表存 SharedPreferences，每个会话的消息存
 * `files/ai_chats/<id>.json`（[AiChatStore]），与笔记浮窗文件互不影响。
 */
class AiConversationStore(private val context: Context) {

    private val prefs = context.getSharedPreferences("ai_conversations", Context.MODE_PRIVATE)
    private val dir = File(context.filesDir, "ai_chats").apply { mkdirs() }

    fun list(): List<AiConversation> {
        val parsed = AiConversationIndex.parse(prefs.getString(KEY_LIST, null))
        return if (parsed.isEmpty()) listOf(ensureDefault()) else parsed
    }

    fun currentId(): String {
        val saved = prefs.getString(KEY_CURRENT, null)
        val all = list()
        if (!saved.isNullOrBlank() && all.any { it.id == saved }) return saved
        val id = all.first().id
        prefs.edit().putString(KEY_CURRENT, id).apply()
        return id
    }

    fun setCurrent(id: String) {
        prefs.edit().putString(KEY_CURRENT, id).apply()
    }

    fun create(): AiConversation {
        val id = newId()
        val conv = AiConversation(
            id = id,
            title = AiConversationIndex.DEFAULT_TITLE,
            updatedAt = System.currentTimeMillis()
        )
        save(list().filterNot { it.id == id } + conv)
        setCurrent(id)
        return conv
    }

    fun touch(id: String, firstText: String? = null, hasImages: Boolean = false) {
        val next = AiConversationIndex.touch(
            all = list(),
            id = id,
            firstText = firstText,
            hasImages = hasImages
        )
        save(next)
    }

    fun resetTitle(id: String) {
        val all = list().toMutableList()
        val idx = all.indexOfFirst { it.id == id }
        if (idx < 0) return
        all[idx] = all[idx].copy(
            title = AiConversationIndex.DEFAULT_TITLE,
            updatedAt = System.currentTimeMillis()
        )
        save(all)
    }

    /**
     * 删除指定会话及其消息文件和关联图片附件，返回删除后应激活的会话 ID。
     */
    suspend fun delete(id: String): String {
        val activeBefore = prefs.getString(KEY_CURRENT, null)
        val (nextList, nextCurrent) = AiConversationIndex.delete(
            all = list(),
            currentId = activeBefore,
            deleteId = id,
            newIdGenerator = ::newId
        )
        save(nextList)
        setCurrent(nextCurrent)

        // 先清理该会话消息引用的附件文件，再删消息 JSON 与本会话附件前缀
        val targetFile = fileOf(id)
        runCatching {
            val msgs = AiChatStore(targetFile).load()
            msgs.forEach { msg ->
                msg.imagePaths.forEach { AiAttachmentStore.deleteFileQuietly(it) }
            }
        }
        runCatching { AiAttachmentStore.clearSession(context, sessionTagOf(id)) }
        runCatching { targetFile.delete() }
        return nextCurrent
    }

    fun fileOf(id: String): File = File(dir, "$id.json")

    fun sessionTagOf(id: String): String = "${AiAttachmentStore.SESSION_MAIN}_$id"

    private fun save(all: List<AiConversation>) {
        prefs.edit().putString(KEY_LIST, AiConversationIndex.serialize(all)).apply()
    }

    private fun ensureDefault(): AiConversation {
        // 兼容旧版单文件 ai_chat_main.json：把旧对话迁成一个会话
        val legacy = File(context.filesDir, "ai_chat_main.json")
        val hasLegacy = legacy.exists() && legacy.length() > 0L
        val id = if (hasLegacy) "main" else newId()
        val title = if (hasLegacy) AiConversationIndex.LEGACY_TITLE else AiConversationIndex.DEFAULT_TITLE
        val updatedAt = legacy.lastModified().takeIf { hasLegacy && it > 0L } ?: System.currentTimeMillis()
        val conv = AiConversation(id = id, title = title, updatedAt = updatedAt)
        save(listOf(conv))
        setCurrent(id)
        if (hasLegacy) {
            val dest = fileOf(id)
            runCatching {
                if (!legacy.renameTo(dest)) {
                    legacy.copyTo(dest, overwrite = true)
                    legacy.delete()
                }
            }
        }
        return conv
    }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(12)

    companion object {
        private const val KEY_LIST = "list"
        private const val KEY_CURRENT = "current"
    }
}

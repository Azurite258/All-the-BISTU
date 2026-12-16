package com.bistu.allthebistu.data.ai

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AiChatDataTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun historyTrimmer_dropsErrorsAndCapsImages() {
        val msgs = listOf(
            AiChatMessage(id = "1", role = "user", content = "img1", imageBase64 = "AAA"),
            AiChatMessage(id = "2", role = "assistant", content = "ans1"),
            AiChatMessage(id = "3", role = "user", content = "img2", imageBase64 = "BBB"),
            AiChatMessage(id = "4", role = "assistant", content = "", error = "HTTP 401"),
            AiChatMessage(id = "5", role = "user", content = "img3", imageBase64 = "CCC")
        )
        val trimmed = AiChatHistoryTrimmer.trim(msgs, maxMessages = 10, maxImages = 2)
        // 错误消息被剔除
        assertEquals(listOf("1", "2", "3", "5"), trimmed.map { it.id })
        // 最早的 img1 图片被剥离，保留最近 2 张（img2, img3）
        assertNull(trimmed[0].imageBase64)
        assertEquals("BBB", trimmed[2].imageBase64)
        assertEquals("CCC", trimmed[3].imageBase64)
    }

    @Test
    fun buildChatPayload_formatsTextAndMultimodalMessages() {
        val msgs = listOf(
            AiChatMessage(id = "1", role = "user", content = "你好"),
            AiChatMessage(id = "2", role = "assistant", content = "你好！"),
            AiChatMessage(id = "3", role = "user", content = "", imageBase64 = "iVBORw0KGgo=")
        )
        val payload = AiClient.buildChatPayload(
            model = "qwen-vl-plus",
            system = "系统提示",
            messages = msgs
        )
        assertEquals("qwen-vl-plus", payload["model"]?.jsonPrimitive?.content)
        val arr = payload["messages"]!!.jsonArray
        assertEquals(4, arr.size)
        // 纯文本消息 content 为字符串
        assertTrue(arr[1].jsonObject["content"] is JsonPrimitive)
        assertEquals("你好", arr[1].jsonObject["content"]?.jsonPrimitive?.content)
        // 带图消息 content 为数组（text + image_url）
        val multiContent = arr[3].jsonObject["content"] as JsonArray
        assertEquals(2, multiContent.size)
        assertEquals("text", multiContent[0].jsonObject["type"]?.jsonPrimitive?.content)
        assertEquals("请解释圈出的内容", multiContent[0].jsonObject["text"]?.jsonPrimitive?.content)
        assertEquals("image_url", multiContent[1].jsonObject["type"]?.jsonPrimitive?.content)
        assertEquals(
            "data:image/png;base64,iVBORw0KGgo=",
            multiContent[1].jsonObject["image_url"]?.jsonObject?.get("url")?.jsonPrimitive?.content
        )
    }

    @Test
    fun chatStore_saveLoadAndClearRoundTrip() = runBlocking {
        val file = File(tempFolder.root, "chat.json")
        val store = AiChatStore(file)
        val msgs = listOf(
            AiChatMessage(id = "m1", role = "user", content = "什么是极限？"),
            AiChatMessage(id = "m2", role = "assistant", content = "极限描述函数逼近的趋势。")
        )
        store.save(msgs)
        val loaded = store.load()
        assertEquals(2, loaded.size)
        assertEquals("什么是极限？", loaded[0].content)
        assertEquals("极限描述函数逼近的趋势。", loaded[1].content)

        store.clear()
        assertTrue(store.load().isEmpty())
    }

    @Test
    fun buildChatPayload_supportsMultipleImagePathsAndPreservesOrder() {
        val msgs = listOf(
            AiChatMessage(
                id = "m1",
                role = "user",
                content = "对比这两道题",
                imagePaths = listOf("/fake/a.jpg", "/fake/b.png")
            )
        )
        val payload = AiClient.buildChatPayload(
            model = "qwen-vl-plus",
            system = null,
            messages = msgs,
            imagePathToDataUri = { path ->
                if (path.endsWith(".png")) "data:image/png;base64,PNGDATA"
                else "data:image/jpeg;base64,JPGDATA"
            }
        )
        val arr = payload["messages"]!!.jsonArray
        assertEquals(1, arr.size)
        val content = arr[0].jsonObject["content"] as JsonArray
        assertEquals(3, content.size)
        assertEquals("对比这两道题", content[0].jsonObject["text"]?.jsonPrimitive?.content)
        assertEquals(
            "data:image/jpeg;base64,JPGDATA",
            content[1].jsonObject["image_url"]?.jsonObject?.get("url")?.jsonPrimitive?.content
        )
        assertEquals(
            "data:image/png;base64,PNGDATA",
            content[2].jsonObject["image_url"]?.jsonObject?.get("url")?.jsonPrimitive?.content
        )
    }

    @Test
    fun historyTrimmer_capsMultiImagePathsAcrossTurns() {
        val msgs = listOf(
            AiChatMessage(id = "1", role = "user", content = "q1", imagePaths = listOf("a.jpg", "b.jpg")),
            AiChatMessage(id = "2", role = "assistant", content = "a1"),
            AiChatMessage(id = "3", role = "user", content = "q2", imagePaths = listOf("c.jpg", "d.jpg", "e.jpg"))
        )
        val trimmed = AiChatHistoryTrimmer.trim(msgs, maxMessages = 10, maxImages = 4)
        // 最新消息保留 3 张，前面消息只剩 1 张配额（取最新那张 b.jpg）
        assertEquals(listOf("b.jpg"), trimmed[0].imagePaths)
        assertEquals(listOf("c.jpg", "d.jpg", "e.jpg"), trimmed[2].imagePaths)
    }

    @Test
    fun chatStore_persistsImagePathsRoundTrip() = runBlocking {
        val file = File(tempFolder.root, "chat_multi.json")
        val store = AiChatStore(file)
        val msgs = listOf(
            AiChatMessage(id = "u1", role = "user", content = "看图", imagePaths = listOf("/a/1.jpg", "/a/2.png"))
        )
        store.save(msgs)
        val loaded = store.load()
        assertEquals(1, loaded.size)
        assertEquals(listOf("/a/1.jpg", "/a/2.png"), loaded[0].imagePaths)
    }
}

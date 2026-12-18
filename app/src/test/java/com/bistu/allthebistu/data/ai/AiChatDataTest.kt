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
        // 带图且空文本消息：不注入任何默认提示词，仅发 image_url
        val multiContent = arr[3].jsonObject["content"] as JsonArray
        assertEquals(1, multiContent.size)
        assertEquals("image_url", multiContent[0].jsonObject["type"]?.jsonPrimitive?.content)
        assertEquals(
            "data:image/png;base64,iVBORw0KGgo=",
            multiContent[0].jsonObject["image_url"]?.jsonObject?.get("url")?.jsonPrimitive?.content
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

    @Test
    fun extractReply_parsesContentAndFinishReason() {
        val body = """{"choices":[{"finish_reason":"length","message":{"content":"推导过程"}}]}"""
        val parsed = AiClient.extractReply(body)
        assertEquals("推导过程", parsed.content)
        assertEquals("length", parsed.finishReason)
    }

    @Test
    fun extractReply_parsesReasoningContent() {
        val body = """{"choices":[{"finish_reason":"stop","message":{"content":"答案","reasoning_content":"先想一步，再想一步"}}]}"""
        val parsed = AiClient.extractReply(body)
        assertEquals("答案", parsed.content)
        assertEquals("先想一步，再想一步", parsed.reasoning)
    }

    @Test
    fun parseStreamData_readsReasoningAndContentDeltas() {
        val reasoning = AiClient.parseStreamData(
            """{"choices":[{"delta":{"reasoning_content":"先求导"}}]}"""
        )
        assertEquals("先求导", reasoning.reasoning)
        assertEquals("", reasoning.content)
        assertNull(reasoning.finishReason)

        val content = AiClient.parseStreamData(
            """{"choices":[{"delta":{"content":"答案是 "},"finish_reason":"stop"}]}"""
        )
        assertEquals("答案是 ", content.content)
        assertEquals("stop", content.finishReason)

        // 兼容 reasoning 键名与数组式 content
        val reasoningAlias = AiClient.parseStreamData(
            """{"choices":[{"delta":{"reasoning":"另一段思考","content":[{"type":"text","text":"正文"}]}}]}"""
        )
        assertEquals("另一段思考", reasoningAlias.reasoning)
        assertEquals("正文", reasoningAlias.content)
    }

    @Test
    fun parseStreamData_handlesDoneEmptyErrorAndMalformed() {
        assertTrue(AiClient.parseStreamData("[DONE]").done)
        val empty = AiClient.parseStreamData("""{"choices":[{"delta":{},"finish_reason":null}]}""")
        assertEquals("", empty.content)
        assertEquals("", empty.reasoning)
        assertNull(empty.finishReason)
        // 服务端在流中返回 error 对象
        val error = AiClient.parseStreamData("""{"error":{"message":"rate limit"}}""")
        assertEquals("rate limit", error.error)
        // 畸形/空白数据不抛异常
        val malformed = AiClient.parseStreamData("not-json")
        assertEquals("", malformed.content)
        assertNull(malformed.error)
        assertEquals("", AiClient.parseStreamData("   ").content)
    }

    @Test
    fun buildChatPayload_streamFlagDefaultsFalseAndCanBeEnabled() {
        val msgs = listOf(AiChatMessage(id = "1", role = "user", content = "嗨"))
        val normal = AiClient.buildChatPayload(model = "deepseek-flash", system = null, messages = msgs)
        val streamed = AiClient.buildChatPayload(model = "deepseek-flash", system = null, messages = msgs, stream = true)
        assertEquals(false, normal["stream"]?.jsonPrimitive?.content?.toBoolean())
        assertEquals(true, streamed["stream"]?.jsonPrimitive?.content?.toBoolean())
    }

    @Test
    fun conversationIndex_handlesTitlesTouchAndDeleteCorrectly() {
        val initial = listOf(
            AiConversation(id = "c1", title = "新对话", updatedAt = 100L),
            AiConversation(id = "c2", title = "高数答疑", updatedAt = 200L)
        )
        // 首次纯图消息命名为「图片对话」
        val afterImg = AiConversationIndex.touch(initial, id = "c1", firstText = "", hasImages = true, now = 300L)
        assertEquals("c1", afterImg.first().id)
        assertEquals("图片对话", afterImg.first().title)

        // 已有标题的会话不会被后续消息覆盖
        val afterTouch2 = AiConversationIndex.touch(afterImg, id = "c2", firstText = "新问题", hasImages = false, now = 400L)
        assertEquals("高数答疑", afterTouch2.first { it.id == "c2" }.title)

        // 删除非当前会话时，保持当前会话不变
        val (afterDeleteOther, active1) = AiConversationIndex.delete(afterTouch2, currentId = "c2", deleteId = "c1")
        assertEquals(1, afterDeleteOther.size)
        assertEquals("c2", active1)

        // 删除最后一个会话时自动创建新对话
        val (afterDeleteLast, active2) = AiConversationIndex.delete(
            afterDeleteOther,
            currentId = "c2",
            deleteId = "c2",
            newIdGenerator = { "fresh1" },
            now = 500L
        )
        assertEquals(1, afterDeleteLast.size)
        assertEquals("fresh1", active2)
        assertEquals("新对话", afterDeleteLast.first().title)

        // 序列化往返保持按更新时间倒序
        val raw = AiConversationIndex.serialize(afterTouch2)
        val restored = AiConversationIndex.parse(raw)
        assertEquals(listOf("c2", "c1"), restored.map { it.id })
    }

    @Test
    fun aiChatScrollPolicy_stopsAutoFollowWhenReadingTallStreamingReasoning() {
        // 空列表默认允许跟随
        assertTrue(
            com.bistu.allthebistu.ui.wide.AiChatScrollPolicy.isNearBottom(
                lastVisibleItemIndex = -1,
                lastVisibleItemOffset = 0,
                lastVisibleItemSize = 0,
                viewportEndOffset = 800,
                totalItemsCount = 0,
                thresholdPx = 100
            )
        )
        // 最后一条消息（展开的 2000px 思维链）处于视口顶端/中段：itemBottom=2000, viewportEnd=800 → 距底 1200px > 100px → 绝不强拉
        assertEquals(
            false,
            com.bistu.allthebistu.ui.wide.AiChatScrollPolicy.isNearBottom(
                lastVisibleItemIndex = 2,
                lastVisibleItemOffset = 0,
                lastVisibleItemSize = 2000,
                viewportEndOffset = 800,
                totalItemsCount = 3,
                thresholdPx = 100
            )
        )
        // 用户划到思维链真正底部附近：offset=-1150, size=2000 → itemBottom=850, 距底 50px <= 100px → 恢复自动跟随
        assertTrue(
            com.bistu.allthebistu.ui.wide.AiChatScrollPolicy.isNearBottom(
                lastVisibleItemIndex = 2,
                lastVisibleItemOffset = -1150,
                lastVisibleItemSize = 2000,
                viewportEndOffset = 800,
                totalItemsCount = 3,
                thresholdPx = 100
            )
        )
        // 后面还有未显示的更晚消息 → 不在底部
        assertEquals(
            false,
            com.bistu.allthebistu.ui.wide.AiChatScrollPolicy.isNearBottom(
                lastVisibleItemIndex = 1,
                lastVisibleItemOffset = 200,
                lastVisibleItemSize = 300,
                viewportEndOffset = 800,
                totalItemsCount = 3,
                thresholdPx = 100
            )
        )
    }
}

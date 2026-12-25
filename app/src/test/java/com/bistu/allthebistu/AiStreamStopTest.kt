package com.bistu.allthebistu

import com.bistu.allthebistu.data.ai.AiChatMessage
import com.bistu.allthebistu.data.ai.AiStreamControl
import com.bistu.allthebistu.data.ai.buildStoppedAssistantReply
import com.bistu.allthebistu.ui.wide.AiChatScrollPolicy
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiStreamStopTest {

    private fun call() = OkHttpClient().newCall(Request.Builder().url("http://127.0.0.1:1/chat/completions").build())

    private val base = listOf(
        AiChatMessage(
            id = "u1",
            role = AiChatMessage.ROLE_USER,
            content = "你好"
        )
    )

    @Test
    fun stopBeforeAttachCancelsCallOnceAttached() {
        val control = AiStreamControl()
        val call = call()
        assertFalse(control.isStopRequested)
        control.stop()
        assertTrue(control.isStopRequested)
        assertFalse(call.isCanceled())
        control.attach(call)
        assertTrue(call.isCanceled())
    }

    @Test
    fun stopAfterAttachCancelsActiveCallAndDetachIsSafe() {
        val control = AiStreamControl()
        val call = call()
        control.attach(call)
        assertFalse(control.isStopRequested)
        assertFalse(call.isCanceled())
        control.stop()
        assertTrue(control.isStopRequested)
        assertTrue(call.isCanceled())
        control.detach(call)
    }

    @Test
    fun stoppedReplyKeepsPartialContentAndReasoning() {
        val next = buildStoppedAssistantReply(
            base = base,
            assistantId = "a1",
            content = "已经生成的正文",
            reasoning = "  已生成的思考  "
        )
        assertEquals(2, next.size)
        val assistant = next.last()
        assertEquals("a1", assistant.id)
        assertEquals(AiChatMessage.ROLE_ASSISTANT, assistant.role)
        assertEquals("已经生成的正文", assistant.content)
        assertEquals("已生成的思考", assistant.reasoning)
        assertEquals(null, assistant.error)
    }

    @Test
    fun stoppedReplyWithOnlyReasoningDoesNotAddEmptyBubble() {
        val next = buildStoppedAssistantReply(
            base = base,
            assistantId = "a2",
            content = "   ",
            reasoning = "只有思考"
        )
        assertEquals(2, next.size)
        val assistant = next.last()
        assertEquals("", assistant.content)
        assertEquals("只有思考", assistant.reasoning)
    }

    @Test
    fun stoppedReplyWithNothingGeneratedDropsAssistantPlaceholder() {
        val next = buildStoppedAssistantReply(
            base = base,
            assistantId = "a3",
            content = "",
            reasoning = "  "
        )
        assertEquals(base, next)
    }

    @Test
    fun nearBottomPolicyCountsTrailingContentPadding() {
        // 行底边距视口底部 50px（未加 padding 还在 72px 阈值内），加上 40px 底部 padding 后距离 90px，不再算贴底
        assertTrue(
            AiChatScrollPolicy.isNearBottom(
                lastVisibleItemIndex = 4,
                lastVisibleItemOffset = 1000,
                lastVisibleItemSize = 1450,
                viewportEndOffset = 2400,
                totalItemsCount = 5,
                thresholdPx = 72
            )
        )
        assertFalse(
            AiChatScrollPolicy.isNearBottom(
                lastVisibleItemIndex = 4,
                lastVisibleItemOffset = 1000,
                lastVisibleItemSize = 1450,
                viewportEndOffset = 2400,
                totalItemsCount = 5,
                thresholdPx = 72,
                afterContentPadding = 40
            )
        )
    }

    @Test
    fun nearBottomPolicyRejectsWhenMoreItemsBelow() {
        assertFalse(
            AiChatScrollPolicy.isNearBottom(
                lastVisibleItemIndex = 3,
                lastVisibleItemOffset = 2000,
                lastVisibleItemSize = 300,
                viewportEndOffset = 2400,
                totalItemsCount = 5,
                thresholdPx = 72,
                afterContentPadding = 16
            )
        )
        assertTrue(
            AiChatScrollPolicy.isNearBottom(
                lastVisibleItemIndex = -1,
                lastVisibleItemOffset = 0,
                lastVisibleItemSize = 0,
                viewportEndOffset = 0,
                totalItemsCount = 0,
                thresholdPx = 72
            )
        )
    }
}

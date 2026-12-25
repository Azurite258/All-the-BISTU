package com.bistu.allthebistu.data.ai

import okhttp3.Call
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * 单次流式回答的停止控制器。
 *
 * OkHttp 的阻塞式 `call.execute()` 只有在 `Call.cancel()` 后才会立刻中断 SSE 读取，
 * 单纯取消协程不会打断底层 socket；所以这里保存当前 Call 并在 UI 点「停止」时 cancel。
 * 若停止请求发生在 Call 创建之前（attach 前），`attach` 会立刻补一次 cancel。
 */
internal class AiStreamControl {
    private val stopRequested = AtomicBoolean(false)
    private val activeCall = AtomicReference<Call?>(null)

    val isStopRequested: Boolean
        get() = stopRequested.get()

    fun attach(call: Call) {
        activeCall.set(call)
        if (stopRequested.get()) {
            runCatching { call.cancel() }
        }
    }

    fun detach(call: Call) {
        activeCall.compareAndSet(call, null)
    }

    fun stop() {
        stopRequested.set(true)
        activeCall.getAndSet(null)?.let { call ->
            runCatching { call.cancel() }
        }
    }
}

/**
 * 用户点「停止」后，用当前已流出的部分思考/正文落盘为一个正常助手消息。
 *
 * - 已有正文：保留正文，并附带已生成的思考（若有）。
 * - 只有思考、尚无正文：保留思考消息（UI 仍可展开查看），不留空白错误条。
 * - 正文与思考均为空：只保留用户消息，避免出现空空气泡。
 */
internal fun buildStoppedAssistantReply(
    base: List<AiChatMessage>,
    assistantId: String,
    content: String,
    reasoning: String
): List<AiChatMessage> {
    val trimmedReasoning = reasoning.trim()
    if (content.isBlank() && trimmedReasoning.isEmpty()) return base
    return base + AiChatMessage(
        id = assistantId,
        role = AiChatMessage.ROLE_ASSISTANT,
        content = if (content.isBlank()) "" else content,
        reasoning = trimmedReasoning.takeIf { it.isNotEmpty() }
    )
}

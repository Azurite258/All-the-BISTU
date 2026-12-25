package com.bistu.allthebistu.data.ai

import com.bistu.allthebistu.data.log.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * 一次对话调用的结果。
 *
 * 刻意不用异常往外抛：调用点在 Compose 的协程里，异常会直接崩界面，
 * 而这里所有失败（没网、Key 错、余额不足、模型抽风）都是**可以原样展示给用户**的。
 */
sealed interface AiResult {

    /** 拿到了模型的文字回复（可能是一段 JSON 文本）；reasoning 为思考模型的推理过程 */
    data class Ok(val text: String, val reasoning: String = "") : AiResult

    /** 失败了。[message] 是给用户看的一句话，[detail] 是技术细节（日志/小字） */
    data class Err(val message: String, val detail: String = "") : AiResult
}

/**
 * 大模型调用（OpenAI 兼容格式）。
 *
 * 只用到了一个接口：`POST {baseUrl}/chat/completions`。
 * 国内四家（DeepSeek / 阿里百炼 / 月之暗面 / 智谱）都是这套协议，
 * 所以换供应商只需要用户改设置里的两行，不需要发版。
 *
 * ## 流式与普通请求
 * `chat()`（连通性测试等）仍是普通一次性响应；`chatMessages()` 在调用方传入
 * `onReasoningDelta` / `onContentDelta` 时改为 SSE 流式，实时把思考过程与正文增量推给界面。
 */
object AiClient {

    private const val TAG = "AiClient"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    /**
     * 模型单次输出上限。DeepSeek API 对 deepseek-flash 的合法范围是 [1, 393216]，
     * 直接拉满，避免思考模型的 reasoning token 吃掉预算导致正文被截断。
     */
    const val MAX_OUTPUT_TOKENS = 393216

    private val json = Json { ignoreUnknownKeys = true }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(300, TimeUnit.SECONDS)
            // 长回答（几万 token）一次性生成可能需要数分钟；超时放宽到 10 分钟
            .callTimeout(600, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    /**
     * 发一轮对话。
     *
     * @param system 系统提示词（角色 + 输出格式约束）
     * @param user 用户内容（课表摘要 + 任务）
     */
    suspend fun chat(
        config: AiConfig,
        system: String,
        user: String,
        maxTokens: Int = MAX_OUTPUT_TOKENS
    ): AiResult = withContext(Dispatchers.IO) {
        if (!config.configured) {
            return@withContext AiResult.Err("还没有配置 API Key", "去「我的 → API Key 设置」里填一个")
        }

        val payload = buildJsonObject {
            put("model", AiConfig.sanitizeModel(config.model))
            put("temperature", 0.4)
            put("max_tokens", maxTokens)
            put("stream", false)
            put(
                "messages",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", "system")
                            put("content", system)
                        }
                    )
                    add(
                        buildJsonObject {
                            put("role", "user")
                            put("content", user)
                        }
                    )
                }
            )
        }

        try {
            val url = AiConfig.sanitizeBaseUrl(config.baseUrl) + "/chat/completions"
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer ${config.apiKey.trim()}")
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext AiResult.Err(
                        message = friendlyError(response.code, body),
                        detail = "HTTP ${response.code} · ${body.take(160)}"
                    )
                }
                val parsed = extractReply(body)
                if (parsed.content.isNullOrBlank()) {
                    if (parsed.finishReason == "length") {
                        AiResult.Err(
                            "模型思考过长，回答在输出正文前被截断",
                            "可重试一次，或换个响应更简洁的模型"
                        )
                    } else {
                        AiResult.Err("模型没有返回内容", body.take(160))
                    }
                } else {
                    val trimmedText = parsed.content.trim()
                    val finalText = if (parsed.finishReason == "length") {
                        "$trimmedText\n\n> ⚠️ 回答达到长度上限已被截断，可发送「继续」获取剩余内容。"
                    } else {
                        trimmedText
                    }
                    AiResult.Ok(finalText, parsed.reasoning.orEmpty())
                }
            }
        } catch (e: SocketTimeoutException) {
            AppLog.w(TAG, "调用超时: ${e.message}")
            AiResult.Err("等了太久，模型响应超时", "可以重试一次，或换个更快的模型")
        } catch (e: UnknownHostException) {
            AppLog.w(TAG, "域名解析失败: ${e.message}")
            AiResult.Err("连不上服务器", "检查网络，或看看接口地址是否填错")
        } catch (e: IOException) {
            AppLog.w(TAG, "网络错误: ${e.javaClass.simpleName}: ${e.message}")
            AiResult.Err("网络请求失败", "${e.javaClass.simpleName}: ${e.message}")
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            AppLog.w(TAG, "接口地址非法: ${e.message}")
            AiResult.Err("接口地址格式不对", "请检查设置里的自定义接口地址")
        } catch (e: Exception) {
            AppLog.w(TAG, "调用异常: ${e.javaClass.simpleName}: ${e.message}")
            AiResult.Err("调用出错了", "${e.javaClass.simpleName}: ${e.message}")
        }
    }

    /**
     * 发多轮对话（支持可选的多模态图片附件，OpenAI 兼容格式）。
     *
     * @param messages 已经裁剪好的历史与当前轮消息列表
     * @param system 可选系统提示词
     * @param modelOverride 覆盖 config.model（例如圈画提问传入 visionModel）
     */
    suspend fun chatMessages(
        config: AiConfig,
        messages: List<AiChatMessage>,
        system: String? = null,
        modelOverride: String? = null,
        maxTokens: Int = MAX_OUTPUT_TOKENS,
        thinking: String? = null,
        onReasoningDelta: (suspend (String) -> Unit)? = null,
        onContentDelta: (suspend (String) -> Unit)? = null,
        onCall: ((Call) -> Unit)? = null
    ): AiResult = withContext(Dispatchers.IO) {
        if (!config.configured) {
            return@withContext AiResult.Err("还没有配置 API Key", "去「我的 → AI 与接口」里填一个")
        }
        val effectiveModel = modelOverride?.trim()?.takeIf { it.isNotEmpty() }
            ?: AiConfig.sanitizeModel(config.model)
        val effectiveMaxTokens = if (maxTokens == MAX_OUTPUT_TOKENS) {
            AiProviders.maxOutputTokensFor(config)
        } else {
            maxTokens
        }
        val base = AiConfig.sanitizeBaseUrl(config.baseUrl)
        val supportsThinking = base.contains("deepseek.com") || base.contains("opencode.ai")
        val streaming = onReasoningDelta != null || onContentDelta != null
        val payload = buildChatPayload(
            model = effectiveModel,
            system = system,
            messages = messages,
            maxTokens = effectiveMaxTokens,
            thinking = thinking?.takeIf { supportsThinking }?.let { AiThinking.sanitize(it) },
            imagePathToDataUri = { path -> AiAttachmentStore.readAsDataUri(path) },
            stream = streaming
        )
        if (streaming) {
            executeStreaming(config, payload, onReasoningDelta, onContentDelta, onCall)
        } else {
            executePayload(config, payload)
        }
    }

    /**
     * 组装 OpenAI 兼容的 `/chat/completions` 请求体。
     *
     * 纯函数，供单测验证文本消息与单图/多图 `image_url`（data URI）结构。
     */
    internal fun buildChatPayload(
        model: String,
        system: String?,
        messages: List<AiChatMessage>,
        maxTokens: Int = MAX_OUTPUT_TOKENS,
        temperature: Double = 0.5,
        thinking: String? = null,
        imagePathToDataUri: (String) -> String? = { path ->
            if (path.startsWith("data:image/")) path else null
        },
        stream: Boolean = false
    ): JsonObject = buildJsonObject {
        put("model", model)
        put("temperature", temperature)
        put("max_tokens", maxTokens)
        if (thinking != null) put("reasoning_effort", thinking)
        put("stream", stream)
        put(
            "messages",
            buildJsonArray {
                if (!system.isNullOrBlank()) {
                    add(
                        buildJsonObject {
                            put("role", "system")
                            put("content", system)
                        }
                    )
                }
                messages.forEach { msg ->
                    add(
                        buildJsonObject {
                            put("role", msg.role)
                            val dataUris = if (msg.isUser) {
                                buildList {
                                    msg.imagePaths.forEach { p ->
                                        imagePathToDataUri(p)?.let { add(it) }
                                    }
                                    val legacyB64 = msg.imageBase64?.trim()
                                    if (!legacyB64.isNullOrEmpty()) {
                                        add("data:image/png;base64,$legacyB64")
                                    }
                                }
                            } else {
                                emptyList()
                            }

                            if (dataUris.isNotEmpty()) {
                                put(
                                    "content",
                                    buildJsonArray {
                                        if (msg.content.isNotBlank()) {
                                            add(
                                                buildJsonObject {
                                                    put("type", "text")
                                                    put("text", msg.content)
                                                }
                                            )
                                        }
                                        dataUris.forEach { uri ->
                                            add(
                                                buildJsonObject {
                                                    put("type", "image_url")
                                                    put(
                                                        "image_url",
                                                        buildJsonObject {
                                                            put("url", uri)
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    }
                                )
                            } else {
                                put("content", msg.content)
                            }
                        }
                    )
                }
            }
        )
    }

    private fun executePayload(config: AiConfig, payload: JsonObject): AiResult {
        return try {
            val url = AiConfig.sanitizeBaseUrl(config.baseUrl) + "/chat/completions"
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer ${config.apiKey.trim()}")
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return AiResult.Err(
                        message = friendlyError(response.code, body),
                        detail = "HTTP ${response.code} · ${body.take(160)}"
                    )
                }
                resultFromParsed(extractReply(body), body)
            }
        } catch (e: SocketTimeoutException) {
            AppLog.w(TAG, "调用超时: ${e.message}")
            AiResult.Err("等了太久，模型响应超时", "可以重试一次，或换个更快的模型")
        } catch (e: UnknownHostException) {
            AppLog.w(TAG, "域名解析失败: ${e.message}")
            AiResult.Err("连不上服务器", "检查网络，或看看接口地址是否填错")
        } catch (e: IOException) {
            AppLog.w(TAG, "网络错误: ${e.javaClass.simpleName}: ${e.message}")
            AiResult.Err("网络请求失败", "${e.javaClass.simpleName}: ${e.message}")
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            AppLog.w(TAG, "接口地址非法: ${e.message}")
            AiResult.Err("接口地址格式不对", "请检查设置里的自定义接口地址")
        } catch (e: Exception) {
            AppLog.w(TAG, "调用异常: ${e.javaClass.simpleName}: ${e.message}")
            AiResult.Err("调用出错了", "${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun resultFromParsed(parsed: ParsedReply, rawBody: String): AiResult {
        val content = parsed.content
        return if (content.isNullOrBlank()) {
            if (parsed.finishReason == "length") {
                AiResult.Err(
                    "模型思考过长，回答在输出正文前被截断",
                    "可重试一次，或换个响应更简洁的模型"
                )
            } else {
                AiResult.Err("模型没有返回内容", rawBody.take(160))
            }
        } else {
            val trimmedText = content.trim()
            val finalText = if (parsed.finishReason == "length") {
                "$trimmedText\n\n> ⚠️ 回答达到长度上限已被截断，可发送「继续」获取剩余内容。"
            } else {
                trimmedText
            }
            AiResult.Ok(finalText, parsed.reasoning.orEmpty())
        }
    }

    /**
     * SSE 流式请求。逐行读取 `data:` 事件，把 reasoning / 正文增量实时交给回调，
     * 结束后复用与普通响应相同的错误与截断文案。
     *
     * 非 `text/event-stream` 且返回普通 JSON 的兼容服务端（忽略 stream 字段）走一次性回退。
     */
    private suspend fun executeStreaming(
        config: AiConfig,
        payload: JsonObject,
        onReasoningDelta: (suspend (String) -> Unit)?,
        onContentDelta: (suspend (String) -> Unit)?,
        onCall: ((Call) -> Unit)? = null
    ): AiResult {
        return try {
            val url = AiConfig.sanitizeBaseUrl(config.baseUrl) + "/chat/completions"
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer ${config.apiKey.trim()}")
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            val call = client.newCall(request)
            // 先把 Call 暴露给调用方（停止键可 cancel 阻塞中的 SSE 读取）；已提前停止时 attach 会立刻 cancel
            onCall?.invoke(call)
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    return@use AiResult.Err(
                        message = friendlyError(response.code, body),
                        detail = "HTTP ${response.code} · ${body.take(160)}"
                    )
                }
                val body = response.body
                if (body == null) {
                    return@use AiResult.Err("模型没有返回内容", "响应体为空")
                }
                val contentType = response.header("Content-Type").orEmpty()
                if (!contentType.contains("text/event-stream", ignoreCase = true)) {
                    // 兼容服务端忽略 stream=true、仍返回普通 JSON 的情况
                    val raw = body.string()
                    val parsed = extractReply(raw)
                    val result = resultFromParsed(parsed, raw)
                    if (result is AiResult.Ok) {
                        if (result.reasoning.isNotBlank()) onReasoningDelta?.invoke(result.reasoning)
                        if (result.text.isNotBlank()) onContentDelta?.invoke(result.text)
                    }
                    return@use result
                }

                val source = body.source()
                val reasoning = StringBuilder()
                val content = StringBuilder()
                var finishReason: String? = null
                var streamError: String? = null
                var sawData = false
                var fallbackRaw: String? = null

                while (true) {
                    val line = source.readUtf8Line() ?: break
                    if (line.isEmpty()) continue
                    if (line.startsWith("data:")) {
                        sawData = true
                        val data = line.removePrefix("data:").trim()
                        if (data == "[DONE]") break
                        val chunk = parseStreamData(data)
                        if (!chunk.error.isNullOrBlank()) {
                            streamError = chunk.error
                            break
                        }
                        if (chunk.done) break
                        if (chunk.reasoning.isNotEmpty()) {
                            reasoning.append(chunk.reasoning)
                            onReasoningDelta?.invoke(chunk.reasoning)
                        }
                        if (chunk.content.isNotEmpty()) {
                            content.append(chunk.content)
                            onContentDelta?.invoke(chunk.content)
                        }
                        if (!chunk.finishReason.isNullOrBlank()) {
                            finishReason = chunk.finishReason
                        }
                    } else if (line.startsWith(":") || line.startsWith("event:") ||
                        line.startsWith("id:") || line.startsWith("retry:")
                    ) {
                        // SSE 注释 / 控制行，忽略
                    } else if (!sawData && line.trimStart().startsWith("{")) {
                        // 声明了 event-stream 却返回整段普通 JSON：回退到一次性解析
                        fallbackRaw = buildString {
                            append(line)
                            append('\n')
                            append(source.readUtf8())
                        }
                        break
                    }
                }

                val rawFallback = fallbackRaw
                if (rawFallback != null) {
                    val parsed = extractReply(rawFallback)
                    val result = resultFromParsed(parsed, rawFallback)
                    if (result is AiResult.Ok) {
                        if (result.reasoning.isNotBlank()) onReasoningDelta?.invoke(result.reasoning)
                        if (result.text.isNotBlank()) onContentDelta?.invoke(result.text)
                    }
                    return@use result
                }
                if (!streamError.isNullOrBlank()) {
                    return@use AiResult.Err("模型返回错误", streamError.take(160))
                }
                val parsed = ParsedReply(
                    content = content.toString(),
                    finishReason = finishReason,
                    reasoning = reasoning.toString().takeIf { it.isNotBlank() }
                )
                resultFromParsed(parsed, "已收到 ${content.length} 字正文 / ${reasoning.length} 字思考")
            }
        } catch (e: SocketTimeoutException) {
            AppLog.w(TAG, "流式调用超时: ${e.message}")
            AiResult.Err("等了太久，模型响应超时", "可以重试一次，或换个更快的模型")
        } catch (e: UnknownHostException) {
            AppLog.w(TAG, "域名解析失败: ${e.message}")
            AiResult.Err("连不上服务器", "检查网络，或看看接口地址是否填错")
        } catch (e: IOException) {
            AppLog.w(TAG, "流式网络错误: ${e.javaClass.simpleName}: ${e.message}")
            AiResult.Err("网络请求失败", "${e.javaClass.simpleName}: ${e.message}")
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            AppLog.w(TAG, "接口地址非法: ${e.message}")
            AiResult.Err("接口地址格式不对", "请检查设置里的自定义接口地址")
        } catch (e: Exception) {
            AppLog.w(TAG, "流式调用异常: ${e.javaClass.simpleName}: ${e.message}")
            AiResult.Err("调用出错了", "${e.javaClass.simpleName}: ${e.message}")
        }
    }

    /** 一条 SSE `data:` 事件的解析结果（纯函数，可直接单测） */
    internal data class StreamChunk(
        val content: String = "",
        val reasoning: String = "",
        val finishReason: String? = null,
        val done: Boolean = false,
        val error: String? = null
    )

    internal fun parseStreamData(data: String): StreamChunk {
        val trimmed = data.trim()
        if (trimmed.isEmpty()) return StreamChunk()
        if (trimmed == "[DONE]") return StreamChunk(done = true)
        val root = runCatching { json.parseToJsonElement(trimmed).jsonObject }.getOrNull()
            ?: return StreamChunk()
        root["error"]?.takeIf { it !is JsonNull }?.let { errorElement ->
            val errorText = when (errorElement) {
                is JsonObject -> {
                    textOf(errorElement["message"]) ?: textOf(errorElement["code"])
                }
                else -> textOf(errorElement)
            }
            if (!errorText.isNullOrBlank()) return StreamChunk(error = errorText)
        }
        val choice = runCatching {
            root["choices"]?.jsonArray?.firstOrNull()?.jsonObject
        }.getOrNull() ?: return StreamChunk()
        val finishReason = textOf(choice["finish_reason"])?.takeIf { it.isNotBlank() }
        val delta = (choice["delta"] as? JsonObject) ?: (choice["message"] as? JsonObject)
        val content = textOf(delta?.get("content")).orEmpty()
        val reasoning = (
            textOf(delta?.get("reasoning_content")) ?: textOf(delta?.get("reasoning"))
            ).orEmpty()
        return StreamChunk(
            content = content,
            reasoning = reasoning,
            finishReason = finishReason
        )
    }

    private fun textOf(element: JsonElement?): String? = when (element) {
        null, JsonNull -> null
        is JsonPrimitive -> element.content
        is JsonArray -> element.mapNotNull { part ->
            (part as? JsonObject)?.get("text")?.let { textOf(it) }
        }.joinToString("")
        else -> null
    }

    /**
     * 连通性测试：发一句最短的话，验证「Key 对不对、地址通不通、模型名存不存在」。
     *
     * maxTokens 压到 8：这一步只是为了看握手，不需要它真的写东西，省钱。
     */
    suspend fun test(config: AiConfig): AiResult =
        // 思考型模型（如 deepseek-flash）会先消耗 reasoning token，8 个 token 经常在输出正文前就截断，
        // 导致 content 为空被误判成「模型没有返回内容」；给足预算再取正文
        chat(config, "你是连通性测试助手，只回复 OK。", "ping", maxTokens = 160)

    /**
     * 把常见 HTTP 错误翻成用户能看懂的一句话。
     *
     * 401 / 402 / 429 是最常遇到的三个，也是用户唯一能自己解决的三个，
     * 所以单独给具体的处置建议，其余归为「服务端返回错误」。
     */
    private fun friendlyError(code: Int, body: String): String = when (code) {
        401, 403 -> "API Key 无效或没有权限"
        402 -> "账户余额不足，去服务商后台充点钱"
        404 -> "接口地址或模型名不对（404）"
        429 -> "请求太频繁或额度用完了，等会儿再试"
        in 500..599 -> "模型服务端出错了（$code），稍后重试"
        else -> "请求被拒绝（HTTP $code）"
    }.let { base ->
        // 服务商的错误说明往往比状态码有用（比如「model not found」），带上一小段
        val hint = runCatching {
            json.parseToJsonElement(body).jsonObject["error"]?.jsonObject
                ?.get("message")?.jsonPrimitive?.content
        }.getOrNull()
        if (hint.isNullOrBlank()) base else "$base：${hint.take(60)}"
    }

    internal data class ParsedReply(
        val content: String?,
        val finishReason: String?,
        val reasoning: String? = null
    )

    /** 从 OpenAI 兼容响应里取 `choices[0].message.content`、`reasoning_content` 与 `finish_reason`（兼容字符串与多模态数组格式） */
    internal fun extractReply(body: String): ParsedReply = runCatching {
        val choice = json.parseToJsonElement(body).jsonObject["choices"]?.jsonArray
            ?.firstOrNull()?.jsonObject ?: return@runCatching ParsedReply(null, null)
        val finishReason = choice["finish_reason"]?.jsonPrimitive?.content
        val message = choice["message"]?.jsonObject
        val content = textOf(message?.get("content"))
        val reasoning = textOf(message?.get("reasoning_content") ?: message?.get("reasoning"))
            ?.takeIf { it.isNotBlank() }
        ParsedReply(content = content, finishReason = finishReason, reasoning = reasoning)
    }.getOrDefault(ParsedReply(null, null))
}

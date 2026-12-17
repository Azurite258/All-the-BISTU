package com.bistu.allthebistu.data.ai

import com.bistu.allthebistu.data.log.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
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
 * ## 为什么不用 SSE 流式
 * 学习计划的回复只有几百 token，整段等 3~5 秒完全可接受；
 * 流式要多写一套解析和状态机，收益很小。真要加，加在这里，界面不用动。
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
        thinking: String? = null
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
        val payload = buildChatPayload(
            model = effectiveModel,
            system = system,
            messages = messages,
            maxTokens = effectiveMaxTokens,
            thinking = thinking?.takeIf { supportsThinking }?.let { AiThinking.sanitize(it) },
            imagePathToDataUri = { path -> AiAttachmentStore.readAsDataUri(path) }
        )
        executePayload(config, payload)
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
        }
    ): JsonObject = buildJsonObject {
        put("model", model)
        put("temperature", temperature)
        put("max_tokens", maxTokens)
        if (thinking != null) put("reasoning_effort", thinking)
        put("stream", false)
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
        fun textOf(element: kotlinx.serialization.json.JsonElement?): String? = when (element) {
            is JsonPrimitive -> element.content
            is JsonArray -> element.mapNotNull { part ->
                part.jsonObject["text"]?.jsonPrimitive?.content
            }.joinToString("").takeIf { it.isNotBlank() }
            else -> null
        }
        val content = textOf(message?.get("content"))
        val reasoning = textOf(message?.get("reasoning_content") ?: message?.get("reasoning"))
            ?.takeIf { it.isNotBlank() }
        ParsedReply(content = content, finishReason = finishReason, reasoning = reasoning)
    }.getOrDefault(ParsedReply(null, null))
}

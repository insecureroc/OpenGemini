package com.opengemini.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

sealed class StreamEvent {
    data class TextDelta(val text: String) : StreamEvent()
    data class ReasoningDelta(val text: String) : StreamEvent()
    data class Done(val modelUsed: String) : StreamEvent()
}

class StreamingApiClient {
    private val json = Json { ignoreUnknownKeys = true }
    private val mediaJson = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun streamChat(
        provider: ProviderConfig,
        modelId: String,
        messages: List<ChatMessage>,
        systemPrompt: String,
        reasoningLevel: ReasoningLevel,
        activeTool: ActiveTool,
    ): Flow<StreamEvent> = flow {
        val keys = provider.apiKeys.map { it.trim() }.filter { it.isNotEmpty() }
        if (keys.isEmpty()) {
            throw IllegalStateException("Не задан API-ключ для провайдера «${provider.name}». Откройте Настройки → API-ключи.")
        }

        val effectiveSystem = buildString {
            if (systemPrompt.isNotBlank()) append(systemPrompt.trim())
            when (activeTool) {
                ActiveTool.DEEP_RESEARCH -> append("\n\nРежим Deep Research: давай максимально подробный, структурированный и аргументированный ответ.")
                ActiveTool.STUDY -> append("\n\nРежим обучения: объясняй пошагово, с понятными примерами и проверкой понимания.")
                ActiveTool.CANVAS -> append("\n\nРежим Canvas: оформляй код, документы и планы так, чтобы их удобно было копировать и редактировать целиком.")
                else -> Unit
            }
        }

        var lastError: Throwable? = null
        var emittedAnything = false

        for (key in keys) {
            try {
                when (provider.type) {
                    ProviderType.GEMINI_NATIVE -> {
                        streamGeminiNative(provider.baseUrl, key, modelId, messages, effectiveSystem, reasoningLevel)
                            .collect { event ->
                                emittedAnything = true
                                emit(event)
                            }
                    }
                    ProviderType.OPENAI_COMPAT -> {
                        streamOpenAiCompat(provider.baseUrl, key, modelId, messages, effectiveSystem, reasoningLevel)
                            .collect { event ->
                                emittedAnything = true
                                emit(event)
                            }
                    }
                }
                emit(StreamEvent.Done(modelId))
                return@flow
            } catch (e: Throwable) {
                lastError = e
                // Only fail over to next key if no content was streamed yet
                if (emittedAnything) throw e
            }
        }

        throw lastError ?: IllegalStateException("Ошибка запроса к API")
    }.flowOn(Dispatchers.IO)

    private fun streamGeminiNative(
        baseUrl: String,
        apiKey: String,
        modelId: String,
        messages: List<ChatMessage>,
        systemPrompt: String,
        reasoningLevel: ReasoningLevel,
    ): Flow<StreamEvent> = flow {
        val cleanBase = baseUrl.trimEnd('/')
        val cleanModel = modelId.removePrefix("models/")
        val url = "$cleanBase/v1beta/models/$cleanModel:streamGenerateContent?alt=sse&key=$apiKey"

        val bodyJson = buildJsonObject {
            if (systemPrompt.isNotBlank()) {
                putJsonObject("system_instruction") {
                    putJsonArray("parts") {
                        addJsonObject { put("text", systemPrompt) }
                    }
                }
            }
            putJsonArray("contents") {
                for (msg in messages) {
                    if (msg.isError || msg.content.isBlank()) continue
                    addJsonObject {
                        put("role", if (msg.role == "assistant") "model" else "user")
                        putJsonArray("parts") {
                            addJsonObject { put("text", msg.content) }
                        }
                    }
                }
            }
            putJsonObject("generationConfig") {
                if (cleanModel.contains("2.5") || cleanModel.contains("thinking")) {
                    putJsonObject("thinkingConfig") {
                        put("thinkingBudget", reasoningLevel.thinkingBudget)
                        put("includeThoughts", reasoningLevel != ReasoningLevel.LOW)
                    }
                }
            }
        }

        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody(mediaJson))
            .header("Accept", "text/event-stream")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty()
                throw IllegalStateException("HTTP ${response.code}: ${extractErrorMessage(errBody)}")
            }
            val stream = response.body?.byteStream() ?: throw IllegalStateException("Пустой ответ от сервера")
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val trimmed = line?.trim() ?: continue
                    if (!trimmed.startsWith("data:")) continue
                    val data = trimmed.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue

                    val obj = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull() ?: continue
                    val candidates = obj["candidates"]?.jsonArray ?: continue
                    val first = candidates.firstOrNull()?.jsonObject ?: continue
                    val parts = first["content"]?.jsonObject?.get("parts")?.jsonArray ?: continue
                    for (part in parts) {
                        val partObj = part.jsonObject
                        val text = partObj["text"]?.jsonPrimitive?.contentOrNull ?: continue
                        val isThought = partObj["thought"]?.jsonPrimitive?.booleanOrNull == true
                        if (text.isNotEmpty()) {
                            if (isThought) emit(StreamEvent.ReasoningDelta(text))
                            else emit(StreamEvent.TextDelta(text))
                        }
                    }
                }
            }
        }
    }

    private fun streamOpenAiCompat(
        baseUrl: String,
        apiKey: String,
        modelId: String,
        messages: List<ChatMessage>,
        systemPrompt: String,
        reasoningLevel: ReasoningLevel,
    ): Flow<StreamEvent> = flow {
        val cleanBase = baseUrl.trimEnd('/')
        val url = if (cleanBase.endsWith("/chat/completions")) cleanBase else "$cleanBase/chat/completions"

        val bodyJson = buildJsonObject {
            put("model", modelId)
            put("stream", true)
            putJsonArray("messages") {
                if (systemPrompt.isNotBlank()) {
                    addJsonObject {
                        put("role", "system")
                        put("content", systemPrompt)
                    }
                }
                for (msg in messages) {
                    if (msg.isError || msg.content.isBlank()) continue
                    addJsonObject {
                        put("role", if (msg.role == "assistant") "assistant" else "user")
                        put("content", msg.content)
                    }
                }
            }
            if (modelId.startsWith("o1") || modelId.startsWith("o3") || modelId.contains("reasoning")) {
                put(
                    "reasoning_effort",
                    when (reasoningLevel) {
                        ReasoningLevel.LOW -> "low"
                        ReasoningLevel.MEDIUM -> "medium"
                        ReasoningLevel.HIGH -> "high"
                    },
                )
            }
        }

        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody(mediaJson))
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "text/event-stream")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty()
                throw IllegalStateException("HTTP ${response.code}: ${extractErrorMessage(errBody)}")
            }
            val stream = response.body?.byteStream() ?: throw IllegalStateException("Пустой ответ от сервера")
            var inThinkTag = false

            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val trimmed = line?.trim() ?: continue
                    if (!trimmed.startsWith("data:")) continue
                    val data = trimmed.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue

                    val obj = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull() ?: continue
                    val choices = obj["choices"]?.jsonArray ?: continue
                    val delta = choices.firstOrNull()?.jsonObject?.get("delta")?.jsonObject ?: continue

                    val reasoning = delta["reasoning_content"]?.jsonPrimitive?.contentOrNull
                        ?: delta["reasoning"]?.jsonPrimitive?.contentOrNull
                    if (!reasoning.isNullOrEmpty()) {
                        emit(StreamEvent.ReasoningDelta(reasoning))
                    }

                    val content = delta["content"]?.jsonPrimitive?.contentOrNull
                    if (content != null && content.isNotEmpty()) {
                        var rest: String = content
                        while (rest.isNotEmpty()) {
                            if (!inThinkTag) {
                                val startIdx = rest.indexOf("<think>")
                                if (startIdx == -1) {
                                    emit(StreamEvent.TextDelta(rest))
                                    rest = ""
                                } else {
                                    if (startIdx > 0) emit(StreamEvent.TextDelta(rest.substring(0, startIdx)))
                                    inThinkTag = true
                                    rest = rest.substring(startIdx + 7)
                                }
                            } else {
                                val endIdx = rest.indexOf("</think>")
                                if (endIdx == -1) {
                                    emit(StreamEvent.ReasoningDelta(rest))
                                    rest = ""
                                } else {
                                    if (endIdx > 0) emit(StreamEvent.ReasoningDelta(rest.substring(0, endIdx)))
                                    inThinkTag = false
                                    rest = rest.substring(endIdx + 8)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun extractErrorMessage(raw: String): String {
        if (raw.isBlank()) return "Неизвестная ошибка"
        return runCatching {
            val root = json.parseToJsonElement(raw).jsonObject
            val err = root["error"]
            when (err) {
                is JsonObject -> err["message"]?.jsonPrimitive?.contentOrNull ?: raw.take(240)
                is JsonArray -> err.firstOrNull()?.toString() ?: raw.take(240)
                else -> root["message"]?.jsonPrimitive?.contentOrNull ?: raw.take(240)
            }
        }.getOrElse { raw.take(240) }
    }
}

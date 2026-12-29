package com.opengemini.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object ModelDiscoveryClient {
    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun fetchModels(
        type: ProviderType,
        baseUrl: String,
        apiKey: String,
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val key = apiKey.trim()
        if (cleanBase.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Укажите Base URL"))
        }
        if (key.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Сначала введите хотя бы один API-ключ"))
        }

        runCatching {
            val url = when (type) {
                ProviderType.GEMINI_NATIVE -> "$cleanBase/v1beta/models?key=$key"
                ProviderType.OPENAI_COMPAT -> {
                    val base = cleanBase.removeSuffix("/chat/completions").trimEnd('/')
                    "$base/models"
                }
            }

            val reqBuilder = Request.Builder().url(url).get()
            if (type == ProviderType.OPENAI_COMPAT) {
                reqBuilder.header("Authorization", "Bearer $key")
            }

            client.newCall(reqBuilder.build()).execute().use { res ->
                val body = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    throw IllegalStateException("HTTP ${res.code}: ${body.take(180)}")
                }
                val root = json.parseToJsonElement(body).jsonObject
                val ids = when (type) {
                    ProviderType.GEMINI_NATIVE -> {
                        root["models"]?.jsonArray?.mapNotNull { elem ->
                            elem.jsonObject["name"]?.jsonPrimitive?.contentOrNull?.removePrefix("models/")
                        }.orEmpty()
                    }
                    ProviderType.OPENAI_COMPAT -> {
                        root["data"]?.jsonArray?.mapNotNull { elem ->
                            elem.jsonObject["id"]?.jsonPrimitive?.contentOrNull
                        }.orEmpty()
                    }
                }
                ids.distinct().sorted()
            }
        }
    }
}

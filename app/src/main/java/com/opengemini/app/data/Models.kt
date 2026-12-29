package com.opengemini.app.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class ProviderType {
    GEMINI_NATIVE,
    OPENAI_COMPAT,
}

@Serializable
enum class VoiceEngineType(val label: String) {
    SYSTEM("Системный"),
    API("По API"),
}

@Serializable
enum class ReasoningLevel(val label: String, val subtitle: String, val thinkingBudget: Int) {
    LOW("Низкий", "Быстро и эффективно", 0),
    MEDIUM("Средний", "Умеренный", 2048),
    HIGH("Высокий", "Глубокий", 8192),
}

@Serializable
enum class ChatMode(val label: String) {
    CHAT("Чат"),
    TASK("Задача"),
}

@Serializable
data class ProviderConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: ProviderType = ProviderType.GEMINI_NATIVE,
    val baseUrl: String = "https://generativelanguage.googleapis.com",
    val apiKeys: List<String> = emptyList(),
    val models: List<String> = emptyList(),
    val modelAliases: Map<String, String> = emptyMap(),
) {
    fun displayNameFor(modelId: String): String {
        return modelAliases[modelId]?.takeIf { it.isNotBlank() } ?: modelId.substringAfterLast('/')
    }
}

data class ProviderPreset(
    val name: String,
    val type: ProviderType,
    val baseUrl: String,
)

fun providerPresets(): List<ProviderPreset> = listOf(
    ProviderPreset("Google Gemini", ProviderType.GEMINI_NATIVE, "https://generativelanguage.googleapis.com"),
    ProviderPreset("OpenAI", ProviderType.OPENAI_COMPAT, "https://api.openai.com/v1"),
    ProviderPreset("OpenRouter", ProviderType.OPENAI_COMPAT, "https://openrouter.ai/api/v1"),
    ProviderPreset("DeepSeek", ProviderType.OPENAI_COMPAT, "https://api.deepseek.com/v1"),
    ProviderPreset("Groq", ProviderType.OPENAI_COMPAT, "https://api.groq.com/openai/v1"),
    ProviderPreset("Custom", ProviderType.OPENAI_COMPAT, ""),
)

@Serializable
data class TtsApiConfig(
    val engine: VoiceEngineType = VoiceEngineType.SYSTEM,
    val baseUrl: String = "",
    val apiKey: String = "",
    val model: String = "tts-1",
    val voice: String = "alloy",
    val rate: Float = 1.0f,
    val pitch: Float = 1.0f,
)

@Serializable
data class SttApiConfig(
    val engine: VoiceEngineType = VoiceEngineType.SYSTEM,
    val baseUrl: String = "",
    val apiKey: String = "",
    val model: String = "whisper-1",
    val language: String = "ru",
)

@Serializable
data class ChatAttachment(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val mimeType: String,
    val displayName: String,
    val isImage: Boolean = mimeType.startsWith("image/"),
)

@Serializable
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String, // "user" | "assistant" | "system"
    val content: String,
    val reasoning: String = "",
    val modelUsed: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val attachments: List<ChatAttachment> = emptyList(),
    val followUps: List<String> = emptyList(),
    val feedback: Int = 0, // -1, 0, 1
    val isError: Boolean = false,
)

@Serializable
data class Conversation(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Новый чат",
    val messages: List<ChatMessage> = emptyList(),
    val pinned: Boolean = false,
    val isNotebook: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class AppSettings(
    val themeMode: String = "dark", // "dark" | "light" | "system"
    val systemPrompt: String = "Ты — полезный, лаконичный и честный ИИ-ассистент. Отвечай на языке пользователя.",
    val personalAiEnabled: Boolean = true,
    val defaultReasoning: ReasoningLevel = ReasoningLevel.HIGH,
    val activeProviderId: String = "",
    val activeModelId: String = "",
    val activeModelLabel: String = "Gemini",
    val avatarPath: String = "",
    val ttsRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val ttsApi: TtsApiConfig = TtsApiConfig(),
    val sttApi: SttApiConfig = SttApiConfig(),
    val streamThinkingHeadlines: Boolean = true,
    val providers: List<ProviderConfig> = defaultProviders(),
)

fun defaultProviders(): List<ProviderConfig> = emptyList()

@Serializable
data class AppStateSnapshot(
    val settings: AppSettings = AppSettings(),
    val conversations: List<Conversation> = emptyList(),
)

enum class ActiveTool(val label: String) {
    NONE(""),
    IMAGE("Создание изображения"),
    VIDEO("Создание видео"),
    MUSIC("Создание музыки"),
    CANVAS("Canvas"),
    DEEP_RESEARCH("Deep Research"),
    STUDY("Обучение"),
}

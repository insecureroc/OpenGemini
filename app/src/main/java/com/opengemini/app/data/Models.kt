package com.opengemini.app.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class ProviderType {
    GEMINI_NATIVE,
    OPENAI_COMPAT,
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
)

@Serializable
data class ModelProfile(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String,
    val providerId: String,
    val modelId: String,
    val locked: Boolean = false,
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
    val activeModelId: String = "gemini-2.5-flash",
    val activeModelLabel: String = "Gemini 2.5 Flash",
    val ttsRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val streamThinkingHeadlines: Boolean = true,
    val providers: List<ProviderConfig> = defaultProviders(),
)

fun defaultProviders(): List<ProviderConfig> = listOf(
    ProviderConfig(
        id = "google-gemini",
        name = "Google Gemini (Native)",
        type = ProviderType.GEMINI_NATIVE,
        baseUrl = "https://generativelanguage.googleapis.com",
        apiKeys = emptyList(),
        models = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.0-flash",
        ),
    ),
    ProviderConfig(
        id = "openai-compat",
        name = "OpenAI-Compatible",
        type = ProviderType.OPENAI_COMPAT,
        baseUrl = "https://api.openai.com/v1",
        apiKeys = emptyList(),
        models = listOf(
            "gpt-4o-mini",
            "gpt-4o",
            "deepseek-reasoner",
        ),
    ),
)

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

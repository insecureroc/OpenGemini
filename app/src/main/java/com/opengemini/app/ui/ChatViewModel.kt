package com.opengemini.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.opengemini.app.data.ActiveTool
import com.opengemini.app.data.AppSettings
import com.opengemini.app.data.AppStateSnapshot
import com.opengemini.app.data.ChatAttachment
import com.opengemini.app.data.ChatMessage
import com.opengemini.app.data.ChatMode
import com.opengemini.app.data.Conversation
import com.opengemini.app.data.LocalStore
import com.opengemini.app.data.ProviderConfig
import com.opengemini.app.data.ReasoningLevel
import com.opengemini.app.data.SpeechInputManager
import com.opengemini.app.data.StreamEvent
import com.opengemini.app.data.StreamingApiClient
import com.opengemini.app.data.TtsManager
import com.opengemini.app.data.TtsState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatUiState(
    val settings: AppSettings = AppSettings(),
    val conversations: List<Conversation> = emptyList(),
    val activeConversationId: String? = null,
    val isTemporaryChat: Boolean = false,
    val temporaryMessages: List<ChatMessage> = emptyList(),
    val chatMode: ChatMode = ChatMode.CHAT,
    val activeTool: ActiveTool = ActiveTool.NONE,
    val reasoningLevel: ReasoningLevel = ReasoningLevel.HIGH,
    val inputText: String = "",
    val pendingAttachments: List<ChatAttachment> = emptyList(),
    val isGenerating: Boolean = false,
    val thinkingHeadline: String = "",
    val searchQuery: String = "",
    val toastMessage: String? = null,
    val ttsState: TtsState = TtsState.HIDDEN,
    val speakingMessageId: String? = null,
    val isListening: Boolean = false,
    val voiceAmplitudes: List<Float> = List(17) { 0f },
) {
    val activeConversation: Conversation?
        get() = conversations.firstOrNull { it.id == activeConversationId }

    val displayedMessages: List<ChatMessage>
        get() = if (isTemporaryChat) temporaryMessages else activeConversation?.messages.orEmpty()

    val activeProvider: ProviderConfig?
        get() = settings.providers.firstOrNull { it.id == settings.activeProviderId }
            ?: settings.providers.firstOrNull { it.apiKeys.isNotEmpty() }
            ?: settings.providers.firstOrNull()

    val hasAnyApiKey: Boolean
        get() = settings.providers.any { p -> p.apiKeys.any { it.isNotBlank() } }
}

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val store = LocalStore(application)
    private val api = StreamingApiClient()
    val tts = TtsManager(application)
    val speech = SpeechInputManager(application)

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private var generationJob: Job? = null
    private var lastHeadlineUpdateMs = 0L

    init {
        val loaded = store.load()
        val fixedSettings = if (loaded.settings.activeProviderId.isBlank()) {
            val first = loaded.settings.providers.firstOrNull()
            loaded.settings.copy(
                activeProviderId = first?.id.orEmpty(),
                activeModelId = first?.models?.firstOrNull() ?: loaded.settings.activeModelId,
                activeModelLabel = prettyModelLabel(first?.models?.firstOrNull() ?: loaded.settings.activeModelId),
            )
        } else {
            loaded.settings
        }
        _state.update {
            it.copy(
                settings = fixedSettings,
                conversations = loaded.conversations.sortedByDescending { c -> c.updatedAt },
                reasoningLevel = fixedSettings.defaultReasoning,
            )
        }
        tts.updateConfig(fixedSettings.ttsRate, fixedSettings.ttsPitch)

        viewModelScope.launch {
            tts.state.collect { s -> _state.update { it.copy(ttsState = s) } }
        }
        viewModelScope.launch {
            tts.speakingMessageId.collect { id -> _state.update { it.copy(speakingMessageId = id) } }
        }
        viewModelScope.launch {
            speech.isListening.collect { l -> _state.update { it.copy(isListening = l) } }
        }
        viewModelScope.launch {
            speech.amplitudes.collect { a -> _state.update { it.copy(voiceAmplitudes = a) } }
        }
    }

    private fun persist() {
        val cur = _state.value
        store.save(AppStateSnapshot(settings = cur.settings, conversations = cur.conversations))
    }

    fun updateInput(text: String) {
        _state.update { it.copy(inputText = text) }
    }

    fun setChatMode(mode: ChatMode) {
        _state.update { it.copy(chatMode = mode) }
    }

    fun setActiveTool(tool: ActiveTool) {
        _state.update { it.copy(activeTool = if (it.activeTool == tool) ActiveTool.NONE else tool) }
    }

    fun setReasoningLevel(level: ReasoningLevel) {
        _state.update { it.copy(reasoningLevel = level, settings = it.settings.copy(defaultReasoning = level)) }
        persist()
    }

    fun selectModel(providerId: String, modelId: String) {
        _state.update { st ->
            val provider = st.settings.providers.firstOrNull { it.id == providerId }
            val label = provider?.displayNameFor(modelId) ?: prettyModelLabel(modelId)
            st.copy(
                settings = st.settings.copy(
                    activeProviderId = providerId,
                    activeModelId = modelId,
                    activeModelLabel = label,
                ),
            )
        }
        persist()
    }

    fun renameModelAlias(providerId: String, modelId: String, alias: String) {
        val clean = alias.trim()
        updateSettings { s ->
            val nextProviders = s.providers.map { p ->
                if (p.id == providerId) {
                    val nextAliases = if (clean.isEmpty()) p.modelAliases - modelId else p.modelAliases + (modelId to clean)
                    p.copy(modelAliases = nextAliases)
                } else p
            }
            val nextLabel = if (s.activeProviderId == providerId && s.activeModelId == modelId) {
                clean.ifEmpty { modelId.substringAfterLast('/') }
            } else {
                s.activeModelLabel
            }
            s.copy(providers = nextProviders, activeModelLabel = nextLabel)
        }
    }

    fun setAvatarPath(path: String) {
        updateSettings { it.copy(avatarPath = path) }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun addAttachment(attachment: ChatAttachment) {
        _state.update { it.copy(pendingAttachments = it.pendingAttachments + attachment) }
    }

    fun removeAttachment(id: String) {
        _state.update { it.copy(pendingAttachments = it.pendingAttachments.filterNot { a -> a.id == id }) }
    }

    fun startNewChat(temporary: Boolean = false) {
        generationJob?.cancel()
        tts.stop()
        _state.update {
            it.copy(
                activeConversationId = null,
                isTemporaryChat = temporary,
                temporaryMessages = emptyList(),
                isGenerating = false,
                thinkingHeadline = "",
                inputText = "",
                pendingAttachments = emptyList(),
                activeTool = ActiveTool.NONE,
            )
        }
    }

    fun openConversation(conversationId: String) {
        generationJob?.cancel()
        tts.stop()
        _state.update {
            it.copy(
                activeConversationId = conversationId,
                isTemporaryChat = false,
                isGenerating = false,
                thinkingHeadline = "",
            )
        }
    }

    fun createNotebook(title: String) {
        val conv = Conversation(
            title = title.ifBlank { "Новый блокнот" },
            isNotebook = true,
            updatedAt = System.currentTimeMillis(),
        )
        _state.update {
            it.copy(
                conversations = listOf(conv) + it.conversations,
                activeConversationId = conv.id,
                isTemporaryChat = false,
            )
        }
        persist()
    }

    fun togglePin(conversationId: String) {
        _state.update { st ->
            st.copy(
                conversations = st.conversations.map {
                    if (it.id == conversationId) it.copy(pinned = !it.pinned) else it
                },
            )
        }
        persist()
    }

    fun renameConversation(conversationId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        _state.update { st ->
            st.copy(
                conversations = st.conversations.map {
                    if (it.id == conversationId) it.copy(title = clean, updatedAt = System.currentTimeMillis()) else it
                },
            )
        }
        persist()
    }

    fun deleteConversation(conversationId: String) {
        _state.update { st ->
            val next = st.conversations.filterNot { it.id == conversationId }
            st.copy(
                conversations = next,
                activeConversationId = if (st.activeConversationId == conversationId) null else st.activeConversationId,
            )
        }
        persist()
    }

    fun clearToast() {
        _state.update { it.copy(toastMessage = null) }
    }

    fun showToast(msg: String) {
        _state.update { it.copy(toastMessage = msg) }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _state.update { st ->
            val updated = transform(st.settings)
            tts.updateConfig(updated.ttsRate, updated.ttsPitch)
            st.copy(settings = updated)
        }
        persist()
    }

    fun upsertProvider(provider: ProviderConfig) {
        updateSettings { s ->
            val exists = s.providers.any { it.id == provider.id }
            val nextList = if (exists) {
                s.providers.map { if (it.id == provider.id) provider else it }
            } else {
                s.providers + provider
            }
            val nextActiveProvider = if (s.activeProviderId.isBlank()) provider.id else s.activeProviderId
            val nextActiveModel = if (s.activeModelId.isBlank() && provider.models.isNotEmpty()) provider.models.first() else s.activeModelId
            s.copy(
                providers = nextList,
                activeProviderId = nextActiveProvider,
                activeModelId = nextActiveModel,
                activeModelLabel = prettyModelLabel(nextActiveModel),
            )
        }
    }

    fun deleteProvider(providerId: String) {
        updateSettings { s ->
            val nextList = s.providers.filterNot { it.id == providerId }
            val fallback = nextList.firstOrNull()
            s.copy(
                providers = nextList,
                activeProviderId = if (s.activeProviderId == providerId) fallback?.id.orEmpty() else s.activeProviderId,
                activeModelId = if (s.activeProviderId == providerId) fallback?.models?.firstOrNull().orEmpty() else s.activeModelId,
                activeModelLabel = if (s.activeProviderId == providerId) prettyModelLabel(fallback?.models?.firstOrNull().orEmpty()) else s.activeModelLabel,
            )
        }
    }

    fun setMessageFeedback(messageId: String, feedback: Int) {
        updateDisplayedMessages { msgs ->
            msgs.map { if (it.id == messageId) it.copy(feedback = if (it.feedback == feedback) 0 else feedback) else it }
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
        _state.update { it.copy(isGenerating = false, thinkingHeadline = "") }
    }

    fun startVoiceInput() {
        val base = _state.value.inputText
        speech.start(
            onPartial = { partial ->
                val sep = if (base.isNotBlank() && !base.endsWith(" ")) " " else ""
                _state.update { it.copy(inputText = base + sep + partial) }
            },
            onFinal = { finalText ->
                val sep = if (base.isNotBlank() && !base.endsWith(" ")) " " else ""
                _state.update { it.copy(inputText = base + sep + finalText) }
            },
            onError = { err -> showToast(err) },
        )
    }

    fun stopVoiceInput() {
        speech.stop()
    }

    fun sendMessage(overridePrompt: String? = null) {
        val cur = _state.value
        if (cur.isGenerating) return
        val text = (overridePrompt ?: cur.inputText).trim()
        val attachments = if (overridePrompt == null) cur.pendingAttachments else emptyList()
        if (text.isEmpty() && attachments.isEmpty()) return

        // Reset TTS on new message as in vid3 specification
        tts.stop()
        speech.stop()

        val userMsg = ChatMessage(
            role = "user",
            content = text,
            attachments = attachments,
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val assistantPlaceholder = ChatMessage(
            id = assistantMsgId,
            role = "assistant",
            content = "",
            reasoning = "",
            modelUsed = cur.settings.activeModelId,
        )

        val isTemp = cur.isTemporaryChat
        var convId = cur.activeConversationId
        if (!isTemp && convId == null) {
            val newConv = Conversation(
                title = text.take(42).ifBlank { "Новый чат" },
                messages = emptyList(),
                updatedAt = System.currentTimeMillis(),
            )
            convId = newConv.id
            _state.update {
                it.copy(
                    conversations = listOf(newConv) + it.conversations,
                    activeConversationId = convId,
                )
            }
        }

        if (isTemp) {
            _state.update {
                it.copy(
                    temporaryMessages = it.temporaryMessages + userMsg + assistantPlaceholder,
                    inputText = if (overridePrompt == null) "" else it.inputText,
                    pendingAttachments = if (overridePrompt == null) emptyList() else it.pendingAttachments,
                    isGenerating = true,
                    thinkingHeadline = "Подключение...",
                )
            }
        } else {
            val targetId = convId!!
            _state.update { st ->
                st.copy(
                    conversations = st.conversations.map { c ->
                        if (c.id == targetId) {
                            c.copy(
                                messages = c.messages + userMsg + assistantPlaceholder,
                                updatedAt = System.currentTimeMillis(),
                            )
                        } else c
                    }.sortedByDescending { it.updatedAt },
                    inputText = if (overridePrompt == null) "" else st.inputText,
                    pendingAttachments = if (overridePrompt == null) emptyList() else st.pendingAttachments,
                    isGenerating = true,
                    thinkingHeadline = "Подключение...",
                )
            }
            persist()
        }

        val provider = _state.value.activeProvider
        if (provider == null) {
            applyError(assistantMsgId, "Сначала добавьте провайдера и API-ключ в Настройках.")
            return
        }

        val history = _state.value.displayedMessages.dropLast(1)
        val modelId = _state.value.settings.activeModelId.ifBlank {
            provider.models.firstOrNull() ?: "gemini-2.5-flash"
        }
        val sysPrompt = _state.value.settings.systemPrompt
        val reasoning = _state.value.reasoningLevel
        val tool = _state.value.activeTool

        lastHeadlineUpdateMs = System.currentTimeMillis()

        generationJob = viewModelScope.launch {
            val textBuf = StringBuilder()
            val reasonBuf = StringBuilder()
            try {
                api.streamChat(
                    provider = provider,
                    modelId = modelId,
                    messages = history,
                    systemPrompt = sysPrompt,
                    reasoningLevel = reasoning,
                    activeTool = tool,
                ).collect { event ->
                    when (event) {
                        is StreamEvent.ReasoningDelta -> {
                            reasonBuf.append(event.text)
                            val now = System.currentTimeMillis()
                            val headline = if (now - lastHeadlineUpdateMs >= 1600L || _state.value.thinkingHeadline == "Подключение...") {
                                lastHeadlineUpdateMs = now
                                extractThinkingHeadline(reasonBuf.toString())
                            } else {
                                _state.value.thinkingHeadline
                            }
                            updateAssistantMessage(assistantMsgId, textBuf.toString(), reasonBuf.toString(), modelId, headline)
                        }
                        is StreamEvent.TextDelta -> {
                            textBuf.append(event.text)
                            updateAssistantMessage(assistantMsgId, textBuf.toString(), reasonBuf.toString(), modelId, "")
                        }
                        is StreamEvent.Done -> {
                            updateAssistantMessage(assistantMsgId, textBuf.toString(), reasonBuf.toString(), event.modelUsed, "")
                        }
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                // Keep partial output on manual stop
            } catch (e: Throwable) {
                applyError(assistantMsgId, e.message ?: "Ошибка соединения с API")
            } finally {
                _state.update { it.copy(isGenerating = false, thinkingHeadline = "") }
                persist()
            }
        }
    }

    fun regenerateLastAssistant() {
        val msgs = _state.value.displayedMessages
        if (msgs.isEmpty() || _state.value.isGenerating) return
        val lastUser = msgs.lastOrNull { it.role == "user" } ?: return
        if (msgs.last().role == "assistant") {
            updateDisplayedMessages { it.dropLast(1) }
        }
        // Drop the duplicate last user message before re-sending
        val beforeLastUser = _state.value.displayedMessages.dropLast(1)
        updateDisplayedMessages { beforeLastUser }
        sendMessage(overridePrompt = lastUser.content)
    }

    private fun updateAssistantMessage(
        messageId: String,
        content: String,
        reasoning: String,
        modelUsed: String,
        headline: String,
    ) {
        updateDisplayedMessages { msgs ->
            msgs.map {
                if (it.id == messageId) it.copy(content = content, reasoning = reasoning, modelUsed = modelUsed)
                else it
            }
        }
        _state.update { st ->
            if (headline.isNotBlank()) st.copy(thinkingHeadline = headline)
            else if (content.isNotBlank()) st.copy(thinkingHeadline = "")
            else st
        }
    }

    private fun applyError(messageId: String, errorText: String) {
        updateDisplayedMessages { msgs ->
            msgs.map {
                if (it.id == messageId) it.copy(content = errorText, isError = true) else it
            }
        }
        _state.update { it.copy(isGenerating = false, thinkingHeadline = "") }
        persist()
    }

    private fun updateDisplayedMessages(transform: (List<ChatMessage>) -> List<ChatMessage>) {
        _state.update { st ->
            if (st.isTemporaryChat) {
                st.copy(temporaryMessages = transform(st.temporaryMessages))
            } else {
                val target = st.activeConversationId ?: return@update st
                st.copy(
                    conversations = st.conversations.map { c ->
                        if (c.id == target) c.copy(messages = transform(c.messages), updatedAt = System.currentTimeMillis())
                        else c
                    },
                )
            }
        }
    }

    private fun extractThinkingHeadline(reasoning: String): String {
        val boldMatches = Regex("\\*\\*(.+?)\\*\\*").findAll(reasoning).toList()
        if (boldMatches.isNotEmpty()) {
            return boldMatches.last().groupValues[1].trim().take(48)
        }
        val lines = reasoning.lines().map { it.trim() }.filter { it.length > 4 }
        val lastLine = lines.lastOrNull() ?: return "Думаю..."
        return lastLine.split(Regex("\\s+")).take(5).joinToString(" ").trimEnd('.', ',', ':') + "…"
    }

    override fun onCleared() {
        tts.release()
        speech.stop()
        super.onCleared()
    }
}

fun prettyModelLabel(modelId: String): String {
    if (modelId.isBlank()) return "Gemini"
    return when {
        modelId.contains("2.5-pro", ignoreCase = true) -> "2.5 Pro"
        modelId.contains("2.5-flash", ignoreCase = true) -> "2.5 Flash"
        modelId.contains("2.0-flash", ignoreCase = true) -> "2.0 Flash"
        modelId.contains("deepseek-reasoner", ignoreCase = true) -> "DeepSeek R1"
        modelId.contains("gpt-4o-mini", ignoreCase = true) -> "GPT-4o mini"
        modelId.contains("gpt-4o", ignoreCase = true) -> "GPT-4o"
        else -> modelId.substringAfterLast('/').take(22)
    }
}

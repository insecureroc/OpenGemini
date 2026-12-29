package com.opengemini.app.data

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class TtsState {
    HIDDEN,
    PLAYING,
    PAUSED,
}

class TtsManager(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ready = false
    private var rate = 1.0f
    private var pitch = 1.0f

    private var queue: List<String> = emptyList()
    private var currentIndex = 0
    private var activeMessageId: String? = null

    private val _state = MutableStateFlow(TtsState.HIDDEN)
    val state: StateFlow<TtsState> = _state.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.language = Locale("ru", "RU")
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onError(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        if (_state.value != TtsState.PLAYING) return
                        currentIndex++
                        if (currentIndex < queue.size) {
                            speakCurrentSentence()
                        } else {
                            _state.value = TtsState.HIDDEN
                            _speakingMessageId.value = null
                            activeMessageId = null
                        }
                    }
                })
            }
        }
    }

    fun updateConfig(rate: Float, pitch: Float) {
        this.rate = rate.coerceIn(0.6f, 1.8f)
        this.pitch = pitch.coerceIn(0.7f, 1.4f)
        tts?.setSpeechRate(this.rate)
        tts?.setPitch(this.pitch)
    }

    fun speak(messageId: String, text: String) {
        if (!ready) return
        val clean = text
            .replace(Regex("```[\\s\\S]*?```"), " блок кода ")
            .replace(Regex("[*_#`>~]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (clean.isEmpty()) return

        queue = clean.split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }
        if (queue.isEmpty()) return

        activeMessageId = messageId
        _speakingMessageId.value = messageId
        currentIndex = 0
        _state.value = TtsState.PLAYING
        tts?.setSpeechRate(rate)
        tts?.setPitch(pitch)
        speakCurrentSentence()
    }

    fun togglePauseResume() {
        when (_state.value) {
            TtsState.PLAYING -> {
                tts?.stop()
                _state.value = TtsState.PAUSED
            }
            TtsState.PAUSED -> {
                if (currentIndex < queue.size) {
                    _state.value = TtsState.PLAYING
                    speakCurrentSentence()
                } else {
                    stop()
                }
            }
            TtsState.HIDDEN -> Unit
        }
    }

    fun stop() {
        tts?.stop()
        queue = emptyList()
        currentIndex = 0
        activeMessageId = null
        _speakingMessageId.value = null
        _state.value = TtsState.HIDDEN
    }

    private fun speakCurrentSentence() {
        if (currentIndex !in queue.indices) {
            stop()
            return
        }
        val id = "${activeMessageId ?: "tts"}_${UUID.randomUUID()}"
        tts?.speak(queue[currentIndex], TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}

class SpeechInputManager(context: Context) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _amplitudes = MutableStateFlow(List(17) { 0f })
    val amplitudes: StateFlow<List<Float>> = _amplitudes.asStateFlow()

    fun start(
        onPartial: (String) -> Unit,
        onFinal: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError("Распознавание речи недоступно на этом устройстве")
            return
        }
        stop()
        recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                    _amplitudes.value = List(17) { 0.08f }
                }

                override fun onBeginningOfSpeech() = Unit

                override fun onRmsChanged(rmsdB: Float) {
                    // Normalize typical Android rmsdB (-2..12) to 0..1
                    val norm = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                    val cur = _amplitudes.value.toMutableList()
                    if (cur.isNotEmpty()) cur.removeAt(0)
                    cur.add(norm)
                    _amplitudes.value = cur
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _isListening.value = false
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    _amplitudes.value = List(17) { 0f }
                    if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_CLIENT) {
                        onError("Ошибка распознавания речи ($error)")
                    }
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _amplitudes.value = List(17) { 0f }
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (text.isNotBlank()) onFinal(text)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (text.isNotBlank()) onPartial(text)
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        _isListening.value = true
        recognizer?.startListening(intent)
    }

    fun stop() {
        _isListening.value = false
        _amplitudes.value = List(17) { 0f }
        runCatching { recognizer?.stopListening() }
        runCatching { recognizer?.destroy() }
        recognizer = null
    }
}

package com.ultron.assistant.domain.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.ultron.assistant.data.model.AssistantLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

class SpeechRecognitionManager(
    private val context: Context
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private var activeLanguage: AssistantLanguage = AssistantLanguage.ENGLISH
    private var continuousMode: Boolean = true
    private var isManuallyStopped: Boolean = false

    var onFinalSpeechResult: ((String) -> Unit)? = null
    var onWakeWordDetected: ((String) -> Unit)? = null

    init {
        createRecognizer()
    }

    private fun createRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.e("SpeechRecognition", "SpeechRecognizer not available on this device")
            return
        }

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(createListener())
        }
    }

    private fun createListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _isListening.value = true
        }

        override fun onBeginningOfSpeech() {
            _isListening.value = true
        }

        override fun onRmsChanged(rmsdB: Float) {
            // rmsdB typically ranges from -2 to 10
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _rmsLevel.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            _rmsLevel.value = 0f
        }

        override fun onError(error: Int) {
            _rmsLevel.value = 0f
            val errorMessage = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized"
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout"
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                SpeechRecognizer.ERROR_CLIENT -> "Client error"
                SpeechRecognizer.ERROR_NETWORK -> "Network error"
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permission missing"
                else -> "Recognition error $error"
            }
            Log.d("SpeechRecognition", "Recognition error: $errorMessage ($error)")

            // Auto-restart if continuous mode is active
            if (continuousMode && !isManuallyStopped) {
                scope.launch {
                    delay(300)
                    restartListening()
                }
            } else {
                _isListening.value = false
            }
        }

        override fun onResults(results: Bundle?) {
            _rmsLevel.value = 0f
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val recognizedText = matches?.firstOrNull()?.trim() ?: ""

            if (recognizedText.isNotBlank()) {
                _partialTranscript.value = recognizedText
                handleRecognizedSpeech(recognizedText)
            }

            if (continuousMode && !isManuallyStopped) {
                scope.launch {
                    delay(250)
                    restartListening()
                }
            } else {
                _isListening.value = false
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
            if (partial.isNotBlank()) {
                _partialTranscript.value = partial
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun handleRecognizedSpeech(text: String) {
        val lower = text.lowercase(Locale.ROOT)
        // Detect wake-words in English or Bengali
        val isEnglishWake = lower.contains("ultron") || lower.contains("hey ultron") || lower.contains("ok ultron")
        val isBengaliWake = text.contains("আলট্রন") || text.contains("এই আলট্রন") || text.contains("হ্যালো আলট্রন")

        if (isEnglishWake || isBengaliWake) {
            onWakeWordDetected?.invoke(text)
        }

        onFinalSpeechResult?.invoke(text)
    }

    fun startListening(
        language: AssistantLanguage = activeLanguage,
        isContinuous: Boolean = true
    ) {
        this.activeLanguage = language
        this.continuousMode = isContinuous
        this.isManuallyStopped = false

        if (speechRecognizer == null) {
            createRecognizer()
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)

            // Multi-language support: Bengali vs English
            val languageTag = when (language) {
                AssistantLanguage.ENGLISH -> "en-US"
                AssistantLanguage.BENGALI -> "bn-BD"
            }
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
        }

        try {
            speechRecognizer?.startListening(intent)
            _isListening.value = true
        } catch (e: Exception) {
            Log.e("SpeechRecognition", "Failed to start listening", e)
        }
    }

    private fun restartListening() {
        try {
            startListening(activeLanguage, continuousMode)
        } catch (e: Exception) {
            Log.e("SpeechRecognition", "Failed to restart listening", e)
        }
    }

    fun stopListening() {
        isManuallyStopped = true
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {}
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    fun destroy() {
        isManuallyStopped = true
        try {
            speechRecognizer?.destroy()
            speechRecognizer = null
        } catch (_: Exception) {}
        _isListening.value = false
    }
}

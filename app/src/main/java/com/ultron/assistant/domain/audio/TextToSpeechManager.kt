package com.ultron.assistant.domain.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.ultron.assistant.data.model.AssistantLanguage
import com.ultron.assistant.data.model.TTSEngine
import com.ultron.assistant.data.remote.ElevenLabsClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class TextToSpeechManager(
    private val context: Context,
    private val elevenLabsClient: ElevenLabsClient = ElevenLabsClient(context)
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private val scope = CoroutineScope(Dispatchers.Main)

    private var onSpeechStartListener: (() -> Unit)? = null
    private var onSpeechDoneListener: (() -> Unit)? = null

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            setupUltronVoice()
        } else {
            Log.e("TextToSpeechManager", "Android TTS initialization failed.")
        }
    }

    private fun setupUltronVoice() {
        tts?.let { engine ->
            // Sci-fi deep mechanical pitch
            engine.setPitch(0.88f)
            engine.setSpeechRate(1.05f)

            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    scope.launch { onSpeechStartListener?.invoke() }
                }

                override fun onDone(utteranceId: String?) {
                    scope.launch { onSpeechDoneListener?.invoke() }
                }

                override fun onError(utteranceId: String?) {
                    scope.launch { onSpeechDoneListener?.invoke() }
                }
            })
        }
    }

    fun setSpeechListeners(onStart: () -> Unit, onDone: () -> Unit) {
        this.onSpeechStartListener = onStart
        this.onSpeechDoneListener = onDone
    }

    fun speak(
        text: String,
        engine: TTSEngine = TTSEngine.ANDROID_NATIVE,
        language: AssistantLanguage = AssistantLanguage.ENGLISH,
        elevenLabsKey: String = ""
    ) {
        if (text.isBlank()) return

        stop()

        if (engine == TTSEngine.ELEVEN_LABS && elevenLabsKey.isNotBlank()) {
            scope.launch {
                onSpeechStartListener?.invoke()
                val result = elevenLabsClient.speak(text, elevenLabsKey) {
                    onSpeechDoneListener?.invoke()
                }
                if (result.isFailure) {
                    Log.w("TextToSpeechManager", "Falling back to Android TTS: ${result.exceptionOrNull()?.message}")
                    speakWithAndroidTts(text, language)
                }
            }
        } else {
            speakWithAndroidTts(text, language)
        }
    }

    private fun speakWithAndroidTts(text: String, language: AssistantLanguage) {
        if (!isInitialized || tts == null) {
            Log.w("TextToSpeechManager", "TTS not initialized yet")
            return
        }

        val targetLocale = when (language) {
            AssistantLanguage.ENGLISH -> Locale.US
            AssistantLanguage.BENGALI -> {
                // Try Bengali (Bangladesh or India)
                val bnLocale = Locale("bn", "BD")
                val available = tts?.isLanguageAvailable(bnLocale)
                if (available == TextToSpeech.LANG_AVAILABLE || available == TextToSpeech.LANG_COUNTRY_AVAILABLE) {
                    bnLocale
                } else {
                    Locale("bn")
                }
            }
        }

        try {
            tts?.language = targetLocale
        } catch (e: Exception) {
            Log.e("TextToSpeechManager", "Could not set locale: $targetLocale", e)
        }

        val utteranceId = UUID.randomUUID().toString()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        elevenLabsClient.stop()
        tts?.stop()
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
    }
}

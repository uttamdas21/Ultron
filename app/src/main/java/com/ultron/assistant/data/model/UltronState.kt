package com.ultron.assistant.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class Message(
    val id: String = UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val actionCommand: ActionCommand? = null
) {
    val formattedTime: String
        get() {
            val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            return sdf.format(Date(timestamp))
        }
}

enum class MessageSender {
    USER,
    ULTRON,
    SYSTEM
}

enum class AssistantStatus {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR
}

data class UltronUiState(
    val status: AssistantStatus = AssistantStatus.IDLE,
    val liveTranscript: String = "",
    val lastResponse: String = "",
    val rmsLevel: Float = 0f, // 0.0 to 1.0 for audio orb visualization
    val messages: List<Message> = emptyList(),
    val activeLanguage: AssistantLanguage = AssistantLanguage.ENGLISH,
    val activeProvider: LLMProvider = LLMProvider.GEMINI,
    val isContinuousListening: Boolean = true,
    val errorMessage: String? = null
)

enum class AssistantLanguage(val code: String, val displayName: String, val wakeWord: String) {
    ENGLISH("en-US", "English", "Ultron"),
    BENGALI("bn-BD", "বাংলা (Bengali)", "আলট্রন")
}

enum class LLMProvider(val displayName: String) {
    GEMINI("Google Gemini"),
    GROQ("Groq Llama 3")
}

enum class TTSEngine(val displayName: String) {
    ANDROID_NATIVE("Android System TTS"),
    ELEVEN_LABS("ElevenLabs AI Voice")
}

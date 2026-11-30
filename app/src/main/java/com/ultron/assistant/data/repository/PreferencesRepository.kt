package com.ultron.assistant.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ultron.assistant.BuildConfig
import com.ultron.assistant.data.model.AssistantLanguage
import com.ultron.assistant.data.model.LLMProvider
import com.ultron.assistant.data.model.TTSEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ultron_settings")

class PreferencesRepository(private val context: Context) {

    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
        const val DEFAULT_GROQ_MODEL = "llama-3.1-8b-instant"

        val KEY_GEMINI_API = stringPreferencesKey("gemini_api_key")
        val KEY_GROQ_API = stringPreferencesKey("groq_api_key")
        val KEY_ELEVENLABS_API = stringPreferencesKey("elevenlabs_api_key")
        val KEY_GEMINI_MODEL = stringPreferencesKey("gemini_model_name")
        val KEY_GROQ_MODEL = stringPreferencesKey("groq_model_name")
        val KEY_LLM_PROVIDER = stringPreferencesKey("active_llm_provider")
        val KEY_TTS_ENGINE = stringPreferencesKey("active_tts_engine")
        val KEY_LANGUAGE = stringPreferencesKey("active_language")
        val KEY_CONTINUOUS_LISTENING = booleanPreferencesKey("continuous_listening")
    }

    val geminiApiKey: Flow<String> = context.dataStore.data.map { prefs ->
        val saved = prefs[KEY_GEMINI_API]
        if (!saved.isNullOrBlank()) saved else BuildConfig.GEMINI_API_KEY
    }

    val groqApiKey: Flow<String> = context.dataStore.data.map { prefs ->
        val saved = prefs[KEY_GROQ_API]
        if (!saved.isNullOrBlank()) saved else BuildConfig.GROQ_API_KEY
    }

    val elevenLabsApiKey: Flow<String> = context.dataStore.data.map { prefs ->
        val saved = prefs[KEY_ELEVENLABS_API]
        if (!saved.isNullOrBlank()) saved else BuildConfig.ELEVENLABS_API_KEY
    }

    val geminiModelName: Flow<String> = context.dataStore.data.map { prefs ->
        val saved = prefs[KEY_GEMINI_MODEL]
        if (!saved.isNullOrBlank()) saved else DEFAULT_GEMINI_MODEL
    }

    val groqModelName: Flow<String> = context.dataStore.data.map { prefs ->
        val saved = prefs[KEY_GROQ_MODEL]
        if (!saved.isNullOrBlank()) saved else DEFAULT_GROQ_MODEL
    }

    val activeProvider: Flow<LLMProvider> = context.dataStore.data.map { prefs ->
        val name = prefs[KEY_LLM_PROVIDER] ?: LLMProvider.GEMINI.name
        try {
            LLMProvider.valueOf(name)
        } catch (_: Exception) {
            LLMProvider.GEMINI
        }
    }

    val activeTTSEngine: Flow<TTSEngine> = context.dataStore.data.map { prefs ->
        val name = prefs[KEY_TTS_ENGINE] ?: TTSEngine.ANDROID_NATIVE.name
        try {
            TTSEngine.valueOf(name)
        } catch (_: Exception) {
            TTSEngine.ANDROID_NATIVE
        }
    }

    val activeLanguage: Flow<AssistantLanguage> = context.dataStore.data.map { prefs ->
        val name = prefs[KEY_LANGUAGE] ?: AssistantLanguage.ENGLISH.name
        try {
            AssistantLanguage.valueOf(name)
        } catch (_: Exception) {
            AssistantLanguage.ENGLISH
        }
    }

    val isContinuousListening: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_CONTINUOUS_LISTENING] ?: true
    }

    suspend fun saveGeminiApiKey(key: String) {
        context.dataStore.edit { it[KEY_GEMINI_API] = key.trim() }
    }

    suspend fun saveGroqApiKey(key: String) {
        context.dataStore.edit { it[KEY_GROQ_API] = key.trim() }
    }

    suspend fun saveElevenLabsApiKey(key: String) {
        context.dataStore.edit { it[KEY_ELEVENLABS_API] = key.trim() }
    }

    suspend fun saveGeminiModelName(model: String) {
        context.dataStore.edit { it[KEY_GEMINI_MODEL] = model.trim().ifBlank { DEFAULT_GEMINI_MODEL } }
    }

    suspend fun saveGroqModelName(model: String) {
        context.dataStore.edit { it[KEY_GROQ_MODEL] = model.trim().ifBlank { DEFAULT_GROQ_MODEL } }
    }

    suspend fun setLLMProvider(provider: LLMProvider) {
        context.dataStore.edit { it[KEY_LLM_PROVIDER] = provider.name }
    }

    suspend fun setTTSEngine(engine: TTSEngine) {
        context.dataStore.edit { it[KEY_TTS_ENGINE] = engine.name }
    }

    suspend fun setLanguage(language: AssistantLanguage) {
        context.dataStore.edit { it[KEY_LANGUAGE] = language.name }
    }

    suspend fun setContinuousListening(enabled: Boolean) {
        context.dataStore.edit { it[KEY_CONTINUOUS_LISTENING] = enabled }
    }
}

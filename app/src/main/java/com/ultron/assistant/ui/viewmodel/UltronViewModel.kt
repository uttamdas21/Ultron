package com.ultron.assistant.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ultron.assistant.data.model.AssistantLanguage
import com.ultron.assistant.data.model.AssistantStatus
import com.ultron.assistant.data.model.LLMProvider
import com.ultron.assistant.data.model.TTSEngine
import com.ultron.assistant.data.model.UltronUiState
import com.ultron.assistant.data.repository.PreferencesRepository
import com.ultron.assistant.data.repository.UltronRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UltronViewModel(
    private val repository: UltronRepository
) : ViewModel() {

    val uiState: StateFlow<UltronUiState> = combine(
        repository.uiState,
        repository.preferences.activeLanguage,
        repository.preferences.activeProvider,
        repository.preferences.isContinuousListening
    ) { state, lang, provider, continuous ->
        state.copy(
            activeLanguage = lang,
            activeProvider = provider,
            isContinuousListening = continuous
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UltronUiState()
    )

    val geminiApiKey = repository.preferences.geminiApiKey
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val groqApiKey = repository.preferences.groqApiKey
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val elevenLabsApiKey = repository.preferences.elevenLabsApiKey
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val geminiModelName = repository.preferences.geminiModelName
        .stateIn(viewModelScope, SharingStarted.Eagerly, PreferencesRepository.DEFAULT_GEMINI_MODEL)

    val groqModelName = repository.preferences.groqModelName
        .stateIn(viewModelScope, SharingStarted.Eagerly, PreferencesRepository.DEFAULT_GROQ_MODEL)

    val activeTtsEngine = repository.preferences.activeTTSEngine
        .stateIn(viewModelScope, SharingStarted.Eagerly, TTSEngine.ANDROID_NATIVE)

    fun toggleListening() {
        if (uiState.value.status == AssistantStatus.LISTENING) {
            repository.stopListening()
        } else {
            repository.startListening()
        }
    }

    fun sendPrompt(prompt: String) {
        repository.processUserInput(prompt)
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val current = uiState.value.activeLanguage
            val next = if (current == AssistantLanguage.ENGLISH) AssistantLanguage.BENGALI else AssistantLanguage.ENGLISH
            repository.preferences.setLanguage(next)
            if (uiState.value.status == AssistantStatus.LISTENING) {
                repository.startListening()
            }
        }
    }

    fun setProvider(provider: LLMProvider) {
        viewModelScope.launch {
            repository.preferences.setLLMProvider(provider)
        }
    }

    fun setTtsEngine(engine: TTSEngine) {
        viewModelScope.launch {
            repository.preferences.setTTSEngine(engine)
        }
    }

    fun setContinuousListening(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setContinuousListening(enabled)
        }
    }

    fun saveApiKeys(gemini: String, groq: String, elevenLabs: String) {
        viewModelScope.launch {
            repository.preferences.saveGeminiApiKey(gemini)
            repository.preferences.saveGroqApiKey(groq)
            repository.preferences.saveElevenLabsApiKey(elevenLabs)
        }
    }

    fun saveModelNames(geminiModel: String, groqModel: String) {
        viewModelScope.launch {
            repository.preferences.saveGeminiModelName(geminiModel)
            repository.preferences.saveGroqModelName(groqModel)
        }
    }

    fun clearLogs() {
        repository.clearHistory()
    }

    companion object {
        fun provideFactory(repository: UltronRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return UltronViewModel(repository) as T
                }
            }
    }
}

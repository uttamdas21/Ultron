package com.ultron.assistant.data.repository

import android.content.Context
import android.util.Log
import com.ultron.assistant.data.model.ActionCommand
import com.ultron.assistant.data.model.AssistantLanguage
import com.ultron.assistant.data.model.AssistantStatus
import com.ultron.assistant.data.model.LLMProvider
import com.ultron.assistant.data.model.Message
import com.ultron.assistant.data.model.MessageSender
import com.ultron.assistant.data.model.TTSEngine
import com.ultron.assistant.data.model.UltronUiState
import com.ultron.assistant.data.remote.GeminiClient
import com.ultron.assistant.data.remote.GroqClient
import com.ultron.assistant.domain.action.DeviceActionHandler
import com.ultron.assistant.domain.audio.SpeechRecognitionManager
import com.ultron.assistant.domain.audio.TextToSpeechManager
import com.ultron.assistant.domain.parser.CommandParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class UltronRepository(
    private val context: Context,
    val preferences: PreferencesRepository,
    val speechManager: SpeechRecognitionManager = SpeechRecognitionManager(context),
    val ttsManager: TextToSpeechManager = TextToSpeechManager(context),
    val actionHandler: DeviceActionHandler = DeviceActionHandler(context),
    val commandParser: CommandParser = CommandParser(),
    private val geminiClient: GeminiClient = GeminiClient(),
    private val groqClient: GroqClient = GroqClient()
) {
    private val repositoryScope = CoroutineScope(Dispatchers.Main)

    private val _uiState = MutableStateFlow(UltronUiState())
    val uiState: StateFlow<UltronUiState> = _uiState.asStateFlow()

    init {
        setupListeners()
    }

    private fun setupListeners() {
        // Sync speech recognition RMS dB to UI state
        repositoryScope.launch {
            speechManager.rmsLevel.collect { rms ->
                _uiState.update { it.copy(rmsLevel = rms) }
            }
        }

        // Sync partial transcript
        repositoryScope.launch {
            speechManager.partialTranscript.collect { transcript ->
                _uiState.update { it.copy(liveTranscript = transcript) }
            }
        }

        // Handle final recognized speech
        speechManager.onFinalSpeechResult = { text ->
            processUserInput(text)
        }

        // Wake word callback
        speechManager.onWakeWordDetected = { text ->
            Log.d("UltronRepo", "Wake word spotted in: $text")
        }

        // TTS utterance status
        ttsManager.setSpeechListeners(
            onStart = {
                _uiState.update { it.copy(status = AssistantStatus.SPEAKING) }
            },
            onDone = {
                repositoryScope.launch {
                    val isCont = preferences.isContinuousListening.first()
                    _uiState.update {
                        it.copy(
                            status = if (isCont) AssistantStatus.LISTENING else AssistantStatus.IDLE
                        )
                    }
                    if (isCont) {
                        val lang = preferences.activeLanguage.first()
                        speechManager.startListening(lang, isContinuous = true)
                    }
                }
            }
        )
    }

    fun startListening() {
        repositoryScope.launch {
            val language = preferences.activeLanguage.first()
            val continuous = preferences.isContinuousListening.first()
            _uiState.update {
                it.copy(
                    status = AssistantStatus.LISTENING,
                    activeLanguage = language,
                    isContinuousListening = continuous,
                    errorMessage = null
                )
            }
            speechManager.startListening(language, continuous)
        }
    }

    fun stopListening() {
        speechManager.stopListening()
        ttsManager.stop()
        _uiState.update { it.copy(status = AssistantStatus.IDLE) }
    }

    fun processUserInput(input: String) {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return

        // Temporarily pause listening while Ultron thinks and answers
        speechManager.stopListening()

        val userMessage = Message(
            sender = MessageSender.USER,
            text = trimmed
        )
        _uiState.update {
            it.copy(
                status = AssistantStatus.PROCESSING,
                messages = it.messages + userMessage,
                liveTranscript = trimmed,
                errorMessage = null
            )
        }

        repositoryScope.launch {
            // Check for direct quick device command first
            val quickCommand = commandParser.parseQuickVoiceCommand(trimmed)
            if (quickCommand != null) {
                executeActionAndSpeak(quickCommand, "Executing command directly.")
                return@launch
            }

            // Otherwise, route through active LLM
            val provider = preferences.activeProvider.first()
            val language = preferences.activeLanguage.first()
            val ttsEngine = preferences.activeTTSEngine.first()
            val elevenLabsKey = preferences.elevenLabsApiKey.first()

            val apiKey = when (provider) {
                LLMProvider.GEMINI -> preferences.geminiApiKey.first()
                LLMProvider.GROQ -> preferences.groqApiKey.first()
            }

            val modelName = when (provider) {
                LLMProvider.GEMINI -> preferences.geminiModelName.first()
                LLMProvider.GROQ -> preferences.groqModelName.first()
            }

            val client = when (provider) {
                LLMProvider.GEMINI -> geminiClient
                LLMProvider.GROQ -> groqClient
            }

            val result = client.generateResponse(
                prompt = trimmed,
                history = _uiState.value.messages,
                systemInstruction = commandParser.systemInstruction,
                apiKey = apiKey,
                modelName = modelName
            )

            result.fold(
                onSuccess = { response ->
                    val (speechText, actionCmd) = commandParser.parseLlmOutput(response.replyText)

                    val ultronMessage = Message(
                        sender = MessageSender.ULTRON,
                        text = speechText,
                        actionCommand = actionCmd
                    )

                    _uiState.update {
                        it.copy(
                            lastResponse = speechText,
                            messages = it.messages + ultronMessage
                        )
                    }

                    // Execute action if present
                    if (actionCmd != null && actionCmd !is ActionCommand.None) {
                        actionHandler.execute(actionCmd)
                    }

                    // Speak out Ultron response
                    ttsManager.speak(
                        text = speechText,
                        engine = ttsEngine,
                        language = language,
                        elevenLabsKey = elevenLabsKey
                    )
                },
                onFailure = { error ->
                    Log.e("UltronRepo", "LLM call failed", error)
                    val errorText = "Neural link disrupted: ${error.localizedMessage ?: "Unknown error"}"
                    val errMessage = Message(
                        sender = MessageSender.SYSTEM,
                        text = errorText
                    )
                    _uiState.update {
                        it.copy(
                            status = AssistantStatus.ERROR,
                            messages = it.messages + errMessage,
                            errorMessage = errorText
                        )
                    }
                    ttsManager.speak(
                        text = "I encountered an error connecting to my neural network.",
                        language = language
                    )
                }
            )
        }
    }

    private fun executeActionAndSpeak(command: ActionCommand, responseText: String) {
        val actionResult = actionHandler.execute(command)
        val feedback = actionResult.getOrDefault(responseText)

        val message = Message(
            sender = MessageSender.ULTRON,
            text = feedback,
            actionCommand = command
        )
        _uiState.update {
            it.copy(
                lastResponse = feedback,
                messages = it.messages + message
            )
        }

        repositoryScope.launch {
            val language = preferences.activeLanguage.first()
            val ttsEngine = preferences.activeTTSEngine.first()
            val elevenLabsKey = preferences.elevenLabsApiKey.first()
            ttsManager.speak(feedback, engine = ttsEngine, language = language, elevenLabsKey = elevenLabsKey)
        }
    }

    fun clearHistory() {
        _uiState.update { it.copy(messages = emptyList(), liveTranscript = "", lastResponse = "") }
    }
}

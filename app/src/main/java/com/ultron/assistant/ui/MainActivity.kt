package com.ultron.assistant.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ultron.assistant.UltronApplication
import com.ultron.assistant.data.model.AssistantStatus
import com.ultron.assistant.service.UltronVoiceService
import com.ultron.assistant.ui.components.CommandLogList
import com.ultron.assistant.ui.components.GlowingOrb
import com.ultron.assistant.ui.components.SciFiHudHeader
import com.ultron.assistant.ui.components.SettingsDialog
import com.ultron.assistant.ui.theme.TextMuted
import com.ultron.assistant.ui.theme.TextPrimary
import com.ultron.assistant.ui.theme.UltronBorder
import com.ultron.assistant.ui.theme.UltronCyan
import com.ultron.assistant.ui.theme.UltronPanel
import com.ultron.assistant.ui.theme.UltronRedPrimary
import com.ultron.assistant.ui.theme.UltronTheme
import com.ultron.assistant.ui.theme.UltronVoidBlack
import com.ultron.assistant.ui.viewmodel.UltronViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: UltronViewModel by viewModels {
        val app = application as UltronApplication
        UltronViewModel.provideFactory(app.container.ultronRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            UltronTheme {
                UltronMainScreen(
                    viewModel = viewModel,
                    onStartBackgroundService = { startVoiceService() }
                )
            }
        }
    }

    private fun startVoiceService() {
        val serviceIntent = Intent(this, UltronVoiceService::class.java).apply {
            action = UltronVoiceService.ACTION_START_SERVICE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }
}

@Composable
fun UltronMainScreen(
    viewModel: UltronViewModel,
    onStartBackgroundService: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val geminiKey by viewModel.geminiApiKey.collectAsState()
    val groqKey by viewModel.groqApiKey.collectAsState()
    val elevenLabsKey by viewModel.elevenLabsApiKey.collectAsState()
    val geminiModel by viewModel.geminiModelName.collectAsState()
    val groqModel by viewModel.groqModelName.collectAsState()
    val currentTtsEngine by viewModel.activeTtsEngine.collectAsState()

    var showSettingsDialog by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Request permissions (Microphone, Phone, SMS, Notifications)
    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val recordAudioGranted = permissions[Manifest.permission.RECORD_AUDIO] == true
        if (recordAudioGranted) {
            onStartBackgroundService()
        }
    }

    LaunchedEffect(Unit) {
        val requiredPerms = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.SEND_SMS
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requiredPerms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionsLauncher.launch(requiredPerms.toTypedArray())
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(UltronVoidBlack)
            .imePadding(),
        containerColor = UltronVoidBlack,
        topBar = {
            SciFiHudHeader(
                status = uiState.status,
                activeLanguage = uiState.activeLanguage,
                activeProvider = uiState.activeProvider,
                onLanguageToggle = { viewModel.toggleLanguage() },
                onOpenSettings = { showSettingsDialog = true },
                onClearLogs = { viewModel.clearLogs() }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Central Glowing Orb Section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.1f),
                contentAlignment = Alignment.Center
            ) {
                GlowingOrb(
                    status = uiState.status,
                    rmsLevel = uiState.rmsLevel,
                    onClick = { viewModel.toggleListening() }
                )

                // Sub-label below orb
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = when (uiState.status) {
                            AssistantStatus.IDLE -> "[ TAP ORB TO ACTIVATE ]"
                            AssistantStatus.LISTENING -> "[ LISTENING FOR WAKE-WORD ]"
                            AssistantStatus.PROCESSING -> "[ PROCESSING NEURAL THREADS ]"
                            AssistantStatus.SPEAKING -> "[ TRANSMITTING VOCAL RESPONSE ]"
                            AssistantStatus.ERROR -> "[ TAP TO RECONNECT ]"
                        },
                        color = when (uiState.status) {
                            AssistantStatus.IDLE -> TextMuted
                            AssistantStatus.LISTENING -> UltronRedPrimary
                            AssistantStatus.PROCESSING -> UltronCyan
                            AssistantStatus.SPEAKING -> UltronRedPrimary
                            AssistantStatus.ERROR -> UltronCyan
                        },
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
            }

            // Command History & Transcripts
            CommandLogList(
                messages = uiState.messages,
                liveTranscript = uiState.liveTranscript,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.3f)
            )

            // Manual Prompt Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(UltronPanel)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = {
                        Text(
                            text = "Command Ultron in English or বাংলা...",
                            color = TextMuted,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (textInput.isNotBlank()) {
                                viewModel.sendPrompt(textInput)
                                textInput = ""
                                keyboardController?.hide()
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = UltronRedPrimary,
                        unfocusedBorderColor = UltronBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = UltronVoidBlack,
                        unfocusedContainerColor = UltronVoidBlack
                    ),
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            viewModel.sendPrompt(textInput)
                            textInput = ""
                            keyboardController?.hide()
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send",
                        tint = UltronRedPrimary
                    )
                }
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            initialGeminiKey = geminiKey,
            initialGroqKey = groqKey,
            initialElevenLabsKey = elevenLabsKey,
            initialGeminiModel = geminiModel,
            initialGroqModel = groqModel,
            currentProvider = uiState.activeProvider,
            currentTtsEngine = currentTtsEngine,
            isContinuous = uiState.isContinuousListening,
            onSaveKeys = { gemini, groq, elevenLabs ->
                viewModel.saveApiKeys(gemini, groq, elevenLabs)
            },
            onSaveModels = { geminiMod, groqMod ->
                viewModel.saveModelNames(geminiMod, groqMod)
            },
            onProviderChange = { viewModel.setProvider(it) },
            onTtsEngineChange = { viewModel.setTtsEngine(it) },
            onContinuousToggle = { viewModel.setContinuousListening(it) },
            onDismiss = { showSettingsDialog = false }
        )
    }
}

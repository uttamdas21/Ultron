package com.ultron.assistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ultron.assistant.data.model.LLMProvider
import com.ultron.assistant.data.model.TTSEngine
import com.ultron.assistant.ui.theme.TextMuted
import com.ultron.assistant.ui.theme.TextPrimary
import com.ultron.assistant.ui.theme.TextSecondary
import com.ultron.assistant.ui.theme.UltronBorder
import com.ultron.assistant.ui.theme.UltronCyan
import com.ultron.assistant.ui.theme.UltronDarkSurface
import com.ultron.assistant.ui.theme.UltronPanel
import com.ultron.assistant.ui.theme.UltronRedPrimary

@Composable
fun SettingsDialog(
    initialGeminiKey: String,
    initialGroqKey: String,
    initialElevenLabsKey: String,
    initialGeminiModel: String,
    initialGroqModel: String,
    currentProvider: LLMProvider,
    currentTtsEngine: TTSEngine,
    isContinuous: Boolean,
    onSaveKeys: (gemini: String, groq: String, elevenLabs: String) -> Unit,
    onSaveModels: (geminiModel: String, groqModel: String) -> Unit,
    onProviderChange: (LLMProvider) -> Unit,
    onTtsEngineChange: (TTSEngine) -> Unit,
    onContinuousToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var geminiKey by remember { mutableStateOf(initialGeminiKey) }
    var groqKey by remember { mutableStateOf(initialGroqKey) }
    var elevenLabsKey by remember { mutableStateOf(initialElevenLabsKey) }
    var geminiModel by remember { mutableStateOf(initialGeminiModel) }
    var groqModel by remember { mutableStateOf(initialGroqModel) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(UltronDarkSurface)
                .border(1.dp, UltronBorder, RoundedCornerShape(16.dp))
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "SYSTEM CONFIGURATION",
                color = UltronRedPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // AI Brain Selection
            Text(
                text = "ACTIVE LLM BRAIN",
                color = TextSecondary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LLMProvider.entries.forEach { provider ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable { onProviderChange(provider) }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = (provider == currentProvider),
                            onClick = { onProviderChange(provider) },
                            colors = RadioButtonDefaults.colors(selectedColor = UltronCyan)
                        )
                        Text(
                            text = provider.displayName,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.SansSerif
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Continuous Listening Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "CONTINUOUS LISTENING",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Auto-restarts microphone loop",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = isContinuous,
                    onCheckedChange = onContinuousToggle,
                    colors = SwitchDefaults.colors(checkedThumbColor = UltronRedPrimary)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Model Names Section
            Text(
                text = "MODEL CONFIGURATION",
                color = TextSecondary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(8.dp))

            SciFiKeyTextField(
                label = "Gemini Model Name",
                value = geminiModel,
                onValueChange = { geminiModel = it }
            )

            Spacer(modifier = Modifier.height(10.dp))

            SciFiKeyTextField(
                label = "Groq Model Name",
                value = groqModel,
                onValueChange = { groqModel = it }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // API Keys Section
            Text(
                text = "API KEYS (OVERRIDE)",
                color = TextSecondary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(8.dp))

            SciFiKeyTextField(
                label = "Gemini API Key",
                value = geminiKey,
                onValueChange = { geminiKey = it }
            )

            Spacer(modifier = Modifier.height(10.dp))

            SciFiKeyTextField(
                label = "Groq API Key",
                value = groqKey,
                onValueChange = { groqKey = it }
            )

            Spacer(modifier = Modifier.height(10.dp))

            SciFiKeyTextField(
                label = "ElevenLabs API Key",
                value = elevenLabsKey,
                onValueChange = { elevenLabsKey = it }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // TTS Engine Selection
            Text(
                text = "TTS ENGINE",
                color = TextSecondary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TTSEngine.entries.forEach { engine ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable { onTtsEngineChange(engine) }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = (engine == currentTtsEngine),
                            onClick = { onTtsEngineChange(engine) },
                            colors = RadioButtonDefaults.colors(selectedColor = UltronRedPrimary)
                        )
                        Text(
                            text = engine.displayName,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.SansSerif
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("CANCEL", color = TextSecondary, fontFamily = FontFamily.Monospace)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        onSaveKeys(geminiKey, groqKey, elevenLabsKey)
                        onSaveModels(geminiModel, groqModel)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UltronRedPrimary)
                ) {
                    Text("SAVE CHANGES", color = Color.White, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
fun SciFiKeyTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = UltronCyan,
            unfocusedBorderColor = UltronBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedContainerColor = UltronPanel,
            unfocusedContainerColor = UltronPanel
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

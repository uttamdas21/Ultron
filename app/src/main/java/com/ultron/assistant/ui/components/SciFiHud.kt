package com.ultron.assistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.assistant.data.model.AssistantLanguage
import com.ultron.assistant.data.model.AssistantStatus
import com.ultron.assistant.data.model.LLMProvider
import com.ultron.assistant.ui.theme.TextMuted
import com.ultron.assistant.ui.theme.TextPrimary
import com.ultron.assistant.ui.theme.TextSecondary
import com.ultron.assistant.ui.theme.UltronAmber
import com.ultron.assistant.ui.theme.UltronBorder
import com.ultron.assistant.ui.theme.UltronCyan
import com.ultron.assistant.ui.theme.UltronDarkSurface
import com.ultron.assistant.ui.theme.UltronGreen
import com.ultron.assistant.ui.theme.UltronPanel
import com.ultron.assistant.ui.theme.UltronRedPrimary

@Composable
fun SciFiHudHeader(
    status: AssistantStatus,
    activeLanguage: AssistantLanguage,
    activeProvider: LLMProvider,
    onLanguageToggle: () -> Unit,
    onOpenSettings: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(UltronDarkSurface)
            .border(width = 1.dp, color = UltronBorder, shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ultron Title & Subtitle
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            when (status) {
                                AssistantStatus.IDLE -> UltronGreen
                                AssistantStatus.LISTENING -> UltronRedPrimary
                                AssistantStatus.PROCESSING -> UltronCyan
                                AssistantStatus.SPEAKING -> UltronRedPrimary
                                AssistantStatus.ERROR -> UltronAmber
                            }
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "ULTRON CORE",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "SOVEREIGN SYSTEM v1.0",
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Controls: Language Toggle & Settings
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Language Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(UltronPanel)
                        .border(1.dp, UltronBorder, RoundedCornerShape(8.dp))
                        .clickable { onLanguageToggle() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (activeLanguage == AssistantLanguage.ENGLISH) "EN" else "বাংলা",
                        color = UltronCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onClearLogs,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear Logs",
                        tint = TextSecondary
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // System telemetry bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val statusLabel = when (status) {
                AssistantStatus.IDLE -> "STANDBY // MONITORING"
                AssistantStatus.LISTENING -> "LISTENING // AUDIO STREAM"
                AssistantStatus.PROCESSING -> "THINKING // NEURAL LINK"
                AssistantStatus.SPEAKING -> "TRANSMITTING // AUDIO OUT"
                AssistantStatus.ERROR -> "SYSTEM ERROR // CHECK LINK"
            }

            Text(
                text = statusLabel,
                color = when (status) {
                    AssistantStatus.IDLE -> TextSecondary
                    AssistantStatus.LISTENING -> UltronRedPrimary
                    AssistantStatus.PROCESSING -> UltronCyan
                    AssistantStatus.SPEAKING -> UltronRedPrimary
                    AssistantStatus.ERROR -> UltronAmber
                },
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = "BRAIN: ${activeProvider.displayName.uppercase()}",
                color = TextMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

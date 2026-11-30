package com.ultron.assistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.assistant.data.model.ActionCommand
import com.ultron.assistant.data.model.Message
import com.ultron.assistant.data.model.MessageSender
import com.ultron.assistant.ui.theme.TextMuted
import com.ultron.assistant.ui.theme.TextPrimary
import com.ultron.assistant.ui.theme.TextSecondary
import com.ultron.assistant.ui.theme.UltronAmber
import com.ultron.assistant.ui.theme.UltronBorder
import com.ultron.assistant.ui.theme.UltronCyan
import com.ultron.assistant.ui.theme.UltronDarkSurface
import com.ultron.assistant.ui.theme.UltronPanel
import com.ultron.assistant.ui.theme.UltronRedPrimary

@Composable
fun CommandLogList(
    messages: List<Message>,
    liveTranscript: String,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, liveTranscript) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = modifier) {
        // Live Speech-to-Text streaming bar
        if (liveTranscript.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(UltronPanel)
                    .border(1.dp, UltronCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "LIVE //",
                        color = UltronCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = liveTranscript,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.SansSerif
                    )
                }
            }
        }

        // Message log history
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (messages.isEmpty() && liveTranscript.isBlank()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "SYSTEM READY // SAY 'HEY ULTRON' OR TAP ORB",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { message ->
                MessageItem(message = message)
            }
        }
    }
}

@Composable
fun MessageItem(message: Message) {
    val isUser = message.sender == MessageSender.USER
    val isSystem = message.sender == MessageSender.SYSTEM

    val borderColor = when {
        isUser -> UltronBorder
        isSystem -> UltronAmber.copy(alpha = 0.5f)
        else -> UltronRedPrimary.copy(alpha = 0.5f)
    }

    val backgroundColor = when {
        isUser -> UltronDarkSurface
        isSystem -> Color(0xFF1E1508)
        else -> UltronPanel
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (message.sender) {
                    MessageSender.USER -> "USER"
                    MessageSender.ULTRON -> "ULTRON"
                    MessageSender.SYSTEM -> "SYSTEM NOTICE"
                },
                color = when (message.sender) {
                    MessageSender.USER -> UltronCyan
                    MessageSender.ULTRON -> UltronRedPrimary
                    MessageSender.SYSTEM -> UltronAmber
                },
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = message.formattedTime,
                color = TextMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = message.text,
            color = TextPrimary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontFamily = FontFamily.SansSerif
        )

        // Action Command Badge
        if (message.actionCommand != null && message.actionCommand !is ActionCommand.None) {
            Spacer(modifier = Modifier.height(8.dp))
            val actionLabel = when (val cmd = message.actionCommand) {
                is ActionCommand.OpenApp -> "DEVICE ACTION // LAUNCH: ${cmd.appType}"
                is ActionCommand.CallPhone -> "DEVICE ACTION // CALL: ${cmd.phoneNumber}"
                is ActionCommand.SendSms -> "DEVICE ACTION // SMS TO: ${cmd.phoneNumber}"
                is ActionCommand.SendWhatsApp -> "DEVICE ACTION // WHATSAPP"
                is ActionCommand.ToggleSetting -> "DEVICE ACTION // ${cmd.settingType} ${cmd.enable?.let { if (it) "ON" else "OFF" } ?: "TOGGLE"}"
                is ActionCommand.WebSearch -> "DEVICE ACTION // SEARCH: ${cmd.query}"
                else -> ""
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1B2332))
                    .border(1.dp, UltronCyan.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = UltronCyan,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

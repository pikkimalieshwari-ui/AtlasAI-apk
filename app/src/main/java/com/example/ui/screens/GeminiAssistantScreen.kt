package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.AiAssistantState
import com.example.model.AtlasUiState
import com.example.model.ChatMessage
import com.example.ui.theme.AtlasBorderCyan
import com.example.ui.theme.AtlasBorderSubtle
import com.example.ui.theme.AtlasCobalt
import com.example.ui.theme.AtlasCrimson
import com.example.ui.theme.AtlasCrimsonDark
import com.example.ui.theme.AtlasCyan
import com.example.ui.theme.AtlasDeepSlate
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.AtlasPanelBlue
import com.example.ui.theme.AtlasSurfaceHighlight
import com.example.ui.theme.AtlasTextMuted
import com.example.ui.theme.AtlasTextPrimary
import com.example.ui.theme.AtlasTextSecondary
import com.example.ui.theme.AtlasVoidNavy

@Composable
fun GeminiAssistantScreen(
    uiState: AtlasUiState,
    onSendMessage: (String) -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onToggleTts: (Boolean) -> Unit,
    onSpeakMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var draftPrompt by rememberSaveable { mutableStateOf("") }
    var micPermissionError by rememberSaveable { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionError = null
            onStartVoice()
        } else {
            micPermissionError = "Microphone permission is required for voice commands."
        }
    }

    LaunchedEffect(uiState.chatMessages.size, uiState.aiState) {
        if (uiState.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.chatMessages.lastIndex)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Security & Controls Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AtlasDeepSlate)
                    .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Gemini AI",
                        tint = AtlasCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "GEMINI CO-PILOT",
                            style = MaterialTheme.typography.labelMedium,
                            color = AtlasCyan,
                        )
                        Text(
                            text = "Keyless App Check • Live Telemetry Context",
                            style = MaterialTheme.typography.labelSmall,
                            color = AtlasEmerald,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onToggleTts(!uiState.ttsEnabled) },
                        modifier = Modifier.testTag("toggle_tts_button"),
                    ) {
                        Icon(
                            imageVector = if (uiState.ttsEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = "Toggle voice readout",
                            tint = if (uiState.ttsEnabled) AtlasCyan else AtlasTextMuted,
                        )
                    }
                    if (uiState.chatMessages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("clear_chat_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Clear conversation",
                                tint = AtlasTextSecondary,
                            )
                        }
                    }
                }
            }

            // Quick Prompt Suggestions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val quickPrompts = listOf(
                    "Summarize ATLAS status",
                    "Check obstacle sensors",
                    "Hotspot connection checklist",
                    "Follow mode safety tips",
                )
                quickPrompts.forEach { suggestion ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AtlasPanelBlue)
                            .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(50))
                            .clickable { onSendMessage(suggestion) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelMedium,
                            color = AtlasTextSecondary,
                        )
                    }
                }
            }

            // Chat History + Streaming Area
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                if (uiState.chatMessages.isEmpty() && uiState.aiState is AiAssistantState.Idle) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(AtlasDeepSlate)
                                .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(16.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "ATLAS Gemini assistant",
                                tint = AtlasCyan,
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = "Ask ATLAS Anything",
                                style = MaterialTheme.typography.titleLarge,
                                color = AtlasTextPrimary,
                            )
                            Text(
                                text = "Use the microphone button for voice input or type below. Gemini reads live battery, Wi-Fi, and Front/Left/Right sensor telemetry when answering.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AtlasTextSecondary,
                            )
                        }
                    }
                }

                items(uiState.chatMessages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onSpeak = { onSpeakMessage(msg.text) },
                    )
                }

                when (val aiState = uiState.aiState) {
                    is AiAssistantState.Thinking -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AtlasPanelBlue)
                                    .border(1.dp, AtlasBorderCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "ATLAS AI is analyzing telemetry…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AtlasCyan,
                                )
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = AtlasCyan,
                                    trackColor = AtlasDeepSlate,
                                )
                            }
                        }
                    }

                    is AiAssistantState.Streaming -> {
                        item {
                            ChatBubble(
                                message = ChatMessage(
                                    id = "streaming",
                                    isUser = false,
                                    text = aiState.partialResponse,
                                ),
                                onSpeak = {},
                            )
                        }
                    }

                    else -> Unit
                }
            }

            // Voice Listening Status Banner
            AnimatedVisibility(visible = uiState.aiState is AiAssistantState.Listening) {
                val listening = uiState.aiState as? AiAssistantState.Listening
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AtlasSurfaceHighlight)
                        .border(1.dp, AtlasCyan, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Listening",
                        tint = AtlasCyan,
                    )
                    Text(
                        text = listening?.partialTranscript?.ifBlank { "Listening… speak into phone microphone" }
                            ?: "Listening…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AtlasTextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Error Display (Real AI / Mic Errors)
            val errText = (uiState.aiState as? AiAssistantState.Error)?.message ?: micPermissionError
            AnimatedVisibility(visible = errText != null) {
                Text(
                    text = errText.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AtlasTextPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AtlasCrimsonDark)
                        .border(1.dp, AtlasCrimson, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                        .testTag("gemini_error_banner"),
                )
            }

            // Input Row with Voice Mic & Send
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val isListening = uiState.aiState is AiAssistantState.Listening
                IconButton(
                    onClick = {
                        if (isListening) {
                            onStopVoice()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                micPermissionError = null
                                onStartVoice()
                            } else {
                                audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(if (isListening) AtlasCrimson else AtlasPanelBlue)
                        .border(
                            1.dp,
                            if (isListening) AtlasCrimson else AtlasCyan,
                            CircleShape,
                        )
                        .testTag("voice_mic_button"),
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = if (isListening) "Stop voice input" else "Start voice input",
                        tint = if (isListening) AtlasTextPrimary else AtlasCyan,
                    )
                }

                OutlinedTextField(
                    value = draftPrompt,
                    onValueChange = { draftPrompt = it },
                    placeholder = {
                        Text(
                            text = "Ask ATLAS or use mic…",
                            color = AtlasTextMuted,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (draftPrompt.isNotBlank()) {
                                onSendMessage(draftPrompt)
                                draftPrompt = ""
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AtlasCyan,
                        unfocusedBorderColor = AtlasBorderSubtle,
                        focusedTextColor = AtlasTextPrimary,
                        unfocusedTextColor = AtlasTextPrimary,
                        focusedContainerColor = AtlasDeepSlate,
                        unfocusedContainerColor = AtlasDeepSlate,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gemini_input_field"),
                )

                IconButton(
                    onClick = {
                        if (draftPrompt.isNotBlank()) {
                            onSendMessage(draftPrompt)
                            draftPrompt = ""
                        }
                    },
                    enabled = draftPrompt.isNotBlank(),
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(if (draftPrompt.isNotBlank()) AtlasCyan else AtlasPanelBlue)
                        .testTag("gemini_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send prompt",
                        tint = if (draftPrompt.isNotBlank()) AtlasVoidNavy else AtlasTextMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    onSpeak: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(14.dp))
                .background(if (message.isUser) AtlasCobalt.copy(alpha = 0.28f) else AtlasPanelBlue)
                .border(
                    1.dp,
                    if (message.isUser) AtlasCobalt else AtlasBorderCyan.copy(alpha = 0.4f),
                    RoundedCornerShape(14.dp),
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        message.isUser && message.isVoiceInput -> "OPERATOR • VOICE"
                        message.isUser -> "OPERATOR"
                        else -> "ATLAS GEMINI"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (message.isUser) AtlasTextSecondary else AtlasCyan,
                    fontWeight = FontWeight.Bold,
                )
                if (!message.isUser) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Speak response",
                        tint = AtlasCyan,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onSpeak),
                    )
                }
            }
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge,
                color = AtlasTextPrimary,
            )
        }
    }
}

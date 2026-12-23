package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ConversationMessageEntity
import com.example.data.EngineType
import com.example.data.MessageRole
import com.example.data.OrbState
import com.example.data.ZUBY_LANGUAGES
import com.example.data.ZubySettings
import com.example.ui.components.EngineBadge
import com.example.ui.components.VoiceOrb
import com.example.ui.components.ZubyGlassCard
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoViolet
import com.example.ui.theme.SoftTeal
import com.example.ui.theme.VoidObsidian

private val STARTER_PROMPTS = listOf(
    "Turn on flashlight",
    "Read my screen",
    "Set a 5 minute timer",
    "Write a Kotlin hello API",
    "What time is it?",
)

@Composable
fun HudScreen(
    settings: ZubySettings,
    orbState: OrbState,
    activeEngine: EngineType,
    rmsLevel: Float,
    liveTranscript: String,
    isSpeaking: Boolean,
    usingOfflineRecognizer: Boolean,
    statusBanner: String?,
    messages: List<ConversationMessageEntity>,
    micPermissionGranted: Boolean,
    onRequestMicPermission: () -> Unit,
    onOrbClick: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onSubmitCommand: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onReplayTts: (String) -> Unit,
    onClearBanner: () -> Unit,
    onWipeHistory: () -> Unit,
    onNavigateCode: () -> Unit,
    speechCapabilityLabel: String = "",
    onOpenVoiceDialog: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showHistory by remember { mutableStateOf(false) }
    var commandInput by remember { mutableStateOf("") }
    var historyQuery by remember { mutableStateOf("") }

    val activeLanguageLabel = ZUBY_LANGUAGES.firstOrNull { it.code == settings.languageCode }?.label ?: "EN"

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_hud_backdrop_green_1798041386719),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.72f,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            // Top Wordmark Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "ZUBY",
                        style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 4.sp),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${settings.processingMode.label} · $activeLanguageLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    EngineBadge(engine = activeEngine.name)
                    FilterChip(
                        selected = showHistory,
                        onClick = { showHistory = !showHistory },
                        label = { Text(if (showHistory) "Orb" else "Log") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (showHistory) Icons.Rounded.GraphicEq else Icons.Rounded.History,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                            selectedLabelColor = ElectricCyan,
                            selectedLeadingIconColor = ElectricCyan,
                        ),
                        modifier = Modifier.testTag("hud_toggle_history_chip"),
                    )
                }
            }

            // Error / status banner
            AnimatedVisibility(visible = !statusBanner.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = CoralRose.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CoralRose.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = statusBanner.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onOpenVoiceDialog,
                            modifier = Modifier.testTag("hud_voice_dialog_fallback"),
                        ) {
                            Text("Voice Dialog", color = ElectricCyan, style = MaterialTheme.typography.labelMedium)
                        }
                        IconButton(onClick = onClearBanner) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss message", tint = CoralRose, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Mic permission strip when missing
            if (!micPermissionGranted) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("mic_permission_banner")
                        .clickable(onClick = onRequestMicPermission),
                    shape = RoundedCornerShape(14.dp),
                    color = ElectricCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = ElectricCyan)
                        Text(
                            text = "Tap to enable Microphone for hands-free voice control",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ElectricCyan,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (showHistory) {
                HistoryConsoleSection(
                    messages = messages,
                    query = historyQuery,
                    onQueryChange = { historyQuery = it },
                    onReplayTts = onReplayTts,
                    onWipeHistory = onWipeHistory,
                    onOpenCode = onNavigateCode,
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 12.dp),
                )
            } else {
                // Center Voice Orb HUD
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    VoiceOrb(
                        orbState = orbState,
                        engineType = activeEngine,
                        rmsLevel = rmsLevel,
                        onClick = onOrbClick,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Live caption readout
                    ZubyGlassCard(
                        borderColor = if (orbState == OrbState.LISTENING) ElectricCyan.copy(alpha = 0.5f) else HairlineBorder,
                        containerColor = GlassContainer.copy(alpha = 0.72f),
                    ) {
                        Text(
                            text = liveTranscript.ifBlank {
                                "Say \"Hey Zuby\" or tap the orb to operate your phone, write code, or reply to friends."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (liveTranscript.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = EmeraldMint,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = buildString {
                                    append("Local Logs")
                                    if (settings.piiRedactionEnabled) append(" • PII Shield")
                                    if (usingOfflineRecognizer) append(" • On-Device STT")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldMint,
                            )
                            if (isSpeaking) {
                                Spacer(modifier = Modifier.width(12.dp))
                                TextButton(onClick = onStopSpeaking) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "Stop speaking", tint = SoftTeal, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Mute", color = SoftTeal, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        if (speechCapabilityLabel.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = speechCapabilityLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Hands-Free Wake Word toggle pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (settings.wakeWordArmed) EmeraldMint.copy(alpha = 0.16f) else GlassContainer,
                        border = BorderStroke(
                            1.dp,
                            if (settings.wakeWordArmed) EmeraldMint.copy(alpha = 0.6f) else HairlineBorder,
                        ),
                        modifier = Modifier
                            .testTag("hands_free_wake_toggle")
                            .clickable { onToggleWakeWord(!settings.wakeWordArmed) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Hearing,
                                contentDescription = null,
                                tint = if (settings.wakeWordArmed) EmeraldMint else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (settings.wakeWordArmed) "Wake Word Armed (Tap to Pause)" else "Enable Hands-Free Wake Word",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (settings.wakeWordArmed) EmeraldMint else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Starter command chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        STARTER_PROMPTS.forEach { prompt ->
                            AssistChip(
                                onClick = { onSubmitCommand(prompt) },
                                label = { Text(prompt, style = MaterialTheme.typography.labelMedium) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = GlassContainer.copy(alpha = 0.85f),
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                ),
                                border = BorderStroke(1.dp, HairlineBorder),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom quick command input bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = commandInput,
                    onValueChange = { commandInput = it },
                    placeholder = { Text("Ask Zuby to operate, code, or reply…") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = GlassContainer,
                        unfocusedContainerColor = GlassContainer.copy(alpha = 0.9f),
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = HairlineBorder,
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = onOpenVoiceDialog,
                            modifier = Modifier.testTag("hud_input_mic_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Dictate with system speech recognition",
                                tint = ElectricCyan,
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (commandInput.isNotBlank()) {
                            onSubmitCommand(commandInput)
                            commandInput = ""
                        }
                    }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hud_command_input"),
                )

                Surface(
                    shape = CircleShape,
                    color = ElectricCyan,
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("hud_send_button")
                        .clickable {
                            if (commandInput.isNotBlank()) {
                                onSubmitCommand(commandInput)
                                commandInput = ""
                            } else {
                                onOrbClick()
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (commandInput.isNotBlank()) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.Mic,
                            contentDescription = if (commandInput.isNotBlank()) "Send command" else "Start voice capture",
                            tint = VoidObsidian,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryConsoleSection(
    messages: List<ConversationMessageEntity>,
    query: String,
    onQueryChange: (String) -> Unit,
    onReplayTts: (String) -> Unit,
    onWipeHistory: () -> Unit,
    onOpenCode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filtered = remember(messages, query) {
        if (query.isBlank()) messages
        else messages.filter { it.content.contains(query, ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search on-device history…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = GlassContainer,
                    unfocusedContainerColor = GlassContainer,
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = HairlineBorder,
                ),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onWipeHistory) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear history", tint = CoralRose)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Your on-device conversation log will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { msg ->
                    val isUser = msg.role == MessageRole.USER.name
                    ZubyGlassCard(
                        borderColor = if (isUser) ElectricCyan.copy(alpha = 0.35f) else HairlineBorder,
                        containerColor = if (isUser) ElectricCyan.copy(alpha = 0.08f) else GlassContainer,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isUser) "YOU" else "ZUBY",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isUser) ElectricCyan else IndigoViolet,
                            )
                            if (!isUser) {
                                EngineBadge(engine = msg.engine, modelId = msg.modelId)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = msg.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (!isUser) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (msg.piiRedacted) {
                                    Text(
                                        text = "PII shielded before cloud call",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldMint,
                                    )
                                } else {
                                    Spacer(modifier = Modifier.width(1.dp))
                                }
                                Row {
                                    if (msg.linkedSnippetId != null) {
                                        IconButton(onClick = onOpenCode) {
                                            Icon(Icons.Rounded.Code, contentDescription = "Open in Code Studio", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(onClick = { onReplayTts(msg.content) }) {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = "Replay voice reply", tint = SoftTeal, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

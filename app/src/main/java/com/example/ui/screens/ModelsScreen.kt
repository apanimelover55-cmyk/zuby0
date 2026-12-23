package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HfModelEntity
import com.example.data.HfTaskType
import com.example.data.ProcessingMode
import com.example.data.ZUBY_LANGUAGES
import com.example.data.ZubySettings
import com.example.ui.components.ZubyGlassCard
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoViolet
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.SoftTeal
import com.example.ui.theme.VoidObsidian
import com.example.ui.theme.WarmAmber

@Composable
fun ModelsScreen(
    settings: ZubySettings,
    hfModels: List<HfModelEntity>,
    hasHfToken: Boolean,
    hfTestStatus: String?,
    voiceStatusLabel: String,
    onUpdateSettings: ((ZubySettings) -> ZubySettings) -> Unit,
    onAddCustomHfModel: (String, String, HfTaskType) -> Unit,
    onDeleteHfModel: (String) -> Unit,
    onTestHfConnection: () -> Unit,
    onTestVoice: () -> Unit,
    onWipeAllData: () -> Unit,
    speechCapabilityLabel: String = "",
    onTestSpeechRecognition: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var customRepo by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }
    var customTask by remember { mutableStateOf(HfTaskType.CHAT) }
    var showToken by remember { mutableStateOf(false) }
    var showWipeConfirm by remember { mutableStateOf(false) }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            containerColor = MidnightSurface,
            title = { Text("Wipe All Local Zuby Data?") },
            text = { Text("This permanently deletes all conversation logs, action audits, saved code snippets, and cached friend messages on this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeConfirm = false
                        onWipeAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralRose, contentColor = VoidObsidian),
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) { Text("Cancel") }
            },
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Models & Privacy",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "AI routing, Hugging Face Router, languages, TTS & local vault",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Processing Mode Selector
        item {
            ZubyGlassCard(borderColor = IndigoViolet.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = IndigoViolet)
                    Text("Active Processing Mode", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                ProcessingMode.entries.forEach { mode ->
                    val selected = settings.processingMode == mode
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) IndigoViolet.copy(alpha = 0.14f) else GlassContainer,
                        border = BorderStroke(1.dp, if (selected) IndigoViolet else HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { onUpdateSettings { it.copy(processingMode = mode) } },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onUpdateSettings { it.copy(processingMode = mode) } },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.label, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hugging Face Hub & Token
        item {
            ZubyGlassCard(borderColor = WarmAmber.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Hub, contentDescription = null, tint = WarmAmber)
                        Text("Hugging Face Router", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = if (hasHfToken) "Token Ready" else "No Token",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasHfToken) EmeraldMint else WarmAmber,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Uses router.huggingface.co with HUGGINGFACE_API_TOKEN from AI Studio Secrets, or an optional local override below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = settings.hfTokenOverride,
                    onValueChange = { value -> onUpdateSettings { it.copy(hfTokenOverride = value) } },
                    label = { Text("Optional local HF token override (hf_…)") },
                    singleLine = true,
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showToken = !showToken }) {
                            Icon(
                                imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showToken) "Hide token" else "Show token",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("hf_token_input"),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onTestHfConnection,
                    modifier = Modifier.fillMaxWidth().testTag("hf_test_button"),
                ) {
                    Text("Test Active Hugging Face Connection")
                }
                if (!hfTestStatus.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = hfTestStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hfTestStatus.startsWith("Connected")) EmeraldMint else WarmAmber,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Select Chat & Coding Models", style = MaterialTheme.typography.labelLarge, color = WarmAmber)
                Spacer(modifier = Modifier.height(6.dp))
                hfModels.forEach { model ->
                    val isChatActive = settings.activeHfChatModel == model.repoId
                    val isCodeActive = settings.activeHfCodeModel == model.repoId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GlassContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isChatActive || isCodeActive) WarmAmber.copy(alpha = 0.65f) else HairlineBorder,
                        ),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(model.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${model.taskType} • ${model.repoId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (model.taskType == HfTaskType.CODE.name || model.taskType == HfTaskType.CHAT.name) {
                                TextButton(
                                    onClick = {
                                        if (model.taskType == HfTaskType.CODE.name) {
                                            onUpdateSettings { it.copy(activeHfCodeModel = model.repoId) }
                                        } else {
                                            onUpdateSettings { it.copy(activeHfChatModel = model.repoId) }
                                        }
                                    },
                                ) {
                                    Text(
                                        text = when {
                                            model.taskType == HfTaskType.CODE.name && isCodeActive -> "Code ✓"
                                            model.taskType == HfTaskType.CHAT.name && isChatActive -> "Chat ✓"
                                            else -> "Use"
                                        },
                                        color = if (isChatActive || isCodeActive) EmeraldMint else ElectricCyan,
                                    )
                                }
                            }
                            if (model.isCustom) {
                                IconButton(onClick = { onDeleteHfModel(model.repoId) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove custom model", tint = CoralRose)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Add Custom Hugging Face Repo", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HfTaskType.entries.forEach { t ->
                        FilterChip(
                            selected = customTask == t,
                            onClick = { customTask = t },
                            label = { Text(t.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = customRepo,
                    onValueChange = { customRepo = it },
                    label = { Text("Repo ID (owner/model-name)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Display label") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (customRepo.isNotBlank()) {
                                onAddCustomHfModel(customRepo, customName, customTask)
                                customRepo = ""
                                customName = ""
                            }
                        },
                    ) {
                        Text("Add")
                    }
                }
            }
        }

        // Multi-language & TTS Voice Studio
        item {
            ZubyGlassCard(borderColor = SoftTeal.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = SoftTeal)
                    Text("Multi-Language & Voice Studio", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = voiceStatusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftTeal,
                )
                if (speechCapabilityLabel.isNotBlank()) {
                    Text(
                        text = "STT: $speechCapabilityLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ZUBY_LANGUAGES.forEach { lang ->
                        FilterChip(
                            selected = settings.languageCode == lang.code,
                            onClick = { onUpdateSettings { it.copy(languageCode = lang.code) } },
                            label = { Text("${lang.label} (${lang.nativeLabel})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SoftTeal.copy(alpha = 0.2f),
                                selectedLabelColor = SoftTeal,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Speech Rate: ${"%.2f".format(settings.ttsRate)}×", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = settings.ttsRate,
                    onValueChange = { v -> onUpdateSettings { it.copy(ttsRate = v) } },
                    valueRange = 0.65f..1.6f,
                )
                Text("Voice Pitch: ${"%.2f".format(settings.ttsPitch)}×", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = settings.ttsPitch,
                    onValueChange = { v -> onUpdateSettings { it.copy(ttsPitch = v) } },
                    valueRange = 0.75f..1.35f,
                )
                ToggleRow(
                    label = "Auto-speak Zuby replies aloud",
                    checked = settings.autoSpeakReplies,
                    onChange = { v -> onUpdateSettings { it.copy(autoSpeakReplies = v) } },
                )
                ToggleRow(
                    label = "Prefer on-device offline speech recognition",
                    checked = settings.preferOfflineSpeech,
                    onChange = { v -> onUpdateSettings { it.copy(preferOfflineSpeech = v) } },
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(onClick = onTestVoice, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Zuby Voice (TTS)")
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onTestSpeechRecognition,
                    modifier = Modifier.fillMaxWidth().testTag("models_test_stt_button"),
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Speech Recognition (STT)")
                }
            }
        }

        // Privacy Vault
        item {
            ZubyGlassCard(borderColor = EmeraldMint.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = EmeraldMint)
                    Text("Privacy Vault & Safety", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(6.dp))
                ToggleRow(
                    label = "Local PII redaction before cloud AI calls",
                    checked = settings.piiRedactionEnabled,
                    onChange = { v -> onUpdateSettings { it.copy(piiRedactionEnabled = v) } },
                )
                ToggleRow(
                    label = "Confirm before sending replies or dialing",
                    checked = settings.confirmBeforeSend,
                    onChange = { v -> onUpdateSettings { it.copy(confirmBeforeSend = v) } },
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showWipeConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralRose),
                    border = BorderStroke(1.dp, CoralRose.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("privacy_wipe_all_button"),
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Wipe All On-Device Data")
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

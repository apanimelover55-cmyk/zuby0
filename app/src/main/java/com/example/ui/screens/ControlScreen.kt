package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActionLogEntity
import com.example.data.WakeWordEntity
import com.example.services.ScreenNodeSnapshot
import com.example.ui.components.PermissionDisclosureDialog
import com.example.ui.components.ZubyGlassCard
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoViolet
import com.example.ui.theme.WarmAmber

private data class QuickControlItem(
    val label: String,
    val icon: ImageVector,
    val actionType: String,
    val target: String = "",
)

private val QUICK_CONTROLS = listOf(
    QuickControlItem("Flashlight", Icons.Rounded.FlashlightOn, "FLASHLIGHT", "toggle"),
    QuickControlItem("Vol Up", Icons.Rounded.VolumeUp, "VOLUME", "up"),
    QuickControlItem("Vol Down", Icons.Rounded.VolumeDown, "VOLUME", "down"),
    QuickControlItem("Mute", Icons.Rounded.VolumeOff, "VOLUME", "mute"),
    QuickControlItem("Back", Icons.AutoMirrored.Rounded.ArrowBack, "GLOBAL_BACK"),
    QuickControlItem("Home", Icons.Rounded.Home, "GLOBAL_HOME"),
    QuickControlItem("Notifs", Icons.Rounded.Notifications, "GLOBAL_NOTIFICATIONS"),
    QuickControlItem("Shot", Icons.Rounded.Screenshot, "GLOBAL_SCREENSHOT"),
    QuickControlItem("Battery", Icons.Rounded.BatteryChargingFull, "BATTERY_STATUS"),
)

@Composable
fun ControlScreen(
    accessibilityConnected: Boolean,
    screenSnapshot: List<ScreenNodeSnapshot>,
    wakeWords: List<WakeWordEntity>,
    wakeWordTestResult: String?,
    actionLogs: List<ActionLogEntity>,
    onOpenAccessibilitySettings: () -> Unit,
    onScanScreen: () -> Unit,
    onQuickAction: (String, String) -> Unit,
    onAddWakeWord: (String, Float) -> Unit,
    onToggleWakeWord: (WakeWordEntity) -> Unit,
    onUpdateSensitivity: (WakeWordEntity, Float) -> Unit,
    onDeleteWakeWord: (Long) -> Unit,
    onTestWakeWord: (String) -> Unit,
    onDictate: (prompt: String, onText: (String) -> Unit) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    var newPhrase by remember { mutableStateOf("") }
    var newSensitivity by remember { mutableStateOf(0.68f) }
    var testSample by remember { mutableStateOf("Hey Zuby turn on flashlight") }

    if (showAccessibilityDisclosure) {
        PermissionDisclosureDialog(
            title = "Enable Zuby Screen Operator",
            body = "Zuby uses Android AccessibilityService strictly when you issue a command to read visible screen labels, tap buttons, type text into focused inputs, scroll, and trigger navigation actions (Back, Home, Recents, Notifications, Screenshot).",
            bulletPoints = listOf(
                "Disabled by default — you stay in complete control.",
                "No silent screen monitoring or background data uploads.",
                "Turn it off anytime from Android Accessibility Settings.",
            ),
            confirmLabel = "Open Accessibility Settings",
            onConfirm = {
                showAccessibilityDisclosure = false
                onOpenAccessibilitySettings()
            },
            onDismiss = { showAccessibilityDisclosure = false },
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
                    text = "Device Control",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Accessibility screen operator, quick actions & custom wake words",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Accessibility Service Card
        item {
            ZubyGlassCard(
                borderColor = if (accessibilityConnected) EmeraldMint.copy(alpha = 0.55f) else ElectricCyan.copy(alpha = 0.4f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessibilityNew,
                            contentDescription = null,
                            tint = if (accessibilityConnected) EmeraldMint else ElectricCyan,
                        )
                        Column {
                            Text(
                                text = if (accessibilityConnected) "Screen Operator Connected" else "Screen Operator Disabled",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = if (accessibilityConnected) {
                                    "Voice tap, type, scroll & read screen active"
                                } else {
                                    "Enable to let Zuby tap, type & read any app screen"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showAccessibilityDisclosure = true },
                        modifier = Modifier.testTag("control_accessibility_button"),
                    ) {
                        Text(if (accessibilityConnected) "Manage" else "Enable")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onScanScreen,
                        enabled = accessibilityConnected,
                        modifier = Modifier.weight(1f).testTag("control_scan_screen_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan Active Screen")
                    }
                }

                if (screenSnapshot.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Visible Elements (tap to trigger):",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        screenSnapshot.take(8).forEach { node ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GlassContainer,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onQuickAction("TAP_TEXT", node.label) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = node.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = node.className,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IndigoViolet,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Controls Grid (3 columns)
        item {
            ZubyGlassCard {
                Text("Quick Mobile Actions", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                QUICK_CONTROLS.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = GlassContainer,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(72.dp)
                                    .clickable { onQuickAction(item.actionType, item.target) },
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(item.icon, contentDescription = item.label, tint = ElectricCyan, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(item.label, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Wake Word Studio
        item {
            ZubyGlassCard(borderColor = EmeraldMint.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Hearing, contentDescription = null, tint = EmeraldMint)
                    Text("Custom Wake Words", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))

                wakeWords.forEach { entry ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "\"${entry.phrase}\"",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (entry.enabled) EmeraldMint else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Sensitivity ${(entry.sensitivity * 100).toInt()}% • ${entry.matchCount} triggers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = entry.enabled,
                                onCheckedChange = { onToggleWakeWord(entry) },
                            )
                            IconButton(onClick = { onDeleteWakeWord(entry.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete wake word", tint = CoralRose)
                            }
                        }
                        Slider(
                            value = entry.sensitivity,
                            onValueChange = { onUpdateSensitivity(entry, it) },
                            valueRange = 0.4f..0.95f,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newPhrase,
                        onValueChange = { newPhrase = it },
                        placeholder = { Text("Add phrase (e.g., Yo Zuby)") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(
                                onClick = { onDictate("Say your custom wake word…") { newPhrase = it } },
                                modifier = Modifier.testTag("wake_word_mic_button"),
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = "Speak new wake word", tint = EmeraldMint)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("wake_word_input"),
                    )
                    Button(
                        onClick = {
                            if (newPhrase.isNotBlank()) {
                                onAddWakeWord(newPhrase, newSensitivity)
                                newPhrase = ""
                            }
                        },
                        modifier = Modifier.testTag("wake_word_add_button"),
                    ) {
                        Text("Add")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = testSample,
                        onValueChange = { testSample = it },
                        label = { Text("Test wake matcher") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    onDictate("Say your wake word + command…") {
                                        testSample = it
                                        onTestWakeWord(it)
                                    }
                                },
                                modifier = Modifier.testTag("wake_test_mic_button"),
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = "Test wake word by voice", tint = ElectricCyan)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = { onTestWakeWord(testSample) }) {
                        Text("Test")
                    }
                }
                if (!wakeWordTestResult.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = wakeWordTestResult,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldMint,
                    )
                }
            }
        }

        // Action Audit Log
        item {
            Text(
                text = "Recent Device Actions (${actionLogs.size})",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (actionLogs.isEmpty()) {
            item {
                Text(
                    text = "Executed actions will be audited here locally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(actionLogs.take(15), key = { it.id }) { log ->
                ZubyGlassCard(
                    borderColor = when (log.status) {
                        "SUCCESS" -> EmeraldMint.copy(alpha = 0.35f)
                        "PERMISSION_NEEDED" -> WarmAmber.copy(alpha = 0.45f)
                        else -> CoralRose.copy(alpha = 0.45f)
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(log.actionType, style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                        Text(
                            log.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = when (log.status) {
                                "SUCCESS" -> EmeraldMint
                                "PERMISSION_NEEDED" -> WarmAmber
                                else -> CoralRose
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(log.detail, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

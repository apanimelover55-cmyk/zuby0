package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CodeSnippetEntity
import com.example.data.ZubySettings
import com.example.ui.components.EngineBadge
import com.example.ui.components.SyntaxCodeCard
import com.example.ui.components.ZubyGlassCard
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.VoidObsidian
import com.example.ui.theme.WarmAmber

private val CODE_LANGUAGES = listOf("Kotlin", "Python", "JavaScript", "TypeScript", "Java", "C++", "SQL", "HTML/CSS", "Bash")
private val CODE_TASKS = listOf("Generate", "Debug", "Explain", "Refactor")

@Composable
fun CodeScreen(
    settings: ZubySettings,
    latestSnippet: CodeSnippetEntity?,
    snippets: List<CodeSnippetEntity>,
    isGenerating: Boolean,
    onGenerateCode: (prompt: String, language: String, taskMode: String) -> Unit,
    onSelectSnippet: (CodeSnippetEntity) -> Unit,
    onDeleteSnippet: (Long) -> Unit,
    onShareCode: (String) -> Unit,
    onExplainAloud: (String) -> Unit,
    onCopiedNotice: () -> Unit,
    onDictate: (prompt: String, onText: (String) -> Unit) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var prompt by remember { mutableStateOf("") }
    var selectedLang by remember { mutableStateOf("Kotlin") }
    var selectedTask by remember { mutableStateOf("Generate") }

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
                    text = "Code Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Powered by ${settings.processingMode.label} · Saved locally on device",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Composer card
        item {
            ZubyGlassCard(borderColor = WarmAmber.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CODE_TASKS.forEach { task ->
                        FilterChip(
                            selected = selectedTask == task,
                            onClick = { selectedTask = task },
                            label = { Text(task) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WarmAmber.copy(alpha = 0.2f),
                                selectedLabelColor = WarmAmber,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CODE_LANGUAGES.forEach { lang ->
                        FilterChip(
                            selected = selectedLang == lang,
                            onClick = { selectedLang = lang },
                            label = { Text(lang) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                selectedLabelColor = ElectricCyan,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text("Describe the code to $selectedTask in $selectedLang…") },
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WarmAmber,
                        unfocusedBorderColor = HairlineBorder,
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = { onDictate("Speak your $selectedLang code prompt…") { prompt = it } },
                            modifier = Modifier.testTag("code_mic_button"),
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Dictate code prompt", tint = WarmAmber)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("code_prompt_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (prompt.isNotBlank()) {
                            onGenerateCode(prompt, selectedLang, selectedTask)
                            prompt = ""
                        }
                    },
                    enabled = !isGenerating,
                    colors = ButtonDefaults.buttonColors(containerColor = WarmAmber, contentColor = VoidObsidian),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("code_generate_button"),
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VoidObsidian)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Writing $selectedLang Code…")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("$selectedTask $selectedLang Code")
                    }
                }
            }
        }

        // Active / Latest code card
        if (latestSnippet != null) {
            item {
                SyntaxCodeCard(
                    snippet = latestSnippet,
                    onCopy = {
                        clipboard.setText(AnnotatedString(latestSnippet.code))
                        onCopiedNotice()
                    },
                    onShare = { onShareCode(latestSnippet.code) },
                    onExplainAloud = { onExplainAloud(latestSnippet.spokenSummary) },
                )
            }
        } else if (snippets.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_code_empty_1798038319584),
                        contentDescription = "Code Studio empty state",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(18.dp)),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Ask Zuby by voice or prompt above to write, debug, or explain code across 9 languages.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        if (snippets.isNotEmpty()) {
            item {
                Text(
                    text = "Saved Snippets (${snippets.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(snippets, key = { it.id }) { snippet ->
                ZubyGlassCard(
                    borderColor = if (latestSnippet?.id == snippet.id) ElectricCyan.copy(alpha = 0.6f) else HairlineBorder,
                    modifier = Modifier.clickable { onSelectSnippet(snippet) },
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
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = WarmAmber)
                            Column {
                                Text(
                                    text = snippet.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(snippet.language, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                    EngineBadge(engine = snippet.engine, modelId = snippet.modelId)
                                }
                            }
                        }
                        IconButton(onClick = { onDeleteSnippet(snippet.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete snippet", tint = CoralRose)
                        }
                    }
                }
            }
        }
    }
}

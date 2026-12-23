package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CodeSnippetEntity
import com.example.data.EngineType
import com.example.data.PendingConfirmation
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.SoftTeal
import com.example.ui.theme.VoidObsidian
import com.example.ui.theme.WarmAmber

@Composable
fun ZubyGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = HairlineBorder,
    containerColor: Color = GlassContainer.copy(alpha = 0.88f),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun EngineBadge(
    engine: String,
    modelId: String = "",
    modifier: Modifier = Modifier,
) {
    val (label, color) = when (engine) {
        EngineType.GEMINI.name -> "Gemini" to IndigoViolet
        EngineType.HUGGING_FACE.name -> "HF Router" to WarmAmber
        else -> "Offline Local" to EmeraldMint
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.42f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(color, shape = RoundedCornerShape(50)),
            )
            Text(
                text = if (modelId.isNotBlank() && engine == EngineType.HUGGING_FACE.name) {
                    modelId.substringAfterLast("/")
                } else {
                    label
                },
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SafetyConfirmationDialog(
    pending: PendingConfirmation,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = WarmAmber,
            )
        },
        title = {
            Text(text = pending.title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Text(
                text = pending.summary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidObsidian),
            ) {
                Text("Confirm & Run")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CoralRose)
            }
        },
    )
}

@Composable
fun PermissionDisclosureDialog(
    title: String,
    body: String,
    bulletPoints: List<String>,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = ElectricCyan,
            )
        },
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                bulletPoints.forEach { bullet ->
                    Text(
                        text = "• $bullet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Not Now")
            }
        },
    )
}

@Composable
fun SyntaxCodeCard(
    snippet: CodeSnippetEntity,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onExplainAloud: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ZubyGlassCard(
        modifier = modifier,
        borderColor = WarmAmber.copy(alpha = 0.35f),
        containerColor = MidnightSurface.copy(alpha = 0.96f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = snippet.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ElectricCyan.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = snippet.language.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    EngineBadge(engine = snippet.engine, modelId = snippet.modelId)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Code box with horizontal scroll
        val lines = snippet.code.lines()
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = VoidObsidian,
            border = BorderStroke(1.dp, HairlineBorder),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp),
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    lines.forEachIndexed { idx, _ ->
                        Text(
                            text = "${idx + 1}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = highlightCode(snippet.code),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
        }

        if (snippet.spokenSummary.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = snippet.spokenSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onExplainAloud) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = "Explain code aloud", tint = SoftTeal)
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy code", tint = ElectricCyan)
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = "Share code", tint = IndigoViolet)
            }
            Icon(
                imageVector = Icons.Rounded.BookmarkBorder,
                contentDescription = "Saved locally",
                tint = EmeraldMint,
                modifier = Modifier.padding(horizontal = 8.dp).size(18.dp),
            )
        }
    }
}

private val CODE_KEYWORDS = setOf(
    "fun", "val", "var", "class", "object", "return", "if", "else", "when", "for", "while",
    "import", "package", "suspend", "private", "public", "override", "data", "def", "async",
    "await", "function", "const", "let", "try", "catch", "true", "false", "null", "SELECT", "FROM", "WHERE",
)

private fun highlightCode(code: String): AnnotatedString = buildAnnotatedString {
    val lines = code.lines()
    lines.forEachIndexed { lineIdx, line ->
        val trimmed = line.trimStart()
        if (trimmed.startsWith("//") || trimmed.startsWith("#") || trimmed.startsWith("--")) {
            withStyle(SpanStyle(color = EmeraldMint.copy(alpha = 0.72f))) {
                append(line)
            }
        } else {
            val tokens = Regex("(\"[^\"]*\"|'[^']*'|\\b[A-Za-z_][A-Za-z0-9_]*\\b|\\d+|[^\\w\\s\"']+|\\s+)").findAll(line)
            for (token in tokens) {
                val value = token.value
                when {
                    value.startsWith("\"") || value.startsWith("'") ->
                        withStyle(SpanStyle(color = WarmAmber)) { append(value) }
                    value in CODE_KEYWORDS ->
                        withStyle(SpanStyle(color = IndigoViolet, fontWeight = FontWeight.Medium)) { append(value) }
                    value.all { it.isDigit() } && value.isNotEmpty() ->
                        withStyle(SpanStyle(color = SoftTeal)) { append(value) }
                    else ->
                        withStyle(SpanStyle(color = Color(0xFFE2E8F0))) { append(value) }
                }
            }
        }
        if (lineIdx < lines.lastIndex) append("\n")
    }
}

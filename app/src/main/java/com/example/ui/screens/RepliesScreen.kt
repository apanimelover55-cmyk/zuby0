package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FriendMessageEntity
import com.example.data.ZubySettings
import com.example.ui.components.PermissionDisclosureDialog
import com.example.ui.components.ZubyGlassCard
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.GlassContainer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoViolet
import com.example.ui.theme.SoftTeal
import com.example.ui.theme.VoidObsidian

@Composable
fun RepliesScreen(
    settings: ZubySettings,
    notificationListenerConnected: Boolean,
    friendMessages: List<FriendMessageEntity>,
    isGeneratingReplies: Boolean,
    onToggleHandsFreeAnnounce: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onDraftFriendChat: (String, String, String) -> Unit,
    onGenerateReplies: (FriendMessageEntity) -> Unit,
    onSendReply: (FriendMessageEntity, String) -> Unit,
    onReadAloud: (String) -> Unit,
    onDeleteMessage: (Long) -> Unit,
    onDictate: (prompt: String, onText: (String) -> Unit) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    var showDisclosure by remember { mutableStateOf(false) }
    var friendName by remember { mutableStateOf("") }
    var contextMsg by remember { mutableStateOf("") }
    var toneHint by remember { mutableStateOf("") }

    if (showDisclosure) {
        PermissionDisclosureDialog(
            title = "Enable Friend Message Replies",
            body = "Zuby uses Android Notification Access strictly to detect incoming messages from messaging apps, read them aloud when hands-free announce is enabled, and trigger direct replies when you confirm.",
            bulletPoints = listOf(
                "Messages are cached strictly on your device in Room storage.",
                "Direct reply tokens stay in memory and are never uploaded.",
                "You can disable Notification Access anytime in Android Settings.",
            ),
            confirmLabel = "Open Settings",
            onConfirm = {
                showDisclosure = false
                onOpenNotificationSettings()
            },
            onDismiss = { showDisclosure = false },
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
                    text = "Friend Replies",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Read incoming chats hands-free & draft tone-matched replies",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Notification Access Status Card
        item {
            ZubyGlassCard(
                borderColor = if (notificationListenerConnected) EmeraldMint.copy(alpha = 0.5f) else SoftTeal.copy(alpha = 0.4f),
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
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (notificationListenerConnected) EmeraldMint else SoftTeal,
                        )
                        Column {
                            Text(
                                text = if (notificationListenerConnected) "Notification Co-Pilot Active" else "Enable Notification Access",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = if (notificationListenerConnected) {
                                    "Listening for WhatsApp, Telegram, Messages & more"
                                } else {
                                    "Optional: auto-capture friend chats & send direct replies"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showDisclosure = true },
                        modifier = Modifier.testTag("replies_enable_notif_button"),
                    ) {
                        Text(if (notificationListenerConnected) "Manage" else "Enable")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Hands-free read incoming messages aloud",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = settings.handsFreeAnnounceMessages,
                        onCheckedChange = onToggleHandsFreeAnnounce,
                        modifier = Modifier.testTag("replies_announce_switch"),
                    )
                }
            }
        }

        // Manual Draft Composer Card
        item {
            ZubyGlassCard(borderColor = ElectricCyan.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Forum, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                    Text(text = "Draft a Chat to a Friend", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = friendName,
                    onValueChange = { friendName = it },
                    label = { Text("Friend's name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = HairlineBorder,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("replies_friend_name_input"),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = contextMsg,
                    onValueChange = { contextMsg = it },
                    label = { Text("What they said or topic to chat about") },
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = HairlineBorder,
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = { onDictate("Speak what your friend said…") { contextMsg = it } },
                            modifier = Modifier.testTag("replies_mic_button"),
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Dictate friend message", tint = SoftTeal)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("replies_context_input"),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = toneHint,
                    onValueChange = { toneHint = it },
                    label = { Text("Optional tone hint (e.g., funny, Telugu, polite)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SoftTeal,
                        unfocusedBorderColor = HairlineBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (friendName.isNotBlank() && contextMsg.isNotBlank()) {
                            onDraftFriendChat(friendName, contextMsg, toneHint)
                            friendName = ""
                            contextMsg = ""
                            toneHint = ""
                        }
                    },
                    enabled = !isGeneratingReplies,
                    colors = ButtonDefaults.buttonColors(containerColor = SoftTeal, contentColor = VoidObsidian),
                    modifier = Modifier.fillMaxWidth().testTag("replies_generate_button"),
                ) {
                    if (isGeneratingReplies) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VoidObsidian)
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Generate 3 Reply Options")
                }
            }
        }

        if (friendMessages.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_replies_empty_1798038341059),
                        contentDescription = "No friend messages yet",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(18.dp)),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Incoming chats or manual drafts will appear here with instant one-tap AI replies.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            items(friendMessages, key = { it.id }) { msg ->
                FriendMessageCard(
                    msg = msg,
                    onGenerate = { onGenerateReplies(msg) },
                    onSendReply = { text -> onSendReply(msg, text) },
                    onReadAloud = { onReadAloud("${msg.senderName} says: ${msg.messageBody}") },
                    onDelete = { onDeleteMessage(msg.id) },
                    onDictate = onDictate,
                )
            }
        }
    }
}

@Composable
private fun FriendMessageCard(
    msg: FriendMessageEntity,
    onGenerate: () -> Unit,
    onSendReply: (String) -> Unit,
    onReadAloud: () -> Unit,
    onDelete: () -> Unit,
    onDictate: (prompt: String, onText: (String) -> Unit) -> Unit = { _, _ -> },
) {
    var customReply by remember(msg.id) { mutableStateOf("") }

    ZubyGlassCard(
        borderColor = if (msg.replied) EmeraldMint.copy(alpha = 0.4f) else HairlineBorder,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = msg.senderName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = msg.appLabel + if (msg.canDirectReply) " • Direct Reply Ready" else " • Share Draft",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (msg.canDirectReply) EmeraldMint else SoftTeal,
                )
            }
            Row {
                IconButton(onClick = onReadAloud) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = "Read message aloud", tint = SoftTeal)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete message", tint = CoralRose)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = msg.messageBody,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        if (msg.replied) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldMint, modifier = Modifier.size(16.dp))
                Text(
                    text = "Sent: \"${msg.sentReplyText}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldMint,
                )
            }
        }

        val suggestions = listOfNotNull(
            msg.suggestionCasual.takeIf { it.isNotBlank() }?.let { "Casual" to it },
            msg.suggestionWarm.takeIf { it.isNotBlank() }?.let { "Warm" to it },
            msg.suggestionShort.takeIf { it.isNotBlank() }?.let { "Short" to it },
        )

        Spacer(modifier = Modifier.height(10.dp))
        if (suggestions.isEmpty()) {
            OutlinedButton(onClick = onGenerate, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Suggest Replies")
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                suggestions.forEach { (tone, reply) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GlassContainer.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, IndigoViolet.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSendReply(reply) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tone.uppercase(), style = MaterialTheme.typography.labelSmall, color = IndigoViolet)
                                Text(reply, style = MaterialTheme.typography.bodyMedium)
                            }
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send this reply",
                                tint = SoftTeal,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = customReply,
                onValueChange = { customReply = it },
                placeholder = { Text("Write custom reply…") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    IconButton(
                        onClick = { onDictate("Speak your reply to ${msg.senderName}…") { customReply = it } },
                        modifier = Modifier.testTag("reply_custom_mic_button"),
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Speak reply", tint = SoftTeal)
                    }
                },
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    if (customReply.isNotBlank()) {
                        onSendReply(customReply)
                        customReply = ""
                    }
                },
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send custom reply", tint = ElectricCyan)
            }
        }
    }
}

package com.example.services

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

data class CapturedChatNotification(
    val notificationKey: String,
    val appPackage: String,
    val appLabel: String,
    val senderName: String,
    val messageBody: String,
    val timestamp: Long,
    val canDirectReply: Boolean,
)

private data class ReplyActionHandle(
    val pendingIntent: PendingIntent,
    val remoteInput: RemoteInput,
)

class ZubyNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
    }

    override fun onListenerDisconnected() {
        _isConnected.value = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName == packageName) return
        val notif = sbn.notification ?: return
        if (notif.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val category = notif.category
        val isLikelyChat = category == Notification.CATEGORY_MESSAGE ||
            category == Notification.CATEGORY_SOCIAL ||
            sbn.packageName in KNOWN_CHAT_PACKAGES

        if (!isLikelyChat) return

        val extras = notif.extras ?: return
        val sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val body = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            ?.ifBlank { extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim() }
            .orEmpty()

        if (sender.isEmpty() || body.isEmpty()) return

        val replyHandle = extractReplyHandle(notif)
        if (replyHandle != null) {
            replyHandles[sbn.key] = replyHandle
        }

        val appLabel = try {
            val info = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            sbn.packageName.substringAfterLast(".")
        }

        _incomingMessages.tryEmit(
            CapturedChatNotification(
                notificationKey = sbn.key,
                appPackage = sbn.packageName,
                appLabel = appLabel,
                senderName = sender,
                messageBody = body,
                timestamp = sbn.postTime,
                canDirectReply = replyHandle != null,
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.key?.let { replyHandles.remove(it) }
    }

    private fun extractReplyHandle(notification: Notification): ReplyActionHandle? {
        val actions = notification.actions ?: return null
        for (action in actions) {
            val remoteInputs = action.remoteInputs ?: continue
            val input = remoteInputs.firstOrNull { it.allowFreeFormInput } ?: continue
            val pendingIntent = action.actionIntent ?: continue
            return ReplyActionHandle(pendingIntent, input)
        }
        return null
    }

    companion object {
        private val KNOWN_CHAT_PACKAGES = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "org.telegram.messenger",
            "com.google.android.apps.messaging",
            "com.instagram.android",
            "com.facebook.orca",
            "com.discord",
            "com.snapchat.android",
            "com.slack",
            "org.thoughtcrime.securesms",
        )

        private val replyHandles = ConcurrentHashMap<String, ReplyActionHandle>()

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _incomingMessages = MutableSharedFlow<CapturedChatNotification>(extraBufferCapacity = 24)
        val incomingMessages: SharedFlow<CapturedChatNotification> = _incomingMessages.asSharedFlow()

        fun sendDirectReply(notificationKey: String, replyText: String): Boolean {
            val handle = replyHandles[notificationKey] ?: return false
            return try {
                val intent = Intent()
                val bundle = Bundle().apply {
                    putCharSequence(handle.remoteInput.resultKey, replyText)
                }
                RemoteInput.addResultsToIntent(arrayOf(handle.remoteInput), intent, bundle)
                handle.pendingIntent.send(null, 0, intent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}

package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class EngineType(val displayName: String) {
    GEMINI("Gemini"),
    HUGGING_FACE("Hugging Face"),
    OFFLINE_LOCAL("Offline Local"),
}

enum class ProcessingMode(val label: String, val description: String) {
    AUTO_HYBRID("Auto Hybrid", "Local commands first, Gemini for reasoning & code"),
    GEMINI_CLOUD("Gemini Cloud", "All conversations, coding & plans via Firebase AI"),
    HUGGING_FACE("Hugging Face", "Open-weight & coder models via HF Router"),
    OFFLINE_ONLY("Offline Privacy", "100% on-device speech, wake word & local commands"),
}

enum class OrbState(val statusLabel: String) {
    IDLE("Ready"),
    ARMED("Wake Armed"),
    LISTENING("Listening…"),
    THINKING("Thinking…"),
    SPEAKING("Speaking…"),
    OPERATING("Operating…"),
    CODING("Writing Code…"),
    ERROR("Needs Attention"),
}

enum class MessageRole { USER, ASSISTANT, ACTION }

enum class HfTaskType(val label: String) {
    CHAT("Chat"),
    CODE("Code"),
    SUMMARIZE("Summarize"),
    TRANSLATE("Translate"),
}

data class SupportedLanguage(
    val code: String,
    val label: String,
    val nativeLabel: String,
)

val ZUBY_LANGUAGES = listOf(
    SupportedLanguage("en-US", "English", "English (US)"),
    SupportedLanguage("es-ES", "Spanish", "Español"),
    SupportedLanguage("hi-IN", "Hindi", "हिन्दी"),
    SupportedLanguage("te-IN", "Telugu", "తెలుగు"),
    SupportedLanguage("ta-IN", "Tamil", "தமிழ்"),
    SupportedLanguage("fr-FR", "French", "Français"),
    SupportedLanguage("de-DE", "German", "Deutsch"),
    SupportedLanguage("pt-BR", "Portuguese", "Português"),
    SupportedLanguage("ja-JP", "Japanese", "日本語"),
    SupportedLanguage("ko-KR", "Korean", "한국어"),
    SupportedLanguage("zh-CN", "Mandarin", "中文"),
    SupportedLanguage("ar-SA", "Arabic", "العربية"),
)

@Entity(tableName = "conversation_messages")
data class ConversationMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val role: String,
    val content: String,
    val engine: String,
    val modelId: String = "",
    val languageCode: String = "en-US",
    val piiRedacted: Boolean = false,
    val linkedSnippetId: Long? = null,
    val actionStatus: String? = null,
)

@Entity(tableName = "action_logs")
data class ActionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val stepIndex: Int = 0,
    val actionType: String,
    val target: String,
    val extra: String = "",
    val status: String,
    val detail: String,
)

@Entity(tableName = "code_snippets")
data class CodeSnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val language: String,
    val code: String,
    val spokenSummary: String,
    val promptOrigin: String,
    val engine: String,
    val modelId: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "friend_messages")
data class FriendMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val notificationKey: String,
    val appPackage: String,
    val appLabel: String,
    val senderName: String,
    val messageBody: String,
    val timestamp: Long = System.currentTimeMillis(),
    val canDirectReply: Boolean = false,
    val suggestionCasual: String = "",
    val suggestionWarm: String = "",
    val suggestionShort: String = "",
    val replied: Boolean = false,
    val sentReplyText: String = "",
)

@Entity(tableName = "wake_words")
data class WakeWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val phrase: String,
    val languageCode: String = "en-US",
    val sensitivity: Float = 0.65f,
    val enabled: Boolean = true,
    val matchCount: Int = 0,
)

@Entity(tableName = "hf_models")
data class HfModelEntity(
    @PrimaryKey val repoId: String,
    val displayName: String,
    val taskType: String,
    val description: String,
    val isCustom: Boolean = false,
)

data class OperatorStep(
    val actionType: String,
    val target: String = "",
    val extra: String = "",
)

data class PendingConfirmation(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val summary: String,
    val steps: List<OperatorStep> = emptyList(),
    val replyTarget: FriendMessageEntity? = null,
    val replyText: String? = null,
)

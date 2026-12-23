package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ZubySettings(
    val processingMode: ProcessingMode = ProcessingMode.AUTO_HYBRID,
    val languageCode: String = "en-US",
    val ttsRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val autoSpeakReplies: Boolean = true,
    val preferOfflineSpeech: Boolean = true,
    val piiRedactionEnabled: Boolean = true,
    val confirmBeforeSend: Boolean = true,
    val handsFreeAnnounceMessages: Boolean = false,
    val wakeWordArmed: Boolean = false,
    val activeHfChatModel: String = "Qwen/Qwen2.5-7B-Instruct",
    val activeHfCodeModel: String = "Qwen/Qwen2.5-Coder-7B-Instruct",
    val hfTokenOverride: String = "",
)

class ZubyPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("zuby_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<ZubySettings> = _settings.asStateFlow()

    private fun load(): ZubySettings {
        val modeName = prefs.getString(KEY_MODE, ProcessingMode.AUTO_HYBRID.name)
        val mode = ProcessingMode.entries.firstOrNull { it.name == modeName }
            ?: ProcessingMode.AUTO_HYBRID
        return ZubySettings(
            processingMode = mode,
            languageCode = prefs.getString(KEY_LANG, "en-US") ?: "en-US",
            ttsRate = prefs.getFloat(KEY_TTS_RATE, 1.0f),
            ttsPitch = prefs.getFloat(KEY_TTS_PITCH, 1.0f),
            autoSpeakReplies = prefs.getBoolean(KEY_AUTO_SPEAK, true),
            preferOfflineSpeech = prefs.getBoolean(KEY_OFFLINE_STT, true),
            piiRedactionEnabled = prefs.getBoolean(KEY_PII_REDACT, true),
            confirmBeforeSend = prefs.getBoolean(KEY_CONFIRM_SEND, true),
            handsFreeAnnounceMessages = prefs.getBoolean(KEY_ANNOUNCE_MSGS, false),
            wakeWordArmed = prefs.getBoolean(KEY_WAKE_ARMED, false),
            activeHfChatModel = prefs.getString(KEY_HF_CHAT, "Qwen/Qwen2.5-7B-Instruct")
                ?: "Qwen/Qwen2.5-7B-Instruct",
            activeHfCodeModel = prefs.getString(KEY_HF_CODE, "Qwen/Qwen2.5-Coder-7B-Instruct")
                ?: "Qwen/Qwen2.5-Coder-7B-Instruct",
            hfTokenOverride = prefs.getString(KEY_HF_TOKEN, "") ?: "",
        )
    }

    fun update(transform: (ZubySettings) -> ZubySettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_MODE, next.processingMode.name)
            .putString(KEY_LANG, next.languageCode)
            .putFloat(KEY_TTS_RATE, next.ttsRate)
            .putFloat(KEY_TTS_PITCH, next.ttsPitch)
            .putBoolean(KEY_AUTO_SPEAK, next.autoSpeakReplies)
            .putBoolean(KEY_OFFLINE_STT, next.preferOfflineSpeech)
            .putBoolean(KEY_PII_REDACT, next.piiRedactionEnabled)
            .putBoolean(KEY_CONFIRM_SEND, next.confirmBeforeSend)
            .putBoolean(KEY_ANNOUNCE_MSGS, next.handsFreeAnnounceMessages)
            .putBoolean(KEY_WAKE_ARMED, next.wakeWordArmed)
            .putString(KEY_HF_CHAT, next.activeHfChatModel)
            .putString(KEY_HF_CODE, next.activeHfCodeModel)
            .putString(KEY_HF_TOKEN, next.hfTokenOverride)
            .apply()
    }

    companion object {
        private const val KEY_MODE = "processing_mode"
        private const val KEY_LANG = "language_code"
        private const val KEY_TTS_RATE = "tts_rate"
        private const val KEY_TTS_PITCH = "tts_pitch"
        private const val KEY_AUTO_SPEAK = "auto_speak"
        private const val KEY_OFFLINE_STT = "offline_stt"
        private const val KEY_PII_REDACT = "pii_redact"
        private const val KEY_CONFIRM_SEND = "confirm_send"
        private const val KEY_ANNOUNCE_MSGS = "announce_msgs"
        private const val KEY_WAKE_ARMED = "wake_armed"
        private const val KEY_HF_CHAT = "hf_chat_model"
        private const val KEY_HF_CODE = "hf_code_model"
        private const val KEY_HF_TOKEN = "hf_token_override"
    }
}

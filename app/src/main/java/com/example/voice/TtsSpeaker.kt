package com.example.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "TtsSpeaker"

class TtsSpeaker(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _activeLocaleStatus = MutableStateFlow("Initializing voice…")
    val activeLocaleStatus: StateFlow<String> = _activeLocaleStatus.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _isSpeaking.value = false
                }
            })
            _activeLocaleStatus.value = "Voice ready"
        } else {
            Log.e(TAG, "TTS initialization failed with status=$status")
            _activeLocaleStatus.value = "TTS unavailable"
        }
    }

    fun speak(text: String, languageCode: String, rate: Float = 1.0f, pitch: Float = 1.0f) {
        val engine = tts ?: return
        if (!isReady || text.isBlank()) return

        val locale = Locale.forLanguageTag(languageCode)
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
            _activeLocaleStatus.value = "Using English fallback voice"
        } else {
            _activeLocaleStatus.value = "Voice: ${locale.displayName}"
        }

        engine.setSpeechRate(rate.coerceIn(0.6f, 1.8f))
        engine.setPitch(pitch.coerceIn(0.7f, 1.4f))

        val cleanText = text.replace(Regex("[`*_#]"), "").take(3800)
        val utteranceId = UUID.randomUUID().toString()
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
        _isSpeaking.value = false
    }
}

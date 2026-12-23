package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "SpeechEngine"

data class SpeechCapability(
    val onDeviceAvailable: Boolean,
    val systemServiceAvailable: Boolean,
) {
    val anyAvailable: Boolean get() = onDeviceAvailable || systemServiceAvailable

    val summary: String
        get() = when {
            onDeviceAvailable && systemServiceAvailable -> "On-device offline & cloud speech ready"
            onDeviceAvailable -> "On-device offline speech ready"
            systemServiceAvailable -> "System speech recognition ready"
            else -> "Inline service unavailable — use Voice Dialog"
        }
}

class SpeechEngine(
    private val context: Context,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit,
    private val onError: (String, Int) -> Unit,
) {
    private var recognizer: SpeechRecognizer? = null
    private var didFallbackToOnlineThisSession = false
    private var activeLanguageCode: String = "en-US"

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _usingOfflineRecognizer = MutableStateFlow(false)
    val usingOfflineRecognizer: StateFlow<Boolean> = _usingOfflineRecognizer.asStateFlow()

    fun checkCapability(): SpeechCapability {
        val onDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)
        val systemService = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
        return SpeechCapability(onDeviceAvailable = onDevice, systemServiceAvailable = systemService)
    }

    fun isAvailable(): Boolean = checkCapability().anyAvailable

    fun startListening(languageCode: String, preferOffline: Boolean) {
        didFallbackToOnlineThisSession = false
        activeLanguageCode = languageCode
        startInternal(languageCode = languageCode, preferOffline = preferOffline)
    }

    private fun startInternal(languageCode: String, preferOffline: Boolean) {
        stopListening()

        val capability = checkCapability()
        val useOnDevice = preferOffline && capability.onDeviceAvailable

        val created = try {
            if (useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                _usingOfflineRecognizer.value = true
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else if (capability.systemServiceAvailable) {
                _usingOfflineRecognizer.value = false
                SpeechRecognizer.createSpeechRecognizer(context)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create SpeechRecognizer", e)
            null
        }

        if (created == null) {
            _isListening.value = false
            onError(
                "Inline speech service unavailable. Tap \"Voice Dialog\" to use system speech recognition.",
                SpeechRecognizer.ERROR_CLIENT,
            )
            return
        }

        created.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _rmsLevel.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                _rmsLevel.value = 0f
            }

            override fun onError(error: Int) {
                val shouldRetryOnline = _usingOfflineRecognizer.value &&
                    !didFallbackToOnlineThisSession &&
                    capability.systemServiceAvailable &&
                    error in setOf(
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
                        SpeechRecognizer.ERROR_CLIENT,
                        SpeechRecognizer.ERROR_SERVER,
                        SpeechRecognizer.ERROR_NETWORK,
                    )

                if (shouldRetryOnline) {
                    Log.w(TAG, "On-device speech failed (code=$error); retrying with system SpeechRecognizer")
                    didFallbackToOnlineThisSession = true
                    startInternal(languageCode = activeLanguageCode, preferOffline = false)
                    return
                }

                _isListening.value = false
                _rmsLevel.value = 0f
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                    SpeechRecognizer.ERROR_CLIENT -> "Speech client unavailable. Try Voice Dialog."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                    SpeechRecognizer.ERROR_NETWORK -> "Network unavailable for online speech."
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech network timeout."
                    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Try speaking again."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer is busy. Tap again in a moment."
                    SpeechRecognizer.ERROR_SERVER -> "Speech server error."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "Offline pack missing for this language."
                    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "Language pack currently unavailable."
                    else -> "Speech recognition error ($error)."
                }
                onError(msg, error)
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                _rmsLevel.value = 0f
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull().orEmpty().trim()
                if (text.isNotEmpty()) {
                    onFinalResult(text)
                } else {
                    onError("Didn't catch that. Try speaking again.", SpeechRecognizer.ERROR_NO_MATCH)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull().orEmpty()
                if (text.isNotBlank()) onPartialResult(text)
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        recognizer = created

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageCode)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline && !didFallbackToOnlineThisSession)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }

        try {
            created.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "startListening failed", e)
            _isListening.value = false
            onError(
                e.localizedMessage ?: "Could not start inline speech recognition. Try Voice Dialog.",
                SpeechRecognizer.ERROR_CLIENT,
            )
        }
    }

    fun stopListening() {
        try {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    fun release() = stopListening()

    companion object {
        fun buildSystemSpeechIntent(
            languageCode: String,
            preferOffline: Boolean,
            prompt: String = "Speak to Zuby…",
        ): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageCode)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
    }
}

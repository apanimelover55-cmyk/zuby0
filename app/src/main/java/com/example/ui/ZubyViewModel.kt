package com.example.ui

import android.app.Application
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiAiService
import com.example.ai.HuggingFaceClient
import com.example.ai.LocalCommandParser
import com.example.ai.LocalPiiRedactor
import com.example.data.ActionLogEntity
import com.example.data.CodeSnippetEntity
import com.example.data.ConversationMessageEntity
import com.example.data.EngineType
import com.example.data.FriendMessageEntity
import com.example.data.HfModelEntity
import com.example.data.HfTaskType
import com.example.data.MessageRole
import com.example.data.OperatorStep
import com.example.data.OrbState
import com.example.data.PendingConfirmation
import com.example.data.ProcessingMode
import com.example.data.WakeWordEntity
import com.example.data.ZUBY_LANGUAGES
import com.example.data.ZubyDatabase
import com.example.data.ZubyPreferences
import com.example.data.ZubyRepository
import com.example.data.ZubySettings
import com.example.services.DeviceActionExecutor
import com.example.services.ScreenNodeSnapshot
import com.example.services.ZubyAccessibilityService
import com.example.services.ZubyNotificationListenerService
import com.example.services.ZubyWakeWordService
import com.example.voice.SpeechEngine
import com.example.voice.TtsSpeaker
import com.example.voice.WakeWordMatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ZubyViewModel"

class ZubyViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ZubyDatabase.getInstance(application)
    private val preferences = ZubyPreferences(application)
    private val repository = ZubyRepository(database, preferences)
    private val geminiService = GeminiAiService()
    private val hfClient = HuggingFaceClient()
    private val executor = DeviceActionExecutor(application)
    private val ttsSpeaker = TtsSpeaker(application)

    private val speechEngine = SpeechEngine(
        context = application,
        onPartialResult = { partial -> _liveTranscript.value = partial },
        onFinalResult = { finalText -> handleSpeechFinal(finalText) },
        onError = { msg, code -> handleSpeechError(msg, code) },
    )

    val settings: StateFlow<ZubySettings> = repository.settings

    val messages: StateFlow<List<ConversationMessageEntity>> = repository.messages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val actionLogs: StateFlow<List<ActionLogEntity>> = repository.actionLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val codeSnippets: StateFlow<List<CodeSnippetEntity>> = repository.codeSnippets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val friendMessages: StateFlow<List<FriendMessageEntity>> = repository.friendMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wakeWords: StateFlow<List<WakeWordEntity>> = repository.wakeWords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hfModels: StateFlow<List<HfModelEntity>> = repository.hfModels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accessibilityConnected: StateFlow<Boolean> = ZubyAccessibilityService.isConnected
    val notificationListenerConnected: StateFlow<Boolean> = ZubyNotificationListenerService.isConnected
    val screenSnapshot: StateFlow<List<ScreenNodeSnapshot>> = ZubyAccessibilityService.lastSnapshot
    val rmsLevel: StateFlow<Float> = speechEngine.rmsLevel
    val isSpeaking: StateFlow<Boolean> = ttsSpeaker.isSpeaking
    val usingOfflineRecognizer: StateFlow<Boolean> = speechEngine.usingOfflineRecognizer
    val voiceStatusLabel: StateFlow<String> = ttsSpeaker.activeLocaleStatus

    private val _speechCapabilityLabel = MutableStateFlow(speechEngine.checkCapability().summary)
    val speechCapabilityLabel: StateFlow<String> = _speechCapabilityLabel.asStateFlow()

    private val _isDictatingForField = MutableStateFlow(false)
    val isDictatingForField: StateFlow<Boolean> = _isDictatingForField.asStateFlow()

    private var fieldDictationCallback: ((String) -> Unit)? = null

    private val _orbState = MutableStateFlow(OrbState.IDLE)
    val orbState: StateFlow<OrbState> = _orbState.asStateFlow()

    private val _activeEngine = MutableStateFlow(EngineType.GEMINI)
    val activeEngine: StateFlow<EngineType> = _activeEngine.asStateFlow()

    private val _liveTranscript = MutableStateFlow("")
    val liveTranscript: StateFlow<String> = _liveTranscript.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _latestGeneratedCode = MutableStateFlow<CodeSnippetEntity?>(null)
    val latestGeneratedCode: StateFlow<CodeSnippetEntity?> = _latestGeneratedCode.asStateFlow()

    private val _isGeneratingCode = MutableStateFlow(false)
    val isGeneratingCode: StateFlow<Boolean> = _isGeneratingCode.asStateFlow()

    private val _isGeneratingReplies = MutableStateFlow(false)
    val isGeneratingReplies: StateFlow<Boolean> = _isGeneratingReplies.asStateFlow()

    private val _hfTestStatus = MutableStateFlow<String?>(null)
    val hfTestStatus: StateFlow<String?> = _hfTestStatus.asStateFlow()

    private val _wakeWordTestResult = MutableStateFlow<String?>(null)
    val wakeWordTestResult: StateFlow<String?> = _wakeWordTestResult.asStateFlow()

    private var awaitWakeWordOnly = false

    val hasHfToken: StateFlow<Boolean> = combine(settings) { array ->
        hfClient.hasConfiguredToken(array[0].hfTokenOverride)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), hfClient.hasConfiguredToken(""))

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            ttsSpeaker.isSpeaking.collect { speaking ->
                if (speaking && _orbState.value == OrbState.IDLE) {
                    _orbState.value = OrbState.SPEAKING
                } else if (!speaking && _orbState.value == OrbState.SPEAKING) {
                    _orbState.value = if (settings.value.wakeWordArmed) OrbState.ARMED else OrbState.IDLE
                }
            }
        }
        viewModelScope.launch {
            ZubyNotificationListenerService.incomingMessages.collect { incoming ->
                val entity = FriendMessageEntity(
                    notificationKey = incoming.notificationKey,
                    appPackage = incoming.appPackage,
                    appLabel = incoming.appLabel,
                    senderName = incoming.senderName,
                    messageBody = incoming.messageBody,
                    timestamp = incoming.timestamp,
                    canDirectReply = incoming.canDirectReply,
                )
                val insertedId = repository.addFriendMessage(entity)
                val saved = entity.copy(id = insertedId)
                if (settings.value.handsFreeAnnounceMessages) {
                    ttsSpeaker.speak(
                        "New message from ${saved.senderName}: ${saved.messageBody}",
                        settings.value.languageCode,
                        settings.value.ttsRate,
                        settings.value.ttsPitch,
                    )
                }
                generateRepliesFor(saved)
            }
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun buildSystemSpeechIntent(prompt: String = "Speak to Zuby…") =
        SpeechEngine.buildSystemSpeechIntent(
            languageCode = settings.value.languageCode,
            preferOffline = settings.value.preferOfflineSpeech,
            prompt = prompt,
        )

    fun refreshSpeechCapability() {
        _speechCapabilityLabel.value = speechEngine.checkCapability().summary
    }

    fun startVoiceCapture(wakeWordMode: Boolean = false) {
        if (ttsSpeaker.isSpeaking.value) ttsSpeaker.stop()
        fieldDictationCallback = null
        _isDictatingForField.value = false
        awaitWakeWordOnly = wakeWordMode
        _statusBanner.value = null
        _liveTranscript.value = if (wakeWordMode) "Listening for wake word…" else ""
        _orbState.value = if (wakeWordMode) OrbState.ARMED else OrbState.LISTENING
        speechEngine.startListening(
            languageCode = settings.value.languageCode,
            preferOffline = settings.value.preferOfflineSpeech,
        )
    }

    fun startFieldDictation(onResult: (String) -> Unit) {
        if (ttsSpeaker.isSpeaking.value) ttsSpeaker.stop()
        awaitWakeWordOnly = false
        fieldDictationCallback = onResult
        _isDictatingForField.value = true
        _statusBanner.value = null
        _liveTranscript.value = "Listening for dictation…"
        _orbState.value = OrbState.LISTENING
        speechEngine.startListening(
            languageCode = settings.value.languageCode,
            preferOffline = settings.value.preferOfflineSpeech,
        )
    }

    fun queueExternalDictation(onResult: (String) -> Unit) {
        fieldDictationCallback = onResult
    }

    fun handleSystemSpeechResult(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        _liveTranscript.value = cleaned
        val fieldCb = fieldDictationCallback
        fieldDictationCallback = null
        _isDictatingForField.value = false
        if (fieldCb != null) {
            fieldCb(cleaned)
            _snackbarMessage.value = "Speech captured: \"$cleaned\""
            _orbState.value = if (settings.value.wakeWordArmed) OrbState.ARMED else OrbState.IDLE
        } else {
            submitPrompt(cleaned)
        }
    }

    fun stopVoiceCapture() {
        awaitWakeWordOnly = false
        fieldDictationCallback = null
        _isDictatingForField.value = false
        speechEngine.stopListening()
        _orbState.value = if (settings.value.wakeWordArmed) OrbState.ARMED else OrbState.IDLE
    }

    fun toggleHandsFreeWakeWord(enable: Boolean) {
        repository.updateSettings { it.copy(wakeWordArmed = enable) }
        val app = getApplication<Application>()
        if (enable) {
            ZubyWakeWordService.start(app)
            _orbState.value = OrbState.ARMED
            _snackbarMessage.value = "Hands-free wake word mode enabled."
            startVoiceCapture(wakeWordMode = true)
        } else {
            ZubyWakeWordService.stop(app)
            stopVoiceCapture()
            _snackbarMessage.value = "Hands-free wake word mode paused."
        }
    }

    private fun handleSpeechFinal(finalText: String) {
        _liveTranscript.value = finalText
        val fieldCb = fieldDictationCallback
        if (fieldCb != null) {
            fieldDictationCallback = null
            _isDictatingForField.value = false
            fieldCb(finalText)
            _snackbarMessage.value = "Captured: \"$finalText\""
            _orbState.value = if (settings.value.wakeWordArmed) OrbState.ARMED else OrbState.IDLE
            return
        }
        if (awaitWakeWordOnly && settings.value.wakeWordArmed) {
            val match = WakeWordMatcher.match(finalText, wakeWords.value)
            if (match != null) {
                viewModelScope.launch {
                    repository.updateWakeWord(match.wakeWord.copy(matchCount = match.wakeWord.matchCount + 1))
                }
                if (match.trailingCommand.isNotBlank()) {
                    awaitWakeWordOnly = false
                    submitPrompt(match.trailingCommand)
                } else {
                    _snackbarMessage.value = "Wake word \"${match.wakeWord.phrase}\" detected!"
                    ttsSpeaker.speak("Listening", settings.value.languageCode, settings.value.ttsRate, settings.value.ttsPitch)
                    viewModelScope.launch {
                        delay(600)
                        startVoiceCapture(wakeWordMode = false)
                    }
                }
            } else {
                // Re-arm listener gently
                viewModelScope.launch {
                    delay(450)
                    if (settings.value.wakeWordArmed && awaitWakeWordOnly) {
                        startVoiceCapture(wakeWordMode = true)
                    }
                }
            }
            return
        }
        submitPrompt(finalText)
    }

    private fun handleSpeechError(message: String, errorCode: Int) {
        fieldDictationCallback = null
        _isDictatingForField.value = false
        if (settings.value.wakeWordArmed && awaitWakeWordOnly &&
            (errorCode == SpeechRecognizer.ERROR_NO_MATCH || errorCode == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
        ) {
            viewModelScope.launch {
                delay(500)
                if (settings.value.wakeWordArmed && awaitWakeWordOnly) {
                    startVoiceCapture(wakeWordMode = true)
                }
            }
            return
        }
        _statusBanner.value = message
        _orbState.value = OrbState.ERROR
        viewModelScope.launch {
            delay(2000)
            if (_orbState.value == OrbState.ERROR) {
                _orbState.value = if (settings.value.wakeWordArmed) OrbState.ARMED else OrbState.IDLE
            }
        }
    }

    fun submitPrompt(rawInput: String) {
        val text = rawInput.trim()
        if (text.isEmpty()) return
        val currentSettings = settings.value
        val languageName = ZUBY_LANGUAGES.firstOrNull { it.code == currentSettings.languageCode }?.label ?: "English"

        viewModelScope.launch {
            _statusBanner.value = null
            _liveTranscript.value = text

            repository.addMessage(
                ConversationMessageEntity(
                    role = MessageRole.USER.name,
                    content = text,
                    engine = EngineType.OFFLINE_LOCAL.name,
                    languageCode = currentSettings.languageCode,
                )
            )

            // 1. Check fast local device commands in AUTO_HYBRID or OFFLINE_ONLY
            if (currentSettings.processingMode == ProcessingMode.AUTO_HYBRID ||
                currentSettings.processingMode == ProcessingMode.OFFLINE_ONLY
            ) {
                val local = LocalCommandParser.parse(text)
                if (local != null) {
                    _activeEngine.value = EngineType.OFFLINE_LOCAL
                    handlePlannedOutcome(
                        replyText = local.reply,
                        steps = local.steps,
                        needsConfirmation = false,
                        engine = EngineType.OFFLINE_LOCAL,
                        modelId = "local-parser",
                        piiRedacted = false,
                        linkedSnippetId = null,
                    )
                    return@launch
                }
                if (currentSettings.processingMode == ProcessingMode.OFFLINE_ONLY) {
                    _activeEngine.value = EngineType.OFFLINE_LOCAL
                    val reply = "Offline Privacy mode is active. I can control flashlight, volume, alarms, timers, apps, navigation, screen reading, and time locally. Switch to Auto Hybrid, Gemini, or Hugging Face for open conversations and code."
                    recordAndSpeak(reply, EngineType.OFFLINE_LOCAL, "local-privacy", false)
                    return@launch
                }
            }

            // 2. Apply local PII redaction before cloud calls
            val redaction = LocalPiiRedactor.redact(text, currentSettings.piiRedactionEnabled)

            // 3. Route to Hugging Face or Gemini
            if (currentSettings.processingMode == ProcessingMode.HUGGING_FACE) {
                runHuggingFaceChat(redaction.sanitizedText, languageName, redaction.wasRedacted)
            } else {
                runGeminiAgent(redaction.sanitizedText, languageName, redaction.wasRedacted)
            }
        }
    }

    private suspend fun runGeminiAgent(
        prompt: String,
        languageName: String,
        piiRedacted: Boolean,
    ) {
        _activeEngine.value = EngineType.GEMINI
        _orbState.value = OrbState.THINKING
        try {
            val screenSummary = ZubyAccessibilityService.instance
                ?.captureScreenSnapshot(25)
                ?.joinToString(", ") { it.label }
                .orEmpty()

            val recentContext = messages.value.takeLast(6).joinToString(" | ") {
                "${it.role}: ${it.content.take(120)}"
            }

            val plan = geminiService.planAgentRequest(
                userPrompt = prompt,
                languageName = languageName,
                screenSummary = screenSummary,
                recentMessagesContext = recentContext,
            )

            var snippetId: Long? = null
            if (plan.intentType == "CODE" && !plan.codeContent.isNullOrBlank()) {
                _orbState.value = OrbState.CODING
                val snippet = CodeSnippetEntity(
                    title = plan.codeTitle ?: "Zuby Code Snippet",
                    language = plan.codeLanguage ?: "Kotlin",
                    code = plan.codeContent,
                    spokenSummary = plan.spokenSummary ?: plan.replyText,
                    promptOrigin = prompt,
                    engine = EngineType.GEMINI.name,
                    modelId = plan.modelUsed,
                )
                snippetId = repository.saveSnippet(snippet)
                _latestGeneratedCode.value = snippet.copy(id = snippetId)
            }

            val spokenReply = plan.spokenSummary?.takeIf { plan.intentType == "CODE" } ?: plan.replyText
            handlePlannedOutcome(
                replyText = spokenReply.ifBlank { "Done." },
                steps = plan.actionSteps,
                needsConfirmation = plan.needsConfirmation && settings.value.confirmBeforeSend,
                engine = EngineType.GEMINI,
                modelId = plan.modelUsed,
                piiRedacted = piiRedacted,
                linkedSnippetId = snippetId,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini agent failed", e)
            val errMsg = e.localizedMessage ?: "Gemini request failed. Check Firebase AI setup and connectivity."
            _statusBanner.value = errMsg
            _orbState.value = OrbState.ERROR
            repository.addMessage(
                ConversationMessageEntity(
                    role = MessageRole.ASSISTANT.name,
                    content = "Error: $errMsg",
                    engine = EngineType.GEMINI.name,
                    languageCode = settings.value.languageCode,
                    actionStatus = "ERROR",
                )
            )
        }
    }

    private suspend fun runHuggingFaceChat(
        prompt: String,
        languageName: String,
        piiRedacted: Boolean,
    ) {
        _activeEngine.value = EngineType.HUGGING_FACE
        _orbState.value = OrbState.THINKING
        val modelId = settings.value.activeHfChatModel
        val result = hfClient.chatCompletion(
            modelId = modelId,
            systemPrompt = "You are Zuby, a concise voice-controlled mobile AI assistant. Respond in $languageName.",
            userPrompt = prompt,
            tokenOverride = settings.value.hfTokenOverride,
        )
        result.onSuccess { reply ->
            recordAndSpeak(reply, EngineType.HUGGING_FACE, modelId, piiRedacted)
        }.onFailure { err ->
            val errMsg = err.localizedMessage ?: "Hugging Face request failed."
            _statusBanner.value = errMsg
            _orbState.value = OrbState.ERROR
            repository.addMessage(
                ConversationMessageEntity(
                    role = MessageRole.ASSISTANT.name,
                    content = "Error: $errMsg",
                    engine = EngineType.HUGGING_FACE.name,
                    modelId = modelId,
                    actionStatus = "ERROR",
                )
            )
        }
    }

    private suspend fun handlePlannedOutcome(
        replyText: String,
        steps: List<OperatorStep>,
        needsConfirmation: Boolean,
        engine: EngineType,
        modelId: String,
        piiRedacted: Boolean,
        linkedSnippetId: Long?,
    ) {
        if (steps.isEmpty()) {
            recordAndSpeak(replyText, engine, modelId, piiRedacted, linkedSnippetId)
            return
        }

        if (needsConfirmation) {
            val summary = steps.joinToString("\n") { "• ${it.actionType}: ${it.target} ${it.extra}".trim() }
            _pendingConfirmation.value = PendingConfirmation(
                title = "Confirm Mobile Action",
                summary = summary,
                steps = steps,
            )
            recordAndSpeak("Please confirm before I run that action.", engine, modelId, piiRedacted, linkedSnippetId)
            return
        }

        executeSteps(steps, replyText, engine, modelId, piiRedacted, linkedSnippetId)
    }

    fun confirmPendingAction() {
        val pending = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        viewModelScope.launch {
            if (pending.replyTarget != null && !pending.replyText.isNullOrBlank()) {
                performReplyDispatch(pending.replyTarget, pending.replyText)
            } else if (pending.steps.isNotEmpty()) {
                executeSteps(
                    steps = pending.steps,
                    spokenPrefix = "Running confirmed action.",
                    engine = _activeEngine.value,
                    modelId = "operator",
                    piiRedacted = false,
                    linkedSnippetId = null,
                )
            }
        }
    }

    fun dismissPendingAction() {
        _pendingConfirmation.value = null
        _snackbarMessage.value = "Action cancelled."
    }

    fun executeQuickAction(actionType: String, target: String = "", extra: String = "") {
        viewModelScope.launch {
            executeSteps(
                steps = listOf(OperatorStep(actionType, target, extra)),
                spokenPrefix = "",
                engine = EngineType.OFFLINE_LOCAL,
                modelId = "quick-action",
                piiRedacted = false,
                linkedSnippetId = null,
            )
        }
    }

    private suspend fun executeSteps(
        steps: List<OperatorStep>,
        spokenPrefix: String,
        engine: EngineType,
        modelId: String,
        piiRedacted: Boolean,
        linkedSnippetId: Long?,
    ) {
        _orbState.value = OrbState.OPERATING
        val details = mutableListOf<String>()
        var lastStatus = "SUCCESS"
        steps.forEachIndexed { idx, step ->
            val outcome = executor.execute(step)
            lastStatus = outcome.status
            details.add(outcome.detail)
            repository.addActionLog(
                ActionLogEntity(
                    stepIndex = idx,
                    actionType = step.actionType,
                    target = step.target,
                    extra = step.extra,
                    status = outcome.status,
                    detail = outcome.detail,
                )
            )
            if (steps.size > 1 && idx < steps.lastIndex) {
                delay(450)
            }
        }

        val finalMessage = buildString {
            if (spokenPrefix.isNotBlank()) append(spokenPrefix)
            if (details.isNotEmpty()) {
                if (isNotEmpty()) append(" ")
                append(details.joinToString(" "))
            }
        }
        recordAndSpeak(finalMessage, engine, modelId, piiRedacted, linkedSnippetId, actionStatus = lastStatus)
    }

    private suspend fun recordAndSpeak(
        text: String,
        engine: EngineType,
        modelId: String,
        piiRedacted: Boolean,
        linkedSnippetId: Long? = null,
        actionStatus: String? = null,
    ) {
        repository.addMessage(
            ConversationMessageEntity(
                role = MessageRole.ASSISTANT.name,
                content = text,
                engine = engine.name,
                modelId = modelId,
                languageCode = settings.value.languageCode,
                piiRedacted = piiRedacted,
                linkedSnippetId = linkedSnippetId,
                actionStatus = actionStatus,
            )
        )
        _liveTranscript.value = text
        if (settings.value.autoSpeakReplies) {
            _orbState.value = OrbState.SPEAKING
            ttsSpeaker.speak(text, settings.value.languageCode, settings.value.ttsRate, settings.value.ttsPitch)
        } else {
            _orbState.value = if (settings.value.wakeWordArmed) OrbState.ARMED else OrbState.IDLE
        }
    }

    fun speakMessage(text: String) {
        _orbState.value = OrbState.SPEAKING
        ttsSpeaker.speak(text, settings.value.languageCode, settings.value.ttsRate, settings.value.ttsPitch)
    }

    fun stopSpeaking() = ttsSpeaker.stop()

    // --- CODE STUDIO ---
    fun generateCodeSnippet(prompt: String, programmingLanguage: String, taskMode: String) {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty()) return
        val currentSettings = settings.value
        val replyLangName = ZUBY_LANGUAGES.firstOrNull { it.code == currentSettings.languageCode }?.label ?: "English"

        viewModelScope.launch {
            _isGeneratingCode.value = true
            _orbState.value = OrbState.CODING
            _statusBanner.value = null
            try {
                val redacted = LocalPiiRedactor.redact(cleaned, currentSettings.piiRedactionEnabled).sanitizedText
                if (currentSettings.processingMode == ProcessingMode.HUGGING_FACE) {
                    val modelId = currentSettings.activeHfCodeModel
                    val res = hfClient.chatCompletion(
                        modelId = modelId,
                        systemPrompt = "You are Zuby Code Studio. Return ONLY clean $programmingLanguage code for task '$taskMode' with brief comments. Do not wrap in markdown fences.",
                        userPrompt = redacted,
                        tokenOverride = currentSettings.hfTokenOverride,
                        maxTokens = 1600,
                    )
                    res.onSuccess { codeBody ->
                        val snippet = CodeSnippetEntity(
                            title = "$programmingLanguage · ${cleaned.take(36)}",
                            language = programmingLanguage,
                            code = codeBody.removePrefix("```").removeSuffix("```").trim(),
                            spokenSummary = "Generated $programmingLanguage code using $modelId.",
                            promptOrigin = cleaned,
                            engine = EngineType.HUGGING_FACE.name,
                            modelId = modelId,
                        )
                        val id = repository.saveSnippet(snippet)
                        _latestGeneratedCode.value = snippet.copy(id = id)
                        _snackbarMessage.value = "Code generated & saved locally."
                    }.onFailure { err ->
                        _statusBanner.value = err.localizedMessage ?: "Hugging Face coding failed."
                    }
                } else if (currentSettings.processingMode == ProcessingMode.OFFLINE_ONLY) {
                    _statusBanner.value = "Switch to Auto Hybrid, Gemini, or Hugging Face to generate code."
                } else {
                    val result = geminiService.generateCode(
                        prompt = redacted,
                        language = programmingLanguage,
                        taskMode = taskMode,
                        replyLanguageName = replyLangName,
                    )
                    val snippet = CodeSnippetEntity(
                        title = result.title,
                        language = result.language,
                        code = result.code,
                        spokenSummary = result.spokenSummary,
                        promptOrigin = cleaned,
                        engine = EngineType.GEMINI.name,
                        modelId = result.modelUsed,
                    )
                    val id = repository.saveSnippet(snippet)
                    _latestGeneratedCode.value = snippet.copy(id = id)
                    if (currentSettings.autoSpeakReplies) {
                        speakMessage(result.spokenSummary)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Code generation failed", e)
                _statusBanner.value = e.localizedMessage ?: "Code generation failed."
            } finally {
                _isGeneratingCode.value = false
                if (!ttsSpeaker.isSpeaking.value) {
                    _orbState.value = if (settings.value.wakeWordArmed) OrbState.ARMED else OrbState.IDLE
                }
            }
        }
    }

    fun selectSnippet(snippet: CodeSnippetEntity) {
        _latestGeneratedCode.value = snippet
    }

    fun deleteSnippet(id: Long) {
        viewModelScope.launch {
            repository.deleteSnippet(id)
            if (_latestGeneratedCode.value?.id == id) {
                _latestGeneratedCode.value = null
            }
        }
    }

    fun shareText(text: String) {
        executor.shareText(text)
    }

    // --- FRIEND CHAT & REPLIES ---
    fun draftFriendMessage(friendName: String, messageContext: String, toneHint: String) {
        if (friendName.isBlank() || messageContext.isBlank()) return
        val draft = FriendMessageEntity(
            notificationKey = "manual-${System.currentTimeMillis()}",
            appPackage = "manual",
            appLabel = "Draft Composer",
            senderName = friendName.trim(),
            messageBody = messageContext.trim(),
            canDirectReply = false,
        )
        viewModelScope.launch {
            val id = repository.addFriendMessage(draft)
            generateRepliesFor(draft.copy(id = id), toneHint)
        }
    }

    fun generateRepliesFor(msg: FriendMessageEntity, toneHint: String = "") {
        val currentSettings = settings.value
        val languageName = ZUBY_LANGUAGES.firstOrNull { it.code == currentSettings.languageCode }?.label ?: "English"

        viewModelScope.launch {
            _isGeneratingReplies.value = true
            try {
                if (currentSettings.processingMode == ProcessingMode.OFFLINE_ONLY) {
                    val (casual, warm, short) = LocalCommandParser.offlineQuickReplies(msg.senderName, currentSettings.languageCode)
                    repository.updateFriendMessage(
                        msg.copy(suggestionCasual = casual, suggestionWarm = warm, suggestionShort = short)
                    )
                    return@launch
                }

                val redacted = LocalPiiRedactor.redact(msg.messageBody, currentSettings.piiRedactionEnabled).sanitizedText
                if (currentSettings.processingMode == ProcessingMode.HUGGING_FACE) {
                    val res = hfClient.chatCompletion(
                        modelId = currentSettings.activeHfChatModel,
                        systemPrompt = "Write 3 short reply options separated by '|||' (casual|||warm|||short) in $languageName.",
                        userPrompt = "Friend ${msg.senderName} wrote: $redacted. Hint: $toneHint",
                        tokenOverride = currentSettings.hfTokenOverride,
                        maxTokens = 240,
                    )
                    res.onSuccess { text ->
                        val parts = text.split("|||").map { it.trim() }
                        repository.updateFriendMessage(
                            msg.copy(
                                suggestionCasual = parts.getOrElse(0) { text },
                                suggestionWarm = parts.getOrElse(1) { parts.firstOrNull().orEmpty() },
                                suggestionShort = parts.getOrElse(2) { "Got it!" },
                            )
                        )
                    }.onFailure { err ->
                        _statusBanner.value = err.localizedMessage ?: "Failed to generate HF replies."
                    }
                } else {
                    val opts = geminiService.generateFriendReplies(
                        senderName = msg.senderName,
                        incomingMessage = redacted,
                        languageName = languageName,
                        userToneHint = toneHint,
                    )
                    repository.updateFriendMessage(
                        msg.copy(
                            suggestionCasual = opts.casual,
                            suggestionWarm = opts.warm,
                            suggestionShort = opts.short,
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Reply generation failed", e)
                _statusBanner.value = e.localizedMessage ?: "Reply generation failed."
            } finally {
                _isGeneratingReplies.value = false
            }
        }
    }

    fun requestSendFriendReply(msg: FriendMessageEntity, replyText: String) {
        val cleaned = replyText.trim()
        if (cleaned.isEmpty()) return
        if (settings.value.confirmBeforeSend) {
            _pendingConfirmation.value = PendingConfirmation(
                title = "Send Reply to ${msg.senderName}",
                summary = "Via ${msg.appLabel}:\n\"$cleaned\"",
                replyTarget = msg,
                replyText = cleaned,
            )
        } else {
            viewModelScope.launch { performReplyDispatch(msg, cleaned) }
        }
    }

    private suspend fun performReplyDispatch(msg: FriendMessageEntity, replyText: String) {
        val sentDirect = if (msg.canDirectReply) {
            ZubyNotificationListenerService.sendDirectReply(msg.notificationKey, replyText)
        } else {
            false
        }

        if (!sentDirect) {
            executor.shareText(replyText)
            _snackbarMessage.value = "Opened share sheet to send reply to ${msg.senderName}."
        } else {
            _snackbarMessage.value = "Reply sent directly to ${msg.senderName}!"
        }

        repository.updateFriendMessage(msg.copy(replied = true, sentReplyText = replyText))
        repository.addActionLog(
            ActionLogEntity(
                actionType = if (sentDirect) "DIRECT_REPLY" else "SHARE_REPLY",
                target = msg.senderName,
                extra = replyText,
                status = "SUCCESS",
                detail = if (sentDirect) "Replied via notification" else "Shared reply draft",
            )
        )
    }

    fun deleteFriendMessage(id: Long) {
        viewModelScope.launch { repository.deleteFriendMessage(id) }
    }

    // --- ACCESSIBILITY & WAKE WORDS ---
    fun openAccessibilitySettings() = executor.openAccessibilitySettings()
    fun openNotificationListenerSettings() = executor.openNotificationListenerSettings()

    fun scanActiveScreen() {
        val service = ZubyAccessibilityService.instance
        if (service == null) {
            _snackbarMessage.value = "Enable Zuby Screen Operator in Accessibility Settings first."
            return
        }
        val nodes = service.captureScreenSnapshot()
        _snackbarMessage.value = "Captured ${nodes.size} visible screen elements."
    }

    fun addWakeWord(phrase: String, sensitivity: Float) {
        viewModelScope.launch {
            repository.addWakeWord(phrase, settings.value.languageCode, sensitivity)
            _snackbarMessage.value = "Added wake phrase \"$phrase\"."
        }
    }

    fun toggleWakeWord(entry: WakeWordEntity) {
        viewModelScope.launch { repository.updateWakeWord(entry.copy(enabled = !entry.enabled)) }
    }

    fun updateWakeWordSensitivity(entry: WakeWordEntity, sensitivity: Float) {
        viewModelScope.launch { repository.updateWakeWord(entry.copy(sensitivity = sensitivity)) }
    }

    fun deleteWakeWord(id: Long) {
        viewModelScope.launch { repository.deleteWakeWord(id) }
    }

    fun testWakeWordPhrase(sampleText: String) {
        val match = WakeWordMatcher.match(sampleText, wakeWords.value)
        _wakeWordTestResult.value = if (match != null) {
            "Matched \"${match.wakeWord.phrase}\" (${(match.score * 100).toInt()}%) · Command: \"${match.trailingCommand.ifBlank { "none" }}\""
        } else {
            "No wake word matched in \"$sampleText\"."
        }
    }

    // --- SETTINGS & HF HUB ---
    fun updateSettings(transform: (ZubySettings) -> ZubySettings) = repository.updateSettings(transform)

    fun addCustomHfModel(repoId: String, displayName: String, taskType: HfTaskType) {
        if (!repoId.contains("/")) {
            _hfTestStatus.value = "Use format owner/model-name (e.g., Qwen/Qwen2.5-Coder-7B-Instruct)."
            return
        }
        viewModelScope.launch {
            repository.addCustomHfModel(repoId, displayName, taskType, "Custom user model")
            _snackbarMessage.value = "Added $repoId to Hugging Face catalog."
        }
    }

    fun deleteHfModel(repoId: String) {
        viewModelScope.launch { repository.deleteHfModel(repoId) }
    }

    fun testHuggingFaceConnection() {
        val modelId = settings.value.activeHfChatModel
        _hfTestStatus.value = "Testing $modelId…"
        viewModelScope.launch {
            val result = hfClient.testConnection(modelId, settings.value.hfTokenOverride)
            _hfTestStatus.value = result.fold(
                onSuccess = { "Connected ✓ ($modelId): $it" },
                onFailure = { "Connection failed: ${it.localizedMessage}" },
            )
        }
    }

    fun wipeConversationHistory() {
        viewModelScope.launch {
            repository.wipeConversationHistory()
            _snackbarMessage.value = "Conversation & action logs cleared."
        }
    }

    fun wipeAllLocalData() {
        viewModelScope.launch {
            repository.wipeAllLocalData()
            _latestGeneratedCode.value = null
            _snackbarMessage.value = "All local Zuby logs, snippets & replies wiped."
        }
    }

    override fun onCleared() {
        speechEngine.release()
        ttsSpeaker.shutdown()
        super.onCleared()
    }
}

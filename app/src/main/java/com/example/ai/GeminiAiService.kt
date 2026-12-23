package com.example.ai

import android.util.Log
import com.example.data.OperatorStep
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeminiAgentPlan(
    val intentType: String,
    val replyText: String,
    val actionSteps: List<OperatorStep>,
    val needsConfirmation: Boolean,
    val codeTitle: String?,
    val codeLanguage: String?,
    val codeContent: String?,
    val spokenSummary: String?,
    val modelUsed: String,
)

data class GeminiCodeResult(
    val title: String,
    val language: String,
    val code: String,
    val spokenSummary: String,
    val modelUsed: String,
)

data class GeminiReplyOptions(
    val casual: String,
    val warm: String,
    val short: String,
    val modelUsed: String,
)

class GeminiAiService {

    private val agentPlanSchema = Schema.obj(
        properties = mapOf(
            "intentType" to Schema.enumeration(
                values = listOf("CHAT", "DEVICE_ACTION", "CODE", "REPLY_DRAFT"),
                description = "Primary intent category for the user request."
            ),
            "replyText" to Schema.string(
                description = "Natural concise spoken reply matching the user's selected language."
            ),
            "needsConfirmation" to Schema.boolean(
                description = "True if any action sends a message, dials a call, or modifies important data."
            ),
            "actionSteps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "actionType" to Schema.enumeration(
                            values = listOf(
                                "OPEN_APP", "TAP_TEXT", "TYPE_TEXT", "SCROLL",
                                "GLOBAL_BACK", "GLOBAL_HOME", "GLOBAL_RECENTS",
                                "GLOBAL_NOTIFICATIONS", "GLOBAL_QUICK_SETTINGS",
                                "GLOBAL_SCREENSHOT", "FLASHLIGHT", "VOLUME",
                                "SET_TIMER", "SET_ALARM", "OPEN_SETTINGS",
                                "WEB_SEARCH", "READ_SCREEN", "BATTERY_STATUS",
                                "SHARE_TEXT", "SEND_SMS_DRAFT", "DIAL_NUMBER"
                            )
                        ),
                        "target" to Schema.string(description = "App name, text label, direction, number, or query."),
                        "extra" to Schema.string(description = "Optional message body or alarm label.")
                    ),
                    optionalProperties = listOf("target", "extra")
                ),
                description = "Ordered device operation steps when intentType is DEVICE_ACTION or REPLY_DRAFT."
            ),
            "codeTitle" to Schema.string(description = "Short title if intentType is CODE."),
            "codeLanguage" to Schema.string(description = "Programming language if intentType is CODE."),
            "codeContent" to Schema.string(description = "Clean ready-to-run source code if intentType is CODE."),
            "spokenSummary" to Schema.string(description = "Brief 1-sentence plain-language explanation if CODE."),
        ),
        optionalProperties = listOf("actionSteps", "codeTitle", "codeLanguage", "codeContent", "spokenSummary")
    )

    private val codeSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise title for the code snippet."),
            "language" to Schema.string(description = "Programming language name."),
            "code" to Schema.string(description = "Complete clean source code without markdown fences."),
            "spokenSummary" to Schema.string(description = "1-2 sentence plain-language summary suitable for TTS."),
        )
    )

    private val replySchema = Schema.obj(
        properties = mapOf(
            "casual" to Schema.string(description = "Friendly casual reply."),
            "warm" to Schema.string(description = "Thoughtful warm or professional reply."),
            "short" to Schema.string(description = "Crisp short reply under 10 words."),
        )
    )

    private fun systemInstruction(languageName: String): Content = content {
        text(
            "You are Zuby, a sleek voice-controlled Android AI agent that operates the user's phone, " +
                "writes clean code, and helps chat with friends. Always respond in $languageName. " +
                "Keep replyText concise, natural, and pleasant when spoken aloud. " +
                "When asked to operate apps or screen controls, emit precise ordered actionSteps. " +
                "Mark needsConfirmation=true for sending messages, placing calls, or destructive taps."
        )
    }

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        sysInstruction: Content? = null,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
        systemInstruction = sysInstruction,
    )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (modelName: String, level: ThinkingLevel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                block(PRIMARY_MODEL, ThinkingLevel.LOW)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            block(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
        }
    }

    suspend fun planAgentRequest(
        userPrompt: String,
        languageName: String,
        screenSummary: String,
        recentMessagesContext: String,
    ): GeminiAgentPlan {
        val sys = systemInstruction(languageName)
        val enrichedPrompt = buildString {
            appendLine("User request: $userPrompt")
            if (screenSummary.isNotBlank()) {
                appendLine("Current visible screen elements: ${screenSummary.take(1500)}")
            }
            if (recentMessagesContext.isNotBlank()) {
                appendLine("Recent context: ${recentMessagesContext.take(1000)}")
            }
        }

        val (jsonText, modelUsed) = runWithFallback { modelName, level ->
            val model = createStructuredModel(modelName, level, agentPlanSchema, sys)
            val buffer = StringBuilder()
            model.generateContentStream(enrichedPrompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to modelName
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }

        val obj = JSONObject(jsonText)
        val stepsList = mutableListOf<OperatorStep>()
        val stepsArr = obj.optJSONArray("actionSteps")
        if (stepsArr != null) {
            for (i in 0 until stepsArr.length()) {
                val item = stepsArr.getJSONObject(i)
                stepsList.add(
                    OperatorStep(
                        actionType = item.optString("actionType", ""),
                        target = item.optString("target", ""),
                        extra = item.optString("extra", ""),
                    )
                )
            }
        }

        return GeminiAgentPlan(
            intentType = obj.optString("intentType", "CHAT"),
            replyText = obj.optString("replyText", ""),
            actionSteps = stepsList,
            needsConfirmation = obj.optBoolean("needsConfirmation", false),
            codeTitle = obj.optString("codeTitle").takeIf { it.isNotBlank() },
            codeLanguage = obj.optString("codeLanguage").takeIf { it.isNotBlank() },
            codeContent = obj.optString("codeContent").takeIf { it.isNotBlank() },
            spokenSummary = obj.optString("spokenSummary").takeIf { it.isNotBlank() },
            modelUsed = modelUsed,
        )
    }

    suspend fun generateCode(
        prompt: String,
        language: String,
        taskMode: String,
        replyLanguageName: String,
    ): GeminiCodeResult {
        val fullPrompt = "Task: $taskMode. Target programming language: $language. " +
            "Provide clean, production-ready code without markdown fences. " +
            "Write spokenSummary in $replyLanguageName. Request: $prompt"

        val (jsonText, modelUsed) = runWithFallback { modelName, level ->
            val model = createStructuredModel(modelName, level, codeSchema)
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to modelName
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned empty code output.")
        }

        val obj = JSONObject(jsonText)
        return GeminiCodeResult(
            title = obj.optString("title", "$language snippet"),
            language = obj.optString("language", language),
            code = obj.optString("code", ""),
            spokenSummary = obj.optString("spokenSummary", "Your code is ready."),
            modelUsed = modelUsed,
        )
    }

    suspend fun generateFriendReplies(
        senderName: String,
        incomingMessage: String,
        languageName: String,
        userToneHint: String = "",
    ): GeminiReplyOptions {
        val prompt = buildString {
            appendLine("Write 3 natural reply options in $languageName to this friend's message.")
            appendLine("Friend: $senderName")
            appendLine("Message: $incomingMessage")
            if (userToneHint.isNotBlank()) {
                appendLine("User instruction: $userToneHint")
            }
        }

        val (jsonText, modelUsed) = runWithFallback { modelName, level ->
            val model = createStructuredModel(modelName, level, replySchema)
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to modelName
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned empty reply suggestions.")
        }

        val obj = JSONObject(jsonText)
        return GeminiReplyOptions(
            casual = obj.optString("casual", ""),
            warm = obj.optString("warm", ""),
            short = obj.optString("short", ""),
            modelUsed = modelUsed,
        )
    }
}

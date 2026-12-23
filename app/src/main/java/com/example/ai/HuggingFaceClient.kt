package com.example.ai

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class HuggingFaceClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun resolveToken(userOverride: String): String {
        val override = userOverride.trim()
        if (override.isNotEmpty()) return override
        val buildToken = BuildConfig.HUGGINGFACE_API_TOKEN.trim()
        return if (buildToken == "MY_HUGGINGFACE_TOKEN") "" else buildToken
    }

    fun hasConfiguredToken(userOverride: String): Boolean = resolveToken(userOverride).isNotEmpty()

    suspend fun chatCompletion(
        modelId: String,
        systemPrompt: String,
        userPrompt: String,
        tokenOverride: String,
        maxTokens: Int = 1024,
    ): Result<String> = withContext(Dispatchers.IO) {
        val token = resolveToken(tokenOverride)
        if (token.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Hugging Face token not configured. Add HUGGINGFACE_API_TOKEN in AI Studio Secrets or enter a local override in Models."
                )
            )
        }

        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt))
            .put(JSONObject().put("role", "user").put("content", userPrompt))

        val payload = JSONObject()
            .put("model", modelId)
            .put("messages", messages)
            .put("max_tokens", maxTokens)
            .put("temperature", 0.6)

        val request = Request.Builder()
            .url("https://router.huggingface.co/v1/chat/completions")
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        executeRequest(request) { body ->
            val root = JSONObject(body)
            val choices = root.optJSONArray("choices")
            if (choices != null && choices.length() > 0) {
                choices.getJSONObject(0)
                    .getJSONObject("message")
                    .optString("content", "")
                    .trim()
            } else {
                ""
            }
        }
    }

    suspend fun runTaskInference(
        modelId: String,
        inputs: String,
        tokenOverride: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        val token = resolveToken(tokenOverride)
        if (token.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Hugging Face token not configured. Add HUGGINGFACE_API_TOKEN in AI Studio Secrets or enter a local override in Models."
                )
            )
        }

        val payload = JSONObject().put("inputs", inputs)
        val request = Request.Builder()
            .url("https://router.huggingface.co/hf-inference/models/$modelId")
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        executeRequest(request) { body ->
            val trimmed = body.trim()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                val first = arr.optJSONObject(0)
                first?.optString("summary_text")
                    ?.ifBlank { first.optString("translation_text") }
                    ?.ifBlank { first.optString("generated_text") }
                    ?: trimmed
            } else if (trimmed.startsWith("{")) {
                val obj = JSONObject(trimmed)
                obj.optString("summary_text")
                    .ifBlank { obj.optString("translation_text") }
                    .ifBlank { obj.optString("generated_text") }
                    .ifBlank { obj.optString("error", trimmed) }
            } else {
                trimmed
            }
        }
    }

    suspend fun testConnection(modelId: String, tokenOverride: String): Result<String> =
        chatCompletion(
            modelId = modelId,
            systemPrompt = "Reply with one short sentence confirming you are online.",
            userPrompt = "Ping",
            tokenOverride = tokenOverride,
            maxTokens = 48,
        )

    private fun executeRequest(request: Request, parse: (String) -> String): Result<String> {
        return try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = try {
                        JSONObject(rawBody).optString("error", rawBody.take(180))
                    } catch (_: Exception) {
                        rawBody.take(180)
                    }
                    Result.failure(IOException("HF Router HTTP ${response.code}: $detail"))
                } else {
                    val text = parse(rawBody)
                    if (text.isBlank()) {
                        Result.failure(IOException("Hugging Face returned an empty response."))
                    } else {
                        Result.success(text)
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

package com.example.voice

import com.example.data.WakeWordEntity
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

data class WakeMatchResult(
    val wakeWord: WakeWordEntity,
    val trailingCommand: String,
    val score: Float,
)

object WakeWordMatcher {

    fun match(transcript: String, wakeWords: List<WakeWordEntity>): WakeMatchResult? {
        val cleanedInput = normalize(transcript)
        if (cleanedInput.isEmpty()) return null
        val inputTokens = cleanedInput.split(" ").filter { it.isNotEmpty() }

        var bestMatch: WakeMatchResult? = null

        for (entry in wakeWords) {
            if (!entry.enabled) continue
            val phrase = normalize(entry.phrase)
            if (phrase.isEmpty()) continue
            val phraseTokens = phrase.split(" ").filter { it.isNotEmpty() }
            if (inputTokens.size < phraseTokens.size) continue

            // Check exact substring prefix first
            if (cleanedInput.startsWith(phrase)) {
                val remainder = cleanedInput.removePrefix(phrase).trim()
                return WakeMatchResult(entry, remainder, 1.0f)
            }

            // Sliding window fuzzy similarity against phrase length
            val windowSize = phraseTokens.size
            for (start in 0..(inputTokens.size - windowSize)) {
                val candidate = inputTokens.subList(start, start + windowSize).joinToString(" ")
                val score = similarity(phrase, candidate)
                if (score >= entry.sensitivity) {
                    val remainder = inputTokens.drop(start + windowSize).joinToString(" ").trim()
                    if (bestMatch == null || score > bestMatch.score) {
                        bestMatch = WakeMatchResult(entry, remainder, score)
                    }
                }
            }
        }
        return bestMatch
    }

    private fun normalize(text: String): String =
        text.lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun similarity(a: String, b: String): Float {
        if (a == b) return 1.0f
        val maxLen = max(a.length, b.length)
        if (maxLen == 0) return 1.0f
        val dist = levenshtein(a, b)
        return 1.0f - (dist.toFloat() / maxLen.toFloat())
    }

    private fun levenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        val dp = IntArray(n + 1) { it }
        for (i in 1..m) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..n) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[n]
    }
}

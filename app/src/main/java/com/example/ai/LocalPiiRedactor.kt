package com.example.ai

data class RedactionResult(
    val sanitizedText: String,
    val wasRedacted: Boolean,
    val redactedCount: Int,
)

object LocalPiiRedactor {
    private val EMAIL_REGEX = Regex("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}")
    private val PHONE_REGEX = Regex("(?<!\\d)(?:\\+?\\d{1,3}[\\s.-]?)?(?:\\(?\\d{3}\\)?[\\s.-]?)\\d{3}[\\s.-]?\\d{4}(?!\\d)")
    private val CARD_REGEX = Regex("\\b(?:\\d[ -]*?){13,16}\\b")
    private val SSN_REGEX = Regex("\\b\\d{3}-\\d{2}-\\d{4}\\b")

    fun redact(input: String, enabled: Boolean): RedactionResult {
        if (!enabled || input.isBlank()) {
            return RedactionResult(input, wasRedacted = false, redactedCount = 0)
        }
        var count = 0
        var out = input

        out = EMAIL_REGEX.replace(out) { count++; "[EMAIL_REDACTED]" }
        out = SSN_REGEX.replace(out) { count++; "[ID_REDACTED]" }
        out = CARD_REGEX.replace(out) { count++; "[CARD_REDACTED]" }
        out = PHONE_REGEX.replace(out) { count++; "[PHONE_REDACTED]" }

        return RedactionResult(out, wasRedacted = count > 0, redactedCount = count)
    }
}

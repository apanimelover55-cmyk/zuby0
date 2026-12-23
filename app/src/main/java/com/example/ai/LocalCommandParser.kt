package com.example.ai

import com.example.data.OperatorStep
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LocalParseOutcome(
    val reply: String,
    val steps: List<OperatorStep> = emptyList(),
    val handled: Boolean = true,
)

object LocalCommandParser {

    fun parse(rawInput: String): LocalParseOutcome? {
        val text = rawInput.trim().lowercase(Locale.ROOT)
        if (text.isEmpty()) return null

        // Flashlight
        if (text.contains("flashlight") || text.contains("torch") || text.contains("linterna")) {
            return when {
                text.contains("off") || text.contains("apaga") || text.contains("disable") ->
                    LocalParseOutcome(
                        reply = "Turning off the flashlight.",
                        steps = listOf(OperatorStep("FLASHLIGHT", "off")),
                    )
                text.contains("on") || text.contains("turn") || text.contains("enciende") || text.contains("enable") ->
                    LocalParseOutcome(
                        reply = "Turning on the flashlight.",
                        steps = listOf(OperatorStep("FLASHLIGHT", "on")),
                    )
                else -> LocalParseOutcome(
                    reply = "Toggling the flashlight.",
                    steps = listOf(OperatorStep("FLASHLIGHT", "toggle")),
                )
            }
        }

        // Volume controls
        if (text.contains("volume")) {
            return when {
                text.contains("mute") || text.contains("silent") ->
                    LocalParseOutcome("Muting media volume.", listOf(OperatorStep("VOLUME", "mute")))
                text.contains("up") || text.contains("louder") || text.contains("increase") ->
                    LocalParseOutcome("Raising media volume.", listOf(OperatorStep("VOLUME", "up")))
                text.contains("down") || text.contains("quieter") || text.contains("lower") || text.contains("decrease") ->
                    LocalParseOutcome("Lowering media volume.", listOf(OperatorStep("VOLUME", "down")))
                else -> LocalParseOutcome("Opening sound settings.", listOf(OperatorStep("OPEN_SETTINGS", "sound")))
            }
        }

        // Global Accessibility actions
        when {
            text == "go back" || text == "back" ->
                return LocalParseOutcome("Going back.", listOf(OperatorStep("GLOBAL_BACK")))
            text == "go home" || text == "home screen" ->
                return LocalParseOutcome("Going to the home screen.", listOf(OperatorStep("GLOBAL_HOME")))
            text.contains("recent apps") || text == "recents" ->
                return LocalParseOutcome("Opening recent apps.", listOf(OperatorStep("GLOBAL_RECENTS")))
            text.contains("open notification") || text.contains("show notification") ->
                return LocalParseOutcome("Pulling down notifications.", listOf(OperatorStep("GLOBAL_NOTIFICATIONS")))
            text.contains("quick settings") ->
                return LocalParseOutcome("Opening quick settings.", listOf(OperatorStep("GLOBAL_QUICK_SETTINGS")))
            text.contains("take screenshot") || text.contains("screenshot") ->
                return LocalParseOutcome("Taking a screenshot.", listOf(OperatorStep("GLOBAL_SCREENSHOT")))
            text.contains("scroll down") ->
                return LocalParseOutcome("Scrolling down.", listOf(OperatorStep("SCROLL", "down")))
            text.contains("scroll up") ->
                return LocalParseOutcome("Scrolling up.", listOf(OperatorStep("SCROLL", "up")))
            text.contains("read screen") || text.contains("read my screen") || text.contains("what's on my screen") ->
                return LocalParseOutcome("Reading the active screen.", listOf(OperatorStep("READ_SCREEN")))
        }

        // Tap <element>
        val tapMatch = Regex("^(?:tap|click|press)\\s+(?:on\\s+)?(.+)$").find(text)
        if (tapMatch != null) {
            val target = tapMatch.groupValues[1].trim()
            if (target.isNotEmpty()) {
                return LocalParseOutcome(
                    reply = "Tapping \"$target\" on screen.",
                    steps = listOf(OperatorStep("TAP_TEXT", target)),
                )
            }
        }

        // Type <text>
        val typeMatch = Regex("^(?:type|enter|write text)\\s+(.+)$", RegexOption.IGNORE_CASE).find(rawInput.trim())
        if (typeMatch != null) {
            val payload = typeMatch.groupValues[1].trim()
            if (payload.isNotEmpty()) {
                return LocalParseOutcome(
                    reply = "Typing \"$payload\" into the focused field.",
                    steps = listOf(OperatorStep("TYPE_TEXT", payload)),
                )
            }
        }

        // Timer: "set a timer for 5 minutes" / "set 10 minute timer"
        val timerMatch = Regex("timer.*?(\\d+)\\s*(second|sec|minute|min|hour|hr)s?").find(text)
            ?: Regex("(\\d+)\\s*(second|sec|minute|min|hour|hr)s?\\s+timer").find(text)
        if (timerMatch != null) {
            val amount = timerMatch.groupValues[1].toIntOrNull() ?: 1
            val unit = timerMatch.groupValues[2]
            val seconds = when {
                unit.startsWith("hour") || unit.startsWith("hr") -> amount * 3600
                unit.startsWith("min") -> amount * 60
                else -> amount
            }
            return LocalParseOutcome(
                reply = "Setting a $amount $unit timer.",
                steps = listOf(OperatorStep("SET_TIMER", seconds.toString(), "$amount $unit timer")),
            )
        }

        // Alarm: "set alarm for 7:30" or "set an alarm for 7 am"
        val alarmMatch = Regex("alarm.*?(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").find(text)
        if (alarmMatch != null) {
            var hour = alarmMatch.groupValues[1].toIntOrNull() ?: 7
            val minute = alarmMatch.groupValues[2].toIntOrNull() ?: 0
            val amPm = alarmMatch.groupValues[3]
            if (amPm == "pm" && hour < 12) hour += 12
            if (amPm == "am" && hour == 12) hour = 0
            val label = "%02d:%02d".format(hour, minute)
            return LocalParseOutcome(
                reply = "Setting an alarm for $label.",
                steps = listOf(OperatorStep("SET_ALARM", "$hour:$minute", "Zuby Alarm")),
            )
        }

        // Time & Date
        if (text.contains("what time") || text == "time") {
            val now = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            return LocalParseOutcome("It's $now.")
        }
        if (text.contains("what date") || text.contains("today's date") || text.contains("what day")) {
            val today = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date())
            return LocalParseOutcome("Today is $today.")
        }

        // Battery
        if (text.contains("battery")) {
            return LocalParseOutcome("Checking battery status.", listOf(OperatorStep("BATTERY_STATUS")))
        }

        // Settings panels
        if (text.contains("wi-fi") || text.contains("wifi")) {
            return LocalParseOutcome("Opening Wi-Fi settings.", listOf(OperatorStep("OPEN_SETTINGS", "wifi")))
        }
        if (text.contains("bluetooth")) {
            return LocalParseOutcome("Opening Bluetooth settings.", listOf(OperatorStep("OPEN_SETTINGS", "bluetooth")))
        }
        if (text.contains("open settings")) {
            return LocalParseOutcome("Opening Settings.", listOf(OperatorStep("OPEN_SETTINGS", "main")))
        }

        // Web search
        val searchMatch = Regex("^(?:search|google|look up)\\s+(?:for\\s+)?(.+)$", RegexOption.IGNORE_CASE).find(rawInput.trim())
        if (searchMatch != null) {
            val query = searchMatch.groupValues[1].trim()
            return LocalParseOutcome(
                reply = "Searching the web for \"$query\".",
                steps = listOf(OperatorStep("WEB_SEARCH", query)),
            )
        }

        // Open <app> (keep simple single-step local launch)
        val openMatch = Regex("^(?:open|launch|start)\\s+(.+)$", RegexOption.IGNORE_CASE).find(rawInput.trim())
        if (openMatch != null && !text.contains(" and ") && !text.contains(" then ")) {
            val appName = openMatch.groupValues[1].trim()
            if (appName.isNotEmpty()) {
                return LocalParseOutcome(
                    reply = "Opening $appName.",
                    steps = listOf(OperatorStep("OPEN_APP", appName)),
                )
            }
        }

        return null
    }

    fun offlineQuickReplies(senderName: String, languageCode: String): Triple<String, String, String> {
        return when {
            languageCode.startsWith("es") -> Triple(
                "¡Gracias por escribir, $senderName! Te respondo en un momento.",
                "Recibido, lo reviso y te digo enseguida.",
                "¡Voy!",
            )
            languageCode.startsWith("hi") -> Triple(
                "मैसेज के लिए शुक्रिया $senderName, मैं थोड़ी देर में जवाब देता हूँ।",
                "मिल गया, मैं देखकर बताता हूँ।",
                "ठीक है!",
            )
            else -> Triple(
                "Hey $senderName, got your message—I'll catch up with you shortly!",
                "Thanks for the note, I'll review this and get back to you soon.",
                "Got it, on it!",
            )
        }
    }
}

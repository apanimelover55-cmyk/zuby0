package com.example.services

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.Settings
import com.example.data.OperatorStep

data class StepExecutionResult(
    val status: String,
    val detail: String,
)

class DeviceActionExecutor(private val context: Context) {
    private var flashlightOn = false

    fun execute(step: OperatorStep): StepExecutionResult {
        return try {
            when (step.actionType.uppercase()) {
                "FLASHLIGHT" -> toggleFlashlight(step.target)
                "VOLUME" -> adjustVolume(step.target)
                "SET_TIMER" -> setTimer(step.target.toIntOrNull() ?: 60, step.extra.ifBlank { "Zuby Timer" })
                "SET_ALARM" -> setAlarm(step.target, step.extra.ifBlank { "Zuby Alarm" })
                "OPEN_APP" -> openApp(step.target)
                "OPEN_SETTINGS" -> openSettings(step.target)
                "WEB_SEARCH" -> webSearch(step.target)
                "BATTERY_STATUS" -> readBattery()
                "SHARE_TEXT" -> shareText(step.target.ifBlank { step.extra })
                "SEND_SMS_DRAFT" -> openSmsDraft(step.target, step.extra)
                "DIAL_NUMBER" -> openDialer(step.target)
                "TAP_TEXT" -> runAccessibility("Tap \"${step.target}\"") { it.tapByText(step.target) }
                "TYPE_TEXT" -> runAccessibility("Type text") { it.typeText(step.target.ifBlank { step.extra }) }
                "SCROLL" -> runAccessibility("Scroll ${step.target.ifBlank { "down" }}") { it.scroll(step.target) }
                "READ_SCREEN" -> {
                    val service = ZubyAccessibilityService.instance
                        ?: return StepExecutionResult("PERMISSION_NEEDED", "Enable Zuby Screen Operator in Control → Accessibility.")
                    val nodes = service.captureScreenSnapshot()
                    if (nodes.isEmpty()) {
                        StepExecutionResult("SUCCESS", "No readable text found on the active screen.")
                    } else {
                        val preview = nodes.take(12).joinToString(" • ") { it.label }
                        StepExecutionResult("SUCCESS", "On screen: $preview")
                    }
                }
                "GLOBAL_BACK", "GLOBAL_HOME", "GLOBAL_RECENTS",
                "GLOBAL_NOTIFICATIONS", "GLOBAL_QUICK_SETTINGS", "GLOBAL_SCREENSHOT",
                -> runAccessibility(step.actionType) { it.performGlobal(step.actionType) }
                else -> StepExecutionResult("FAILED", "Unsupported action: ${step.actionType}")
            }
        } catch (e: Exception) {
            StepExecutionResult("FAILED", e.localizedMessage ?: "Action failed.")
        }
    }

    private fun runAccessibility(
        label: String,
        action: (ZubyAccessibilityService) -> Boolean,
    ): StepExecutionResult {
        val service = ZubyAccessibilityService.instance
            ?: return StepExecutionResult(
                "PERMISSION_NEEDED",
                "Enable Zuby Screen Operator in Control → Accessibility to $label."
            )
        val ok = action(service)
        return if (ok) {
            StepExecutionResult("SUCCESS", "$label executed.")
        } else {
            StepExecutionResult("FAILED", "Could not $label on the current screen.")
        }
    }

    private fun toggleFlashlight(mode: String): StepExecutionResult {
        val manager = context.getSystemService(CameraManager::class.java)
            ?: return StepExecutionResult("FAILED", "Camera service unavailable.")
        val camId = manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return StepExecutionResult("FAILED", "No flashlight hardware found.")

        val desired = when (mode.lowercase()) {
            "on" -> true
            "off" -> false
            else -> !flashlightOn
        }
        manager.setTorchMode(camId, desired)
        flashlightOn = desired
        return StepExecutionResult("SUCCESS", "Flashlight turned ${if (desired) "ON" else "OFF"}.")
    }

    private fun adjustVolume(mode: String): StepExecutionResult {
        val audio = context.getSystemService(AudioManager::class.java)
            ?: return StepExecutionResult("FAILED", "Audio service unavailable.")
        return when (mode.lowercase()) {
            "up" -> {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                StepExecutionResult("SUCCESS", "Media volume increased.")
            }
            "down" -> {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                StepExecutionResult("SUCCESS", "Media volume decreased.")
            }
            "mute" -> {
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, AudioManager.FLAG_SHOW_UI)
                StepExecutionResult("SUCCESS", "Media volume muted.")
            }
            else -> StepExecutionResult("FAILED", "Unknown volume mode: $mode")
        }
    }

    private fun setTimer(seconds: Int, label: String): StepExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return StepExecutionResult("SUCCESS", "Timer set for ${seconds}s ($label).")
    }

    private fun setAlarm(timeStr: String, label: String): StepExecutionResult {
        val parts = timeStr.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 7
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return StepExecutionResult("SUCCESS", "Alarm requested for %02d:%02d.".format(hour, minute))
    }

    private fun openApp(nameOrPackage: String): StepExecutionResult {
        val pm = context.packageManager
        val target = nameOrPackage.trim().lowercase()
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(mainIntent, 0)
        val matched = apps.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase()
            val pkg = info.activityInfo.packageName.lowercase()
            label == target || pkg == target
        } ?: apps.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase()
            label.contains(target) || info.activityInfo.packageName.lowercase().contains(target)
        }

        if (matched != null) {
            val launch = pm.getLaunchIntentForPackage(matched.activityInfo.packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return StepExecutionResult("SUCCESS", "Launched ${matched.loadLabel(pm)}.")
            }
        }
        return StepExecutionResult("FAILED", "Couldn't find an installed app matching \"$nameOrPackage\".")
    }

    private fun openSettings(panel: String): StepExecutionResult {
        val action = when (panel.lowercase()) {
            "wifi", "wi-fi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "sound" -> Settings.ACTION_SOUND_SETTINGS
            "accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            "notifications" -> Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return StepExecutionResult("SUCCESS", "Opened $panel settings.")
    }

    private fun webSearch(query: String): StepExecutionResult {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            StepExecutionResult("SUCCESS", "Searching web for \"$query\".")
        } catch (_: Exception) {
            val browser = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(browser)
            StepExecutionResult("SUCCESS", "Opened browser search for \"$query\".")
        }
    }

    private fun readBattery(): StepExecutionResult {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val statusIntent = context.registerReceiver(null, filter)
        val level = statusIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = statusIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val plugged = statusIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        if (level < 0 || scale <= 0) {
            return StepExecutionResult("FAILED", "Unable to read battery level.")
        }
        val pct = (level * 100) / scale
        val charging = if (plugged != 0) " and charging" else ""
        return StepExecutionResult("SUCCESS", "Battery is at $pct%$charging.")
    }

    fun shareText(text: String): StepExecutionResult {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(send, "Share with Zuby").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        return StepExecutionResult("SUCCESS", "Opened share sheet.")
    }

    private fun openSmsDraft(recipient: String, body: String): StepExecutionResult {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(recipient)}")).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return StepExecutionResult("SUCCESS", "Prepared SMS draft.")
    }

    private fun openDialer(number: String): StepExecutionResult {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return StepExecutionResult("SUCCESS", "Opened dialer for $number.")
    }

    fun openAccessibilitySettings() {
        openSettings("accessibility")
    }

    fun openNotificationListenerSettings() {
        openSettings("notifications")
    }
}

package com.example.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ScreenNodeSnapshot(
    val label: String,
    val className: String,
    val clickable: Boolean,
    val editable: Boolean,
    val scrollable: Boolean,
)

class ZubyAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Screen reading is performed strictly on demand when the user asks Zuby.
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
        super.onDestroy()
    }

    fun captureScreenSnapshot(maxNodes: Int = 45): List<ScreenNodeSnapshot> {
        val root = rootInActiveWindow ?: return emptyList()
        val result = mutableListOf<ScreenNodeSnapshot>()
        traverse(root, result, maxNodes)
        _lastSnapshot.value = result
        return result
    }

    private fun traverse(
        node: AccessibilityNodeInfo?,
        out: MutableList<ScreenNodeSnapshot>,
        maxNodes: Int,
    ) {
        if (node == null || out.size >= maxNodes) return
        val label = node.text?.toString()?.trim()
            ?.ifBlank { node.contentDescription?.toString()?.trim() }
            .orEmpty()
        if (label.isNotEmpty() || node.isEditable) {
            out.add(
                ScreenNodeSnapshot(
                    label = label.ifBlank { "Input field" }.take(80),
                    className = node.className?.toString()?.substringAfterLast(".") ?: "View",
                    clickable = node.isClickable,
                    editable = node.isEditable,
                    scrollable = node.isScrollable,
                )
            )
        }
        for (i in 0 until node.childCount) {
            if (out.size >= maxNodes) break
            traverse(node.getChild(i), out, maxNodes)
        }
    }

    fun tapByText(target: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val needle = target.trim().lowercase()
        val matched = findNode(root) { node ->
            val t = node.text?.toString()?.lowercase().orEmpty()
            val d = node.contentDescription?.toString()?.lowercase().orEmpty()
            (t.contains(needle) || d.contains(needle)) && (t.isNotEmpty() || d.isNotEmpty())
        } ?: return false

        var clickable: AccessibilityNodeInfo? = matched
        while (clickable != null && !clickable.isClickable) {
            clickable = clickable.parent
        }
        return (clickable ?: matched).performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    fun typeText(payload: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val target = findNode(root) { it.isEditable && it.isFocused }
            ?: findNode(root) { it.isEditable }
            ?: return false
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, payload)
        }
        return target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun scroll(direction: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val action = if (direction.equals("up", ignoreCase = true)) {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        }
        val scrollable = findNode(root) { it.isScrollable }
        if (scrollable != null && scrollable.performAction(action)) {
            return true
        }
        // Fallback swipe gesture
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels * 0.5f
        val startY = if (direction.equals("up", true)) metrics.heightPixels * 0.35f else metrics.heightPixels * 0.72f
        val endY = if (direction.equals("up", true)) metrics.heightPixels * 0.72f else metrics.heightPixels * 0.35f
        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 260))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun performGlobal(actionType: String): Boolean {
        return when (actionType) {
            "GLOBAL_BACK" -> performGlobalAction(GLOBAL_ACTION_BACK)
            "GLOBAL_HOME" -> performGlobalAction(GLOBAL_ACTION_HOME)
            "GLOBAL_RECENTS" -> performGlobalAction(GLOBAL_ACTION_RECENTS)
            "GLOBAL_NOTIFICATIONS" -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            "GLOBAL_QUICK_SETTINGS" -> performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
            "GLOBAL_SCREENSHOT" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
                } else {
                    false
                }
            }
            else -> false
        }
    }

    private fun findNode(
        root: AccessibilityNodeInfo?,
        predicate: (AccessibilityNodeInfo) -> Boolean,
    ): AccessibilityNodeInfo? {
        if (root == null) return null
        if (predicate(root)) return root
        for (i in 0 until root.childCount) {
            val found = findNode(root.getChild(i), predicate)
            if (found != null) return found
        }
        return null
    }

    companion object {
        @Volatile
        var instance: ZubyAccessibilityService? = null
            private set

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _lastSnapshot = MutableStateFlow<List<ScreenNodeSnapshot>>(emptyList())
        val lastSnapshot: StateFlow<List<ScreenNodeSnapshot>> = _lastSnapshot.asStateFlow()
    }
}

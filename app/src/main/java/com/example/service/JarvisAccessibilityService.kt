package com.example.service

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "JarvisAccessibility"

class JarvisAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
        _isConnected.value = true
        Log.d(TAG, "Jarvis Accessibility Service connected.")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Least-privilege: we do not inspect or capture private window content.
    }

    override fun onInterrupt() {
        Log.d(TAG, "Jarvis Accessibility Service interrupted.")
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        _isConnected.value = false
        super.onDestroy()
    }

    fun performGlobal(action: Int): Boolean = runCatching {
        performGlobalAction(action)
    }.onFailure {
        Log.e(TAG, "Global action $action failed", it)
    }.getOrDefault(false)

    companion object {
        @Volatile
        private var activeInstance: JarvisAccessibilityService? = null

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun goHome(): Boolean = activeInstance?.performGlobal(GLOBAL_ACTION_HOME) ?: false
        fun goBack(): Boolean = activeInstance?.performGlobal(GLOBAL_ACTION_BACK) ?: false
        fun openRecents(): Boolean = activeInstance?.performGlobal(GLOBAL_ACTION_RECENTS) ?: false
        fun openNotifications(): Boolean = activeInstance?.performGlobal(GLOBAL_ACTION_NOTIFICATIONS) ?: false
        fun openQuickSettings(): Boolean = activeInstance?.performGlobal(GLOBAL_ACTION_QUICK_SETTINGS) ?: false

        fun takeScreenshotAction(): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                activeInstance?.performGlobal(GLOBAL_ACTION_TAKE_SCREENSHOT) ?: false
            } else {
                false
            }
        }

        fun lockScreen(): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                activeInstance?.performGlobal(GLOBAL_ACTION_LOCK_SCREEN) ?: false
            } else {
                false
            }
        }
    }
}

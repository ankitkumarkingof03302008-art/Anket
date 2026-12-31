package com.example.core

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.data.DeviceActionResult
import com.example.service.JarvisAccessibilityService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "DeviceControlEngine"

data class QuickAppShortcut(
    val label: String,
    val packageName: String
)

/**
 * Executes supported Android device actions and parses natural Hindi / English / Hinglish commands.
 */
class DeviceControlEngine(private val context: Context) {

    private val hindiAppAliases = mapOf(
        "यूट्यूब" to "youtube",
        "व्हाट्सएप" to "whatsapp",
        "व्हाट्सऐप" to "whatsapp",
        "इंस्टाग्राम" to "instagram",
        "क्रोम" to "chrome",
        "मैप्स" to "maps",
        "कैमरा" to "camera",
        "कैलकुलेटर" to "calculator",
        "सेटिंग्स" to "settings",
        "सेटिंग" to "settings",
        "गैलरी" to "gallery",
        "फोटो" to "photos",
        "जीमेल" to "gmail",
        "अलार्म" to "clock",
        "घड़ी" to "clock",
        "फोन" to "phone",
        "फ़ोन" to "phone",
        "संदेश" to "messages",
        "टेलीग्राम" to "telegram",
        "स्पॉटिफाई" to "spotify"
    )

    fun tryExecuteVoiceCommand(rawInput: String): DeviceActionResult? {
        val normalized = normalizeInput(rawInput)
        if (normalized.isBlank()) return null

        // Accessibility global navigation commands
        if (containsAny(normalized, "go home", "home screen", "होम स्क्रीन", "होम जाओ")) {
            return runGlobalAction(
                label = "Go Home",
                ok = JarvisAccessibilityService.goHome(),
                okMsg = "Returning to Android Home screen.",
                missingMsg = "Enable Jarvis Accessibility Service in Settings to perform Home navigation."
            )
        }
        if (containsAny(normalized, "go back", "press back", "back jao", "पीछे जाओ", "बैक करो")) {
            return runGlobalAction(
                label = "Go Back",
                ok = JarvisAccessibilityService.goBack(),
                okMsg = "Triggered Back navigation.",
                missingMsg = "Enable Jarvis Accessibility Service in Settings to perform Back navigation."
            )
        }
        if (containsAny(normalized, "recent apps", "recents", "रीसेंट ऐप")) {
            return runGlobalAction(
                label = "Recent Apps",
                ok = JarvisAccessibilityService.openRecents(),
                okMsg = "Opened Recent Apps switcher.",
                missingMsg = "Enable Jarvis Accessibility Service in Settings to open Recents."
            )
        }
        if (containsAny(normalized, "notification", "नोटिफिकेशन")) {
            return runGlobalAction(
                label = "Notifications",
                ok = JarvisAccessibilityService.openNotifications(),
                okMsg = "Opened notification shade.",
                missingMsg = "Enable Jarvis Accessibility Service in Settings to open Notifications."
            )
        }
        if (containsAny(normalized, "quick settings", "control panel", "क्विक सेटिंग")) {
            return runGlobalAction(
                label = "Quick Settings",
                ok = JarvisAccessibilityService.openQuickSettings(),
                okMsg = "Opened Quick Settings panel.",
                missingMsg = "Enable Jarvis Accessibility Service in Settings to open Quick Settings."
            )
        }
        if (containsAny(normalized, "screenshot", "स्क्रीनशॉट")) {
            return runGlobalAction(
                label = "Screenshot",
                ok = JarvisAccessibilityService.takeScreenshotAction(),
                okMsg = "Screenshot requested.",
                missingMsg = "Enable Jarvis Accessibility Service (Android 9+) to take screenshots."
            )
        }
        if (containsAny(normalized, "lock screen", "स्क्रीन लॉक")) {
            return runGlobalAction(
                label = "Lock Screen",
                ok = JarvisAccessibilityService.lockScreen(),
                okMsg = "Locking device screen.",
                missingMsg = "Enable Jarvis Accessibility Service (Android 9+) to lock screen."
            )
        }

        // Volume controls
        if (containsAny(normalized, "volume up", "increase volume", "आवाज़ बढ़ाओ", "आवाज बढ़ाओ", "वॉल्यूम बढ़ाओ")) {
            return adjustVolume(AudioManager.ADJUST_RAISE, "Volume increased")
        }
        if (containsAny(normalized, "volume down", "decrease volume", "आवाज़ कम", "आवाज कम", "वॉल्यूम कम")) {
            return adjustVolume(AudioManager.ADJUST_LOWER, "Volume decreased")
        }
        if (containsAny(normalized, "mute volume", "mute sound", "म्यूट करो", "साइलेंट")) {
            return adjustVolume(AudioManager.ADJUST_MUTE, "Media audio muted")
        }

        // Android Settings deep links
        if (containsAny(normalized, "wifi", "wi-fi", "वाईफाई", "वाई-फाई")) {
            return openSettingsIntent(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi Settings")
        }
        if (containsAny(normalized, "bluetooth", "ब्लूटूथ")) {
            return openSettingsIntent(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth Settings")
        }
        if (containsAny(normalized, "display setting", "brightness", "ब्राइटनेस", "डिस्प्ले सेटिंग")) {
            return openSettingsIntent(Settings.ACTION_DISPLAY_SETTINGS, "Display Settings")
        }
        if (containsAny(normalized, "battery setting", "battery", "बैटरी सेटिंग")) {
            return openSettingsIntent(Settings.ACTION_BATTERY_SAVER_SETTINGS, "Battery Settings")
        }
        if (containsAny(normalized, "sound setting", "साउंड सेटिंग")) {
            return openSettingsIntent(Settings.ACTION_SOUND_SETTINGS, "Sound Settings")
        }
        if (containsAny(normalized, "accessibility", "एक्सेसिबिलिटी")) {
            return openSettingsIntent(Settings.ACTION_ACCESSIBILITY_SETTINGS, "Accessibility Settings")
        }
        if (containsAny(normalized, "app setting", "installed app", "ऐप सेटिंग")) {
            return openSettingsIntent(Settings.ACTION_APPLICATION_SETTINGS, "App Settings")
        }
        if (containsAny(normalized, "open settings", "settings kholo", "सेटिंग खोलो", "सेटिंग्स खोलो")) {
            return openSettingsIntent(Settings.ACTION_SETTINGS, "Android Settings")
        }

        // Instant offline Time & Date readouts in Hindi / English
        if (containsAny(normalized, "what time", "time kya", "समय क्या", "टाइम क्या", "kitne baje", "कितने बजे")) {
            val formatted = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            val msg = if (isDevanagari(rawInput)) "अभी समय $formatted है।" else "The current time is $formatted."
            return DeviceActionResult("Current Time", true, msg, "TIME")
        }
        if (containsAny(normalized, "today's date", "what date", "aaj ki tarikh", "आज की तारीख", "तारीख क्या")) {
            val formatted = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())
            val msg = if (isDevanagari(rawInput)) "आज $formatted है।" else "Today is $formatted."
            return DeviceActionResult("Today's Date", true, msg, "DATE")
        }

        // Alarm, Timer & Dialer shortcuts (zero extra runtime permission)
        if (containsAny(normalized, "show alarm", "open alarm", "alarm kholo", "अलार्म खोलो")) {
            return launchIntentSafe(Intent(AlarmClock.ACTION_SHOW_ALARMS), "Alarms", "CLOCK")
        }
        if (containsAny(normalized, "show timer", "open timer", "timer kholo", "टाइमर खोलो")) {
            return launchIntentSafe(Intent(AlarmClock.ACTION_SHOW_TIMERS), "Timers", "CLOCK")
        }
        if (containsAny(normalized, "open dialer", "open phone", "dialer kholo", "फोन खोलो", "फ़ोन खोलो", "call someone")) {
            return launchIntentSafe(Intent(Intent.ACTION_DIAL), "Phone Dialer", "DIALER")
        }

        // Camera shortcut
        if (containsAny(normalized, "open camera", "camera kholo", "कैमरा खोलो", "take photo")) {
            return launchIntentSafe(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "Camera")
        }

        // Web search shortcut
        val searchPrefixes = listOf("search for ", "search ", "google ", "सर्च करो ", "खोजो ")
        for (prefix in searchPrefixes) {
            if (normalized.startsWith(prefix) && normalized.length > prefix.length + 1) {
                val query = rawInput.trim().drop(prefix.length).trim()
                if (query.isNotEmpty()) {
                    return openWebSearch(query)
                }
            }
        }

        // Generic app launch pattern: "open <app>", "<app> kholo", "<app> खोलो"
        val appTarget = extractAppTarget(normalized)
        if (appTarget != null) {
            val installed = findInstalledApp(appTarget)
            if (installed != null) {
                return launchPackage(installed.packageName, installed.label)
            }
        }

        return null
    }

    fun getQuickLaunchableApps(maxCount: Int = 8): List<QuickAppShortcut> {
        return runCatching {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            pm.queryIntentActivities(mainIntent, 0)
                .map { resolveInfo ->
                    QuickAppShortcut(
                        label = resolveInfo.loadLabel(pm).toString(),
                        packageName = resolveInfo.activityInfo.packageName
                    )
                }
                .filter { it.packageName != context.packageName }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.ROOT) }
                .take(maxCount)
        }.getOrElse {
            Log.e(TAG, "Failed to query launchable apps", it)
            emptyList()
        }
    }

    fun launchPackage(packageName: String, displayName: String): DeviceActionResult {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return DeviceActionResult(displayName, false, "$displayName is not launchable.", "APP_LAUNCH")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return launchIntentSafe(intent, displayName, "APP_LAUNCH")
    }

    fun openSettingsIntent(action: String, label: String): DeviceActionResult {
        val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return launchIntentSafe(intent, label, "SETTINGS")
    }

    fun openAccessibilitySettings(): DeviceActionResult {
        return openSettingsIntent(Settings.ACTION_ACCESSIBILITY_SETTINGS, "Accessibility Settings")
    }

    fun openBatteryOptimizationSettings(): DeviceActionResult {
        return openSettingsIntent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, "Battery Optimization")
    }

    fun openWebSearch(query: String): DeviceActionResult {
        val uri = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return launchIntentSafe(intent, "Search: $query", "WEB_SEARCH")
    }

    fun adjustVolume(direction: Int, successLabel: String): DeviceActionResult {
        return runCatching {
            val audio = context.getSystemService(AudioManager::class.java)
            audio?.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
            DeviceActionResult(successLabel, true, "$successLabel successfully.", "VOLUME")
        }.getOrElse {
            DeviceActionResult("Volume", false, "Could not adjust volume: ${it.localizedMessage}", "VOLUME")
        }
    }

    fun triggerGlobalAction(label: String, execute: () -> Boolean, missingHint: String): DeviceActionResult {
        return runGlobalAction(label, execute(), "$label executed.", missingHint)
    }

    private fun runGlobalAction(
        label: String,
        ok: Boolean,
        okMsg: String,
        missingMsg: String
    ): DeviceActionResult {
        return DeviceActionResult(
            label = label,
            succeeded = ok,
            detail = if (ok) okMsg else missingMsg,
            actionType = "ACCESSIBILITY"
        )
    }

    private fun launchIntentSafe(
        intent: Intent,
        label: String,
        actionType: String = "INTENT"
    ): DeviceActionResult {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            DeviceActionResult(label, true, "Opening $label.", actionType)
        } catch (e: ActivityNotFoundException) {
            DeviceActionResult(label, false, "$label is not available on this device.", actionType)
        } catch (e: Exception) {
            Log.e(TAG, "Failed launching $label", e)
            DeviceActionResult(label, false, "Unable to open $label.", actionType)
        }
    }

    private fun normalizeInput(raw: String): String {
        var text = raw.trim().lowercase(Locale.ROOT)
        hindiAppAliases.forEach { (hi, en) ->
            if (text.contains(hi)) {
                text = text.replace(hi, en)
            }
        }
        return text
    }

    private fun extractAppTarget(normalized: String): String? {
        val openPrefixes = listOf("open ", "launch ", "start ", "run ")
        for (p in openPrefixes) {
            if (normalized.startsWith(p)) {
                return normalized.removePrefix(p).trim().removeSuffix("app").trim().ifEmpty { null }
            }
        }
        val hindiSuffixes = listOf(" खोलो", " ओपन करो", " चलाओ", " kholo", " open karo")
        for (s in hindiSuffixes) {
            if (normalized.endsWith(s)) {
                return normalized.removeSuffix(s).trim().removePrefix("please ").trim().ifEmpty { null }
            }
        }
        return null
    }

    private fun findInstalledApp(query: String): QuickAppShortcut? {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
        val target = query.lowercase(Locale.ROOT)
        val exact = apps.firstOrNull {
            it.loadLabel(pm).toString().lowercase(Locale.ROOT) == target
        }
        val partial = exact ?: apps.firstOrNull {
            val lbl = it.loadLabel(pm).toString().lowercase(Locale.ROOT)
            val pkg = it.activityInfo.packageName.lowercase(Locale.ROOT)
            lbl.contains(target) || pkg.contains(target)
        }
        return partial?.let {
            QuickAppShortcut(
                label = it.loadLabel(pm).toString(),
                packageName = it.activityInfo.packageName
            )
        }
    }

    private fun isDevanagari(text: String): Boolean = text.any { it in '\u0900'..'\u097F' }

    private fun containsAny(text: String, vararg phrases: String): Boolean {
        return phrases.any { text.contains(it) }
    }

    companion object {
        fun classifyCommand(rawInput: String): String {
            val t = rawInput.trim().lowercase(Locale.ROOT)
            return when {
                t.isBlank() -> "EMPTY"
                listOf("time kya", "what time", "समय क्या", "टाइम क्या", "कितने बजे").any { t.contains(it) } -> "TIME"
                listOf("today's date", "what date", "आज की तारीख", "तारीख क्या").any { t.contains(it) } -> "DATE"
                listOf("wifi", "wi-fi", "वाईफाई", "वाई-फाई", "bluetooth", "ब्लूटूथ", "settings", "सेटिंग").any { t.contains(it) } -> "SETTINGS"
                listOf("go home", "go back", "recent", "notification", "screenshot", "होम", "पीछे", "नोटिफिकेशन", "स्क्रीनशॉट").any { t.contains(it) } -> "ACCESSIBILITY"
                listOf("volume", "mute", "आवाज़", "आवाज", "वॉल्यूम").any { t.contains(it) } -> "VOLUME"
                listOf("search ", "google ", "सर्च करो ", "खोजो ").any { t.startsWith(it) } -> "WEB_SEARCH"
                listOf("camera", "कैमरा", "alarm", "अलार्म", "timer", "टाइमर", "dialer", "फ़ोन", "फोन").any { t.contains(it) } -> "INTENT"
                t.startsWith("open ") || t.startsWith("launch ") || t.endsWith(" खोलो") || t.endsWith(" kholo") -> "APP_LAUNCH"
                else -> "AI_QUERY"
            }
        }
    }
}

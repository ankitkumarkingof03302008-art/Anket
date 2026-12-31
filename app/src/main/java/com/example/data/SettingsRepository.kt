package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(name = "jarvis_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
        val LANGUAGE = stringPreferencesKey("language")
        val PERSONALITY = stringPreferencesKey("personality")
        val VOICE_ID = stringPreferencesKey("voice_id")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val CONTINUOUS_VOICE = booleanPreferencesKey("continuous_voice")
        val FACE_STYLE = stringPreferencesKey("face_style")
        val SHOW_FACE_MESH = booleanPreferencesKey("show_face_mesh")
        val FACE_GLOW = floatPreferencesKey("face_glow")
        val BACKGROUND_STANDBY = booleanPreferencesKey("background_standby")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val WAKE_WORD_PHRASE = stringPreferencesKey("wake_word_phrase")
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val USE_CUSTOM_GEMINI_KEY = booleanPreferencesKey("use_custom_gemini_key")
    }

    val settingsFlow: Flow<JarvisSettings> = context.jarvisDataStore.data.map { prefs ->
        val useCustom = prefs[Keys.USE_CUSTOM_GEMINI_KEY] ?: false
        JarvisSettings(
            assistantName = prefs[Keys.ASSISTANT_NAME]?.takeIf { it.isNotBlank() } ?: "JARVIS",
            language = AssistantLanguage.fromId(prefs[Keys.LANGUAGE] ?: AssistantLanguage.BILINGUAL.id),
            personality = AssistantPersonality.fromId(prefs[Keys.PERSONALITY] ?: AssistantPersonality.CLASSIC_JARVIS.id),
            selectedVoiceId = prefs[Keys.VOICE_ID] ?: "jarvis_prime",
            voiceSpeed = (prefs[Keys.VOICE_SPEED] ?: 1.0f).coerceIn(0.6f, 1.8f),
            voicePitch = (prefs[Keys.VOICE_PITCH] ?: 1.0f).coerceIn(0.6f, 1.6f),
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: true,
            continuousVoiceMode = prefs[Keys.CONTINUOUS_VOICE] ?: false,
            faceStyle = FaceStyle.fromId(prefs[Keys.FACE_STYLE] ?: FaceStyle.ARC_CYAN.id),
            showFaceMeshOverlay = prefs[Keys.SHOW_FACE_MESH] ?: true,
            faceGlowIntensity = (prefs[Keys.FACE_GLOW] ?: 0.85f).coerceIn(0.2f, 1.0f),
            backgroundStandbyEnabled = prefs[Keys.BACKGROUND_STANDBY] ?: false,
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
            wakeWordPhrase = prefs[Keys.WAKE_WORD_PHRASE]?.takeIf { it.isNotBlank() } ?: "Hey Jarvis",
            saveHistoryLocally = prefs[Keys.SAVE_HISTORY] ?: true,
            useCustomGeminiKey = useCustom,
            preferredAgentModelLabel = if (useCustom) "Custom Vault Key" else "Firebase AI Logic (Auto)"
        )
    }

    suspend fun updateAssistantName(name: String) {
        context.jarvisDataStore.edit { it[Keys.ASSISTANT_NAME] = name.trim().take(24).ifEmpty { "JARVIS" } }
    }

    suspend fun updateLanguage(language: AssistantLanguage) {
        context.jarvisDataStore.edit { it[Keys.LANGUAGE] = language.id }
    }

    suspend fun updatePersonality(personality: AssistantPersonality) {
        context.jarvisDataStore.edit { it[Keys.PERSONALITY] = personality.id }
    }

    suspend fun updateVoiceId(voiceId: String) {
        context.jarvisDataStore.edit { it[Keys.VOICE_ID] = voiceId }
    }

    suspend fun updateVoiceSpeed(speed: Float) {
        context.jarvisDataStore.edit { it[Keys.VOICE_SPEED] = speed.coerceIn(0.6f, 1.8f) }
    }

    suspend fun updateVoicePitch(pitch: Float) {
        context.jarvisDataStore.edit { it[Keys.VOICE_PITCH] = pitch.coerceIn(0.6f, 1.6f) }
    }

    suspend fun updateAutoSpeak(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun updateContinuousVoice(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.CONTINUOUS_VOICE] = enabled }
    }

    suspend fun updateFaceStyle(style: FaceStyle) {
        context.jarvisDataStore.edit { it[Keys.FACE_STYLE] = style.id }
    }

    suspend fun updateShowFaceMesh(show: Boolean) {
        context.jarvisDataStore.edit { it[Keys.SHOW_FACE_MESH] = show }
    }

    suspend fun updateFaceGlow(intensity: Float) {
        context.jarvisDataStore.edit { it[Keys.FACE_GLOW] = intensity.coerceIn(0.2f, 1.0f) }
    }

    suspend fun updateBackgroundStandby(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.BACKGROUND_STANDBY] = enabled }
    }

    suspend fun updateWakeWord(enabled: Boolean, phrase: String? = null) {
        context.jarvisDataStore.edit {
            it[Keys.WAKE_WORD_ENABLED] = enabled
            if (phrase != null) {
                it[Keys.WAKE_WORD_PHRASE] = phrase.trim().take(28).ifEmpty { "Hey Jarvis" }
            }
        }
    }

    suspend fun updateSaveHistory(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.SAVE_HISTORY] = enabled }
    }

    suspend fun updateUseCustomGeminiKey(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.USE_CUSTOM_GEMINI_KEY] = enabled }
    }
}

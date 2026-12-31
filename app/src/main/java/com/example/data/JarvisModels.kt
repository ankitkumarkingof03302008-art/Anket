package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

enum class AppDestination {
    DASHBOARD,
    VOICE_AI,
    CONTROL_AI,
    SMART_AI,
    VOICES,
    SETTINGS
}

enum class AgentType(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val badge: String,
    val subtitle: String
) {
    VOICE(
        id = "voice",
        titleEn = "VOICE AI",
        titleHi = "वॉइस AI",
        badge = "AGENT 01",
        subtitle = "Hindi & English real-time speech with interruption"
    ),
    CONTROL(
        id = "control",
        titleEn = "MOBILE CONTROL",
        titleHi = "मोबाइल कंट्रोल",
        badge = "AGENT 02",
        subtitle = "Launch apps, settings & Accessibility actions"
    ),
    SMART(
        id = "smart",
        titleEn = "SMART AI",
        titleHi = "स्मार्ट AI",
        badge = "AGENT 03",
        subtitle = "Deep answers, coding, app builder & web lookup"
    );

    companion object {
        fun fromId(id: String): AgentType = entries.firstOrNull { it.id == id } ?: VOICE
    }
}

enum class FaceStyle(
    val id: String,
    val displayName: String,
    val tag: String,
    @DrawableRes val portraitRes: Int
) {
    ARC_CYAN(
        id = "arc_cyan",
        displayName = "Arc Cyan",
        tag = "HOLOGRAPHIC CORE",
        portraitRes = R.drawable.img_jarvis_face_cyan_1798720610377
    ),
    ARIA_NEURAL(
        id = "aria_neural",
        displayName = "Aria Neural",
        tag = "SYNTHETIC MESH",
        portraitRes = R.drawable.img_jarvis_face_aria_1798720612208
    ),
    MARK_GOLD(
        id = "mark_gold",
        displayName = "Mark VII Gold",
        tag = "AMBER MATRIX",
        portraitRes = R.drawable.img_jarvis_face_gold_1798720613942
    );

    companion object {
        fun fromId(id: String): FaceStyle = entries.firstOrNull { it.id == id } ?: ARC_CYAN
    }
}

enum class FaceState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

enum class AssistantLanguage(
    val id: String,
    val label: String,
    val shortCode: String,
    val speechLocaleTag: String
) {
    BILINGUAL("bilingual", "Hindi + English", "HI / EN", "hi-IN"),
    HINDI("hindi", "हिन्दी (Hindi)", "हिन्दी", "hi-IN"),
    ENGLISH("english", "English (India)", "EN-IN", "en-IN");

    companion object {
        fun fromId(id: String): AssistantLanguage = entries.firstOrNull { it.id == id } ?: BILINGUAL
    }
}

enum class AssistantPersonality(
    val id: String,
    val title: String,
    val description: String,
    val instructionHint: String
) {
    CLASSIC_JARVIS(
        id = "classic",
        title = "Classic Jarvis",
        description = "Composed, polite, sharp Iron Man butler tone",
        instructionHint = "Speak politely, crisply, and intelligently like a futuristic personal butler. Address the user warmly (Boss/Sir or आप in Hindi)."
    ),
    FRIENDLY_COMPANION(
        id = "friendly",
        title = "Friendly Dost",
        description = "Warm conversational everyday Hindi & English",
        instructionHint = "Be warm, encouraging, friendly, and natural in everyday Hindi and English."
    ),
    TECH_GENIUS(
        id = "tech",
        title = "Tech Architect",
        description = "Direct technical precision for coding & builds",
        instructionHint = "Respond with expert software engineering precision, clean code, and step-by-step architecture."
    ),
    FAST_EXECUTOR(
        id = "fast",
        title = "Quick Executive",
        description = "Ultra-short, punchy answers under 3 lines",
        instructionHint = "Keep every answer ultra concise, direct, and easy to hear aloud in under two short sentences unless code is requested."
    );

    companion object {
        fun fromId(id: String): AssistantPersonality = entries.firstOrNull { it.id == id } ?: CLASSIC_JARVIS
    }
}

enum class VoiceGender(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    NEUTRAL("Neural")
}

data class VoiceProfile(
    val id: String,
    val name: String,
    val gender: VoiceGender,
    val languageLabel: String,
    val localeTag: String,
    val pitchMultiplier: Float,
    val speedMultiplier: Float,
    val description: String,
    val sampleHi: String,
    val sampleEn: String,
    val prefersLowerPitch: Boolean
)

val ELEVEN_VOICES: List<VoiceProfile> = listOf(
    VoiceProfile(
        id = "jarvis_prime",
        name = "Jarvis Prime",
        gender = VoiceGender.MALE,
        languageLabel = "HI / EN",
        localeTag = "en-IN",
        pitchMultiplier = 0.90f,
        speedMultiplier = 0.98f,
        description = "Composed futuristic command voice",
        sampleHi = "नमस्ते सर, मैं जार्विस प्राइम हूँ। सभी सिस्टम तैयार हैं।",
        sampleEn = "Good day. Jarvis Prime online and ready for your command.",
        prefersLowerPitch = true
    ),
    VoiceProfile(
        id = "friday_nova",
        name = "Friday Nova",
        gender = VoiceGender.FEMALE,
        languageLabel = "HI / EN",
        localeTag = "en-IN",
        pitchMultiplier = 1.09f,
        speedMultiplier = 1.02f,
        description = "Crisp tactical female assistant",
        sampleHi = "हाय, मैं फ्राइडे नोवा हूँ। आज मैं आपकी क्या मदद कर सकती हूँ?",
        sampleEn = "Hello! Friday Nova active. How can I assist you today?",
        prefersLowerPitch = false
    ),
    VoiceProfile(
        id = "aarav_deep",
        name = "Aarav Deep",
        gender = VoiceGender.MALE,
        languageLabel = "Hindi",
        localeTag = "hi-IN",
        pitchMultiplier = 0.80f,
        speedMultiplier = 0.94f,
        description = "Warm deep Hindi narrator tone",
        sampleHi = "नमस्कार! मैं आरव हूँ। हिंदी में मुझसे कुछ भी पूछिए।",
        sampleEn = "Namaskar, I am Aarav Deep, tuned for clear Hindi guidance.",
        prefersLowerPitch = true
    ),
    VoiceProfile(
        id = "ananya_clear",
        name = "Ananya Clear",
        gender = VoiceGender.FEMALE,
        languageLabel = "Hindi",
        localeTag = "hi-IN",
        pitchMultiplier = 1.13f,
        speedMultiplier = 1.00f,
        description = "Bright natural Hindi companion",
        sampleHi = "नमस्ते! मैं अनन्या हूँ। चलिए आपका काम आसान बनाते हैं।",
        sampleEn = "Namaste! Ananya Clear is ready for Hindi and English conversation.",
        prefersLowerPitch = false
    ),
    VoiceProfile(
        id = "vikram_pro",
        name = "Vikram Pro",
        gender = VoiceGender.MALE,
        languageLabel = "EN-IN",
        localeTag = "en-IN",
        pitchMultiplier = 0.92f,
        speedMultiplier = 1.07f,
        description = "Sharp Indian-English executive",
        sampleHi = "विक्रम प्रो ऑनलाइन है। जल्दी से कमांड बताइए।",
        sampleEn = "Vikram Pro speaking. Ready for rapid execution and smart tasks.",
        prefersLowerPitch = true
    ),
    VoiceProfile(
        id = "kavya_soft",
        name = "Kavya Soft",
        gender = VoiceGender.FEMALE,
        languageLabel = "HI / EN",
        localeTag = "hi-IN",
        pitchMultiplier = 1.18f,
        speedMultiplier = 0.90f,
        description = "Calm soothing gentle cadence",
        sampleHi = "नमस्ते, मैं काव्या हूँ। आराम से बात कीजिए, मैं सुन रही हूँ।",
        sampleEn = "Hello, I am Kavya Soft. Take your time, I am listening calmly.",
        prefersLowerPitch = false
    ),
    VoiceProfile(
        id = "orion_british",
        name = "Orion British",
        gender = VoiceGender.MALE,
        languageLabel = "EN-GB",
        localeTag = "en-GB",
        pitchMultiplier = 0.87f,
        speedMultiplier = 0.96f,
        description = "Refined UK holographic AI tone",
        sampleHi = "ओरियन ब्रिटिश सक्रिय है। आपकी सेवा में तैयार हूँ।",
        sampleEn = "At your service. Orion British holographic interface is nominal.",
        prefersLowerPitch = true
    ),
    VoiceProfile(
        id = "aria_studio",
        name = "Aria Studio",
        gender = VoiceGender.FEMALE,
        languageLabel = "EN-US",
        localeTag = "en-US",
        pitchMultiplier = 1.06f,
        speedMultiplier = 1.01f,
        description = "Balanced studio-grade female voice",
        sampleHi = "हैलो! मैं एरिया स्टूडियो हूँ। स्मार्ट सवालों के लिए तैयार।",
        sampleEn = "Hi there, Aria Studio speaking. Every neural channel is calibrated.",
        prefersLowerPitch = false
    ),
    VoiceProfile(
        id = "titan_bass",
        name = "Titan Bass",
        gender = VoiceGender.MALE,
        languageLabel = "HI / EN",
        localeTag = "en-IN",
        pitchMultiplier = 0.70f,
        speedMultiplier = 0.88f,
        description = "Deep cinematic command core",
        sampleHi = "टाइटन बास कोर सक्रिय है। आपका आदेश दर्ज किया जाएगा।",
        sampleEn = "Titan Bass command core online. Awaiting your primary directive.",
        prefersLowerPitch = true
    ),
    VoiceProfile(
        id = "meera_swift",
        name = "Meera Swift",
        gender = VoiceGender.FEMALE,
        languageLabel = "Hindi",
        localeTag = "hi-IN",
        pitchMultiplier = 1.15f,
        speedMultiplier = 1.15f,
        description = "Fast energetic daily helper",
        sampleHi = "नमस्ते! मैं मीरा हूँ, तेज़ और स्मार्ट जवाब के लिए तैयार!",
        sampleEn = "Hey! Meera Swift here, built for super quick answers.",
        prefersLowerPitch = false
    ),
    VoiceProfile(
        id = "nova_neutral",
        name = "Nova Neural",
        gender = VoiceGender.NEUTRAL,
        languageLabel = "Bilingual",
        localeTag = "en-US",
        pitchMultiplier = 1.00f,
        speedMultiplier = 1.04f,
        description = "Clean futuristic synth cadence",
        sampleHi = "नोवा न्यूरल कनेक्टेड है। भाषा हिंदी और इंग्लिश दोनों सक्रिय।",
        sampleEn = "Nova Neural online. Dual-language holographic link established.",
        prefersLowerPitch = false
    )
)

enum class ApiServiceId(val label: String, val subtitle: String) {
    GEMINI("Gemini Core", "Primary reasoning & voice AI"),
    LIVE_VOICE("Gemini Live", "Low-latency voice stream mode"),
    SEARCH("Web Search", "Optional external search key")
}

sealed interface ConnectionStatus {
    data object Idle : ConnectionStatus
    data object Testing : ConnectionStatus
    data class Connected(val message: String, val latencyMs: Long) : ConnectionStatus
    data class Error(val message: String) : ConnectionStatus
}

data class JarvisSettings(
    val assistantName: String = "JARVIS",
    val language: AssistantLanguage = AssistantLanguage.BILINGUAL,
    val personality: AssistantPersonality = AssistantPersonality.CLASSIC_JARVIS,
    val selectedVoiceId: String = "jarvis_prime",
    val voiceSpeed: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val autoSpeakReplies: Boolean = true,
    val continuousVoiceMode: Boolean = false,
    val faceStyle: FaceStyle = FaceStyle.ARC_CYAN,
    val showFaceMeshOverlay: Boolean = true,
    val faceGlowIntensity: Float = 0.85f,
    val backgroundStandbyEnabled: Boolean = false,
    val wakeWordEnabled: Boolean = false,
    val wakeWordPhrase: String = "Hey Jarvis",
    val saveHistoryLocally: Boolean = true,
    val useCustomGeminiKey: Boolean = false,
    val preferredAgentModelLabel: String = "Firebase AI Logic (Auto)"
)

data class DeviceActionResult(
    val label: String,
    val succeeded: Boolean,
    val detail: String,
    val actionType: String
)

data class ChatMessage(
    val id: Long = 0L,
    val agentType: AgentType,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val actionTag: String? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

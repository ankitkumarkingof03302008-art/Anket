package com.example

import com.example.core.DeviceControlEngine
import com.example.core.SecureKeyVault
import com.example.data.AgentType
import com.example.data.ELEVEN_VOICES
import com.example.data.FaceStyle
import com.example.data.VoiceGender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JarvisUnitTest {

    @Test
    fun `eleven unique voice profiles exist with male and female choices`() {
        assertEquals(11, ELEVEN_VOICES.size)
        val ids = ELEVEN_VOICES.map { it.id }.toSet()
        assertEquals(11, ids.size)
        assertTrue(ELEVEN_VOICES.any { it.gender == VoiceGender.MALE })
        assertTrue(ELEVEN_VOICES.any { it.gender == VoiceGender.FEMALE })
        ELEVEN_VOICES.forEach { voice ->
            assertTrue("Pitch out of range for ${voice.name}", voice.pitchMultiplier in 0.6f..1.5f)
            assertTrue("Speed out of range for ${voice.name}", voice.speedMultiplier in 0.7f..1.5f)
            assertTrue("Missing Hindi sample for ${voice.name}", voice.sampleHi.isNotBlank())
            assertTrue("Missing English sample for ${voice.name}", voice.sampleEn.isNotBlank())
        }
    }

    @Test
    fun `three agents and three face styles are defined`() {
        assertEquals(3, AgentType.entries.size)
        assertEquals(3, FaceStyle.entries.size)
    }

    @Test
    fun `secure vault masking hides secret characters`() {
        val masked = SecureKeyVault.maskKey("AIzaSySecretKey1234567890")
        assertFalse(masked.contains("SecretKey"))
        assertTrue(masked.startsWith("AIza"))
        assertTrue(masked.endsWith("7890"))
        assertEquals("••••••••", SecureKeyVault.maskKey("short"))
    }

    @Test
    fun `device control classifies Hindi and English voice commands`() {
        assertEquals("TIME", DeviceControlEngine.classifyCommand("समय क्या हुआ है"))
        assertEquals("TIME", DeviceControlEngine.classifyCommand("What time is it?"))
        assertEquals("DATE", DeviceControlEngine.classifyCommand("आज की तारीख बताओ"))
        assertEquals("SETTINGS", DeviceControlEngine.classifyCommand("वाईफाई खोलो"))
        assertEquals("SETTINGS", DeviceControlEngine.classifyCommand("Open bluetooth settings"))
        assertEquals("ACCESSIBILITY", DeviceControlEngine.classifyCommand("स्क्रीनशॉट लो"))
        assertEquals("ACCESSIBILITY", DeviceControlEngine.classifyCommand("Go home"))
        assertEquals("VOLUME", DeviceControlEngine.classifyCommand("आवाज़ बढ़ाओ"))
        assertEquals("WEB_SEARCH", DeviceControlEngine.classifyCommand("search Kotlin Compose"))
        assertEquals("INTENT", DeviceControlEngine.classifyCommand("कैमरा खोलो"))
        assertEquals("APP_LAUNCH", DeviceControlEngine.classifyCommand("YouTube खोलो"))
        assertEquals("AI_QUERY", DeviceControlEngine.classifyCommand("Explain black holes simply"))
    }

    @Test
    fun `audio turn parser extracts user transcript and assistant reply`() {
        val parsed = com.example.data.JarvisAiRepository.parseAudioTurn(
            "USER: आज मौसम कैसा है?\nREPLY: आज का मौसम साफ और सुहावना है।"
        )
        assertEquals("आज मौसम कैसा है?", parsed.transcript)
        assertEquals("आज का मौसम साफ और सुहावना है।", parsed.reply)

        val fallback = com.example.data.JarvisAiRepository.parseAudioTurn("Direct reply text")
        assertEquals("Voice message", fallback.transcript)
        assertEquals("Direct reply text", fallback.reply)
    }
}

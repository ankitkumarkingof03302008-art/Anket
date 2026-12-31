package com.example.data

import android.util.Log
import com.example.core.SecureKeyVault
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import android.util.Base64
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "JarvisAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class JarvisAiRepository(
    private val keyVault: SecureKeyVault
) {
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(40, TimeUnit.SECONDS)
            .build()
    }

    private fun buildSystemPrompt(
        settings: JarvisSettings,
        agentType: AgentType
    ): String {
        val langRule = when (settings.language) {
            AssistantLanguage.HINDI -> "Always reply primarily in clear, natural Hindi (Devanagari script). Keep code identifiers in English."
            AssistantLanguage.ENGLISH -> "Always reply in clear, natural English."
            AssistantLanguage.BILINGUAL -> "Mirror the user's language naturally: reply in Hindi (Devanagari) when spoken/typed in Hindi or Hinglish, and in English when spoken/typed in English."
        }
        val agentRole = when (agentType) {
            AgentType.VOICE -> "You are the VOICE AI module — conversational, swift, natural to read aloud. Avoid heavy markdown symbols so text-to-speech sounds fluid and human. Keep spoken replies concise unless asked for detail."
            AgentType.CONTROL -> "You are the MOBILE CONTROL AI module. Help the user launch Android apps, adjust settings, or execute device actions clearly. Explain briefly what action was triggered or guide the user if Accessibility permission is needed."
            AgentType.SMART -> "You are the SMART AI module — an expert scientist, software engineer, and Android app architect. Provide accurate answers, clean fenced code blocks when writing code, and clear step-by-step guidance. Note honestly if a question requires live internet data beyond your knowledge cutoff."
        }
        return buildString {
            appendLine("Your name is ${settings.assistantName}, a futuristic personal AI assistant inspired by Iron Man's JARVIS computer.")
            appendLine(agentRole)
            appendLine(settings.personality.instructionHint)
            appendLine(langRule)
        }.trim()
    }

    private fun createFirebaseModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemInstructionText) }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        systemPrompt: String,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = createFirebaseModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            systemInstructionText = systemPrompt
        )
        val fallback = createFirebaseModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            systemInstructionText = systemPrompt
        )

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        agentType: AgentType,
        settings: JarvisSettings,
        recentHistory: List<ChatMessage>,
        userMessage: String,
        onChunk: (accumulatedText: String) -> Unit
    ): String {
        val systemPrompt = buildSystemPrompt(settings, agentType)

        if (settings.useCustomGeminiKey) {
            val customKey = keyVault.getActiveKeyForService(ApiServiceId.GEMINI.name)
            if (!customKey.isNullOrBlank()) {
                return callCustomGeminiKey(
                    apiKey = customKey,
                    systemPrompt = systemPrompt,
                    recentHistory = recentHistory,
                    userMessage = userMessage,
                    onChunk = onChunk
                )
            }
        }

        val chatHistory: List<Content> = recentHistory
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        return runWithFallback(systemPrompt) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            val result = buffer.toString()
            if (result.isBlank()) {
                throw IllegalStateException("AI returned an empty response. Please try again.")
            }
            result
        }
    }

    /**
     * Optional path used strictly when the user saves and activates their own Gemini key in
     * Settings -> API Key Vault.
     */
    private suspend fun callCustomGeminiKey(
        apiKey: String,
        systemPrompt: String,
        recentHistory: List<ChatMessage>,
        userMessage: String,
        onChunk: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val contentsArray = JSONArray()
        recentHistory.filter { !it.isError && it.text.isNotBlank() }.takeLast(10).forEach { msg ->
            contentsArray.put(
                JSONObject().apply {
                    put("role", if (msg.isUser) "user" else "model")
                    put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                }
            )
        }
        contentsArray.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
            }
        )

        val bodyJson = JSONObject().apply {
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            put("contents", contentsArray)
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Custom key HTTP ${response.code}: ${extractErrorMessage(raw)}")
            }
            val parsed = JSONObject(raw)
            val text = parsed.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
            if (text.isBlank()) {
                throw IllegalStateException("Custom key returned an empty response.")
            }
            onChunk(text)
            text
        }
    }

    suspend fun testConnection(settings: JarvisSettings): ConnectionStatus {
        val startMs = System.currentTimeMillis()
        return try {
            if (settings.useCustomGeminiKey) {
                val customKey = keyVault.getActiveKeyForService(ApiServiceId.GEMINI.name)
                if (customKey.isNullOrBlank()) {
                    return ConnectionStatus.Error("No active custom Gemini key found in vault.")
                }
                val reply = callCustomGeminiKey(
                    apiKey = customKey,
                    systemPrompt = "Reply with only: ONLINE",
                    recentHistory = emptyList(),
                    userMessage = "Ping",
                    onChunk = {}
                )
                val latency = System.currentTimeMillis() - startMs
                ConnectionStatus.Connected("Custom key verified (${reply.take(20)})", latency)
            } else {
                val model = createFirebaseModel(
                    modelName = "gemini-3.5-flash-lite",
                    level = ThinkingLevel.MINIMAL,
                    systemInstructionText = "Reply with only: ONLINE"
                )
                val response = withTimeout(20_000L) {
                    model.generateContent("Ping")
                }
                val latency = System.currentTimeMillis() - startMs
                val text = response.text?.trim().orEmpty()
                if (text.isNotEmpty()) {
                    ConnectionStatus.Connected("Firebase AI Logic Online ($text)", latency)
                } else {
                    ConnectionStatus.Error("Empty response from Firebase AI Logic.")
                }
            }
        } catch (e: TimeoutCancellationException) {
            ConnectionStatus.Error("Connection timed out after 20s.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Connection test failed", e)
            ConnectionStatus.Error(e.localizedMessage ?: "Connection test failed.")
        }
    }

    suspend fun transcribeAndReplyFromAudio(
        agentType: AgentType,
        settings: JarvisSettings,
        audioBytes: ByteArray,
        mimeType: String
    ): AudioTurnResult {
        val systemPrompt = buildSystemPrompt(settings, agentType)
        val instruction = """
            Listen carefully to the attached user voice recording (it may be Hindi, Hinglish, or English).
            Respond in EXACTLY this two-line format:
            USER: <exact short transcript of what the user said>
            REPLY: <your helpful natural response matching the user's language>
        """.trimIndent()

        val rawResponse = if (settings.useCustomGeminiKey) {
            val customKey = keyVault.getActiveKeyForService(ApiServiceId.GEMINI.name)
            if (!customKey.isNullOrBlank()) {
                callCustomGeminiAudio(customKey, systemPrompt, audioBytes, mimeType, instruction)
            } else {
                callFirebaseAudio(systemPrompt, audioBytes, mimeType, instruction)
            }
        } else {
            callFirebaseAudio(systemPrompt, audioBytes, mimeType, instruction)
        }

        return parseAudioTurn(rawResponse)
    }

    private suspend fun callFirebaseAudio(
        systemPrompt: String,
        audioBytes: ByteArray,
        mimeType: String,
        instruction: String
    ): String {
        val promptContent = content {
            inlineData(audioBytes, mimeType)
            text(instruction)
        }
        return runWithFallback(systemPrompt) { model ->
            val response = model.generateContent(promptContent)
            response.text?.trim().orEmpty().ifBlank {
                throw IllegalStateException("AI could not understand the audio clip. Please try again.")
            }
        }
    }

    private suspend fun callCustomGeminiAudio(
        apiKey: String,
        systemPrompt: String,
        audioBytes: ByteArray,
        mimeType: String,
        instruction: String
    ): String = withContext(Dispatchers.IO) {
        val b64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
        val parts = JSONArray().apply {
            put(
                JSONObject().put(
                    "inline_data",
                    JSONObject().put("mime_type", mimeType).put("data", b64Audio)
                )
            )
            put(JSONObject().put("text", instruction))
        }
        val bodyJson = JSONObject().apply {
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
        }
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent")
            .addHeader("x-goog-api-key", apiKey)
            .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Custom audio HTTP ${response.code}: ${extractErrorMessage(raw)}")
            }
            JSONObject(raw).optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
                .ifBlank { throw IllegalStateException("Empty audio response from custom key.") }
        }
    }

    private fun extractErrorMessage(raw: String): String = runCatching {
        JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty().ifBlank { raw.take(140) }
    }.getOrDefault(raw.take(140))

    companion object {
        fun parseAudioTurn(raw: String): AudioTurnResult {
            val cleaned = raw.trim()
            val userIdx = cleaned.indexOf("USER:")
            val replyIdx = cleaned.indexOf("REPLY:")
            return if (userIdx >= 0 && replyIdx > userIdx) {
                val transcript = cleaned.substring(userIdx + 5, replyIdx).trim().ifEmpty { "Voice message" }
                val reply = cleaned.substring(replyIdx + 6).trim().ifEmpty { cleaned }
                AudioTurnResult(transcript = transcript, reply = reply)
            } else {
                AudioTurnResult(transcript = "Voice message", reply = cleaned)
            }
        }
    }
}

data class AudioTurnResult(
    val transcript: String,
    val reply: String
)

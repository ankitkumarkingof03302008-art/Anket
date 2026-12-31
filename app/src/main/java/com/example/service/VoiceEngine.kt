package com.example.service

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.AssistantLanguage
import com.example.data.ELEVEN_VOICES
import com.example.data.VoiceProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin

private const val TAG = "VoiceEngine"
private const val MAX_AUDIO_RECORD_MS = 12_000L

/**
 * Dual-mode Android Voice Engine built to work reliably across phones and emulators:
 * 1) Primary: Android SpeechRecognizer (live partial transcript + RMS wave).
 * 2) Automatic Fallback: Native MediaRecorder AAC capture -> Gemini multimodal audio AI
 *    (zero dependency on Google Speech Services; handles Hindi, Hinglish & English directly).
 */
class VoiceEngine(
    private val context: Context,
    private val onFinalSpeechResult: (String) -> Unit,
    private val onAudioClipCaptured: (ByteArray, String) -> Unit = { _, _ -> },
    private val onSpeechError: (String) -> Unit,
    private val onSpeechPlaybackComplete: () -> Unit = {}
) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var mediaRecorder: MediaRecorder? = null
    private var audioOutputFile: File? = null
    private var recordStartMs: Long = 0L
    private var activeLanguage: AssistantLanguage = AssistantLanguage.BILINGUAL
    private var usingFallbackRecorder = false
    private var speechServiceFailedThisSession = false
    private var ttsReady = false
    private var lipSyncTick = 0L

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    // Normalized 0f..1f energy driving animated AI face lips, halo & waveform
    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _availableVoicesCount = MutableStateFlow(0)
    val availableVoicesCount: StateFlow<Int> = _availableVoicesCount.asStateFlow()

    private val _micModeLabel = MutableStateFlow("")
    val micModeLabel: StateFlow<String> = _micModeLabel.asStateFlow()

    private val lipSyncRunnable = object : Runnable {
        override fun run() {
            if (_isSpeaking.value) {
                lipSyncTick++
                val w1 = abs(sin(lipSyncTick * 0.42))
                val w2 = abs(sin(lipSyncTick * 0.89 + 0.7))
                val pause = if ((lipSyncTick % 19L) in 16L..18L) 0.14 else 1.0
                val amp = ((w1 * 0.58 + w2 * 0.42) * pause).toFloat().coerceIn(0.08f, 1.0f)
                _audioLevel.value = amp
                mainHandler.postDelayed(this, 55L)
            } else if (!_isListening.value) {
                _audioLevel.value = 0f
            }
        }
    }

    private val amplitudePollRunnable = object : Runnable {
        override fun run() {
            val recorder = mediaRecorder ?: return
            if (!usingFallbackRecorder || !_isListening.value) return

            val amp = runCatching { recorder.maxAmplitude }.getOrDefault(0)
            val normalized = (amp / 14000f).coerceIn(0.06f, 1.0f)
            _audioLevel.value = normalized

            if (System.currentTimeMillis() - recordStartMs >= MAX_AUDIO_RECORD_MS) {
                finishFallbackRecordingAndSend()
                return
            }
            mainHandler.postDelayed(this, 65L)
        }
    }

    init {
        mainHandler.post {
            tts = TextToSpeech(context.applicationContext, this)
        }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (!ttsReady) {
            Log.e(TAG, "TextToSpeech failed to initialize: status=$status")
            return
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mainHandler.post {
                    _isSpeaking.value = true
                    lipSyncTick = 0L
                    mainHandler.removeCallbacks(lipSyncRunnable)
                    mainHandler.post(lipSyncRunnable)
                }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    _isSpeaking.value = false
                    _audioLevel.value = 0f
                    mainHandler.removeCallbacks(lipSyncRunnable)
                    onSpeechPlaybackComplete()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    _isSpeaking.value = false
                    _audioLevel.value = 0f
                    mainHandler.removeCallbacks(lipSyncRunnable)
                }
            }
        })
        _availableVoicesCount.value = tts?.voices?.size ?: 0
        Log.d(TAG, "TTS ready with ${_availableVoicesCount.value} system voices.")
    }

    fun startListening(language: AssistantLanguage, forceAudioRecorder: Boolean = false) {
        activeLanguage = language
        mainHandler.post {
            // Stop TTS first and let audio routing settle briefly before opening the microphone.
            val wasSpeaking = _isSpeaking.value
            stopSpeakingInternal()
            val delayMs = if (wasSpeaking) 180L else 0L
            mainHandler.postDelayed({
                if (forceAudioRecorder || speechServiceFailedThisSession || !SpeechRecognizer.isRecognitionAvailable(context)) {
                    startFallbackMediaRecorder(language)
                } else {
                    startSystemSpeechRecognizer(language)
                }
            }, delayMs)
        }
    }

    private fun startSystemSpeechRecognizer(language: AssistantLanguage) {
        usingFallbackRecorder = false
        destroyRecognizer()
        releaseRecorder(deleteFile = true)

        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                    _micModeLabel.value = "LIVE MIC"
                    _partialTranscript.value = if (language == AssistantLanguage.ENGLISH) {
                        "Listening… speak now"
                    } else {
                        "सुन रहा हूँ… बोलिए"
                    }
                }

                override fun onBeginningOfSpeech() {
                    _isListening.value = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.06f, 1f)
                    _audioLevel.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    // Wait for onResults/onError
                }

                override fun onError(error: Int) {
                    Log.w(TAG, "SpeechRecognizer error=$error")
                    destroyRecognizer()

                    val shouldFallbackToRecorder = error in setOf(
                        SpeechRecognizer.ERROR_CLIENT,
                        SpeechRecognizer.ERROR_AUDIO,
                        SpeechRecognizer.ERROR_SERVER,
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                        10, // ERROR_TOO_MANY_REQUESTS
                        11, // ERROR_SERVER_DISCONNECTED
                        12, // ERROR_LANGUAGE_NOT_SUPPORTED
                        13  // ERROR_LANGUAGE_UNAVAILABLE
                    )

                    if (shouldFallbackToRecorder) {
                        speechServiceFailedThisSession = true
                        Log.i(TAG, "Switching automatically to native MediaRecorder -> Gemini Audio fallback.")
                        startFallbackMediaRecorder(activeLanguage)
                        return
                    }

                    _isListening.value = false
                    _audioLevel.value = 0f
                    _partialTranscript.value = ""
                    _micModeLabel.value = ""

                    val message = when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "माइक की अनुमति दें / Microphone permission required."
                        SpeechRecognizer.ERROR_NO_MATCH ->
                            "आवाज़ साफ़ नहीं मिली / No speech detected. Please speak clearly."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            "सुनने का समय समाप्त / Listening timed out. Tap mic to try again."
                        else ->
                            "Mic error ($error). Tap mic again."
                    }
                    onSpeechError(message)
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _audioLevel.value = 0f
                    _micModeLabel.value = ""
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                        .trim()
                    _partialTranscript.value = ""
                    destroyRecognizer()
                    if (text.isNotEmpty()) {
                        onFinalSpeechResult(text)
                    } else {
                        onSpeechError("आवाज़ साफ़ नहीं मिली / Did not catch that. Please try again.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        _partialTranscript.value = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val localeTag = when (language) {
                AssistantLanguage.HINDI -> "hi-IN"
                AssistantLanguage.ENGLISH -> "en-IN"
                AssistantLanguage.BILINGUAL -> "hi-IN"
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
            }
            recognizer.startListening(intent)
            _isListening.value = true
            _micModeLabel.value = "LIVE MIC"
            Log.d(TAG, "SpeechRecognizer listening started for locale=$localeTag")
        } catch (e: Exception) {
            Log.e(TAG, "SpeechRecognizer failed to launch; falling back to MediaRecorder", e)
            speechServiceFailedThisSession = true
            startFallbackMediaRecorder(language)
        }
    }

    private fun startFallbackMediaRecorder(language: AssistantLanguage) {
        destroyRecognizer()
        releaseRecorder(deleteFile = true)

        try {
            val file = File(context.cacheDir, "jarvis_mic_clip.m4a")
            if (file.exists()) file.delete()
            audioOutputFile = file

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(16_000)
                setAudioEncodingBitRate(64_000)
                setAudioChannels(1)
                setMaxDuration(MAX_AUDIO_RECORD_MS.toInt())
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            usingFallbackRecorder = true
            recordStartMs = System.currentTimeMillis()
            _isListening.value = true
            _micModeLabel.value = "HD AUDIO"
            _partialTranscript.value = if (language == AssistantLanguage.ENGLISH) {
                "Recording… tap mic again when done"
            } else {
                "सुन रहा हूँ… बोलकर माइक दोबारा दबाएँ"
            }
            mainHandler.removeCallbacks(amplitudePollRunnable)
            mainHandler.post(amplitudePollRunnable)
            Log.d(TAG, "Fallback MediaRecorder started successfully.")
        } catch (e: SecurityException) {
            Log.e(TAG, "Microphone permission missing for MediaRecorder", e)
            resetListeningState()
            onSpeechError("माइक की अनुमति दें / Please grant Microphone permission.")
        } catch (e: Exception) {
            Log.e(TAG, "Fallback MediaRecorder failed to start", e)
            releaseRecorder(deleteFile = true)
            resetListeningState()
            onSpeechError("माइक चालू नहीं हो सका / Could not access microphone: ${e.localizedMessage ?: "busy"}")
        }
    }

    private fun finishFallbackRecordingAndSend() {
        mainHandler.removeCallbacks(amplitudePollRunnable)
        val file = audioOutputFile
        val elapsedMs = System.currentTimeMillis() - recordStartMs

        val stoppedOk = runCatching {
            mediaRecorder?.stop()
        }.onFailure {
            Log.w(TAG, "MediaRecorder stop error", it)
        }.isSuccess

        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        usingFallbackRecorder = false
        resetListeningState()

        if (!stoppedOk || file == null || !file.exists() || elapsedMs < 350L || file.length() < 1024L) {
            file?.delete()
            audioOutputFile = null
            onSpeechError("आवाज़ बहुत छोटी थी / Recording too short. Hold/speak a bit longer.")
            return
        }

        val bytes = runCatching { file.readBytes() }.getOrNull()
        file.delete()
        audioOutputFile = null

        if (bytes != null && bytes.isNotEmpty()) {
            onAudioClipCaptured(bytes, "audio/mp4")
        } else {
            onSpeechError("ऑडियो पढ़ने में समस्या / Failed reading recorded audio.")
        }
    }

    fun stopListening() {
        mainHandler.post {
            if (usingFallbackRecorder && mediaRecorder != null) {
                finishFallbackRecordingAndSend()
            } else {
                runCatching { speechRecognizer?.stopListening() }
                resetListeningState()
            }
        }
    }

    fun cancelListening() {
        mainHandler.post {
            mainHandler.removeCallbacks(amplitudePollRunnable)
            destroyRecognizer()
            releaseRecorder(deleteFile = true)
            resetListeningState()
        }
    }

    private fun resetListeningState() {
        _isListening.value = false
        _audioLevel.value = 0f
        _partialTranscript.value = ""
        _micModeLabel.value = ""
    }

    fun speak(
        text: String,
        voiceId: String,
        userSpeed: Float,
        userPitch: Float,
        language: AssistantLanguage
    ) {
        val cleanText = stripMarkdownForSpeech(text)
        if (cleanText.isBlank()) return

        mainHandler.post {
            val engine = tts ?: return@post
            if (!ttsReady) return@post

            val profile = ELEVEN_VOICES.firstOrNull { it.id == voiceId } ?: ELEVEN_VOICES.first()
            applyVoiceProfile(engine, profile, language, userSpeed, userPitch)
            val utteranceId = UUID.randomUUID().toString()
            engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
    }

    fun previewVoice(
        profile: VoiceProfile,
        language: AssistantLanguage,
        userSpeed: Float,
        userPitch: Float
    ) {
        val sample = when (language) {
            AssistantLanguage.HINDI -> profile.sampleHi
            AssistantLanguage.ENGLISH -> profile.sampleEn
            AssistantLanguage.BILINGUAL -> if (profile.localeTag == "hi-IN") profile.sampleHi else profile.sampleEn
        }
        speak(
            text = sample,
            voiceId = profile.id,
            userSpeed = userSpeed,
            userPitch = userPitch,
            language = language
        )
    }

    fun stopSpeaking() {
        mainHandler.post { stopSpeakingInternal() }
    }

    private fun stopSpeakingInternal() {
        runCatching { tts?.stop() }
        _isSpeaking.value = false
        _audioLevel.value = 0f
        mainHandler.removeCallbacks(lipSyncRunnable)
    }

    private fun applyVoiceProfile(
        engine: TextToSpeech,
        profile: VoiceProfile,
        language: AssistantLanguage,
        userSpeed: Float,
        userPitch: Float
    ) {
        val targetLocale = when (language) {
            AssistantLanguage.HINDI -> Locale.forLanguageTag("hi-IN")
            AssistantLanguage.ENGLISH -> Locale.forLanguageTag(
                if (profile.localeTag == "hi-IN") "en-IN" else profile.localeTag
            )
            AssistantLanguage.BILINGUAL -> Locale.forLanguageTag(profile.localeTag)
        }

        val matchingVoices = engine.voices.orEmpty().filter { v ->
            v.locale.language.equals(targetLocale.language, ignoreCase = true)
        }
        val bestVoice = selectDistinctVoice(matchingVoices, profile)
        if (bestVoice != null) {
            engine.voice = bestVoice
        } else {
            engine.language = targetLocale
        }

        val finalPitch = (profile.pitchMultiplier * userPitch).coerceIn(0.55f, 1.85f)
        val finalRate = (profile.speedMultiplier * userSpeed).coerceIn(0.55f, 1.9f)
        engine.setPitch(finalPitch)
        engine.setSpeechRate(finalRate)
    }

    private fun selectDistinctVoice(voices: List<Voice>, profile: VoiceProfile): Voice? {
        if (voices.isEmpty()) return null
        val genderHints = when {
            profile.prefersLowerPitch -> listOf("male", "iom", "end", "ene", "hi-in-x-hie", "hi-in-x-hid")
            else -> listOf("female", "sfg", "hia", "hic", "tpf", "ena", "enc")
        }
        val hinted = voices.firstOrNull { voice ->
            val n = voice.name.lowercase(Locale.ROOT)
            genderHints.any { n.contains(it) }
        }
        if (hinted != null) return hinted
        val index = ELEVEN_VOICES.indexOfFirst { it.id == profile.id }.coerceAtLeast(0)
        return voices[index % voices.size]
    }

    private fun stripMarkdownForSpeech(raw: String): String {
        return raw
            .replace(Regex("```[\\s\\S]*?```"), " Code block displayed on screen. ")
            .replace(Regex("[*#`_~>]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(900)
    }

    private fun destroyRecognizer() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    private fun releaseRecorder(deleteFile: Boolean) {
        mainHandler.removeCallbacks(amplitudePollRunnable)
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        usingFallbackRecorder = false
        if (deleteFile) {
            runCatching { audioOutputFile?.delete() }
            audioOutputFile = null
        }
    }

    fun release() {
        mainHandler.post {
            mainHandler.removeCallbacks(lipSyncRunnable)
            mainHandler.removeCallbacks(amplitudePollRunnable)
            destroyRecognizer()
            releaseRecorder(deleteFile = true)
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
        }
    }
}

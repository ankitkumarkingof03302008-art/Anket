package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DeviceControlEngine
import com.example.core.QuickAppShortcut
import com.example.core.SecureKeyVault
import com.example.core.StoredApiKeyMeta
import com.example.data.AgentType
import com.example.data.ApiServiceId
import com.example.data.AppDestination
import com.example.data.AssistantLanguage
import com.example.data.AssistantPersonality
import com.example.data.ChatMessage
import com.example.data.ConnectionStatus
import com.example.data.DeviceActionResult
import com.example.data.ELEVEN_VOICES
import com.example.data.FaceState
import com.example.data.FaceStyle
import com.example.data.JarvisAiRepository
import com.example.data.JarvisDatabase
import com.example.data.JarvisSettings
import com.example.data.MessageEntity
import com.example.data.SettingsRepository
import com.example.data.VoiceProfile
import com.example.data.toDomain
import com.example.service.JarvisAccessibilityService
import com.example.service.JarvisForegroundService
import com.example.service.VoiceEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "JarvisViewModel"

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val settingsRepo = SettingsRepository(appContext)
    private val database = JarvisDatabase.getInstance(appContext)
    private val messageDao = database.messageDao()
    val keyVault = SecureKeyVault(appContext)
    private val aiRepository = JarvisAiRepository(keyVault)
    private val deviceControl = DeviceControlEngine(appContext)

    private var activeAiJob: Job? = null
    private var continuousSessionActive = false

    private val _currentDestination = MutableStateFlow(AppDestination.DASHBOARD)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val _activeAgent = MutableStateFlow(AgentType.VOICE)
    val activeAgent: StateFlow<AgentType> = _activeAgent.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _streamingMessage = MutableStateFlow<ChatMessage?>(null)
    private val _lastActionBanner = MutableStateFlow<DeviceActionResult?>(null)
    val lastActionBanner: StateFlow<DeviceActionResult?> = _lastActionBanner.asStateFlow()

    private val _connectionStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Idle)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _storedKeys = MutableStateFlow(keyVault.listKeys())
    val storedKeys: StateFlow<List<StoredApiKeyMeta>> = _storedKeys.asStateFlow()

    private val _quickApps = MutableStateFlow<List<QuickAppShortcut>>(emptyList())
    val quickApps: StateFlow<List<QuickAppShortcut>> = _quickApps.asStateFlow()

    private val _statusNotice = MutableStateFlow<String?>(null)
    val statusNotice: StateFlow<String?> = _statusNotice.asStateFlow()

    val settings: StateFlow<JarvisSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, JarvisSettings())

    val voiceEngine: VoiceEngine = VoiceEngine(
        context = appContext,
        onFinalSpeechResult = { spokenText ->
            handleVoiceTranscript(spokenText)
        },
        onAudioClipCaptured = { bytes, mimeType ->
            handleAudioClip(bytes, mimeType)
        },
        onSpeechError = { errMsg ->
            continuousSessionActive = false
            _statusNotice.value = errMsg
        },
        onSpeechPlaybackComplete = {
            if (continuousSessionActive && settings.value.continuousVoiceMode && !_isThinking.value) {
                voiceEngine.startListening(settings.value.language)
            }
        }
    )

    val isListening: StateFlow<Boolean> = voiceEngine.isListening
    val isSpeaking: StateFlow<Boolean> = voiceEngine.isSpeaking
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript
    val audioLevel: StateFlow<Float> = voiceEngine.audioLevel
    val micModeLabel: StateFlow<String> = voiceEngine.micModeLabel
    val systemVoicesCount: StateFlow<Int> = voiceEngine.availableVoicesCount

    val isAccessibilityConnected: StateFlow<Boolean> = JarvisAccessibilityService.isConnected
    val isForegroundServiceRunning: StateFlow<Boolean> = JarvisForegroundService.isRunning

    val faceState: StateFlow<FaceState> = combine(
        voiceEngine.isListening,
        _isThinking,
        voiceEngine.isSpeaking,
        _lastError
    ) { listening, thinking, speaking, error ->
        when {
            listening -> FaceState.LISTENING
            thinking -> FaceState.THINKING
            speaking -> FaceState.SPEAKING
            !error.isNullOrBlank() -> FaceState.ERROR
            else -> FaceState.IDLE
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FaceState.IDLE)

    val totalHistoryCount: StateFlow<Int> = messageDao.observeTotalCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val voiceMessages: StateFlow<List<ChatMessage>> = messageDao.observeByAgent(AgentType.VOICE.id)
        .map { list -> list.map { it.toDomain() } }
        .combine(_streamingMessage) { saved, streaming ->
            if (streaming?.agentType == AgentType.VOICE) saved + streaming else saved
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val controlMessages: StateFlow<List<ChatMessage>> = messageDao.observeByAgent(AgentType.CONTROL.id)
        .map { list -> list.map { it.toDomain() } }
        .combine(_streamingMessage) { saved, streaming ->
            if (streaming?.agentType == AgentType.CONTROL) saved + streaming else saved
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val smartMessages: StateFlow<List<ChatMessage>> = messageDao.observeByAgent(AgentType.SMART.id)
        .map { list -> list.map { it.toDomain() } }
        .combine(_streamingMessage) { saved, streaming ->
            if (streaming?.agentType == AgentType.SMART) saved + streaming else saved
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentTranscriptLine: StateFlow<String> = combine(
        voiceEngine.partialTranscript,
        messageDao.observeRecent(1),
        _streamingMessage,
        settings
    ) { partial, recent, streaming, cfg ->
        when {
            partial.isNotBlank() -> "\"$partial\""
            streaming != null && streaming.text.isNotBlank() -> streaming.text.take(140)
            recent.isNotEmpty() -> recent.first().text.take(140)
            cfg.language == AssistantLanguage.HINDI -> "नमस्ते! बोलिए या कमांड टाइप कीजिए।"
            else -> "Online & ready. Tap the mic or ask anything in Hindi or English."
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        "Online & ready. Tap the mic or ask anything in Hindi or English."
    )

    init {
        viewModelScope.launch {
            _quickApps.value = deviceControl.getQuickLaunchableApps(10)
        }
    }

    fun navigateTo(destination: AppDestination) {
        when (destination) {
            AppDestination.VOICE_AI -> _activeAgent.value = AgentType.VOICE
            AppDestination.CONTROL_AI -> _activeAgent.value = AgentType.CONTROL
            AppDestination.SMART_AI -> _activeAgent.value = AgentType.SMART
            else -> Unit
        }
        _currentDestination.value = destination
    }

    fun navigateBack(): Boolean {
        return if (_currentDestination.value != AppDestination.DASHBOARD) {
            _currentDestination.value = AppDestination.DASHBOARD
            true
        } else {
            false
        }
    }

    fun clearNotice() {
        _statusNotice.value = null
    }

    fun dismissActionBanner() {
        _lastActionBanner.value = null
    }

    fun toggleVoiceSession() {
        when (faceState.value) {
            FaceState.LISTENING -> {
                continuousSessionActive = false
                voiceEngine.stopListening()
            }
            FaceState.SPEAKING, FaceState.THINKING -> {
                interruptAssistant()
                continuousSessionActive = settings.value.continuousVoiceMode
                voiceEngine.startListening(settings.value.language)
            }
            else -> {
                _lastError.value = null
                continuousSessionActive = settings.value.continuousVoiceMode
                voiceEngine.startListening(settings.value.language)
            }
        }
    }

    fun interruptAssistant() {
        continuousSessionActive = false
        activeAiJob?.cancel()
        activeAiJob = null
        _isThinking.value = false
        _streamingMessage.value = null
        voiceEngine.stopSpeaking()
        voiceEngine.cancelListening()
        _statusNotice.value = "Interrupted."
    }

    fun onMicPermissionDenied() {
        continuousSessionActive = false
        _lastError.value = "Microphone permission required"
        _statusNotice.value = "माइक की अनुमति दें / Allow Microphone permission in Settings."
    }

    private fun handleAudioClip(audioBytes: ByteArray, mimeType: String) {
        val targetAgent = _activeAgent.value
        val cfg = settings.value
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _lastError.value = null
            _isThinking.value = true
            _streamingMessage.value = ChatMessage(
                agentType = targetAgent,
                isUser = false,
                text = "आवाज़ समझ रहा हूँ… / Understanding audio…",
                isStreaming = true
            )
            try {
                val turn = aiRepository.transcribeAndReplyFromAudio(
                    agentType = targetAgent,
                    settings = cfg,
                    audioBytes = audioBytes,
                    mimeType = mimeType
                )
                _isThinking.value = false
                _streamingMessage.value = null

                // Also execute direct mobile commands spoken via HD Audio fallback!
                val controlAction = deviceControl.tryExecuteVoiceCommand(turn.transcript)
                if (controlAction != null) {
                    _lastActionBanner.value = controlAction
                    persistIfEnabled(targetAgent, isUser = true, text = turn.transcript, actionTag = controlAction.actionType)
                    persistIfEnabled(
                        targetAgent,
                        isUser = false,
                        text = controlAction.detail,
                        actionTag = if (controlAction.succeeded) "EXECUTED" else "PERMISSION NEEDED",
                        isError = !controlAction.succeeded
                    )
                    if (cfg.autoSpeakReplies) {
                        speakText(controlAction.detail)
                    }
                    return@launch
                }

                persistIfEnabled(targetAgent, isUser = true, text = turn.transcript, actionTag = "HD AUDIO")
                persistIfEnabled(targetAgent, isUser = false, text = turn.reply, actionTag = "VOICE")
                if (cfg.autoSpeakReplies) {
                    voiceEngine.speak(
                        text = turn.reply,
                        voiceId = cfg.selectedVoiceId,
                        userSpeed = cfg.voiceSpeed,
                        userPitch = cfg.voicePitch,
                        language = cfg.language
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Audio processing timed out", e)
                handleAiFailure(targetAgent, "Audio request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio processing failed", e)
                handleAiFailure(targetAgent, e.localizedMessage ?: "Could not process voice clip.")
            }
        }
    }

    private fun handleVoiceTranscript(spokenText: String) {
        val cfg = settings.value
        val cleaned = if (cfg.wakeWordEnabled && cfg.wakeWordPhrase.isNotBlank()) {
            val phrase = cfg.wakeWordPhrase.trim()
            if (spokenText.startsWith(phrase, ignoreCase = true)) {
                spokenText.removePrefix(phrase).trim().ifEmpty { spokenText }
            } else {
                spokenText
            }
        } else {
            spokenText
        }

        // Check if this is a direct mobile control command regardless of current screen
        val actionResult = deviceControl.tryExecuteVoiceCommand(cleaned)
        if (actionResult != null) {
            _lastActionBanner.value = actionResult
            viewModelScope.launch {
                val targetAgent = if (_currentDestination.value == AppDestination.CONTROL_AI) {
                    AgentType.CONTROL
                } else {
                    _activeAgent.value
                }
                persistIfEnabled(targetAgent, isUser = true, text = cleaned, actionTag = actionResult.actionType)
                persistIfEnabled(
                    targetAgent,
                    isUser = false,
                    text = actionResult.detail,
                    actionTag = if (actionResult.succeeded) "ACTION OK" else "PERMISSION NEEDED",
                    isError = !actionResult.succeeded
                )
                if (cfg.autoSpeakReplies) {
                    voiceEngine.speak(
                        text = actionResult.detail,
                        voiceId = cfg.selectedVoiceId,
                        userSpeed = cfg.voiceSpeed,
                        userPitch = cfg.voicePitch,
                        language = cfg.language
                    )
                }
            }
            return
        }

        sendMessage(cleaned, _activeAgent.value, fromVoice = true)
    }

    fun sendMessage(
        rawText: String,
        agentType: AgentType = _activeAgent.value,
        fromVoice: Boolean = false
    ) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        _activeAgent.value = agentType
        _lastError.value = null
        voiceEngine.stopSpeaking()

        // Allow mobile control execution right from the Control chat bar too
        if (agentType == AgentType.CONTROL) {
            val action = deviceControl.tryExecuteVoiceCommand(text)
            if (action != null) {
                _lastActionBanner.value = action
                viewModelScope.launch {
                    persistIfEnabled(agentType, isUser = true, text = text, actionTag = action.actionType)
                    persistIfEnabled(
                        agentType,
                        isUser = false,
                        text = action.detail,
                        actionTag = if (action.succeeded) "EXECUTED" else "ACTION REQUIRED",
                        isError = !action.succeeded
                    )
                    if (settings.value.autoSpeakReplies) {
                        speakText(action.detail)
                    }
                }
                return
            }
        }

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            val cfg = settings.value
            val currentHistory = when (agentType) {
                AgentType.VOICE -> voiceMessages.value
                AgentType.CONTROL -> controlMessages.value
                AgentType.SMART -> smartMessages.value
            }

            persistIfEnabled(agentType, isUser = true, text = text)
            _isThinking.value = true
            _streamingMessage.value = ChatMessage(
                agentType = agentType,
                isUser = false,
                text = "",
                isStreaming = true
            )

            try {
                val reply = aiRepository.streamReply(
                    agentType = agentType,
                    settings = cfg,
                    recentHistory = currentHistory,
                    userMessage = text,
                    onChunk = { accumulated ->
                        _isThinking.value = false
                        _streamingMessage.value = ChatMessage(
                            agentType = agentType,
                            isUser = false,
                            text = accumulated,
                            isStreaming = true
                        )
                    }
                )
                _isThinking.value = false
                _streamingMessage.value = null
                persistIfEnabled(agentType, isUser = false, text = reply)

                if (cfg.autoSpeakReplies || fromVoice) {
                    voiceEngine.speak(
                        text = reply,
                        voiceId = cfg.selectedVoiceId,
                        userSpeed = cfg.voiceSpeed,
                        userPitch = cfg.voicePitch,
                        language = cfg.language
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI stream timed out", e)
                val msg = "Request timed out. Please check internet and retry."
                handleAiFailure(agentType, msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                val msg = e.localizedMessage ?: "AI connection error. Check status in Settings."
                handleAiFailure(agentType, msg)
            }
        }
    }

    private suspend fun handleAiFailure(agentType: AgentType, msg: String) {
        _isThinking.value = false
        _streamingMessage.value = null
        _lastError.value = msg
        persistIfEnabled(agentType, isUser = false, text = msg, isError = true, actionTag = "ERROR")
    }

    private suspend fun persistIfEnabled(
        agentType: AgentType,
        isUser: Boolean,
        text: String,
        actionTag: String? = null,
        isError: Boolean = false
    ) {
        if (settings.value.saveHistoryLocally) {
            messageDao.insert(
                MessageEntity(
                    agentId = agentType.id,
                    isUser = isUser,
                    text = text,
                    timestampMs = System.currentTimeMillis(),
                    actionTag = actionTag,
                    isError = isError
                )
            )
        }
    }

    fun speakText(text: String) {
        val cfg = settings.value
        voiceEngine.speak(
            text = text,
            voiceId = cfg.selectedVoiceId,
            userSpeed = cfg.voiceSpeed,
            userPitch = cfg.voicePitch,
            language = cfg.language
        )
    }

    fun previewVoice(profile: VoiceProfile) {
        val cfg = settings.value
        voiceEngine.previewVoice(
            profile = profile,
            language = cfg.language,
            userSpeed = cfg.voiceSpeed,
            userPitch = cfg.voicePitch
        )
    }

    fun selectVoice(profile: VoiceProfile) {
        viewModelScope.launch {
            settingsRepo.updateVoiceId(profile.id)
            _statusNotice.value = "Voice set to ${profile.name}"
        }
    }

    fun updateAssistantName(name: String) = viewModelScope.launch {
        settingsRepo.updateAssistantName(name)
        _statusNotice.value = "Assistant renamed to ${name.trim().ifEmpty { "JARVIS" }}"
    }

    fun updateLanguage(language: AssistantLanguage) = viewModelScope.launch {
        settingsRepo.updateLanguage(language)
    }

    fun updatePersonality(personality: AssistantPersonality) = viewModelScope.launch {
        settingsRepo.updatePersonality(personality)
    }

    fun updateVoiceSpeed(speed: Float) = viewModelScope.launch {
        settingsRepo.updateVoiceSpeed(speed)
    }

    fun updateVoicePitch(pitch: Float) = viewModelScope.launch {
        settingsRepo.updateVoicePitch(pitch)
    }

    fun updateAutoSpeak(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.updateAutoSpeak(enabled)
    }

    fun updateContinuousVoice(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.updateContinuousVoice(enabled)
        if (!enabled) continuousSessionActive = false
    }

    fun updateFaceStyle(style: FaceStyle) = viewModelScope.launch {
        settingsRepo.updateFaceStyle(style)
    }

    fun updateShowFaceMesh(show: Boolean) = viewModelScope.launch {
        settingsRepo.updateShowFaceMesh(show)
    }

    fun updateFaceGlow(intensity: Float) = viewModelScope.launch {
        settingsRepo.updateFaceGlow(intensity)
    }

    fun updateWakeWord(enabled: Boolean, phrase: String? = null) = viewModelScope.launch {
        settingsRepo.updateWakeWord(enabled, phrase)
    }

    fun updateSaveHistory(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.updateSaveHistory(enabled)
    }

    fun updateUseCustomGeminiKey(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.updateUseCustomGeminiKey(enabled)
        _connectionStatus.value = ConnectionStatus.Idle
    }

    fun toggleForegroundService(enable: Boolean) {
        viewModelScope.launch {
            settingsRepo.updateBackgroundStandby(enable)
            if (enable) {
                runCatching { JarvisForegroundService.start(appContext) }
                    .onFailure { _statusNotice.value = "Grant Microphone & Notification permissions first." }
            } else {
                JarvisForegroundService.stop(appContext)
            }
        }
    }

    // Secure Key Vault CRUD
    fun saveVaultKey(id: String?, label: String, service: ApiServiceId, rawKey: String) {
        val keyId = id ?: UUID.randomUUID().toString()
        keyVault.saveKey(keyId, label, service.name, rawKey, setActive = true)
        _storedKeys.value = keyVault.listKeys()
        _statusNotice.value = "${service.label} key encrypted & stored."
    }

    fun setActiveVaultKey(service: String, id: String?) {
        keyVault.setActiveKey(service, id)
        _storedKeys.value = keyVault.listKeys()
    }

    fun removeVaultKey(id: String) {
        keyVault.removeKey(id)
        _storedKeys.value = keyVault.listKeys()
        _statusNotice.value = "API key removed from secure vault."
    }

    fun testAiConnection() {
        viewModelScope.launch {
            _connectionStatus.value = ConnectionStatus.Testing
            _connectionStatus.value = aiRepository.testConnection(settings.value)
        }
    }

    // Device control actions exposed for Control Panel buttons
    fun launchApp(shortcut: QuickAppShortcut) {
        val res = deviceControl.launchPackage(shortcut.packageName, shortcut.label)
        _lastActionBanner.value = res
    }

    fun openSettingsScreen(action: String, label: String) {
        _lastActionBanner.value = deviceControl.openSettingsIntent(action, label)
    }

    fun openAccessibilitySettings() {
        _lastActionBanner.value = deviceControl.openAccessibilitySettings()
    }

    fun openBatterySettings() {
        _lastActionBanner.value = deviceControl.openBatteryOptimizationSettings()
    }

    fun openWebSearch(query: String) {
        _lastActionBanner.value = deviceControl.openWebSearch(query)
    }

    fun performGlobalDeviceAction(label: String, action: () -> Boolean, missingHint: String) {
        _lastActionBanner.value = deviceControl.triggerGlobalAction(label, action, missingHint)
    }

    fun adjustVolume(direction: Int, label: String) {
        _lastActionBanner.value = deviceControl.adjustVolume(direction, label)
    }

    fun clearHistory(agentType: AgentType? = null) {
        viewModelScope.launch {
            if (agentType == null) {
                messageDao.clearAll()
                _statusNotice.value = "All conversation history cleared."
            } else {
                messageDao.clearAgent(agentType.id)
                _statusNotice.value = "${agentType.titleEn} chat cleared."
            }
        }
    }

    fun currentVoiceProfile(): VoiceProfile {
        val id = settings.value.selectedVoiceId
        return ELEVEN_VOICES.firstOrNull { it.id == id } ?: ELEVEN_VOICES.first()
    }

    override fun onCleared() {
        activeAiJob?.cancel()
        voiceEngine.release()
        super.onCleared()
    }
}

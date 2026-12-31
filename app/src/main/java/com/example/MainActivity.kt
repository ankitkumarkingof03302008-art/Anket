package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.data.AgentType
import com.example.data.AppDestination
import com.example.ui.JarvisViewModel
import com.example.ui.components.HologramBackdrop
import com.example.ui.screens.ChatAgentScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoicesScreen
import com.example.ui.theme.HoloPanelElevated
import com.example.ui.theme.JarvisTheme
import com.example.ui.theme.MarkGold
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // REQUIRED: Configure Firebase App Check with launch intent before UI, ViewModels, or AI calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val viewModel: JarvisViewModel = viewModel()
            JarvisRootApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun JarvisRootApp(viewModel: JarvisViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val faceState by viewModel.faceState.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val recentTranscript by viewModel.recentTranscriptLine.collectAsStateWithLifecycle()
    val systemVoicesCount by viewModel.systemVoicesCount.collectAsStateWithLifecycle()
    val isAccessibilityOn by viewModel.isAccessibilityConnected.collectAsStateWithLifecycle()
    val isBackgroundOn by viewModel.isForegroundServiceRunning.collectAsStateWithLifecycle()
    val totalHistoryCount by viewModel.totalHistoryCount.collectAsStateWithLifecycle()
    val quickApps by viewModel.quickApps.collectAsStateWithLifecycle()
    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val storedKeys by viewModel.storedKeys.collectAsStateWithLifecycle()
    val statusNotice by viewModel.statusNotice.collectAsStateWithLifecycle()
    val actionBanner by viewModel.lastActionBanner.collectAsStateWithLifecycle()

    val voiceMessages by viewModel.voiceMessages.collectAsStateWithLifecycle()
    val controlMessages by viewModel.controlMessages.collectAsStateWithLifecycle()
    val smartMessages by viewModel.smartMessages.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.toggleVoiceSession()
        } else {
            viewModel.onMicPermissionDenied()
        }
    }

    val notificationAndMicLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val micOk = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (micOk) {
            viewModel.toggleForegroundService(true)
        }
    }

    val requestMicAndToggleVoice: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.toggleVoiceSession()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val requestBackgroundServiceToggle: (Boolean) -> Unit = { enable ->
        if (!enable) {
            viewModel.toggleForegroundService(false)
        } else {
            val required = buildList {
                add(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            val missing = required.filter {
                ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
            }
            if (missing.isEmpty()) {
                viewModel.toggleForegroundService(true)
            } else {
                notificationAndMicLauncher.launch(missing.toTypedArray())
            }
        }
    }

    LaunchedEffect(statusNotice) {
        val note = statusNotice ?: return@LaunchedEffect
        val isPermissionNote = note.contains("permission", ignoreCase = true) || note.contains("अनुमति")
        val result = snackbarHostState.showSnackbar(
            message = note,
            actionLabel = if (isPermissionNote) "SETTINGS" else null
        )
        if (result == SnackbarResult.ActionPerformed && isPermissionNote) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
        viewModel.clearNotice()
    }

    LaunchedEffect(actionBanner) {
        if (actionBanner != null) {
            delay(3600L)
            viewModel.dismissActionBanner()
        }
    }

    JarvisTheme(faceStyle = settings.faceStyle) {
        Box(modifier = Modifier.fillMaxSize()) {
            HologramBackdrop(glowIntensity = settings.faceGlowIntensity)

            Crossfade(
                targetState = destination,
                label = "jarvis_screen_transition"
            ) { screen ->
                when (screen) {
                    AppDestination.DASHBOARD -> DashboardScreen(
                        settings = settings,
                        faceState = faceState,
                        audioLevel = audioLevel,
                        recentTranscript = recentTranscript,
                        isAccessibilityOn = isAccessibilityOn,
                        isBackgroundOn = isBackgroundOn,
                        totalHistoryCount = totalHistoryCount,
                        onMicClick = requestMicAndToggleVoice,
                        onNavigate = { viewModel.navigateTo(it) },
                        onSelectFaceStyle = { viewModel.updateFaceStyle(it) },
                        onQuickPrompt = { prompt, agent ->
                            val target = when (agent) {
                                AgentType.VOICE -> AppDestination.VOICE_AI
                                AgentType.CONTROL -> AppDestination.CONTROL_AI
                                AgentType.SMART -> AppDestination.SMART_AI
                            }
                            viewModel.navigateTo(target)
                            viewModel.sendMessage(prompt, agent)
                        }
                    )

                    AppDestination.VOICE_AI -> ChatAgentScreen(
                        agentType = AgentType.VOICE,
                        settings = settings,
                        faceState = faceState,
                        audioLevel = audioLevel,
                        partialTranscript = partialTranscript,
                        messages = voiceMessages,
                        quickApps = quickApps,
                        isAccessibilityConnected = isAccessibilityOn,
                        onBack = { viewModel.navigateBack() },
                        onSend = { viewModel.sendMessage(it, AgentType.VOICE) },
                        onMicClick = requestMicAndToggleVoice,
                        onInterrupt = { viewModel.interruptAssistant() },
                        onSpeak = { viewModel.speakText(it) },
                        onClearChat = { viewModel.clearHistory(AgentType.VOICE) },
                        onWebSearch = { viewModel.openWebSearch(it) },
                        onLaunchApp = { viewModel.launchApp(it) },
                        onOpenSettingsAction = { action, label -> viewModel.openSettingsScreen(action, label) },
                        onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                        onGlobalAction = { lbl, fn, hint -> viewModel.performGlobalDeviceAction(lbl, fn, hint) },
                        onAdjustVolume = { dir, lbl -> viewModel.adjustVolume(dir, lbl) }
                    )

                    AppDestination.CONTROL_AI -> ChatAgentScreen(
                        agentType = AgentType.CONTROL,
                        settings = settings,
                        faceState = faceState,
                        audioLevel = audioLevel,
                        partialTranscript = partialTranscript,
                        messages = controlMessages,
                        quickApps = quickApps,
                        isAccessibilityConnected = isAccessibilityOn,
                        onBack = { viewModel.navigateBack() },
                        onSend = { viewModel.sendMessage(it, AgentType.CONTROL) },
                        onMicClick = requestMicAndToggleVoice,
                        onInterrupt = { viewModel.interruptAssistant() },
                        onSpeak = { viewModel.speakText(it) },
                        onClearChat = { viewModel.clearHistory(AgentType.CONTROL) },
                        onWebSearch = { viewModel.openWebSearch(it) },
                        onLaunchApp = { viewModel.launchApp(it) },
                        onOpenSettingsAction = { action, label -> viewModel.openSettingsScreen(action, label) },
                        onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                        onGlobalAction = { lbl, fn, hint -> viewModel.performGlobalDeviceAction(lbl, fn, hint) },
                        onAdjustVolume = { dir, lbl -> viewModel.adjustVolume(dir, lbl) }
                    )

                    AppDestination.SMART_AI -> ChatAgentScreen(
                        agentType = AgentType.SMART,
                        settings = settings,
                        faceState = faceState,
                        audioLevel = audioLevel,
                        partialTranscript = partialTranscript,
                        messages = smartMessages,
                        quickApps = quickApps,
                        isAccessibilityConnected = isAccessibilityOn,
                        onBack = { viewModel.navigateBack() },
                        onSend = { viewModel.sendMessage(it, AgentType.SMART) },
                        onMicClick = requestMicAndToggleVoice,
                        onInterrupt = { viewModel.interruptAssistant() },
                        onSpeak = { viewModel.speakText(it) },
                        onClearChat = { viewModel.clearHistory(AgentType.SMART) },
                        onWebSearch = { viewModel.openWebSearch(it) },
                        onLaunchApp = { viewModel.launchApp(it) },
                        onOpenSettingsAction = { action, label -> viewModel.openSettingsScreen(action, label) },
                        onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                        onGlobalAction = { lbl, fn, hint -> viewModel.performGlobalDeviceAction(lbl, fn, hint) },
                        onAdjustVolume = { dir, lbl -> viewModel.adjustVolume(dir, lbl) }
                    )

                    AppDestination.VOICES -> VoicesScreen(
                        settings = settings,
                        faceState = faceState,
                        audioLevel = audioLevel,
                        systemVoicesCount = systemVoicesCount,
                        onBack = { viewModel.navigateBack() },
                        onSelectVoice = { viewModel.selectVoice(it) },
                        onPreviewVoice = { viewModel.previewVoice(it) },
                        onStopPreview = { viewModel.voiceEngine.stopSpeaking() },
                        onSpeedChange = { viewModel.updateVoiceSpeed(it) },
                        onPitchChange = { viewModel.updateVoicePitch(it) }
                    )

                    AppDestination.SETTINGS -> SettingsScreen(
                        settings = settings,
                        connectionStatus = connectionStatus,
                        storedKeys = storedKeys,
                        isAccessibilityConnected = isAccessibilityOn,
                        isForegroundServiceRunning = isBackgroundOn,
                        totalHistoryCount = totalHistoryCount,
                        onBack = { viewModel.navigateBack() },
                        onOpenVoices = { viewModel.navigateTo(AppDestination.VOICES) },
                        onUpdateName = { viewModel.updateAssistantName(it) },
                        onUpdateLanguage = { viewModel.updateLanguage(it) },
                        onUpdatePersonality = { viewModel.updatePersonality(it) },
                        onUpdateFaceStyle = { viewModel.updateFaceStyle(it) },
                        onUpdateShowMesh = { viewModel.updateShowFaceMesh(it) },
                        onUpdateGlow = { viewModel.updateFaceGlow(it) },
                        onUpdateAutoSpeak = { viewModel.updateAutoSpeak(it) },
                        onUpdateContinuousVoice = { viewModel.updateContinuousVoice(it) },
                        onUpdateWakeWord = { enabled, phrase -> viewModel.updateWakeWord(enabled, phrase) },
                        onUpdateSaveHistory = { viewModel.updateSaveHistory(it) },
                        onUpdateUseCustomKey = { viewModel.updateUseCustomGeminiKey(it) },
                        onToggleForegroundService = requestBackgroundServiceToggle,
                        onSaveVaultKey = { id, lbl, svc, raw -> viewModel.saveVaultKey(id, lbl, svc, raw) },
                        onSetActiveVaultKey = { svc, id -> viewModel.setActiveVaultKey(svc, id) },
                        onRemoveVaultKey = { viewModel.removeVaultKey(it) },
                        onTestConnection = { viewModel.testAiConnection() },
                        onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                        onOpenBatterySettings = { viewModel.openBatterySettings() },
                        onClearAllHistory = { viewModel.clearHistory(null) }
                    )
                }
            }

            // Floating device action status banner
            AnimatedVisibility(
                visible = actionBanner != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                actionBanner?.let { banner ->
                    val borderCol = if (banner.succeeded) StatusOnline else MarkGold
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HoloPanelElevated,
                        border = BorderStroke(1.dp, borderCol),
                        shadowElevation = 10.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 2.dp)
                        ) {
                            Icon(
                                imageVector = if (banner.succeeded) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                                contentDescription = null,
                                tint = borderCol,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = banner.detail,
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.dismissActionBanner() }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss banner",
                                    tint = borderCol,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom floating snackbar host
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}

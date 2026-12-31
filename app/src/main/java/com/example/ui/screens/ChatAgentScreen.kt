package com.example.ui.screens

import android.media.AudioManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.QuickAppShortcut
import com.example.data.AgentType
import com.example.data.ChatMessage
import com.example.data.FaceState
import com.example.data.JarvisSettings
import com.example.service.JarvisAccessibilityService
import com.example.ui.components.HoloPanel
import com.example.ui.components.JarvisAnimatedFace
import com.example.ui.components.MessageBubble
import com.example.ui.components.MicOrbButton
import com.example.ui.components.StatusPill
import com.example.ui.components.faceStateColor
import com.example.ui.components.faceStateLabel
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.AriaViolet
import com.example.ui.theme.HoloPanelBg
import com.example.ui.theme.MarkGold
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ChatAgentScreen(
    agentType: AgentType,
    settings: JarvisSettings,
    faceState: FaceState,
    audioLevel: Float,
    partialTranscript: String,
    messages: List<ChatMessage>,
    quickApps: List<QuickAppShortcut>,
    isAccessibilityConnected: Boolean,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onMicClick: () -> Unit,
    onInterrupt: () -> Unit,
    onSpeak: (String) -> Unit,
    onClearChat: () -> Unit,
    onWebSearch: (String) -> Unit,
    onLaunchApp: (QuickAppShortcut) -> Unit,
    onOpenSettingsAction: (String, String) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onGlobalAction: (String, () -> Boolean, String) -> Unit,
    onAdjustVolume: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val agentAccent = when (agentType) {
        AgentType.VOICE -> ArcCyan
        AgentType.CONTROL -> MarkGold
        AgentType.SMART -> AriaViolet
    }

    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .padding(horizontal = 14.dp)
    ) {
        // Top agent bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("agent_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to dashboard",
                    tint = agentAccent
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${agentType.titleEn} • ${agentType.titleHi}",
                    style = MaterialTheme.typography.titleLarge.copy(color = agentAccent),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = agentType.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (faceState == FaceState.SPEAKING || faceState == FaceState.THINKING) {
                IconButton(
                    onClick = onInterrupt,
                    modifier = Modifier.testTag("interrupt_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Interrupt response",
                        tint = MarkGold
                    )
                }
            }
            IconButton(
                onClick = onClearChat,
                modifier = Modifier.testTag("clear_agent_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Clear conversation",
                    tint = TextSecondary
                )
            }
        }

        // Compact animated face header for Voice AI / status strip for others
        if (agentType == AgentType.VOICE) {
            HoloPanel(
                modifier = Modifier.fillMaxWidth(),
                borderColor = agentAccent.copy(alpha = 0.45f),
                contentPadding = 10.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    JarvisAnimatedFace(
                        faceStyle = settings.faceStyle,
                        faceState = faceState,
                        audioLevel = audioLevel,
                        showMeshOverlay = settings.showFaceMeshOverlay,
                        glowIntensity = settings.faceGlowIntensity,
                        assistantName = settings.assistantName,
                        onTap = onMicClick,
                        modifier = Modifier.size(86.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(
                            label = faceStateLabel(faceState),
                            color = faceStateColor(faceState),
                            pulse = faceState != FaceState.IDLE
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (partialTranscript.isNotBlank()) {
                                "\"$partialTranscript\""
                            } else {
                                "Tap mic or face to talk naturally in Hindi or English. Tap again anytime to interrupt."
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        } else if (agentType == AgentType.CONTROL) {
            MobileControlDeck(
                isAccessibilityConnected = isAccessibilityConnected,
                quickApps = quickApps,
                onOpenAccessibility = onOpenAccessibilitySettings,
                onLaunchApp = onLaunchApp,
                onOpenSettingsAction = onOpenSettingsAction,
                onGlobalAction = onGlobalAction,
                onAdjustVolume = onAdjustVolume
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Message stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    EmptyAgentState(
                        agentType = agentType,
                        accent = agentAccent,
                        onPickPrompt = onSend
                    )
                }
            } else {
                items(
                    items = messages,
                    key = { if (it.id == 0L) "streaming_${it.timestampMs}" else "msg_${it.id}" }
                ) { msg ->
                    MessageBubble(
                        message = msg,
                        onSpeak = onSpeak,
                        onWebSearch = if (agentType == AgentType.SMART) onWebSearch else null
                    )
                }
            }
        }

        // Quick prompt suggestion chips
        val suggestions = when (agentType) {
            AgentType.VOICE -> listOf("नमस्ते, आज का दिन कैसा है?", "Tell me a fun sci-fi fact", "हिंदी में मेरी मदद करो")
            AgentType.CONTROL -> listOf("Open Settings", "WiFi खोलो", "Volume up", "Open Camera")
            AgentType.SMART -> listOf("Write Kotlin Compose button", "Explain quantum AI in Hindi", "Plan an Android app")
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { prompt ->
                Surface(
                    onClick = { onSend(prompt) },
                    shape = RoundedCornerShape(50),
                    color = agentAccent.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, agentAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.height(48.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary)
                        )
                    }
                }
            }
        }

        // Input bar + Mic Orb
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        text = when (agentType) {
                            AgentType.VOICE -> "बोलें या संदेश लिखें…"
                            AgentType.CONTROL -> "Command e.g. Open YouTube…"
                            AgentType.SMART -> "Ask anything or request code…"
                        },
                        color = TextMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = agentAccent,
                    unfocusedBorderColor = agentAccent.copy(alpha = 0.35f),
                    focusedContainerColor = HoloPanelBg,
                    unfocusedContainerColor = HoloPanelBg,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = agentAccent
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (inputText.isNotBlank()) {
                            onSend(inputText)
                            inputText = ""
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("agent_message_input")
            )

            Surface(
                onClick = {
                    if (inputText.isNotBlank()) {
                        onSend(inputText)
                        inputText = ""
                    } else if (agentType == AgentType.SMART) {
                        onWebSearch("Android Kotlin Jetpack Compose")
                    }
                },
                shape = CircleShape,
                color = agentAccent.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, agentAccent),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("send_message_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (inputText.isNotBlank() || agentType != AgentType.SMART) {
                            Icons.AutoMirrored.Rounded.Send
                        } else {
                            Icons.Rounded.Public
                        },
                        contentDescription = "Send message",
                        tint = agentAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            MicOrbButton(
                faceState = faceState,
                audioLevel = audioLevel,
                onClick = onMicClick,
                orbSize = 48.dp,
                modifier = Modifier.size(56.dp),
                tag = "agent_mic_button"
            )
        }
    }
}

@Composable
private fun MobileControlDeck(
    isAccessibilityConnected: Boolean,
    quickApps: List<QuickAppShortcut>,
    onOpenAccessibility: () -> Unit,
    onLaunchApp: (QuickAppShortcut) -> Unit,
    onOpenSettingsAction: (String, String) -> Unit,
    onGlobalAction: (String, () -> Boolean, String) -> Unit,
    onAdjustVolume: (Int, String) -> Unit
) {
    HoloPanel(
        borderColor = MarkGold.copy(alpha = 0.5f),
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccessibilityNew,
                    contentDescription = "Accessibility Status",
                    tint = if (isAccessibilityConnected) StatusOnline else MarkGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isAccessibilityConnected) "Accessibility Service ACTIVE" else "Enable Accessibility for nav actions",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (isAccessibilityConnected) StatusOnline else TextPrimary
                    )
                )
            }
            if (!isAccessibilityConnected) {
                Surface(
                    onClick = onOpenAccessibility,
                    shape = RoundedCornerShape(50),
                    color = MarkGold.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, MarkGold),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("enable_accessibility_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text("ENABLE", style = MaterialTheme.typography.labelSmall.copy(color = MarkGold))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // One-tap device actions row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ControlQuickBtn(Icons.Rounded.Home, "Home") {
                onGlobalAction("Go Home", { JarvisAccessibilityService.goHome() }, "Enable Accessibility first.")
            }
            ControlQuickBtn(Icons.Rounded.Apps, "Recents") {
                onGlobalAction("Recent Apps", { JarvisAccessibilityService.openRecents() }, "Enable Accessibility first.")
            }
            ControlQuickBtn(Icons.Rounded.Notifications, "Alerts") {
                onGlobalAction("Notifications", { JarvisAccessibilityService.openNotifications() }, "Enable Accessibility first.")
            }
            ControlQuickBtn(Icons.Rounded.Screenshot, "Shot") {
                onGlobalAction("Screenshot", { JarvisAccessibilityService.takeScreenshotAction() }, "Enable Accessibility (API 28+).")
            }
            ControlQuickBtn(Icons.Rounded.Wifi, "Wi-Fi") {
                onOpenSettingsAction(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi Settings")
            }
            ControlQuickBtn(Icons.Rounded.Bluetooth, "BT") {
                onOpenSettingsAction(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth Settings")
            }
            ControlQuickBtn(Icons.Rounded.Settings, "Settings") {
                onOpenSettingsAction(Settings.ACTION_SETTINGS, "Android Settings")
            }
            ControlQuickBtn(Icons.Rounded.VolumeUp, "Vol+") {
                onAdjustVolume(AudioManager.ADJUST_RAISE, "Volume increased")
            }
            ControlQuickBtn(Icons.Rounded.VolumeDown, "Vol-") {
                onAdjustVolume(AudioManager.ADJUST_LOWER, "Volume decreased")
            }
        }

        if (quickApps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "INSTALLED APPS",
                style = MaterialTheme.typography.labelSmall.copy(color = TextMuted)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickApps.forEach { app ->
                    Surface(
                        onClick = { onLaunchApp(app) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlQuickBtn(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MarkGold.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, MarkGold.copy(alpha = 0.4f)),
        modifier = Modifier.height(48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MarkGold, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary))
        }
    }
}

@Composable
private fun EmptyAgentState(
    agentType: AgentType,
    accent: Color,
    onPickPrompt: (String) -> Unit
) {
    val starters = when (agentType) {
        AgentType.VOICE -> listOf("नमस्ते जार्विस, आप कैसे हैं?", "What can you help me with today?")
        AgentType.CONTROL -> listOf("Open Camera", "सेटिंग्स खोलो")
        AgentType.SMART -> listOf("Write a Jetpack Compose card in Kotlin", "Explain AI agents simply in Hindi")
    }
    HoloPanel(
        borderColor = accent.copy(alpha = 0.3f),
        contentPadding = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        Text(
            text = "${agentType.badge} • ${agentType.titleEn}",
            style = MaterialTheme.typography.labelSmall.copy(color = accent)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = when (agentType) {
                AgentType.VOICE -> "Talk naturally in Hindi or English. You can interrupt anytime."
                AgentType.CONTROL -> "Speak or tap commands to open installed apps, Settings, or Accessibility actions."
                AgentType.SMART -> "Ask complex questions, generate code, architect Android apps, or search the web."
            },
            style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary)
        )
        Spacer(modifier = Modifier.height(10.dp))
        starters.forEach { sample ->
            Surface(
                onClick = { onPickPrompt(sample) },
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .height(48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Text(text = sample, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                }
            }
        }
    }
}

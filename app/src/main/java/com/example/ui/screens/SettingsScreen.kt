package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.StoredApiKeyMeta
import com.example.data.ApiServiceId
import com.example.data.AssistantLanguage
import com.example.data.AssistantPersonality
import com.example.data.ConnectionStatus
import com.example.data.ELEVEN_VOICES
import com.example.data.FaceStyle
import com.example.data.JarvisSettings
import com.example.ui.components.HoloPanel
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.HoloPanelElevated
import com.example.ui.theme.MarkGold
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: JarvisSettings,
    connectionStatus: ConnectionStatus,
    storedKeys: List<StoredApiKeyMeta>,
    isAccessibilityConnected: Boolean,
    isForegroundServiceRunning: Boolean,
    totalHistoryCount: Int,
    onBack: () -> Unit,
    onOpenVoices: () -> Unit,
    onUpdateName: (String) -> Unit,
    onUpdateLanguage: (AssistantLanguage) -> Unit,
    onUpdatePersonality: (AssistantPersonality) -> Unit,
    onUpdateFaceStyle: (FaceStyle) -> Unit,
    onUpdateShowMesh: (Boolean) -> Unit,
    onUpdateGlow: (Float) -> Unit,
    onUpdateAutoSpeak: (Boolean) -> Unit,
    onUpdateContinuousVoice: (Boolean) -> Unit,
    onUpdateWakeWord: (Boolean, String?) -> Unit,
    onUpdateSaveHistory: (Boolean) -> Unit,
    onUpdateUseCustomKey: (Boolean) -> Unit,
    onToggleForegroundService: (Boolean) -> Unit,
    onSaveVaultKey: (id: String?, label: String, service: ApiServiceId, rawKey: String) -> Unit,
    onSetActiveVaultKey: (service: String, id: String?) -> Unit,
    onRemoveVaultKey: (id: String) -> Unit,
    onTestConnection: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onClearAllHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val accent = MaterialTheme.colorScheme.primary
    var nameDraft by remember(settings.assistantName) { mutableStateOf(settings.assistantName) }
    var wakePhraseDraft by remember(settings.wakeWordPhrase) { mutableStateOf(settings.wakeWordPhrase) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var editingKey by remember { mutableStateOf<StoredApiKeyMeta?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val currentVoice = ELEVEN_VOICES.firstOrNull { it.id == settings.selectedVoiceId } ?: ELEVEN_VOICES.first()

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to dashboard",
                    tint = accent
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CONTROL SETTINGS",
                    style = MaterialTheme.typography.titleLarge.copy(color = accent)
                )
                Text(
                    text = "Identity • AI Engine • Voices • Privacy",
                    style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Assistant Identity & Language
            HoloPanel(contentPadding = 14.dp) {
                SectionHeader("Assistant Identity", "Customize name, language & personality")
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it.take(24) },
                        label = { Text("Assistant Name") },
                        singleLine = true,
                        colors = jarvisFieldColors(accent),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("assistant_name_input")
                    )
                    Button(
                        onClick = { onUpdateName(nameDraft) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = TextOnAccent),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("save_name_button")
                    ) {
                        Text("SAVE")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("LANGUAGE / भाषा", style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistantLanguage.entries.forEach { lang ->
                        SelectablePill(
                            label = lang.label,
                            selected = settings.language == lang,
                            accent = accent,
                            onClick = { onUpdateLanguage(lang) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("PERSONALITY", style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))
                Spacer(modifier = Modifier.height(6.dp))
                AssistantPersonality.entries.forEach { p ->
                    val selected = p == settings.personality
                    Surface(
                        onClick = { onUpdatePersonality(p) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) accent.copy(alpha = 0.16f) else ObsidianVoid.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, if (selected) accent else accent.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.title, style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary, fontWeight = FontWeight.SemiBold))
                                Text(p.description, style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = accent)
                            }
                        }
                    }
                }
            }

            // 2. Voice Quick Access / आवाज़ सेटिंग
            HoloPanel(contentPadding = 14.dp) {
                SectionHeader("Voice Configuration • आवाज़", "Active: ${currentVoice.name} (${currentVoice.gender.label})")
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onOpenVoices,
                    colors = ButtonDefaults.buttonColors(containerColor = accent.copy(alpha = 0.18f), contentColor = accent),
                    border = BorderStroke(1.dp, accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_open_voices_button")
                ) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("CHOOSE FROM 11 AI VOICES")
                }
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Auto-Speak Replies",
                    subtitle = "Automatically read assistant answers aloud with lip-sync",
                    checked = settings.autoSpeakReplies,
                    onCheckedChange = onUpdateAutoSpeak
                )
                Spacer(modifier = Modifier.height(6.dp))
                SettingToggleRow(
                    title = "Continuous Live Voice Mode",
                    subtitle = "Hands-free back-and-forth talk — listens again after each reply (tap Stop to interrupt)",
                    checked = settings.continuousVoiceMode,
                    onCheckedChange = onUpdateContinuousVoice
                )
            }

            // 3. AI Face Appearance
            HoloPanel(contentPadding = 14.dp) {
                SectionHeader("AI Face Appearance", "Switch hologram style & visual intensity")
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FaceStyle.entries.forEach { style ->
                        SelectablePill(
                            label = style.displayName,
                            selected = settings.faceStyle == style,
                            accent = accent,
                            onClick = { onUpdateFaceStyle(style) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Hologram Scan Mesh",
                    subtitle = "Show subtle cybernetic scanlines & iris beam",
                    checked = settings.showFaceMeshOverlay,
                    onCheckedChange = onUpdateShowMesh
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("GLOW INTENSITY", style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))
                    Text(
                        String.format(Locale.US, "%d%%", (settings.faceGlowIntensity * 100).toInt()),
                        style = MaterialTheme.typography.labelSmall.copy(color = accent)
                    )
                }
                Slider(
                    value = settings.faceGlowIntensity,
                    onValueChange = onUpdateGlow,
                    valueRange = 0.2f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                )
            }

            // 4. API Key Vault & Connection Tester
            HoloPanel(borderColor = accent.copy(alpha = 0.55f), contentPadding = 14.dp) {
                SectionHeader(
                    title = "API Key Settings",
                    subtitle = "Encrypted with Android Keystore AES-256-GCM",
                    trailing = {
                        StatusPill(
                            label = when (connectionStatus) {
                                is ConnectionStatus.Connected -> "ONLINE"
                                is ConnectionStatus.Testing -> "TESTING"
                                is ConnectionStatus.Error -> "ERROR"
                                ConnectionStatus.Idle -> if (settings.useCustomGeminiKey) "VAULT KEY" else "AI LOGIC"
                            },
                            color = when (connectionStatus) {
                                is ConnectionStatus.Connected -> StatusOnline
                                is ConnectionStatus.Error -> StatusError
                                is ConnectionStatus.Testing -> MarkGold
                                ConnectionStatus.Idle -> accent
                            },
                            pulse = connectionStatus is ConnectionStatus.Testing
                        )
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "By default, Jarvis uses keyless Firebase AI Logic secured via App Check—no API key required. You may optionally store personal keys below for separate AI services.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                )

                Spacer(modifier = Modifier.height(8.dp))
                when (connectionStatus) {
                    is ConnectionStatus.Connected -> Text(
                        text = "✓ ${connectionStatus.message} • ${connectionStatus.latencyMs} ms",
                        style = MaterialTheme.typography.labelSmall.copy(color = StatusOnline)
                    )
                    is ConnectionStatus.Error -> Text(
                        text = "✕ ${connectionStatus.message}",
                        style = MaterialTheme.typography.labelSmall.copy(color = StatusError)
                    )
                    is ConnectionStatus.Testing -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Testing AI link…", style = MaterialTheme.typography.labelSmall.copy(color = accent))
                    }
                    ConnectionStatus.Idle -> Unit
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onTestConnection,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = TextOnAccent),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("test_connection_button")
                    ) {
                        Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("TEST LINK")
                    }
                    OutlinedButton(
                        onClick = {
                            editingKey = null
                            showKeyDialog = true
                        },
                        border = BorderStroke(1.dp, accent),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_api_key_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ADD KEY", color = accent)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Route Gemini via Custom Vault Key",
                    subtitle = "OFF = Firebase AI Logic (Recommended)",
                    checked = settings.useCustomGeminiKey,
                    onCheckedChange = onUpdateUseCustomKey
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "SEPARATE AI SERVICES",
                    style = MaterialTheme.typography.labelSmall.copy(color = accent)
                )
                Spacer(modifier = Modifier.height(6.dp))
                ApiServiceId.entries.forEach { service ->
                    val configuredCount = storedKeys.count { it.service == service.name }
                    val activeLabel = when {
                        service == ApiServiceId.GEMINI && !settings.useCustomGeminiKey -> "FIREBASE AI LOGIC"
                        service == ApiServiceId.LIVE_VOICE && settings.continuousVoiceMode -> "CONTINUOUS READY"
                        configuredCount > 0 -> "$configuredCount KEY SAVED"
                        else -> "BUILTIN / OPTIONAL"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianVoid.copy(alpha = 0.45f))
                            .border(1.dp, accent.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(service.label, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary, fontWeight = FontWeight.SemiBold))
                            Text(service.subtitle, style = MaterialTheme.typography.labelSmall.copy(color = TextMuted))
                        }
                        Text(activeLabel, style = MaterialTheme.typography.labelSmall.copy(color = if (activeLabel.contains("LOGIC") || activeLabel.contains("READY") || activeLabel.contains("SAVED")) StatusOnline else TextSecondary))
                    }
                }

                if (storedKeys.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    storedKeys.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianVoid.copy(alpha = 0.6f))
                                .border(1.dp, if (entry.isActive) StatusOnline.copy(alpha = 0.55f) else accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = if (entry.isActive) StatusOnline else accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.label, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary, fontWeight = FontWeight.SemiBold))
                                Text("${entry.service} • ${entry.maskedPreview}", style = MaterialTheme.typography.labelSmall.copy(color = TextMuted))
                            }
                            if (!entry.isActive) {
                                TextButton(onClick = { onSetActiveVaultKey(entry.service, entry.id) }) {
                                    Text("USE", color = accent)
                                }
                            }
                            IconButton(onClick = {
                                editingKey = entry
                                showKeyDialog = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit key", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onRemoveVaultKey(entry.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete key", tint = StatusError, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // 5. Background, Wake Word & Mobile Control Permissions
            HoloPanel(contentPadding = 14.dp) {
                SectionHeader("Background & Mobile Control", "Respects Android battery & microphone privacy")
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Foreground Standby Notification",
                    subtitle = if (isForegroundServiceRunning) "Running visibly in notification bar" else "Keep session alive with explicit Stop control",
                    checked = isForegroundServiceRunning,
                    onCheckedChange = onToggleForegroundService
                )
                Spacer(modifier = Modifier.height(6.dp))
                SettingToggleRow(
                    title = "Custom Wake Phrase Prefix",
                    subtitle = "Strips your phrase when speaking in active mode (no secret background recording)",
                    checked = settings.wakeWordEnabled,
                    onCheckedChange = { onUpdateWakeWord(it, wakePhraseDraft) }
                )
                if (settings.wakeWordEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = wakePhraseDraft,
                            onValueChange = { wakePhraseDraft = it.take(28) },
                            label = { Text("Wake Phrase") },
                            singleLine = true,
                            colors = jarvisFieldColors(accent),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onUpdateWakeWord(true, wakePhraseDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = TextOnAccent),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("SET")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenAccessibilitySettings,
                        border = BorderStroke(1.dp, if (isAccessibilityConnected) StatusOnline else MarkGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AccessibilityNew,
                            contentDescription = null,
                            tint = if (isAccessibilityConnected) StatusOnline else MarkGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isAccessibilityConnected) "ACCESS ON" else "ACCESSIBILITY",
                            color = if (isAccessibilityConnected) StatusOnline else MarkGold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenBatterySettings,
                        border = BorderStroke(1.dp, accent),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("BATTERY", color = accent, maxLines = 1)
                    }
                }
            }

            // 6. Privacy & History
            HoloPanel(contentPadding = 14.dp) {
                SectionHeader("Privacy & Data • गोपनीयता", "$totalHistoryCount saved messages on device")
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Save Conversation History Locally",
                    subtitle = "Stored only on your device in local Room database",
                    checked = settings.saveHistoryLocally,
                    onCheckedChange = onUpdateSaveHistory
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = StatusOnline, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Microphone activates only when you tap Speak. Never records secretly.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showClearConfirm = true },
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("clear_all_history_button")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CLEAR ALL CONVERSATION HISTORY", color = StatusError)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    if (showKeyDialog) {
        ApiKeyEditorDialog(
            existing = editingKey,
            accent = accent,
            onDismiss = { showKeyDialog = false },
            onSave = { label, service, rawKey ->
                onSaveVaultKey(editingKey?.id, label, service, rawKey)
                showKeyDialog = false
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = HoloPanelElevated,
            title = { Text("Clear all history?", color = TextPrimary) },
            text = { Text("This deletes all saved Voice AI, Mobile Control, and Smart AI chats from this device.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onClearAllHistory()
                    showClearConfirm = false
                }) {
                    Text("DELETE", color = StatusError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("CANCEL", color = accent)
                }
            }
        )
    }
}

@Composable
private fun ApiKeyEditorDialog(
    existing: StoredApiKeyMeta?,
    accent: Color,
    onDismiss: () -> Unit,
    onSave: (label: String, service: ApiServiceId, rawKey: String) -> Unit
) {
    var label by remember { mutableStateOf(existing?.label ?: "") }
    var service by remember {
        mutableStateOf(
            ApiServiceId.entries.firstOrNull { it.name == existing?.service } ?: ApiServiceId.GEMINI
        )
    }
    var rawKey by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HoloPanelElevated,
        title = { Text(if (existing == null) "Add Secure API Key" else "Update API Key", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Key is encrypted locally via Android Keystore AES-256-GCM.", style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ApiServiceId.entries.forEach { svc ->
                        SelectablePill(
                            label = svc.label,
                            selected = service == svc,
                            accent = accent,
                            onClick = { service = svc }
                        )
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label (e.g. Personal Gemini)") },
                    singleLine = true,
                    colors = jarvisFieldColors(accent),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rawKey,
                    onValueChange = { rawKey = it },
                    label = { Text("API Key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = jarvisFieldColors(accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (rawKey.isNotBlank()) {
                        onSave(label.ifBlank { service.label }, service, rawKey)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = TextOnAccent)
            ) {
                Text("ENCRYPT & SAVE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextOnAccent,
                checkedTrackColor = accent,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = ObsidianVoid
            )
        )
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) accent.copy(alpha = 0.22f) else ObsidianVoid.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (selected) accent else accent.copy(alpha = 0.3f)),
        modifier = Modifier.height(48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (selected) TextPrimary else TextSecondary,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            )
        }
    }
}

@Composable
private fun jarvisFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = accent.copy(alpha = 0.35f),
    focusedLabelColor = accent,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = accent,
    focusedContainerColor = ObsidianVoid.copy(alpha = 0.6f),
    unfocusedContainerColor = ObsidianVoid.copy(alpha = 0.4f)
)

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AgentType
import com.example.data.AppDestination
import com.example.data.ELEVEN_VOICES
import com.example.data.FaceState
import com.example.data.FaceStyle
import com.example.data.JarvisSettings
import com.example.ui.components.HoloPanel
import com.example.ui.components.JarvisAnimatedFace
import com.example.ui.components.MicOrbButton
import com.example.ui.components.StatusPill
import com.example.ui.components.faceStateColor
import com.example.ui.components.faceStateLabel
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.AriaViolet
import com.example.ui.theme.MarkGold
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DashboardScreen(
    settings: JarvisSettings,
    faceState: FaceState,
    audioLevel: Float,
    recentTranscript: String,
    isAccessibilityOn: Boolean,
    isBackgroundOn: Boolean,
    totalHistoryCount: Int,
    onMicClick: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onSelectFaceStyle: (FaceStyle) -> Unit,
    onQuickPrompt: (String, AgentType) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeVoice = ELEVEN_VOICES.firstOrNull { it.id == settings.selectedVoiceId } ?: ELEVEN_VOICES.first()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        val isWidePcLayout = maxWidth >= 700.dp

        if (isWidePcLayout) {
            // Futuristic 3-column Iron Man PC Command Desk for Landscape / Tablets
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                TopHudBar(
                    assistantName = settings.assistantName,
                    faceState = faceState,
                    languageCode = settings.language.shortCode,
                    isBackgroundOn = isBackgroundOn,
                    onOpenVoices = { onNavigate(AppDestination.VOICES) },
                    onOpenSettings = { onNavigate(AppDestination.SETTINGS) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Left column: 3 Separate AI Agent Panels
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "AI MODULES",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
                        )
                        AgentModuleCard(
                            agent = AgentType.VOICE,
                            accent = ArcCyan,
                            icon = Icons.Rounded.GraphicEq,
                            statusLabel = if (faceState == FaceState.LISTENING || faceState == FaceState.SPEAKING) "ACTIVE" else "READY",
                            onClick = { onNavigate(AppDestination.VOICE_AI) }
                        )
                        AgentModuleCard(
                            agent = AgentType.CONTROL,
                            accent = MarkGold,
                            icon = Icons.Rounded.PhoneAndroid,
                            statusLabel = if (isAccessibilityOn) "LINKED" else "LIMITED",
                            onClick = { onNavigate(AppDestination.CONTROL_AI) }
                        )
                        AgentModuleCard(
                            agent = AgentType.SMART,
                            accent = AriaViolet,
                            icon = Icons.Rounded.AutoAwesome,
                            statusLabel = "ONLINE",
                            onClick = { onNavigate(AppDestination.SMART_AI) }
                        )
                    }

                    // Center column: Animated Holographic Human Face + Live Transcript + Mic Orb
                    Column(
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        JarvisAnimatedFace(
                            faceStyle = settings.faceStyle,
                            faceState = faceState,
                            audioLevel = audioLevel,
                            showMeshOverlay = settings.showFaceMeshOverlay,
                            glowIntensity = settings.faceGlowIntensity,
                            assistantName = settings.assistantName,
                            onTap = onMicClick,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .widthIn(max = 260.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = recentTranscript,
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HudActionChip(
                                icon = Icons.Rounded.ChatBubbleOutline,
                                label = "CHAT",
                                onClick = { onNavigate(AppDestination.VOICE_AI) },
                                tag = "dashboard_chat_button"
                            )
                            MicOrbButton(
                                faceState = faceState,
                                audioLevel = audioLevel,
                                onClick = onMicClick,
                                orbSize = 58.dp
                            )
                            HudActionChip(
                                icon = Icons.Rounded.RecordVoiceOver,
                                label = "11 VOICES",
                                onClick = { onNavigate(AppDestination.VOICES) },
                                tag = "dashboard_voices_button"
                            )
                        }
                    }

                    // Right column: Telemetry, Face Style & Quick Commands
                    Column(
                        modifier = Modifier
                            .weight(1.0f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryCard(
                            modelLabel = settings.preferredAgentModelLabel,
                            voiceName = activeVoice.name,
                            historyCount = totalHistoryCount,
                            isAccessibilityOn = isAccessibilityOn
                        )
                        FaceStyleRow(
                            selected = settings.faceStyle,
                            onSelect = onSelectFaceStyle
                        )
                        QuickCommandDeck(
                            isHindi = settings.language.id == "hindi",
                            onRunCommand = onQuickPrompt
                        )
                    }
                }
            }
        } else {
            // Portrait Full-Screen Holographic Dashboard
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                TopHudBar(
                    assistantName = settings.assistantName,
                    faceState = faceState,
                    languageCode = settings.language.shortCode,
                    isBackgroundOn = isBackgroundOn,
                    onOpenVoices = { onNavigate(AppDestination.VOICES) },
                    onOpenSettings = { onNavigate(AppDestination.SETTINGS) }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(10.dp))

                    JarvisAnimatedFace(
                        faceStyle = settings.faceStyle,
                        faceState = faceState,
                        audioLevel = audioLevel,
                        showMeshOverlay = settings.showFaceMeshOverlay,
                        glowIntensity = settings.faceGlowIntensity,
                        assistantName = settings.assistantName,
                        onTap = onMicClick,
                        modifier = Modifier.size(238.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Live speech/status readout console
                    HoloPanel(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = 12.dp,
                        showCorners = false
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${activeVoice.name} • ${settings.language.shortCode}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            Text(
                                text = "TAP FACE TO ${if (faceState == FaceState.SPEAKING) "INTERRUPT" else "TALK"}",
                                style = MaterialTheme.typography.labelSmall.copy(color = TextMuted)
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = recentTranscript,
                            style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    FaceStyleRow(
                        selected = settings.faceStyle,
                        onSelect = onSelectFaceStyle
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Three Separate Glowing AI Agent Panels
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "THREE AI AGENTS • 3 AI एजेंट",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.2.sp
                            )
                        )
                        Text(
                            text = "$totalHistoryCount MSG",
                            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    AgentModuleCard(
                        agent = AgentType.VOICE,
                        accent = ArcCyan,
                        icon = Icons.Rounded.GraphicEq,
                        statusLabel = if (faceState == FaceState.LISTENING || faceState == FaceState.SPEAKING) "ACTIVE" else "LIVE READY",
                        onClick = { onNavigate(AppDestination.VOICE_AI) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AgentModuleCard(
                        agent = AgentType.CONTROL,
                        accent = MarkGold,
                        icon = Icons.Rounded.PhoneAndroid,
                        statusLabel = if (isAccessibilityOn) "LINKED" else "TAP SETUP",
                        onClick = { onNavigate(AppDestination.CONTROL_AI) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AgentModuleCard(
                        agent = AgentType.SMART,
                        accent = AriaViolet,
                        icon = Icons.Rounded.AutoAwesome,
                        statusLabel = "ONLINE",
                        onClick = { onNavigate(AppDestination.SMART_AI) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    QuickCommandDeck(
                        isHindi = settings.language.id == "hindi",
                        onRunCommand = onQuickPrompt
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Bottom docked command bar with prominent Mic Orb, Chat & Voices shortcuts
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudActionChip(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        label = "CHAT",
                        onClick = { onNavigate(AppDestination.VOICE_AI) },
                        tag = "dashboard_chat_button"
                    )
                    MicOrbButton(
                        faceState = faceState,
                        audioLevel = audioLevel,
                        onClick = onMicClick,
                        orbSize = 66.dp
                    )
                    HudActionChip(
                        icon = Icons.Rounded.RecordVoiceOver,
                        label = "VOICES",
                        onClick = { onNavigate(AppDestination.VOICES) },
                        tag = "dashboard_voices_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun TopHudBar(
    assistantName: String,
    faceState: FaceState,
    languageCode: String,
    isBackgroundOn: Boolean,
    onOpenVoices: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = assistantName.uppercase(),
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 2.6.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(
                    label = faceStateLabel(faceState),
                    color = faceStateColor(faceState),
                    pulse = faceState != FaceState.IDLE
                )
                Text(
                    text = if (isBackgroundOn) "BG ON • $languageCode" else languageCode,
                    style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenVoices,
                modifier = Modifier.testTag("top_voices_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = "Open 11 AI Voices",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("top_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Open Settings Dashboard",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun AgentModuleCard(
    agent: AgentType,
    accent: Color,
    icon: ImageVector,
    statusLabel: String,
    onClick: () -> Unit
) {
    HoloPanel(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("agent_card_${agent.id}"),
        borderColor = accent.copy(alpha = 0.55f),
        contentPadding = 12.dp,
        onClick = onClick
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
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = agent.titleEn,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = agent.titleEn,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = agent.titleHi,
                            style = MaterialTheme.typography.labelSmall.copy(color = accent),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = agent.subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(color = accent)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open ${agent.titleEn}",
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FaceStyleRow(
    selected: FaceStyle,
    onSelect: (FaceStyle) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FaceStyle.entries.forEach { style ->
            val isSelected = style == selected
            val chipColor = when (style) {
                FaceStyle.ARC_CYAN -> ArcCyan
                FaceStyle.ARIA_NEURAL -> Color(0xFF4CE8FF)
                FaceStyle.MARK_GOLD -> MarkGold
            }
            Surface(
                onClick = { onSelect(style) },
                shape = RoundedCornerShape(50),
                color = if (isSelected) chipColor.copy(alpha = 0.22f) else ObsidianVoid.copy(alpha = 0.65f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) chipColor else chipColor.copy(alpha = 0.28f)
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("face_style_${style.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(chipColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = style.displayName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickCommandDeck(
    isHindi: Boolean,
    onRunCommand: (String, AgentType) -> Unit
) {
    val chips = if (isHindi) {
        listOf(
            "आज क्या प्लान बनाऊं?" to AgentType.VOICE,
            "सेटिंग्स खोलो" to AgentType.CONTROL,
            "Kotlin कोड लिखो" to AgentType.SMART,
            "कैमरा खोलो" to AgentType.CONTROL
        )
    } else {
        listOf(
            "Namaste Jarvis!" to AgentType.VOICE,
            "Open Settings" to AgentType.CONTROL,
            "Write Kotlin code" to AgentType.SMART,
            "Open Camera" to AgentType.CONTROL
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "QUICK COMMANDS",
            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            chips.forEach { (prompt, agent) ->
                Surface(
                    onClick = { onRunCommand(prompt, agent) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryCard(
    modelLabel: String,
    voiceName: String,
    historyCount: Int,
    isAccessibilityOn: Boolean
) {
    HoloPanel(contentPadding = 12.dp) {
        Text(
            text = "SYSTEM DIAGNOSTICS",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
        )
        Spacer(modifier = Modifier.height(8.dp))
        DiagnosticLine("AI ENGINE", modelLabel, StatusOnline)
        DiagnosticLine("ACTIVE VOICE", voiceName, MaterialTheme.colorScheme.primary)
        DiagnosticLine("HISTORY LOG", "$historyCount msgs", TextSecondary)
        DiagnosticLine(
            "CONTROL LINK",
            if (isAccessibilityOn) "CONNECTED" else "OPTIONAL",
            if (isAccessibilityOn) StatusOnline else MarkGold
        )
    }
}

@Composable
private fun DiagnosticLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall.copy(color = TextMuted))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(color = valueColor),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HudActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .height(50.dp)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(color = TextPrimary)
            )
        }
    }
}

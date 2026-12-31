package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ELEVEN_VOICES
import com.example.data.FaceState
import com.example.data.JarvisSettings
import com.example.data.VoiceGender
import com.example.data.VoiceProfile
import com.example.ui.components.HoloPanel
import com.example.ui.components.JarvisAnimatedFace
import com.example.ui.theme.AriaViolet
import com.example.ui.theme.MarkGold
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusSpeaking
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun VoicesScreen(
    settings: JarvisSettings,
    faceState: FaceState,
    audioLevel: Float,
    systemVoicesCount: Int,
    onBack: () -> Unit,
    onSelectVoice: (VoiceProfile) -> Unit,
    onPreviewVoice: (VoiceProfile) -> Unit,
    onStopPreview: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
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
                modifier = Modifier.testTag("voices_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to dashboard",
                    tint = accent
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "11 AI VOICE PROFILES",
                    style = MaterialTheme.typography.titleLarge.copy(color = accent)
                )
                Text(
                    text = "Hindi & English • $systemVoicesCount device TTS voices detected",
                    style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                )
            }
            if (faceState == FaceState.SPEAKING) {
                IconButton(onClick = onStopPreview) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Stop voice preview",
                        tint = MarkGold
                    )
                }
            }
        }

        // Live preview mini-face + Speed & Pitch controls
        HoloPanel(
            borderColor = accent.copy(alpha = 0.45f),
            contentPadding = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                JarvisAnimatedFace(
                    faceStyle = settings.faceStyle,
                    faceState = faceState,
                    audioLevel = audioLevel,
                    showMeshOverlay = settings.showFaceMeshOverlay,
                    glowIntensity = settings.faceGlowIntensity,
                    assistantName = settings.assistantName,
                    onTap = {
                        if (faceState == FaceState.SPEAKING) {
                            onStopPreview()
                        } else {
                            val selected = ELEVEN_VOICES.firstOrNull { it.id == settings.selectedVoiceId } ?: ELEVEN_VOICES.first()
                            onPreviewVoice(selected)
                        }
                    },
                    modifier = Modifier.size(84.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("SPEED", style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))
                        Text(
                            String.format(Locale.US, "%.2fx", settings.voiceSpeed),
                            style = MaterialTheme.typography.labelSmall.copy(color = accent)
                        )
                    }
                    Slider(
                        value = settings.voiceSpeed,
                        onValueChange = onSpeedChange,
                        valueRange = 0.6f..1.8f,
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = accent.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("voice_speed_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("PITCH", style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))
                        Text(
                            String.format(Locale.US, "%.2fx", settings.voicePitch),
                            style = MaterialTheme.typography.labelSmall.copy(color = StatusSpeaking)
                        )
                    }
                    Slider(
                        value = settings.voicePitch,
                        onValueChange = onPitchChange,
                        valueRange = 0.6f..1.6f,
                        colors = SliderDefaults.colors(
                            thumbColor = StatusSpeaking,
                            activeTrackColor = StatusSpeaking,
                            inactiveTrackColor = StatusSpeaking.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("voice_pitch_slider")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 18.dp)
        ) {
            items(ELEVEN_VOICES, key = { it.id }) { profile ->
                val isSelected = profile.id == settings.selectedVoiceId
                val genderColor = when (profile.gender) {
                    VoiceGender.MALE -> accent
                    VoiceGender.FEMALE -> AriaViolet
                    VoiceGender.NEUTRAL -> StatusSpeaking
                }
                HoloPanel(
                    borderColor = if (isSelected) StatusOnline else accent.copy(alpha = 0.3f),
                    contentPadding = 12.dp,
                    onClick = { onSelectVoice(profile) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_card_${profile.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(genderColor.copy(alpha = 0.16f))
                                .border(1.dp, genderColor.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Text(
                                text = profile.name.take(1),
                                style = MaterialTheme.typography.titleMedium.copy(color = genderColor)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected voice",
                                        tint = StatusOnline,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${profile.gender.label} • ${profile.languageLabel} • ${profile.description}",
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Pitch ${profile.pitchMultiplier}x  |  Speed ${profile.speedMultiplier}x",
                                style = MaterialTheme.typography.labelSmall.copy(color = TextMuted)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            onClick = { onPreviewVoice(profile) },
                            shape = CircleShape,
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("preview_voice_${profile.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Preview ${profile.name}",
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

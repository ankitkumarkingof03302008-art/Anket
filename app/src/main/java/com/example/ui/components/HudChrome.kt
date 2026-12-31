package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FaceState
import com.example.ui.theme.HoloPanelBg
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusSpeaking
import com.example.ui.theme.StatusThinking
import com.example.ui.theme.TextOnAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HoloPanel(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    backgroundColor: Color = HoloPanelBg,
    shape: Shape = RoundedCornerShape(18.dp),
    showCorners: Boolean = true,
    contentPadding: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val baseModifier = modifier
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    backgroundColor.copy(alpha = 0.88f),
                    backgroundColor.copy(alpha = 0.72f)
                )
            )
        )
        .border(BorderStroke(1.dp, borderColor), shape)
        .drawBehind {
            if (showCorners) {
                val c = accent.copy(alpha = 0.75f)
                val len = 14.dp.toPx()
                val w = 2.dp.toPx()
                drawLine(c, Offset(0f, 0f), Offset(len, 0f), w)
                drawLine(c, Offset(0f, 0f), Offset(0f, len), w)
                drawLine(c, Offset(size.width, size.height), Offset(size.width - len, size.height), w)
                drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - len), w)
            }
        }
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Column(
        modifier = baseModifier.padding(contentPadding),
        content = content
    )
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    pulse: Boolean = false
) {
    val infinite = rememberInfiniteTransition(label = "pill_pulse")
    val dotAlpha by infinite.animateFloat(
        initialValue = if (pulse) 0.35f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = dotAlpha))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            ),
            color = color
        )
    }
}

@Composable
fun faceStateColor(faceState: FaceState): Color {
    return when (faceState) {
        FaceState.IDLE -> MaterialTheme.colorScheme.primary
        FaceState.LISTENING -> StatusOnline
        FaceState.THINKING -> StatusThinking
        FaceState.SPEAKING -> StatusSpeaking
        FaceState.ERROR -> StatusError
    }
}

@Composable
fun faceStateLabel(faceState: FaceState): String {
    return when (faceState) {
        FaceState.IDLE -> "Standby"
        FaceState.LISTENING -> "Listening"
        FaceState.THINKING -> "Thinking"
        FaceState.SPEAKING -> "Speaking"
        FaceState.ERROR -> "Check Link"
    }
}

@Composable
fun MicOrbButton(
    faceState: FaceState,
    audioLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 68.dp,
    tag: String = "mic_orb_button"
) {
    val targetColor by animateColorAsState(
        targetValue = when (faceState) {
            FaceState.LISTENING -> StatusOnline
            FaceState.SPEAKING -> StatusSpeaking
            FaceState.THINKING -> StatusThinking
            FaceState.ERROR -> StatusError
            FaceState.IDLE -> MaterialTheme.colorScheme.primary
        },
        label = "orb_color"
    )
    val infinite = rememberInfiniteTransition(label = "orb_pulse")
    val ringScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    val icon: ImageVector = when (faceState) {
        FaceState.LISTENING -> Icons.Rounded.GraphicEq
        FaceState.SPEAKING, FaceState.THINKING -> Icons.Rounded.Stop
        else -> Icons.Rounded.Mic
    }
    val desc = when (faceState) {
        FaceState.LISTENING -> "Listening, tap to stop microphone"
        FaceState.SPEAKING -> "Speaking, tap to interrupt"
        FaceState.THINKING -> "Thinking, tap to cancel"
        else -> "Tap to speak with Jarvis"
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(orbSize + 22.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dynamicRadius = (size.minDimension / 2f) *
                (if (faceState == FaceState.LISTENING || faceState == FaceState.SPEAKING) {
                    (0.76f + audioLevel * 0.24f)
                } else {
                    0.78f * (0.94f + (ringScale - 1f) * 0.3f)
                })
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        targetColor.copy(alpha = 0.42f),
                        targetColor.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                ),
                radius = dynamicRadius
            )
        }
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = targetColor,
            shadowElevation = 10.dp,
            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.45f)),
            modifier = Modifier
                .size(orbSize)
                .testTag(tag)
                .semantics { contentDescription = desc }
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = icon,
                    contentDescription = desc,
                    tint = TextOnAccent,
                    modifier = Modifier.size(orbSize * 0.46f)
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.6.sp
                )
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                )
            }
        }
        trailing?.invoke()
    }
}

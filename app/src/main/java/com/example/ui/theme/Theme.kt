package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.FaceStyle

private val JarvisShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(
    faceStyle: FaceStyle = FaceStyle.ARC_CYAN,
    content: @Composable () -> Unit
) {
    val primary = when (faceStyle) {
        FaceStyle.ARC_CYAN -> ArcCyan
        FaceStyle.ARIA_NEURAL -> AriaCyan
        FaceStyle.MARK_GOLD -> MarkGold
    }
    val secondary = when (faceStyle) {
        FaceStyle.ARC_CYAN -> SapphireBlue
        FaceStyle.ARIA_NEURAL -> AriaViolet
        FaceStyle.MARK_GOLD -> MarkAmber
    }
    val outline = when (faceStyle) {
        FaceStyle.ARC_CYAN -> Color(0x5500E5FF)
        FaceStyle.ARIA_NEURAL -> Color(0x557B8CFF)
        FaceStyle.MARK_GOLD -> Color(0x55FFB703)
    }

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = TextOnAccent,
        primaryContainer = primary.copy(alpha = 0.18f),
        onPrimaryContainer = TextPrimary,
        secondary = secondary,
        onSecondary = TextOnAccent,
        secondaryContainer = secondary.copy(alpha = 0.2f),
        onSecondaryContainer = TextPrimary,
        tertiary = StatusSpeaking,
        onTertiary = TextOnAccent,
        background = ObsidianVoid,
        onBackground = TextPrimary,
        surface = DeepSpace,
        onSurface = TextPrimary,
        surfaceVariant = HoloPanelBg,
        onSurfaceVariant = TextSecondary,
        outline = outline,
        outlineVariant = outline.copy(alpha = 0.45f),
        error = StatusError,
        onError = ObsidianVoid
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = JarvisShapes,
        content = content
    )
}

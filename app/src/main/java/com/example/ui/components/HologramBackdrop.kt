package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.ObsidianVoid

@Composable
fun HologramBackdrop(
    modifier: Modifier = Modifier,
    glowIntensity: Float = 0.85f
) {
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val infinite = rememberInfiniteTransition(label = "hud_bg")

    val scanY by infinite.animateFloat(
        initialValue = -0.1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_line"
    )
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hud_backdrop_1798720613112)
    } else {
        null
    }

    Box(modifier = modifier.fillMaxSize().background(ObsidianVoid)) {
        AsyncImage(
            model = R.drawable.img_hud_backdrop_1798720613112,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alpha = 0.78f,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Soft ambient radial energy wash tuned to current AI face theme
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.14f * glowIntensity),
                        secondary.copy(alpha = 0.06f * glowIntensity),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * (0.28f + drift * 0.05f)),
                    radius = size.maxDimension * 0.62f
                )
            )

            // Moving ultra-thin holographic scanline
            val yPos = size.height * scanY
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        accent.copy(alpha = 0.08f * glowIntensity),
                        accent.copy(alpha = 0.18f * glowIntensity),
                        Color.Transparent
                    ),
                    startY = yPos - 42f,
                    endY = yPos + 42f
                ),
                topLeft = Offset(0f, yPos - 42f),
                size = androidx.compose.ui.geometry.Size(size.width, 84f)
            )

            // Sparse floating bokeh nodes
            val seeds = listOf(
                0.12f to 0.21f, 0.84f to 0.16f, 0.24f to 0.68f,
                0.78f to 0.58f, 0.52f to 0.86f, 0.91f to 0.82f,
                0.08f to 0.52f, 0.66f to 0.29f
            )
            seeds.forEachIndexed { idx, (px, py) ->
                val offsetY = if (idx % 2 == 0) drift * 18f else (1f - drift) * 18f
                drawCircle(
                    color = (if (idx % 3 == 0) secondary else accent).copy(alpha = 0.28f * glowIntensity),
                    radius = if (idx % 2 == 0) 3.2f else 2.0f,
                    center = Offset(size.width * px, size.height * py - offsetY)
                )
            }
        }
    }
}

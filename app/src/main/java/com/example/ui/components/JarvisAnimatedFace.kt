package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.FaceState
import com.example.data.FaceStyle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSpeaking
import com.example.ui.theme.StatusThinking
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

/**
 * Centerpiece animated AI Human Face combining high-resolution generated holographic portraits
 * with real-time synchronized lip animation, blinking eyes, listening halo, and thinking orbitals.
 */
@Composable
fun JarvisAnimatedFace(
    faceStyle: FaceStyle,
    faceState: FaceState,
    audioLevel: Float,
    showMeshOverlay: Boolean,
    glowIntensity: Float,
    assistantName: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (faceState) {
        FaceState.THINKING -> StatusThinking
        FaceState.SPEAKING -> StatusSpeaking
        FaceState.ERROR -> StatusError
        else -> MaterialTheme.colorScheme.primary
    }
    val secondary = MaterialTheme.colorScheme.secondary

    val infinite = rememberInfiniteTransition(label = "jarvis_face")

    val slowOrbit by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (faceState == FaceState.THINKING) 3600 else 18000, easing = LinearEasing)
        ),
        label = "slow_orbit"
    )
    val counterOrbit by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (faceState == FaceState.THINKING) 2400 else 12000, easing = LinearEasing)
        ),
        label = "counter_orbit"
    )
    val breath by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )
    val scanSweep by infinite.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.84f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (faceState == FaceState.THINKING) 1200 else 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_sweep"
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = LinearEasing)
        ),
        label = "wave_phase"
    )

    // Periodic realistic blinking
    var blinkAmount by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3600L)
            blinkAmount = 1f
            delay(130L)
            blinkAmount = 0f
            delay(1200L)
        }
    }
    val smoothBlink by animateFloatAsState(
        targetValue = blinkAmount,
        animationSpec = tween(durationMillis = 85),
        label = "blink"
    )
    val smoothAudio by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.65f),
        label = "audio_level"
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(faceStyle.portraitRes)
    } else {
        null
    }

    val stateDesc = when (faceState) {
        FaceState.IDLE -> "$assistantName ready. Tap to speak."
        FaceState.LISTENING -> "$assistantName is listening. Tap to stop."
        FaceState.THINKING -> "$assistantName is thinking. Tap to interrupt."
        FaceState.SPEAKING -> "$assistantName is speaking. Tap to interrupt."
        FaceState.ERROR -> "$assistantName encountered an error. Tap to retry."
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .testTag("jarvis_animated_face")
            .semantics { contentDescription = stateDesc }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            )
    ) {
        // Outer orbital rings & listening/speaking acoustic halo
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.44f
            val energyBoost = if (faceState == FaceState.LISTENING || faceState == FaceState.SPEAKING) {
                smoothAudio * size.minDimension * 0.06f
            } else {
                breath * size.minDimension * 0.015f
            }

            // Atmospheric glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = (0.28f + smoothAudio * 0.25f) * glowIntensity),
                        accent.copy(alpha = 0.09f * glowIntensity),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.25f + energyBoost
                ),
                center = center,
                radius = baseRadius * 1.25f + energyBoost
            )

            // Segmented slow outer orbital ring
            rotate(degrees = slowOrbit, pivot = center) {
                val r = baseRadius * 1.07f
                val stroke = Stroke(width = 3.2f, cap = StrokeCap.Round)
                listOf(10f to 68f, 102f to 42f, 175f to 88f, 290f to 48f).forEach { (start, sweep) ->
                    drawArc(
                        color = accent.copy(alpha = 0.68f * glowIntensity),
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = stroke
                    )
                }
            }

            // Counter-rotating dashed precision inner ring
            rotate(degrees = counterOrbit, pivot = center) {
                val r = baseRadius * 0.99f
                val dashCount = if (faceState == FaceState.THINKING) 24 else 36
                val step = 360f / dashCount
                for (i in 0 until dashCount) {
                    val alpha = if (i % 3 == 0) 0.72f else 0.28f
                    drawArc(
                        color = (if (faceState == FaceState.THINKING) secondary else accent)
                            .copy(alpha = alpha * glowIntensity),
                        startAngle = i * step,
                        sweepAngle = step * 0.48f,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = if (i % 3 == 0) 4.2f else 2f)
                    )
                }
            }

            // Dynamic radial equalizer spikes when Listening or Speaking
            if (faceState == FaceState.LISTENING || faceState == FaceState.SPEAKING) {
                val barCount = 48
                val rStart = baseRadius * 1.02f
                for (i in 0 until barCount) {
                    val angleRad = Math.toRadians((i * (360.0 / barCount))).toFloat()
                    val harmonic = abs(sin(wavePhase + i * 0.55f))
                    val barLen = (4f + smoothAudio * 26f * harmonic) * (size.minDimension / 420f)
                    val sx = center.x + kotlin.math.cos(angleRad) * rStart
                    val sy = center.y + kotlin.math.sin(angleRad) * rStart
                    val ex = center.x + kotlin.math.cos(angleRad) * (rStart + barLen)
                    val ey = center.y + kotlin.math.sin(angleRad) * (rStart + barLen)
                    drawLine(
                        color = accent.copy(alpha = (0.45f + harmonic * 0.55f) * glowIntensity),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Clipped Holographic AI Human Face Portrait + Synchronized Facial Overlays
        Box(
            modifier = Modifier
                .fillMaxSize(0.76f)
                .clip(CircleShape)
                .graphicsLayer {
                    val scale = 1f + breath * 0.016f + (if (faceState == FaceState.SPEAKING) smoothAudio * 0.02f else 0f)
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            AsyncImage(
                model = faceStyle.portraitRes,
                contentDescription = "${faceStyle.displayName} AI face",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Real-time synchronized facial overlay (lips, eyes blink, iris pulse, holographic mesh)
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Soft edge vignette so portrait melts seamlessly into obsidian space
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            ObsidianVoid.copy(alpha = 0.72f),
                            ObsidianVoid
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.48f),
                        radius = size.minDimension * 0.54f
                    )
                )

                // Subtle glowing holographic scanlines & thinking beam
                if (showMeshOverlay) {
                    val lineSpacing = size.height / 28f
                    var y = lineSpacing
                    while (y < size.height) {
                        drawLine(
                            color = accent.copy(alpha = 0.06f * glowIntensity),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                        y += lineSpacing
                    }

                    val beamY = size.height * scanSweep
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                accent.copy(alpha = (if (faceState == FaceState.THINKING) 0.28f else 0.11f) * glowIntensity),
                                Color.Transparent
                            ),
                            startY = beamY - 22f,
                            endY = beamY + 22f
                        ),
                        topLeft = Offset(0f, beamY - 22f),
                        size = Size(size.width, 44f)
                    )
                }

                // Eye landmark coordinates tailored to the generated portraits
                val eyeY = size.height * 0.425f
                val leftEyeX = size.width * 0.365f
                val rightEyeX = size.width * 0.635f

                // Natural eye glow pulse during listening/thinking/speaking
                val eyeAlpha = when (faceState) {
                    FaceState.THINKING -> 0.55f + breath * 0.35f
                    FaceState.LISTENING -> 0.42f + smoothAudio * 0.45f
                    FaceState.SPEAKING -> 0.35f + smoothAudio * 0.30f
                    else -> 0.18f + breath * 0.14f
                } * glowIntensity

                listOf(leftEyeX, rightEyeX).forEach { ex ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = eyeAlpha),
                                Color.Transparent
                            ),
                            center = Offset(ex, eyeY),
                            radius = size.minDimension * 0.075f
                        ),
                        center = Offset(ex, eyeY),
                        radius = size.minDimension * 0.075f
                    )
                    // Natural holographic blink eyelid veil
                    if (smoothBlink > 0.04f) {
                        val lidW = size.width * 0.14f
                        val lidH = size.height * 0.068f * smoothBlink
                        drawRoundRect(
                            color = ObsidianVoid.copy(alpha = 0.88f * smoothBlink),
                            topLeft = Offset(ex - lidW / 2f, eyeY - lidH / 2f),
                            size = Size(lidW, lidH),
                            cornerRadius = CornerRadius(lidW * 0.4f, lidH * 0.5f)
                        )
                        drawLine(
                            color = accent.copy(alpha = 0.7f * smoothBlink),
                            start = Offset(ex - lidW * 0.42f, eyeY),
                            end = Offset(ex + lidW * 0.42f, eyeY),
                            strokeWidth = 2f
                        )
                    }
                }

                // Synchronized Holographic Lip-Sync Mouth Overlay
                val mouthCenterX = size.width * 0.5f
                val mouthCenterY = size.height * when (faceStyle) {
                    FaceStyle.MARK_GOLD -> 0.725f
                    else -> 0.742f
                }
                val mouthWidth = size.width * 0.205f
                val openAmount = when (faceState) {
                    FaceState.SPEAKING -> (0.14f + smoothAudio * 0.86f)
                    FaceState.LISTENING -> (0.04f + smoothAudio * 0.18f)
                    else -> 0f
                }

                if (openAmount > 0.02f) {
                    val apertureHeight = size.height * (0.012f + openAmount * 0.056f)

                    // Subtle dark oral cavity behind luminous vocal waveform
                    val lipPath = Path().apply {
                        moveTo(mouthCenterX - mouthWidth / 2f, mouthCenterY)
                        quadraticTo(
                            mouthCenterX,
                            mouthCenterY - apertureHeight * 0.75f,
                            mouthCenterX + mouthWidth / 2f,
                            mouthCenterY
                        )
                        quadraticTo(
                            mouthCenterX,
                            mouthCenterY + apertureHeight * 0.95f,
                            mouthCenterX - mouthWidth / 2f,
                            mouthCenterY
                        )
                        close()
                    }
                    drawPath(
                        path = lipPath,
                        color = ObsidianVoid.copy(alpha = (0.72f * openAmount).coerceIn(0f, 0.85f))
                    )
                    drawPath(
                        path = lipPath,
                        color = accent.copy(alpha = (0.85f * glowIntensity).coerceIn(0f, 1f)),
                        style = Stroke(width = 2.4f)
                    )

                    // Luminous voice-sync waveform bars inside mouth aperture
                    if (faceState == FaceState.SPEAKING) {
                        val bars = 11
                        val innerW = mouthWidth * 0.74f
                        val spacing = innerW / (bars - 1)
                        for (b in 0 until bars) {
                            val normDist = abs((b - (bars - 1) / 2f) / ((bars - 1) / 2f))
                            val envelope = (1f - normDist * normDist)
                            val mod = abs(sin(wavePhase * 1.4f + b * 0.85f))
                            val bh = apertureHeight * (0.28f + 0.65f * mod) * envelope
                            val bx = mouthCenterX - innerW / 2f + b * spacing
                            drawLine(
                                color = Color.White.copy(alpha = 0.85f),
                                start = Offset(bx, mouthCenterY - bh * 0.45f),
                                end = Offset(bx, mouthCenterY + bh * 0.45f),
                                strokeWidth = 2.8f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Chin / jaw resonance glow synchronized with voice energy
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.34f * openAmount * glowIntensity),
                                Color.Transparent
                            ),
                            center = Offset(mouthCenterX, mouthCenterY + apertureHeight * 0.4f),
                            radius = mouthWidth * 0.85f
                        ),
                        center = Offset(mouthCenterX, mouthCenterY + apertureHeight * 0.4f),
                        radius = mouthWidth * 0.85f
                    )
                }

                // Crisp inner holographic ring border
                drawCircle(
                    color = accent.copy(alpha = 0.55f * glowIntensity),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.minDimension / 2f - 1.5f,
                    style = Stroke(width = 2.5f)
                )
            }
        }

        // Precision HUD corner targeting brackets
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val len = size.minDimension * 0.08f
            val stroke = Stroke(width = 3f, cap = StrokeCap.Square)
            val c = accent.copy(alpha = 0.72f * glowIntensity)
            // Top-left
            drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke.width)
            drawLine(c, Offset(0f, 0f), Offset(0f, len), stroke.width)
            // Top-right
            drawLine(c, Offset(size.width, 0f), Offset(size.width - len, 0f), stroke.width)
            drawLine(c, Offset(size.width, 0f), Offset(size.width, len), stroke.width)
            // Bottom-left
            drawLine(c, Offset(0f, size.height), Offset(len, size.height), stroke.width)
            drawLine(c, Offset(0f, size.height), Offset(0f, size.height - len), stroke.width)
            // Bottom-right
            drawLine(c, Offset(size.width, size.height), Offset(size.width - len, size.height), stroke.width)
            drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - len), stroke.width)
        }
    }
}

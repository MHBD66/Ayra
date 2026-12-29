package com.jarvis.assistant.ui.orb

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.ui.theme.LocalJarvisPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Native Jetpack Compose Canvas 3D Fibonacci dot-sphere orb with HUD rings,
 * audio-reactive waveform, state scan sweep and transition sparks.
 */
@Composable
fun JarvisOrb(
    state: OrbState,
    audioLevel: Float,
    pulseEnabled: Boolean = true,
    reducedMotion: Boolean = false,
    size: Dp = 260.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalJarvisPalette.current
    val sphere = remember { FibonacciSphere() }

    val currentState by rememberUpdatedState(state)
    val currentAudio by rememberUpdatedState(audioLevel.coerceIn(0f, 1f))
    val currentPulse by rememberUpdatedState(pulseEnabled)
    val currentReduced by rememberUpdatedState(reducedMotion)

    var angleY by remember { mutableFloatStateOf(0f) }
    var angleX by remember { mutableFloatStateOf(0.22f) }
    var smoothedAudio by remember { mutableFloatStateOf(0f) }
    var radiusScale by remember { mutableFloatStateOf(1f) }
    var dotScale by remember { mutableFloatStateOf(1f) }
    var orbAlpha by remember { mutableFloatStateOf(0.42f) }
    var elapsedTime by remember { mutableFloatStateOf(0f) }
    var ringPhase by remember { mutableFloatStateOf(0f) }
    var sweepPhase by remember { mutableFloatStateOf(0f) }
    var burst by remember { mutableFloatStateOf(0f) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var lastState by remember { mutableStateOf(state) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    return@withFrameNanos
                }
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = frameNanos
                elapsedTime += dt

                val motion = if (currentPulse && !currentReduced) 1f else 0f
                if (currentState != lastState) {
                    burst = motion
                    lastState = currentState
                }
                burst = (burst - dt * 1.9f).coerceIn(0f, 1f)

                // Smoothly damp audio and state parameters.
                val audioDamp = 1f - exp(-14f * dt)
                smoothedAudio += (currentAudio - smoothedAudio) * audioDamp

                val targetSpeedY: Float
                val targetRadiusScale: Float
                val targetDotScale: Float
                val targetAlpha: Float

                when (currentState) {
                    OrbState.STANDBY -> {
                        val breath = sin(elapsedTime * 1.6f) * 0.025f * motion
                        targetSpeedY = 0.22f
                        targetRadiusScale = 1f + breath
                        targetDotScale = 1f
                        targetAlpha = 0.42f
                    }
                    OrbState.LISTENING -> {
                        val spread = smoothedAudio * 0.24f * motion
                        targetSpeedY = 0.55f + smoothedAudio * 0.35f
                        targetRadiusScale = 1.03f + spread
                        targetDotScale = 1.0f + smoothedAudio * 0.18f * motion
                        targetAlpha = 0.92f
                    }
                    OrbState.THINKING -> {
                        val subtle = sin(elapsedTime * 4.5f) * 0.03f * motion
                        targetSpeedY = 1.65f
                        targetRadiusScale = 0.94f + subtle
                        targetDotScale = 0.72f
                        targetAlpha = 0.85f
                    }
                    OrbState.SPEAKING -> {
                        val pulse = smoothedAudio * 0.34f * motion
                        targetSpeedY = 0.75f + smoothedAudio * 0.45f
                        targetRadiusScale = 1.04f + pulse
                        targetDotScale = 1.0f + smoothedAudio * 0.55f * motion
                        targetAlpha = 1.0f
                    }
                }

                val paramDamp = 1f - exp(-8f * dt)
                radiusScale += (targetRadiusScale - radiusScale) * paramDamp
                dotScale += (targetDotScale - dotScale) * paramDamp
                orbAlpha += (targetAlpha - orbAlpha) * paramDamp

                val speedFactor = if (currentReduced) 0.2f else 1f
                angleY = (angleY + targetSpeedY * speedFactor * dt) % (2f * PI.toFloat())
                angleX = 0.22f + sin(elapsedTime * 0.4f) * 0.08f * motion + dragY * 0.25f

                ringPhase = (ringPhase + (22f + smoothedAudio * 45f) * speedFactor * dt) % 360f
                val sweepSpeed = if (currentState == OrbState.THINKING) 150f else 48f
                sweepPhase = (sweepPhase + sweepSpeed * speedFactor * (0.25f + 0.75f * motion) * dt) % 360f

                val dragDamp = exp(-7f * dt)
                dragX *= dragDamp
                dragY *= dragDamp
            }
        }
    }

    val gestureModifier = if (onClick != null || onLongClick != null) {
        Modifier.pointerInput(onClick, onLongClick) {
            detectTapGestures(
                onTap = { onClick?.invoke() },
                onLongPress = { onLongClick?.invoke() }
            )
            detectDragGestures(
                onDrag = { change, dragAmount ->
                    change.consume()
                    dragX = (dragX + dragAmount.x / 180f).coerceIn(-1f, 1f)
                    dragY = (dragY + dragAmount.y / 180f).coerceIn(-1f, 1f)
                }
            )
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .size(size)
            .then(gestureModifier)
    ) {
        val cx = this.size.width / 2f + dragX * 14f
        val cy = this.size.height / 2f + dragY * 14f
        val minDim = this.size.minDimension
        val baseRadius = (minDim * 0.33f) * radiusScale
        val baseDotPx = minDim * 0.0068f * dotScale
        val dotColor = lerp(palette.primary, palette.accent, 0.45f)
        val motion = if (pulseEnabled && !reducedMotion) 1f else 0f
        val center = Offset(cx, cy)

        // Soft radial glow behind the sphere.
        val glowRadius = baseRadius * 1.9f
        val glowAlpha = (0.08f + orbAlpha * 0.18f + smoothedAudio * 0.12f).coerceIn(0f, 0.38f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.glow.copy(alpha = glowAlpha),
                    Color.Transparent
                ),
                center = center,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = center
        )

        // Outer orbital ring and counter-rotating segmented arcs.
        val outerR = baseRadius * 1.24f
        drawArc(
            color = palette.accent.copy(alpha = (0.12f + orbAlpha * 0.28f).coerceIn(0f, 0.55f)),
            startAngle = ringPhase,
            sweepAngle = 235f,
            useCenter = false,
            topLeft = Offset(cx - outerR, cy - outerR),
            size = Size(outerR * 2f, outerR * 2f),
            style = Stroke(width = 1.3f, cap = StrokeCap.Round)
        )
        val segR = baseRadius * 1.36f
        for (i in 0 until 6) {
            drawArc(
                color = palette.accent.copy(alpha = (0.08f + orbAlpha * 0.22f).coerceIn(0f, 0.4f)),
                startAngle = -ringPhase * 1.35f + i * 60f,
                sweepAngle = 18f,
                useCenter = false,
                topLeft = Offset(cx - segR, cy - segR),
                size = Size(segR * 2f, segR * 2f),
                style = Stroke(width = 1.6f, cap = StrokeCap.Round)
            )
        }

        // Audio-reactive ripple rings while listening or speaking.
        if (state == OrbState.LISTENING || state == OrbState.SPEAKING) {
            for (i in 0 until 3) {
                val progress = (elapsedTime * 0.75f + i / 3f) % 1f
                val rippleR = baseRadius * (1.04f + progress * 0.52f)
                val rippleAlpha = (1f - progress) * (0.25f + smoothedAudio * 0.6f) * motion
                drawCircle(
                    color = palette.accent.copy(alpha = rippleAlpha.coerceIn(0f, 0.8f)),
                    radius = rippleR,
                    center = center,
                    style = Stroke(width = 1.4f)
                )
            }

            // Waveform bars around the ring.
            val barCount = 48
            val barBaseR = baseRadius * 1.15f
            for (i in 0 until barCount) {
                val angle = (i.toFloat() / barCount) * 2f * PI.toFloat() + ringPhase * 0.006f
                val wave = 0.35f + 0.65f * abs(sin(i * 1.7f + elapsedTime * 5.5f))
                val barLen = (2f + 22f * smoothedAudio * wave) * motion
                val start = Offset(
                    cx + cos(angle) * barBaseR,
                    cy + sin(angle) * barBaseR
                )
                val end = Offset(
                    cx + cos(angle) * (barBaseR + barLen),
                    cy + sin(angle) * (barBaseR + barLen)
                )
                drawLine(
                    color = palette.accent.copy(alpha = (0.18f + smoothedAudio * 0.55f).coerceIn(0f, 0.8f)),
                    start = start,
                    end = end,
                    strokeWidth = 1.8f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Rotating processing sweep, strongest while thinking.
        val sweepBoost = if (state == OrbState.THINKING) 1f else 0.35f
        val sweepR = baseRadius * 1.08f
        for (i in 0 until 5) {
            drawArc(
                color = palette.accent.copy(
                    alpha = ((0.42f - i * 0.075f) * orbAlpha * sweepBoost * (0.3f + 0.7f * motion)).coerceIn(0f, 0.6f)
                ),
                startAngle = sweepPhase - i * 9f,
                sweepAngle = 58f - i * 8f,
                useCenter = false,
                topLeft = Offset(cx - sweepR, cy - sweepR),
                size = Size(sweepR * 2f, sweepR * 2f),
                style = Stroke(width = 2f, cap = StrokeCap.Round)
            )
        }

        // State transition spark pool (fixed 18 particles).
        if (burst > 0.01f && motion > 0f) {
            for (i in 0 until 18) {
                val angle = (i.toFloat() / 18f) * 2f * PI.toFloat() + i * 0.09f
                val dist = baseRadius * (1.02f + (1f - burst) * 0.72f)
                drawCircle(
                    color = palette.accent.copy(alpha = (burst * 0.75f).coerceIn(0f, 1f)),
                    radius = (1.2f + (i % 3) * 0.7f) * burst,
                    center = Offset(cx + cos(angle) * dist, cy + sin(angle) * dist)
                )
            }
        }

        // 3D Fibonacci dot-sphere core.
        val projected = ArrayList<FibonacciSphere.ProjectedPoint>(sphere.points.size)
        for (p in sphere.points) {
            projected.add(sphere.project(p, angleY, angleX, baseRadius, cx, cy))
        }
        projected.sortBy { it.depth }

        for (pt in projected) {
            // Normalize depth (-1..+1) -> (0..1) so front dots are larger and brighter.
            val depthNorm = ((pt.depth + 1f) * 0.5f).coerceIn(0f, 1f)
            val radius = baseDotPx * (0.45f + 0.85f * depthNorm) * pt.perspective
            val alpha = ((0.18f + 0.82f * depthNorm) * orbAlpha).coerceIn(0.05f, 1f)
            drawCircle(
                color = dotColor.copy(alpha = alpha),
                radius = radius,
                center = Offset(pt.screenX, pt.screenY)
            )
        }
    }
}

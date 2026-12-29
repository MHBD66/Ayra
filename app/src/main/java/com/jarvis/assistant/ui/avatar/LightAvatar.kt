package com.jarvis.assistant.ui.avatar

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.ui.orb.OrbState
import com.jarvis.assistant.ui.theme.LocalJarvisPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Glowing humanoid "made of light" character with distinct female and male silhouettes.
 * Drawn procedurally with layered bloom strokes, sampled light dots, body filaments,
 * a pulsing chest core and state-driven HUD halos.
 */
@Composable
fun LightAvatar(
    mode: AvatarMode,
    state: OrbState,
    audioLevel: Float,
    pulseEnabled: Boolean = true,
    reducedMotion: Boolean = false,
    width: Dp = 236.dp,
    height: Dp = 326.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (mode == AvatarMode.ORB) return

    val palette = LocalJarvisPalette.current
    val male = mode == AvatarMode.MALE
    val curves = remember(male) { buildFigureCurves(male) }
    val eyePoints = remember(male) { if (male) listOf(P(0.468f, 0.162f), P(0.532f, 0.162f)) else listOf(P(0.472f, 0.165f), P(0.528f, 0.165f)) }
    val corePoint = remember(male) { if (male) P(0.50f, 0.395f) else P(0.50f, 0.385f) }

    val currentState by rememberUpdatedState(state)
    val currentAudio by rememberUpdatedState(audioLevel.coerceIn(0f, 1f))
    val currentPulse by rememberUpdatedState(pulseEnabled)
    val currentReduced by rememberUpdatedState(reducedMotion)

    var elapsed by remember { mutableFloatStateOf(0f) }
    var smoothedAudio by remember { mutableFloatStateOf(0f) }
    var glowBoost by remember { mutableFloatStateOf(0f) }
    var breath by remember { mutableFloatStateOf(1f) }
    var ringPhase by remember { mutableFloatStateOf(0f) }
    var scanY by remember { mutableFloatStateOf(0.1f) }
    var burst by remember { mutableFloatStateOf(0f) }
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
                elapsed += dt

                val motion = if (currentPulse && !currentReduced) 1f else 0f
                if (currentState != lastState) {
                    burst = motion
                    lastState = currentState
                }
                burst = (burst - dt * 1.8f).coerceIn(0f, 1f)

                val audioDamp = 1f - exp(-14f * dt)
                smoothedAudio += (currentAudio - smoothedAudio) * audioDamp

                val targetGlow = when (currentState) {
                    OrbState.STANDBY -> 0.32f
                    OrbState.LISTENING -> 0.72f
                    OrbState.THINKING -> 0.58f
                    OrbState.SPEAKING -> 0.95f
                }
                glowBoost += (targetGlow - glowBoost) * (1f - exp(-6f * dt))

                val breathTarget = when (currentState) {
                    OrbState.STANDBY -> 1f + sin(elapsed * 1.5f) * 0.012f * motion
                    OrbState.LISTENING -> 1f + smoothedAudio * 0.035f * motion
                    OrbState.THINKING -> 1f + sin(elapsed * 4f) * 0.008f * motion
                    OrbState.SPEAKING -> 1f + smoothedAudio * 0.05f * motion
                }
                breath += (breathTarget - breath) * (1f - exp(-8f * dt))

                val speed = if (currentReduced) 0.18f else 1f
                ringPhase = (ringPhase + (26f + smoothedAudio * 55f) * speed * dt) % 360f

                val scanSpeed = if (currentState == OrbState.THINKING) 0.75f else 0.22f
                scanY += scanSpeed * speed * (0.3f + 0.7f * motion) * dt
                if (scanY > 0.98f) scanY = 0.06f
            }
        }
    }

    val gestureModifier = if (onClick != null || onLongClick != null) {
        Modifier.pointerInput(onClick, onLongClick) {
            detectTapGestures(
                onTap = { onClick?.invoke() },
                onLongPress = { onLongClick?.invoke() }
            )
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .then(gestureModifier)
    ) {
        val w = this.size.width
        val h = this.size.height
        val motion = if (pulseEnabled && !reducedMotion) 1f else 0f
        val center = Offset(w * 0.5f, h * 0.45f)
        val glowColor = palette.glow
        val lightColor = lerp(palette.primary, palette.accent, 0.55f)
        val hotColor = lerp(lightColor, Color.White, 0.6f)

        fun pt(p: P): Offset = Offset(p.x * w, p.y * h)

        // 1) Ambient bloom behind the character.
        val haloRadius = maxOf(w, h) * (0.62f + breath * 0.04f + smoothedAudio * 0.08f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = (0.10f + glowBoost * 0.16f).coerceIn(0f, 0.35f)),
                    glowColor.copy(alpha = 0.04f),
                    Color.Transparent
                ),
                center = center,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = center
        )

        // 2) Rotating HUD halo arcs around the figure.
        val orbitRx = w * 0.43f
        val orbitRy = h * 0.335f
        drawOval(
            color = lightColor.copy(alpha = (0.10f + glowBoost * 0.12f).coerceIn(0f, 0.3f)),
            topLeft = Offset(center.x - orbitRx, center.y - orbitRy),
            size = Size(orbitRx * 2f, orbitRy * 2f),
            style = strokePx(1.2f)
        )
        for (i in 0 until 4) {
            drawArc(
                color = lightColor.copy(alpha = (0.20f + glowBoost * 0.28f).coerceIn(0f, 0.55f)),
                startAngle = ringPhase + i * 90f,
                sweepAngle = 34f,
                useCenter = false,
                topLeft = Offset(center.x - orbitRx * 1.06f, center.y - orbitRy * 1.06f),
                size = Size(orbitRx * 2.12f, orbitRy * 2.12f),
                style = strokePx(1.6f, cap = StrokeCap.Round)
            )
        }

        // 3) Rising dust particles.
        val dustCount = if (motion > 0f) 34 else 18
        for (i in 0 until dustCount) {
            val seedX = frac(sin(i * 12.9898f + 4.1f) * 43758.5453f)
            val seedY = frac(sin(i * 78.233f + 1.7f) * 12345.6789f)
            val speed = 0.018f + frac(sin(i * 3.7f) * 9182.1f) * 0.035f
            val driftSpeed = if (state == OrbState.THINKING) speed * 1.8f else speed
            val yNorm = if (motion > 0f) {
                frac(seedY - elapsed * driftSpeed * motion + i * 0.017f)
            } else {
                seedY
            }
            val x = w * (0.20f + seedX * 0.60f) + sin(elapsed * 0.7f + i * 1.9f) * 5f * motion
            val y = h * (0.06f + yNorm * 0.86f)
            val twinkle = 0.25f + 0.45f * (0.5f + 0.5f * sin(elapsed * 1.6f + i * 2.3f)) * (if (motion > 0f) 1f else 0.5f)
            val radius = (0.8f + frac(sin(i * 5.3f) * 2741.7f) * 1.6f) * (w / 240f)
            drawCircle(
                color = lightColor.copy(alpha = (twinkle * (0.35f + glowBoost * 0.4f)).coerceIn(0f, 0.75f)),
                radius = radius,
                center = Offset(x, y)
            )
        }

        // 4) Character, gently breathing/scaling from its chest.
        scale(scaleX = breath, scaleY = breath, pivot = pt(corePoint)) {
            // 4a) Body light filaments (vertical strands filling the silhouette).
            val filamentCount = if (male) 16 else 14
            for (i in 0 until filamentCount) {
                val offset = (i + 0.5f) / filamentCount * 2f - 1f
                val strandPath = Path()
                val segments = 16
                for (s in 0..segments) {
                    val yNorm = 0.29f + (s.toFloat() / segments) * 0.60f
                    val halfWidth = silhouetteHalfWidth(yNorm, male)
                    val sway = sin(yNorm * 9f + elapsed * 1.4f + i * 0.85f) * 0.022f * motion
                    val xNorm = 0.5f + offset * halfWidth * 0.82f + sway
                    val sx = xNorm * w
                    val sy = yNorm * h
                    if (s == 0) strandPath.moveTo(sx, sy) else strandPath.lineTo(sx, sy)
                }
                val fade = sin(((i + 0.5f) / filamentCount) * PI).toFloat().coerceIn(0f, 1f)
                val strandColor = if (i % 2 == 0) glowColor else lightColor
                val strandAlpha = (0.10f + 0.22f * fade * glowBoost).coerceIn(0f, 0.4f)
                drawPath(
                    path = strandPath,
                    color = strandColor.copy(alpha = strandAlpha),
                    style = strokePx(2.6f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = strandPath,
                    color = hotColor.copy(alpha = strandAlpha * 0.7f),
                    style = strokePx(1.0f, cap = StrokeCap.Round)
                )
            }

            // 4b) Layered bloom contours along every silhouette curve.
            curves.forEach { curve ->
                val path = Path().apply {
                    val p0 = pt(curve.p0)
                    val p1 = pt(curve.p1)
                    val p2 = pt(curve.p2)
                    val p3 = pt(curve.p3)
                    moveTo(p0.x, p0.y)
                    cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
                }
                val fadeBottom = if (curve.fadeBottom) 0.45f else 1f
                val wScale = w / 240f

                // Wide soft bloom layers.
                drawPath(
                    path = path,
                    color = glowColor.copy(alpha = (0.045f * glowBoost * curve.weight * fadeBottom).coerceIn(0f, 0.2f)),
                    style = strokePx(12f * wScale, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = glowColor.copy(alpha = (0.09f * glowBoost * curve.weight * fadeBottom).coerceIn(0f, 0.3f)),
                    style = strokePx(5.5f * wScale, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = lightColor.copy(alpha = (0.17f * curve.weight * fadeBottom).coerceIn(0f, 0.5f)),
                    style = strokePx(2.4f * wScale, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = hotColor.copy(alpha = (0.70f * curve.weight * fadeBottom).coerceIn(0f, 0.95f)),
                    style = strokePx(1.25f * wScale, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // 4c) Sampled point cloud drifting along the silhouette.
            curves.forEachIndexed { curveIndex, curve ->
                for (d in 0 until curve.dots) {
                    val baseT = (d + 0.5f) / curve.dots
                    val t = frac(baseT + elapsed * 0.035f * motion * curve.weight)
                    val p = cubicPoint(curve, t)
                    val tx = (cubicPoint(curve, (t + 0.01f).coerceAtMost(1f)).x - p.x) * w
                    val ty = (cubicPoint(curve, (t + 0.01f).coerceAtMost(1f)).y - p.y) * h
                    val len = kotlin.math.hypot(tx.toDouble(), ty.toDouble()).toFloat().coerceAtLeast(0.0001f)
                    val nx = -ty / len
                    val ny = tx / len
                    val jitter = sin(elapsed * 1.8f + d * 1.3f + curveIndex) * 0.006f * motion
                    val offsetPx = (d % 3 - 1) * 0.010f * w + jitter * w
                    val x = p.x * w + nx * offsetPx
                    val y = p.y * h + ny * offsetPx
                    if (y < 0f || y > h) continue
                    val verticalFade = if (curve.fadeBottom) (1f - (p.y - 0.55f).coerceIn(0f, 0.45f) / 0.45f * 0.65f) else 1f
                    val pulse = 0.55f + 0.45f * (0.5f + 0.5f * sin(elapsed * 2.6f + d * 0.7f + curveIndex * 0.5f))
                    val alpha = (0.28f + 0.42f * pulse * glowBoost) * curve.weight * verticalFade
                    val dotR = (0.9f + ((d * 7 + curveIndex * 3) % 5) * 0.22f) * (w / 240f)
                    drawCircle(
                        color = lerp(glowColor, lightColor, 0.5f).copy(alpha = alpha.coerceIn(0f, 0.9f)),
                        radius = dotR,
                        center = Offset(x, y)
                    )
                }
            }

            // 4d) Faint facial light: two eye glints and a soft cheek highlight.
            eyePoints.forEach { eye ->
                val c = pt(eye)
                drawCircle(
                    color = glowColor.copy(alpha = 0.18f + 0.18f * glowBoost),
                    radius = w * 0.016f,
                    center = c
                )
                drawCircle(
                    color = hotColor.copy(alpha = 0.85f),
                    radius = w * 0.0055f,
                    center = c
                )
            }

            // 4e) Pulsing chest core.
            val core = pt(corePoint)
            val corePulse = 0.5f + 0.5f * sin(elapsed * (if (state == OrbState.SPEAKING) 6.5f else 2.4f))
            val coreR = w * (0.035f + 0.012f * corePulse + 0.030f * smoothedAudio)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        hotColor.copy(alpha = 0.85f),
                        glowColor.copy(alpha = (0.30f + 0.25f * glowBoost).coerceIn(0f, 0.6f)),
                        Color.Transparent
                    ),
                    center = core,
                    radius = coreR * 2.6f
                ),
                radius = coreR * 2.6f,
                center = core
            )
            drawCircle(
                color = hotColor.copy(alpha = 0.9f),
                radius = coreR * 0.42f,
                center = core
            )

            // Audio-reactive rays around the core during listening / speaking.
            if ((state == OrbState.LISTENING || state == OrbState.SPEAKING) && motion > 0f) {
                val rayCount = 28
                for (i in 0 until rayCount) {
                    val angle = (i.toFloat() / rayCount) * 2f * PI.toFloat() + elapsed * 0.25f
                    val wave = 0.4f + 0.6f * abs(sin(i * 1.9f + elapsed * 5f))
                    val inner = coreR * 1.35f
                    val outer = inner + w * (0.012f + 0.085f * smoothedAudio * wave)
                    drawLine(
                        color = lightColor.copy(alpha = (0.20f + 0.45f * smoothedAudio).coerceIn(0f, 0.7f)),
                        start = Offset(core.x + cos(angle) * inner, core.y + sin(angle) * inner),
                        end = Offset(core.x + cos(angle) * outer, core.y + sin(angle) * outer),
                        strokeWidth = 1.5f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // 5) Listening ripple rings expanding from the head/shoulders.
        if (state == OrbState.LISTENING || state == OrbState.SPEAKING) {
            for (i in 0 until 3) {
                val progress = (elapsed * 0.55f + i / 3f) % 1f
                val r = w * (0.22f + progress * 0.24f)
                val alpha = (1f - progress) * (0.14f + 0.34f * smoothedAudio)
                drawCircle(
                    color = glowColor.copy(alpha = alpha.coerceIn(0f, 0.5f)),
                    radius = r,
                    center = center,
                    style = strokePx(1.3f)
                )
            }
        }

        // 6) Thinking scan band sweeping down the figure.
        if (state == OrbState.THINKING) {
            val bandCenterY = scanY * h
            val bandHeight = h * 0.10f
            val bandTop = (bandCenterY - bandHeight / 2f).coerceIn(0f, h)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        glowColor.copy(alpha = (0.26f * (0.4f + 0.6f * motion)).coerceIn(0f, 0.3f)),
                        hotColor.copy(alpha = (0.34f * (0.4f + 0.6f * motion)).coerceIn(0f, 0.4f)),
                        glowColor.copy(alpha = (0.26f * (0.4f + 0.6f * motion)).coerceIn(0f, 0.3f)),
                        Color.Transparent
                    ),
                    startY = bandTop,
                    endY = bandTop + bandHeight
                ),
                topLeft = Offset(w * 0.18f, bandTop),
                size = Size(w * 0.64f, bandHeight)
            )
        }

        // 7) State-transition spark burst.
        if (burst > 0.01f && motion > 0f) {
            val burstOrigin = pt(corePoint)
            for (i in 0 until 20) {
                val angle = (i.toFloat() / 20f) * 2f * PI.toFloat() + i * 0.13f
                val dist = w * (0.04f + (1f - burst) * 0.42f)
                drawCircle(
                    color = hotColor.copy(alpha = (burst * 0.8f).coerceIn(0f, 0.9f)),
                    radius = (1.0f + (i % 3) * 0.6f) * burst * (w / 240f),
                    center = Offset(burstOrigin.x + cos(angle) * dist, burstOrigin.y + sin(angle) * dist)
                )
            }
        }
    }
}

private data class P(val x: Float, val y: Float)

private data class Curve(
    val p0: P,
    val p1: P,
    val p2: P,
    val p3: P,
    val weight: Float = 1f,
    val dots: Int = 18,
    val fadeBottom: Boolean = false
)

private fun cubicPoint(curve: Curve, t: Float): P {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val a = uu * u
    val b = 3f * uu * t
    val c = 3f * u * tt
    val d = tt * t
    return P(
        a * curve.p0.x + b * curve.p1.x + c * curve.p2.x + d * curve.p3.x,
        a * curve.p0.y + b * curve.p1.y + c * curve.p2.y + d * curve.p3.y
    )
}

private fun frac(v: Float): Float = v - kotlin.math.floor(v)

/** Half-width of the torso/dress at a given normalized vertical position. */
private fun silhouetteHalfWidth(y: Float, male: Boolean): Float {
    return if (male) {
        when {
            y < 0.42f -> lerpF(0.10f, 0.14f, (y - 0.29f) / 0.13f)
            y < 0.62f -> lerpF(0.14f, 0.12f, (y - 0.42f) / 0.20f)
            else -> lerpF(0.12f, 0.10f, ((y - 0.62f) / 0.26f).coerceIn(0f, 1f))
        }
    } else {
        when {
            y < 0.38f -> lerpF(0.09f, 0.115f, (y - 0.29f) / 0.09f)
            y < 0.53f -> lerpF(0.115f, 0.075f, (y - 0.38f) / 0.15f)
            else -> lerpF(0.075f, 0.19f, ((y - 0.53f) / 0.36f).coerceIn(0f, 1f))
        }
    }
}


private fun strokePx(widthPx: Float, cap: StrokeCap = StrokeCap.Butt, join: StrokeJoin = StrokeJoin.Miter): Stroke {
    return Stroke(width = widthPx.dp, cap = cap, join = join)
}

private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

private fun buildFigureCurves(male: Boolean): List<Curve> {
    val list = mutableListOf<Curve>()
    val mirrorX = { p: P -> P(1f - p.x, p.y) }
    fun add(
        p0: P, p1: P, p2: P, p3: P,
        weight: Float = 1f,
        dots: Int = 18,
        fadeBottom: Boolean = false
    ) {
        list.add(Curve(p0, p1, p2, p3, weight, dots, fadeBottom))
    }
    fun addMirrored(
        p0: P, p1: P, p2: P, p3: P,
        weight: Float = 1f,
        dots: Int = 18,
        fadeBottom: Boolean = false
    ) {
        add(p0, p1, p2, p3, weight, dots, fadeBottom)
        add(mirrorX(p0), mirrorX(p1), mirrorX(p2), mirrorX(p3), weight, dots, fadeBottom)
    }

    if (male) {
        // Head and jaw (broader, defined).
        addMirrored(P(0.50f, 0.060f), P(0.395f, 0.068f), P(0.380f, 0.170f), P(0.430f, 0.250f), 1f, 22)
        add(P(0.430f, 0.250f), P(0.465f, 0.278f), P(0.535f, 0.278f), P(0.570f, 0.250f), 0.95f, 16)
        // Short crown / hair.
        addMirrored(P(0.50f, 0.048f), P(0.392f, 0.060f), P(0.374f, 0.128f), P(0.412f, 0.152f), 0.9f, 18)
        add(P(0.420f, 0.098f), P(0.468f, 0.032f), P(0.548f, 0.036f), P(0.598f, 0.108f), 0.85f, 16)
        // Neck.
        addMirrored(P(0.452f, 0.262f), P(0.452f, 0.292f), P(0.440f, 0.310f), P(0.420f, 0.322f), 0.85f, 10)
        // Broad shoulders.
        addMirrored(P(0.420f, 0.322f), P(0.340f, 0.320f), P(0.280f, 0.340f), P(0.262f, 0.402f), 1.05f, 22)
        // Arms (outer + inner + hand) — straighter, stronger.
        addMirrored(P(0.262f, 0.402f), P(0.232f, 0.490f), P(0.216f, 0.582f), P(0.248f, 0.672f), 1f, 24, fadeBottom = true)
        addMirrored(P(0.338f, 0.415f), P(0.322f, 0.505f), P(0.310f, 0.585f), P(0.306f, 0.664f), 0.72f, 20, fadeBottom = true)
        addMirrored(P(0.248f, 0.672f), P(0.264f, 0.698f), P(0.292f, 0.690f), P(0.306f, 0.664f), 0.8f, 10, fadeBottom = true)
        // Torso sides (structured jacket).
        addMirrored(P(0.352f, 0.415f), P(0.372f, 0.462f), P(0.384f, 0.522f), P(0.376f, 0.602f), 0.95f, 18)
        // Jacket lapel / center seam.
        add(P(0.430f, 0.322f), P(0.462f, 0.420f), P(0.500f, 0.492f), P(0.500f, 0.560f), 0.65f, 16)
        add(P(0.570f, 0.322f), P(0.538f, 0.420f), P(0.500f, 0.492f), P(0.500f, 0.560f), 0.65f, 16)
        add(P(0.500f, 0.560f), P(0.500f, 0.660f), P(0.500f, 0.760f), P(0.500f, 0.880f), 0.55f, 16, fadeBottom = true)
        // Belt line.
        add(P(0.378f, 0.592f), P(0.430f, 0.606f), P(0.570f, 0.606f), P(0.622f, 0.592f), 0.65f, 16)
        // Legs — outer and inner.
        addMirrored(P(0.376f, 0.602f), P(0.360f, 0.702f), P(0.364f, 0.802f), P(0.382f, 0.902f), 0.95f, 22, fadeBottom = true)
        addMirrored(P(0.474f, 0.614f), P(0.462f, 0.720f), P(0.466f, 0.812f), P(0.474f, 0.900f), 0.72f, 20, fadeBottom = true)
    } else {
        // Head and soft jaw.
        addMirrored(P(0.50f, 0.062f), P(0.404f, 0.074f), P(0.396f, 0.172f), P(0.442f, 0.246f), 1f, 22)
        add(P(0.442f, 0.246f), P(0.472f, 0.268f), P(0.528f, 0.268f), P(0.558f, 0.246f), 0.95f, 16)
        // Long flowing light hair.
        addMirrored(P(0.50f, 0.052f), P(0.352f, 0.062f), P(0.300f, 0.220f), P(0.320f, 0.436f), 0.95f, 28)
        addMirrored(P(0.438f, 0.070f), P(0.356f, 0.138f), P(0.344f, 0.282f), P(0.372f, 0.410f), 0.75f, 22)
        add(P(0.50f, 0.052f), P(0.446f, 0.028f), P(0.554f, 0.028f), P(0.50f, 0.052f), 0.7f, 12)
        addMirrored(P(0.322f, 0.436f), P(0.288f, 0.512f), P(0.330f, 0.582f), P(0.298f, 0.668f), 0.7f, 18, fadeBottom = true)
        addMirrored(P(0.378f, 0.404f), P(0.352f, 0.500f), P(0.356f, 0.590f), P(0.336f, 0.678f), 0.55f, 16, fadeBottom = true)
        // Neck.
        addMirrored(P(0.466f, 0.258f), P(0.466f, 0.284f), P(0.462f, 0.302f), P(0.446f, 0.316f), 0.85f, 10)
        // Soft sloped shoulders.
        addMirrored(P(0.446f, 0.316f), P(0.384f, 0.322f), P(0.338f, 0.342f), P(0.326f, 0.392f), 1.05f, 20)
        // Arms (outer + inner + hand) — slender.
        addMirrored(P(0.326f, 0.392f), P(0.296f, 0.472f), P(0.270f, 0.552f), P(0.300f, 0.632f), 1f, 22)
        addMirrored(P(0.372f, 0.402f), P(0.356f, 0.482f), P(0.340f, 0.552f), P(0.346f, 0.624f), 0.72f, 18)
        addMirrored(P(0.300f, 0.632f), P(0.314f, 0.656f), P(0.334f, 0.644f), P(0.346f, 0.624f), 0.8f, 10)
        // Narrow waist.
        addMirrored(P(0.388f, 0.402f), P(0.400f, 0.442f), P(0.426f, 0.482f), P(0.420f, 0.522f), 0.95f, 16)
        // Flared light dress fading into dust.
        addMirrored(P(0.420f, 0.522f), P(0.396f, 0.602f), P(0.342f, 0.722f), P(0.300f, 0.842f), 1f, 26, fadeBottom = true)
        addMirrored(P(0.300f, 0.842f), P(0.376f, 0.884f), P(0.440f, 0.902f), P(0.500f, 0.922f), 0.7f, 18, fadeBottom = true)
        // Dress inner fold lines.
        addMirrored(P(0.462f, 0.535f), P(0.448f, 0.640f), P(0.414f, 0.760f), P(0.372f, 0.862f), 0.55f, 18, fadeBottom = true)
        add(P(0.500f, 0.530f), P(0.500f, 0.660f), P(0.500f, 0.790f), P(0.500f, 0.900f), 0.45f, 16, fadeBottom = true)
    }
    return list
}

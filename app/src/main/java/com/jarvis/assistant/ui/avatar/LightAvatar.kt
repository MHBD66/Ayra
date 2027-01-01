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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.sin

/**
 * Stonic-style "made of light" character: a distinct head/face with eyes and mouth,
 * gendered hair + torso, a pulsing chest core, halo rings and state-driven expressions.
 * Female = long light hair + flared dress; Male = short hair + structured jacket.
 */
@Composable
fun LightAvatar(
    mode: AvatarMode,
    state: OrbState,
    audioLevel: Float,
    pulseEnabled: Boolean = true,
    reducedMotion: Boolean = false,
    width: Dp = 220.dp,
    height: Dp = 300.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (mode == AvatarMode.ORB) return

    val palette = LocalJarvisPalette.current
    val male = mode == AvatarMode.MALE

    val currentState by rememberUpdatedState(state)
    val currentAudio by rememberUpdatedState(audioLevel.coerceIn(0f, 1f))
    val currentPulse by rememberUpdatedState(pulseEnabled)
    val currentReduced by rememberUpdatedState(reducedMotion)

    var elapsed by remember { mutableFloatStateOf(0f) }
    var smoothedAudio by remember { mutableFloatStateOf(0f) }
    var blinkTimer by remember { mutableFloatStateOf(0f) }
    var glowBoost by remember { mutableFloatStateOf(0f) }
    var breath by remember { mutableFloatStateOf(1f) }
    var ringPhase by remember { mutableFloatStateOf(0f) }
    var scanY by remember { mutableFloatStateOf(0.05f) }
    var burst by remember { mutableFloatStateOf(0f) }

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

                // Blink eyes every ~3.5s for ~0.18s
                blinkTimer += dt * motion
                if (blinkTimer > 3.5f) blinkTimer = 0f
                val blink = if (blinkTimer > 3.32f) 0f else 1f

                val audioDamp = 1f - exp(-14f * dt)
                smoothedAudio += (currentAudio - smoothedAudio) * audioDamp

                val targetGlow = when (currentState) {
                    OrbState.STANDBY -> 0.30f
                    OrbState.LISTENING -> 0.70f
                    OrbState.THINKING -> 0.55f
                    OrbState.SPEAKING -> 0.95f
                }
                glowBoost += (targetGlow - glowBoost) * (1f - exp(-6f * dt))

                val breathTarget = when (currentState) {
                    OrbState.STANDBY -> 1f + sin(elapsed * 1.4f) * 0.010f * motion
                    OrbState.LISTENING -> 1f + smoothedAudio * 0.030f * motion
                    OrbState.THINKING -> 1f + sin(elapsed * 3.5f) * 0.006f * motion
                    OrbState.SPEAKING -> 1f + smoothedAudio * 0.045f * motion
                }
                breath += (breathTarget - breath) * (1f - exp(-8f * dt))

                val speed = if (currentReduced) 0.18f else 1f
                ringPhase = (ringPhase + (24f + smoothedAudio * 50f) * speed * dt) % 360f

                val scanSpeed = if (currentState == OrbState.THINKING) 0.7f else 0.2f
                scanY += scanSpeed * speed * (0.3f + 0.7f * motion) * dt
                if (scanY > 0.96f) scanY = 0.04f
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
        modifier = modifier.size(width = width, height = height).then(gestureModifier)
    ) {
        val w = this.size.width
        val h = this.size.height
        val motion = if (pulseEnabled && !reducedMotion) 1f else 0f
        val cx = w * 0.5f
        val faceCy = h * 0.215f // face center
        val bodyCy = h * 0.56f   // torso center
        val glowColor = palette.glow
        val lightColor = lerp(palette.primary, palette.accent, 0.55f)
        val hotColor = lerp(lightColor, Color.White, 0.6f)

        fun pt(x: Float, y: Float) = Offset(x * w, y * h)

        // 1) Ambient bloom behind the whole figure.
        val haloR = maxOf(w, h) * (0.60f + breath * 0.035f + smoothedAudio * 0.07f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = (0.10f + glowBoost * 0.15f).coerceIn(0f, 0.34f)),
                    glowColor.copy(alpha = 0.04f),
                    Color.Transparent
                ),
                center = Offset(cx, h * 0.44f),
                radius = haloR
            ),
            radius = haloR,
            center = Offset(cx, h * 0.44f)
        )

        // 2) Rotating HUD halo rings around figure.
        val orbitRx = w * 0.41f
        val orbitRy = h * 0.30f
        drawOval(
            color = lightColor.copy(alpha = (0.09f + glowBoost * 0.11f).coerceIn(0f, 0.28f)),
            topLeft = Offset(cx - orbitRx, faceCy - orbitRy),
            size = Size(orbitRx * 2f, orbitRy * 2f),
            style = Stroke(width = 1.0f)
        )
        for (i in 0 until 4) {
            drawArc(
                color = lightColor.copy(alpha = (0.18f + glowBoost * 0.26f).coerceIn(0f, 0.52f)),
                startAngle = ringPhase + i * 90f,
                sweepAngle = 32f,
                useCenter = false,
                topLeft = Offset(cx - orbitRx * 1.08f, faceCy - orbitRy * 1.08f),
                size = Size(orbitRx * 2.16f, orbitRy * 2.16f),
                style = Stroke(width = 1.4f, cap = StrokeCap.Round)
            )
        }

        // 3) Rising light dust.
        val dustCount = if (motion > 0f) 30 else 14
        for (i in 0 until dustCount) {
            val sx = frac(sin(i * 12.9898f + 4.1f) * 43758.5453f)
            val sy = frac(sin(i * 78.233f + 1.7f) * 12345.6789f)
            val spd = 0.016f + frac(sin(i * 3.7f) * 9182.1f) * 0.030f
            val dspd = if (currentState == OrbState.THINKING) spd * 1.7f else spd
            val yN = if (motion > 0f) frac(sy - elapsed * dspd * motion + i * 0.015f) else sy
            val x = w * (0.20f + sx * 0.60f) + sin(elapsed * 0.6f + i * 1.8f) * 4f * motion
            val y = h * (0.06f + yN * 0.84f)
            val twinkle = 0.3f + 0.45f * (0.5f + 0.5f * sin(elapsed * 1.5f + i * 2.2f)) * (if (motion > 0f) 1f else 0.5f)
            val r = (0.7f + frac(sin(i * 5.3f) * 2741.7f) * 1.4f) * (w / 220f)
            drawCircle(
                color = lightColor.copy(alpha = (twinkle * (0.30f + glowBoost * 0.38f)).coerceIn(0f, 0.7f)),
                radius = r,
                center = Offset(x, y)
            )
        }

        // 4) Torso / body light (dress or jacket).
        drawBodyGendered(male, lightColor, hotColor, glowColor, w, h, cx, bodyCy, motion, glowBoost)

        // 5) Head / face glow.
        val headRx = w * 0.105f
        val headRy = h * 0.12f
        drawOval(
            color = glowColor.copy(alpha = (0.14f + glowBoost * 0.18f).coerceIn(0f, 0.42f)),
            topLeft = Offset(cx - headRx * 1.35f, faceCy - headRy * 1.35f),
            size = Size(headRx * 2.7f, headRy * 2.7f),
            style = Stroke(width = 1.5f)
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    lightColor.copy(alpha = 0.35f),
                    lightColor.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = pt(0.5f, 0.215f),
                radius = headRx * 1.5f
            ),
            topLeft = Offset(cx - headRx, faceCy - headRy),
            size = Size(headRx * 2f, headRy * 2f)
        )

        // 6) Hair.
        drawHair(male, lightColor, hotColor, glowColor, w, h, cx, faceCy, motion, glowBoost)

        // 7) Face features: eyes + mouth.
        val eyeY = faceCy - h * 0.018f
        val eyeXOff = w * 0.038f
        val eyeR = w * 0.014f
        val eyesOpen = if (blinkTimer > 3.32f) 0f else 1f
        for (sx in listOf(-1f, 1f)) {
            val ex = cx + sx * eyeXOff
            drawOval(
                color = glowColor.copy(alpha = (0.25f + 0.25f * glowBoost).coerceIn(0f, 0.6f)),
                topLeft = Offset(ex - eyeR * 1.6f, eyeY - eyeR * eyesOpen * 1.6f),
                size = Size(eyeR * 3.2f, eyeR * 3.2f * eyesOpen),
                style = Stroke(width = 1.4f)
            )
            drawCircle(
                color = hotColor.copy(alpha = 0.9f),
                radius = eyeR * 0.45f * eyesOpen,
                center = Offset(ex + sx * eyeR * 0.15f, eyeY - eyeR * 0.12f * eyesOpen)
            )
        }

        // Mouth: opens with audio while listening/speaking.
        val mouthY = faceCy + h * 0.032f
        val mouthOpen = when (currentState) {
            OrbState.SPEAKING, OrbState.LISTENING -> smoothedAudio * 0.55f + 0.10f
            else -> 0.10f
        } * motion + (if (motion > 0f) 0f else 0f)
        drawLine(
            color = hotColor.copy(alpha = (0.85f + 0.15f * glowBoost).coerceIn(0f, 1f)),
            start = Offset(cx - w * 0.022f * mouthOpen, mouthY),
            end = Offset(cx + w * 0.022f * mouthOpen, mouthY),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = glowColor.copy(alpha = (0.25f + glowBoost * 0.35f).coerceIn(0f, 0.6f)),
            start = Offset(cx - w * 0.022f * mouthOpen, mouthY - h * 0.006f * mouthOpen),
            end = Offset(cx + w * 0.022f * mouthOpen, mouthY - h * 0.006f * mouthOpen),
            strokeWidth = 1.0f,
            cap = StrokeCap.Round
        )

        // 8) Chest core.
        val coreY = h * 0.50f
        val coreR = w * (0.032f + 0.010f * (0.5f + 0.5f * sin(elapsed * (if (currentState == OrbState.SPEAKING) 7f else 2.2f))) + 0.025f * smoothedAudio)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    hotColor.copy(alpha = 0.85f),
                    glowColor.copy(alpha = (0.30f + 0.25f * glowBoost).coerceIn(0f, 0.6f)),
                    Color.Transparent
                ),
                center = Offset(cx, coreY),
                radius = coreR * 2.8f
            ),
            radius = coreR * 2.8f,
            center = Offset(cx, coreY)
        )
        drawCircle(
            color = hotColor.copy(alpha = 0.9f),
            radius = coreR * 0.45f,
            center = Offset(cx, coreY)
        )

        // Audio rays around core while listening/speaking.
        if ((currentState == OrbState.LISTENING || currentState == OrbState.SPEAKING) && motion > 0f) {
            val rayCount = 24
            for (i in 0 until rayCount) {
                val angle = (i.toFloat() / rayCount) * 2f * PI.toFloat() + elapsed * 0.2f
                val wave = 0.35f + 0.65f * abs(sin(i * 1.9f + elapsed * 5f))
                val inner = coreR * 1.25f
                val outer = inner + w * (0.010f + 0.075f * smoothedAudio * wave)
                drawLine(
                    color = lightColor.copy(alpha = (0.20f + 0.45f * smoothedAudio).coerceIn(0f, 0.68f)),
                    start = Offset(cx + cos(angle) * inner, coreY + sin(angle) * inner),
                    end = Offset(cx + cos(angle) * outer, coreY + sin(angle) * outer),
                    strokeWidth = 1.3f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 9) Listening ripple rings from head.
        if (currentState == OrbState.LISTENING || currentState == OrbState.SPEAKING) {
            for (i in 0 until 3) {
                val progress = (elapsed * 0.5f + i / 3f) % 1f
                val r = w * (0.18f + progress * 0.20f)
                val alpha = (1f - progress) * (0.12f + 0.30f * smoothedAudio)
                drawCircle(
                    color = glowColor.copy(alpha = alpha.coerceIn(0f, 0.46f)),
                    radius = r,
                    center = Offset(cx, faceCy),
                    style = Stroke(width = 1.2f)
                )
            }
        }

        // 10) Thinking scan band over face/torso.
        if (currentState == OrbState.THINKING) {
            val bandCy = scanY * h
            val bandH = h * 0.09f
            val top = (bandCy - bandH / 2f).coerceIn(0f, h)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        glowColor.copy(alpha = (0.24f * (0.4f + 0.6f * motion)).coerceIn(0f, 0.3f)),
                        hotColor.copy(alpha = (0.32f * (0.4f + 0.6f * motion)).coerceIn(0f, 0.4f)),
                        glowColor.copy(alpha = (0.24f * (0.4f + 0.6f * motion)).coerceIn(0f, 0.3f)),
                        Color.Transparent
                    ),
                    startY = top,
                    endY = top + bandH
                ),
                topLeft = Offset(w * 0.22f, top),
                size = Size(w * 0.56f, bandH)
            )
        }

        // 11) Transition spark burst.
        if (burst > 0.01f && motion > 0f) {
            for (i in 0 until 18) {
                val angle = (i.toFloat() / 18f) * 2f * PI.toFloat() + i * 0.14f
                val dist = w * (0.05f + (1f - burst) * 0.40f)
                drawCircle(
                    color = hotColor.copy(alpha = (burst * 0.8f).coerceIn(0f, 0.9f)),
                    radius = (1.0f + (i % 3) * 0.6f) * burst * (w / 220f),
                    center = Offset(cx + cos(angle) * dist, faceCy + sin(angle) * dist)
                )
            }
        }
    }
}


/** Gendered body silhouette. */
@Composable
private fun DrawScope.drawBodyGendered(
    male: Boolean,
    lightColor: Color,
    hotColor: Color,
    glowColor: Color,
    w: Float,
    h: Float,
    cx: Float,
    bodyCy: Float,
    motion: Float,
    glowBoost: Float
) {
    val s = w / 220f
    val neckW = if (male) w * 0.045f else w * 0.036f
    val shoulderW = if (male) w * 0.155f else w * 0.115f
    val waistW = if (male) w * 0.125f else w * 0.085f
    val hipW = if (male) w * 0.130f else w * 0.145f

    val path = Path()
    // Start at left shoulder outer.
    path.moveTo(cx - shoulderW, h * 0.30f)
    // Left shoulder slope down to arm joint.
    path.lineTo(cx - shoulderW * 0.9f, h * 0.40f)
    // Left arm down.
    val armBottom = if (male) h * 0.72f else h * 0.66f
    path.lineTo(cx - shoulderW * 0.72f, armBottom)
    path.lineTo(cx - shoulderW * 0.62f, armBottom + h * 0.02f)
    // Left torso side down.
    path.lineTo(cx - waistW * 0.9f, h * 0.62f)
    // Bottom flare (dress for female, jacket hem for male).
    val bottom = h * 0.88f
    val bottomLeft = cx - (if (male) hipW * 0.95f else hipW * 1.05f)
    path.lineTo(bottomLeft, bottom)
    path.lineTo(cx + (if (male) hipW * 0.95f else hipW * 1.05f), bottom)
    path.lineTo(cx + waistW * 0.9f, h * 0.62f)
    path.lineTo(cx + shoulderW * 0.72f, armBottom)
    path.lineTo(cx + shoulderW * 0.62f, armBottom + h * 0.02f)
    path.lineTo(cx + shoulderW * 0.9f, h * 0.40f)
    path.lineTo(cx + shoulderW, h * 0.30f)
    path.lineTo(cx, h * 0.27f) // neck dip
    path.close()

    val wScale = s
    drawPath(
        path = path,
        color = glowColor.copy(alpha = (0.05f + glowBoost * 0.12f).coerceIn(0f, 0.26f)),
        style = Stroke(width = 11f * wScale, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = lightColor.copy(alpha = (0.12f + glowBoost * 0.18f).coerceIn(0f, 0.38f)),
        style = Stroke(width = 4.6f * wScale, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = hotColor.copy(alpha = (0.65f * glowBoost).coerceIn(0f, 0.92f)),
        style = Stroke(width = 1.05f * wScale, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Center seam / jacket front (male) or dress fold (female).
    if (male) {
        drawLine(
            color = hotColor.copy(alpha = 0.45f),
            start = Offset(cx, h * 0.30f),
            end = Offset(cx, bottom * 0.55f),
            strokeWidth = 1.1f * s,
            cap = StrokeCap.Round
        )
    } else {
        drawLine(
            color = hotColor.copy(alpha = 0.35f),
            start = Offset(cx, h * 0.34f),
            end = Offset(cx, h * 0.72f),
            strokeWidth = 1.0f * s,
            cap = StrokeCap.Round
        )
    }
}

/** Hair strands around the head. */
@Composable
private fun DrawScope.drawHair(
    male: Boolean,
    lightColor: Color,
    hotColor: Color,
    glowColor: Color,
    w: Float,
    h: Float,
    cx: Float,
    faceCy: Float,
    motion: Float,
    glowBoost: Float
) {
    val s = w / 220f
    val path = Path()
    val hxOff = w * 0.075f
    val hyTop = faceCy - h * 0.13f
    val hyBottom = faceCy + h * 0.04f

    if (male) {
        // Short swept-back cap.
        path.moveTo(cx - hxOff * 0.6f, hyTop + h * 0.02f)
        path.cubicTo(cx - hxOff * 0.3f, faceCy - h * 0.18f, cx, faceCy - h * 0.20f, cx + hxOff * 0.3f, faceCy - h * 0.18f)
        path.lineTo(cx + hxOff * 0.6f, hyTop + h * 0.02f)
        path.lineTo(cx + hxOff * 0.6f, hyBottom)
        path.lineTo(cx - hxOff * 0.6f, hyBottom)
        path.close()
    } else {
        // Long flowing hair down both sides.
        path.moveTo(cx - hxOff, hyTop + h * 0.02f)
        path.cubicTo(cx - hxOff * 1.15f, faceCy - h * 0.08f, cx - hxOff * 1.25f, faceCy + h * 0.10f, cx - hxOff * 0.95f, faceCy + h * 0.30f)
        path.lineTo(cx - hxOff * 0.75f, faceCy + h * 0.42f)
        path.lineTo(cx - hxOff * 0.55f, faceCy + h * 0.28f)
        path.lineTo(cx - hxOff * 0.45f, hyBottom)
        path.lineTo(cx + hxOff * 0.45f, hyBottom)
        path.lineTo(cx + hxOff * 0.55f, faceCy + h * 0.28f)
        path.lineTo(cx + hxOff * 0.75f, faceCy + h * 0.42f)
        path.lineTo(cx + hxOff * 0.95f, faceCy + h * 0.30f)
        path.cubicTo(cx + hxOff * 1.25f, faceCy + h * 0.10f, cx + hxOff * 1.15f, faceCy - h * 0.08f, cx + hxOff, hyTop + h * 0.02f)
        path.close()
    }

    drawPath(
        path = path,
        color = glowColor.copy(alpha = (0.07f + glowBoost * 0.14f).coerceIn(0f, 0.30f)),
        style = Stroke(width = 9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = lightColor.copy(alpha = (0.14f + glowBoost * 0.16f).coerceIn(0f, 0.36f)),
        style = Stroke(width = 3.8f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = hotColor.copy(alpha = (0.55f * glowBoost).coerceIn(0f, 0.85f)),
        style = Stroke(width = 0.9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun frac(v: Float): Float = v - kotlin.math.floor(v)

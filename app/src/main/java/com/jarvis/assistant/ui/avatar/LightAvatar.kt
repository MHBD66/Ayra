package com.jarvis.assistant.ui.avatar

import android.graphics.BitmapFactory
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.jarvis.assistant.R
import com.jarvis.assistant.ui.orb.OrbState
import com.jarvis.assistant.ui.theme.LocalJarvisPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Stonic-style "made of light" character rendered from soft plasma artwork
 * (female / male variants) with live volumetric overlays: pulsing eye glow,
 * chest core, tick-ring halo, audio waves, ripples, scan band and stray dust.
 */
@Composable
fun LightAvatar(
    mode: AvatarMode,
    state: OrbState,
    audioLevel: Float,
    pulseEnabled: Boolean = true,
    reducedMotion: Boolean = false,
    width: Dp = 260.dp,
    height: Dp = 356.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (mode == AvatarMode.ORB) return

    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val male = mode == AvatarMode.MALE

    val avatarBitmap = remember(mode) {
        val resId = if (male) R.drawable.avatar_male else R.drawable.avatar_female
        BitmapFactory.decodeResource(context.resources, resId).asImageBitmap()
    }

    val currentState by rememberUpdatedState(state)
    val currentAudio by rememberUpdatedState(audioLevel.coerceIn(0f, 1f))
    val currentPulse by rememberUpdatedState(pulseEnabled)
    val currentReduced by rememberUpdatedState(reducedMotion)

    var elapsed by remember { mutableFloatStateOf(0f) }
    var smoothedAudio by remember { mutableFloatStateOf(0f) }
    var glowBoost by remember { mutableFloatStateOf(0f) }
    var breath by remember { mutableFloatStateOf(1f) }
    var floatY by remember { mutableFloatStateOf(0f) }
    var ringPhase by remember { mutableFloatStateOf(0f) }
    var scanY by remember { mutableFloatStateOf(0.05f) }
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
                    burst = 1f
                    lastState = currentState
                }
                if (burst > 0f) burst = (burst - dt * 2.2f).coerceAtLeast(0f)

                val audioDamp = 1f - exp(-14f * dt)
                smoothedAudio += (currentAudio - smoothedAudio) * audioDamp

                val targetGlow = when (currentState) {
                    OrbState.STANDBY -> 0.30f
                    OrbState.LISTENING -> 0.72f
                    OrbState.THINKING -> 0.55f
                    OrbState.SPEAKING -> 1.00f
                }
                glowBoost += (targetGlow - glowBoost) * (1f - exp(-6f * dt))

                val breathTarget = when (currentState) {
                    OrbState.STANDBY -> 1f + sin(elapsed * 1.3f) * 0.012f * motion
                    OrbState.LISTENING -> 1f + smoothedAudio * 0.028f * motion
                    OrbState.THINKING -> 1f + sin(elapsed * 3.4f) * 0.007f * motion
                    OrbState.SPEAKING -> 1f + smoothedAudio * 0.042f * motion
                }
                breath += (breathTarget - breath) * (1f - exp(-8f * dt))
                floatY = sin(elapsed * 0.9f) * 0.006f * motion

                val speed = if (currentReduced) 0.18f else 1f
                ringPhase = (ringPhase + (16f + smoothedAudio * 60f) * speed * dt) % 360f

                val scanSpeed = if (currentState == OrbState.THINKING) 0.65f else 0.18f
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
        val glow = if (palette.isDark) palette.glow else Color(0xFF0AA6B8)
        val hot = Color(0xFFD8FBFF)
        val overlayBlend = if (palette.isDark) BlendMode.Screen else BlendMode.SrcOver
        val headCy = h * 0.30f

        // 1) Ambient halo bloom behind the figure.
        val haloR = maxOf(w, h) * (0.62f + breath * 0.03f + smoothedAudio * 0.06f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    glow.copy(alpha = (0.10f + glowBoost * 0.14f).coerceIn(0f, 0.30f)),
                    glow.copy(alpha = 0.035f),
                    Color.Transparent
                ),
                center = Offset(cx, h * 0.42f),
                radius = haloR
            ),
            radius = haloR,
            center = Offset(cx, h * 0.42f)
        )

        // 2) Rotating dashed tick-ring around the figure (Stonic call HUD).
        val ringR = w * (0.445f + 0.008f * sin(elapsed * 1.2f) * motion)
        val tickCount = 64
        val ringCx = cx
        val ringCy = h * 0.42f
        val ringColor = glow.copy(alpha = (0.13f + glowBoost * 0.22f).coerceIn(0f, 0.42f))
        for (i in 0 until tickCount) {
            val a = ((i.toFloat() / tickCount) * 360f + ringPhase * 0.35f) * (PI.toFloat() / 180f)
            val major = i % 8 == 0
            val inner = ringR * (if (major) 0.93f else 0.965f)
            val outer = ringR * (if (major) 1.045f else 1.005f)
            drawLine(
                color = if (major) ringColor else ringColor.copy(alpha = ringColor.alpha * 0.55f),
                start = Offset(ringCx + cos(a) * inner, ringCy + sin(a) * inner * 1.16f),
                end = Offset(ringCx + cos(a) * outer, ringCy + sin(a) * outer * 1.16f),
                strokeWidth = if (major) 1.6f else 1.0f,
                cap = StrokeCap.Round,
                blendMode = overlayBlend
            )
        }
        drawOval(
            color = glow.copy(alpha = (0.10f + glowBoost * 0.10f).coerceIn(0f, 0.24f)),
            topLeft = Offset(ringCx - ringR, ringCy - ringR * 1.16f),
            size = Size(ringR * 2f, ringR * 2.32f),
            style = Stroke(width = 1f),
            blendMode = overlayBlend
        )

        // 3) Plasma character artwork, breathing and drifting gently.
        val scale = breath.coerceIn(0.94f, 1.08f)
        val bleed = 1.04f * scale
        val dw = (w * bleed).roundToInt()
        val dh = (h * bleed).roundToInt()
        val dx = ((w - dw) / 2f + sin(elapsed * 0.55f) * 1.2f * motion).roundToInt()
        val dy = ((h - dh) / 2f + floatY * h).roundToInt()
        drawImage(
            image = avatarBitmap,
            dstOffset = IntOffset(dx, dy),
            dstSize = IntSize(dw, dh),
            alpha = (0.86f + glowBoost * 0.14f).coerceIn(0f, 1f),
            blendMode = if (palette.isDark) BlendMode.Screen else BlendMode.SrcOver
        )

        // 4) Pulsing eye glow at the figure's bright eye.
        val eyeX = cx + w * (if (male) 0.090f else 0.080f)
        val eyeY = h * 0.268f
        val eyePulse = 0.75f + 0.25f * sin(elapsed * (if (currentState == OrbState.SPEAKING) 6f else 2.0f)) * motion
        val eyeAlpha = ((0.20f + glowBoost * 0.34f + smoothedAudio * 0.22f) * eyePulse).coerceIn(0f, 0.82f)
        val eyeR = w * (0.075f + smoothedAudio * 0.025f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    hot.copy(alpha = eyeAlpha),
                    glow.copy(alpha = eyeAlpha * 0.45f),
                    Color.Transparent
                ),
                center = Offset(eyeX, eyeY),
                radius = eyeR
            ),
            radius = eyeR,
            center = Offset(eyeX, eyeY),
            blendMode = overlayBlend
        )

        // 5) Chest core pulse + audio rays while active.
        val coreY = h * 0.585f
        val coreR = w * (0.040f + 0.008f * (0.5f + 0.5f * sin(elapsed * (if (currentState == OrbState.SPEAKING) 7f else 2.2f))) * motion + 0.012f * smoothedAudio)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    hot.copy(alpha = (0.40f + 0.30f * glowBoost * motion).coerceIn(0f, 0.8f)),
                    glow.copy(alpha = (0.18f + 0.20f * glowBoost * motion).coerceIn(0f, 0.48f)),
                    Color.Transparent
                ),
                center = Offset(cx, coreY),
                radius = coreR * 3f
            ),
            radius = coreR * 3f,
            center = Offset(cx, coreY),
            blendMode = overlayBlend
        )
        if ((currentState == OrbState.LISTENING || currentState == OrbState.SPEAKING) && motion > 0f) {
            val rayCount = 28
            for (i in 0 until rayCount) {
                val angle = (i.toFloat() / rayCount) * 2f * PI.toFloat() + elapsed * 0.25f
                val wave = 0.3f + 0.7f * abs(sin(i * 1.9f + elapsed * 5f))
                val inner = coreR * 1.4f
                val outer = inner + w * (0.012f + 0.085f * smoothedAudio * wave)
                drawLine(
                    color = glow.copy(alpha = (0.15f + 0.42f * smoothedAudio).coerceIn(0f, 0.62f)),
                    start = Offset(cx + cos(angle) * inner, coreY + sin(angle) * inner * 0.72f),
                    end = Offset(cx + cos(angle) * outer, coreY + sin(angle) * outer * 0.72f),
                    strokeWidth = 1.25f,
                    cap = StrokeCap.Round,
                    blendMode = overlayBlend
                )
            }
        }

        // 6) Listening / speaking ripples radiating from the head.
        if ((currentState == OrbState.LISTENING || currentState == OrbState.SPEAKING) && motion > 0f) {
            for (i in 0 until 3) {
                val progress = (elapsed * 0.45f + i / 3f) % 1f
                val r = w * (0.20f + progress * 0.24f)
                val alpha = ((1f - progress) * (0.10f + 0.34f * smoothedAudio)).coerceIn(0f, 0.46f)
                drawCircle(
                    color = glow.copy(alpha = alpha),
                    radius = r,
                    center = Offset(cx, headCy),
                    style = Stroke(width = 1.2f),
                    blendMode = overlayBlend
                )
            }
        }

        // 7) Thinking scan band sweeping down the figure.
        if (currentState == OrbState.THINKING) {
            val bandCy = scanY * h
            val bandH = h * 0.085f
            val top = (bandCy - bandH / 2f).coerceIn(0f, h)
            val a = (0.30f + 0.65f * motion).coerceIn(0f, 0.95f)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        glow.copy(alpha = 0.16f * a),
                        hot.copy(alpha = 0.24f * a),
                        glow.copy(alpha = 0.16f * a),
                        Color.Transparent
                    ),
                    startY = top,
                    endY = top + bandH
                ),
                topLeft = Offset(w * 0.16f, top),
                size = Size(w * 0.68f, bandH),
                blendMode = overlayBlend
            )
        }

        // 8) Rising dust motes.
        val dustCount = if (motion > 0f) 18 else 8
        for (i in 0 until dustCount) {
            val sx = frac(sin(i * 12.9898f + 4.1f) * 43758.5453f)
            val sy = frac(sin(i * 78.233f + 1.7f) * 12345.6789f)
            val spd = 0.020f + frac(sin(i * 3.7f) * 9182.1f) * 0.036f
            val dspd = if (currentState == OrbState.THINKING) spd * 1.7f else spd
            val yN = if (motion > 0f) frac(sy - elapsed * dspd * motion + i * 0.015f) else sy
            val x = w * (0.18f + sx * 0.64f) + sin(elapsed * 0.6f + i * 1.8f) * 3f * motion
            val y = h * (0.06f + yN * 0.84f)
            val twinkle = 0.28f + 0.5f * (0.5f + 0.5f * sin(elapsed * 1.6f + i * 2.2f))
            val r = (0.6f + frac(sin(i * 5.3f) * 2741.7f) * 1.2f) * (w / 220f)
            drawCircle(
                color = hot.copy(alpha = (twinkle * (0.26f + glowBoost * 0.36f)).coerceIn(0f, 0.66f)),
                radius = r,
                center = Offset(x, y),
                blendMode = overlayBlend
            )
        }

        // 9) State-change spark burst around the head.
        if (burst > 0.01f && motion > 0f) {
            for (i in 0 until 20) {
                val angle = (i.toFloat() / 20f) * 2f * PI.toFloat() + i * 0.14f
                val dist = w * (0.05f + (1f - burst) * 0.42f)
                drawCircle(
                    color = hot.copy(alpha = (burst * 0.75f).coerceIn(0f, 0.85f)),
                    radius = (0.8f + (i % 3) * 0.5f) * burst * (w / 220f),
                    center = Offset(cx + cos(angle) * dist, headCy + sin(angle) * dist),
                    blendMode = overlayBlend
                )
            }
        }
    }
}

private fun frac(v: Float): Float = v - floor(v)

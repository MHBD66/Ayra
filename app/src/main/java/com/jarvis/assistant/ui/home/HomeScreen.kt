package com.jarvis.assistant.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.R
import com.jarvis.assistant.data.TranscriptEntry
import com.jarvis.assistant.ui.avatar.AvatarMode
import com.jarvis.assistant.ui.avatar.LightAvatar
import com.jarvis.assistant.ui.orb.JarvisOrb
import com.jarvis.assistant.ui.orb.OrbState
import com.jarvis.assistant.ui.theme.HudBackdrop
import com.jarvis.assistant.ui.theme.JarvisTypography
import com.jarvis.assistant.ui.theme.LocalJarvisPalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * HUD-styled Home screen: layered orb, system status, terminal captions,
 * live telemetry strip, quick-action tray and a hidden debug row.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    orbState: OrbState,
    audioLevel: Float,
    hasApiKey: Boolean,
    transientError: String?,
    captionsEnabled: Boolean,
    transcript: List<TranscriptEntry>,
    reducedMotion: Boolean,
    wakeWordEnabled: Boolean,
    micGranted: Boolean,
    batteryExempt: Boolean,
    avatarMode: AvatarMode,
    onAvatarChange: (String) -> Unit,
    onOrbTap: () -> Unit,
    onOrbLongPress: () -> Unit,
    onCancelTask: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onClearTranscript: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    val onePx = with(LocalDensity.current) { 1.toDp() }

    var debugVisible by remember { mutableStateOf(false) }
    var debugState by remember { mutableStateOf<OrbState?>(null) }
    var debugAudio by remember { mutableFloatStateOf(0.4f) }
    var pulseEnabled by remember { mutableStateOf(true) }
    var quickActionsVisible by remember { mutableStateOf(false) }
    var clockText by remember { mutableStateOf("") }
    var sessionSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = formatter.format(Date())
            delay(30_000L)
        }
    }

    val effectiveState = debugState ?: orbState
    val effectiveAudio = if (debugState != null) debugAudio else audioLevel

    LaunchedEffect(effectiveState) {
        if (effectiveState == OrbState.STANDBY) {
            sessionSeconds = 0
        } else {
            while (true) {
                delay(1_000L)
                sessionSeconds += 1
            }
        }
    }

    val statusText = when {
        !transientError.isNullOrBlank() -> "ERR // ${transientError.trim()}"
        !hasApiKey -> "SYS // API KEY REQUIRED"
        else -> "SYS // ${effectiveState.name}"
    }

    BackHandler(enabled = quickActionsVisible) {
        quickActionsVisible = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HudBackdrop(glowIntensity = if (effectiveState == OrbState.STANDBY) 0.10f else 0.20f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (clockText.isEmpty()) "AYRA // SYS" else "AYRA // $clockText",
                    style = JarvisTypography.hudMono,
                    color = palette.secondary
                )
                Text(
                    text = stringResource(R.string.ui_settings),
                    style = JarvisTypography.statusMono,
                    color = palette.secondary,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenSettings
                        )
                        .padding(4.dp)
                )
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val handleLongPress: () -> Unit = {
                        quickActionsVisible = true
                        onOrbLongPress()
                    }
                    if (avatarMode == AvatarMode.ORB) {
                        JarvisOrb(
                            state = effectiveState,
                            audioLevel = effectiveAudio,
                            pulseEnabled = pulseEnabled,
                            reducedMotion = reducedMotion,
                            onClick = onOrbTap,
                            onLongClick = handleLongPress
                        )
                    } else {
                        LightAvatar(
                            mode = avatarMode,
                            state = effectiveState,
                            audioLevel = effectiveAudio,
                            pulseEnabled = pulseEnabled,
                            reducedMotion = reducedMotion,
                            onClick = onOrbTap,
                            onLongClick = handleLongPress
                        )
                    }

                    Spacer(modifier = Modifier.height(if (avatarMode == AvatarMode.ORB) 24.dp else 8.dp))

                    Text(
                        text = statusText,
                        style = JarvisTypography.statusMono,
                        color = if (!transientError.isNullOrBlank() || !hasApiKey) {
                            palette.primary
                        } else {
                            palette.accent
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                                onLongClick = { debugVisible = !debugVisible }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )

                    if (effectiveState != OrbState.STANDBY && sessionSeconds > 0) {
                        val mins = sessionSeconds / 60
                        val secs = sessionSeconds % 60
                        Text(
                            text = "T+%02d:%02d".format(mins, secs),
                            style = JarvisTypography.hudMono,
                            color = palette.secondary
                        )
                    }

                    if (captionsEnabled && effectiveState != OrbState.STANDBY && transcript.isNotEmpty()) {
                        val visibleEntries = transcript.takeLast(2)
                        Spacer(modifier = Modifier.height(18.dp))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            visibleEntries.forEachIndexed { index, entry ->
                                val isLatest = index == visibleEntries.lastIndex
                                Text(
                                    text = "> ${entry.role.label().lowercase()}: ${entry.text}",
                                    style = JarvisTypography.bodyLight,
                                    color = if (isLatest) palette.primary else palette.secondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 3
                                )
                            }
                        }
                    }
                }
            }

            if (debugVisible) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OrbState.entries.forEach { stateOption ->
                            val selected = effectiveState == stateOption
                            Text(
                                text = stateOption.statusLabel(),
                                style = JarvisTypography.hudMono,
                                color = if (selected) palette.accent else palette.secondary,
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        debugState = if (debugState == stateOption) null else stateOption
                                    }
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Slider(
                            value = debugAudio,
                            onValueChange = { debugAudio = it },
                            colors = SliderDefaults.colors(
                                thumbColor = palette.accent,
                                activeTrackColor = palette.accent,
                                inactiveTrackColor = palette.divider
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (pulseEnabled) "motion:on" else "motion:off",
                            style = JarvisTypography.hudMono,
                            color = palette.primary,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    pulseEnabled = !pulseEnabled
                                }
                                .padding(start = 10.dp)
                        )
                    }
                }
            }

            TelemetryStrip(
                audioLevel = effectiveAudio,
                active = effectiveState != OrbState.STANDBY,
                micGranted = micGranted,
                hasApiKey = hasApiKey,
                batteryExempt = batteryExempt,
                wakeWordEnabled = wakeWordEnabled,
                reducedMotion = reducedMotion,
                onToggleWakeWord = onToggleWakeWord
            )
        }

        if (quickActionsVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background.copy(alpha = 0.78f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { quickActionsVisible = false }
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 28.dp)
                    .background(palette.surface)
                    .border(onePx, palette.divider)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.ui_quick_actions),
                    style = JarvisTypography.hudMono,
                    color = palette.secondary,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AvatarMode.options.forEach { (value, _) ->
                        val selected = avatarMode.value == value
                        val display = when (value) {
                            "female" -> stringResource(R.string.ui_avatar_female)
                            "male" -> stringResource(R.string.ui_avatar_male)
                            else -> stringResource(R.string.ui_avatar_orb)
                        }
                        Text(
                            text = display,
                            style = JarvisTypography.hudMono,
                            color = if (selected) palette.background else palette.accent,
                            modifier = Modifier
                                .weight(1f)
                                .background(if (selected) palette.accent else palette.surface)
                                .border(
                                    width = onePx,
                                    color = if (selected) palette.accent else palette.divider
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        quickActionsVisible = false
                                        onAvatarChange(value)
                                    }
                                )
                                .padding(vertical = 9.dp),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
                QuickAction(stringResource(R.string.ui_cancel_task), palette.accent) {
                    quickActionsVisible = false
                    onCancelTask()
                }
                QuickAction(
                    if (wakeWordEnabled) "wake word: on" else "wake word: off",
                    palette.accent
                ) {
                    quickActionsVisible = false
                    onToggleWakeWord(!wakeWordEnabled)
                }
                QuickAction(stringResource(R.string.ui_clear_captions), palette.accent) {
                    quickActionsVisible = false
                    onClearTranscript()
                }
                QuickAction("settings", palette.primary) {
                    quickActionsVisible = false
                    onOpenSettings()
                }
            }
        }
    }
}

@Composable
private fun QuickAction(
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    Text(
        text = "> $label",
        style = JarvisTypography.statusMono,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 11.dp)
    )
}

@Composable
private fun TelemetryStrip(
    audioLevel: Float,
    active: Boolean,
    micGranted: Boolean,
    hasApiKey: Boolean,
    batteryExempt: Boolean,
    wakeWordEnabled: Boolean,
    reducedMotion: Boolean,
    onToggleWakeWord: (Boolean) -> Unit
) {
    val palette = LocalJarvisPalette.current
    val level = audioLevel.coerceIn(0f, 1f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (wakeWordEnabled) "WAKE:ON" else "WAKE:OFF",
                style = JarvisTypography.hudMono,
                color = if (wakeWordEnabled) palette.accent else palette.secondary,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onToggleWakeWord(!wakeWordEnabled) }
                )
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(14.dp)
            ) {
                for (i in 0 until 5) {
                    val threshold = (i + 1) / 5f
                    val lit = micGranted && active && level >= threshold * 0.8f
                    Box(
                        modifier = Modifier
                            .size(width = 3.dp, height = (4 + i * 2).dp)
                            .background(if (lit) palette.accent else palette.divider)
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TelemetryChip("API", hasApiKey)
            TelemetryChip("BAT", batteryExempt)
            if (reducedMotion) {
                Text(
                    text = "LOW-MOTION",
                    style = JarvisTypography.hudMono,
                    color = palette.secondary
                )
            }
        }
    }
}

@Composable
private fun TelemetryChip(label: String, ok: Boolean) {
    val palette = LocalJarvisPalette.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .background(if (ok) palette.accent else palette.secondary)
        )
        Text(
            text = if (ok) "$label:OK" else "$label:--",
            style = JarvisTypography.hudMono,
            color = if (ok) palette.primary else palette.secondary
        )
    }
}

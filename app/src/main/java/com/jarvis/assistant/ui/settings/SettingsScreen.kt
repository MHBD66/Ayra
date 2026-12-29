package com.jarvis.assistant.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jarvis.assistant.R
import com.jarvis.assistant.data.JarvisConstants
import com.jarvis.assistant.service.JarvisAccessibilityService
import com.jarvis.assistant.ui.avatar.AvatarMode
import com.jarvis.assistant.ui.theme.JarvisTypography
import com.jarvis.assistant.ui.theme.LocalJarvisPalette

/**
 * Sectioned HUD settings with live permission/health status cards.
 */
@Composable
fun SettingsScreen(
    maskedApiKey: String,
    userName: String,
    language: String,
    selectedVoice: String,
    wakeWordEnabled: Boolean,
    themeMode: String,
    reducedMotion: Boolean,
    captionsEnabled: Boolean,
    avatarMode: AvatarMode,
    onAvatarChange: (String) -> Unit,
    disabledToolCount: Int,
    transcriptCount: Int,
    micGranted: Boolean,
    notificationsGranted: Boolean,
    batteryExempt: Boolean,
    onBack: () -> Unit,
    onOpenApiKey: () -> Unit,
    onOpenIdentity: () -> Unit,
    onOpenVoicePicker: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onThemeModeChange: (String) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onToggleCaptions: (Boolean) -> Unit,
    onRequestRuntimePermissions: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenPhoneControlExplainer: () -> Unit,
    onOpenToolPermissions: () -> Unit,
    onOpenTranscript: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val onePx = with(LocalDensity.current) { 1.toDp() }
    val onLabel = stringResource(R.string.ui_on)
    val offLabel = stringResource(R.string.ui_off)
    val allOnLabel = stringResource(R.string.ui_all_on)

    var accessibilityOn by remember {
        mutableStateOf(JarvisAccessibilityService.isEnabled(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                accessibilityOn = JarvisAccessibilityService.isEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        SettingsTopBar(
            title = stringResource(R.string.ui_settings_title),
            backLabel = stringResource(R.string.ui_done),
            onBack = onBack
        )
        HairlineDivider()

        SettingsSection(stringResource(R.string.ui_section_voice))
        SettingsActionRow(
            label = stringResource(R.string.ui_name),
            value = userName.trim().ifBlank { stringResource(R.string.ui_not_set) },
            subtitle = stringResource(R.string.ui_name_subtitle),
            onClick = onOpenIdentity
        )
        SettingsActionRow(
            label = stringResource(R.string.ui_language),
            value = language,
            subtitle = stringResource(R.string.ui_language_subtitle),
            onClick = onOpenIdentity
        )
        SettingsActionRow(
            label = stringResource(R.string.ui_voice),
            value = selectedVoice.lowercase(),
            subtitle = stringResource(R.string.ui_voice_subtitle),
            onClick = onOpenVoicePicker
        )
        AvatarSelectorRow(
            selected = avatarMode.value,
            onSelect = onAvatarChange
        )
        SettingsToggleRow(
            label = stringResource(R.string.ui_captions),
            subtitle = stringResource(R.string.ui_captions_subtitle),
            checked = captionsEnabled,
            onCheckedChange = onToggleCaptions
        )

        SettingsSection(stringResource(R.string.ui_section_phone))
        SettingsToggleRow(
            label = stringResource(R.string.ui_wake_word),
            subtitle = stringResource(R.string.ui_wake_word_subtitle),
            checked = wakeWordEnabled,
            onCheckedChange = onToggleWakeWord
        )
        SettingsActionRow(
            label = stringResource(R.string.ui_accessibility),
            value = if (accessibilityOn) onLabel else offLabel,
            subtitle = stringResource(R.string.ui_accessibility_subtitle),
            onClick = onOpenPhoneControlExplainer
        )
        SettingsActionRow(
            label = stringResource(R.string.ui_tool_permissions),
            value = if (disabledToolCount == 0) allOnLabel else "$disabledToolCount off",
            subtitle = stringResource(R.string.ui_tool_permissions_subtitle),
            onClick = onOpenToolPermissions
        )

        SettingsSection(stringResource(R.string.ui_section_display))
        ThemeSelectorRow(themeMode = themeMode, onThemeModeChange = onThemeModeChange)
        SettingsToggleRow(
            label = stringResource(R.string.ui_reduced_motion),
            subtitle = stringResource(R.string.ui_reduced_motion_subtitle),
            checked = reducedMotion,
            onCheckedChange = onToggleReducedMotion
        )

        SettingsSection(stringResource(R.string.ui_section_system))
        SettingsActionRow(
            label = stringResource(R.string.ui_api_key),
            value = maskedApiKey,
            subtitle = stringResource(R.string.ui_api_key_subtitle),
            onClick = onOpenApiKey
        )
        SettingsActionRow(
            label = stringResource(R.string.ui_transcript),
            value = "$transcriptCount",
            subtitle = stringResource(R.string.ui_transcript_subtitle),
            onClick = onOpenTranscript
        )

        Spacer(modifier = Modifier.height(16.dp))
        StatusCard(
            micGranted = micGranted,
            notificationsGranted = notificationsGranted,
            batteryExempt = batteryExempt,
            accessibilityOn = accessibilityOn,
            onePx = onePx,
            onFixPermissions = onRequestRuntimePermissions,
            onFixBattery = onOpenBatterySettings,
            onFixAccessibility = onOpenPhoneControlExplainer
        )
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun SettingsSection(title: String) {
    val palette = LocalJarvisPalette.current
    Spacer(modifier = Modifier.height(20.dp))
    Text(
        text = title,
        style = JarvisTypography.hudMono,
        color = palette.accent,
        modifier = Modifier.padding(bottom = 4.dp)
    )
    HairlineDivider()
}

@Composable
private fun SettingsActionRow(
    label: String,
    value: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = JarvisTypography.bodyLight,
                color = palette.primary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = JarvisTypography.hudMono,
                    color = palette.secondary,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
        }
        Text(
            text = value,
            style = JarvisTypography.statusMono,
            color = palette.secondary,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
    HairlineDivider()
}

@Composable
private fun SettingsToggleRow(
    label: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalJarvisPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = JarvisTypography.bodyLight,
                color = palette.primary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = JarvisTypography.hudMono,
                    color = palette.secondary,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
        }
        MonochromeSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
    HairlineDivider()
}

@Composable
private fun AvatarSelectorRow(
    selected: String,
    onSelect: (String) -> Unit
) {
    val palette = LocalJarvisPalette.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
        Text(
            text = stringResource(R.string.ui_avatar),
            style = JarvisTypography.bodyLight,
            color = palette.primary
        )
        Text(
            text = stringResource(R.string.ui_avatar_subtitle),
            style = JarvisTypography.hudMono,
            color = palette.secondary,
            modifier = Modifier.padding(top = 3.dp, bottom = 12.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            AvatarMode.options.forEach { (value, _) ->
                val isSelected = value == selected
                val display = when (value) {
                    "female" -> stringResource(R.string.ui_avatar_female)
                    "male" -> stringResource(R.string.ui_avatar_male)
                    else -> stringResource(R.string.ui_avatar_orb)
                }
                Text(
                    text = display,
                    style = JarvisTypography.hudMono,
                    color = if (isSelected) palette.background else palette.accent,
                    modifier = Modifier
                        .weight(1f)
                        .background(if (isSelected) palette.accent else palette.surface)
                        .border(
                            width = with(LocalDensity.current) { 1.toDp() },
                            color = if (isSelected) palette.accent else palette.divider
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(value) }
                        )
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
    HairlineDivider()
}

@Composable
private fun ThemeSelectorRow(
    themeMode: String,
    onThemeModeChange: (String) -> Unit
) {
    val palette = LocalJarvisPalette.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
        Text(
            text = stringResource(R.string.ui_theme),
            style = JarvisTypography.bodyLight,
            color = palette.primary
        )
        Text(
            text = stringResource(R.string.ui_theme_subtitle),
            style = JarvisTypography.hudMono,
            color = palette.secondary,
            modifier = Modifier.padding(top = 3.dp, bottom = 12.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            JarvisConstants.THEME_OPTIONS.forEach { (value, label) ->
                val selected = value == themeMode
                Text(
                    text = label.uppercase(),
                    style = JarvisTypography.hudMono,
                    color = if (selected) palette.background else palette.accent,
                    modifier = Modifier
                        .weight(1f)
                        .background(if (selected) palette.accent else palette.surface)
                        .border(
                            width = with(LocalDensity.current) { 1.toDp() },
                            color = if (selected) palette.accent else palette.divider
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onThemeModeChange(value) }
                        )
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
    HairlineDivider()
}

@Composable
private fun StatusCard(
    micGranted: Boolean,
    notificationsGranted: Boolean,
    batteryExempt: Boolean,
    accessibilityOn: Boolean,
    onePx: Dp,
    onFixPermissions: () -> Unit,
    onFixBattery: () -> Unit,
    onFixAccessibility: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    val readyLabel = stringResource(R.string.ui_ready)
    val fixLabel = stringResource(R.string.ui_fix)
    val items = listOf(
        StatusItem("MIC", micGranted, onFixPermissions),
        StatusItem("NOTIF", notificationsGranted, onFixPermissions),
        StatusItem("BATTERY", batteryExempt, onFixBattery),
        StatusItem("ACCESS", accessibilityOn, onFixAccessibility)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .border(onePx, palette.divider)
            .padding(14.dp)
    ) {
        Text(
            text = stringResource(R.string.ui_system_status),
            style = JarvisTypography.hudMono,
            color = palette.accent,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .size(6.dp)
                            .background(if (item.ok) palette.accent else palette.secondary)
                    )
                    Text(
                        text = item.label,
                        style = JarvisTypography.hudMono,
                        color = palette.primary
                    )
                }
                Text(
                    text = if (item.ok) readyLabel else fixLabel,
                    style = JarvisTypography.hudMono,
                    color = if (item.ok) palette.secondary else palette.accent,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { if (!item.ok) item.onFix() }
                    )
                )
            }
        }
    }
}

private data class StatusItem(
    val label: String,
    val ok: Boolean,
    val onFix: () -> Unit
)

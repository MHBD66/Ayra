package com.jarvis.assistant

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jarvis.assistant.service.JarvisController
import com.jarvis.assistant.ui.avatar.AvatarMode
import com.jarvis.assistant.ui.home.HomeScreen
import com.jarvis.assistant.ui.settings.AccessibilityExplainerView
import com.jarvis.assistant.ui.settings.ApiKeyEntryView
import com.jarvis.assistant.ui.settings.IdentitySettingsView
import com.jarvis.assistant.ui.settings.SettingsScreen
import com.jarvis.assistant.ui.settings.ToolPermissionsView
import com.jarvis.assistant.ui.settings.TranscriptView
import com.jarvis.assistant.ui.settings.VoicePickerScreen
import com.jarvis.assistant.ui.theme.JarvisTheme
import com.jarvis.assistant.ui.theme.JarvisTypography
import com.jarvis.assistant.ui.theme.LocalJarvisPalette

class MainActivity : ComponentActivity() {

    private enum class Route {
        HOME,
        SETTINGS,
        API_KEY,
        IDENTITY,
        VOICE_PICKER,
        ACCESSIBILITY_EXPLAINER,
        TOOL_PERMISSIONS,
        TRANSCRIPT
    }

    private lateinit var controller: JarvisController
    private var showBatteryPrompt by mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        controller.syncWakeWordServiceState()
        maybeShowBatteryPrompt()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        controller = JarvisController.getInstance(applicationContext)
        requestStartupPermissions()

        setContent {
            val themeMode by controller.prefs.themeModeFlow.collectAsState()
            val reducedMotion by controller.prefs.reducedMotionFlow.collectAsState()
            val avatarValue by controller.prefs.avatarFlow.collectAsState()
            val avatarMode = AvatarMode.from(avatarValue)
            val orbState by controller.orbState.collectAsState()
            val audioLevel by controller.audioLevel.collectAsState()
            val hasApiKey by controller.prefs.hasApiKeyFlow.collectAsState()
            val maskedKey by controller.prefs.maskedApiKeyFlow.collectAsState()
            val selectedVoice by controller.prefs.voiceFlow.collectAsState()
            val wakeWordEnabled by controller.prefs.wakeWordEnabledFlow.collectAsState()
            val userName by controller.prefs.userNameFlow.collectAsState()
            val language by controller.prefs.languageFlow.collectAsState()
            val captionsEnabled by controller.prefs.captionsEnabledFlow.collectAsState()
            val screenControl by controller.prefs.screenControlEnabledFlow.collectAsState()
            val typeText by controller.prefs.typeTextEnabledFlow.collectAsState()
            val openApp by controller.prefs.openAppEnabledFlow.collectAsState()
            val openUrl by controller.prefs.openUrlEnabledFlow.collectAsState()
            val callContact by controller.prefs.callContactEnabledFlow.collectAsState()
            val transcript by controller.transcript.collectAsState()
            val transientError by controller.transientError.collectAsState()

            val context = LocalContext.current
            val view = LocalView.current
            val lifecycleOwner = LocalLifecycleOwner.current
            val powerManager = remember {
                context.getSystemService(Context.POWER_SERVICE) as PowerManager
            }
            var micGranted by remember {
                mutableStateOf(
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                )
            }
            var notificationsGranted by remember {
                mutableStateOf(
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                        PackageManager.PERMISSION_GRANTED
                )
            }
            var batteryExempt by remember {
                mutableStateOf(powerManager.isIgnoringBatteryOptimizations(context.packageName))
            }

            DisposableEffect(lifecycleOwner, context) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        micGranted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ContextCompat.checkSelfPermission(
                                context, Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                        batteryExempt = powerManager.isIgnoringBatteryOptimizations(context.packageName)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val disabledToolCount = listOf(
                screenControl, typeText, openApp, openUrl, callContact
            ).count { !it }

            var route by remember { mutableStateOf(Route.HOME) }

            BackHandler(enabled = route != Route.HOME) {
                route = when (route) {
                    Route.API_KEY,
                    Route.IDENTITY,
                    Route.VOICE_PICKER,
                    Route.ACCESSIBILITY_EXPLAINER,
                    Route.TOOL_PERMISSIONS,
                    Route.TRANSCRIPT -> Route.SETTINGS
                    Route.SETTINGS -> Route.HOME
                    Route.HOME -> Route.HOME
                }
            }

            JarvisTheme(themeMode = themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = route,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(220)) +
                                scaleIn(initialScale = 0.96f, animationSpec = tween(220))) togetherWith
                                (fadeOut(animationSpec = tween(160)) +
                                    scaleOut(targetScale = 1.03f, animationSpec = tween(160)))
                        },
                        label = "jarvis_nav"
                    ) { currentRoute ->
                        when (currentRoute) {
                            Route.HOME -> HomeScreen(
                                orbState = orbState,
                                audioLevel = audioLevel,
                                hasApiKey = hasApiKey,
                                transientError = transientError,
                                captionsEnabled = captionsEnabled,
                                transcript = transcript,
                                reducedMotion = reducedMotion,
                                wakeWordEnabled = wakeWordEnabled,
                                micGranted = micGranted,
                                batteryExempt = batteryExempt,
                                avatarMode = avatarMode,
                                onAvatarChange = { value ->
                                    controller.setAvatar(value)
                                },
                                onOrbTap = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    controller.toggleManualSession()
                                },
                                onOrbLongPress = {
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                },
                                onCancelTask = { controller.cancelActiveTask() },
                                onToggleWakeWord = { enabled ->
                                    controller.prefs.setWakeWordEnabled(enabled)
                                    controller.syncWakeWordServiceState()
                                },
                                onClearTranscript = { controller.clearTranscript() },
                                onOpenSettings = { route = Route.SETTINGS }
                            )

                            Route.SETTINGS -> SettingsScreen(
                                maskedApiKey = maskedKey,
                                userName = userName,
                                language = language,
                                selectedVoice = selectedVoice,
                                wakeWordEnabled = wakeWordEnabled,
                                themeMode = themeMode,
                                reducedMotion = reducedMotion,
                                captionsEnabled = captionsEnabled,
                                avatarMode = avatarMode,
                                onAvatarChange = { value ->
                                    controller.setAvatar(value)
                                },
                                disabledToolCount = disabledToolCount,
                                transcriptCount = transcript.size,
                                micGranted = micGranted,
                                notificationsGranted = notificationsGranted,
                                batteryExempt = batteryExempt,
                                onBack = { route = Route.HOME },
                                onOpenApiKey = { route = Route.API_KEY },
                                onOpenIdentity = { route = Route.IDENTITY },
                                onOpenVoicePicker = { route = Route.VOICE_PICKER },
                                onToggleWakeWord = { enabled ->
                                    controller.prefs.setWakeWordEnabled(enabled)
                                    controller.syncWakeWordServiceState()
                                },
                                onThemeModeChange = { mode ->
                                    controller.prefs.setThemeMode(mode)
                                },
                                onToggleReducedMotion = { enabled ->
                                    controller.prefs.setReducedMotion(enabled)
                                },
                                onToggleCaptions = { enabled ->
                                    controller.prefs.setCaptionsEnabled(enabled)
                                },
                                onRequestRuntimePermissions = { requestStartupPermissions() },
                                onOpenBatterySettings = { openBatteryExemptionSettings() },
                                onOpenPhoneControlExplainer = {
                                    route = Route.ACCESSIBILITY_EXPLAINER
                                },
                                onOpenToolPermissions = { route = Route.TOOL_PERMISSIONS },
                                onOpenTranscript = { route = Route.TRANSCRIPT }
                            )

                            Route.API_KEY -> ApiKeyEntryView(
                                initialKey = controller.prefs.getApiKey().orEmpty(),
                                onSave = { key ->
                                    controller.prefs.setApiKey(key)
                                    route = Route.SETTINGS
                                },
                                onClear = {
                                    controller.prefs.clearApiKey()
                                },
                                onCancel = { route = Route.SETTINGS }
                            )

                            Route.IDENTITY -> IdentitySettingsView(
                                userName = userName,
                                language = language,
                                onNameChange = { controller.prefs.setUserName(it) },
                                onLanguageChange = { controller.prefs.setLanguage(it) },
                                onBack = { route = Route.SETTINGS }
                            )

                            Route.VOICE_PICKER -> VoicePickerScreen(
                                prefs = controller.prefs,
                                selectedVoice = selectedVoice,
                                onSelectVoice = { voice -> controller.prefs.setVoice(voice) },
                                onBack = { route = Route.SETTINGS }
                            )

                            Route.ACCESSIBILITY_EXPLAINER -> AccessibilityExplainerView(
                                onBack = { route = Route.SETTINGS }
                            )

                            Route.TOOL_PERMISSIONS -> ToolPermissionsView(
                                screenControl = screenControl,
                                typeText = typeText,
                                openApp = openApp,
                                openUrl = openUrl,
                                callContact = callContact,
                                auditEntries = controller.getAuditSnapshot(),
                                onScreenControlChange = { controller.prefs.setScreenControlEnabled(it) },
                                onTypeTextChange = { controller.prefs.setTypeTextEnabled(it) },
                                onOpenAppChange = { controller.prefs.setOpenAppEnabled(it) },
                                onOpenUrlChange = { controller.prefs.setOpenUrlEnabled(it) },
                                onCallContactChange = { controller.prefs.setCallContactEnabled(it) },
                                onBack = { route = Route.SETTINGS }
                            )

                            Route.TRANSCRIPT -> TranscriptView(
                                transcript = transcript,
                                onClear = { controller.clearTranscript() },
                                onBack = { route = Route.SETTINGS }
                            )
                        }
                    }

                    if (showBatteryPrompt) {
                        BatteryExemptionOverlay(
                            onAllow = {
                                controller.prefs.markBatteryPromptShown()
                                showBatteryPrompt = false
                                openBatteryExemptionSettings()
                            },
                            onDismiss = {
                                controller.prefs.markBatteryPromptShown()
                                showBatteryPrompt = false
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        controller.syncWakeWordServiceState()
    }

    private fun requestStartupPermissions() {
        val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            controller.syncWakeWordServiceState()
            maybeShowBatteryPrompt()
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun maybeShowBatteryPrompt() {
        if (!controller.prefs.isWakeWordEnabled() || controller.prefs.hasShownBatteryPrompt()) {
            return
        }
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            showBatteryPrompt = true
        } else {
            controller.prefs.markBatteryPromptShown()
        }
    }

    @SuppressLint("BatteryLife")
    private fun openBatteryExemptionSettings() {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        runCatching { startActivity(intent) }.onFailure {
            runCatching { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        }
    }
}

@Composable
private fun BatteryExemptionOverlay(
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    val onePx = with(LocalDensity.current) { 1.toDp() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background.copy(alpha = 0.88f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.background)
                .border(onePx, palette.divider)
                .padding(22.dp)
        ) {
            Text(
                text = "background wake word",
                style = JarvisTypography.statusMono,
                color = palette.primary
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Allow unrestricted battery use so Jarvis can keep listening for \"hey jarvis\" when the screen is off.",
                style = JarvisTypography.bodyLight,
                color = palette.secondary
            )
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "later",
                    style = JarvisTypography.statusMono,
                    color = palette.secondary,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
                Text(
                    text = "allow",
                    style = JarvisTypography.statusMono,
                    color = palette.primary,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onAllow
                        )
                        .padding(start = 12.dp, top = 6.dp, bottom = 6.dp)
                )
            }
        }
    }
}

package com.jarvis.assistant.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages user settings and stores the Gemini API key exclusively in EncryptedSharedPreferences.
 */
class JarvisPreferences(context: Context) {

    private val appContext = context.applicationContext

    private val securePrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            SECURE_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)

    private val _maskedApiKeyFlow = MutableStateFlow(computeMaskedKey())
    val maskedApiKeyFlow: StateFlow<String> = _maskedApiKeyFlow.asStateFlow()

    private val _hasApiKeyFlow = MutableStateFlow(!getApiKey().isNullOrBlank())
    val hasApiKeyFlow: StateFlow<Boolean> = _hasApiKeyFlow.asStateFlow()

    private val _voiceFlow = MutableStateFlow(getVoice())
    val voiceFlow: StateFlow<String> = _voiceFlow.asStateFlow()

    private val _wakeWordEnabledFlow = MutableStateFlow(isWakeWordEnabled())
    val wakeWordEnabledFlow: StateFlow<Boolean> = _wakeWordEnabledFlow.asStateFlow()

    private val _isDarkThemeFlow = MutableStateFlow(isDarkTheme())
    val isDarkThemeFlow: StateFlow<Boolean> = _isDarkThemeFlow.asStateFlow()

    private val _themeModeFlow = MutableStateFlow(getThemeMode())
    val themeModeFlow: StateFlow<String> = _themeModeFlow.asStateFlow()

    private val _reducedMotionFlow = MutableStateFlow(isReducedMotion())
    val reducedMotionFlow: StateFlow<Boolean> = _reducedMotionFlow.asStateFlow()

    private val _avatarFlow = MutableStateFlow(getAvatar())
    val avatarFlow: StateFlow<String> = _avatarFlow.asStateFlow()

    private val _userNameFlow = MutableStateFlow(getUserName())
    val userNameFlow: StateFlow<String> = _userNameFlow.asStateFlow()

    private val _languageFlow = MutableStateFlow(getLanguage())
    val languageFlow: StateFlow<String> = _languageFlow.asStateFlow()

    private val _captionsEnabledFlow = MutableStateFlow(isCaptionsEnabled())
    val captionsEnabledFlow: StateFlow<Boolean> = _captionsEnabledFlow.asStateFlow()

    private val _screenControlEnabledFlow = MutableStateFlow(isScreenControlEnabled())
    val screenControlEnabledFlow: StateFlow<Boolean> = _screenControlEnabledFlow.asStateFlow()

    private val _typeTextEnabledFlow = MutableStateFlow(isTypeTextEnabled())
    val typeTextEnabledFlow: StateFlow<Boolean> = _typeTextEnabledFlow.asStateFlow()

    private val _openAppEnabledFlow = MutableStateFlow(isOpenAppEnabled())
    val openAppEnabledFlow: StateFlow<Boolean> = _openAppEnabledFlow.asStateFlow()

    private val _openUrlEnabledFlow = MutableStateFlow(isOpenUrlEnabled())
    val openUrlEnabledFlow: StateFlow<Boolean> = _openUrlEnabledFlow.asStateFlow()

    private val _callContactEnabledFlow = MutableStateFlow(isCallContactEnabled())
    val callContactEnabledFlow: StateFlow<Boolean> = _callContactEnabledFlow.asStateFlow()

    fun getApiKey(): String? = securePrefs.getString(KEY_API_KEY, null)?.trim()?.ifBlank { null }

    fun setApiKey(rawKey: String) {
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) {
            clearApiKey()
            return
        }
        securePrefs.edit().putString(KEY_API_KEY, cleaned).apply()
        refreshKeyFlows()
    }

    fun clearApiKey() {
        securePrefs.edit().remove(KEY_API_KEY).apply()
        refreshKeyFlows()
    }

    fun getVoice(): String {
        val saved = prefs.getString(KEY_VOICE, JarvisConstants.DEFAULT_VOICE)
        return if (saved != null && saved in JarvisConstants.ALL_VOICES) {
            saved
        } else {
            JarvisConstants.DEFAULT_VOICE
        }
    }

    fun setVoice(voiceName: String) {
        if (voiceName !in JarvisConstants.ALL_VOICES) return
        prefs.edit().putString(KEY_VOICE, voiceName).apply()
        _voiceFlow.value = voiceName
    }

    fun getAvatar(): String {
        val saved = prefs.getString(KEY_AVATAR, null)?.trim().orEmpty()
        return if (saved in JarvisConstants.AVATAR_VALUES) saved else JarvisConstants.DEFAULT_AVATAR
    }

    /** Switches the character and pairs it with a matching-gender voice when needed. */
    fun setAvatar(avatar: String) {
        if (avatar !in JarvisConstants.AVATAR_VALUES) return
        prefs.edit().putString(KEY_AVATAR, avatar).apply()
        _avatarFlow.value = avatar
        val voice = getVoice()
        when (avatar) {
            "female" -> if (voice in JarvisConstants.MALE_VOICES) setVoice("Kore")
            "male" -> if (voice in JarvisConstants.FEMALE_VOICES) setVoice("Charon")
        }
    }

    fun isWakeWordEnabled(): Boolean = prefs.getBoolean(KEY_WAKE_WORD, true)

    fun setWakeWordEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WAKE_WORD, enabled).apply()
        _wakeWordEnabledFlow.value = enabled
    }

    fun isDarkTheme(): Boolean = getThemeMode() != "white"

    fun getThemeMode(): String {
        val saved = prefs.getString(KEY_THEME_MODE, null)?.trim().orEmpty()
        if (saved in JarvisConstants.THEME_VALUES) return saved
        return if (prefs.getBoolean(KEY_DARK_THEME, true)) "black" else "white"
    }

    fun setThemeMode(mode: String) {
        if (mode !in JarvisConstants.THEME_VALUES) return
        prefs.edit().putString(KEY_THEME_MODE, mode).apply()
        _themeModeFlow.value = mode
        _isDarkThemeFlow.value = mode != "white"
    }

    @Deprecated("Use setThemeMode instead", ReplaceWith("setThemeMode(if (isDark) \"black\" else \"white\")"))
    fun setDarkTheme(isDark: Boolean) = setThemeMode(if (isDark) "black" else "white")

    fun isReducedMotion(): Boolean = prefs.getBoolean(KEY_REDUCED_MOTION, false)

    fun setReducedMotion(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REDUCED_MOTION, enabled).apply()
        _reducedMotionFlow.value = enabled
    }

    fun getUserName(): String = prefs.getString(KEY_USER_NAME, "")?.trim().orEmpty()

    fun setUserName(rawName: String) {
        // Keep raw input so spaces can be typed; getUserName trims for the prompt.
        prefs.edit().putString(KEY_USER_NAME, rawName).apply()
        _userNameFlow.value = rawName
    }

    fun getLanguage(): String {
        val saved = prefs.getString(KEY_LANGUAGE, "auto")?.trim().orEmpty().ifBlank { "auto" }
        return if (saved in JarvisConstants.LANGUAGE_VALUES) saved else "auto"
    }

    fun setLanguage(language: String) {
        if (language !in JarvisConstants.LANGUAGE_VALUES) return
        prefs.edit().putString(KEY_LANGUAGE, language).apply()
        _languageFlow.value = language
    }

    fun isCaptionsEnabled(): Boolean = prefs.getBoolean(KEY_CAPTIONS, true)

    fun setCaptionsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CAPTIONS, enabled).apply()
        _captionsEnabledFlow.value = enabled
    }

    fun isScreenControlEnabled(): Boolean = prefs.getBoolean(KEY_SCREEN_CONTROL, true)

    fun setScreenControlEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SCREEN_CONTROL, enabled).apply()
        _screenControlEnabledFlow.value = enabled
    }

    fun isTypeTextEnabled(): Boolean = prefs.getBoolean(KEY_TYPE_TEXT, true)

    fun setTypeTextEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TYPE_TEXT, enabled).apply()
        _typeTextEnabledFlow.value = enabled
    }

    fun isOpenAppEnabled(): Boolean = prefs.getBoolean(KEY_OPEN_APP, true)

    fun setOpenAppEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_OPEN_APP, enabled).apply()
        _openAppEnabledFlow.value = enabled
    }

    fun isOpenUrlEnabled(): Boolean = prefs.getBoolean(KEY_OPEN_URL, true)

    fun setOpenUrlEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_OPEN_URL, enabled).apply()
        _openUrlEnabledFlow.value = enabled
    }

    fun isCallContactEnabled(): Boolean = prefs.getBoolean(KEY_CALL_CONTACT, true)

    fun setCallContactEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CALL_CONTACT, enabled).apply()
        _callContactEnabledFlow.value = enabled
    }

    fun hasShownBatteryPrompt(): Boolean = prefs.getBoolean(KEY_BATTERY_PROMPT_SHOWN, false)

    fun markBatteryPromptShown() {
        prefs.edit().putBoolean(KEY_BATTERY_PROMPT_SHOWN, true).apply()
    }

    private fun refreshKeyFlows() {
        _maskedApiKeyFlow.value = computeMaskedKey()
        _hasApiKeyFlow.value = !getApiKey().isNullOrBlank()
    }

    private fun computeMaskedKey(): String {
        val key = getApiKey() ?: return "not set"
        return if (key.length <= 4) {
            "........"
        } else {
            "........" + key.takeLast(4)
        }
    }

    companion object {
        private const val SECURE_PREFS_NAME = "jarvis_secure_prefs"
        private const val SETTINGS_PREFS_NAME = "jarvis_settings"
        private const val KEY_API_KEY = "gemini_api_key"
        private const val KEY_VOICE = "selected_voice"
        private const val KEY_WAKE_WORD = "wake_word_enabled"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_REDUCED_MOTION = "reduced_motion"
        private const val KEY_AVATAR = "avatar_mode"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_CAPTIONS = "captions_enabled"
        private const val KEY_SCREEN_CONTROL = "screen_control_enabled"
        private const val KEY_TYPE_TEXT = "type_text_enabled"
        private const val KEY_OPEN_APP = "open_app_enabled"
        private const val KEY_OPEN_URL = "open_url_enabled"
        private const val KEY_CALL_CONTACT = "call_contact_enabled"
        private const val KEY_BATTERY_PROMPT_SHOWN = "battery_prompt_shown"
    }
}

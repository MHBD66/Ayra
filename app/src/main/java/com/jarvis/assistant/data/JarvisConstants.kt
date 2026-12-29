package com.jarvis.assistant.data

/**
 * Core app-wide constants for wake phrases, Gemini Live model/endpoint, and voices.
 */
object JarvisConstants {
    val WAKE_PHRASES: List<String> = listOf("hey jarvis", "ok jarvis", "jarvis")

    const val GEMINI_MODEL = "models/gemini-3.1-flash-live-preview"
    const val GEMINI_WS_ENDPOINT =
        "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"

    val LANGUAGE_OPTIONS: List<Pair<String, String>> = listOf(
        "auto" to "auto",
        "english" to "english",
        "bengali" to "বাংলা"
    )
    val LANGUAGE_VALUES: Set<String> = LANGUAGE_OPTIONS.map { it.first }.toSet()

    val THEME_OPTIONS: List<Pair<String, String>> = listOf(
        "black" to "black",
        "white" to "white",
        "hud" to "hud cyan"
    )
    val THEME_VALUES: Set<String> = THEME_OPTIONS.map { it.first }.toSet()

    val AVATAR_OPTIONS: List<Pair<String, String>> = listOf(
        "female" to "female",
        "male" to "male",
        "orb" to "orb"
    )
    val AVATAR_VALUES: Set<String> = AVATAR_OPTIONS.map { it.first }.toSet()
    const val DEFAULT_AVATAR = "female"

    const val DEFAULT_VOICE = "Kore"
    val FEMALE_VOICES: Set<String> = setOf("Kore", "Aoede", "Leda", "Zephyr")
    val ALL_VOICES: List<String> = listOf(
        "Aoede",
        "Charon",
        "Kore",
        "Fenrir",
        "Puck",
        "Leda",
        "Orus",
        "Zephyr"
    )
    val MALE_VOICES: Set<String> = ALL_VOICES.toSet() - FEMALE_VOICES
}

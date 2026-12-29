package com.jarvis.assistant.data

/**
 * One caption/transcript line from a live voice session.
 */
data class TranscriptEntry(
    val role: Role,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
) {
    enum class Role {
        USER,
        ASSISTANT;

        fun label(): String = name.lowercase()
    }
}

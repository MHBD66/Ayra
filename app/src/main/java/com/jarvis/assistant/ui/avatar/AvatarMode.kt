package com.jarvis.assistant.ui.avatar

import com.jarvis.assistant.data.JarvisConstants

/**
 * Selectable on-screen character: glowing female / male light avatar, or the abstract orb.
 */
enum class AvatarMode(val value: String) {
    FEMALE("female"),
    MALE("male"),
    ORB("orb");

    companion object {
        fun from(value: String?): AvatarMode =
            entries.firstOrNull { it.value == value } ?: FEMALE

        val options: List<Pair<String, String>> = JarvisConstants.AVATAR_OPTIONS
    }
}

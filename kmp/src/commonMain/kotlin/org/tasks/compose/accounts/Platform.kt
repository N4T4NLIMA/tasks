package org.tasks.compose.accounts

import org.tasks.PlatformConfiguration

enum class Platform {
    GOOGLE_TASKS,
    CALDAV;

    companion object {
        fun fromSource(source: String): Platform? = entries.find { it.name == source }
    }
}

fun PlatformConfiguration.supports(platform: Platform): Boolean = when (platform) {
    Platform.GOOGLE_TASKS -> supportsGoogleTasks
    Platform.CALDAV -> supportsCaldav
}

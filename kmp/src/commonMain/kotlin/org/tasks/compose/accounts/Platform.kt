package org.tasks.compose.accounts

import org.tasks.PlatformConfiguration

enum class Platform {
    TASKS_ORG,
    GOOGLE_TASKS,
    CALDAV;

    companion object {
        fun fromSource(source: String): Platform? = entries.find { it.name == source }
    }
}

fun PlatformConfiguration.supports(platform: Platform): Boolean = when (platform) {
    Platform.TASKS_ORG -> supportsTasksOrg
    Platform.GOOGLE_TASKS -> supportsGoogleTasks
    Platform.CALDAV -> supportsCaldav
}

val Platform.signInFollowsPaywall: Boolean
    get() = when (this) {
        Platform.CALDAV,
        Platform.GOOGLE_TASKS -> true
        Platform.TASKS_ORG -> false
    }

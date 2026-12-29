package org.tasks.compose.accounts

import org.tasks.PlatformConfiguration

enum class Platform {
    TASKS_ORG,
    GOOGLE_TASKS,
    MICROSOFT,
    CALDAV;

    companion object {
        fun fromSource(source: String): Platform? = entries.find { it.name == source }
    }
}

fun PlatformConfiguration.supports(platform: Platform): Boolean = when (platform) {
    Platform.TASKS_ORG -> supportsTasksOrg
    Platform.GOOGLE_TASKS -> supportsGoogleTasks
    Platform.MICROSOFT -> supportsMicrosoft
    Platform.CALDAV -> supportsCaldav
}

fun Platform.requiresPro(configuration: PlatformConfiguration): Boolean = when (this) {
    Platform.CALDAV -> true
    Platform.GOOGLE_TASKS -> configuration.googleTasksRequiresPro
    Platform.MICROSOFT,
    Platform.TASKS_ORG -> false
}

val Platform.signInFollowsPaywall: Boolean
    get() = when (this) {
        Platform.CALDAV,
        Platform.GOOGLE_TASKS,
        Platform.MICROSOFT -> true
        Platform.TASKS_ORG -> false
    }

package org.tasks

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object WelcomeDestination : NavKey

@Serializable
data object AddAccountDestination : NavKey

@Serializable
data object TaskListDestination : NavKey

@Serializable
data object CaldavSignInDestination : NavKey

@Serializable
data object SettingsDestination : NavKey

@Serializable
data object BoardDestination : NavKey

@Serializable
data object SearchDestination : NavKey

val NavKey?.isTaskListPane: Boolean
    get() = this is TaskListDestination || this is SearchDestination

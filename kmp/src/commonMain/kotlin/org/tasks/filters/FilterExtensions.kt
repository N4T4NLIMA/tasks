package org.tasks.filters

import org.tasks.themes.TasksIcons
import org.tasks.compose.components.iconExists

fun Filter.getIcon(): String? {
    icon?.takeIf(::iconExists)?.let { return it }
    return when (this) {
        is TagFilter -> TasksIcons.DEFAULT_TAG
        is CaldavFilter -> TasksIcons.DEFAULT_LIST
        is CustomFilter -> TasksIcons.FILTER_LIST
        is PlaceFilter -> TasksIcons.PLACE
        else -> icon
    }
}

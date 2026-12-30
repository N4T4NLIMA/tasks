package org.tasks.filters

import org.tasks.compose.components.iconOr
import org.tasks.data.entity.TagData
import org.tasks.themes.TasksIcons
import kotlin.test.Test
import kotlin.test.assertEquals

class FilterIconTest {
    @Test
    fun aKnownIconIsUsed() {
        assertEquals("pets", TagFilter(TagData(icon = "pets")).getIcon())
    }

    @Test
    fun aLegacyIconNumberFallsBackToTheTypeIcon() {
        assertEquals(TasksIcons.DEFAULT_TAG, TagFilter(TagData(icon = "3")).getIcon())
    }

    @Test
    fun anUnknownIconNameFallsBackToTheTypeIcon() {
        assertEquals(TasksIcons.DEFAULT_TAG, TagFilter(TagData(icon = "not_an_icon")).getIcon())
    }

    @Test
    fun iconOrFallsBackForUnknownNames() {
        assertEquals("pets", "pets".iconOr(TasksIcons.LIST))
        assertEquals(TasksIcons.LIST, "3".iconOr(TasksIcons.LIST))
        assertEquals(TasksIcons.LIST, null.iconOr(TasksIcons.LIST))
    }
}

package org.tasks.board

import org.junit.Assert.assertEquals
import org.junit.Test
import org.tasks.filters.MyTasksFilter
import org.tasks.filters.TagFilter
import org.tasks.data.entity.TagData

class BoardAnalyticsTest {
    @Test
    fun filtersAreReportedByKind() {
        assertEquals("tag", TagFilter(TagData(name = "tag")).boardType())
        assertEquals("builtin", MyTasksFilter("My Tasks").boardType())
    }
}

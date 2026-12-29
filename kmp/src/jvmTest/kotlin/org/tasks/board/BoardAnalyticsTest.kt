package org.tasks.board

import org.junit.Assert.assertEquals
import org.junit.Test
import org.tasks.data.entity.CaldavAccount
import org.tasks.data.entity.CaldavCalendar
import org.tasks.filters.CaldavFilter
import org.tasks.filters.MyTasksFilter
import org.tasks.filters.TagFilter
import org.tasks.data.entity.TagData

class BoardAnalyticsTest {
    private fun list(type: Int, url: String? = null) = CaldavFilter(
        calendar = CaldavCalendar(uuid = "list", account = "account"),
        account = CaldavAccount(uuid = "account", accountType = type, url = url),
    )

    @Test
    fun tasksOrgListsAreReportedAsTasksOrg() {
        assertEquals("tasks_org", list(CaldavAccount.TYPE_TASKS).boardType())
        assertEquals("tasks_org", list(CaldavAccount.TYPE_CALDAV, url = "https://caldav.tasks.org/calendars/").boardType())
    }

    @Test
    fun filtersAreReportedByKind() {
        assertEquals("tag", TagFilter(TagData(name = "tag")).boardType())
        assertEquals("builtin", MyTasksFilter("My Tasks").boardType())
    }
}

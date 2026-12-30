package org.tasks.calendars

data class AndroidCalendarEvent(
    val id: Long,
    val title: String?,
    val start: Long,
    val end: Long,
    val calendarId: Int,
)

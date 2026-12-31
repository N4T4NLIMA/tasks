package org.tasks.calendars

import android.content.Context
import android.net.Uri
import android.provider.BaseColumns._ID
import android.provider.CalendarContract.Events
import dagger.hilt.android.qualifiers.ApplicationContext
import org.tasks.data.entity.Task
import org.tasks.preferences.PermissionChecker
import timber.log.Timber
import javax.inject.Inject

class CalendarEventProvider @Inject constructor(
    @ApplicationContext context: Context,
    private val permissionChecker: PermissionChecker,
) {
    private val contentResolver = context.contentResolver

    fun getEvent(eventUri: Uri): AndroidCalendarEvent? =
        getCalendarEvents(eventUri, null, null).firstOrNull()

    fun deleteEvents(calendarUris: List<String>) = calendarUris.forEach { deleteEvent(it) }

    fun deleteEvent(task: Task) {
        if (!permissionChecker.canAccessCalendars()) {
            return
        }
        val uri = task.calendarURI
        task.calendarURI = ""
        deleteEvent(uri)
    }

    private fun deleteEvent(eventUri: String?) {
        if (!eventUri.isNullOrEmpty()) {
            val uri = Uri.parse(eventUri)
            if (getEvent(uri) != null) {
                contentResolver.delete(uri, null, null)
            }
        }
    }

    fun getEventsBetween(start: Long, end: Long): List<AndroidCalendarEvent> =
        getCalendarEvents(
            Events.CONTENT_URI,
            "${Events.DTSTART} > ? AND ${Events.DTSTART} < ?",
            arrayOf(start.toString(), end.toString()),
        )

    private fun getCalendarEvents(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<String>?,
    ): List<AndroidCalendarEvent> {
        if (!permissionChecker.canAccessCalendars()) {
            return emptyList()
        }
        val events = ArrayList<AndroidCalendarEvent>()
        try {
            contentResolver.query(uri, COLUMNS, selection, selectionArgs, null)?.use { cursor ->
                if (cursor.count > 0) {
                    val idIndex = cursor.getColumnIndex(_ID)
                    val startIndex = cursor.getColumnIndexOrThrow(Events.DTSTART)
                    val endIndex = cursor.getColumnIndexOrThrow(Events.DTEND)
                    val titleIndex = cursor.getColumnIndexOrThrow(Events.TITLE)
                    val calendarIdIndex = cursor.getColumnIndexOrThrow(Events.CALENDAR_ID)
                    while (cursor.moveToNext()) {
                        events.add(
                            AndroidCalendarEvent(
                                id = cursor.getLong(idIndex),
                                title = cursor.getString(titleIndex),
                                start = cursor.getLong(startIndex),
                                end = cursor.getLong(endIndex),
                                calendarId = cursor.getInt(calendarIdIndex),
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e)
        }
        return events
    }

    private companion object {
        val COLUMNS = arrayOf(_ID, Events.DTSTART, Events.DTEND, Events.TITLE, Events.CALENDAR_ID)
    }
}

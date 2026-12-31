package org.tasks.calendars

import android.content.Context
import android.net.Uri
import android.provider.BaseColumns._ID
import android.provider.CalendarContract.Calendars
import dagger.hilt.android.qualifiers.ApplicationContext
import org.tasks.preferences.PermissionChecker
import timber.log.Timber
import javax.inject.Inject

class CalendarProvider @Inject constructor(
    @ApplicationContext context: Context,
    private val permissionChecker: PermissionChecker,
) {
    private val contentResolver = context.contentResolver

    fun getCalendars(): List<AndroidCalendar> = query(Calendars.CONTENT_URI, CAN_MODIFY)

    fun getCalendar(id: String?): AndroidCalendar? =
        if (id.isNullOrEmpty()) {
            null
        } else {
            query(Calendars.CONTENT_URI, "$CAN_MODIFY AND Calendars._id=$id").firstOrNull()
        }

    private fun query(uri: Uri, selection: String): List<AndroidCalendar> {
        if (!permissionChecker.canAccessCalendars()) {
            return emptyList()
        }
        val calendars = ArrayList<AndroidCalendar>()
        try {
            contentResolver.query(uri, COLUMNS, selection, null, SORT)?.use { cursor ->
                val idColumn = cursor.getColumnIndex(_ID)
                val nameColumn = cursor.getColumnIndex(Calendars.CALENDAR_DISPLAY_NAME)
                val colorColumn = cursor.getColumnIndex(Calendars.CALENDAR_COLOR)
                while (cursor.moveToNext()) {
                    calendars.add(
                        AndroidCalendar(
                            id = cursor.getString(idColumn),
                            name = cursor.getString(nameColumn).orEmpty(),
                            color = cursor.getInt(colorColumn),
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Timber.e(e)
        }
        return calendars
    }

    private companion object {
        const val CAN_MODIFY =
            "${Calendars.CALENDAR_ACCESS_LEVEL}>= ${Calendars.CAL_ACCESS_CONTRIBUTOR}"
        const val SORT = "${Calendars.CALENDAR_DISPLAY_NAME} ASC"
        val COLUMNS = arrayOf(_ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.CALENDAR_COLOR)
    }
}

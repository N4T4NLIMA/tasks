package org.tasks.preferences

import android.Manifest.permission
import android.content.Context
import android.content.pm.PackageManager
import com.todoroo.andlib.utility.AndroidUtilities.atLeastQ
import com.todoroo.andlib.utility.AndroidUtilities.atLeastTiramisu
import dagger.hilt.android.qualifiers.ApplicationContext
import org.tasks.extensions.Context.canScheduleExactAlarms
import timber.log.Timber
import javax.inject.Inject

open class PermissionChecker @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    open fun canAccessCalendars(): Boolean =
        checkPermissions(permission.READ_CALENDAR, permission.WRITE_CALENDAR)

    open fun canAccessForegroundLocation(): Boolean =
        checkPermissions(permission.ACCESS_FINE_LOCATION)

    open fun canAccessBackgroundLocation(): Boolean =
        checkPermissions(*backgroundPermissions().toTypedArray())

    open fun hasNotificationPermission(): Boolean =
        !atLeastTiramisu() || checkPermissions(permission.POST_NOTIFICATIONS)

    open fun hasAlarmsAndRemindersPermission(): Boolean = context.canScheduleExactAlarms()

    open fun canNotify(): Boolean =
        hasAlarmsAndRemindersPermission() && hasNotificationPermission()

    private fun checkPermissions(vararg permissions: String): Boolean =
        permissions.all {
            val granted = context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Timber.w("Request for %s denied", it)
            }
            granted
        }

    companion object {
        fun backgroundPermissions(): List<String> =
            if (atLeastQ()) {
                listOf(permission.ACCESS_FINE_LOCATION, permission.ACCESS_BACKGROUND_LOCATION)
            } else {
                listOf(permission.ACCESS_FINE_LOCATION)
            }
    }
}

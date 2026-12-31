package org.tasks.preferences

import android.Manifest.permission
import com.todoroo.andlib.utility.AndroidUtilities.atLeastQ
import com.todoroo.andlib.utility.AndroidUtilities.atLeastR

abstract class PermissionRequestor(private val permissionChecker: PermissionChecker) {

    fun requestForegroundLocation(): Boolean {
        if (permissionChecker.canAccessForegroundLocation()) {
            return true
        }
        requestPermissions(REQUEST_FOREGROUND_LOCATION, permission.ACCESS_FINE_LOCATION)
        return false
    }

    fun requestBackgroundLocation(): Boolean {
        if (permissionChecker.canAccessBackgroundLocation()) {
            return true
        }
        if (atLeastR()) {
            if (requestForegroundLocation()) {
                requestPermissions(REQUEST_BACKGROUND_LOCATION, permission.ACCESS_BACKGROUND_LOCATION)
            }
        } else if (atLeastQ()) {
            requestPermissions(
                REQUEST_BACKGROUND_LOCATION,
                permission.ACCESS_FINE_LOCATION,
                permission.ACCESS_BACKGROUND_LOCATION,
            )
        } else {
            requestPermissions(REQUEST_BACKGROUND_LOCATION, permission.ACCESS_FINE_LOCATION)
        }
        return false
    }

    protected abstract fun requestPermissions(requestCode: Int, vararg permissions: String)

    companion object {
        const val REQUEST_BACKGROUND_LOCATION = 54
        const val REQUEST_FOREGROUND_LOCATION = 55
    }
}

package org.tasks.preferences

import android.app.Activity
import javax.inject.Inject

class ActivityPermissionRequestor @Inject constructor(
    private val activity: Activity,
    permissionChecker: PermissionChecker,
) : PermissionRequestor(permissionChecker) {
    override fun requestPermissions(requestCode: Int, vararg permissions: String) {
        activity.requestPermissions(arrayOf(*permissions), requestCode)
    }
}

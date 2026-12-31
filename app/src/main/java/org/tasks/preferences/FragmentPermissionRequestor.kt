package org.tasks.preferences

import androidx.fragment.app.Fragment
import javax.inject.Inject

class FragmentPermissionRequestor @Inject constructor(
    private val fragment: Fragment,
    permissionChecker: PermissionChecker,
) : PermissionRequestor(permissionChecker) {
    @Suppress("DEPRECATION")
    override fun requestPermissions(requestCode: Int, vararg permissions: String) {
        fragment.requestPermissions(arrayOf(*permissions), requestCode)
    }
}

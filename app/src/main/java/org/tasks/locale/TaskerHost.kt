package org.tasks.locale

import android.app.Activity
import android.os.Bundle
import timber.log.Timber

/** The parts of the Tasker plugin protocol used here: http://tasker.dinglisch.net/plugins.html */
object TaskerHost {
    private const val BASE_KEY = "net.dinglisch.android.tasker"
    private const val EXTRA_HOST_CAPABILITIES = "$BASE_KEY.extras.HOST_CAPABILITIES"
    private const val EXTRA_VARIABLE_REPLACE_KEYS = "$BASE_KEY.extras.VARIABLE_REPLACE_KEYS"
    private const val CAPABILITY_FIRE_VARIABLE_REPLACEMENT = 8
    private const val FIRST_VERSION_WITH_VARIABLE_REPLACEMENT = 80

    fun supportsVariableReplacement(editActivity: Activity): Boolean {
        val capabilities = editActivity.intent.getIntExtra(EXTRA_HOST_CAPABILITIES, 0)
        if (capabilities and CAPABILITY_FIRE_VARIABLE_REPLACEMENT != 0) {
            return true
        }
        val caller = editActivity.callingActivity?.packageName ?: return false
        return caller.startsWith(BASE_KEY) &&
            versionCode(editActivity, caller) > FIRST_VERSION_WITH_VARIABLE_REPLACEMENT
    }

    fun setVariableReplaceKeys(bundle: Bundle, keys: List<String>) {
        bundle.putString(EXTRA_VARIABLE_REPLACE_KEYS, keys.joinToString(" "))
    }

    @Suppress("DEPRECATION")
    private fun versionCode(activity: Activity, packageName: String): Int =
        try {
            activity.packageManager.getPackageInfo(packageName, 0).versionCode
        } catch (e: Exception) {
            Timber.e(e)
            -1
        }
}

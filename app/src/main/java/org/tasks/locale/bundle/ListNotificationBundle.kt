package org.tasks.locale.bundle

import android.os.Bundle
import org.tasks.BuildConfig
import timber.log.Timber

object ListNotificationBundle {
    const val BUNDLE_EXTRA_STRING_FILTER = "org.tasks.locale.STRING_FILTER"
    private const val BUNDLE_EXTRA_INT_VERSION_CODE = "org.tasks.locale.INT_VERSION_CODE"

    fun isBundleValid(bundle: Bundle?): Boolean {
        if (bundle == null) {
            Timber.e("bundle is null")
            return false
        }
        if (bundle.getInt(BUNDLE_EXTRA_INT_VERSION_CODE, -1) == -1) {
            return false
        }
        if (bundle.getString(BUNDLE_EXTRA_STRING_FILTER).isNullOrEmpty()) {
            Timber.e("Invalid %s", BUNDLE_EXTRA_STRING_FILTER)
            return false
        }
        return true
    }

    fun generateBundle(filter: String?) = Bundle().apply {
        putInt(BUNDLE_EXTRA_INT_VERSION_CODE, BuildConfig.VERSION_CODE)
        putString(BUNDLE_EXTRA_STRING_FILTER, filter)
    }

    fun getFilter(bundle: Bundle?): String? = bundle?.getString(BUNDLE_EXTRA_STRING_FILTER)
}

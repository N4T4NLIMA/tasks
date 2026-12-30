package com.todoroo.andlib.utility

import android.app.Activity
import android.app.Dialog
import timber.log.Timber

object DialogUtilities {
    /** Dismiss a dialog off the UI thread */
    fun dismissDialog(activity: Activity?, dialog: Dialog?) {
        if (dialog == null) {
            return
        }
        activity?.runOnUiThread {
            try {
                dialog.dismiss()
            } catch (e: Exception) {
                Timber.e(e)
            }
        }
    }
}

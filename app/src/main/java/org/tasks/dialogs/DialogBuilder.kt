package org.tasks.dialogs

import android.app.Activity
import android.app.ProgressDialog
import javax.inject.Inject

class DialogBuilder @Inject constructor(private val activity: Activity) {
    @Suppress("DEPRECATION")
    fun newProgressDialog(): ProgressDialog = ProgressDialog(activity)

    @Suppress("DEPRECATION")
    fun newProgressDialog(messageId: Int): ProgressDialog =
        ProgressDialog(activity).apply {
            isIndeterminate = true
            setProgressStyle(ProgressDialog.STYLE_SPINNER)
            setMessage(activity.getString(messageId))
            setCancelable(false)
            setCanceledOnTouchOutside(false)
        }
}

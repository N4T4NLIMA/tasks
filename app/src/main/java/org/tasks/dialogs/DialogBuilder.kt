package org.tasks.dialogs

import android.app.Activity
import android.app.ProgressDialog
import javax.inject.Inject

class DialogBuilder @Inject constructor(private val activity: Activity) {
    fun newDialog(): AlertDialogBuilder = AlertDialogBuilder(activity)

    fun newDialog(title: Int): AlertDialogBuilder = newDialog().setTitle(title)

    fun newDialog(title: String?): AlertDialogBuilder = newDialog().setTitle(title)

    fun newDialog(title: Int, vararg formatArgs: Any?): AlertDialogBuilder =
        newDialog().setTitle(title, *formatArgs)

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

package org.tasks.reminders

import org.tasks.themes.Theme
import org.tasks.dialogs.composeDialog
import org.tasks.dialogs.DialogItem
import org.tasks.dialogs.DialogCard
import org.tasks.dialogs.DialogAction
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.reminders.NotificationActivity.Companion.EXTRA_COMPLETE_LABEL
import org.tasks.reminders.NotificationActivity.Companion.EXTRA_SNOOZE_LABEL
import org.tasks.reminders.NotificationActivity.Companion.EXTRA_READ_ONLY
import javax.inject.Inject

@AndroidEntryPoint
class NotificationDialog : DialogFragment() {
    @Inject lateinit var theme: Theme

    private var heading by mutableStateOf<String?>(null)
    private lateinit var handler: NotificationHandler

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        handler = activity as NotificationHandler
        val readOnly = requireArguments().getBoolean(EXTRA_READ_ONLY)

        val completeLabel = requireArguments().getString(EXTRA_COMPLETE_LABEL)
        val snoozeLabel = requireArguments().getString(EXTRA_SNOOZE_LABEL)
        val actions = buildList<Pair<String, () -> Unit>> {
            add(getString(R.string.TAd_actionEditTask) to handler::edit)
            add(snoozeLabel.orEmpty() to handler::snooze)
            if (!readOnly) {
                add(completeLabel.orEmpty() to handler::complete)
            }
        }
        return composeDialog(theme) {
            DialogCard(
                title = heading,
                dismiss = DialogAction(getString(R.string.cancel)) {
                    handler.dismiss()
                    dismiss()
                },
            ) {
                actions.forEach { (label, action) ->
                    DialogItem(label) {
                        action()
                        dismiss()
                    }
                }
            }
        }
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)

        handler.dismiss()
    }

    fun setTitle(title: String?) {
        heading = title
    }

    interface NotificationHandler {
        fun edit()

        fun snooze()

        fun complete()

        fun dismiss()
    }
}

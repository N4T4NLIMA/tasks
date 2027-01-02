package org.tasks.dialogs

import org.tasks.R
import android.content.Context
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import androidx.activity.ComponentDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import org.tasks.themes.Theme

/**
 * Dialog window drawn entirely by [content], usually a [DialogCard]. Back and touches outside
 * cancel it, so [DialogFragment.onCancel] works as usual.
 */
fun DialogFragment.composeDialog(theme: Theme, content: @Composable () -> Unit): Dialog =
    requireContext().composeDialog(theme) { content() }

/** [content] receives the dialog, to dismiss it */
fun Context.composeDialog(theme: Theme, content: @Composable (Dialog) -> Unit): Dialog =
    ComponentDialog(this).also { dialog ->
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setContentView(
            ComposeView(dialog.context).apply {
                setContent {
                    DialogTheme(theme) { content(dialog) }
                }
            }
        )
    }

/** Asks before doing something, with OK and Cancel */
fun Context.showConfirmation(
    theme: Theme,
    title: String,
    message: String? = null,
    cancelable: Boolean = true,
    onConfirm: () -> Unit = {},
) {
    composeDialog(theme) { dialog ->
        DialogCard(
            title = title,
            confirm = DialogAction(getString(R.string.ok)) {
                dialog.dismiss()
                onConfirm()
            },
            dismiss = if (cancelable) {
                DialogAction(getString(R.string.cancel)) { dialog.dismiss() }
            } else {
                null
            },
        ) {
            message?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
        }
    }.show()
}

/** A list of things to do, picking one closes the dialog */
fun Context.showOptions(
    theme: Theme,
    title: String? = null,
    options: List<Pair<String, () -> Unit>>,
) {
    composeDialog(theme) { dialog ->
        DialogCard(title = title) {
            options.forEach { (label, action) ->
                DialogItem(label) {
                    dialog.dismiss()
                    action()
                }
            }
        }
    }.show()
}

/** Shows that something is happening, cannot be canceled by the user */
fun Context.showProgress(theme: Theme, message: String): Dialog =
    composeDialog(theme) {
        DialogCard {
            Row(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator()
                Text(text = message, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }.apply {
        setCancelable(false)
        setCanceledOnTouchOutside(false)
        show()
    }

class DialogAction(val text: String, val onClick: () -> Unit)

/** [content] takes care of its own scrolling */
@Composable
fun DialogCard(
    title: String? = null,
    confirm: DialogAction? = null,
    dismiss: DialogAction? = null,
    neutral: DialogAction? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.width(312.dp),
    ) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
            Column(modifier = Modifier.weight(1f, fill = false), content = content)
            if (confirm != null || dismiss != null || neutral != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    neutral?.let { DialogButton(it) }
                    Spacer(modifier = Modifier.weight(1f))
                    dismiss?.let { DialogButton(it) }
                    confirm?.let { DialogButton(it) }
                }
            }
        }
    }
}

@Composable
private fun DialogButton(action: DialogAction) {
    TextButton(onClick = action.onClick) {
        Text(action.text)
    }
}

@Composable
fun DialogItem(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
    )
}

@Composable
fun DialogRadioItem(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

package org.tasks.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import com.todoroo.andlib.utility.AndroidUtilities.preS
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import org.tasks.R
import org.tasks.compose.pickers.RadioRow
import org.tasks.themes.Theme

@AndroidEntryPoint
class ThemePickerDialog : DialogFragment() {

    companion object {
        const val EXTRA_SELECTED = "extra_selected"
        const val EXTRA_WIDGET = "extra_widget"
        const val REQUEST_KEY = "theme_picker_result"

        fun newThemePickerDialog(
            selected: Int,
            widget: Boolean = false
        ): ThemePickerDialog {
            val args = Bundle()
            args.putInt(EXTRA_SELECTED, selected)
            args.putBoolean(EXTRA_WIDGET, widget)
            val dialog = ThemePickerDialog()
            dialog.arguments = args
            return dialog
        }
    }

    @Inject lateinit var dialogBuilder: DialogBuilder
    @Inject lateinit var theme: Theme

    private var selected by mutableStateOf(-1)

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        selected = savedInstanceState?.getInt(EXTRA_SELECTED) ?: requireArguments().getInt(EXTRA_SELECTED)
        val widget = arguments?.getBoolean(EXTRA_WIDGET) ?: false
        val themes = resources
            .getStringArray(if (widget) R.array.widget_themes else R.array.base_theme_names)
            .let { if (widget && preS()) it.dropLast(1).toTypedArray() else it }

        return dialogBuilder
            .newDialog()
            .setTitle(R.string.theme)
            .setContent {
                DialogTheme(theme) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        themes.forEachIndexed { index, name ->
                            RadioRow(
                                selected = index == selected,
                                onClick = {
                                    selected = index
                                    deliverResult()
                                },
                            ) {
                                Text(text = name, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            }
            .setPositiveButton(R.string.ok) { _, _ -> deliverResult() }
            .create()
    }

    override fun onCancel(dialog: DialogInterface) {
        deliverResult()
    }

    private fun deliverResult() {
        dialog?.dismiss()
        parentFragmentManager.setFragmentResult(
            REQUEST_KEY,
            bundleOf(EXTRA_SELECTED to selected)
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putInt(EXTRA_SELECTED, selected)
    }
}

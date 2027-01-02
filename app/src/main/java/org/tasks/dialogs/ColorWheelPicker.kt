package org.tasks.dialogs

import android.app.Activity
import android.app.Dialog
import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.compose.ColorWheelCard
import org.tasks.themes.Theme
import javax.inject.Inject

@AndroidEntryPoint
class ColorWheelPicker : DialogFragment() {

    companion object {
        const val EXTRA_SELECTED = "extra_selected"
        private const val EXTRA_REQUEST_KEY = "extra_request_key"

        fun newColorWheel(requestKey: String, selected: Int): ColorWheelPicker {
            val args = Bundle()
            args.putInt(EXTRA_SELECTED, selected)
            args.putString(EXTRA_REQUEST_KEY, requestKey)
            val dialog = ColorWheelPicker()
            dialog.arguments = args
            return dialog
        }
    }

    @Inject lateinit var theme: Theme

    interface ColorPickedCallback {
        fun onColorPicked(color: Int)
    }

    private var selected = 0
    private var callback: ColorPickedCallback? = null

    private val requestKey: String
        get() = requireArguments().getString(EXTRA_REQUEST_KEY)!!

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        selected = savedInstanceState?.getInt(EXTRA_SELECTED) ?: requireArguments().getInt(EXTRA_SELECTED, 0)
        val initial = selected
        return composeDialog(theme) {
            ColorWheelCard(
                initialColor = initial,
                onConfirm = { deliverSelection(it) },
                onCancel = { dismiss() },
                onColorChanged = { selected = it },
            )
        }
    }

    override fun onAttach(activity: Activity) {
        super.onAttach(activity)

        if (activity is ColorPickedCallback) {
            callback = activity
        }
    }

    private fun deliverSelection(color: Int) {
        if (callback != null) {
            callback?.onColorPicked(color)
        } else {
            parentFragmentManager.setFragmentResult(
                requestKey,
                bundleOf(EXTRA_SELECTED to color)
            )
        }
        dismiss()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putInt(EXTRA_SELECTED, selected)
    }
}

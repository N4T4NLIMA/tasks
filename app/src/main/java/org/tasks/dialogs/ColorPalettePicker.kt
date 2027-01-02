package org.tasks.dialogs

import androidx.compose.ui.res.stringResource
import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.tasks.themes.Theme
import android.app.Dialog
import android.os.Bundle
import android.os.Parcelable
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.resources.getString
import org.tasks.dialogs.ColorPalettePicker.Palette
import org.tasks.dialogs.ColorWheelPicker.Companion.newColorWheel
import org.tasks.themes.ColorProvider
import org.tasks.themes.ThemeColor
import javax.inject.Inject

@AndroidEntryPoint
class ColorPalettePicker : DialogFragment() {

    companion object {
        private const val FRAG_TAG_COLOR_PICKER = "frag_tag_color_picker"
        private const val EXTRA_PALETTE = "extra_palette"
        private const val EXTRA_REQUEST_KEY = "extra_request_key"
        const val EXTRA_SELECTED = ColorWheelPicker.EXTRA_SELECTED

        fun newColorPalette(
            requestKey: String,
            palette: Palette
        ): ColorPalettePicker {
            return newColorPalette(requestKey, 0, palette)
        }

        fun newColorPalette(
            requestKey: String,
            selected: Int,
            palette: Palette = Palette.COLORS
        ): ColorPalettePicker {
            val args = Bundle()
            args.putSerializable(EXTRA_PALETTE, palette)
            args.putInt(EXTRA_SELECTED, selected)
            args.putString(EXTRA_REQUEST_KEY, requestKey)
            val dialog = ColorPalettePicker()
            dialog.arguments = args
            return dialog
        }
    }

    enum class Palette {
        COLORS,
        LAUNCHERS,
        WIDGET
    }

    interface Pickable : Parcelable {
        val pickerColor: Int
        val isFree: Boolean
    }

    interface ColorPickedCallback {
        fun onColorPicked(index: Int)
    }

    @Inject lateinit var colorProvider: ColorProvider
    @Inject lateinit var theme: Theme

    private lateinit var colors: List<Pickable>
    private lateinit var palette: Palette
    var callback: ColorPickedCallback? = null

    private val requestKey: String
        get() = requireArguments().getString(EXTRA_REQUEST_KEY)!!

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        palette = requireArguments().getSerializable(EXTRA_PALETTE) as Palette
        colors = when (palette) {
            Palette.COLORS -> colorProvider.getThemeColors()
            Palette.LAUNCHERS -> ThemeColor.LAUNCHER_COLORS.map { color ->
                ThemeColor(requireContext().getColor(color))
            }
            Palette.WIDGET -> colorProvider.getWidgetColors()
        }

        val hasColorWheel = palette == Palette.COLORS || palette == Palette.WIDGET
        return composeDialog(theme) {
            DialogCard(
                dismiss = DialogAction(stringResource(R.string.cancel)) { dismiss() },
                neutral = if (hasColorWheel) {
                    DialogAction(stringResource(R.string.color_wheel), ::openColorWheel)
                } else {
                    null
                },
            ) {
                ColorGrid()
            }
        }
    }

    private fun openColorWheel() {
        val selected = arguments?.getInt(EXTRA_SELECTED) ?: 0
        newColorWheel(requestKey, selected)
            .show(parentFragmentManager, FRAG_TAG_COLOR_PICKER)
        dismiss()
    }

    @Composable
    private fun ColorGrid() {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 48.dp),
            contentPadding = PaddingValues(16.dp),
        ) {
            itemsIndexed(colors) { index, color ->
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onSelected(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(color.pickerColor), CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    )
                }
            }
        }
    }

    override fun onAttach(activity: Activity) {
        super.onAttach(activity)

        if (activity is ColorPickedCallback) {
            callback = activity
        }
    }

    private fun onSelected(index: Int) {
        val result = when (palette) {
            Palette.COLORS, Palette.WIDGET -> (colors[index] as ThemeColor).originalColor
            else -> index
        }
        dialog?.dismiss()
        if (callback != null) {
            callback?.onColorPicked(result)
        } else {
            parentFragmentManager.setFragmentResult(
                requestKey,
                bundleOf(EXTRA_SELECTED to result)
            )
        }
    }
}

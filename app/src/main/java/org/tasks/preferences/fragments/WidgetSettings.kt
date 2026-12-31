package org.tasks.preferences.fragments

import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.compose.content
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import org.tasks.LocalBroadcastManager
import org.tasks.R
import org.tasks.compose.FilterSelectionActivity.Companion.launch
import org.tasks.compose.FilterSelectionActivity.Companion.registerForFilterPickerResult
import org.tasks.dialogs.ColorPalettePicker.Companion.newColorPalette
import org.tasks.dialogs.ColorPalettePicker.Palette
import org.tasks.dialogs.ColorWheelPicker
import org.tasks.dialogs.SortSettingsActivity
import org.tasks.dialogs.ThemePickerDialog
import org.tasks.dialogs.ThemePickerDialog.Companion.newThemePickerDialog
import org.tasks.filters.AstridOrderingFilter
import org.tasks.filters.Filter
import org.tasks.preferences.BasePreferences
import org.tasks.preferences.DefaultFilterProvider
import org.tasks.preferences.Preferences
import org.tasks.themes.Theme
import org.tasks.widget.WidgetPreferences
import javax.inject.Inject

@AndroidEntryPoint
class WidgetSettings : Fragment() {

    companion object {
        const val EXTRA_WIDGET_ID = "extra_widget_id"
        private const val FRAG_TAG_COLOR_PICKER = "frag_tag_color_picker"
        private const val REQUEST_KEY_COLOR = "widget_color_picker_result"

        fun newWidgetSettings(appWidgetId: Int) = WidgetSettings().apply {
            arguments = Bundle().apply { putInt(EXTRA_WIDGET_ID, appWidgetId) }
        }
    }

    @Inject lateinit var theme: Theme
    @Inject lateinit var defaultFilterProvider: DefaultFilterProvider
    @Inject lateinit var preferences: Preferences
    @Inject lateinit var localBroadcastManager: LocalBroadcastManager

    private lateinit var widgetPreferences: WidgetPreferences
    private var appWidgetId = 0
    private lateinit var state: WidgetSettingsState

    private val listPickerLauncher = registerForFilterPickerResult {
        widgetPreferences.setFilter(defaultFilterProvider.getFilterPreferenceValue(it))
        updateFilter()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        appWidgetId = requireArguments().getInt(EXTRA_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        widgetPreferences = WidgetPreferences(requireContext(), preferences, appWidgetId)
        state = WidgetSettingsState(requireContext(), preferences, widgetPreferences, appWidgetId)

        parentFragmentManager.setFragmentResultListener(
            ThemePickerDialog.REQUEST_KEY, this
        ) { _, bundle ->
            widgetPreferences.setTheme(
                bundle.getInt(ThemePickerDialog.EXTRA_SELECTED, widgetPreferences.themeIndex)
            )
            state.updateTheme()
        }
        parentFragmentManager.setFragmentResultListener(
            REQUEST_KEY_COLOR, this
        ) { _, bundle ->
            widgetPreferences.setColor(bundle.getInt(ColorWheelPicker.EXTRA_SELECTED, 0))
            state.updateTheme()
        }
        updateFilter()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = content {
        SettingsTheme(theme) {
            WidgetSettingsScreen(
                state = state,
                onFilterClick = ::pickFilter,
                onThemeClick = {
                    newThemePickerDialog(widgetPreferences.themeIndex, widget = true)
                        .show(parentFragmentManager, FRAG_TAG_COLOR_PICKER)
                },
                onColorClick = {
                    newColorPalette(REQUEST_KEY_COLOR, widgetPreferences.color, Palette.WIDGET)
                        .show(parentFragmentManager, FRAG_TAG_COLOR_PICKER)
                },
                onSortClick = ::openSortSettings,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        setToolbarColor(theme.themeBase.getSettingsSurfaceColor(requireActivity()))
    }

    override fun onPause() {
        super.onPause()
        localBroadcastManager.reconfigureWidget(appWidgetId)
    }

    private fun setToolbarColor(color: Int) {
        (activity as? BasePreferences)?.toolbar?.let { toolbar ->
            toolbar.setBackgroundColor(color)
            (toolbar.parent as? View)?.setBackgroundColor(color)
        }
    }

    private fun pickFilter() {
        lifecycleScope.launch {
            listPickerLauncher.launch(requireContext(), selectedFilter = getFilter())
        }
    }

    private fun openSortSettings() {
        lifecycleScope.launch {
            val filter = getFilter()
            startActivity(
                SortSettingsActivity.getIntent(
                    requireActivity(),
                    filter.supportsManualSort(),
                    filter is AstridOrderingFilter,
                    appWidgetId,
                    completedAndHiddenEnabled = filter.supportsHiddenTasks(),
                )
            )
        }
    }

    private fun updateFilter() = lifecycleScope.launch {
        state.filterTitle = getFilter().title
    }

    private suspend fun getFilter(): Filter =
        defaultFilterProvider.getFilterFromPreference(widgetPreferences.filterId)
}

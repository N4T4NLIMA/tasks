package org.tasks.locale.ui.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.compose.FilterSelectionActivity.Companion.launch
import org.tasks.compose.FilterSelectionActivity.Companion.registerForFilterPickerResult
import org.tasks.compose.components.SymbolIcon
import org.tasks.compose.settings.PreferenceRow
import org.tasks.filters.Filter
import org.tasks.injection.ThemedInjectingAppCompatActivity
import org.tasks.locale.bundle.ListNotificationBundle
import org.tasks.preferences.DefaultFilterProvider
import org.tasks.themes.TasksIcons
import org.tasks.themes.TasksTheme
import javax.inject.Inject
import com.twofortyfouram.locale.api.Intent as LocaleIntent

private const val EXTRA_FILTER = "extra_filter"

@AndroidEntryPoint
class TaskerSettingsActivity : ThemedInjectingAppCompatActivity() {

    @Inject lateinit var defaultFilterProvider: DefaultFilterProvider

    private var filter by mutableStateOf<Filter?>(null)

    private val listPickerLauncher = registerForFilterPickerResult { filter = it }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        filter = savedInstanceState?.getParcelable(EXTRA_FILTER)
            ?: defaultFilterProvider.getFilterFromPreferenceBlocking(getPreviousFilter())

        enableEdgeToEdge()
        setContent {
            TasksTheme(
                theme = tasksTheme.themeBase.index,
                primary = tasksTheme.themeColor.primaryColor,
            ) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text(stringResource(R.string.tasker_list_notification)) },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    SymbolIcon(
                                        name = TasksIcons.ARROW_BACK,
                                        contentDescription = stringResource(R.string.back),
                                    )
                                }
                            },
                        )
                    }
                ) { padding ->
                    Column(Modifier.padding(padding)) {
                        PreferenceRow(
                            title = stringResource(R.string.filter),
                            summary = filter?.title,
                            onClick = {
                                listPickerLauncher.launch(
                                    context = this@TaskerSettingsActivity,
                                    selectedFilter = filter,
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putParcelable(EXTRA_FILTER, filter)
    }

    override fun finish() {
        val selected = filter
        if (isLocalePluginIntent() && selected != null) {
            val result = Intent()
                .putExtra(
                    LocaleIntent.EXTRA_BUNDLE,
                    ListNotificationBundle.generateBundle(
                        defaultFilterProvider.getFilterPreferenceValue(selected)
                    )
                )
                .putExtra(LocaleIntent.EXTRA_STRING_BLURB, selected.title)
            setResult(RESULT_OK, result)
        }
        super.finish()
    }

    private fun getPreviousFilter(): String? =
        intent
            .getBundleExtra(LocaleIntent.EXTRA_BUNDLE)
            ?.takeIf { isLocalePluginIntent() && ListNotificationBundle.isBundleValid(it) }
            ?.let { ListNotificationBundle.getFilter(it) }

    private fun isLocalePluginIntent() =
        intent.action == LocaleIntent.ACTION_EDIT_CONDITION ||
            intent.action == LocaleIntent.ACTION_EDIT_SETTING
}

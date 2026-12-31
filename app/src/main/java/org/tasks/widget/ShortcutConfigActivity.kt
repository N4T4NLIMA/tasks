package org.tasks.widget

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.tasks.themes.TasksTheme
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import org.tasks.R
import org.tasks.ShortcutManager.ShortcutResult
import org.tasks.compose.FilterSelectionActivity.Companion.launch
import org.tasks.compose.FilterSelectionActivity.Companion.registerForFilterPickerResult
import org.tasks.data.UUIDHelper
import org.tasks.dialogs.ColorPalettePicker
import org.tasks.dialogs.ColorPalettePicker.Companion.newColorPalette
import org.tasks.dialogs.ColorPalettePicker.Palette
import org.tasks.filters.Filter
import org.tasks.injection.ThemedInjectingAppCompatActivity
import org.tasks.intents.TaskIntents
import org.tasks.preferences.DefaultFilterProvider
import org.tasks.themes.ThemeColor
import javax.inject.Inject

@AndroidEntryPoint
class ShortcutConfigActivity : ThemedInjectingAppCompatActivity(), ColorPalettePicker.ColorPickedCallback {
    @Inject lateinit var defaultFilterProvider: DefaultFilterProvider

    private var selectedFilter by mutableStateOf<Filter?>(null)
    private var selectedTheme by mutableStateOf(0)
    private var shortcutName by mutableStateOf("")
    private val viewModel: ShortcutConfigViewModel by viewModels()
    private val listPickerResult = registerForFilterPickerResult {
        if (selectedFilter != null && selectedFilter!!.title == getShortcutName()) {
            shortcutName = ""
        }
        selectedFilter = it
        updateName()
    }

    @Suppress("DEPRECATION")
    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            selectedFilter = defaultFilterProvider.startupFilter
            selectedTheme = 7
        } else {
            selectedFilter = savedInstanceState.getParcelable(EXTRA_FILTER)
            selectedTheme = savedInstanceState.getInt(EXTRA_THEME)
            shortcutName = savedInstanceState.getString(EXTRA_NAME).orEmpty()
        }
        updateName()
        setContent {
            TasksTheme(
                theme = tasksTheme.themeBase.index,
                primary = tasksTheme.themeColor.primaryColor,
            ) {
                Content()
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.results.collect(::onResult)
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun Content() {
        val color = ThemeColor.getLauncherColor(this, themeIndex)
        SideEffect { color.applyToNavigationBar(this) }
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.FSA_label)) },
                    navigationIcon = {
                        IconButton(onClick = { save() }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_outline_save_24px),
                                contentDescription = stringResource(R.string.save),
                            )
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box {
                    OutlinedTextField(
                        value = selectedFilter?.title.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.list)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // the field is read only, so the whole area opens the picker
                    Box(modifier = Modifier.matchParentSize().clickable { showListPicker() })
                }
                OutlinedTextField(
                    value = shortcutName,
                    onValueChange = { shortcutName = it },
                    label = { Text(stringResource(R.string.display_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable { showThemePicker() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(Color(color.primaryColor), CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    )
                    Text(stringResource(R.string.color))
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelable(EXTRA_FILTER, selectedFilter)
        outState.putInt(EXTRA_THEME, selectedTheme)
        outState.putString(EXTRA_NAME, shortcutName)
    }

    private fun showListPicker() {
        listPickerResult.launch(context = this, selectedFilter = selectedFilter)
    }

    private fun showThemePicker() {
        newColorPalette("shortcut_launcher_picker", palette = Palette.LAUNCHERS)
                .show(supportFragmentManager, FRAG_TAG_COLOR_PICKER)
    }

    private fun updateName() {
        if (getShortcutName().isEmpty()) {
            shortcutName = selectedFilter?.title.orEmpty()
        }
    }

    private val themeIndex: Int
        get() = if (selectedTheme >= 0 && selectedTheme < ThemeColor.LAUNCHER_COLORS.size) selectedTheme else 7

    private fun getShortcutName(): String = shortcutName.trim { it <= ' ' }

    private fun save() {
        if (isFinishing) {
            return
        }

        val filterId = defaultFilterProvider.getFilterPreferenceValue(selectedFilter!!)
        val shortcut = ShortcutInfoCompat.Builder(this, UUIDHelper.newUUID())
            .setShortLabel(
                getShortcutName().takeIf { it.isNotBlank() } ?: getString(R.string.app_name)
            )
            .setIntent(TaskIntents.getTaskListByIdIntent(this, filterId))
            .setIcon(IconCompat.createWithResource(this, ThemeColor.ICONS[themeIndex]))
            .build()

        viewModel.save(shortcut, launcherRequest = intent?.action == Intent.ACTION_CREATE_SHORTCUT)
    }

    private fun onResult(result: ShortcutResult) {
        when (result) {
            is ShortcutResult.Created -> {
                result.resultIntent?.let { setResult(RESULT_OK, it) }
                finish()
            }
            ShortcutResult.Failed ->
                Toast.makeText(applicationContext, R.string.shortcut_creation_failed, Toast.LENGTH_LONG).show()
        }
    }

    override fun onColorPicked(index: Int) {
        selectedTheme = index
    }

    companion object {
        private const val EXTRA_FILTER = "extra_filter"
        private const val EXTRA_THEME = "extra_theme"
        private const val EXTRA_NAME = "extra_name"
        private const val FRAG_TAG_COLOR_PICKER = "frag_tag_color_picker"
    }
}

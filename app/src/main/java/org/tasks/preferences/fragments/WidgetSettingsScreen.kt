package org.tasks.preferences.fragments

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.tasks.R
import org.tasks.compose.settings.PreferenceRow
import org.tasks.compose.settings.SectionHeader
import org.tasks.compose.settings.SettingsContentPadding
import org.tasks.compose.settings.SwitchPreferenceRow
import org.tasks.themes.TasksIcons
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource as kmpStringResource
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.lists

private const val THEME_DYNAMIC = 4

@Composable
fun WidgetSettingsScreen(
    state: WidgetSettingsState,
    onFilterClick: () -> Unit,
    onThemeClick: () -> Unit,
    onColorClick: () -> Unit,
    onSortClick: () -> Unit,
) {
    val showHeader = state.switch(R.string.p_widget_show_header)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        PreferenceRow(
            title = stringResource(R.string.filter),
            summary = state.filterTitle,
            onClick = onFilterClick,
        )
        PreferenceRow(
            title = stringResource(R.string.theme),
            summary = stringArrayResource(R.array.widget_themes)[state.themeIndex],
            onClick = onThemeClick,
        )
        PreferenceRow(
            title = stringResource(R.string.sort_options),
            icon = TasksIcons.SWAP_VERT,
            onClick = onSortClick,
        )

        Header(R.string.opacity)
        OpacitySettings(state, showHeader)

        Header(R.string.widget_header_settings)
        Toggle(state, R.string.p_widget_show_header, R.string.widget_show_header)
        if (state.themeIndex != THEME_DYNAMIC) {
            PreferenceRow(
                title = stringResource(R.string.color),
                enabled = showHeader,
                onClick = onColorClick,
                trailing = {
                    Box(
                        Modifier
                            .padding(end = SettingsContentPadding)
                            .size(24.dp)
                            .background(Color(state.color), CircleShape)
                    )
                },
            )
        }
        Choice(
            state,
            R.string.p_widget_header_spacing,
            R.string.header_spacing,
            R.array.widget_spacing_titles,
            R.array.widget_spacing_values,
        )
        Toggle(state, R.string.p_widget_show_title, R.string.widget_show_title, enabled = showHeader)
        Toggle(state, R.string.p_widget_show_menu, R.string.widget_show_menu, enabled = showHeader)
        Toggle(state, R.string.p_widget_show_settings, R.string.widget_show_settings, enabled = showHeader)

        Header(R.string.widget_row_settings)
        NumberSlider(
            title = stringResource(R.string.font_size),
            value = state.number(R.string.p_widget_font_size, 16),
            range = 10..22,
            step = 1,
            onChange = { state.setNumber(R.string.p_widget_font_size, it) },
        )
        Choice(
            state,
            R.string.p_widget_spacing,
            R.string.row_spacing,
            R.array.widget_spacing_titles,
            R.array.widget_spacing_values,
        )
        Choice(
            state,
            R.string.p_widget_due_date_position,
            R.string.due_date,
            R.array.widget_due_date_position,
            R.array.widget_due_date_position_values,
        )
        Toggle(state, R.string.p_widget_show_description, R.string.show_description)
        Toggle(
            state,
            R.string.p_widget_show_full_description,
            R.string.show_full_description,
            default = false,
            enabled = state.switch(R.string.p_widget_show_description),
        )
        Toggle(state, R.string.p_widget_show_checkboxes, R.string.widget_show_checkboxes)
        Toggle(state, R.string.p_widget_show_full_task_title, R.string.EPr_fullTask_title, default = false)
        Toggle(state, R.string.p_widget_show_dividers, R.string.widget_show_dividers)

        Header(R.string.chips)
        Toggle(state, R.string.p_widget_show_subtasks, R.string.subtasks)
        Toggle(state, R.string.p_widget_show_start_dates, R.string.start_date)
        Toggle(state, R.string.p_widget_show_places, R.string.places)
        SwitchPreferenceRow(
            title = kmpStringResource(Res.string.lists),
            checked = state.switch(R.string.p_widget_show_lists),
            onCheckedChange = { state.setSwitch(R.string.p_widget_show_lists, it) },
        )
        Toggle(state, R.string.p_widget_show_tags, R.string.tags)
    }
}

@Composable
private fun Header(title: Int) {
    SectionHeader(
        title = stringResource(title),
        modifier = Modifier.padding(horizontal = SettingsContentPadding),
    )
}

/** One slider for all the opacities, with the separate ones behind "advanced". */
@Composable
private fun OpacitySettings(state: WidgetSettingsState, showHeader: Boolean) {
    val header = state.number(R.string.p_widget_header_opacity, 100)
    val row = state.number(R.string.p_widget_opacity, 100)
    val footer = state.number(R.string.p_widget_footer_opacity, 100)
    var expanded by rememberSaveable { mutableStateOf(header != row || header != footer) }

    NumberSlider(
        value = maxOf(header, row, footer),
        onChange = {
            state.setNumber(R.string.p_widget_header_opacity, it)
            state.setNumber(R.string.p_widget_opacity, it)
            state.setNumber(R.string.p_widget_footer_opacity, it)
        },
    )
    if (!expanded) {
        TextButton(
            onClick = { expanded = true },
            modifier = Modifier.padding(horizontal = SettingsContentPadding),
        ) {
            Text(stringResource(R.string.preferences_advanced))
        }
        return
    }
    NumberSlider(
        title = stringResource(R.string.opacity_header),
        value = header,
        enabled = showHeader,
        onChange = { state.setNumber(R.string.p_widget_header_opacity, it) },
    )
    NumberSlider(
        title = stringResource(R.string.opacity_row),
        value = row,
        onChange = { state.setNumber(R.string.p_widget_opacity, it) },
    )
    NumberSlider(
        title = stringResource(R.string.opacity_footer),
        value = footer,
        onChange = { state.setNumber(R.string.p_widget_footer_opacity, it) },
    )
}

@Composable
private fun NumberSlider(
    value: Int,
    onChange: (Int) -> Unit,
    title: String? = null,
    range: IntRange = 0..100,
    step: Int = 5,
    enabled: Boolean = true,
) {
    var position by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Column(modifier = Modifier.padding(horizontal = SettingsContentPadding, vertical = 8.dp)) {
        title?.let { Text(text = it, style = MaterialTheme.typography.bodyLarge) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Slider(
                value = position,
                onValueChange = { position = it },
                onValueChangeFinished = { onChange(position.roundToInt()) },
                valueRange = range.first.toFloat()..range.last.toFloat(),
                steps = (range.last - range.first) / step - 1,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = position.roundToInt().toString(),
                modifier = Modifier.padding(start = SettingsContentPadding),
            )
        }
    }
}

@Composable
private fun Toggle(
    state: WidgetSettingsState,
    key: Int,
    title: Int,
    default: Boolean = true,
    enabled: Boolean = true,
) {
    SwitchPreferenceRow(
        title = stringResource(title),
        checked = state.switch(key, default),
        onCheckedChange = { state.setSwitch(key, it) },
        enabled = enabled,
    )
}

@Composable
private fun Choice(
    state: WidgetSettingsState,
    key: Int,
    title: Int,
    entries: Int,
    values: Int,
) {
    val labels = stringArrayResource(entries)
    val options = stringArrayResource(values)
    val selected = options.indexOf(state.choice(key))
    var showDialog by rememberSaveable { mutableStateOf(false) }

    PreferenceRow(
        title = stringResource(title),
        summary = labels.getOrNull(selected),
        onClick = { showDialog = true },
    )
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(stringResource(title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    labels.forEachIndexed { index, label ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    state.setChoice(key, options[index])
                                    showDialog = false
                                },
                        ) {
                            RadioButton(selected = index == selected, onClick = null)
                            Text(text = label, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

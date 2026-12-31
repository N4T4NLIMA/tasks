package com.todoroo.astrid.activity

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.injection.ThemedInjectingAppCompatActivity
import org.tasks.preferences.Preferences
import org.tasks.preferences.beast.listsLabel
import org.tasks.themes.TasksTheme
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import javax.inject.Inject

/** Order of the fields in the task edit screen. */
@AndroidEntryPoint
class BeastModePreferences : ThemedInjectingAppCompatActivity() {

    @Inject lateinit var preferences: Preferences
    private val order = mutableStateListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        order.addAll(constructOrderedControlList(preferences, this))
        val descriptions = buildDescriptionMap()
        setContent {
            TasksTheme(
                theme = tasksTheme.themeBase.index,
                primary = tasksTheme.themeColor.primaryColor,
            ) {
                Content(descriptions)
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun Content(descriptions: Map<String, String>) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {},
                    navigationIcon = {
                        IconButton(onClick = { finish() }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_outline_arrow_back_24px),
                                contentDescription = stringResource(R.string.back),
                            )
                        }
                    },
                    actions = {
                        TextButton(onClick = { resetToDefaults() }) {
                            Text(stringResource(R.string.EPr_beastMode_reset))
                        }
                    },
                )
            },
        ) { padding ->
            val listState = rememberLazyListState()
            val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
                order.add(to.index, order.removeAt(from.index))
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(order, key = { it }) { item ->
                    ReorderableItem(reorderableState, key = item) { dragging ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            tonalElevation = if (dragging) 6.dp else 1.dp,
                            shadowElevation = if (dragging) 6.dp else 0.dp,
                        ) {
                            ListItem(
                                headlineContent = { Text(remember(item) { descriptions[item].orEmpty() }) },
                                trailingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_outline_drag_handle_24px),
                                        contentDescription = null,
                                        modifier = Modifier.draggableHandle().padding(12.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    private fun resetToDefaults() {
        order.clear()
        order.addAll(resources.getStringArray(R.array.TEA_control_sets_prefs))
    }

    private fun buildDescriptionMap(): Map<String, String> {
        val keys = resources.getStringArray(R.array.TEA_control_sets_prefs)
        val labels = resources.getStringArray(R.array.TEA_control_sets_beast)
        val listKey = getString(R.string.TEA_ctrl_google_task_list)
        val result = HashMap<String, String>()
        var d = 0
        for (key in keys) {
            if (key == listKey) {
                result[key] = listsLabel()
            } else if (d < labels.size) {
                result[key] = labels[d++]
            }
        }
        return result
    }

    override fun finish() {
        val oldValue = preferences.getStringValue(R.string.p_beast_mode_order)
        val newValue = serialize(order)
        if (oldValue != newValue) {
            preferences.setString(R.string.p_beast_mode_order, newValue)
            setResult(RESULT_OK)
        }
        super.finish()
    }

    companion object {
        private const val SEPARATOR = ";"

        private fun serialize(items: List<String>) =
            items.joinToString("") { it + SEPARATOR }

        fun setDefaultOrder(preferences: Preferences, context: Context) {
            if (preferences.getStringValue(R.string.p_beast_mode_order) != null) {
                return
            }
            preferences.setString(
                R.string.p_beast_mode_order,
                serialize(constructOrderedControlList(preferences, context)),
            )
        }

        fun constructOrderedControlList(preferences: Preferences, context: Context): ArrayList<String> {
            val order = preferences.getStringValue(R.string.p_beast_mode_order)
            val defaults = context.resources.getStringArray(R.array.TEA_control_sets_prefs)
            if (order == null) {
                return ArrayList(defaults.toList())
            }
            val list = ArrayList(order.split(SEPARATOR).filter { it.isNotEmpty() })
            defaults.forEachIndexed { index, item ->
                if (!list.contains(item)) {
                    list.add(index, item)
                }
            }
            return list
        }
    }
}

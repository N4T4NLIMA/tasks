package com.todoroo.astrid.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import org.tasks.R
import org.tasks.filters.CaldavFilter
import org.tasks.filters.CustomFilter
import org.tasks.filters.Filter
import org.tasks.filters.PlaceFilter
import org.tasks.filters.TagFilter
import org.jetbrains.compose.resources.stringResource as kmpStringResource
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.board
import tasks.kmp.generated.resources.collapse_subtasks
import tasks.kmp.generated.resources.expand_subtasks
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior

enum class TaskListAction {
    BOARD,
    OPEN_MAP,
    SORT,
    LIST_SETTINGS,
    FILTER_SETTINGS,
    TAG_SETTINGS,
    PLACE_SETTINGS,
    RESCHEDULE_OVERDUE,
    CLEAR_COMPLETED,
    COLLAPSE_SUBTASKS,
    EXPAND_SUBTASKS,
    SHARE,
    SETTINGS,
}

private class MenuEntry(
    val action: TaskListAction,
    val title: String,
    /** entries with an icon are shown in the bar, the rest in the overflow menu */
    val icon: Int? = null,
    val enabled: Boolean = true,
)

@Composable
private fun menuEntries(
    filter: Filter,
    showBoard: Boolean,
    showSubtaskActions: Boolean,
): List<MenuEntry> = buildList {
    if (showBoard) {
        add(
            MenuEntry(
                TaskListAction.BOARD,
                kmpStringResource(Res.string.board),
                R.drawable.outline_view_kanban_24,
            )
        )
    }
    when (filter) {
        is CaldavFilter ->
            add(MenuEntry(TaskListAction.LIST_SETTINGS, stringResource(R.string.list_settings)))
        is CustomFilter ->
            add(MenuEntry(TaskListAction.FILTER_SETTINGS, stringResource(R.string.filter_settings)))
        is TagFilter ->
            add(MenuEntry(TaskListAction.TAG_SETTINGS, stringResource(R.string.tag_settings)))
        is PlaceFilter -> {
            add(
                MenuEntry(
                    TaskListAction.OPEN_MAP,
                    stringResource(R.string.open_map),
                    R.drawable.ic_map_24px,
                )
            )
            add(MenuEntry(TaskListAction.PLACE_SETTINGS, stringResource(R.string.place_settings)))
        }
        else -> {}
    }
    if (filter.isWritable) {
        add(MenuEntry(TaskListAction.RESCHEDULE_OVERDUE, stringResource(R.string.reschedule_overdue)))
        add(MenuEntry(TaskListAction.CLEAR_COMPLETED, stringResource(R.string.gtasks_GTA_clear_completed)))
    }
    if (showSubtaskActions) {
        add(MenuEntry(TaskListAction.COLLAPSE_SUBTASKS, kmpStringResource(Res.string.collapse_subtasks)))
        add(MenuEntry(TaskListAction.EXPAND_SUBTASKS, kmpStringResource(Res.string.expand_subtasks)))
    }
    add(MenuEntry(TaskListAction.SHARE, stringResource(R.string.share)))
    val sortable = filter.supportsSorting()
    add(
        MenuEntry(
            TaskListAction.SORT,
            stringResource(R.string.TLA_menu_sort),
            R.drawable.outline_swap_vert_24.takeIf { sortable },
            enabled = sortable,
        )
    )
    add(MenuEntry(TaskListAction.SETTINGS, stringResource(R.string.TLA_menu_settings)))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListTopBar(
    filter: Filter,
    subtitle: String?,
    showBoard: Boolean,
    showSubtaskActions: Boolean,
    topInset: Dp,
    scrollBehavior: TopAppBarScrollBehavior,
    onAction: (TaskListAction) -> Unit,
) {
    val (actions, overflow) =
        menuEntries(filter, showBoard, showSubtaskActions).partition { it.icon != null }
    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(top = topInset)
    ) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            scrollBehavior = scrollBehavior,
            colors = TopAppBarDefaults.topAppBarColors(
                scrolledContainerColor = MaterialTheme.colorScheme.surface,
            ),
            title = {
                Column {
                    Text(
                        text = filter.title.orEmpty(),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    subtitle?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            },
            actions = {
                actions.forEach { entry ->
                    IconButton(onClick = { onAction(entry.action) }) {
                        Icon(
                            painter = painterResource(entry.icon!!),
                            contentDescription = entry.title,
                        )
                    }
                }
                OverflowMenu(overflow, onAction)
            },
        )
    }
}

@Composable
private fun OverflowMenu(entries: List<MenuEntry>, onAction: (TaskListAction) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    IconButton(onClick = { expanded = true }) {
        Icon(
            painter = painterResource(R.drawable.ic_outline_more_vert_24px),
            contentDescription = null,
        )
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        entries.forEach { entry ->
            DropdownMenuItem(
                text = { Text(entry.title) },
                enabled = entry.enabled,
                onClick = {
                    expanded = false
                    onAction(entry.action)
                },
            )
        }
    }
}

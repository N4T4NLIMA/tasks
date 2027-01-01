package com.todoroo.astrid.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import org.tasks.R

/** [changesTasks] actions are not offered on read only lists */
enum class SelectionAction(
    val title: Int,
    val icon: Int,
    val inBar: Boolean,
    val changesTasks: Boolean,
) {
    TAGS(R.string.tags, R.drawable.ic_outline_label_24px, true, true),
    MOVE(R.string.move, R.drawable.ic_list_24px, true, true),
    RESCHEDULE(R.string.multi_select_reschedule, R.drawable.ic_outline_schedule_24px, true, true),
    PRIORITY(R.string.change_priority, R.drawable.ic_outline_flag_24px, true, false),
    SELECT_ALL(R.string.select_all, R.drawable.ic_select_all_24px, false, false),
    SHARE(R.string.share, R.drawable.ic_outline_send_24px, false, false),
    COPY(R.string.copy, R.drawable.ic_outline_file_copy_24px, false, true),
    DELETE(R.string.delete, R.drawable.ic_outline_delete_24px, false, true),
}

/** Replaces the top bar while tasks are selected */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListSelectionBar(
    count: Int,
    readOnly: Boolean,
    topInset: Dp,
    onClose: () -> Unit,
    onAction: (SelectionAction) -> Unit,
) {
    val (actions, overflow) = SelectionAction.entries
        .filterNot { readOnly && it.changesTasks }
        .partition { it.inBar }
    val color = MaterialTheme.colorScheme.surfaceContainerHigh
    Box(
        modifier = Modifier
            // touches must not reach what is underneath
            .clickable(interactionSource = null, indication = null) {}
            .background(color)
            .padding(top = topInset)
    ) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = TopAppBarDefaults.topAppBarColors(containerColor = color),
            navigationIcon = {
                IconButton(onClick = onClose) {
                    Icon(
                        painter = painterResource(R.drawable.ic_outline_arrow_back_24px),
                        contentDescription = stringResource(R.string.back),
                    )
                }
            },
            title = { Text(count.toString()) },
            actions = {
                actions.forEach { action ->
                    IconButton(onClick = { onAction(action) }) {
                        Icon(
                            painter = painterResource(action.icon),
                            contentDescription = stringResource(action.title),
                        )
                    }
                }
                var expanded by remember { mutableStateOf(false) }
                IconButton(onClick = { expanded = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_outline_more_vert_24px),
                        contentDescription = null,
                    )
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    overflow.forEach { action ->
                        DropdownMenuItem(
                            text = { Text(stringResource(action.title)) },
                            leadingIcon = {
                                Icon(painterResource(action.icon), contentDescription = null)
                            },
                            onClick = {
                                expanded = false
                                onAction(action)
                            },
                        )
                    }
                }
            },
        )
    }
}

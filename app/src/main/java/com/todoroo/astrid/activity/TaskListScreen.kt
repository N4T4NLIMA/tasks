package com.todoroo.astrid.activity

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.colorResource
import org.tasks.R
import org.tasks.board.isBoardSupported
import org.tasks.tasklist.TaskListContent
import org.tasks.tasklist.TaskListState
import org.tasks.tasklist.UiItem
import org.tasks.themes.TasksTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskListFragment.TaskListScreen(list: TaskListState) {
    val context = LocalContext.current
    val showBoard = remember { isBoardSupported(context) }
    val showSubtaskActions = remember {
        filter.supportsSubtasks() && !taskAdapter.supportsAstridSorting()
    }
    val dirtyColor = themeColor.primaryColor
    val layoutDirection = LocalLayoutDirection.current
    val bottomInset = insets.calculateBottomPadding()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    TasksTheme(
        theme = theme.themeBase.index,
        primary = theme.themeColor.primaryColor,
    ) {
        BackHandler(enabled = isActionModeActive) { finishActionMode() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = insets.calculateStartPadding(layoutDirection),
                    end = insets.calculateEndPadding(layoutDirection),
                ),
        ) {
            Column {
                TaskListTopBar(
                    filter = filter,
                    subtitle = subtitle,
                    showBoard = showBoard,
                    showSubtaskActions = showSubtaskActions,
                    topInset = insets.calculateTopPadding(),
                    scrollBehavior = scrollBehavior,
                    onAction = ::onToolbarAction,
                )
                TaskListContent(
                    state = list,
                    modifier = Modifier
                        .weight(1f)
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    onRefresh = ::onRefresh,
                    banner = { TaskListBanner() },
                    header = { section ->
                        taskRows.Header(
                            section = section,
                            filter = filter,
                            groupMode = list.groupMode,
                            onToggle = { listViewModel.toggleCollapsed(it) },
                            onReschedule = ::rescheduleOverdue,
                        )
                    },
                    task = { row ->
                        taskRows.Task(
                            state = list,
                            task = (row.item as UiItem.Task).task,
                            filter = filter,
                            dirtyColor = dirtyColor,
                            callbacks = this@TaskListScreen,
                        )
                    },
                )
            }
            // drawn over the top bar, so that the list doesn't move under a finger that is dragging
            if (isActionModeActive) {
                TaskListSelectionBar(
                    count = selectedCount,
                    readOnly = filter.isReadOnly,
                    topInset = insets.calculateTopPadding(),
                    onClose = ::finishActionMode,
                    onAction = ::onMultiSelectItem,
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(bottomInset)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.8f)),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomInset),
            ) {
                SnackbarHost(snackbarHost) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = colorResource(R.color.dialog_background),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        actionColor = Color(themeColor.primaryColor),
                    )
                }
                BottomBar()
            }
        }
        QuickAdd()
    }
}

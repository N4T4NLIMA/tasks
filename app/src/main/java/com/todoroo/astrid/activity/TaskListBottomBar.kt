package com.todoroo.astrid.activity

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.todoroo.astrid.activity.TaskListFragment.Companion.VOICE_RECOGNITION_REQUEST_CODE
import kotlinx.coroutines.launch
import org.tasks.R
import org.tasks.ShortcutManager
import org.tasks.caldav.BaseCaldavCalendarSettingsActivity
import org.tasks.compose.FilterSelectionActivity.Companion.launch
import org.tasks.compose.home.FloatingNavBar
import org.tasks.compose.home.NavDestination
import org.tasks.compose.quickadd.QuickAddSheet
import org.tasks.compose.quickadd.QuickAddStore
import org.tasks.data.getOrCreateAccountForNewList
import org.tasks.data.listSettingsClass
import org.tasks.extensions.Fragment.safeStartActivityForResult
import org.tasks.extensions.hideKeyboard
import org.tasks.filters.CaldavFilter
import org.tasks.filters.MyTasksFilter
import org.tasks.filters.TodayFilter
import org.tasks.resources.getString
import org.tasks.themes.TasksTheme
import timber.log.Timber

@Composable
internal fun TaskListFragment.BottomBar() {
    TasksTheme(
        theme = theme.themeBase.index,
        primary = themeColor.primaryColor,
    ) {
        // com o teclado aberto a barra some, para não subir junto com ele
        if (!hideBottomBar) FloatingNavBar(
            hasOverdue = hasOverdue,
            selected = when (filter) {
                is MyTasksFilter -> NavDestination.TASKS
                is TodayFilter -> NavDestination.TODAY
                else -> null
            },
            showAdd = filter.isWritable,
            onTasks = {
                lifecycleScope.launch { mainViewModel.setFilter(MyTasksFilter.create()) }
            },
            onToday = {
                lifecycleScope.launch { mainViewModel.setFilter(TodayFilter.create()) }
            },
            onSearch = { openSearch() },
            onBrowse = {
                activity?.hideKeyboard()
                onClickMenu()
            },
            onAdd = { createNewTask() },
            onVoice = if (device.voiceInputAvailable()) {
                { startVoiceInput() }
            } else {
                null
            },
        )
    }
}

@Composable
internal fun TaskListFragment.QuickAdd() {
    TasksTheme(
        theme = theme.themeBase.index,
        primary = themeColor.primaryColor,
    ) {
        QuickAddHost()
    }
}

@Composable
private fun TaskListFragment.QuickAddHost() {
    val initial = quickAddText ?: return
    val store = remember { QuickAddStore(taskCreator, caldavDao, tagDataDao) }
    QuickAddSheet(
        initialText = initial,
        store = store,
        voiceAvailable = device.voiceInputAvailable(),
        currentListName = (filter as? CaldavFilter)?.title,
        onDismiss = { quickAddText = null },
        onSave = { draft ->
            quickAddText = null
            lifecycleScope.launch {
                shortcutManager.reportShortcutUsed(ShortcutManager.SHORTCUT_NEW_TASK)
                val task = store.save(draft, filter)
                firebase.addTask("fab")
                taskAdapter.onTaskCreated(task.uuid)
                loadTaskListContent()
            }
        },
        onOpenEditor = { draft ->
            quickAddText = null
            lifecycleScope.launch {
                onTaskListItemClicked(store.unsaved(draft, filter))
                firebase.addTask("fab")
            }
        },
    )
}

internal fun TaskListFragment.openSearch() {
    lifecycleScope.launch {
        parentFragmentManager.fragments
            .filterIsInstance<TaskEditFragment>()
            .firstOrNull()
            ?.save(remove = false)
        mainViewModel.setTask(null)
        mainViewModel.openSearch()
    }
}

internal fun TaskListFragment.startVoiceInput() {
    safeStartActivityForResult(
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_create_prompt))
        },
        VOICE_RECOGNITION_REQUEST_CODE
    )
}

internal fun TaskListFragment.createNewTask() = lifecycleScope.launch {
    if (hasWritableList) {
        quickAddText = ""
    } else {
        Timber.e("createNewTask(): No writable list")
        val account = caldavDao.getOrCreateAccountForNewList()
        listSettingsRequest.launch(
            Intent(activity, account.listSettingsClass())
                .putExtra(BaseCaldavCalendarSettingsActivity.EXTRA_CALDAV_ACCOUNT, account)
        )
    }
}

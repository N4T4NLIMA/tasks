package com.todoroo.astrid.activity

import android.content.Intent
import android.view.MenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.app.ShareCompat
import androidx.lifecycle.lifecycleScope
import com.todoroo.astrid.activity.TaskListFragment.Companion.FRAG_TAG_DATE_TIME_PICKER
import com.todoroo.astrid.activity.TaskListFragment.Companion.FRAG_TAG_PRIORITY_PICKER
import com.todoroo.astrid.activity.TaskListFragment.Companion.REQUEST_TAG_TASKS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.tasks.R
import org.tasks.compose.FilterSelectionActivity.Companion.launch
import org.tasks.data.TaskContainer
import org.tasks.data.db.SuspendDbUtils.chunkedMap
import org.tasks.data.entity.Task
import org.tasks.data.fetchTasks
import org.tasks.data.sql.QueryTemplate
import org.tasks.dialogs.DateTimePicker.Companion.newDateTimePicker
import org.tasks.dialogs.PriorityPicker.Companion.newPriorityPicker
import org.tasks.filters.FilterImpl
import org.tasks.tags.TagPickerActivity

internal fun TaskListFragment.onMultiSelectItem(item: MenuItem): Boolean {
    val selected = taskAdapter.getSelected()
    return when (item.itemId) {
        R.id.edit_tags -> {
            logMultiSelect("edit_tags", selected.size)
            lifecycleScope.launch {
                val tags = tagDataDao.getTagSelections(selected)
                val intent = Intent(context, TagPickerActivity::class.java)
                intent.putExtra(TagPickerActivity.EXTRA_TASKS, selected)
                intent.putParcelableArrayListExtra(
                        TagPickerActivity.EXTRA_PARTIALLY_SELECTED,
                        ArrayList(tagDataDao.getByUuid(tags.first!!)))
                intent.putParcelableArrayListExtra(
                        TagPickerActivity.EXTRA_SELECTED, ArrayList(tagDataDao.getByUuid(tags.second!!)))
                startActivityForResult(intent, REQUEST_TAG_TASKS)
            }
            true
        }
        R.id.edit_priority -> {
            logMultiSelect("edit_priority", selected.size)
            lifecycleScope.launch {
                taskDao
                    .fetch(selected)
                    .filterNot { it.readOnly }
                    .takeIf { it.isNotEmpty() }
                    ?.let {
                        newPriorityPicker(it)
                            .show(parentFragmentManager, FRAG_TAG_PRIORITY_PICKER)
                    }
            }
            true
        }
        R.id.move_tasks -> {
            logMultiSelect("move", selected.size)
            lifecycleScope.launch {
                val singleFilter = taskMover.getSingleFilter(selected)
                listPickerLauncher.launch(
                    context = requireActivity(),
                    selectedFilter = singleFilter,
                    listsOnly = true,
                )
            }
            true
        }
        R.id.reschedule -> {
            logMultiSelect("reschedule", selected.size)
            lifecycleScope.launch {
                taskDao
                        .fetch(selected)
                        .filterNot { it.readOnly }
                        .takeIf { it.isNotEmpty() }
                        ?.let {
                            newDateTimePicker(
                                    preferences.getBoolean(R.string.p_auto_dismiss_datetime_list_screen, false),
                                    *it.toTypedArray())
                                    .show(parentFragmentManager, FRAG_TAG_DATE_TIME_PICKER)
                        }
            }
            finishActionMode()
            true
        }
        R.id.menu_select_all -> {
            logMultiSelect("select_all", selected.size)
            lifecycleScope.launch {
                val ids = withContext(Dispatchers.Default) {
                    taskDao.fetchTasks(listViewModel.queryPreferences(filter), filter)
                        .map(TaskContainer::id)
                }
                setSelected(ids)
            }
            true
        }
        R.id.menu_share -> {
            logMultiSelect("share", selected.size)
            lifecycleScope.launch {
                val tasks = withContext(Dispatchers.Default) {
                    val queryPreferences = listViewModel.queryPreferences(filter)
                    selected
                        .chunkedMap {
                            taskDao.fetchTasks(
                                queryPreferences,
                                FilterImpl(
                                    sql = QueryTemplate()
                                        .where(Task.ID.`in`(it))
                                        .toString()
                                )
                            )
                        }
                }
                send(tasks)
            }
            true
        }
        R.id.delete -> {
            logMultiSelect("delete", selected.size)
            dialogBuilder
                    .newDialog(R.string.delete_selected_tasks)
                    .setPositiveButton(
                            R.string.ok) { _, _ -> deleteSelectedItems(selected) }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            true
        }
        R.id.copy_tasks -> {
            logMultiSelect("copy", selected.size)
            dialogBuilder
                    .newDialog(R.string.copy_selected_tasks)
                    .setPositiveButton(
                            R.string.ok) { _, _ -> copySelectedItems(selected) }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            true
        }
        else -> false
    }
}

internal fun TaskListFragment.logMultiSelect(type: String, count: Int) {
    firebase.logEvent(
        R.string.event_multi_select,
        R.string.param_type to type,
        R.string.param_count to count,
    )
}

internal fun TaskListFragment.send(tasks: List<TaskContainer>) {
    val output = tasks.joinToString("\n") { t -> Task
        "${(if (t.isCompleted) "☑" else "☐").padStart(1 + t.indent * 3, ' ')} ${t.title}"
    }
    val intent = ShareCompat
        .IntentBuilder(requireContext())
        .setType("text/plain")
        .setSubject(filter.title)
        .setText(output)
        .createChooserIntent()
    startActivity(intent)
    finishActionMode()
}

internal fun TaskListFragment.deleteSelectedItems(tasks: List<Long>) = lifecycleScope.launch {
    finishActionMode()

    val result = withContext(NonCancellable) {
        listViewModel.markDeleted(tasks)
    }
    result.forEach {
        timerPlugin.stopTimer(it)
        taskAdapter.onTaskDeleted(it)
    }
    loadTaskListContent()
    if (tasks.contains(mainViewModel.state.value.task?.id)) {
        mainViewModel.setTask(null)
    }
    makeSnackbar(R.string.delete_multiple_tasks_confirmation, result.size.toString())?.show()
}

internal fun TaskListFragment.copySelectedItems(tasks: List<Long>) = lifecycleScope.launch {
    val duplicates = withContext(NonCancellable) {
        taskDuplicator.duplicate(tasks)
    }
    onTaskCreated(duplicates)
    setSelected(duplicates.map(Task::id))
    makeSnackbar(R.string.copy_multiple_tasks_confirmation, duplicates.size.toString())?.show()
}

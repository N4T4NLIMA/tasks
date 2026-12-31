package org.tasks.dialogs

import android.app.Dialog
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.tasks.R
import org.tasks.compose.edit.Priority
import org.tasks.data.TaskSaver
import org.tasks.data.dao.TaskDao
import org.tasks.data.entity.Task
import org.tasks.injection.ApplicationScope
import org.tasks.themes.Theme

@AndroidEntryPoint
class PriorityPicker : DialogFragment() {

    @Inject lateinit var dialogBuilder: DialogBuilder
    @Inject lateinit var theme: Theme
    @Inject lateinit var taskDao: TaskDao
    @Inject lateinit var taskSaver: TaskSaver
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope

    private val taskIds: LongArray
        get() = arguments?.getLongArray(EXTRA_TASKS) ?: longArrayOf()

    companion object {
        const val EXTRA_TASKS = "extra_tasks"

        fun newPriorityPicker(tasks: List<Task>): PriorityPicker {
            val bundle = Bundle()
            bundle.putLongArray(EXTRA_TASKS, tasks.map { it.id }.toLongArray())
            val fragment = PriorityPicker()
            fragment.arguments = bundle
            return fragment
        }
    }

    private val priorityPickerViewModel: PriorityPickerViewModel by viewModels()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        dialogBuilder
            .newDialog(R.string.change_priority)
            .setContent {
                DialogTheme(theme) {
                    Priority(
                        selected = priorityPickerViewModel.priority.collectAsStateWithLifecycle().value,
                        onClick = { priorityPickerViewModel.setPriority(it) },
                    )
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.ok) { _, _ -> changePriority() }
            .create()

    private fun changePriority() {
        val ids = taskIds.toList()
        val priority = priorityPickerViewModel.priority.value
        appScope.launch {
            taskDao
                .fetch(ids)
                .forEach {
                    taskSaver.save(it.copy(priority = priority), it)
                }
        }
        dismiss()
    }

}

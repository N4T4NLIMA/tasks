package org.tasks.dialogs

import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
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
        composeDialog(theme) {
            DialogCard(
                title = stringResource(R.string.change_priority),
                confirm = DialogAction(stringResource(R.string.ok), ::changePriority),
                dismiss = DialogAction(stringResource(R.string.cancel)) { dismiss() },
            ) {
                Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                    Priority(
                        selected = priorityPickerViewModel.priority.collectAsStateWithLifecycle().value,
                        onClick = { priorityPickerViewModel.setPriority(it) },
                    )
                }
            }
        }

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

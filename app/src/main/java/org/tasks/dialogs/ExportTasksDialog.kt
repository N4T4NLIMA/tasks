package org.tasks.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.tasks.R
import org.tasks.backup.TasksJsonExporter
import org.tasks.injection.ApplicationScope
import org.tasks.themes.Theme
import javax.inject.Inject

@AndroidEntryPoint
class ExportTasksDialog : DialogFragment() {
    @Inject lateinit var theme: Theme
    @Inject lateinit var tasksJsonExporter: TasksJsonExporter
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope

    /** Tasks already exported and total */
    private var progress by mutableStateOf(0 to 0)

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        isCancelable = false
        appScope.launch(Dispatchers.Main.immediate) {
            tasksJsonExporter.exportTasks(
                activity,
                TasksJsonExporter.ExportType.EXPORT_TYPE_MANUAL,
            ) { done, total -> progress = done to total }
            if (isAdded) {
                dismissAllowingStateLoss()
            }
        }

        return composeDialog(theme) {
            DialogCard(title = stringResource(R.string.backup_BAc_export)) {
                val (done, total) = progress
                Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                    LinearProgressIndicator(
                        progress = { if (total == 0) 0f else done.toFloat() / total },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "$done/$total",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(top = 8.dp),
                    )
                }
            }
        }
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)

        parentFragmentManager.setFragmentResult(REQUEST_KEY, Bundle.EMPTY)
    }

    companion object {
        const val REQUEST_KEY = "export_tasks_result"

        fun newExportTasksDialog() = ExportTasksDialog()
    }
}

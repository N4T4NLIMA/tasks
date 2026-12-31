/*
 * Copyright (c) 2012 Todoroo Inc
 *
 * See the file "LICENSE" for the full license governing this code.
 */
package com.todoroo.astrid.timers

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import org.tasks.R
import org.tasks.compose.edit.TimerRow
import org.tasks.data.entity.Task
import org.tasks.extensions.Context.is24HourFormat
import org.tasks.kmp.formatTime
import org.tasks.time.DateTimeUtils2.currentTimeMillis
import org.tasks.ui.TaskEditControlFragment
import javax.inject.Inject

/**
 * Control Set for managing repeats
 *
 * @author Tim Su <tim></tim>@todoroo.com>
 */
@AndroidEntryPoint
class TimerControlSet : TaskEditControlFragment() {
    @Inject lateinit var timerPlugin: TimerPlugin
    
    private fun timerClicked() {
        lifecycleScope.launch {
            if (timerActive()) {
                val task = stopTimer()
                viewModel.elapsedSeconds.value = task.elapsedSeconds
                viewModel.timerStarted.value = 0
            } else {
                val task = startTimer()
                viewModel.timerStarted.value = task.timerStart
            }
        }
    }

    @Composable
    override fun Content() {
        var showDialog by rememberSaveable { mutableStateOf(false) }
        val estimatedSeconds = viewModel.estimatedSeconds.collectAsStateWithLifecycle().value
        val elapsedSeconds = viewModel.elapsedSeconds.collectAsStateWithLifecycle().value
        TimerRow(
            started = viewModel.timerStarted.collectAsStateWithLifecycle().value,
            estimated = estimatedSeconds,
            elapsed = elapsedSeconds,
            timerClicked = this@TimerControlSet::timerClicked,
            onClick = { showDialog = true },
        )
        if (showDialog) {
            TimerDialog(
                initialEstimated = estimatedSeconds,
                initialElapsed = elapsedSeconds,
                onConfirm = { estimated, elapsed ->
                    viewModel.estimatedSeconds.value = estimated
                    viewModel.elapsedSeconds.value = elapsed
                    showDialog = false
                },
                onDismiss = { showDialog = false },
            )
        }
    }

    private fun timerActive() = viewModel.timerStarted.value > 0

    private suspend fun stopTimer(): Task {
        val model = viewModel.viewState.value.task
        timerPlugin.stopTimer(model)
        val elapsedTime = DateUtils.formatElapsedTime(model.elapsedSeconds.toLong())
        viewModel.addComment(String.format(
            "%s %s\n%s %s",  // $NON-NLS-1$
            getString(R.string.TEA_timer_comment_stopped),
            formatTime(currentTimeMillis(), requireContext().is24HourFormat),
            getString(R.string.TEA_timer_comment_spent),
            elapsedTime
        ),
            null)
        return model
    }

    private suspend fun startTimer(): Task {
        val model = viewModel.viewState.value.task
        timerPlugin.startTimer(model)
        viewModel.addComment(String.format(
            "%s %s",
            getString(R.string.TEA_timer_comment_started),
            formatTime(currentTimeMillis(), requireContext().is24HourFormat)
        ),
            null)
        return model
    }

    companion object {
        val TAG = R.string.TEA_ctrl_timer_pref
    }
}

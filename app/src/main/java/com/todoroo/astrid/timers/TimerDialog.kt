package com.todoroo.astrid.timers

import android.text.format.DateUtils
import android.widget.NumberPicker
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.tasks.R

/** Edits the estimated and elapsed time of a task, both in seconds. */
@Composable
fun TimerDialog(
    initialEstimated: Int,
    initialElapsed: Int,
    onConfirm: (estimated: Int, elapsed: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var estimated by rememberSaveable { mutableIntStateOf(initialEstimated) }
    var elapsed by rememberSaveable { mutableIntStateOf(initialElapsed) }
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column {
                DurationRow(R.string.TEA_estimatedDuration_label, estimated) { estimated = it }
                HorizontalDivider()
                DurationRow(R.string.TEA_elapsedDuration_label, elapsed) { elapsed = it }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(estimated, elapsed) }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun DurationRow(label: Int, seconds: Int, onChange: (Int) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { picking = true },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label))
        Text(
            if (seconds == 0) {
                stringResource(R.string.WID_dateButtonUnset)
            } else {
                DateUtils.formatElapsedTime(seconds.toLong())
            }
        )
    }
    if (picking) {
        DurationPickerDialog(
            seconds = seconds,
            onConfirm = {
                onChange(it)
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun DurationPickerDialog(
    seconds: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val hours = remember {
        NumberPicker(context).apply {
            minValue = 0
            maxValue = 999
            value = seconds / 3600
        }
    }
    val minutes = remember {
        NumberPicker(context).apply {
            minValue = 0
            maxValue = 59
            displayedValues = Array(60) { "%02d".format(it) }
            value = seconds / 60 % 60
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.DLG_hour_minutes)) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AndroidView(factory = { hours })
                Text(":", style = MaterialTheme.typography.headlineLarge)
                AndroidView(factory = { minutes })
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    // commits values typed with the keyboard
                    hours.clearFocus()
                    minutes.clearFocus()
                    onConfirm(hours.value * 3600 + minutes.value * 60)
                },
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

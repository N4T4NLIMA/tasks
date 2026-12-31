package org.tasks.compose.pickers

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.collections.immutable.ImmutableSet
import org.tasks.compose.CustomDialog
import org.tasks.compose.DialogRow
import org.tasks.compose.DialogTextButton
import org.tasks.compose.PlatformBackHandler
import org.tasks.compose.TasksAlertDialog
import org.tasks.data.entity.Alarm
import org.tasks.data.entity.Alarm.Companion.TYPE_DATE_TIME
import org.tasks.data.entity.Alarm.Companion.TYPE_GEO_ENTER
import org.tasks.data.entity.Alarm.Companion.TYPE_GEO_EXIT
import org.tasks.data.entity.Alarm.Companion.TYPE_RANDOM
import org.tasks.data.entity.Alarm.Companion.TYPE_REL_END
import org.tasks.data.entity.Alarm.Companion.TYPE_REL_START
import org.tasks.data.entity.Alarm.Companion.TYPE_SNOOZE
import org.tasks.data.entity.Alarm.Companion.whenStarted
import org.tasks.reminders.ReminderControlSetViewModel.ViewState
import org.tasks.time.ONE_DAY
import org.tasks.time.ONE_MINUTE
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.cancel
import tasks.kmp.generated.resources.ok
import tasks.kmp.generated.resources.pick_a_date_and_time
import tasks.kmp.generated.resources.randomly
import tasks.kmp.generated.resources.repeat_option_custom
import tasks.kmp.generated.resources.when_due
import tasks.kmp.generated.resources.when_overdue
import tasks.kmp.generated.resources.when_started

private val AlarmSaver = listSaver<Alarm, Long>(
    save = { listOf(it.id, it.task, it.time, it.type.toLong(), it.repeat.toLong(), it.interval) },
    restore = {
        Alarm(
            id = it[0],
            task = it[1],
            time = it[2],
            type = it[3].toInt(),
            repeat = it[4].toInt(),
            interval = it[5],
        )
    },
)

@Composable
fun AddRandomReminderDialog(
    alarm: Alarm?,
    updateAlarm: (Alarm) -> Unit,
    closeDialog: () -> Unit,
    cancelDialog: () -> Unit = closeDialog,
) {
    var workingCopy by rememberSaveable(stateSaver = AlarmSaver) {
        mutableStateOf(alarm ?: Alarm(time = 15 * ONE_MINUTE, type = TYPE_RANDOM))
    }

    PlatformBackHandler(enabled = true, onBack = cancelDialog)
    TasksAlertDialog(
        onDismissRequest = cancelDialog,
        text = {
            AddRandomReminder(
                alarm = workingCopy,
                updateAlarm = { workingCopy = it },
            )
        },
        confirmButton = {
            DialogTextButton(text = Res.string.ok, onClick = {
                val (amount, _) = timeToAmountAndUnit(workingCopy.time)
                if (amount > 0) {
                    updateAlarm(workingCopy)
                    closeDialog()
                }
            })
        },
        dismissButton = {
            DialogTextButton(text = Res.string.cancel, onClick = cancelDialog)
        },
    )
}

@Composable
fun AddCustomReminderDialog(
    alarm: Alarm?,
    updateAlarm: (Alarm) -> Unit,
    closeDialog: () -> Unit,
    cancelDialog: () -> Unit = closeDialog,
) {
    var workingCopy by rememberSaveable(stateSaver = AlarmSaver) {
        mutableStateOf(alarm ?: Alarm(time = -15 * ONE_MINUTE, type = TYPE_REL_END))
    }
    var showRecurringDialog by rememberSaveable { mutableStateOf(false) }
    var amountEntered by remember(showRecurringDialog) { mutableStateOf(true) }

    if (!showRecurringDialog) {
        PlatformBackHandler(enabled = true, onBack = cancelDialog)
        TasksAlertDialog(
            onDismissRequest = cancelDialog,
            text = {
                AddCustomReminder(
                    alarm = workingCopy,
                    updateAlarm = { workingCopy = it },
                    onAmountEnteredChange = { amountEntered = it },
                    showRecurring = { showRecurringDialog = true },
                )
            },
            confirmButton = {
                DialogTextButton(text = Res.string.ok, onClick = {
                    if (amountEntered) {
                        updateAlarm(workingCopy)
                        closeDialog()
                    }
                })
            },
            dismissButton = {
                DialogTextButton(text = Res.string.cancel, onClick = cancelDialog)
            },
        )
    }

    if (showRecurringDialog) {
        AddRepeatReminderDialog(
            alarm = workingCopy,
            updateAlarm = { workingCopy = it },
            closeDialog = { showRecurringDialog = false },
        )
    }
}

@Composable
fun AddRepeatReminderDialog(
    alarm: Alarm,
    updateAlarm: (Alarm) -> Unit,
    closeDialog: () -> Unit,
) {
    var workingCopy by rememberSaveable(stateSaver = AlarmSaver) {
        mutableStateOf(
            if (alarm.interval == 0L && alarm.repeat == 0) {
                alarm.copy(interval = 15 * ONE_MINUTE, repeat = 4)
            } else {
                alarm
            }
        )
    }

    PlatformBackHandler(enabled = true, onBack = closeDialog)
    TasksAlertDialog(
        onDismissRequest = closeDialog,
        text = {
            AddRecurringReminder(
                alarm = workingCopy,
                updateAlarm = { workingCopy = it },
            )
        },
        confirmButton = {
            DialogTextButton(text = Res.string.ok, onClick = {
                val (intervalAmount, _) = timeToAmountAndUnit(workingCopy.interval)
                if (intervalAmount > 0 && workingCopy.repeat > 0) {
                    updateAlarm(workingCopy)
                    closeDialog()
                }
            })
        },
        dismissButton = {
            DialogTextButton(text = Res.string.cancel, onClick = closeDialog)
        },
    )
}

private enum class AlarmChooserRoute { Random, DateTime, Custom, Skip }

private fun alarmChooserRoute(
    replace: Alarm?,
    existingAlarms: ImmutableSet<Alarm>,
    showRandom: Boolean,
    showDateTimePicker: Boolean,
): AlarmChooserRoute? {
    when (replace?.type) {
        TYPE_RANDOM -> return AlarmChooserRoute.Random
        TYPE_DATE_TIME -> return AlarmChooserRoute.DateTime
        TYPE_REL_START, TYPE_REL_END -> return AlarmChooserRoute.Custom
        TYPE_SNOOZE, TYPE_GEO_ENTER, TYPE_GEO_EXIT -> return AlarmChooserRoute.Skip
    }
    val hasWhenStarted = existingAlarms.any { it.type == TYPE_REL_START && it.time == 0L }
    val hasWhenDue = existingAlarms.any { it.type == TYPE_REL_END && it.time == 0L }
    val hasWhenOverdue = existingAlarms.any { it.type == TYPE_REL_END && it.time > 0 }
    return if (!showRandom && !showDateTimePicker && hasWhenStarted && hasWhenDue && hasWhenOverdue) {
        AlarmChooserRoute.Custom
    } else {
        null
    }
}

@Composable
fun AddAlarmDialog(
    viewState: ViewState,
    existingAlarms: ImmutableSet<Alarm>,
    addAlarm: (Alarm) -> Unit,
    addRandom: () -> Unit,
    addCustom: () -> Unit,
    pickDateAndTime: () -> Unit,
    dismiss: () -> Unit,
    showRandom: Boolean = true,
    showDateTimePicker: Boolean = true,
) {
    val route = if (viewState.showAddAlarm) {
        alarmChooserRoute(viewState.replace, existingAlarms, showRandom, showDateTimePicker)
    } else {
        null
    }
    LaunchedEffect(route) {
        when (route) {
            AlarmChooserRoute.Random -> addRandom()
            AlarmChooserRoute.DateTime -> pickDateAndTime()
            AlarmChooserRoute.Custom -> addCustom()
            AlarmChooserRoute.Skip -> Unit
            null -> return@LaunchedEffect
        }
        dismiss()
    }
    CustomDialog(visible = viewState.showAddAlarm && route == null, onDismiss = dismiss) {
        Column {
            if (existingAlarms.none { it.type == TYPE_REL_START && it.time == 0L }) {
                DialogRow(text = Res.string.when_started) {
                    addAlarm(whenStarted(0))
                    dismiss()
                }
            }
            if (existingAlarms.none { it.type == TYPE_REL_END && it.time == 0L }) {
                DialogRow(text = Res.string.when_due) {
                    addAlarm(Alarm.whenDue(0))
                    dismiss()
                }
            }
            if (existingAlarms.none { it.type == TYPE_REL_END && it.time == ONE_DAY }) {
                DialogRow(text = Res.string.when_overdue) {
                    addAlarm(Alarm.whenOverdue(0))
                    dismiss()
                }
            }
            if (showRandom) {
                DialogRow(text = Res.string.randomly) {
                    addRandom()
                    dismiss()
                }
            }
            if (showDateTimePicker) {
                DialogRow(text = Res.string.pick_a_date_and_time) {
                    pickDateAndTime()
                    dismiss()
                }
            }
            DialogRow(text = Res.string.repeat_option_custom) {
                addCustom()
                dismiss()
            }
        }
    }
}

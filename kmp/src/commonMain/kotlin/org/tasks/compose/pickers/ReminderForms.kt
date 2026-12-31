package org.tasks.compose.pickers

import org.tasks.themes.TasksIcons
import org.tasks.compose.components.SymbolIcon
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.tasks.compose.ClearButton
import org.tasks.data.entity.Alarm
import org.tasks.data.entity.Alarm.Companion.TYPE_REL_END
import org.tasks.data.entity.Alarm.Companion.TYPE_REL_START
import org.tasks.kmp.org.tasks.compose.ShowKeyboard
import org.tasks.reminders.repeatString
import org.tasks.time.ONE_DAY
import org.tasks.time.ONE_HOUR
import org.tasks.time.ONE_MINUTE
import org.tasks.time.ONE_WEEK
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.alarm_after
import tasks.kmp.generated.resources.alarm_before
import tasks.kmp.generated.resources.alarm_due
import tasks.kmp.generated.resources.alarm_start
import tasks.kmp.generated.resources.custom_notification
import tasks.kmp.generated.resources.randomly
import tasks.kmp.generated.resources.reminder_days
import tasks.kmp.generated.resources.reminder_hours
import tasks.kmp.generated.resources.reminder_minutes
import tasks.kmp.generated.resources.reminder_week
import tasks.kmp.generated.resources.repeat_option_does_not_repeat
import tasks.kmp.generated.resources.repeat_times
import tasks.kmp.generated.resources.repeats_every
import kotlin.math.abs

private val unitOptions = listOf(
    Res.plurals.reminder_minutes,
    Res.plurals.reminder_hours,
    Res.plurals.reminder_days,
    Res.plurals.reminder_week,
)

private fun unitIndexToMillis(unitIndex: Int): Long = when (unitIndex) {
    1 -> ONE_HOUR
    2 -> ONE_DAY
    3 -> ONE_WEEK
    else -> ONE_MINUTE
}

internal fun timeToAmountAndUnit(time: Long): Pair<Int, Int> {
    val absTime = abs(time)
    return when {
        absTime == 0L -> 0 to 0
        absTime % ONE_WEEK == 0L -> (absTime / ONE_WEEK).toInt() to 3
        absTime % ONE_DAY == 0L -> (absTime / ONE_DAY).toInt() to 2
        absTime % ONE_HOUR == 0L -> (absTime / ONE_HOUR).toInt() to 1
        else -> (absTime / ONE_MINUTE).toInt() to 0
    }
}

@Composable
fun AddRandomReminder(
    alarm: Alarm,
    updateAlarm: (Alarm) -> Unit,
) {
    val (_, initialUnit) = timeToAmountAndUnit(alarm.time)
    var selectedUnit by rememberSaveable { mutableStateOf(initialUnit) }
    val amount = if (alarm.time == 0L) 0 else (alarm.time / unitIndexToMillis(selectedUnit)).toInt()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
    ) {
        CenteredH6(text = stringResource(Res.string.randomly))
        val focusRequester = remember { FocusRequester() }
        OutlinedIntInput(
            value = amount,
            onValueChange = { newAmount ->
                val amt = newAmount ?: 0
                updateAlarm(alarm.copy(time = amt * unitIndexToMillis(selectedUnit)))
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
        )
        Spacer(modifier = Modifier.height(16.dp))
        unitOptions.forEachIndexed { index, option ->
            RadioRow(
                index = index,
                option = option,
                timeAmount = amount,
                unitIndex = selectedUnit,
                onUnitSelected = { newUnit ->
                    selectedUnit = newUnit
                    updateAlarm(alarm.copy(time = amount * unitIndexToMillis(newUnit)))
                }
            )
        }
        ShowKeyboard(true, focusRequester)
    }
}

@Composable
fun AddCustomReminder(
    alarm: Alarm,
    updateAlarm: (Alarm) -> Unit,
    showRecurring: () -> Unit,
    onAmountEnteredChange: (Boolean) -> Unit = {},
) {
    val (_, initialUnit) = timeToAmountAndUnit(alarm.time)
    var selectedUnit by rememberSaveable { mutableStateOf(initialUnit) }
    val amount =
        if (alarm.time == 0L) 0 else abs(alarm.time / unitIndexToMillis(selectedUnit)).toInt()

    var isBefore by rememberSaveable { mutableStateOf(alarm.time <= 0) }
    val isStart = alarm.type == TYPE_REL_START
    val sign = if (isBefore) -1 else 1

    val (_, initialIntervalUnit) = timeToAmountAndUnit(alarm.interval)
    val intervalAmount =
        if (alarm.interval == 0L) 0 else (alarm.interval / unitIndexToMillis(initialIntervalUnit)).toInt()

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
    ) {
        CenteredH6(text = stringResource(Res.string.custom_notification))
        val focusRequester = remember { FocusRequester() }
        OutlinedIntInput(
            value = amount,
            onValueChange = { newAmount ->
                onAmountEnteredChange(newAmount != null)
                val amt = newAmount ?: 0
                updateAlarm(alarm.copy(time = sign * amt * unitIndexToMillis(selectedUnit)))
            },
            minValue = 0,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
        )
        Spacer(modifier = Modifier.height(16.dp))
        unitOptions.forEachIndexed { index, option ->
            if (index == selectedUnit) {
                val optionString = pluralStringResource(option, amount)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedUnit = index
                            updateAlarm(alarm.copy(time = sign * amount * unitIndexToMillis(index)))
                        }
                ) {
                    RadioButton(
                        selected = true,
                        onClick = { },
                        modifier = Modifier.align(CenterVertically)
                    )
                    BodyText(
                        text = optionString,
                        modifier = Modifier.align(CenterVertically),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    OutlinedButton(
                        onClick = {
                            isBefore = !isBefore
                            val newSign = if (isBefore) -1 else 1
                            updateAlarm(alarm.copy(time = newSign * abs(alarm.time)))
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = OutlinedTextFieldDefaults.shape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.align(CenterVertically),
                    ) {
                        Text(
                            text = stringResource(
                                if (isBefore) Res.string.alarm_before else Res.string.alarm_after
                            ),
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    OutlinedButton(
                        onClick = {
                            val newType = if (isStart) TYPE_REL_END else TYPE_REL_START
                            updateAlarm(alarm.copy(type = newType))
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = OutlinedTextFieldDefaults.shape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.align(CenterVertically),
                    ) {
                        Text(
                            text = stringResource(
                                if (isStart) Res.string.alarm_start else Res.string.alarm_due
                            ),
                        )
                    }
                }
            } else {
                RadioRow(
                    index = index,
                    option = option,
                    timeAmount = amount,
                    unitIndex = selectedUnit,
                    onUnitSelected = { newUnit ->
                        selectedUnit = newUnit
                        updateAlarm(alarm.copy(time = sign * amount * unitIndexToMillis(newUnit)))
                    }
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), thickness = 1.dp)
        Row(modifier = Modifier
            .fillMaxWidth()
            .clickable { showRecurring() })
        {
            IconButton(onClick = showRecurring) {
                SymbolIcon(
                    name = TasksIcons.AUTORENEW,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(CenterVertically),
                )
            }
            val repeating = alarm.repeat > 0 && intervalAmount > 0
            val text = if (repeating) {
                repeatString(alarm.repeat, alarm.interval)
            } else {
                stringResource(Res.string.repeat_option_does_not_repeat)
            }
            BodyText(
                text = text,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .align(CenterVertically)
            )
            if (repeating) {
                ClearButton(onClick = {
                    updateAlarm(alarm.copy(repeat = 0, interval = 0))
                })
            }
        }
        ShowKeyboard(true, focusRequester)
    }
}

@Composable
fun AddRecurringReminder(
    alarm: Alarm,
    updateAlarm: (Alarm) -> Unit,
) {
    val (_, initialIntervalUnit) = timeToAmountAndUnit(alarm.interval)
    var selectedUnit by rememberSaveable { mutableStateOf(initialIntervalUnit) }
    val intervalAmount =
        if (alarm.interval == 0L) 0 else (alarm.interval / unitIndexToMillis(selectedUnit)).toInt()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
    ) {
        CenteredH6(text = stringResource(Res.string.repeats_every))
        val focusRequester = remember { FocusRequester() }
        OutlinedIntInput(
            value = intervalAmount,
            onValueChange = { newAmount ->
                val amt = newAmount ?: 0
                updateAlarm(alarm.copy(interval = amt * unitIndexToMillis(selectedUnit)))
            },
            modifier = Modifier.focusRequester(focusRequester),
        )
        Spacer(modifier = Modifier.height(16.dp))
        unitOptions.forEachIndexed { index, option ->
            RadioRow(
                index = index,
                option = option,
                timeAmount = intervalAmount,
                unitIndex = selectedUnit,
                onUnitSelected = { newUnit ->
                    selectedUnit = newUnit
                    updateAlarm(alarm.copy(interval = intervalAmount * unitIndexToMillis(newUnit)))
                }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedIntInput(
                value = alarm.repeat,
                onValueChange = { newRepeat ->
                    updateAlarm(alarm.copy(repeat = newRepeat ?: 0))
                },
                modifier = Modifier.weight(0.5f),
                autoSelect = false,
            )
            Spacer(modifier = Modifier.width(8.dp))
            BodyText(
                text = pluralStringResource(Res.plurals.repeat_times, alarm.repeat),
                modifier = Modifier
                    .weight(0.5f)
                    .align(CenterVertically)
            )
        }

        ShowKeyboard(true, focusRequester)
    }
}

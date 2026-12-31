package org.tasks.compose.pickers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.collections.immutable.persistentSetOf
import org.tasks.data.entity.Alarm
import org.tasks.data.entity.Alarm.Companion.TYPE_RANDOM
import org.tasks.data.entity.Alarm.Companion.TYPE_REL_END
import org.tasks.data.entity.Alarm.Companion.TYPE_REL_START
import org.tasks.previews.PREVIEW_NIGHT_MODE
import org.tasks.reminders.ReminderControlSetViewModel.ViewState
import org.tasks.themes.TasksTheme
import org.tasks.time.ONE_HOUR
import org.tasks.time.ONE_MINUTE

@Preview(showBackground = true, name = "Custom reminder, before due - Light")
@Preview(
    showBackground = true,
    uiMode = PREVIEW_NIGHT_MODE,
    name = "Custom reminder, before due - Dark",
)
@Composable
private fun AddCustomReminderBeforeDuePreview() = TasksTheme {
    AddCustomReminder(
        alarm = Alarm(time = -15 * ONE_HOUR, type = TYPE_REL_END),
        updateAlarm = {},
        showRecurring = {},
    )
}

@Preview(showBackground = true, name = "Custom reminder, singular unit")
@Composable
private fun AddCustomReminderSingularPreview() = TasksTheme {
    AddCustomReminder(
        alarm = Alarm(time = -ONE_MINUTE, type = TYPE_REL_END),
        updateAlarm = {},
        showRecurring = {},
    )
}

@Preview(showBackground = true, name = "Custom reminder, after due")
@Composable
private fun AddCustomReminderAfterDuePreview() = TasksTheme {
    AddCustomReminder(
        alarm = Alarm(time = 15 * ONE_HOUR, type = TYPE_REL_END),
        updateAlarm = {},
        showRecurring = {},
    )
}

@Preview(showBackground = true, name = "Custom reminder, before start")
@Composable
private fun AddCustomReminderBeforeStartPreview() = TasksTheme {
    AddCustomReminder(
        alarm = Alarm(time = -15 * ONE_HOUR, type = TYPE_REL_START),
        updateAlarm = {},
        showRecurring = {},
    )
}

@Preview(showBackground = true, name = "Custom reminder, after start")
@Composable
private fun AddCustomReminderAfterStartPreview() = TasksTheme {
    AddCustomReminder(
        alarm = Alarm(time = 15 * ONE_HOUR, type = TYPE_REL_START),
        updateAlarm = {},
        showRecurring = {},
    )
}

@Preview(showBackground = true, name = "Repeating reminder - Light")
@Preview(showBackground = true, uiMode = PREVIEW_NIGHT_MODE, name = "Repeating reminder - Dark")
@Composable
private fun AddRepeatingReminderPreview() = TasksTheme {
    AddRecurringReminder(
        alarm = Alarm(
            time = -15 * ONE_HOUR,
            type = TYPE_REL_END,
            interval = 15 * ONE_HOUR,
            repeat = 4,
        ),
        updateAlarm = {},
    )
}

@Preview(showBackground = true, name = "Repeating reminder, singular unit")
@Composable
private fun AddRepeatingReminderSingularPreview() = TasksTheme {
    AddRecurringReminder(
        alarm = Alarm(
            time = -ONE_MINUTE,
            type = TYPE_REL_END,
            interval = ONE_MINUTE,
            repeat = 1,
        ),
        updateAlarm = {},
    )
}

@Preview(showBackground = true, name = "Random reminder - Light")
@Preview(showBackground = true, uiMode = PREVIEW_NIGHT_MODE, name = "Random reminder - Dark")
@Composable
private fun AddRandomReminderPreview() = TasksTheme {
    AddRandomReminder(
        alarm = Alarm(time = 15 * ONE_HOUR, type = TYPE_RANDOM),
        updateAlarm = {},
    )
}

@Preview(showBackground = true, name = "Random reminder, singular unit")
@Composable
private fun AddRandomReminderSingularPreview() = TasksTheme {
    AddRandomReminder(
        alarm = Alarm(time = ONE_MINUTE, type = TYPE_RANDOM),
        updateAlarm = {},
    )
}

@Preview(showBackground = true, name = "Add alarm chooser - Light")
@Preview(showBackground = true, uiMode = PREVIEW_NIGHT_MODE, name = "Add alarm chooser - Dark")
@Composable
private fun AddAlarmDialogPreview() = TasksTheme {
    AddAlarmDialog(
        viewState = ViewState(showAddAlarm = true),
        existingAlarms = persistentSetOf(),
        addAlarm = {},
        addRandom = {},
        addCustom = {},
        pickDateAndTime = {},
        dismiss = {},
    )
}

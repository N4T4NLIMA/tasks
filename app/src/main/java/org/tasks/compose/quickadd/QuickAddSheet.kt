package org.tasks.compose.quickadd

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import org.tasks.R
import org.tasks.data.entity.Task
import org.tasks.quickadd.Priority
import org.tasks.quickadd.QuickAddParser
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CHIP_HEIGHT = 40.dp
private val CHIP_SHAPE = RoundedCornerShape(12.dp)
private const val DAILY = "FREQ=DAILY"
private const val WEEKLY = "FREQ=WEEKLY"
private const val MONTHLY = "FREQ=MONTHLY"
private const val YEARLY = "FREQ=YEARLY"

/**
 * Adição rápida com linguagem natural. O que o usuário escolhe nos botões vale mais do que o que
 * foi entendido do texto. Lembrete, local, subtarefa e "Mais opções" continuam no editor completo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    initialText: String,
    store: QuickAddStore,
    voiceAvailable: Boolean,
    currentListName: String?,
    onDismiss: () -> Unit,
    onSave: (QuickAddDraft) -> Unit,
    onOpenEditor: (QuickAddDraft) -> Unit,
) {
    val context = LocalContext.current
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length)))
    }
    var notes by rememberSaveable { mutableStateOf("") }
    var ignored by rememberSaveable { mutableStateOf(listOf<String>()) }
    var pickedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var pickedMinute by rememberSaveable { mutableStateOf<Int?>(null) }
    var pickedRule by rememberSaveable { mutableStateOf<String?>(null) }
    var pickedPriority by rememberSaveable { mutableStateOf<Int?>(null) }
    var pickedList by rememberSaveable { mutableStateOf<String?>(null) }
    var pickedTags by rememberSaveable { mutableStateOf(listOf<String>()) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    val lists by produceState(emptyList<org.tasks.filters.CaldavFilter>()) { value = store.lists() }
    val allTags by produceState(emptyList<String>()) { value = store.tags() }

    val parser = remember { QuickAddParser(dayFirst = Locale.getDefault().country != "US") }
    val now = LocalDateTime.now()
    val parsed = parser.parse(
        text = text.text,
        now = kotlinx.datetime.LocalDateTime(
            now.year, now.monthValue, now.dayOfMonth, now.hour, now.minute,
        ),
        lists = lists.map { it.title },
        ignored = ignored.toSet(),
    )

    val date = pickedDay?.let { LocalDate.ofEpochDay(it) }
        ?: parsed.date?.let { LocalDate.of(it.year, it.month.ordinal + 1, it.day) }
    val time = pickedMinute?.let { LocalTime.of(it / 60, it % 60) }
        ?: parsed.time?.let { LocalTime.of(it.hour, it.minute) }
    val rule = pickedRule ?: parsed.rrule
    val priority = pickedPriority ?: parsed.priority?.let {
        when (it) {
            Priority.HIGH -> Task.Priority.HIGH
            Priority.MEDIUM -> Task.Priority.MEDIUM
            Priority.LOW -> Task.Priority.LOW
            Priority.NONE -> Task.Priority.NONE
        }
    }
    val list = lists.firstOrNull { it.uuid == pickedList }
        ?: lists.firstOrNull { it.title == parsed.list }
    val tags = (pickedTags + parsed.tags).distinct()

    fun draft() = QuickAddDraft(
        title = parsed.title,
        notes = notes,
        date = date,
        time = time,
        rrule = rule,
        priority = priority,
        list = list,
        tags = tags,
    )

    fun save() {
        if (parsed.title.isNotBlank()) {
            onSave(draft())
        }
    }

    val voicePrompt = stringResource(R.string.voice_create_prompt)
    val voice = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.let {
                    val joined = "${text.text} $it".trim()
                    text = TextFieldValue(joined, TextRange(joined.length))
                }
        }
    }

    val highlight = SpanStyle(
        background = MaterialTheme.colorScheme.primaryContainer,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    val transformation = VisualTransformation { original ->
        val builder = AnnotatedString.Builder(original.text)
        parsed.tokens
            .filter { it.range.last < original.length }
            .forEach { builder.addStyle(highlight, it.range.first, it.range.last + 1) }
        TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }

    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
        ) {
            BasicTextField(
                value = text,
                onValueChange = { new ->
                    // tocar em um trecho destacado faz ele voltar a ser texto comum
                    val tapped = new.text == text.text &&
                            new.selection.collapsed &&
                            new.selection != text.selection
                    if (tapped) {
                        val at = new.selection.start
                        parsed.tokens
                            .firstOrNull { at > it.range.first && at <= it.range.last }
                            ?.let { ignored = ignored + new.text.substring(it.range) }
                    }
                    text = new
                },
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                visualTransformation = transformation,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send,
                ),
                keyboardActions = KeyboardActions(onSend = { save() }),
                decorationBox = { field ->
                    Box {
                        if (text.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.qs_title_hint),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                        field()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus),
            )
            BasicTextField(
                value = notes,
                onValueChange = { notes = it },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                decorationBox = { field ->
                    Box {
                        if (notes.isEmpty()) {
                            Text(
                                text = stringResource(R.string.qs_description),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                        field()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp),
            )
            // uma linha só: o restante aparece arrastando para o lado
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val today = LocalDate.now()
                MenuChip(
                    label = when (date) {
                        null -> stringResource(R.string.qs_date)
                        today -> stringResource(R.string.qs_today)
                        today.plusDays(1) -> stringResource(R.string.qs_tomorrow)
                        else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
                    },
                    selected = date != null,
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_outline_event_24px),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                ) { close ->
                    Item(R.string.qs_today) { pickedDay = today.toEpochDay(); close() }
                    Item(R.string.qs_tomorrow) { pickedDay = today.plusDays(1).toEpochDay(); close() }
                    Item(R.string.qs_next_week) { pickedDay = today.plusWeeks(1).toEpochDay(); close() }
                    Item(R.string.qs_pick) { showDatePicker = true; close() }
                }
                FilterChip(
                    modifier = Modifier.height(CHIP_HEIGHT),
                    shape = CHIP_SHAPE,
                    selected = time != null,
                    onClick = { showTimePicker = true },
                    label = {
                        Text(
                            time
                                ?.format(
                                    DateTimeFormatter.ofPattern(
                                        if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
                                    )
                                )
                                ?: stringResource(R.string.qs_time)
                        )
                    },
                )
                MenuChip(
                    label = stringResource(
                        when (rule) {
                            null -> R.string.qs_repeat
                            DAILY -> R.string.qs_daily
                            WEEKLY -> R.string.qs_weekly
                            MONTHLY -> R.string.qs_monthly
                            YEARLY -> R.string.qs_yearly
                            else -> R.string.qs_custom
                        }
                    ),
                    selected = rule != null,
                ) { close ->
                    Item(R.string.qs_daily) { pickedRule = DAILY; close() }
                    Item(R.string.qs_weekly) { pickedRule = WEEKLY; close() }
                    Item(R.string.qs_monthly) { pickedRule = MONTHLY; close() }
                    Item(R.string.qs_yearly) { pickedRule = YEARLY; close() }
                }
                MenuChip(
                    label = stringResource(
                        when (priority) {
                            Task.Priority.HIGH -> R.string.qs_high
                            Task.Priority.MEDIUM -> R.string.qs_medium
                            Task.Priority.LOW -> R.string.qs_low
                            Task.Priority.NONE -> R.string.qs_none
                            else -> R.string.qs_priority
                        }
                    ),
                    selected = priority != null,
                    icon = {
                        Dot(
                            when (priority) {
                                Task.Priority.HIGH -> Color(0xFFF44336)
                                Task.Priority.MEDIUM -> Color(0xFFFFB300)
                                Task.Priority.LOW -> Color(0xFF42A5F5)
                                else -> Color.Gray
                            }
                        )
                    },
                ) { close ->
                    Item(R.string.qs_high) { pickedPriority = Task.Priority.HIGH; close() }
                    Item(R.string.qs_medium) { pickedPriority = Task.Priority.MEDIUM; close() }
                    Item(R.string.qs_low) { pickedPriority = Task.Priority.LOW; close() }
                    Item(R.string.qs_none) { pickedPriority = Task.Priority.NONE; close() }
                }
                MenuChip(
                    label = if (tags.isEmpty()) {
                        stringResource(R.string.qs_tags)
                    } else {
                        tags.joinToString()
                    },
                    selected = tags.isNotEmpty(),
                ) { _ ->
                    allTags.forEach { tag ->
                        DropdownMenuItem(
                            text = { Text(if (tag in pickedTags) "✓ $tag" else tag) },
                            onClick = {
                                pickedTags =
                                    if (tag in pickedTags) pickedTags - tag else pickedTags + tag
                            },
                        )
                    }
                }
                listOf(
                    R.string.qs_reminder,
                    R.string.qs_location,
                    R.string.qs_subtask,
                    R.string.qs_more,
                ).forEach { label ->
                    FilterChip(
                        modifier = Modifier.height(CHIP_HEIGHT),
                        shape = CHIP_SHAPE,
                        selected = false,
                        onClick = { onOpenEditor(draft()) },
                        label = { Text(stringResource(label)) },
                    )
                }
            }
            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    var open by remember { mutableStateOf(false) }
                    TextButton(onClick = { open = true }) {
                        Dot(list?.tint?.takeIf { it != 0 }?.let { Color(it) } ?: Color.Gray)
                        Text(
                            text = (list?.title ?: currentListName
                                ?: stringResource(R.string.qs_default)) + "  ▾",
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        lists.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.title) },
                                onClick = {
                                    pickedList = item.uuid
                                    open = false
                                },
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (voiceAvailable) {
                    IconButton(
                        onClick = {
                            voice.launch(
                                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                    .putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                                    )
                                    .putExtra(RecognizerIntent.EXTRA_PROMPT, voicePrompt)
                            )
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_outline_mic_none_24px),
                            contentDescription = stringResource(R.string.qs_speak),
                        )
                    }
                }
                FilledIconButton(onClick = { save() }, enabled = parsed.title.isNotBlank()) {
                    Icon(
                        painter = painterResource(R.drawable.ic_outline_send_24px),
                        contentDescription = stringResource(R.string.qs_save),
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (date ?: LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        pickedDay = Instant.ofEpochMilli(it)
                            .atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                    }
                    showDatePicker = false
                }) { Text(stringResource(android.R.string.ok)) }
            },
        ) {
            DatePicker(state = state)
        }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = time?.hour ?: 9,
            initialMinute = time?.minute ?: 0,
            is24Hour = DateFormat.is24HourFormat(context),
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickedMinute = state.hour * 60 + state.minute
                    showTimePicker = false
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
            text = { TimePicker(state = state) },
        )
    }
}

@Composable
private fun MenuChip(
    label: String,
    selected: Boolean,
    icon: (@Composable () -> Unit)? = null,
    items: @Composable (close: () -> Unit) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            modifier = Modifier.height(CHIP_HEIGHT),
            shape = CHIP_SHAPE,
            selected = selected,
            onClick = { open = true },
            leadingIcon = icon,
            label = { Text(label, maxLines = 1) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            items { open = false }
        }
    }
}

@Composable
private fun Dot(color: Color) {
    Box(Modifier.size(14.dp).background(color, CircleShape))
}

@Composable
private fun Item(label: Int, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = onClick)
}

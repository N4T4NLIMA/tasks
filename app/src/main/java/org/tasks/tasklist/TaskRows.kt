package org.tasks.tasklist

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.material.color.MaterialColors
import com.todoroo.astrid.core.SortHelper
import com.todoroo.astrid.core.SortHelper.SORT_DUE
import com.todoroo.astrid.core.SortHelper.SORT_LIST
import com.todoroo.astrid.core.SortHelper.SORT_START
import dagger.hilt.android.qualifiers.ActivityContext
import org.tasks.R
import org.tasks.data.INDENT_STEP_DP
import org.tasks.data.TaskContainer
import org.tasks.data.isOverdue
import org.tasks.dialogs.Linkify
import org.tasks.filters.Filter
import org.tasks.kmp.org.tasks.time.DateFormatter
import org.tasks.markdown.MarkdownProvider
import org.tasks.preferences.Preferences
import org.tasks.preferences.ResourceResolver
import org.tasks.themes.ColorProvider
import org.tasks.time.DateTimeUtils2.currentTimeMillis
import org.tasks.time.startOfDay
import org.tasks.ui.CheckBoxProvider
import org.tasks.ui.CheckBoxProvider.Companion.getCheckboxRes
import org.tasks.ui.ChipProvider
import javax.inject.Inject
import kotlin.math.max

interface TaskRowCallbacks {
    fun onCompletedTask(task: TaskContainer, newState: Boolean)
    fun onLinkClicked(task: TaskContainer, url: String): Boolean
    fun onClick(task: TaskContainer)
    fun onClick(filter: Filter)
    fun toggleSubtasks(task: Long, collapsed: Boolean)
    fun onLongPress(task: TaskContainer): Boolean
    fun onChangeDueDate(task: TaskContainer)
}

/** Draws the task and header rows with the appearance settings */
class TaskRows @Inject constructor(
    @param:ActivityContext private val context: Context,
    private val preferences: Preferences,
    private val chipProvider: ChipProvider,
    private val colorProvider: ColorProvider,
    private val linkify: Linkify,
) {
    private val style = preferences.fontSize.let { fontSize ->
        TaskRowStyle(
            titleSize = fontSize.sp,
            detailSize = max(10, fontSize - 3).sp,
            rowPadding = preferences.getInt(R.string.p_rowPadding, 16).dp,
            fullTitle = preferences.getBoolean(R.string.p_fullTaskTitle, false),
            fullDescription = preferences.getBoolean(R.string.p_show_full_description, false),
            showDescription = preferences.getBoolean(R.string.p_show_description, true),
            background = Color(ResourceResolver.getData(context, android.R.attr.colorBackground)),
            selectedColor = Color(
                ResourceResolver.getData(context, androidx.appcompat.R.attr.colorControlHighlight)
            ),
            overdueColor = Color(context.getColor(R.color.overdue)),
        )
    }
    private val markdown =
        MarkdownProvider(context, preferences).markdown(R.string.p_linkify_task_list)
    private val linksEnabled =
        markdown.enabled || preferences.getBoolean(R.string.p_linkify_task_list, false)
    private val alwaysDisplayFullDate = preferences.alwaysDisplayFullDate

    lateinit var dateFormatter: DateFormatter

    @Composable
    fun Task(
        state: TaskListState,
        task: TaskContainer,
        filter: Filter,
        dirtyColor: Int,
        callbacks: TaskRowCallbacks,
    ) {
        val revision = state.revision
        val sortMode = state.groupMode
        val dirty = state.dirtyTaskIds.contains(task.id)
        val model = remember(task, revision, filter, sortMode, dirty) {
            TaskRowModel(
                task = task,
                filter = filter,
                sortByStartDate = sortMode == SORT_START,
                sortByList = sortMode == SORT_LIST,
                dueDate = dueDateText(task, sortMode == SORT_DUE),
                overdue = task.hasDueDate() && task.task.isOverdue,
                dirtyColor = dirtyColor.takeIf { dirty },
            )
        }
        val dragged = state.dragged?.id == task.id
        val squareCheckBox = remember { CheckBoxProvider.isSquare(context) }
        TaskListRow(
            model = model,
            style = style,
            indent = if (dragged) state.dragIndent else task.indent,
            indentStep = INDENT_STEP_DP.dp,
            highlighted = dragged || state.isSelected(task),
            checkBox = task.task.getCheckboxRes(squareCheckBox),
            checkBoxColor = Color(colorProvider.getPriorityColor(task.task.priority)),
            textBinder = if (linksEnabled) textBinder(task, callbacks) else null,
            preferences = preferences,
            chipProvider = chipProvider,
            dateFormatter = dateFormatter,
            callbacks = callbacks,
            onClick = { callbacks.onClick(task) },
            onLongClick = { callbacks.onLongPress(task) },
        )
    }

    @Composable
    fun Header(
        section: AdapterSection,
        filter: Filter,
        groupMode: Int,
        onToggle: (Long) -> Unit,
        onReschedule: () -> Unit,
    ) {
        // filters without sorting have no headers, nothing is drawn
        val title = section.header.takeIf { filter.supportsSorting() } ?: return
        val overdue = groupMode == SortHelper.SORT_DUE &&
                section.value == SectionedDataSource.HEADER_OVERDUE
        val accent =
            MaterialColors.getColor(context, androidx.appcompat.R.attr.colorPrimary, 0)
        SectionHeaderRow(
            title = title,
            titleColor = Color(
                if (overdue) {
                    context.getColor(R.color.overdue)
                } else {
                    section.headerColor(context, groupMode, accent)
                }
            ),
            count = section.count,
            collapsed = section.collapsed,
            showReschedule = overdue && filter.isWritable,
            onClick = { onToggle(section.value) },
            onReschedule = onReschedule,
        )
    }

    private fun dueDateText(task: TaskContainer, sortByDueDate: Boolean): String? = when {
        !task.hasDueDate() -> null
        sortByDueDate && (task.sortGroup ?: 0) >= currentTimeMillis().startOfDay() ->
            if (task.hasDueTime()) dateFormatter.time(task.dueDate) else null
        else -> dateFormatter.relativeDateTime(
            task.dueDate,
            alwaysDisplayFullDate = alwaysDisplayFullDate
        )
    }

    private fun textBinder(task: TaskContainer, callbacks: TaskRowCallbacks): TextBinder =
        { textView, text ->
            markdown.setMarkdown(textView, text)
            if (!markdown.enabled) {
                Linkify.safeLinkify(textView)
            }
            linkify.setMovementMethod(
                textView,
                linkClickHandler = { url -> callbacks.onLinkClicked(task, url) },
                rowClickHandler = { callbacks.onClick(task) }
            )
            textView.setOnLongClickListener { callbacks.onLongPress(task) }
        }
}

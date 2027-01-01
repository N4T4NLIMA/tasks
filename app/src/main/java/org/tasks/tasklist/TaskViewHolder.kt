package org.tasks.tasklist

import android.app.Activity
import android.util.DisplayMetrics
import android.view.ViewGroup
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.recyclerview.widget.RecyclerView
import com.todoroo.astrid.core.SortHelper.SORT_DUE
import com.todoroo.astrid.core.SortHelper.SORT_LIST
import com.todoroo.astrid.core.SortHelper.SORT_START
import org.tasks.R
import org.tasks.compose.chips.LocalQuietChips
import org.tasks.data.INDENT_STEP_DP
import org.tasks.data.TaskContainer
import org.tasks.data.isOverdue
import org.tasks.dialogs.Linkify
import org.tasks.filters.Filter
import org.tasks.kmp.org.tasks.time.DateFormatter
import org.tasks.markdown.Markdown
import org.tasks.preferences.Preferences
import org.tasks.themes.ColorProvider
import org.tasks.themes.TasksTheme
import org.tasks.themes.Theme
import org.tasks.time.DateTimeUtils2.currentTimeMillis
import org.tasks.time.startOfDay
import org.tasks.ui.CheckBoxProvider
import org.tasks.ui.CheckBoxProvider.Companion.getCheckboxRes
import org.tasks.ui.ChipProvider
import kotlin.math.roundToInt

class TaskViewHolder internal constructor(
    context: Activity,
    view: ComposeView,
    private val preferences: Preferences,
    private val chipProvider: ChipProvider,
    private val colorProvider: ColorProvider,
    private val style: TaskRowStyle,
    private val callback: ViewHolderCallbacks,
    private val metrics: DisplayMetrics,
    private val linkify: Linkify,
    private val markdown: Markdown,
    private val theme: Theme,
    private val dateFormatter: DateFormatter,
) : RecyclerView.ViewHolder(view) {
    private val alwaysDisplayFullDate: Boolean = preferences.alwaysDisplayFullDate
    private val squareCheckBox = CheckBoxProvider.isSquare(context)
    private val linksEnabled =
        markdown.enabled || preferences.getBoolean(R.string.p_linkify_task_list, false)

    // a new model is published on every bind, the task itself is mutable
    private var model by mutableStateOf<TaskRowModel?>(null, neverEqualPolicy())

    lateinit var task: TaskContainer

    var indent by mutableIntStateOf(0)

    var selected by mutableStateOf(false)

    var moving by mutableStateOf(false)

    var minIndent = 0
        set(value) {
            field = value
            if (task.targetIndent < value) {
                task.targetIndent = value
            }
        }

    var maxIndent = 0
        set(value) {
            field = value
            if (task.targetIndent > value) {
                task.targetIndent = value
            }
        }

    val shiftSize: Float
        get() = INDENT_STEP_DP * metrics.density

    fun bindView(task: TaskContainer, filter: Filter, sortMode: Int, isDirty: Boolean = false, dirtyColor: Int = 0) {
        this.task = task
        indent = task.indent
        model = TaskRowModel(
            task = task,
            filter = filter,
            sortByStartDate = sortMode == SORT_START,
            sortByList = sortMode == SORT_LIST,
            dueDate = dueDateText(sortMode == SORT_DUE),
            overdue = task.hasDueDate() && task.task.isOverdue,
            dirtyColor = dirtyColor.takeIf { isDirty },
        )
    }

    private fun dueDateText(sortByDueDate: Boolean): String? = when {
        !task.hasDueDate() -> null
        sortByDueDate && (task.sortGroup ?: 0) >= currentTimeMillis().startOfDay() ->
            if (task.hasDueTime()) dateFormatter.time(task.dueDate) else null
        else -> dateFormatter.relativeDateTime(
            task.dueDate,
            alwaysDisplayFullDate = alwaysDisplayFullDate
        )
    }

    private val textBinder: TextBinder = { textView, text ->
        markdown.setMarkdown(textView, text)
        if (!markdown.enabled) {
            Linkify.safeLinkify(textView)
        }
        linkify.setMovementMethod(
            textView,
            linkClickHandler = { url -> callback.onLinkClicked(this, url) },
            rowClickHandler = { callback.onClick(this) }
        )
        textView.setOnLongClickListener { callback.onLongPress(this) }
    }

    interface ViewHolderCallbacks {
        fun onCompletedTask(task: TaskContainer, newState: Boolean)
        fun onLinkClicked(vh: TaskViewHolder, url: String): Boolean
        fun onClick(taskViewHolder: TaskViewHolder)
        fun onClick(filter: Filter)
        fun toggleSubtasks(task: Long, collapsed: Boolean)
        fun onLongPress(taskViewHolder: TaskViewHolder): Boolean
        fun onChangeDueDate(task: TaskContainer)
    }

    init {
        view.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        view.setContent {
            TasksTheme(
                theme = theme.themeBase.index,
                primary = theme.themeColor.primaryColor,
            ) {
                CompositionLocalProvider(LocalQuietChips provides true) {
                    val model = model ?: return@CompositionLocalProvider
                    key(model.task.id) {
                        TaskListRow(
                            model = model,
                            style = style,
                            indent = indent,
                            indentStep = INDENT_STEP_DP.dp,
                            highlighted = selected || moving,
                            checkBox = model.task.task.getCheckboxRes(squareCheckBox),
                            checkBoxColor = Color(
                                colorProvider.getPriorityColor(model.task.task.priority)
                            ),
                            textBinder = textBinder.takeIf { linksEnabled },
                            preferences = preferences,
                            chipProvider = chipProvider,
                            dateFormatter = dateFormatter,
                            callbacks = callback,
                            onClick = { callback.onClick(this@TaskViewHolder) },
                            onLongClick = { callback.onLongPress(this@TaskViewHolder) },
                        )
                    }
                }
            }
        }
    }
}

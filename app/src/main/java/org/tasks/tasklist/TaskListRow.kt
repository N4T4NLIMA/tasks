package org.tasks.tasklist

import android.text.TextUtils
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.tasks.R
import org.tasks.compose.StartDateChip
import org.tasks.compose.chips.ChipGroup
import org.tasks.compose.chips.FilterChip
import org.tasks.compose.chips.SubtaskChip
import org.tasks.data.TaskContainer
import org.tasks.data.hasNotes
import org.tasks.data.isHidden
import org.tasks.filters.CaldavFilter
import org.tasks.filters.Filter
import org.tasks.filters.PlaceFilter
import org.tasks.filters.TagFilter
import org.tasks.kmp.org.tasks.time.DateFormatter
import org.tasks.preferences.Preferences
import org.tasks.themes.TasksIcons
import org.tasks.time.startOfDay
import org.tasks.ui.ChipProvider

/** Everything a row shows that doesn't change while it is bound */
class TaskRowModel(
    val task: TaskContainer,
    val filter: Filter,
    val sortByStartDate: Boolean,
    val sortByList: Boolean,
    val dueDate: String?,
    val overdue: Boolean,
    val dirtyColor: Int?,
)

/** Appearance settings shared by all rows */
class TaskRowStyle(
    val titleSize: TextUnit,
    val detailSize: TextUnit,
    val rowPadding: Dp,
    val fullTitle: Boolean,
    val fullDescription: Boolean,
    val showDescription: Boolean,
    val background: Color,
    val selectedColor: Color,
    val overdueColor: Color,
)

/** Markdown and links need a [TextView]; [bind] fills it */
typealias TextBinder = (TextView, String?) -> Unit

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskListRow(
    model: TaskRowModel,
    style: TaskRowStyle,
    indent: Int,
    indentStep: Dp,
    highlighted: Boolean,
    checkBox: Int,
    checkBoxColor: Color,
    textBinder: TextBinder?,
    preferences: Preferences,
    chipProvider: ChipProvider,
    dateFormatter: DateFormatter,
    callbacks: TaskViewHolder.ViewHolderCallbacks,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val task = model.task
    val filter = model.filter
    val dimmed = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .padding(start = indentStep * indent)
            .fillMaxWidth()
            .background(style.background)
            .background(if (highlighted) style.selectedColor else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .drawBehind {
                model.dirtyColor?.let {
                    val width = 3.dp.toPx()
                    drawRect(
                        color = Color(it),
                        topLeft = Offset(size.width - width, 0f),
                        size = Size(width, size.height),
                    )
                }
            },
    ) {
        Icon(
            painter = painterResource(checkBox),
            contentDescription = null,
            tint = checkBoxColor,
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false),
                    onClick = { callbacks.onCompletedTask(task, !task.isCompleted) },
                )
                .padding(horizontal = 16.dp, vertical = style.rowPadding)
                .size(24.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(modifier = Modifier.padding(end = 8.dp)) {
                val titleColor =
                    if (task.isCompleted || task.task.isHidden) dimmed
                    else MaterialTheme.colorScheme.onSurface
                TaskText(
                    text = task.title,
                    size = style.titleSize,
                    color = titleColor,
                    maxLines = if (style.fullTitle) Int.MAX_VALUE else 1,
                    strikethrough = task.isCompleted,
                    textBinder = textBinder,
                    modifier = Modifier
                        .weight(1f)
                        .alignByBaseline()
                        .padding(top = style.rowPadding, end = 8.dp),
                )
                model.dueDate?.let {
                    Text(
                        text = it,
                        fontSize = style.detailSize,
                        maxLines = 1,
                        color = if (model.overdue) {
                            style.overdueColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .alignByBaseline()
                            .clickable { callbacks.onChangeDueDate(task) }
                            .padding(horizontal = 8.dp)
                            .padding(top = style.rowPadding),
                    )
                }
            }
            if (style.showDescription && task.task.hasNotes()) {
                TaskText(
                    text = task.notes,
                    size = style.detailSize,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (style.fullDescription) Int.MAX_VALUE else 2,
                    textBinder = textBinder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, end = 16.dp),
                )
            }
            Box(modifier = Modifier.padding(top = 4.dp)) {
                val children = task.children
                val chipCount = task.chipCount
                val collapsed = task.isCollapsed
                val isHidden = task.task.isHidden
                val sortGroup = task.sortGroup
                val startDate = task.task.hideUntil
                val place = task.location?.place
                val list = task.caldav
                val tagsString = task.tagsString
                val sortByStartDate = model.sortByStartDate
                val sortByList = model.sortByList
                val appearance = preferences.getIntegerFromString(R.string.p_chip_appearance, 0)
                val showText = appearance != 2
                val showIcon = appearance != 1
                ChipGroup(
                    modifier = Modifier.padding(
                        end = 16.dp,
                        bottom = style.rowPadding
                    )
                ) {
                    if (children > 0 && remember { preferences.showSubtaskChip }) {
                        SubtaskChip(
                            collapsed = collapsed,
                            children = chipCount,
                            onClick = { callbacks.toggleSubtasks(task.id, !task.isCollapsed) }
                        )
                    }
                    if (
                        isHidden &&
                        remember { preferences.showStartDateChip } &&
                        startDate != task.dueDate &&
                        startDate != task.dueDate.startOfDay()
                    ) {
                        StartDateChip(
                            sortGroup = sortGroup,
                            startDate = startDate,
                            compact = !showText,
                            timeOnly = sortByStartDate,
                            colorProvider = { chipProvider.getColor(it) },
                            dateFormatter = dateFormatter,
                        )
                    }
                    if (place != null && filter !is PlaceFilter && remember { preferences.showPlaceChip }) {
                        FilterChip(
                            filter = PlaceFilter(place),
                            defaultIcon = TasksIcons.PLACE,
                            onClick = { callbacks.onClick(it) },
                            showText = showText,
                            showIcon = showIcon,
                            colorProvider = { chipProvider.getColor(it) },
                        )
                    }

                    if (
                        indent == 0 &&
                        !sortByList &&
                        preferences.showListChip &&
                        filter !is CaldavFilter
                    ) {
                        remember(list, chipProvider.lists.listsCount) {
                            chipProvider.lists.getCaldavList(list)
                        }?.let {
                            FilterChip(
                                filter = it,
                                defaultIcon = TasksIcons.DEFAULT_LIST,
                                onClick = { callbacks.onClick(it) },
                                showText = showText,
                                showIcon = showIcon,
                                colorProvider = { chipProvider.getColor(it) },
                            )
                        }
                    }
                    if (!tagsString.isNullOrBlank() && remember { preferences.showTagChip }) {
                        remember(tagsString, filter, chipProvider.lists.tagsVersion) {
                            val tags = tagsString.split(",").toHashSet()
                            if (filter is TagFilter) {
                                tags.remove(filter.uuid)
                            }
                            tags.mapNotNull { chipProvider.lists.getTag(it) }
                                .sortedBy(TagFilter::title)
                        }
                            .forEach {
                                FilterChip(
                                    filter = it,
                                    defaultIcon = TasksIcons.DEFAULT_TAG,
                                    onClick = { callbacks.onClick(it) },
                                    showText = showText,
                                    showIcon = showIcon,
                                    colorProvider = { chipProvider.getColor(it) },
                                )
                            }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskText(
    text: String?,
    size: TextUnit,
    color: Color,
    maxLines: Int,
    textBinder: TextBinder?,
    modifier: Modifier = Modifier,
    strikethrough: Boolean = false,
) {
    val decoration = if (strikethrough) TextDecoration.LineThrough else null
    if (textBinder == null) {
        Text(
            text = text.orEmpty(),
            fontSize = size,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textDecoration = decoration,
            modifier = modifier,
        )
    } else {
        AndroidView(
            factory = { TextView(it) },
            update = { view ->
                view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size.value)
                view.setTextColor(color.toArgb())
                view.maxLines = maxLines
                view.ellipsize = TextUtils.TruncateAt.END
                view.paint.isStrikeThruText = strikethrough
                textBinder(view, text)
            },
            modifier = modifier,
        )
    }
}

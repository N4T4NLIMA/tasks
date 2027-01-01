package org.tasks.tasklist

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.todoroo.astrid.adapter.TaskAdapter
import com.todoroo.astrid.adapter.TaskAdapterDataSource
import com.todoroo.astrid.core.SortHelper
import kotlinx.coroutines.runBlocking
import org.tasks.data.TaskContainer
import org.tasks.filters.Filter
import kotlin.math.max
import kotlin.math.min

/** A line of the list; [section] is set for headers */
class ListRow(
    val key: String,
    val item: UiItem,
    val section: AdapterSection?,
)

/**
 * What the task list shows and the state of a drag.
 *
 * While dragging, [rows] holds the order on screen. [data] keeps the original order of the tasks,
 * only its headers follow the rows, which is what [TaskAdapter] expects.
 */
class TaskListState(
    private val adapter: TaskAdapter,
    private val filter: Filter,
    val listState: LazyListState,
    private val isSelecting: () -> Boolean,
    private val stopSelecting: () -> Unit,
    private val toggleSelection: (TaskContainer) -> Unit,
    private val reload: () -> Unit,
) : TaskAdapterDataSource {
    private var data = SectionedDataSource()
    private var pending: SectionedDataSource? = null

    /** null until the first load, so that the scroll position isn't lost */
    var rows by mutableStateOf<List<ListRow>?>(null, referentialEqualityPolicy())
        private set

    /** Bumped when something that rows read has changed without being observable */
    var revision by mutableIntStateOf(0)
        private set

    var refreshing by mutableStateOf(false)
    var showBanner by mutableStateOf(false)
    var dirtyTaskIds by mutableStateOf(emptySet<Long>())

    var dragged by mutableStateOf<TaskContainer?>(null)
        private set
    var dragIndent by mutableIntStateOf(0)
        private set
    private var draggedKey: String? = null
    private var dragX = 0f
    private var dragY by mutableFloatStateOf(0f)
    private var startTop = 0
    private var from = -1
    private var to = -1
    private var minIndent = 0
    private var maxIndent = 0

    private val leadingItems: Int
        get() = if (showBanner) 1 else 0

    val groupMode: Int
        get() = if (data.groupsEnabled) data.groupMode else SortHelper.GROUP_NONE

    override val sortMode: Int
        get() = data.groupMode

    override val subtaskSortMode: Int
        get() = data.subtaskMode

    override fun getItem(position: Int) = data.getItem(position)

    override fun getTaskCount() = data.taskCount

    override fun isHeader(position: Int) = data.isHeader(position)

    override fun nearestHeader(position: Int) = data.getNearestHeader(position)

    fun submit(tasks: SectionedDataSource) {
        if (dragged != null) {
            pending = tasks
            return
        }
        data = tasks
        val keys = HashSet<String>()
        rows = List(tasks.size) { position ->
            val item = tasks[position]
            var key = item.key
            while (!keys.add(key)) {
                key += "+"
            }
            ListRow(
                key = key,
                item = item,
                section = if (tasks.isHeader(position)) tasks.getSection(position) else null,
            )
        }
        invalidate()
    }

    fun invalidate() {
        if (dragged == null) {
            rows?.forEach { row ->
                (row.item as? UiItem.Task)?.task?.let {
                    it.indent = adapter.getIndent(it)
                    it.targetIndent = it.indent
                }
            }
        }
        revision++
    }

    fun isSelected(task: TaskContainer) = adapter.isSelected(task)

    /** Returns false if this task can't be dragged right now */
    fun startDrag(task: TaskContainer): Boolean {
        if (!filter.supportsSubtasks() || adapter.numSelected > 0) return false
        val position = positionOf(task.id)
        if (position < 0) return false
        val key = rows!![position].key
        val slot = slot(key) ?: return false
        draggedKey = key
        dragged = task
        startTop = slot.offset
        dragX = 0f
        dragY = 0f
        from = -1
        to = -1
        task.targetIndent = task.indent
        updateIndents(task, position, position)
        return true
    }

    fun drag(delta: Offset, indentWidth: Float) {
        val task = dragged ?: return
        dragX += delta.x
        dragY += delta.y
        val adjusted = if (dragX > 0) {
            min(dragX, (maxIndent - task.indent) * indentWidth)
        } else {
            max((task.indent - minIndent) * -indentWidth, dragX)
        }
        val target = task.indent + (adjusted / indentWidth).toInt()
        if (target != task.indent && from == -1) {
            stopSelecting()
        }
        task.targetIndent = if (target < minIndent) minIndent else min(target, maxIndent)
        dragIndent = task.targetIndent
        reorder()
    }

    fun endDrag() {
        val task = dragged ?: return
        dragged = null
        draggedKey = null
        var moved = false
        if (isSelecting()) {
            // long press without moving selects the task
            toggleSelection(task)
        } else {
            val indent = task.targetIndent
            if (from >= 0 && from != to) {
                task.indent = indent
                commit(from, if (from < to) to + 1 else to, indent)
                moved = true
            } else if (task.indent != indent) {
                val position = positionOf(task.id)
                task.indent = indent
                commit(position, position, indent)
                moved = true
            }
        }
        from = -1
        to = -1
        val next = pending
        pending = null
        if (next != null && !moved) {
            submit(next)
        } else {
            revision++
        }
    }

    /** How far the row is drawn from the place it has in the list */
    fun dragOffset(key: String): Float =
        if (key == draggedKey) slot(key)?.let { startTop + dragY - it.offset } ?: 0f else 0f

    /** Scrolls while the dragged row is held near the top or bottom */
    suspend fun autoScroll(edge: Float, speed: Float) {
        val key = draggedKey ?: return
        val slot = slot(key) ?: return
        val info = listState.layoutInfo
        val top = startTop + dragY
        val bottom = top + slot.size
        val end = info.viewportEndOffset - info.afterContentPadding
        val amount = when {
            // the slot of the dragged row has to stay on screen
            dragY > 0 && bottom > end - edge &&
                    slot.offset - speed > info.viewportStartOffset -> speed
            dragY < 0 && top < info.viewportStartOffset + edge &&
                    slot.offset + slot.size + speed < info.viewportEndOffset -> -speed
            else -> return
        }
        listState.scrollBy(amount)
        reorder()
    }

    private fun positionOf(id: Long) =
        rows?.indexOfFirst { (it.item as? UiItem.Task)?.task?.id == id } ?: -1

    private fun slot(key: String): LazyListItemInfo? =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

    private fun reorder() {
        val task = dragged ?: return
        val rows = rows ?: return
        val key = draggedKey ?: return
        val slot = slot(key) ?: return
        val current = rows.indexOfFirst { it.key == key }
        // wait for the previous move to be laid out
        if (slot.index - leadingItems != current) return
        val top = startTop + dragY
        val bottom = top + slot.size
        val visible = listState.layoutInfo.visibleItemsInfo
            .filter { it.index - leadingItems in rows.indices }
        val below = visible.filter { it.index > slot.index && bottom > it.offset + it.size / 2 }
        val above = visible
            .filter { it.index < slot.index && top < it.offset + it.size / 2 }
            .asReversed()
        // a header can't be jumped over, [data] has to follow it one at a time
        fun List<LazyListItemInfo>.upToHeader(): List<LazyListItemInfo> {
            val header = indexOfFirst { rows[it.index - leadingItems].section != null }
            return if (header < 0) this else take(header + 1)
        }
        val target = (below.upToHeader().asReversed() + above.upToHeader().asReversed())
            .map { it.index - leadingItems }
            .firstOrNull { position ->
                val item = rows[position].item
                item !is UiItem.Task || adapter.canMove(task, current, item.task, position)
            }
            ?: return
        move(task, current, target)
    }

    private fun move(task: TaskContainer, fromPosition: Int, toPosition: Int) {
        stopSelecting()
        if (from == -1) {
            from = fromPosition
        }
        to = toPosition
        // the list keeps its scroll position on the first row, don't follow it around
        val first = listState.firstVisibleItemIndex
        if (first == fromPosition + leadingItems || first == toPosition + leadingItems) {
            listState.requestScrollToItem(first, listState.firstVisibleItemScrollOffset)
        }
        rows = rows!!.toMutableList().apply { add(toPosition, removeAt(fromPosition)) }
        if (data.isHeader(toPosition)) {
            data.moveSection(toPosition, if (fromPosition < toPosition) -1 else 1)
        }
        updateIndents(task, from, to)
    }

    private fun updateIndents(task: TaskContainer, from: Int, to: Int) {
        val last = rows!!.size - 1
        val previousIsHeader = to > 0 && data.isHeader(to - 1)
        maxIndent = if (to == 0 || previousIsHeader) {
            0
        } else {
            adapter.maxIndent(if (from >= to) to - 1 else to, task)
        }
        if (task.targetIndent > maxIndent) {
            task.targetIndent = maxIndent
        }
        minIndent = if (to == 0 || to == last || previousIsHeader) {
            0
        } else {
            adapter.minIndent(if (from <= to) to + 1 else to, task, maxIndent)
        }
        if (task.targetIndent < minIndent) {
            task.targetIndent = minIndent
        }
        dragIndent = task.targetIndent
    }

    private fun commit(start: Int, end: Int, indent: Int) {
        val position = if (start != end && start > end && data.isHeader(start)) start - 1 else start
        runBlocking {
            // too much state change happens here, need to rewrite a bunch of stuff
            adapter.moved(position, end, indent)
        }
        val task = data.removeAt(position)
        data.add(if (position < end) end - 1 else end, task)
        reload()
    }
}

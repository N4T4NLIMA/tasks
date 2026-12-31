package org.tasks.compose.board

import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.geometry.Rect
import tasks.kmp.generated.resources.close
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import org.tasks.board.BoardCard
import org.tasks.board.BoardColumn
import org.tasks.board.BoardDrop
import org.tasks.board.BoardViewModel
import org.tasks.board.SubtaskSlot
import org.tasks.board.carriedBy
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

internal data class Move(
    val column: BoardColumn,
    val next: Long?,
    val subtask: SubtaskSlot? = null,
)

internal fun Move.index(cards: List<BoardCard>) =
    cards.indexOfFirst { it.id == next }.takeIf { next != null && it >= 0 } ?: cards.size

internal data class Drag(
    val card: BoardCard,
    val carried: List<BoardCard>,
    val from: BoardColumn,
    val grab: Offset,
    val pointerId: PointerId,
)

internal suspend fun AwaitPointerEventScope.awaitReleaseOnFinalPass(id: PointerId): PointerInputChange? {
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == id } ?: return null
        if (change.isConsumed) return null
        if (!change.pressed) return change
    }
}

internal data class Hover(
    val stack: Long,
    val note: Long,
    val label: Boolean,
)

internal data class StackHit(
    val card: BoardCard,
    val origin: Offset,
    val carried: List<BoardCard>,
    val label: Boolean,
)

internal class BoardGeometry(
    val width: Float,
    val height: Float,
    val bottomInset: Float,
    hasTitle: Boolean,
    textScale: Float,
    noteScale: Float,
    density: Density,
) : Density by density {
    val padding = 24.dp.toPx()
    val spacing = 14.dp.toPx() * noteScale
    val stickyHeight = STICKY_HEIGHT.toPx() * noteScale
    private val minStickyWidth = 200.dp.toPx() * noteScale
    private val maxStickyWidth = 280.dp.toPx() * noteScale
    val subtaskStep = 26.dp.toPx() + STICKY_LINE_HEIGHT.toPx() * textScale
    val subtaskIndent = 16.dp.toPx() * noteScale
    val columnWidth = (width - 2 * padding) / COLUMNS.size
    val headerTop = padding + if (hasTitle) 16.dp.toPx() + 48.sp.toPx() * textScale else 0f
    val areaTop = headerTop + 54.dp.toPx() + 34.sp.toPx() * textScale
    private val margin = 22.dp.toPx()
    val underline = areaTop - margin
    val markerWidth = 5.dp.toPx()
    private val markerInset = 8.dp.toPx()
    val underlineStroke = markerPoints(
        start = Offset(padding - markerInset, underline),
        end = Offset(width - padding + markerInset, underline + 3.dp.toPx()),
        seed = UNDERLINE_SEED,
    )
    private val underlineEdge = underlineStroke.map { it + Offset(0f, markerWidth / 2) }
    val clipTop = floor(underlineEdge.minOf { it.y } - 1.dp.toPx())
    private val columnInset = min(margin, columnWidth / 10)
    val lanes = max(1, floor((columnWidth - 2 * columnInset + spacing) / (minStickyWidth + spacing)).toInt())
    val stickyWidth = min((columnWidth - 2 * columnInset - (lanes - 1) * spacing) / lanes, maxStickyWidth)
        .coerceAtLeast(min(96.dp.toPx(), columnWidth))
    val laneStart = ((columnWidth - lanes * stickyWidth - (lanes - 1) * spacing) / 2).coerceAtLeast(0f)
    val labelWidth = (STICKY_PADDING_X + TOGGLE_RESERVED).toPx()
    val labelHeight = 44.dp.toPx()
    private val maxIndent = min(subtaskIndent * MAX_INDENT_LEVELS, stickyWidth / 4)
    private val pileStep = Offset(PILE_STEP_X.toPx(), PILE_STEP_Y.toPx())

    fun columnX(index: Int) = padding + index * columnWidth

    val columnClips = COLUMNS.indices.map { index ->
        GenericShape { size, layoutDirection ->
            val left = columnX(index)
            val edge = underlineEdge.map {
                val x = if (layoutDirection == LayoutDirection.Rtl) left + columnWidth - it.x else it.x - left
                Offset(x, it.y - clipTop)
            }
            smoothTo(edge)
            lineTo(edge.last().x, size.height)
            lineTo(edge.first().x, size.height)
            close()
        }
    }

    fun column(x: Float) =
        COLUMNS[floor((x - padding) / columnWidth).toInt().coerceIn(0, COLUMNS.lastIndex)]

    fun lane(localX: Float) =
        floor((localX - laneStart + spacing / 2) / (stickyWidth + spacing)).toInt().coerceIn(0, lanes - 1)

    fun height(card: BoardCard) = stickyHeight + card.subtasks.size * subtaskStep

    fun indent(card: BoardCard) = min(subtaskIndent * card.level, maxIndent)

    fun shape(card: BoardCard) = StackShape(
        card = card,
        areas = (listOf(card) + card.subtasks).mapIndexed { i, note ->
            val left = if (i == 0) 0f else indent(note)
            val top = i * subtaskStep
            val rect = Rect(left, top, stickyWidth, top + stickyHeight)
            NoteArea(note, rect, (0..note.pileLayers()).map { rect.translate(pileStep * it.toFloat()) })
        },
        labelSize = Size(labelWidth, labelHeight),
    )
}

internal class StackShape(
    private val card: BoardCard,
    private val areas: List<NoteArea>,
    private val labelSize: Size,
) {
    val reach = areas.flatMap { it.sheets }.let { sheets ->
        Offset(sheets.maxOf { it.right }, sheets.maxOf { it.bottom })
    }

    fun hit(position: Offset): StackHit? {
        fun label(rect: Rect, start: Boolean) = rect.contains(position) &&
            position.y >= rect.bottom - labelSize.height &&
            if (start) position.x <= rect.left + labelSize.width else position.x >= rect.right - labelSize.width
        areas.forEachIndexed { i, (note, rect, sheets) ->
            if (sheets.any { it.contains(position) }) {
                val carried = if (i == 0) card.subtasks else card.subtasks.carriedBy(i - 1)
                return StackHit(note, rect.topLeft, carried, note.subtaskCount > 0 && label(rect, start = i == 0))
            }
        }
        return null
    }
}

internal data class NoteArea(
    val note: BoardCard,
    val rect: Rect,
    val sheets: List<Rect>,
)

internal fun Drag.center(pointer: Offset, geometry: BoardGeometry) =
    pointer - grab + Offset(geometry.stickyWidth / 2, geometry.stickyHeight / 2)

internal fun BoardCard.subtaskSlot(drag: Drag, ghostTop: Float, step: Float): Long? {
    val index = subtasks.indexOfFirst { it.id == drag.card.id }
    val level = subtasks[index].level
    val moving = (listOf(drag.card) + drag.carried).mapTo(HashSet()) { it.id }
    val start = (index - 1 downTo 0).firstOrNull { subtasks[it].level < level }?.plus(1) ?: 0
    val end = (index + 1 until subtasks.size).firstOrNull { subtasks[it].level < level } ?: subtasks.size
    return (start until end)
        .filter { subtasks[it].level == level && subtasks[it].id !in moving }
        .firstOrNull { (it + 1) * step + step / 2 > ghostTop }
        ?.let { subtasks[it].id }
}

internal fun BoardViewModel.State.drop(drag: Drag, move: Move): BoardDrop {
    if (move.subtask != null) {
        return BoardDrop(drag.card, move.column, null, null, drag.carried, move.subtask)
    }
    val others = cards(move.column).filterNot { it.id == drag.card.id }
    val index = move.index(others)
    return BoardDrop(drag.card, move.column, others.getOrNull(index - 1), others.getOrNull(index), drag.carried)
}

internal fun BoardViewModel.State.indexOf(drag: Drag) =
    cards(drag.from).indexOfFirst { it.id == drag.card.id }

internal fun BoardViewModel.State.sortedIndex(card: BoardCard, column: BoardColumn): Int {
    val position = order[card.id] ?: return cards(column).count { it.id != card.id }
    return cards(column).count { it.id != card.id && (order[it.id] ?: Int.MAX_VALUE) < position }
}

internal fun Drag.group(): BoardCard {
    val base = card.level
    return card.copy(level = 0, subtasks = carried.map { it.copy(level = it.level - base) })
}

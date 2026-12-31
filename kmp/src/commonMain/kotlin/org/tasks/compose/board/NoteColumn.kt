package org.tasks.compose.board

import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.semantics.onClick
import org.tasks.kmp.formatNumber
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.runtime.LaunchedEffect
import tasks.kmp.generated.resources.settings
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.layout.layout
import tasks.kmp.generated.resources.collapse_group
import tasks.kmp.generated.resources.expand_group
import tasks.kmp.generated.resources.hidden_task_count
import tasks.kmp.generated.resources.task_count
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import androidx.compose.ui.zIndex
import org.jetbrains.compose.resources.stringResource
import org.tasks.board.BoardCard
import org.tasks.board.BoardColumn
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.board_column_in_progress
import tasks.kmp.generated.resources.board_column_todo
import tasks.kmp.generated.resources.done
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun NoteColumn(
    groups: List<Pair<Long?, List<BoardCard>>>,
    geometry: BoardGeometry,
    state: LazyStaggeredGridState,
    raised: () -> Long?,
    moving: (Long) -> Boolean,
    headerTitle: (Long) -> String?,
    headerInk: (Long) -> Color,
    isCollapsed: (Long) -> Boolean,
    onToggleGroup: (Long) -> Unit,
    modifier: Modifier,
    extraBottom: Dp = 0.dp,
    content: @Composable (BoardCard) -> Unit,
) = with(geometry) {
    val atTop by remember(state) {
        derivedStateOf { state.firstVisibleItemIndex == 0 && state.firstVisibleItemScrollOffset == 0 }
    }
    if (atTop) {
        remember(groups) { state.requestScrollToItem(0) }
    }
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(lanes),
        state = state,
        contentPadding = PaddingValues(
            start = laneStart.toDp(),
            end = laneStart.toDp(),
            top = (areaTop - clipTop).toDp(),
            bottom = (padding + bottomInset).toDp() + extraBottom,
        ),
        verticalItemSpacing = spacing.toDp(),
        horizontalArrangement = Arrangement.spacedBy(spacing.toDp()),
        modifier = modifier,
    ) {
        groups.forEachIndexed { index, (value, group) ->
            val title = value?.let(headerTitle)
            val collapsed = value != null && title != null && isCollapsed(value)
            if (value != null && title != null) {
                item(
                    key = "header-$value",
                    contentType = HEADER_CONTENT_TYPE,
                    span = StaggeredGridItemSpan.FullLine,
                ) {
                    SortGroupHeader(
                        title = title,
                        ink = headerInk(value),
                        collapsed = collapsed,
                        hidden = if (collapsed) group.filterNot { moving(it.id) }.sumOf { 1 + it.subtaskCount } else 0,
                        onClick = { onToggleGroup(value) },
                        modifier = Modifier
                            .animateItem()
                            .padding(top = if (index == 0) 0.dp else GROUP_HEADER_GAP),
                    )
                }
            }
            val shown = group.filterNot { collapsed && !moving(it.id) }
            shown.forEach { card ->
                item(key = card.id) {
                    val isRaised by remember(card.id) { derivedStateOf { raised() == card.id } }
                    var settling by remember(card.id) { mutableStateOf(false) }
                    LaunchedEffect(isRaised) {
                        if (isRaised) {
                            settling = true
                        } else if (settling) {
                            delay(HOVER_MILLIS.toLong())
                            settling = false
                        }
                    }
                    val z = when {
                        isRaised -> 2f
                        settling -> 1f
                        else -> 0f
                    }
                    Box(Modifier.zIndex(z).animateItem()) { content(card) }
                }
            }
            if (index == groups.lastIndex && value != null && title != null && shown.size in 1 until lanes) {
                repeat(lanes - shown.size) {
                    item(key = "filler-$it", contentType = FILLER_CONTENT_TYPE) { Spacer(Modifier.fillMaxWidth()) }
                }
            }
        }
    }
}

@Composable
private fun SortGroupHeader(
    title: String,
    ink: Color,
    collapsed: Boolean,
    hidden: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = LocalBoardSettings.current
    val expand = stringResource(Res.string.expand_group)
    val collapse = stringResource(Res.string.collapse_group)
    val maxFontSize = GROUP_HEADER_SIZE * settings.textSize.scale
    val style = TextStyle(
        color = ink,
        fontFamily = settings.font.family,
        fontWeight = FontWeight.Bold,
        fontSize = maxFontSize,
    )
    val lineHeight = with(LocalDensity.current) { (maxFontSize * HEADER_LINE_HEIGHT.value).toDp() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val inset = GROUP_HEADER_INSET.roundToPx()
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = constraints.minWidth + 2 * inset,
                        maxWidth = constraints.maxWidth + 2 * inset,
                    )
                )
                layout(placeable.width - 2 * inset, placeable.height) { placeable.place(-inset, 0) }
            }
            .clip(RoundedCornerShape(GROUP_HEADER_INSET))
            .clickable(onClick = onClick)
            .padding(horizontal = GROUP_HEADER_INSET, vertical = 2.dp)
            .semantics(mergeDescendants = true) {
                heading()
                onClick(label = if (collapsed) expand else collapse) { onClick(); true }
            },
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = lineHeight),
        ) {
            Text(
                text = title,
                style = style,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = MIN_HEADER_SIZE, maxFontSize = maxFontSize),
            )
        }
        if (collapsed && hidden > 0) {
            val description = pluralStringResource(Res.plurals.task_count, hidden, hidden)
            Text(
                text = stringResource(Res.string.hidden_task_count, formatNumber(hidden)),
                style = style.copy(fontWeight = FontWeight.Normal, color = ink.copy(alpha = HIDDEN_ALPHA)),
                maxLines = 1,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .semantics { contentDescription = description },
            )
        }
    }
}

@Composable
internal fun NoteStack(
    card: BoardCard,
    geometry: BoardGeometry,
    stickyWidth: Dp,
    stickyHeight: Dp,
    ghosts: Set<Long>,
    palette: BoardPalette,
    modifier: Modifier = Modifier,
    lifted: Boolean = false,
    onOpen: ((BoardCard) -> Unit)? = null,
    onToggle: ((BoardCard) -> Unit)? = null,
    hovered: Long? = null,
    reach: Offset = Offset.Zero,
    input: Modifier? = null,
) {
    val density = LocalDensity.current
    val height = with(density) { geometry.height(card).toDp() }
    Box(modifier.size(stickyWidth, height)) {
        card.subtasks.indices.reversed().forEach { i ->
            val subtask = card.subtasks[i]
            val indent = geometry.indent(subtask)
            val width = with(density) { (geometry.stickyWidth - indent).toDp() }
            val offset = Modifier.offset { Offset(indent, (i + 1) * geometry.subtaskStep).round() }
            key(subtask.id) {
                if (subtask.id in ghosts) {
                    Placeholder(width, stickyHeight, palette, offset)
                } else {
                    StickyNote(
                        card = subtask,
                        width = width,
                        height = stickyHeight,
                        lifted = false,
                        textAtBottom = true,
                        modifier = offset,
                        hovered = hovered == subtask.id,
                        interactive = input != null,
                        onOpen = onOpen,
                        onToggle = onToggle,
                    )
                }
            }
        }
        StickyNote(
            card = card,
            width = stickyWidth,
            height = stickyHeight,
            lifted = lifted,
            hovered = hovered == card.id,
            interactive = input != null,
            onOpen = onOpen,
            onToggle = onToggle,
        )
        if (input != null) {
            Box(
                Modifier
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .size(with(density) { reach.x.toDp() }, with(density) { reach.y.toDp() })
                    .then(input)
            )
        }
    }
}

@Composable
internal fun ColumnHeader(
    column: BoardColumn,
    geometry: BoardGeometry,
    density: Density,
) {
    val title = columnTitle(column)
    val x = geometry.columnX(column.ordinal)
    val settings = LocalBoardSettings.current
    val fontFamily = settings.font.family
    val maxFontSize = 34.sp * settings.textSize.scale
    val band = with(density) { (maxFontSize * HEADER_LINE_HEIGHT.value).toPx() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset { IntOffset(x.roundToInt(), geometry.headerTop.roundToInt()) }
            .width(with(density) { geometry.columnWidth.toDp() })
            .height(with(density) { band.toDp() })
            .padding(horizontal = 12.dp)
            .clearAndSetSemantics { },
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            lineHeight = HEADER_LINE_HEIGHT,
            autoSize = TextAutoSize.StepBased(minFontSize = MIN_HEADER_SIZE, maxFontSize = maxFontSize),
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
internal fun columnTitle(column: BoardColumn) = when (column) {
    BoardColumn.TODO -> stringResource(Res.string.board_column_todo)
    BoardColumn.IN_PROGRESS -> stringResource(Res.string.board_column_in_progress)
    BoardColumn.DONE -> stringResource(Res.string.done)
}

internal fun Modifier.openable(
    onOpen: (() -> Unit)?,
    toggle: CustomAccessibilityAction?,
    interactions: MutableInteractionSource,
    pressed: MutableSet<Key>,
): Modifier {
    val merged = semantics(mergeDescendants = true) {
        if (onOpen != null) {
            onClick {
                onOpen()
                true
            }
        }
        if (toggle != null) {
            customActions = listOf(toggle)
        }
    }
    val primary = onOpen ?: toggle?.let { { it.action() } } ?: return merged
    return merged
        .onKeyEvent { event ->
            if (event.key !in OPEN_KEYS) return@onKeyEvent false
            when (event.type) {
                KeyEventType.KeyDown -> pressed.add(event.key)
                KeyEventType.KeyUp -> if (pressed.remove(event.key)) primary()
            }
            true
        }
        .onFocusChanged { if (!it.isFocused) pressed.clear() }
        .focusable(interactionSource = interactions)
}

private val OPEN_KEYS = setOf(Key.Enter, Key.NumPadEnter, Key.Spacebar)

private val HEADER_LINE_HEIGHT = 1.15.em

private val MIN_HEADER_SIZE = 10.sp

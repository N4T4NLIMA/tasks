package org.tasks.compose.board

import org.tasks.compose.FloatingToolbar
import androidx.compose.material3.FloatingToolbarDefaults
import org.tasks.themes.rememberThemeColor
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.Canvas
import org.tasks.kmp.org.tasks.themes.ColorProvider
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.tasks.board.BoardCard
import org.tasks.board.BoardColumn
import org.tasks.board.BoardDrop
import org.tasks.board.BoardViewModel
import org.tasks.board.SubtaskSlot
import org.tasks.board.siblingsAround
import kotlin.math.roundToInt

internal val COLUMNS = BoardColumn.entries

internal const val HEADER_CONTENT_TYPE = "header"
internal const val FILLER_CONTENT_TYPE = "filler"
internal val GROUP_HEADER_SIZE = 24.sp
internal val GROUP_HEADER_GAP = 8.dp
internal val GROUP_HEADER_INSET = 8.dp
internal const val HIDDEN_ALPHA = 0.7f
internal const val UNDERLINE_SEED = 11

private val LONG_PRESS_TYPES = setOf(PointerType.Touch, PointerType.Stylus, PointerType.Eraser)

private val MIN_TITLE_WIDTH = 160.dp
private val TOOLBAR_MARGIN = 16.dp

@Composable
internal fun Whiteboard(
    state: BoardViewModel.State,
    settingsLoaded: Boolean,
    onDrop: (BoardDrop) -> Unit,
    onCardClick: ((BoardCard) -> Unit)?,
    onToggleSubtasks: ((BoardCard) -> Unit)?,
    onToggleGroup: (BoardColumn, Long) -> Unit,
    title: String?,
    titleTint: Int,
    onMenuClick: (() -> Unit)?,
    actions: (@Composable () -> Unit)?,
    onNewTask: (() -> Unit)? = null,
    onSort: (() -> Unit)? = null,
    onBoardTap: (() -> Unit)? = null,
    openWhileDragging: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val currentOnBoardTap by rememberUpdatedState(onBoardTap)
    val currentOpenWhileDragging by rememberUpdatedState(openWhileDragging)
    val cardPresses = remember { mutableSetOf<PointerId>() }
    val scrollStops = remember { mutableSetOf<PointerId>() }
    var drag by remember { mutableStateOf<Drag?>(null) }
    var move by remember { mutableStateOf<Move?>(null) }
    var hover by remember { mutableStateOf<Hover?>(null) }
    val raised = remember { { hover?.stack } }
    val pointer = remember { mutableStateOf(Offset.Zero) }
    val pointers = remember { mutableMapOf<PointerId, Offset>() }
    var actionsWidth by remember { mutableIntStateOf(0) }
    val gridStates = COLUMNS.associateWith { rememberLazyStaggeredGridState() }
    val palette = boardPalette()
    val themeColor = rememberThemeColor(titleTint)
    val boardSettings = LocalBoardSettings.current
    val textScale = boardSettings.textSize.scale
    val noteScale = boardSettings.noteSize.scale
    BoxWithConstraints(
        modifier = modifier
            .background(palette.board)
    ) {
        if (actions != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(3f)
                    .padding(top = 12.dp, end = 12.dp)
                    .onSizeChanged { actionsWidth = it.width }
            ) {
                actions()
            }
        }
        if (title != null && settingsLoaded) {
            val actionsInset = with(LocalDensity.current) { actionsWidth.toDp() } + 8.dp
            val centered = maxWidth - actionsInset * 2 >= MIN_TITLE_WIDTH
            val titleInk = Color(themeColor.primaryColor)
            Box(
                modifier = Modifier
                    .align(if (centered) Alignment.TopCenter else Alignment.TopStart)
                    .zIndex(3f)
                    .padding(
                        top = 12.dp,
                        start = if (centered) actionsInset else 12.dp,
                        end = actionsInset,
                    ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = title,
                        color = titleInk,
                        fontFamily = boardSettings.font.family,
                        fontWeight = FontWeight.Bold,
                        fontSize = 40.sp * boardSettings.textSize.scale,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
        }
        if (state.loading || !settingsLoaded) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
            return@BoxWithConstraints
        }
        val density = LocalDensity.current
        val bottomInset = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).getBottom(density)
        val geometry = remember(constraints.maxWidth, constraints.maxHeight, bottomInset, title != null, textScale, noteScale, density) {
            BoardGeometry(
                width = constraints.maxWidth.toFloat(),
                height = constraints.maxHeight.toFloat(),
                bottomInset = bottomInset.toFloat(),
                hasTitle = title != null,
                textScale = textScale,
                noteScale = noteScale,
                density = density,
            )
        }
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val stickyWidth = with(density) { geometry.stickyWidth.toDp() }
        val stickyHeight = with(density) { geometry.stickyHeight.toDp() }
        val latestGeometry by rememberUpdatedState(geometry)
        val latestRtl by rememberUpdatedState(rtl)
        val latestState by rememberUpdatedState(state)
        val latestOnDrop by rememberUpdatedState(onDrop)
        val latestOnCardClick by rememberUpdatedState(onCardClick)
        val latestOnToggleSubtasks by rememberUpdatedState(onToggleSubtasks)
        val open = remember(onCardClick != null) {
            if (onCardClick != null) {
                { card: BoardCard ->
                    hover = null
                    if (drag == null || currentOpenWhileDragging) latestOnCardClick?.invoke(card)
                    Unit
                }
            } else {
                null
            }
        }
        val toggle = remember(onToggleSubtasks != null) {
            if (onToggleSubtasks != null) { card: BoardCard -> latestOnToggleSubtasks?.invoke(card); Unit } else null
        }

        val latestOpen by rememberUpdatedState(open)
        val latestToggle by rememberUpdatedState(toggle)
        LaunchedEffect(open, toggle) { hover = null }

        fun action(hit: StackHit) = if (hit.label) latestToggle else latestOpen

        fun board(position: Offset) =
            if (latestRtl) Offset(latestGeometry.width - position.x, position.y) else position

        val current = drag
        val movingIds = current?.let { drag -> (listOf(drag.card) + drag.carried).map { it.id }.toSet() }.orEmpty()
        val shownMove = move
        val columns = if (current != null && shownMove != null) {
            state.afterDrop(state.drop(current, shownMove))
        } else {
            state.columns
        }
        val latestColumns by rememberUpdatedState(columns)

        fun target(active: Drag, previous: Move?): Move? {
            val geometry = latestGeometry
            val state = latestState
            val center = board(active.center(pointer.value, geometry))
            val column = geometry.column(center.x)
            if (active.card.isSubtask && column == active.from) {
                if (!state.canReorderSubtasks || column == BoardColumn.DONE) return null
                val root = latestColumns[column].orEmpty()
                    .firstOrNull { root -> root.subtasks.any { it.id == active.card.id } }
                    ?: return null
                val info = gridStates.getValue(column).layoutInfo
                val item = info.visibleItemsInfo.firstOrNull { it.key == root.id } ?: return null
                val x = center.x - geometry.columnX(column.ordinal)
                val y = center.y - geometry.clipTop + info.viewportStartOffset - item.offset.y
                if (geometry.lane(x) != item.lane || y < 0 || y > item.size.height + geometry.subtaskStep) {
                    return null
                }
                val next = root.subtaskSlot(active, ghostTop = y - geometry.stickyHeight / 2, step = geometry.subtaskStep)
                return Move(column, null, SubtaskSlot(next))
            }
            val index = when {
                column == active.from && (!state.canReorder || column == BoardColumn.DONE) -> state.indexOf(active)
                column == BoardColumn.DONE -> 0
                !state.canReorder || active.card.isSubtask -> state.sortedIndex(active.card, column)
                else -> {
                    val shown = latestColumns[column].orEmpty()
                    val placeholder = shown.indexOfFirst { it.id == active.card.id }
                    fun others(index: Int) = if (placeholder in 0 until index) index - 1 else index
                    val info = gridStates.getValue(column).layoutInfo
                    val x = center.x - geometry.columnX(column.ordinal)
                    val y = center.y - geometry.clipTop + info.viewportStartOffset
                    val lane = geometry.lane(x)
                    val items = info.visibleItemsInfo.filter { it.lane == lane && it.contentType != FILLER_CONTENT_TYPE }
                    val under = items.firstOrNull { y >= it.offset.y && y < it.offset.y + it.size.height }
                    if (under?.key == active.card.id) return previous?.takeIf { it.column == column }
                    if (under != null) {
                        others(if (y < under.offset.y + under.size.height / 2) under.index else under.index + 1)
                    } else {
                        val cards = items.filter { it.key != active.card.id }
                        cards.lastOrNull { it.offset.y + it.size.height / 2 <= y }?.let { others(it.index + 1) }
                            ?: cards.firstOrNull()?.let { others(it.index) }
                            ?: return previous?.takeIf { it.column == column } ?: Move(column, null)
                    }
                }
            }
            val next = state.cards(column).filterNot { it.id == active.card.id }.getOrNull(index)?.id
            return Move(column, next)
        }

        fun startDrag(column: BoardColumn, hit: StackHit, local: Offset, pointerId: PointerId): Boolean {
            if (drag != null || !latestState.canDrag(hit.card)) return false
            val grab = local - hit.origin
            pointer.value = pointers[pointerId] ?: pointer.value
            move = if (hit.card.isSubtask) {
                null
            } else {
                val cards = latestState.cards(column)
                val index = cards.indexOfFirst { it.id == hit.card.id }
                if (index < 0) null else Move(column, cards.getOrNull(index + 1)?.id)
            }
            drag = Drag(
                card = hit.card,
                carried = hit.carried,
                from = column,
                grab = if (latestRtl) Offset(latestGeometry.stickyWidth - grab.x, grab.y) else grab,
                pointerId = pointerId,
            )
            hover = null
            return true
        }

        fun endDrag() {
            val finished = drag ?: return
            val target = target(finished, move)
            drag = null
            move = null
            val state = latestState
            val fromIndex = state.indexOf(finished)
            if (target == null || (!finished.card.isSubtask && fromIndex < 0)) return
            val drop = state.drop(finished, target)
            if (target.subtask != null) {
                if (state.cards(finished.from).siblingsAround(finished.card.id)?.second?.firstOrNull() == target.subtask.next) return
            } else if (target.column == finished.from && drop.next?.id == state.cards(finished.from).getOrNull(fromIndex + 1)?.id) {
                return
            }
            latestOnDrop(drop)
        }

        val dragging = current != null
        LaunchedEffect(dragging) {
            if (!dragging) return@LaunchedEffect
            val edge = with(density) { 64.dp.toPx() }
            val speed = with(density) { AUTO_SCROLL_SPEED.toPx() }
            var topArmed = false
            var bottomArmed = false
            var lastFrame = withFrameNanos { it }
            while (true) {
                val frame = withFrameNanos { it }
                val delta = speed * ((frame - lastFrame) / 1_000_000_000f).coerceAtMost(MAX_FRAME_SECONDS)
                lastFrame = frame
                val active = drag ?: break
                move = target(active, move)
                val geometry = latestGeometry
                val position = pointer.value
                val column = geometry.column(board(active.center(position, geometry)).x)
                val nearTop = position.y < geometry.clipTop + edge
                val nearBottom = position.y > geometry.height - geometry.bottomInset - edge
                when {
                    nearTop && topArmed -> gridStates.getValue(column).dispatchRawDelta(-delta)
                    nearBottom && bottomArmed -> gridStates.getValue(column).dispatchRawDelta(delta)
                }
                if (!nearTop) topArmed = true
                if (!nearBottom) bottomArmed = true
            }
        }

        Canvas(Modifier.fillMaxSize().graphicsLayer { if (rtl) scaleX = -1f }) {
            drawMarkerLines(geometry, palette.marker)
        }
        COLUMNS.forEach { column ->
            ColumnHeader(
                column = column,
                geometry = geometry,
                density = density,
            )
        }

        val viewportWidth = with(density) { geometry.columnWidth.toDp() }
        val viewportHeight = with(density) { (geometry.height - geometry.clipTop).coerceAtLeast(0f).toDp() }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            event.changes.forEach {
                                if (it.pressed) pointers[it.id] = it.position else pointers.remove(it.id)
                                if (it.changedToDownIgnoreConsumed() && gridStates.values.any { grid -> grid.isScrollInProgress }) {
                                    scrollStops.add(it.id)
                                }
                            }
                            val active = drag ?: continue
                            val change = event.changes.firstOrNull { it.id == active.pointerId } ?: continue
                            pointer.value = change.position
                            change.consume()
                            if (!change.pressed) endDrag()
                        }
                    }
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                        val blocked = down.id in cardPresses || down.id in scrollStops
                        cardPresses.clear()
                        scrollStops.clear()
                        if (down.type == PointerType.Mouse && !currentEvent.buttons.isPrimaryPressed) {
                            return@awaitEachGesture
                        }
                        val up = awaitReleaseOnFinalPass(down.id) ?: return@awaitEachGesture
                        if (!blocked &&
                            (up.position - down.position).getDistance() <= viewConfiguration.touchSlop &&
                            up.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis
                        ) {
                            currentOnBoardTap?.invoke()
                        }
                    }
                }
        ) {
            val dark = isDarkBoard()
            val headerInk = MaterialTheme.colorScheme.onSurface
            COLUMNS.forEach { column ->
                val gridState = gridStates.getValue(column)
                val label = columnTitle(column)
                NoteColumn(
                    groups = state.groups(column, columns[column].orEmpty()),
                    geometry = geometry,
                    state = gridState,
                    raised = raised,
                    moving = { it in movingIds },
                    headerTitle = { state.headers[it] },
                    headerInk = { header ->
                        state.headerColors[header]
                            ?.let { Color(ColorProvider.getColor(it, isDark = dark, adjust = true)) }
                            ?: headerInk
                    },
                    isCollapsed = { state.isCollapsed(column, it) },
                    onToggleGroup = { onToggleGroup(column, it) },
                    extraBottom = if (onNewTask != null) FloatingToolbarDefaults.ContainerSize + TOOLBAR_MARGIN else 0.dp,
                    modifier = Modifier
                        .offset { IntOffset(geometry.columnX(column.ordinal).roundToInt(), geometry.clipTop.roundToInt()) }
                        .size(viewportWidth, viewportHeight)
                        .clip(geometry.columnClips[column.ordinal])
                        .semantics { contentDescription = label },
                ) { item ->
                    when (item.id) {
                        in movingIds -> Placeholder(
                            stickyWidth,
                            with(density) { geometry.height(item).toDp() },
                            palette,
                        )
                        else -> {
                            val shape by rememberUpdatedState(remember(item, geometry) { geometry.shape(item) })
                            val hovered by remember(item.id) {
                                derivedStateOf { hover?.takeIf { it.stack == item.id }?.note }
                            }
                            DisposableEffect(item.id) {
                                onDispose { if (hover?.stack == item.id) hover = null }
                            }
                            LaunchedEffect(item) {
                                val current = hover?.takeIf { it.stack == item.id } ?: return@LaunchedEffect
                                val note = (listOf(item) + item.subtasks).firstOrNull { it.id == current.note }
                                if (note == null || (current.label && note.subtaskCount == 0)) hover = null
                            }
                            fun local(position: Offset) =
                                if (latestRtl) Offset(shape.reach.x - position.x, position.y) else position
                            fun hoverAt(position: Offset) {
                                if (drag != null) return
                                val hit = shape.hit(local(position))?.takeIf { action(it) != null }
                                hover = when {
                                    hit != null -> Hover(item.id, hit.card.id, hit.label)
                                    hover?.stack == item.id -> null
                                    else -> hover
                                }
                            }
                            NoteStack(
                                card = item,
                                geometry = geometry,
                                stickyWidth = stickyWidth,
                                stickyHeight = stickyHeight,
                                ghosts = movingIds,
                                palette = palette,
                                onOpen = open,
                                onToggle = toggle,
                                hovered = hovered,
                                reach = shape.reach,
                                input = Modifier
                                    .pointerHoverIcon(if (hovered != null) PointerIcon.Hand else PointerIcon.Default)
                                    .pointerInput(item.id) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull() ?: continue
                                                when (event.type) {
                                                    PointerEventType.Enter, PointerEventType.Move -> {
                                                        if (!change.pressed) hoverAt(change.position)
                                                    }
                                                    PointerEventType.Release -> {
                                                        if (change.type !in LONG_PRESS_TYPES && !change.isConsumed) {
                                                            hoverAt(change.position)
                                                        }
                                                    }
                                                    PointerEventType.Exit -> {
                                                        if (hover?.stack == item.id) hover = null
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    .pointerInput(item.id) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            if (down.type == PointerType.Mouse && !currentEvent.buttons.isPrimaryPressed) {
                                                return@awaitEachGesture
                                            }
                                            val origin = local(down.position)
                                            val hit = shape.hit(origin) ?: return@awaitEachGesture
                                            cardPresses.add(down.id)
                                            fun tap() {
                                                if (!hit.label) {
                                                    currentEvent.changes.firstOrNull { it.id == down.id }?.consume()
                                                }
                                                action(hit)?.invoke(hit.card)
                                            }
                                            fun released(): Boolean {
                                                val up = currentEvent.changes.firstOrNull { it.id == down.id } ?: return false
                                                return up.changedToUpIgnoreConsumed() && !up.isConsumed &&
                                                    (up.position - down.position).getDistance() <= viewConfiguration.touchSlop
                                            }
                                            if (down.type in LONG_PRESS_TYPES) {
                                                val press = awaitLongPressOrCancellation(down.id)?.takeIf {
                                                    (it.position - down.position).getDistance() <= viewConfiguration.touchSlop
                                                }
                                                if (press == null) {
                                                    if (released()) tap()
                                                    return@awaitEachGesture
                                                }
                                                if (startDrag(column, hit, origin, press.id)) {
                                                    press.consume()
                                                } else {
                                                    waitForUpOrCancellation()?.consume()
                                                }
                                            } else {
                                                val start = awaitTouchSlopOrCancellation(down.id) { change, _ ->
                                                    if (startDrag(column, hit, origin, change.id)) {
                                                        change.consume()
                                                    }
                                                }
                                                if (start == null && released()) tap()
                                            }
                                        }
                                    },
                            )
                        }
                    }
                }
            }
        }
        if (onNewTask != null) {
            FloatingToolbar(
                showMenuButton = onMenuClick != null,
                onMenuClick = { onMenuClick?.invoke() },
                onSortClick = { onSort?.invoke() },
                showSortButton = onSort != null,
                onAddClick = onNewTask,
                fabContainerColor = Color(themeColor.primaryColor),
                fabContentColor = Color(themeColor.onPrimaryColor),
                filterTint = titleTint,
                modifier = Modifier
                    .zIndex(3f)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = with(density) { geometry.bottomInset.toDp() } + TOOLBAR_MARGIN),
            )
        }
        if (current != null) {
            val group = current.group()
            val height = geometry.height(group)
            NoteStack(
                card = group,
                geometry = geometry,
                stickyWidth = stickyWidth,
                stickyHeight = stickyHeight,
                ghosts = emptySet(),
                palette = palette,
                lifted = true,
                modifier = Modifier
                    .zIndex(4f)
                    .absoluteOffset { (pointer.value - current.grab).round() }
                    .graphicsLayer {
                        scaleX = LIFT_SCALE
                        scaleY = LIFT_SCALE
                        transformOrigin = TransformOrigin(current.grab.x / geometry.stickyWidth, current.grab.y / height)
                    },
            )
        }
    }
}

internal const val HOVER_MILLIS = 150

private const val LIFT_SCALE = 1.06f

private val AUTO_SCROLL_SPEED = 720.dp

private const val MAX_FRAME_SECONDS = 0.05f

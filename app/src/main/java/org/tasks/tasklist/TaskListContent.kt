package org.tasks.tasklist

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import org.tasks.compose.chips.LocalQuietChips
import org.tasks.data.INDENT_STEP_DP

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListContent(
    state: TaskListState,
    onRefresh: () -> Unit,
    banner: @Composable () -> Unit,
    header: @Composable (AdapterSection) -> Unit,
    task: @Composable (ListRow) -> Unit,
) {
    val density = LocalDensity.current
    val indentWidth = with(density) { INDENT_STEP_DP.dp.toPx() }
    val scrollEdge = with(density) { 24.dp.toPx() }
    val scrollSpeed = with(density) { 6.dp.toPx() }
    val dragging = state.dragged != null
    LaunchedEffect(state, dragging) {
        while (dragging) {
            withFrameNanos {}
            state.autoScroll(scrollEdge, scrollSpeed)
        }
    }
    val currentIndentWidth by rememberUpdatedState(indentWidth)
    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = onRefresh,
        modifier = Modifier
            .fillMaxSize()
            // hides the top bar, which belongs to the parent view
            .nestedScroll(rememberNestedScrollInteropConnection())
            // rows start a drag with a long press, then it is followed here before the list
            // gets a chance to scroll
            .pointerInput(state) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    var last = down.position
                    do {
                        val change = awaitPointerEvent(PointerEventPass.Initial)
                            .changes
                            .firstOrNull { it.id == down.id }
                            ?: break
                        if (state.dragged != null) {
                            state.drag(change.position - last, currentIndentWidth)
                            change.consume()
                        }
                        last = change.position
                    } while (change.pressed)
                    state.endDrag()
                }
            },
    ) {
        val rows = state.rows ?: return@PullToRefreshBox
        CompositionLocalProvider(LocalQuietChips provides true) {
            LazyColumn(
                state = state.listState,
                contentPadding = PaddingValues(bottom = 184.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (state.showBanner) {
                    item(key = "banner") { banner() }
                }
                if (rows.isEmpty()) {
                    item(key = "empty") { EmptyTaskList() }
                }
                items(
                    items = rows,
                    key = { it.key },
                    contentType = { it.section != null },
                ) { row ->
                    val isDragged = row.item is UiItem.Task &&
                            row.item.task.id == state.dragged?.id
                    Box(
                        modifier = if (isDragged) {
                            Modifier
                                .zIndex(1f)
                                .graphicsLayer { translationY = state.dragOffset(row.key) }
                        } else {
                            Modifier.animateItem()
                        },
                    ) {
                        val section = row.section
                        if (section != null) header(section) else task(row)
                    }
                }
            }
        }
    }
}

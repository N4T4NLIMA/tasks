package org.tasks.activities

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.tasks.R
import org.tasks.compose.components.SymbolIcon
import org.tasks.compose.components.TasksIcon
import org.tasks.filters.CaldavFilter
import org.tasks.filters.CustomFilter
import org.tasks.filters.Filter
import org.tasks.filters.FilterListItem
import org.tasks.filters.NavigationDrawerSubheader
import org.tasks.filters.PlaceFilter
import org.tasks.filters.TagFilter
import org.tasks.filters.getIcon
import org.tasks.themes.TasksIcons
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** Items can only be reordered among others of the same kind (and, for lists, same account) */
fun sameGroup(item: FilterListItem, other: FilterListItem): Boolean =
    item::class == other::class &&
        (item !is CaldavFilter || item.account == (other as CaldavFilter).account)

private fun itemKey(index: Int, item: FilterListItem): String = when (item) {
    is NavigationDrawerSubheader -> "header-${item.subheaderType}-${item.id}"
    is CaldavFilter -> "list-${item.calendar.id}"
    is TagFilter -> "tag-${item.tagData.id}"
    is CustomFilter -> "filter-${item.id}"
    is PlaceFilter -> "place-${item.place.id}"
    else -> "other-$index"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationDrawerCustomizationScreen(
    items: MutableList<FilterListItem>,
    colorOf: (Int) -> Int,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onClick: (FilterListItem) -> Unit,
    onToggle: (NavigationDrawerSubheader) -> Unit,
    onAdd: (NavigationDrawerSubheader) -> Unit,
    onError: () -> Unit,
    onDragStarted: () -> Unit,
    onDragStopped: (FilterListItem) -> Unit,
) {
    val listState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
        val source = items.getOrNull(from.index)
        val target = items.getOrNull(to.index)
        if (source != null && target != null && sameGroup(source, target)) {
            items.add(to.index, items.removeAt(from.index))
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.customize_drawer)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        SymbolIcon(
                            name = TasksIcons.ARROW_BACK,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = { OverflowMenu(onReset) },
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = padding,
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(items, key = ::itemKey) { index, item ->
                when (item) {
                    is NavigationDrawerSubheader ->
                        SubheaderRow(item, onToggle, onAdd, onError)
                    is Filter ->
                        ReorderableItem(reorderableState, key = itemKey(index, item)) { isDragging ->
                            FilterRow(
                                filter = item,
                                color = if (item.tint == 0) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    Color(colorOf(item.tint))
                                },
                                modifier = Modifier
                                    .background(
                                        if (isDragging) {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        }
                                    )
                                    .clickable { onClick(item) }
                                    .longPressDraggableHandle(
                                        onDragStarted = { onDragStarted() },
                                        onDragStopped = { onDragStopped(item) },
                                    ),
                            )
                        }
                }
            }
        }
    }
}

@Composable
private fun OverflowMenu(onReset: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    IconButton(onClick = { expanded = true }) {
        SymbolIcon(name = TasksIcons.MORE_VERT, contentDescription = null)
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.reset_sort_order)) },
            onClick = {
                expanded = false
                onReset()
            },
        )
    }
}

@Composable
private fun FilterRow(
    filter: Filter,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
    ) {
        TasksIcon(label = filter.getIcon(), tint = color)
        Text(
            text = filter.title.orEmpty(),
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 32.dp),
        )
        if (filter is CaldavFilter && filter.principals > 0) {
            Icon(
                painter = painterResource(
                    if (filter.principals == 1) {
                        R.drawable.ic_outline_perm_identity_24px
                    } else {
                        R.drawable.ic_outline_people_outline_24
                    }
                ),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SubheaderRow(
    subheader: NavigationDrawerSubheader,
    onToggle: (NavigationDrawerSubheader) -> Unit,
    onAdd: (NavigationDrawerSubheader) -> Unit,
    onError: () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (subheader.isCollapsed) -180f else 0f,
        label = "chevron",
    )
    Column {
        HorizontalDivider()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle(subheader) }
                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Text(
                text = subheader.title.orEmpty(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            SymbolIcon(
                name = TasksIcons.KEYBOARD_ARROW_UP,
                contentDescription = null,
                modifier = Modifier
                    .padding(12.dp)
                    .rotate(rotation),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (subheader.addIntentRc > 0) {
                IconButton(onClick = { onAdd(subheader) }) {
                    SymbolIcon(
                        name = TasksIcons.ADD,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (subheader.error) {
                IconButton(onClick = onError) {
                    Icon(
                        painter = painterResource(R.drawable.ic_outline_sync_problem_24px),
                        contentDescription = null,
                        tint = colorResource(R.color.overdue),
                    )
                }
            }
        }
    }
}

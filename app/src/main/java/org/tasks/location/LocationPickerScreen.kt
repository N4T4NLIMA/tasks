package org.tasks.location

import android.view.View
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.tasks.R
import org.tasks.compose.components.SymbolIcon
import org.tasks.compose.components.TasksIcon
import org.tasks.data.PlaceUsage
import org.tasks.data.entity.Place
import org.tasks.filters.PlaceFilter
import org.tasks.filters.getIcon
import org.tasks.themes.TasksIcons

@Composable
fun LocationPickerScreen(
    mapView: View,
    places: List<PlaceUsage>,
    colorOf: (Int) -> Int,
    searching: Boolean,
    query: String,
    results: List<PlaceSearchResult>,
    @DrawableRes attribution: Int,
    loading: Boolean,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onPrediction: (PlaceSearchResult) -> Unit,
    onCurrentLocation: () -> Unit,
    onSelectLocation: () -> Unit,
    onPlace: (Place) -> Unit,
    onPlaceSettings: (Place) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // the map stays composed while searching, detaching it would destroy it
        Surface(modifier = Modifier.fillMaxSize()) {
            Column {
                MapArea(mapView, onBack, onSearch, onCurrentLocation)
                Column(modifier = Modifier.navigationBarsPadding()) {
                    PickThisLocation(loading, onSelectLocation)
                }
                if (places.isNotEmpty()) {
                    RecentPlaces(places, colorOf, onPlace, onPlaceSettings)
                }
            }
        }
        if (searching) {
            BackHandler(onBack = onCloseSearch)
            SearchResults(query, results, attribution, onCloseSearch, onQueryChange, onPrediction)
        }
    }
}

@Composable
private fun ColumnScope.MapArea(
    mapView: View,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onCurrentLocation: () -> Unit,
) {
    Box(modifier = Modifier.weight(0.6f)) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
        )
        Image(
            painter = painterResource(R.drawable.ic_map_marker_select_red_48dp),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-24).dp),
        )
        ElevatedCard(
            onClick = onSearch,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.padding(4.dp)) {
                    SymbolIcon(
                        name = TasksIcons.ARROW_BACK,
                        contentDescription = stringResource(R.string.back),
                    )
                }
                Text(
                    text = stringResource(R.string.TLA_menu_search),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                SymbolIcon(
                    name = TasksIcons.SEARCH,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 16.dp),
                )
            }
        }
        FloatingActionButton(
            onClick = onCurrentLocation,
            containerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_outline_gps_fixed_24px),
                contentDescription = null,
            )
        }
    }
}

@Composable
private fun PickThisLocation(loading: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !loading, onClick = onClick)
            .padding(16.dp),
    ) {
        SymbolIcon(name = TasksIcons.PLACE, contentDescription = null)
        Text(
            text = stringResource(R.string.pick_this_location),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 32.dp),
        )
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun ColumnScope.RecentPlaces(
    places: List<PlaceUsage>,
    colorOf: (Int) -> Int,
    onPlace: (Place) -> Unit,
    onPlaceSettings: (Place) -> Unit,
) {
    HorizontalDivider()
    Text(
        text = stringResource(R.string.or_choose_a_location),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
    LazyColumn(
        modifier = Modifier
            .weight(0.4f)
            .navigationBarsPadding()
    ) {
        items(places, key = { it.place.id }) { usage ->
            val place = usage.place
            PlaceRow(
                name = place.displayName,
                address = place.displayAddress,
                onClick = { onPlace(place) },
                leading = {
                    TasksIcon(
                        label = PlaceFilter(place, 0).getIcon() ?: TasksIcons.PLACE,
                        tint = if (usage.color == 0) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            Color(colorOf(usage.color))
                        },
                    )
                },
                trailing = {
                    IconButton(onClick = { onPlaceSettings(place) }) {
                        SymbolIcon(
                            name = TasksIcons.EDIT,
                            contentDescription = stringResource(R.string.place_settings),
                        )
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchResults(
    query: String,
    results: List<PlaceSearchResult>,
    @DrawableRes attribution: Int,
    onClose: () -> Unit,
    onQueryChange: (String) -> Unit,
    onPrediction: (PlaceSearchResult) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    TextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = { Text(stringResource(R.string.TLA_menu_search)) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        SymbolIcon(
                            name = TasksIcons.ARROW_BACK,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
        modifier = Modifier.imePadding(),
    ) { padding ->
        LazyColumn(
            contentPadding = padding,
            modifier = Modifier.fillMaxSize(),
        ) {
            items(results) { result ->
                PlaceRow(
                    name = result.name.orEmpty(),
                    address = result.address,
                    onClick = { onPrediction(result) },
                    leading = { Spacer(Modifier.size(24.dp)) },
                )
            }
            item {
                if (results.isNotEmpty()) {
                    HorizontalDivider()
                }
                Image(
                    painter = painterResource(attribution),
                    contentDescription = null,
                    modifier = Modifier.padding(start = 72.dp, top = 16.dp, bottom = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun PlaceRow(
    name: String,
    address: String?,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
    ) {
        leading()
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 32.dp, vertical = 4.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!address.isNullOrEmpty() && address != name) {
                Text(
                    text = address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

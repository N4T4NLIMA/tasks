package org.tasks.location

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import android.widget.FrameLayout
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.todoroo.astrid.activity.MainActivity
import com.todoroo.astrid.activity.TaskListFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.tasks.Event
import org.tasks.PermissionUtil.verifyPermissions
import org.tasks.R
import org.tasks.activities.PlaceSettingsActivity
import org.tasks.analytics.Firebase
import org.tasks.caldav.toLikeString
import org.tasks.data.PlaceUsage
import org.tasks.data.dao.LocationDao
import org.tasks.data.entity.Place
import org.tasks.data.mapPosition
import org.tasks.dialogs.DialogBuilder
import org.tasks.extensions.Context.toast
import org.tasks.extensions.hideKeyboard
import org.tasks.filters.PlaceFilter
import org.tasks.location.MapFragment.MapFragmentCallback
import org.tasks.preferences.ActivityPermissionRequestor
import org.tasks.preferences.PermissionChecker
import org.tasks.preferences.PermissionRequestor
import org.tasks.themes.ColorProvider
import org.tasks.themes.TasksTheme
import org.tasks.themes.Theme
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class LocationPickerActivity : AppCompatActivity(), MapFragmentCallback {
    @Inject lateinit var theme: Theme
    @Inject lateinit var locationDao: LocationDao
    @Inject lateinit var permissionChecker: PermissionChecker
    @Inject lateinit var permissionRequestor: ActivityPermissionRequestor
    @Inject lateinit var dialogBuilder: DialogBuilder
    @Inject lateinit var map: MapFragment
    @Inject lateinit var geocoder: Geocoder
    @Inject lateinit var colorProvider: ColorProvider
    @Inject lateinit var locationService: LocationService
    @Inject lateinit var firebase: Firebase

    private var mapPosition: MapPosition? = null
    private var places by mutableStateOf<List<PlaceUsage>>(emptyList())
    private var results by mutableStateOf<List<PlaceSearchResult>>(emptyList())
    private var searching by mutableStateOf(false)
    private var query by mutableStateOf("")
    private var loading by mutableStateOf(false)
    private var searchJob: Job? = null
    private val viewModel: PlaceSearchViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            val currentPlace: Place? = intent.getParcelableExtra(EXTRA_PLACE)
            mapPosition = currentPlace?.mapPosition ?: intent.getParcelableExtra(EXTRA_MAP_POSITION)
        } else {
            mapPosition = savedInstanceState.getParcelable(EXTRA_MAP_POSITION)
            searching = savedInstanceState.getBoolean(EXTRA_SEARCHING)
            query = savedInstanceState.getString(EXTRA_QUERY, "")
            viewModel.restoreState(savedInstanceState)
        }
        viewModel.observe(
            this,
            { results = it },
            { returnPlace(it) },
            { handleError(it) }
        )

        val dark = theme.themeBase.isDarkTheme(this)
        val mapContainer = FrameLayout(this)
        map.init(this, this, dark, mapContainer)

        setContent {
            TasksTheme(
                theme = theme.themeBase.index,
                primary = theme.themeColor.primaryColor,
            ) {
                LocationPickerScreen(
                    mapView = mapContainer,
                    places = places,
                    colorOf = { colorProvider.getThemeColor(it, true).primaryColor },
                    searching = searching,
                    query = query,
                    results = results,
                    attribution = viewModel.getAttributionRes(dark),
                    loading = loading,
                    onBack = ::finish,
                    onSearch = ::openSearch,
                    onCloseSearch = ::closeSearch,
                    onQueryChange = ::search,
                    onPrediction = viewModel::fetch,
                    onCurrentLocation = ::currentLocation,
                    onSelectLocation = ::selectLocation,
                    onPlace = ::returnPlace,
                    onPlaceSettings = ::openPlaceSettings,
                )
            }
        }
    }

    override fun onMapReady(mapFragment: MapFragment) {
        map = mapFragment
        updateMarkers()
        if (permissionChecker.canAccessForegroundLocation()) {
            mapFragment.showMyLocation()
        }

        mapPosition
                ?.let { map.movePosition(it, false) }
                ?: moveToCurrentLocation(false)
    }

    override fun onPlaceSelected(place: Place) {
        returnPlace(place)
    }

    private fun openSearch() {
        results = emptyList()
        query = ""
        searching = true
    }

    private fun closeSearch() {
        searchJob?.cancel()
        hideKeyboard()
        searching = false
    }

    private fun search(text: String) {
        query = text
        searchJob?.cancel()
        searchJob = lifecycleScope.launch {
            delay(SEARCH_DEBOUNCE_TIMEOUT)
            viewModel.query(text, map.mapPosition)
        }
    }

    private fun openPlaceSettings(place: Place) {
        val intent = Intent(this, PlaceSettingsActivity::class.java)
        intent.putExtra(PlaceSettingsActivity.EXTRA_PLACE, place as Parcelable)
        startActivity(intent)
    }

    private fun currentLocation() {
        if (permissionRequestor.requestForegroundLocation()) {
            moveToCurrentLocation(true)
        }
    }

    override fun onRequestPermissionsResult(
            requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        if (requestCode == PermissionRequestor.REQUEST_FOREGROUND_LOCATION) {
            if (verifyPermissions(grantResults)) {
                map.showMyLocation()
                moveToCurrentLocation(true)
            } else {
                dialogBuilder
                        .newDialog(R.string.missing_permissions)
                        .setMessage(R.string.location_permission_required_location)
                        .setPositiveButton(R.string.ok, null)
                        .show()
            }
        } else {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        }
    }

    private fun selectLocation() {
        val mapPosition = map.mapPosition ?: return
        loading = true
        lifecycleScope.launch {
            try {
                returnPlace(
                    geocoder.reverseGeocode(mapPosition)
                        ?: Place(
                            latitude = mapPosition.latitude,
                            longitude = mapPosition.longitude,
                        )
                )
            } catch (e: Exception) {
                loading = false
                firebase.reportException(e)
                toast(e.message)
            }
        }
    }

    private fun moveToCurrentLocation(animate: Boolean) {
        if (!permissionChecker.canAccessForegroundLocation()) {
            return
        }
        lifecycleScope.launch {
            try {
                locationService.currentLocation()?.let { map.movePosition(it, animate) }
            } catch (e: Exception) {
                toast(e.message)
            }
        }
    }

    private fun returnPlace(place: Place?) {
        if (place == null) {
            Timber.e("Place is null")
            return
        }
        hideKeyboard()
        lifecycleScope.launch {
            var place = place
            if (place.id <= 0) {
                place = locationDao
                    .findPlace(
                        place.latitude.toLikeString(),
                        place.longitude.toLikeString()
                    )
                    ?: place.copy(id = locationDao.insert(place)).also {
                        firebase.logEvent(R.string.event_create_place)
                    }
            }
            setResult(
                Activity.RESULT_OK,
                Intent(TaskListFragment.ACTION_RELOAD)
                    .putExtra(EXTRA_PLACE, place as Parcelable?)
                    .putExtra(MainActivity.OPEN_FILTER, PlaceFilter(place))
            )
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
        // places may have been edited in the settings screen
        lifecycleScope.launch {
            places = locationDao.getPlaceUsage()
            updateMarkers()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        map.onDestroy()
    }

    private fun handleError(error: Event<String>) {
        val message = error.ifUnhandled
        if (!message.isNullOrEmpty()) {
            toast(message)
        }
    }

    private fun updateMarkers() {
        map.setMarkers(places.map(PlaceUsage::place))
    }

    override fun onPause() {
        super.onPause()
        map.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelable(EXTRA_MAP_POSITION, map.mapPosition)
        outState.putBoolean(EXTRA_SEARCHING, searching)
        outState.putString(EXTRA_QUERY, query)
        viewModel.saveState(outState)
    }

    companion object {
        const val EXTRA_PLACE = "extra_place"
        private const val EXTRA_MAP_POSITION = "extra_map_position"
        private const val EXTRA_SEARCHING = "extra_searching"
        private const val EXTRA_QUERY = "extra_query"
        private const val SEARCH_DEBOUNCE_TIMEOUT = 300L
    }
}

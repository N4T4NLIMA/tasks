package org.tasks.activities

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.lifecycleScope
import co.touchlab.kermit.Logger
import com.todoroo.astrid.adapter.SubheaderClickHandler
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch
import org.tasks.LocalBroadcastManager
import org.tasks.R
import org.tasks.analytics.Firebase
import org.tasks.caldav.BaseCaldavCalendarSettingsActivity
import org.tasks.caldav.metadata.TagMetadataSync
import org.tasks.data.dao.CaldavDao
import org.tasks.data.dao.FilterDao
import org.tasks.data.dao.LocationDao
import org.tasks.data.dao.TagDataDao
import org.tasks.data.listSettingsClass
import org.tasks.filters.CaldavFilter
import org.tasks.filters.CustomFilter
import org.tasks.filters.Filter
import org.tasks.filters.FilterListItem
import org.tasks.filters.FilterProvider
import org.tasks.filters.PlaceFilter
import org.tasks.filters.TagFilter
import org.tasks.injection.ThemedInjectingAppCompatActivity
import org.tasks.preferences.Preferences
import org.tasks.sync.SyncAdapters
import org.tasks.sync.SyncSource
import org.tasks.themes.ColorProvider
import org.tasks.themes.TasksTheme

@AndroidEntryPoint
class NavigationDrawerCustomization : ThemedInjectingAppCompatActivity() {

    @Inject lateinit var filterProvider: FilterProvider
    @Inject lateinit var subheaderClickHandler: SubheaderClickHandler
    @Inject lateinit var colorProvider: ColorProvider
    @Inject lateinit var localBroadcastManager: LocalBroadcastManager
    @Inject lateinit var preferences: Preferences
    @Inject lateinit var tagDataDao: TagDataDao
    @Inject lateinit var filterDao: FilterDao
    @Inject lateinit var caldavDao: CaldavDao
    @Inject lateinit var locationDao: LocationDao
    @Inject lateinit var firebase: Firebase
    @Inject lateinit var tagMetadataSync: TagMetadataSync
    @Inject lateinit var syncAdapters: SyncAdapters

    private val items = mutableStateListOf<FilterListItem>()
    private var dragging = false
    private val refreshReceiver = RefreshReceiver()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            TasksTheme(
                theme = tasksTheme.themeBase.index,
                primary = tasksTheme.themeColor.primaryColor,
            ) {
                NavigationDrawerCustomizationScreen(
                    items = items,
                    colorOf = { colorProvider.getThemeColor(it, true).primaryColor },
                    onBack = ::finish,
                    onReset = ::resetOrder,
                    onClick = ::onClick,
                    onToggle = subheaderClickHandler::onClick,
                    onAdd = subheaderClickHandler::onAdd,
                    onError = subheaderClickHandler::showError,
                    onDragStarted = { dragging = true },
                    onDragStopped = ::saveOrder,
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        localBroadcastManager.unregisterReceiver(refreshReceiver)
    }

    override fun onResume() {
        super.onResume()
        localBroadcastManager.registerRefreshListReceiver(refreshReceiver)
        updateFilters()
    }

    private fun updateFilters() = lifecycleScope.launch {
        val updated = filterProvider.drawerCustomizationItems()
        if (!dragging) {
            items.clear()
            items.addAll(updated)
        }
    }

    private fun resetOrder() {
        firebase.logEvent(R.string.event_settings_click, R.string.param_type to "drawer_reset")
        lifecycleScope.launch {
            filterDao.resetOrders()
            caldavDao.resetOrders()
            tagDataDao.resetOrders()
            locationDao.resetOrders()
            pushTagOrder()
            updateFilters()
        }
    }

    /** Persists the order of the group that [moved] belongs to */
    private fun saveOrder(moved: FilterListItem) {
        dragging = false
        firebase.logEvent(R.string.event_settings_click, R.string.param_type to "drawer_reorder")
        val group = items.filter { sameGroup(moved, it) }
        lifecycleScope.launch {
            // TODO: use transaction, or shift positions with a single query
            group.forEachIndexed { order, filter -> setOrder(order, filter) }
            if (moved is TagFilter) {
                pushTagOrder()
            }
            updateFilters()
        }
    }

    private suspend fun setOrder(order: Int, filter: FilterListItem) {
        when (filter) {
            is CaldavFilter -> caldavDao.setOrder(filter.calendar.id, order)
            is TagFilter -> tagDataDao.setOrder(filter.tagData.id!!, order)
            is CustomFilter -> filterDao.setOrder(filter.id, order)
            is PlaceFilter -> locationDao.setOrder(filter.place.id, order)
            else -> {}
        }
    }

    private fun pushTagOrder() {
        lifecycleScope.launch {
            try {
                tagMetadataSync.markOrderDirty()
                syncAdapters.sync(SyncSource.METADATA_CHANGE)
            } catch (e: Exception) {
                Logger.e(e) { "failed to queue tag order push" }
            }
        }
    }

    private fun onClick(item: FilterListItem?) {
        when (item) {
            is CaldavFilter ->
                Intent(this@NavigationDrawerCustomization, item.account.listSettingsClass())
                        .putExtra(BaseCaldavCalendarSettingsActivity.EXTRA_CALDAV_CALENDAR, item.calendar)
                        .putExtra(BaseCaldavCalendarSettingsActivity.EXTRA_CALDAV_ACCOUNT, item.account)
                        .apply { startActivity(this) }
            is CustomFilter ->
                Intent(this, FilterSettingsActivity::class.java)
                        .putExtra(FilterSettingsActivity.TOKEN_FILTER, item)
                        .apply(this::startActivity)
            is TagFilter ->
                Intent(this, TagSettingsActivity::class.java)
                        .putExtra(TagSettingsActivity.EXTRA_TAG_DATA, item.tagData)
                        .apply(this::startActivity)
            is PlaceFilter ->
                Intent(this, PlaceSettingsActivity::class.java)
                        .putExtra(PlaceSettingsActivity.EXTRA_PLACE, item.place as Parcelable)
                        .apply(this::startActivity)
        }
    }

    private inner class RefreshReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            val action = intent?.action
            if (LocalBroadcastManager.REFRESH == action) {
                updateFilters()
            }
        }
    }
}

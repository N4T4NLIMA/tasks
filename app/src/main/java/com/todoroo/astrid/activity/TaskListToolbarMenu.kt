package com.todoroo.astrid.activity

import android.content.Intent
import android.os.Parcelable
import android.view.MenuItem
import androidx.appcompat.content.res.AppCompatResources.getDrawable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.tasks.R
import org.tasks.activities.FilterSettingsActivity
import org.tasks.activities.PlaceSettingsActivity
import org.tasks.activities.TagSettingsActivity
import org.tasks.analytics.AnalyticsEvents
import org.tasks.board.boardOpened
import org.tasks.board.isBoardSupported
import org.tasks.caldav.BaseCaldavCalendarSettingsActivity
import org.tasks.compose.FilterSelectionActivity.Companion.launch
import org.tasks.data.fetchTasks
import org.tasks.data.listSettingsClass
import org.tasks.data.open
import org.tasks.dialogs.SortSettingsActivity
import org.tasks.extensions.Context.toast
import org.tasks.filters.AstridOrderingFilter
import org.tasks.filters.CaldavFilter
import org.tasks.filters.CustomFilter
import org.tasks.filters.PlaceFilter
import org.tasks.filters.TagFilter
import org.tasks.filters.key
import org.tasks.preferences.MainPreferences
import org.tasks.resources.getString
import org.tasks.xr.isXrSupported
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.board
import tasks.kmp.generated.resources.collapse_subtasks
import tasks.kmp.generated.resources.expand_subtasks
import timber.log.Timber

internal fun TaskListFragment.setupToolbarMenu() {
    val toolbar = binding.toolbar
    toolbar.setOnMenuItemClickListener(this)
    toolbar.overflowIcon = getDrawable(requireContext(), R.drawable.ic_outline_more_vert_24px)
    val menu = toolbar.menu
    menu.clear()
    toolbar.inflateMenu(R.menu.menu_task_list_fragment_top)
    when (filter) {
        is CaldavFilter -> R.menu.menu_caldav_list_fragment
        is CustomFilter -> R.menu.menu_custom_filter
        is TagFilter -> R.menu.menu_tag_view_fragment
        is PlaceFilter -> R.menu.menu_location_list_fragment
        else -> null
    }?.let {
        toolbar.inflateMenu(it)
    }
    if (filter is PlaceFilter) {
        toolbar.inflateMenu(R.menu.menu_location_actions)
    }
    toolbar.inflateMenu(R.menu.menu_task_list_fragment_bottom)
    val sortMenu = menu.findItem(R.id.menu_sort)
    if (!filter.supportsSorting()) {
        sortMenu.isEnabled = false
        sortMenu.setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER)
    }
    val collapse = menu.findItem(R.id.menu_collapse_subtasks)
    val expand = menu.findItem(R.id.menu_expand_subtasks)
    if (!filter.supportsSubtasks() || taskAdapter.supportsAstridSorting()) {
        collapse.isVisible = false
        expand.isVisible = false
    } else {
        lifecycleScope.launch {
            collapse.title = getString(Res.string.collapse_subtasks)
            expand.title = getString(Res.string.expand_subtasks)
        }
    }
    menu.findItem(R.id.menu_clear_completed).isVisible = filter.isWritable
    menu.findItem(R.id.menu_reschedule_overdue).isVisible = filter.isWritable
    if (isBoardSupported(requireContext())) {
        val board = menu.findItem(R.id.menu_board).setVisible(true)
        lifecycleScope.launch { board.title = getString(Res.string.board) }
    }
}

internal fun TaskListFragment.onToolbarMenuItem(item: MenuItem): Boolean {
    Timber.d("onMenuItemClick($item)")
    return when (item.itemId) {
        R.id.menu_board -> {
            firebase.boardOpened(filter, AnalyticsEvents.SOURCE_MENU, xr = isXrSupported(requireContext()))
            lifecycleScope.launch {
                parentFragmentManager.fragments
                    .filterIsInstance<TaskEditFragment>()
                    .firstOrNull()
                    ?.save(remove = false)
                mainViewModel.setTask(null)
                mainViewModel.openBoard()
            }
            true
        }
        R.id.menu_settings -> {
            settingsRequest.launch(Intent(requireContext(), MainPreferences::class.java))
            true
        }
        R.id.menu_reschedule_overdue -> {
            rescheduleOverdue()
            true
        }
        R.id.menu_sort -> {
            sortRequest.launch(
                SortSettingsActivity.getIntent(
                    requireActivity(),
                    filter.supportsManualSort(),
                    filter is AstridOrderingFilter && preferences.isAstridSortEnabled,
                    filterKey = filter.key(),
                    completedAndHiddenEnabled =
                        taskAdapter.supportsHiddenTasks() && filter.supportsHiddenTasks(),
                )
            )
            true
        }
        R.id.menu_clear_completed -> {
            lifecycleScope.launch {
                val tasks = withContext(Dispatchers.Default) {
                    listViewModel.getTasksToClear()
                }
                val countString = requireContext().resources.getQuantityString(R.plurals.Ntasks, tasks.size, tasks.size)
                if (tasks.isEmpty()) {
                    context?.toast(R.string.delete_multiple_tasks_confirmation, countString)
                } else {
                    dialogBuilder
                        .newDialog(R.string.clear_completed_tasks_confirmation)
                        .setMessage(R.string.delete_tasks_warning, countString)
                        .setPositiveButton(R.string.ok) { _, _ ->
                            lifecycleScope.launch {
                                listViewModel.markDeleted(tasks)
                                context?.toast(
                                    R.string.delete_multiple_tasks_confirmation,
                                    countString
                                )
                            }
                        }
                        .setNegativeButton(R.string.cancel, null)
                        .show()
                }
            }
            true
        }
        R.id.menu_filter_settings -> {
            listSettingsRequest.launch(
                Intent(activity, FilterSettingsActivity::class.java)
                    .putExtra(FilterSettingsActivity.TOKEN_FILTER, filter)
            )
            true
        }
        R.id.menu_caldav_list_fragment -> {
            val filter = filter as? CaldavFilter ?: return false
            listSettingsRequest.launch(
                Intent(activity, filter.account.listSettingsClass())
                    .putExtra(BaseCaldavCalendarSettingsActivity.EXTRA_CALDAV_ACCOUNT, filter.account)
                    .putExtra(BaseCaldavCalendarSettingsActivity.EXTRA_CALDAV_CALENDAR, filter.calendar)
            )
            true
        }
        R.id.menu_location_settings -> {
            val place = (filter as PlaceFilter).place
            listSettingsRequest.launch(
                Intent(activity, PlaceSettingsActivity::class.java)
                        .putExtra(PlaceSettingsActivity.EXTRA_PLACE, place as Parcelable)
            )
            true
        }
        R.id.menu_tag_settings -> {
            listSettingsRequest.launch(
                Intent(activity, TagSettingsActivity::class.java)
                        .putExtra(TagSettingsActivity.EXTRA_TAG_DATA, (filter as TagFilter).tagData)
            )
            true
        }
        R.id.menu_expand_subtasks -> {
            lifecycleScope.launch {
                withContext(Dispatchers.Default) {
                    taskSaver.setCollapsed(listViewModel.queryPreferences(filter), filter, false)
                }
            }
            true
        }
        R.id.menu_collapse_subtasks -> {
            lifecycleScope.launch {
                withContext(Dispatchers.Default) {
                    taskSaver.setCollapsed(listViewModel.queryPreferences(filter), filter, true)
                }
            }
            true
        }
        R.id.menu_open_map -> {
            (filter as PlaceFilter).place.open(context)
            true
        }
        R.id.menu_share -> {
            lifecycleScope.launch {
                val tasks = withContext(Dispatchers.Default) {
                    taskDao.fetchTasks(listViewModel.queryPreferences(filter), filter)
                }
                send(tasks)
            }
            true
        }
        else -> onOptionsItemSelected(item)
    }
}

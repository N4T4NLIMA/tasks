package com.todoroo.astrid.activity

import android.content.Intent
import android.os.Parcelable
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
import org.tasks.xr.isXrSupported
import timber.log.Timber

internal fun TaskListFragment.onToolbarAction(action: TaskListAction) {
    Timber.d("onToolbarAction($action)")
    when (action) {
        TaskListAction.BOARD -> {
            firebase.boardOpened(filter, AnalyticsEvents.SOURCE_MENU, xr = isXrSupported(requireContext()))
            lifecycleScope.launch {
                parentFragmentManager.fragments
                    .filterIsInstance<TaskEditFragment>()
                    .firstOrNull()
                    ?.save(remove = false)
                mainViewModel.setTask(null)
                mainViewModel.openBoard()
            }
        }
        TaskListAction.SETTINGS -> {
            settingsRequest.launch(Intent(requireContext(), MainPreferences::class.java))
        }
        TaskListAction.RESCHEDULE_OVERDUE -> {
            rescheduleOverdue()
        }
        TaskListAction.SORT -> {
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
        }
        TaskListAction.CLEAR_COMPLETED -> {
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
        }
        TaskListAction.FILTER_SETTINGS -> {
            listSettingsRequest.launch(
                Intent(activity, FilterSettingsActivity::class.java)
                    .putExtra(FilterSettingsActivity.TOKEN_FILTER, filter)
            )
        }
        TaskListAction.LIST_SETTINGS -> {
            val filter = filter as? CaldavFilter ?: return
            listSettingsRequest.launch(
                Intent(activity, filter.account.listSettingsClass())
                    .putExtra(BaseCaldavCalendarSettingsActivity.EXTRA_CALDAV_ACCOUNT, filter.account)
                    .putExtra(BaseCaldavCalendarSettingsActivity.EXTRA_CALDAV_CALENDAR, filter.calendar)
            )
        }
        TaskListAction.PLACE_SETTINGS -> {
            val place = (filter as PlaceFilter).place
            listSettingsRequest.launch(
                Intent(activity, PlaceSettingsActivity::class.java)
                        .putExtra(PlaceSettingsActivity.EXTRA_PLACE, place as Parcelable)
            )
        }
        TaskListAction.TAG_SETTINGS -> {
            listSettingsRequest.launch(
                Intent(activity, TagSettingsActivity::class.java)
                        .putExtra(TagSettingsActivity.EXTRA_TAG_DATA, (filter as TagFilter).tagData)
            )
        }
        TaskListAction.EXPAND_SUBTASKS -> {
            lifecycleScope.launch {
                withContext(Dispatchers.Default) {
                    taskSaver.setCollapsed(listViewModel.queryPreferences(filter), filter, false)
                }
            }
        }
        TaskListAction.COLLAPSE_SUBTASKS -> {
            lifecycleScope.launch {
                withContext(Dispatchers.Default) {
                    taskSaver.setCollapsed(listViewModel.queryPreferences(filter), filter, true)
                }
            }
        }
        TaskListAction.OPEN_MAP -> {
            (filter as PlaceFilter).place.open(context)
        }
        TaskListAction.SHARE -> {
            lifecycleScope.launch {
                val tasks = withContext(Dispatchers.Default) {
                    taskDao.fetchTasks(listViewModel.queryPreferences(filter), filter)
                }
                send(tasks)
            }
        }
    }
}

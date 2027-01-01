/*
 * Copyright (c) 2012 Todoroo Inc
 *
 * See the file "LICENSE" for the full license governing this code.
 */
package com.todoroo.astrid.activity

import android.Manifest
import org.tasks.time.startOfDay
import org.tasks.time.DateTimeUtils2.currentTimeMillis
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.app.Activity.RESULT_OK
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.core.content.IntentCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import com.todoroo.andlib.utility.AndroidUtilities
import com.todoroo.astrid.adapter.TaskAdapter
import com.todoroo.astrid.adapter.TaskAdapterProvider
import com.todoroo.astrid.service.TaskCreator
import com.todoroo.astrid.service.TaskDuplicator
import org.tasks.data.TaskMover
import com.todoroo.astrid.timers.TimerPlugin
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.tasks.LocalBroadcastManager
import org.tasks.R
import org.tasks.ShortcutManager
import org.tasks.TasksUrls
import org.tasks.analytics.Firebase
import org.tasks.compose.AlarmsDisabledBanner
import org.tasks.compose.AppUpdatedBanner
import org.tasks.compose.BlogBanner
import org.tasks.compose.FilterSelectionActivity.Companion.launch
import org.tasks.compose.FilterSelectionActivity.Companion.registerForListPickerResult
import org.tasks.compose.NotificationsDisabledBanner
import org.tasks.compose.SyncWarningGoogleTasks
import org.tasks.data.TaskContainer
import org.tasks.data.TaskSaver
import org.tasks.data.dao.CaldavDao
import org.tasks.data.dao.TagDataDao
import org.tasks.data.dao.TaskDao
import org.tasks.data.db.Database
import org.tasks.data.entity.Task
import org.tasks.data.fetchTasks
import org.tasks.data.open
import org.tasks.dialogs.DateTimePicker.Companion.newDateTimePicker
import org.tasks.dialogs.DialogBuilder
import org.tasks.dialogs.SortSettingsActivity
import org.tasks.extensions.Context.is24HourFormat
import org.tasks.extensions.Context.openAppNotificationSettings
import org.tasks.extensions.Context.openReminderSettings
import org.tasks.extensions.Context.openUri
import org.tasks.filters.AstridOrderingFilter
import org.tasks.filters.Filter
import org.tasks.filters.MyTasksFilter
import org.tasks.kmp.org.tasks.time.DateFormatter
import org.tasks.TasksBuildConfig
import org.tasks.preferences.Device
import org.tasks.preferences.Preferences
import org.tasks.resources.getString
import org.tasks.scheduling.NotificationSchedulerWork
import org.tasks.service.TaskCompleter
import org.tasks.sync.SyncAdapters
import org.tasks.sync.SyncSource
import org.tasks.tags.TagPickerActivity
import org.tasks.tasklist.CompletionMessages
import org.tasks.tasklist.TasksResults
import org.tasks.themes.ColorProvider
import org.tasks.themes.TasksTheme
import org.tasks.themes.Theme
import org.tasks.themes.ThemeColor
import org.tasks.ui.Banner
import org.tasks.ui.TaskListEvent
import org.tasks.ui.TaskListEventBus
import org.tasks.ui.TaskListViewModel
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.action_open
import timber.log.Timber
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import org.tasks.tasklist.TaskRows
import org.tasks.tasklist.TaskRowCallbacks
import org.tasks.tasklist.TaskListState
import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy

@AndroidEntryPoint
class TaskListFragment : Fragment(),
        TaskRowCallbacks {
    private val repeatConfirmationReceiver = RepeatConfirmationReceiver()

    @Inject lateinit var syncAdapters: SyncAdapters
    @Inject lateinit var preferences: Preferences
    @Inject lateinit var dialogBuilder: DialogBuilder
    @Inject lateinit var taskCreator: TaskCreator
    @Inject lateinit var timerPlugin: TimerPlugin
    @Inject lateinit var taskRows: TaskRows
    @Inject lateinit var localBroadcastManager: LocalBroadcastManager
    @Inject lateinit var device: Device
    @Inject lateinit var taskMover: TaskMover
    @Inject lateinit var taskAdapterProvider: TaskAdapterProvider
    @Inject lateinit var taskDao: TaskDao
    @Inject lateinit var taskSaver: TaskSaver
    @Inject lateinit var taskDuplicator: TaskDuplicator
    @Inject lateinit var tagDataDao: TagDataDao
    @Inject lateinit var caldavDao: CaldavDao
    @Inject lateinit var defaultThemeColor: ThemeColor
    @Inject lateinit var colorProvider: ColorProvider
    @Inject lateinit var shortcutManager: ShortcutManager
    @Inject lateinit var taskCompleter: TaskCompleter
    @Inject lateinit var firebase: Firebase
    @Inject lateinit var completionMessages: CompletionMessages
    @Inject lateinit var taskListEventBus: TaskListEventBus
    @Inject lateinit var database: Database
    @Inject lateinit var theme: Theme

    internal val listViewModel: TaskListViewModel by viewModels()
    internal val mainViewModel: MainActivityViewModel by activityViewModels()
    internal lateinit var taskAdapter: TaskAdapter
    private var listState: TaskListState? = null
    private var reportedFullyDrawn = false
    internal lateinit var filter: Filter
    private var selecting by mutableStateOf(false)
    internal var selectedCount by mutableIntStateOf(0)
        private set
    internal val snackbarHost = SnackbarHostState()
    lateinit var themeColor: ThemeColor
    internal var onClickMenu: () -> Unit = {}
    internal var insets by mutableStateOf(PaddingValues())
        private set
    internal var subtitle by mutableStateOf<String?>(null)
    internal var hasWritableList = true
    internal var hasOverdue by mutableStateOf(false)
    internal var hideBottomBar by mutableStateOf(false)
    /** Texto inicial da adição rápida; nulo quando ela está fechada. */
    internal var quickAddText by mutableStateOf<String?>(null)
    internal val listPickerLauncher = registerForListPickerResult {
        val selected = taskAdapter.getSelected()
        lifecycleScope.launch {
            taskMover.move(selected, it)
        }
        finishActionMode()
    }
    internal val settingsRequest =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            (activity as? MainActivity)?.restartActivity()
        }

    internal val sortRequest =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                result.data?.let { data ->
                    if (data.getBooleanExtra(SortSettingsActivity.EXTRA_FORCE_RELOAD, false)) {
                        (activity as? MainActivity)?.restartActivity()
                    }
                    if (data.getBooleanExtra(SortSettingsActivity.EXTRA_CHANGED_GROUP, false)) {
                        listViewModel.clearCollapsed()
                    }
                    listViewModel.invalidate()
                }
            }
        }

    internal val listSettingsRequest =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode != RESULT_OK) return@registerForActivityResult
            val data = result.data ?: return@registerForActivityResult
            when (data.action) {
                ACTION_DELETED -> lifecycleScope.launch {
                    mainViewModel.setFilter(MyTasksFilter.create())
                }
                ACTION_RELOAD ->
                    IntentCompat.getParcelableExtra(data, MainActivity.OPEN_FILTER, Filter::class.java)?.let {
                        mainViewModel.setFilter(it)
                    }
            }
        }

    private suspend fun process(event: TaskListEvent) = when (event) {
        is TaskListEvent.TaskCreated ->
            onTaskCreated(event.uuid)
        is TaskListEvent.CalendarEventCreated -> {
            val open = getString(Res.string.action_open)
            showSnackbar(
                text = getString(R.string.calendar_event_created, event.title),
                action = open,
                onAction = { context?.openUri(event.uri) },
            )
        }
    }

    internal fun onRefresh() {
        listState?.refreshing = true
        syncAdapters.sync(SyncSource.USER_INITIATED)
        // sem conta para sincronizar nada muda no estado, então o indicador é encerrado aqui
        viewLifecycleOwner.lifecycleScope.launch {
            delay(3_000)
            listState?.refreshing = listViewModel.state.value.syncOngoing
        }
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        if (savedInstanceState != null) {
            val longArray = savedInstanceState.getLongArray(EXTRA_SELECTED_TASK_IDS)
            if (longArray?.isNotEmpty() == true) {
                taskAdapter.setSelected(longArray.toList())
                startActionMode()
            }
            quickAddText = savedInstanceState.getString(EXTRA_QUICK_ADD)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!this::taskAdapter.isInitialized) {
            return
        }
        val selectedTaskIds: List<Long> = taskAdapter.getSelected()
        outState.putLongArray(EXTRA_SELECTED_TASK_IDS, selectedTaskIds.toLongArray())
        listState?.listState?.let {
            outState.putInt(EXTRA_SCROLL_INDEX, it.firstVisibleItemIndex)
            outState.putInt(EXTRA_SCROLL_OFFSET, it.firstVisibleItemScrollOffset)
        }
        outState.putString(EXTRA_QUICK_ADD, quickAddText)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        taskListEventBus
            .onEach { event ->
                try {
                    process(event)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Timber.e(e, "Failed to handle a task list event")
                }
            }
            .launchIn(viewLifecycleOwner.lifecycleScope)

        caldavDao.watchHasWritableList()
            .onEach { hasWritableList = it }
            .launchIn(viewLifecycleOwner.lifecycleScope)
    }

    fun setKeyboardOpen(open: Boolean) {
        hideBottomBar = open
    }

    fun setNavigationClickListener(onClick: () -> Unit) {
        onClickMenu = onClick
    }

    fun applyInsets(windowInsets: PaddingValues) {
        insets = windowInsets
    }

    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreateView(
            inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        filter = getFilter()
        themeColor = if (filter.tint != 0) colorProvider.getThemeColor(filter.tint, true) else defaultThemeColor
        (filter as? AstridOrderingFilter)?.filterOverride = null

        // set up list adapters
        taskAdapter = taskAdapterProvider.createTaskAdapter(filter)
        listViewModel.setFilter(filter)
        val list = TaskListState(
            adapter = taskAdapter,
            filter = filter,
            listState = LazyListState(
                savedInstanceState?.getInt(EXTRA_SCROLL_INDEX) ?: 0,
                savedInstanceState?.getInt(EXTRA_SCROLL_OFFSET) ?: 0,
            ),
            isSelecting = { isActionModeActive },
            stopSelecting = ::finishActionMode,
            toggleSelection = ::toggleSelection,
            reload = ::loadTaskListContent,
        )
        listState = list
        taskAdapter.setDataSource(list)
        lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                taskRows.dateFormatter = DateFormatter.create(requireContext().is24HourFormat)
                listViewModel.updateBannerState()
                launch {
                    listViewModel.banner.collect { banner ->
                        val wasAtTop = !list.listState.canScrollBackward
                        list.showBanner = banner != null
                        if (banner != null && wasAtTop) {
                            list.listState.requestScrollToItem(0)
                        }
                    }
                }
                if (TasksBuildConfig.DEBUG) {
                    launch {
                        database.dirtyDao().getDirtyTaskIds().collect { ids ->
                            list.dirtyTaskIds = ids.toSet()
                        }
                    }
                }
                listViewModel.state.collect {
                    val results = it.tasks
                    if (results is TasksResults.Results) {
                        list.submit(results.tasks)
                        val open = results.tasks.openCount
                        subtitle =
                            resources.getQuantityString(R.plurals.Ntasks, open, open)
                        hasOverdue = taskDao.countOverdue(currentTimeMillis().startOfDay()) > 0
                        list.refreshing = it.syncOngoing
                        reportFullyDrawn()
                    }
                }
            }
        }
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { TaskListScreen(list) }
        }
    }

    @OptIn(ExperimentalPermissionsApi::class)
    @Composable
    internal fun TaskListBanner() {
        val context = LocalContext.current
        val mainActivityState = mainViewModel.state.collectAsStateWithLifecycle().value
        val state = listViewModel.state.collectAsStateWithLifecycle().value
        val banner = listViewModel.banner.collectAsStateWithLifecycle().value
        TasksTheme(
            theme = theme.themeBase.index,
            primary = theme.themeColor.primaryColor,
        ) {
            val notificationPermissions = if (AndroidUtilities.atLeastTiramisu()) {
                rememberPermissionState(
                    Manifest.permission.POST_NOTIFICATIONS,
                    onPermissionResult = { success ->
                        if (success) {
                            NotificationSchedulerWork.enqueueWork(context)
                            listViewModel.dismissBanner(tookAction = true)
                        }
                    }
                )
            } else {
                null
            }

            if (banner != null) {
                val offsetX = remember(banner) { Animatable(0f) }
                val scope = rememberCoroutineScope()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                        .pointerInput(banner) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        if (abs(offsetX.value) > size.width * 0.4f) {
                                            val target = if (offsetX.value > 0) {
                                                size.width.toFloat()
                                            } else {
                                                -size.width.toFloat()
                                            }
                                            offsetX.animateTo(target)
                                            listViewModel.dismissBanner()
                                        } else {
                                            offsetX.animateTo(0f)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { offsetX.animateTo(0f) }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        offsetX.snapTo(offsetX.value + dragAmount)
                                    }
                                }
                            )
                        }
                ) {
                    when (banner) {
                        is Banner.NotificationsDisabled ->
                            NotificationsDisabledBanner(
                                settings = {
                                    listViewModel.dismissBanner(tookAction = true)
                                    if (notificationPermissions?.status?.shouldShowRationale == true) {
                                        context.openAppNotificationSettings()
                                    } else {
                                        notificationPermissions?.launchPermissionRequest()
                                    }
                                },
                                dismiss = { listViewModel.dismissBanner() },
                            )

                        Banner.AlarmsDisabled ->
                            AlarmsDisabledBanner(
                                settings = {
                                    listViewModel.dismissBanner(tookAction = true)
                                    context.openReminderSettings()
                                },
                                dismiss = { listViewModel.dismissBanner() },
                            )

                        Banner.WarnGoogleTasks ->
                            SyncWarningGoogleTasks(
                                moreInfo = {
                                    listViewModel.dismissBanner(tookAction = true)
                                    context.openUri(R.string.url_google_tasks)
                                },
                                dismiss = { listViewModel.dismissBanner() },
                            )

                        Banner.AppUpdated ->
                            AppUpdatedBanner(
                                whatsNew = {
                                    listViewModel.dismissBanner(tookAction = true)
                                    context.openUri(TasksUrls.CHANGELOG)
                                },
                                dismiss = { listViewModel.dismissBanner() },
                            )

                        is Banner.BlogAnnouncement ->
                            BlogBanner(
                                title = banner.post.title,
                                body = banner.post.description,
                                readMore = {
                                    listViewModel.dismissBanner(tookAction = true)
                                    context.openUri(banner.post.link)
                                },
                                dismiss = { listViewModel.dismissBanner() },
                            )

                        else -> {}
                    }
                }
            }
        }
    }

    private fun reportFullyDrawn() {
        if (!reportedFullyDrawn) {
            reportedFullyDrawn = true
            activity?.reportFullyDrawn()
        }
    }

    /** Abre o seletor de data do app para todas as tarefas atrasadas desta lista. */
    fun rescheduleOverdue() {
        lifecycleScope.launch {
            val today = currentTimeMillis().startOfDay()
            val overdue = withContext(Dispatchers.Default) {
                taskDao.fetchTasks(listViewModel.queryPreferences(filter), filter)
                    .map { it.task }
                    .filter { it.dueDate in 1 until today && !it.isCompleted && !it.readOnly }
            }
            if (overdue.isNotEmpty()) {
                newDateTimePicker(
                    preferences.getBoolean(R.string.p_auto_dismiss_datetime_list_screen, false),
                    *overdue.toTypedArray()
                ).show(parentFragmentManager, FRAG_TAG_DATE_TIME_PICKER)
            }
        }
    }


    override fun onResume() {
        super.onResume()
        listViewModel.invalidate()
        localBroadcastManager.registerTaskCompletedReceiver(repeatConfirmationReceiver)
        listState?.invalidate()
    }

    internal fun showSnackbar(text: String, action: String? = null, onAction: () -> Unit = {}) {
        lifecycleScope.launch {
            snackbarHost.currentSnackbarData?.dismiss()
            val result = snackbarHost.showSnackbar(
                message = text,
                actionLabel = action,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                onAction()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        localBroadcastManager.unregisterReceiver(repeatConfirmationReceiver)
    }

    fun loadTaskListContent() {
        listViewModel.invalidate()
    }

    fun getFilter(): Filter {
        return requireArguments().getParcelable(EXTRA_FILTER)!!
    }

    internal fun onTaskCreated(tasks: List<Task>) {
        for (task in tasks) {
            onTaskCreated(task.uuid)
        }
        loadTaskListContent()
    }

    internal fun onTaskCreated(uuid: String) {
        lifecycleScope.launch {
            taskAdapter.onTaskCreated(uuid)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        when (requestCode) {
            VOICE_RECOGNITION_REQUEST_CODE -> if (resultCode == RESULT_OK) {
                lifecycleScope.launch {
                    val match: List<String>? = data!!.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    if (!match.isNullOrEmpty() && match[0].isNotEmpty()) {
                        quickAddText = match[0].replaceFirstChar { it.uppercase(Locale.getDefault()) }
                    }
                }
            }
            REQUEST_TAG_TASKS -> if (resultCode == RESULT_OK) {
                lifecycleScope.launch {
                    tagDataDao.applyTags(
                            taskDao
                                .fetch(data!!.getSerializableExtra(TagPickerActivity.EXTRA_TASKS) as ArrayList<Long>)
                                .filterNot { it.readOnly },
                            data.getParcelableArrayListExtra(TagPickerActivity.EXTRA_PARTIALLY_SELECTED)!!,
                            data.getParcelableArrayListExtra(TagPickerActivity.EXTRA_SELECTED)!!
                    )
                    localBroadcastManager.broadcastRefresh()
                }
                finishActionMode()
            }
            else -> super.onActivityResult(requestCode, resultCode, data)
        }
    }

    internal fun onTaskListItemClicked(task: Task?) = lifecycleScope.launch {
        mainViewModel.setTask(task)
    }

    override fun onDestroyView() {
        finishActionMode()
        super.onDestroyView()
    }

    private fun showDateTimePicker(task: TaskContainer) {
        val fragmentManager = parentFragmentManager
        if (fragmentManager.findFragmentByTag(FRAG_TAG_DATE_TIME_PICKER) == null) {
            newDateTimePicker(
                preferences.getBoolean(R.string.p_auto_dismiss_datetime_list_screen, false),
                task.task)
                .show(fragmentManager, FRAG_TAG_DATE_TIME_PICKER)
        }
    }

    val isActionModeActive: Boolean
        get() = selecting

    fun startActionMode() {
        if (!selecting) {
            selecting = true
            updateModeTitle()
        }
    }

    fun finishActionMode() {
        if (!selecting) return
        selecting = false
        if (taskAdapter.numSelected > 0) {
            taskAdapter.clearSelections()
            listState?.invalidate()
        }
    }

    private fun updateModeTitle() {
        selectedCount = max(1, taskAdapter.numSelected)
    }

    internal fun setSelected(tasks: List<Long>) {
        taskAdapter.setSelected(tasks)
        updateModeTitle()
        listState?.invalidate()
    }

    override fun onCompletedTask(task: TaskContainer, newState: Boolean) {
        if (task.isReadOnly) {
            return
        }
        lifecycleScope.launch {
            taskCompleter.setComplete(task.task, newState)
            firebase.completeTask("task_list")
            taskAdapter.onCompletedTask(task.uuid, newState)
            loadTaskListContent()
        }
    }

    private fun toggleSelection(task: TaskContainer) {
        taskAdapter.toggleSelection(task)
        listState?.invalidate()
        if (taskAdapter.getSelected().isEmpty()) {
            finishActionMode()
        } else {
            updateModeTitle()
        }
    }

    override fun onLinkClicked(task: TaskContainer, url: String) =
        if (isActionModeActive) {
            toggleSelection(task)
            true
        } else {
            false
        }

    override fun onClick(task: TaskContainer) {
        if (isActionModeActive) {
            toggleSelection(task)
        } else {
            onTaskListItemClicked(task.task)
        }
    }

    override fun onClick(filter: Filter) {
        if (!isActionModeActive) {
            mainViewModel.setFilter(filter)
        }
    }

    override fun onLongPress(task: TaskContainer): Boolean {
        val list = listState ?: return false
        if (list.dragged != null) {
            return true
        }
        // dragging starts selection mode too, it ends as soon as the task moves
        val dragging = list.startDrag(task)
        startActionMode()
        if (!dragging) {
            toggleSelection(task)
        }
        return true
    }

    override fun onChangeDueDate(task: TaskContainer) {
        if (task.isReadOnly) {
            return
        }
        showDateTimePicker(task)
    }

    override fun toggleSubtasks(task: Long, collapsed: Boolean) {
        lifecycleScope.launch {
            taskSaver.setCollapsed(task, collapsed)
        }
    }

    private inner class RepeatConfirmationReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            lifecycleScope.launch {
                val message = completionMessages.create(requireContext(), intent) ?: return@launch
                showSnackbar(
                    text = message.text,
                    action = getString(R.string.DLG_undo),
                    onAction = { lifecycleScope.launch { message.undo() } },
                )
            }
        }
    }

    companion object {
        const val ACTION_RELOAD = "action_reload"
        const val ACTION_DELETED = "action_deleted"
        private const val EXTRA_SELECTED_TASK_IDS = "extra_selected_task_ids"
        private const val EXTRA_SCROLL_INDEX = "extra_scroll_index"
        private const val EXTRA_SCROLL_OFFSET = "extra_scroll_offset"
        internal const val VOICE_RECOGNITION_REQUEST_CODE = 1234
        private const val EXTRA_QUICK_ADD = "extra_quick_add"
        const val EXTRA_FILTER = "extra_filter"
        internal const val FRAG_TAG_DATE_TIME_PICKER = "frag_tag_date_time_picker"
        internal const val FRAG_TAG_PRIORITY_PICKER = "frag_tag_priority_picker"
        internal const val REQUEST_TAG_TASKS = 10106
    }
}

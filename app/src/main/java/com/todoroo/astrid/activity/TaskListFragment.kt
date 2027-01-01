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
import android.annotation.SuppressLint
import android.app.Activity.RESULT_OK
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import android.speech.RecognizerIntent
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LAYOUT_DIRECTION_LTR
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.view.ActionMode
import androidx.appcompat.widget.Toolbar
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout.OnRefreshListener
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import com.google.android.material.color.MaterialColors
import com.google.android.material.snackbar.Snackbar
import com.todoroo.andlib.utility.AndroidUtilities
import com.todoroo.astrid.adapter.TaskAdapter
import com.todoroo.astrid.adapter.TaskAdapterProvider
import com.todoroo.astrid.service.TaskCreator
import com.todoroo.astrid.service.TaskDuplicator
import org.tasks.data.TaskMover
import com.todoroo.astrid.timers.TimerPlugin
import com.todoroo.astrid.utility.Flags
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
import org.tasks.databinding.FragmentTaskListBinding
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
import org.tasks.preferences.ResourceResolver.getData
import org.tasks.resources.getString
import org.tasks.scheduling.NotificationSchedulerWork
import org.tasks.service.TaskCompleter
import org.tasks.sync.SyncAdapters
import org.tasks.sync.SyncSource
import org.tasks.tags.TagPickerActivity
import org.tasks.tasklist.CompletionMessages
import org.tasks.tasklist.BannerAdapter
import org.tasks.tasklist.DragAndDropRecyclerAdapter
import org.tasks.tasklist.SectionedDataSource
import org.tasks.tasklist.TaskViewHolder
import org.tasks.tasklist.TasksResults
import org.tasks.tasklist.ViewHolderFactory
import org.tasks.themes.ColorProvider
import org.tasks.tasklist.EmptyTaskList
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

@AndroidEntryPoint
class TaskListFragment : Fragment(), OnRefreshListener, Toolbar.OnMenuItemClickListener,
        ActionMode.Callback,
        TaskViewHolder.ViewHolderCallbacks {
    private val repeatConfirmationReceiver = RepeatConfirmationReceiver()

    @Inject lateinit var syncAdapters: SyncAdapters
    @Inject lateinit var preferences: Preferences
    @Inject lateinit var dialogBuilder: DialogBuilder
    @Inject lateinit var taskCreator: TaskCreator
    @Inject lateinit var timerPlugin: TimerPlugin
    @Inject lateinit var viewHolderFactory: ViewHolderFactory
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
    private var recyclerAdapter: DragAndDropRecyclerAdapter? = null
    private var dirtyTaskIds: Set<Long> = emptySet()
    private var reportedFullyDrawn = false
    private val bannerAdapter = BannerAdapter()
    internal lateinit var filter: Filter
    private var mode: ActionMode? = null
    lateinit var themeColor: ThemeColor
    internal var onClickMenu: () -> Unit = {}
    internal lateinit var binding: FragmentTaskListBinding
    private var windowInsets: PaddingValues? = null
    private var recyclerViewState: Parcelable? = null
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
            makeSnackbar(R.string.calendar_event_created, event.title)
                ?.setAction(open) { context?.openUri(event.uri) }
                ?.show()
        }
    }

    override fun onRefresh() {
        syncAdapters.sync(SyncSource.USER_INITIATED)
        // sem conta para sincronizar nada muda no estado, então o indicador é encerrado aqui
        viewLifecycleOwner.lifecycleScope.launch {
            delay(3_000)
            val ongoing = listViewModel.state.value.syncOngoing
            binding.bodyStandard.swipeLayout.isRefreshing = ongoing
            binding.bodyEmpty.swipeLayoutEmpty.isRefreshing = ongoing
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
            recyclerViewState = savedInstanceState.getParcelable(EXTRA_RECYCLER_STATE)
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
        val state = recyclerViewState
            ?: binding.bodyStandard.recyclerView.layoutManager?.onSaveInstanceState()
        outState.putParcelable(EXTRA_RECYCLER_STATE, state)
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

    @SuppressLint("PrivateResource")
    fun applyInsets(windowInsets: PaddingValues) {
        if (this::binding.isInitialized) {
            applyInsetsInternal(windowInsets)
        } else {
            this.windowInsets = windowInsets
        }
    }

    private fun applyInsetsInternal(windowInsets: PaddingValues) {
        val density = resources.displayMetrics.density
        val viewLayoutDir = view?.layoutDirection ?: resources.configuration.layoutDirection
        val composeLayoutDirection =
            if (viewLayoutDir == View.LAYOUT_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr
        val topInset = (windowInsets.calculateTopPadding().value * density).toInt()
        val bottomInset = (windowInsets.calculateBottomPadding().value * density).toInt()
        val (startInset, endInset) =
            (windowInsets.calculateStartPadding(composeLayoutDirection).value * density).toInt().let {
            if (viewLayoutDir == LAYOUT_DIRECTION_LTR) it to 0 else 0 to it
        }
        with(binding.toolbar) {
            val actionBarHeight = TypedValue.complexToDimensionPixelSize(
                getData(requireContext(), android.R.attr.actionBarSize),
                resources.displayMetrics
            )
            val params = layoutParams
            params.height = actionBarHeight + topInset
            layoutParams = params
            updatePadding(top = topInset)
        }
        binding.taskListCoordinator.updatePadding(
            left = startInset,
            right = endInset,
        )
        binding.bottomBar.updatePadding(bottom = bottomInset)
        val scrimLayoutParams = binding.systemBarScrim.layoutParams
        scrimLayoutParams.height = bottomInset
        binding.systemBarScrim.layoutParams = scrimLayoutParams
    }

    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreateView(
            inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentTaskListBinding.inflate(inflater, container, false)
        windowInsets?.let { applyInsetsInternal(it) }
        filter = getFilter()
        val swipeRefreshLayout: SwipeRefreshLayout
        val emptyRefreshLayout: SwipeRefreshLayout
        val recyclerView: RecyclerView
        with (binding) {
            swipeRefreshLayout = bodyStandard.swipeLayout
            emptyRefreshLayout = bodyEmpty.swipeLayoutEmpty
            recyclerView = bodyStandard.recyclerView
        }
        themeColor = if (filter.tint != 0) colorProvider.getThemeColor(filter.tint, true) else defaultThemeColor
        (filter as? AstridOrderingFilter)?.filterOverride = null

        // set up list adapters
        taskAdapter = taskAdapterProvider.createTaskAdapter(filter)
        listViewModel.setFilter(filter)
        (recyclerView.itemAnimator as DefaultItemAnimator).supportsChangeAnimations = false
        // ListDetailPaneScaffold in adaptive-layout 1.2 briefly measures 0x0 without AnimatedPane,
        // which causes recycler view to lose scroll position. AnimatedPane was janky, and this is
        // getting replaced eventually, so here is a hack
        recyclerView.layoutManager = object : LinearLayoutManager(context) {
            override fun onLayoutChildren(recycler: RecyclerView.Recycler, state: RecyclerView.State) {
                if (height > 0) {
                    super.onLayoutChildren(recycler, state)
                }
            }
        }

        val baseFooterHeight = resources.getDimensionPixelSize(R.dimen.task_list_footer_height)
        val additionalFabSpace = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            96f,
            resources.displayMetrics
        ).toInt()
        recyclerView.updatePadding(bottom = baseFooterHeight + additionalFabSpace)
        lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewHolderFactory.dateFormatter = DateFormatter.create(requireContext().is24HourFormat)
                listViewModel.updateBannerState()
                launch {
                    listViewModel.banner.collect { banner ->
                        val wasAtTop = !recyclerView.canScrollVertically(-1)
                        bannerAdapter.showBanner = banner != null
                        if (banner != null && wasAtTop) {
                            recyclerView.scrollToPosition(0)
                        }
                    }
                }
                if (TasksBuildConfig.DEBUG) {
                    launch {
                        database.dirtyDao().getDirtyTaskIds().collect { ids ->
                            dirtyTaskIds = ids.toSet()
                            recyclerAdapter?.dirtyTaskIds = dirtyTaskIds
                        }
                    }
                }
                listViewModel.state.collect {
                    val results = it.tasks
                    if (results is TasksResults.Results) {
                        submitList(results.tasks)
                        val open = results.tasks.openCount
                        binding.toolbar.subtitle =
                            resources.getQuantityString(R.plurals.Ntasks, open, open)
                        hasOverdue = taskDao.countOverdue(currentTimeMillis().startOfDay()) > 0
                        if (results.tasks.isEmpty()) {
                            swipeRefreshLayout.visibility = View.GONE
                            emptyRefreshLayout.visibility = View.VISIBLE
                        } else {
                            swipeRefreshLayout.visibility = View.VISIBLE
                            emptyRefreshLayout.visibility = View.GONE
                        }
                        swipeRefreshLayout.isRefreshing = it.syncOngoing
                        emptyRefreshLayout.isRefreshing = it.syncOngoing
                        reportFullyDrawn()
                    }
                }
            }
        }
        setupRefresh(swipeRefreshLayout)
        setupRefresh(emptyRefreshLayout)
        binding.bodyEmpty.emptyState.setContent {
            TasksTheme(
                theme = theme.themeBase.index,
                primary = theme.themeColor.primaryColor,
            ) {
                EmptyTaskList()
            }
        }
        binding.toolbar.title = filter.title
        binding.toolbar.setTitleTextAppearance(requireContext(), R.style.TextAppearance_Tasks_ListTitle)
        binding.toolbar.setSubtitleTextAppearance(requireContext(), com.google.android.material.R.style.TextAppearance_Material3_BodyMedium)
        binding.toolbar.setTitleTextColor(MaterialColors.getColor(requireContext(), com.google.android.material.R.attr.colorOnSurface, 0))
        binding.toolbar.setSubtitleTextColor(MaterialColors.getColor(requireContext(), com.google.android.material.R.attr.colorOnSurfaceVariant, 0))
        val typedValue = TypedValue()
        requireContext().theme.resolveAttribute(android.R.attr.colorBackground, typedValue, true)
        val scrimColor = typedValue.data
        binding.systemBarScrim.setBackgroundColor((scrimColor and 0x00FFFFFF) or 0xCC000000.toInt()) // 80% opacity
        setupBottomBar()
        setupToolbarMenu()
        bannerAdapter.content = {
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
        ViewCompat.requestApplyInsets(binding.toolbar)
        return binding.root
    }

    private fun reportFullyDrawn() {
        if (!reportedFullyDrawn) {
            reportedFullyDrawn = true
            activity?.reportFullyDrawn()
        }
    }

    private fun submitList(tasks: SectionedDataSource) {
        if (recyclerAdapter !is DragAndDropRecyclerAdapter) {
            setAdapter(
                    DragAndDropRecyclerAdapter(
                        adapter = taskAdapter,
                        recyclerView = binding.bodyStandard.recyclerView,
                        viewHolderFactory = viewHolderFactory,
                        taskList = this,
                        tasks = tasks,
                        preferences = preferences,
                        toggleCollapsed = { listViewModel.toggleCollapsed(it) },
                    )
            )
        } else {
            recyclerAdapter?.submitList(tasks)
        }
    }

    private fun setAdapter(adapter: DragAndDropRecyclerAdapter) {
        recyclerAdapter = adapter
        adapter.dirtyTaskIds = dirtyTaskIds
        adapter.dirtyColor = themeColor.primaryColor
        binding.bodyStandard.recyclerView.adapter = ConcatAdapter(bannerAdapter, adapter)
        taskAdapter.setDataSource(adapter)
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

    override fun onMenuItemClick(item: MenuItem) = onToolbarMenuItem(item)

    private fun setupRefresh(layout: SwipeRefreshLayout) {
        layout.setOnRefreshListener(this)
        layout.setColorSchemeColors(
                colorProvider.getPriorityColor(0),
                colorProvider.getPriorityColor(1),
                colorProvider.getPriorityColor(2),
                colorProvider.getPriorityColor(3))
    }

    override fun onResume() {
        super.onResume()
        listViewModel.invalidate()
        localBroadcastManager.registerTaskCompletedReceiver(repeatConfirmationReceiver)
        recyclerAdapter?.let { it.notifyItemRangeChanged(0, it.itemCount) }
        recyclerViewState?.let { state ->
            binding.bodyStandard.recyclerView.layoutManager?.onRestoreInstanceState(state)
            recyclerViewState = null
        }
    }

    internal fun makeSnackbar(@StringRes res: Int, vararg args: Any?): Snackbar? {
        return makeSnackbar(getString(res, *args))
    }

    internal fun makeSnackbar(text: String): Snackbar? = activity?.let {
        Snackbar.make(binding.taskListCoordinator, text, 4000)
                .setAnchorView(R.id.bottom_bar)
                .setBackgroundTint(it.getColor(R.color.dialog_background))
                .setTextColor(MaterialColors.getColor(it, com.google.android.material.R.attr.colorOnSurface, 0))
                .setActionTextColor(themeColor.primaryColor)
            .apply {
                val offset = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    16f,
                    context.resources.displayMetrics
                )
                view.translationY = -offset
            }
    }

    override fun onPause() {
        super.onPause()
        recyclerViewState = binding.bodyStandard.recyclerView.layoutManager?.onSaveInstanceState()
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

    override fun onCreateActionMode(actionMode: ActionMode, menu: Menu): Boolean {
        val inflater = actionMode.menuInflater
        inflater.inflate(R.menu.menu_multi_select, menu)
        if (filter.isReadOnly) {
            listOf(R.id.edit_tags, R.id.move_tasks, R.id.reschedule, R.id.copy_tasks, R.id.delete)
                .forEach { menu.findItem(it).isVisible = false }
        }
        return true
    }

    override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean {
        return false
    }

    override fun onActionItemClicked(mode: ActionMode, item: MenuItem) = onMultiSelectItem(item)

    override fun onDestroyView() {
        finishActionMode()
        super.onDestroyView()
    }

    override fun onDestroyActionMode(mode: ActionMode) {
        this.mode = null
        if (taskAdapter.numSelected > 0) {
            taskAdapter.clearSelections()
            recyclerAdapter?.notifyDataSetChanged()
        }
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
        get() = mode != null

    fun startActionMode() {
        if (mode == null) {
            mode = (activity as AppCompatActivity).startSupportActionMode(this)
            updateModeTitle()
            Flags.set(Flags.TLFP_NO_INTERCEPT_TOUCH)
        }
    }

    fun finishActionMode() {
        mode?.finish()
    }

    fun updateModeTitle() {
        if (mode != null) {
            val count = max(1, taskAdapter.numSelected)
            mode!!.title = count.toString()
        }
    }

    internal fun setSelected(tasks: List<Long>) {
        taskAdapter.setSelected(tasks)
        updateModeTitle()
        recyclerAdapter?.notifyDataSetChanged()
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

    override fun onLinkClicked(vh: TaskViewHolder, url: String) =
        if (isActionModeActive) {
            recyclerAdapter?.toggle(vh)
            true
        } else {
            false
        }

    override fun onClick(taskViewHolder: TaskViewHolder) {
        if (isActionModeActive) {
            recyclerAdapter?.toggle(taskViewHolder)
        } else {
            onTaskListItemClicked(taskViewHolder.task.task)
        }
    }

    override fun onClick(filter: Filter) {
        if (!isActionModeActive) {
            mainViewModel.setFilter(filter)
        }
    }

    override fun onLongPress(taskViewHolder: TaskViewHolder): Boolean {
        if (recyclerAdapter?.dragAndDropEnabled() != true) {
            startActionMode()
        }
        if (isActionModeActive && !taskViewHolder.moving) {
            recyclerAdapter?.toggle(taskViewHolder)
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
                makeSnackbar(message.text)
                    ?.setAction(R.string.DLG_undo) { lifecycleScope.launch { message.undo() } }
                    ?.show()
            }
        }
    }

    companion object {
        const val ACTION_RELOAD = "action_reload"
        const val ACTION_DELETED = "action_deleted"
        private const val EXTRA_SELECTED_TASK_IDS = "extra_selected_task_ids"
        private const val EXTRA_RECYCLER_STATE = "extra_recycler_state"
        internal const val VOICE_RECOGNITION_REQUEST_CODE = 1234
        private const val EXTRA_QUICK_ADD = "extra_quick_add"
        const val EXTRA_FILTER = "extra_filter"
        internal const val FRAG_TAG_DATE_TIME_PICKER = "frag_tag_date_time_picker"
        internal const val FRAG_TAG_PRIORITY_PICKER = "frag_tag_priority_picker"
        internal const val REQUEST_TAG_TASKS = 10106
    }
}

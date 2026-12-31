package org.tasks.compose.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Surface
import org.tasks.xr.SpatialControls
import org.tasks.xr.SpatialSidePanel
import org.tasks.xr.PanelSide
import androidx.compose.runtime.CompositionLocalProvider
import tasks.kmp.generated.resources.close
import tasks.kmp.generated.resources.settings
import androidx.compose.foundation.background
import androidx.compose.ui.input.key.key
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.toSize
import org.jetbrains.compose.resources.stringResource
import org.tasks.board.BoardCard
import org.tasks.board.BoardColumn
import org.tasks.board.BoardDrop
import org.tasks.board.BoardViewModel
import org.tasks.compose.TasksDialog
import org.tasks.compose.components.SymbolIcon
import org.tasks.themes.TasksIcons
import org.tasks.xr.LocalSpatialControls
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.board_full_space
import tasks.kmp.generated.resources.board_home_space
import kotlin.math.min

@Composable
fun BoardScreen(
    state: BoardViewModel.State,
    onDrop: (BoardDrop) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onCardClick: ((BoardCard) -> Unit)? = null,
    onToggleSubtasks: ((BoardCard) -> Unit)? = null,
    onToggleGroup: (BoardColumn, Long) -> Unit = { _, _ -> },
    startPanel: (@Composable (closePanel: () -> Unit) -> Unit)? = null,
    editor: (@Composable () -> Unit)? = null,
    onDismissEditor: () -> Unit,
    settings: BoardSettings? = BoardSettings(),
    onSettingsChange: ((update: (BoardSettings) -> BoardSettings) -> Unit)? = null,
    onNewTask: (() -> Unit)? = null,
    onSort: (() -> Unit)? = null,
    onFullSpaceRequested: (Boolean) -> Unit = {},
) {
    val spatial = LocalSpatialControls.current
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val openSettings: (() -> Unit)? = onSettingsChange?.takeIf { settings != null }?.let { { showSettings = true } }
    val fullSpace = spatial?.isFullSpace == true
    val actions: @Composable () -> Unit = {
        BoardActions(
            spatial = spatial,
            fullSpace = fullSpace,
            onSettings = openSettings,
            onClose = onBack,
            onFullSpaceRequested = onFullSpaceRequested,
        )
    }
    DisposableEffect(spatial) {
        val registration = spatial?.holdFullSpace()
        onDispose { registration?.release() }
    }
    val windowSize = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.toSize().toDpSize() }
    val dialogHeight = min(windowSize.height * 0.9f, 880.dp)
    fun dialogWidth(preferred: Dp) = min(preferred, windowSize.width - 32.dp).coerceAtLeast(0.dp)
    var showPicker by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(fullSpace, startPanel == null) {
        if (fullSpace || startPanel == null) showPicker = false
    }
    var showDockedPanel by rememberSaveable { mutableStateOf(true) }
    if (fullSpace && startPanel != null && showDockedPanel) {
        DockedPanel(spatial = spatial, side = PanelSide.START, width = 360.dp) { startPanel {} }
    }
    if (showPicker && startPanel != null && !fullSpace) {
        BoardDialog(onDismiss = { showPicker = false }) {
            DialogSurface(width = dialogWidth(400.dp), height = dialogHeight) { startPanel { showPicker = false } }
        }
    }
    if (showSettings && onSettingsChange != null && settings != null) {
        BoardDialog(onDismiss = { showSettings = false }) {
            BoardSettingsContent(
                settings = settings,
                onChange = onSettingsChange,
                onDone = { showSettings = false },
                width = dialogWidth(480.dp),
                maxHeight = dialogHeight,
            )
        }
    }
    val dockEditor = fullSpace && remember(editor != null) { fullSpace }
    var dockedEditorComposed by remember { mutableStateOf(false) }
    var dialogEditorComposed by remember { mutableStateOf(false) }
    if (editor != null && dockEditor && !dialogEditorComposed) {
        DockedPanel(spatial = spatial, side = PanelSide.END, width = 480.dp) {
            TrackComposed { dockedEditorComposed = it }
            editor()
        }
    } else if (editor != null && !dockEditor && !dockedEditorComposed) {
        BoardDialog(onDismiss = onDismissEditor) {
            DialogSurface(width = dialogWidth(600.dp), height = dialogHeight) {
                TrackComposed { dialogEditorComposed = it }
                editor()
            }
        }
    }
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(boardPalette().board)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
    ) {
        CompositionLocalProvider(LocalBoardSettings provides (settings ?: BoardSettings())) {
        key(state.key) {
        Whiteboard(
            state = state,
            settingsLoaded = settings != null,
            onDrop = onDrop,
            onCardClick = onCardClick,
            onToggleSubtasks = onToggleSubtasks,
            onToggleGroup = onToggleGroup,
            title = state.title,
            titleTint = state.tint,
            onMenuClick = when {
                startPanel == null -> null
                fullSpace -> { { showDockedPanel = !showDockedPanel } }
                else -> { { showPicker = true } }
            },
            actions = actions,
            onNewTask = onNewTask,
            onSort = onSort,
            onBoardTap = if (dockEditor && editor != null) onDismissEditor else null,
            openWhileDragging = fullSpace,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        }
        }
    }
}

internal val LocalBoardSettings = staticCompositionLocalOf { BoardSettings() }

@Composable
private fun BoardDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    TasksDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        content = content,
    )
}

@Composable
private fun TrackComposed(onChange: (Boolean) -> Unit) {
    val current by rememberUpdatedState(onChange)
    DisposableEffect(Unit) {
        current(true)
        onDispose { current(false) }
    }
}

@Composable
private fun DockedPanel(
    spatial: SpatialControls,
    side: PanelSide,
    width: Dp,
    content: @Composable () -> Unit,
) {
    SpatialSidePanel(spatial = spatial, side = side, width = width) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxSize(),
        ) {
            content()
        }
    }
}

@Composable
private fun DialogSurface(width: Dp, height: Dp, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.size(width, height),
    ) {
        content()
    }
}

@Composable
private fun BoardActions(
    spatial: SpatialControls?,
    fullSpace: Boolean,
    onSettings: (() -> Unit)?,
    onClose: () -> Unit,
    onFullSpaceRequested: (Boolean) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (spatial != null && fullSpace) {
            BoardButton(
                icon = TasksIcons.CLOSE_FULLSCREEN,
                contentDescription = stringResource(Res.string.board_home_space),
                onClick = {
                    onFullSpaceRequested(false)
                    spatial.requestHomeSpace()
                },
            )
        } else if (spatial != null) {
            BoardButton(
                icon = TasksIcons.OPEN_IN_FULL,
                contentDescription = stringResource(Res.string.board_full_space),
                onClick = {
                    onFullSpaceRequested(true)
                    spatial.requestFullSpace()
                },
            )
        }
        if (onSettings != null) {
            BoardButton(
                icon = TasksIcons.SETTINGS,
                contentDescription = stringResource(Res.string.settings),
                onClick = onSettings,
            )
        }
        BoardButton(
            icon = TasksIcons.CLEAR,
            contentDescription = stringResource(Res.string.close),
            onClick = onClose,
        )
    }
}

@Composable
private fun BoardButton(icon: String, contentDescription: String, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        shape = CircleShape,
        modifier = Modifier.size(52.dp),
    ) {
        SymbolIcon(icon, contentDescription = contentDescription)
    }
}

package org.tasks.compose.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import org.tasks.kmp.formatNumber
import androidx.compose.foundation.border
import org.tasks.themes.contentColor
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.CompositionLocalProvider
import tasks.kmp.generated.resources.settings
import androidx.compose.foundation.background
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.tasks.board.BoardCard
import org.tasks.board.MAX_PILE_LAYERS
import org.tasks.compose.components.SymbolIcon
import org.tasks.data.TaskContainer
import org.tasks.data.entity.Task
import org.tasks.themes.ColorTone
import org.tasks.themes.tonalColor
import org.tasks.themes.TasksIcons
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.collapse_subtasks
import tasks.kmp.generated.resources.expand_subtasks
import tasks.kmp.generated.resources.no_title

@Composable
internal fun StickyNotePreview(title: String, settings: BoardSettings, width: Dp) {
    CompositionLocalProvider(LocalBoardSettings provides settings) {
        StickyNote(
            card = BoardCard(TaskContainer(Task(title = title)), color = 0),
            width = width * settings.noteSize.scale,
            height = STICKY_HEIGHT * settings.noteSize.scale,
            lifted = false,
        )
    }
}

@Composable
internal fun StickyNote(
    card: BoardCard,
    width: Dp,
    height: Dp,
    lifted: Boolean,
    modifier: Modifier = Modifier,
    textAtBottom: Boolean = false,
    hovered: Boolean = false,
    interactive: Boolean = false,
    onOpen: ((BoardCard) -> Unit)? = null,
    onToggle: ((BoardCard) -> Unit)? = null,
) {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val latestCard by rememberUpdatedState(card)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val paper = stickyColor(card.color, isDarkBoard())
    val title = card.task.title?.takeIf { it.isNotBlank() }
    val hover by animateFloatAsState(
        targetValue = if (hovered && !lifted) 1f else 0f,
        animationSpec = tween(durationMillis = HOVER_MILLIS),
    )
    val settings = LocalBoardSettings.current
    val tilt = remember(card.id) { tilt(card.id) }
    val children = card.subtaskCount
    val layers = card.pileLayers()
    val toggleLabel = stringResource(
        if (card.subtasksExpanded) Res.string.collapse_subtasks else Res.string.expand_subtasks
    )
    val toggle = remember(onToggle, children > 0, toggleLabel) {
        onToggle?.takeIf { children > 0 }?.let {
            CustomAccessibilityAction(toggleLabel) {
                it(latestCard)
                true
            }
        }
    }
    val pressed = remember { mutableSetOf<Key>() }
    val openable = remember(interactive, onOpen, toggle) {
        if (!interactive) {
            Modifier
        } else {
            Modifier.openable(onOpen?.let { { it(latestCard) } }, toggle, interactions, pressed)
        }
    }
    val padding = 10.dp
    val lineHeight = STICKY_LINE_HEIGHT * settings.textSize.scale
    val chipRow = !textAtBottom && children > 0
    val lines = with(LocalDensity.current) {
        val chips = if (chipRow) CHIP_ROW_HEIGHT else 0.dp
        ((height - padding * 2 - chips).toPx() / lineHeight.toPx()).toInt().coerceIn(1, 4)
    }
    Box(
        modifier = modifier
            .then(openable)
            .size(width, height)
            .graphicsLayer {
                rotationZ = if (lifted) 0f else tilt * (1 - 0.5f * hover)
                scaleX = 1f + 0.03f * hover
                scaleY = 1f + 0.03f * hover
                translationY = -2.dp.toPx() * hover
                clip = false
            },
    ) {
        val dark = isDarkBoard()
        for (depth in layers downTo 1) {
            val layer = (card.pileColors.getOrNull(depth - 1) ?: card.pileColors.lastOrNull())
                ?.let { stickyColor(it, dark) }
                ?: paper
            Box(
                Modifier
                    .size(width, height)
                    .graphicsLayer {
                        translationX = PILE_STEP_X.toPx() * depth * if (rtl) -1 else 1
                        translationY = PILE_STEP_Y.toPx() * depth
                        rotationZ = PILE_TILTS[depth] * if (rtl) -1 else 1
                        shadowElevation = 3.dp.toPx()
                        shape = RectangleShape
                    }
                    .background(layer.paperBrush()),
            )
        }
        Box(
            modifier = Modifier
                .size(width, height)
                .graphicsLayer {
                    shadowElevation = if (lifted) 18.dp.toPx() else (3 + 5 * hover).dp.toPx()
                    shape = RectangleShape
                    clip = false
                }
                .background(paper.paperBrush())
                .then(if (focused && !lifted) Modifier.border(2.dp, paper.ink().copy(alpha = 0.7f)) else Modifier)
                .padding(horizontal = STICKY_PADDING_X, vertical = padding),
        ) {
            Text(
                text = title ?: stringResource(Res.string.no_title),
                color = if (title != null) paper.ink() else paper.ink().copy(alpha = 0.6f),
                fontFamily = settings.font.family,
                fontSize = STICKY_TEXT_SIZE * settings.textSize.scale,
                lineHeight = lineHeight,
                maxLines = if (textAtBottom) 1 else lines,
                overflow = TextOverflow.Ellipsis,
                modifier = when {
                    textAtBottom -> Modifier
                        .align(Alignment.BottomStart)
                        .padding(end = if (children > 0) TOGGLE_RESERVED else 0.dp)
                    chipRow -> Modifier
                        .align(Alignment.CenterStart)
                        .padding(bottom = CHIP_ROW_HEIGHT)
                    else -> Modifier.align(Alignment.CenterStart)
                },
            )
            if (children > 0) {
                SubtaskToggle(
                    count = children,
                    expanded = card.subtasksExpanded,
                    ink = paper.ink(),
                    modifier = Modifier.align(if (chipRow) Alignment.BottomStart else Alignment.BottomEnd),
                )
            }
        }
    }
}

@Composable
private fun SubtaskToggle(count: Int, expanded: Boolean, ink: Color, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .border(1.dp, ink.copy(alpha = 0.6f), MaterialTheme.shapes.small)
            .padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
    ) {
        Text(
            text = formatNumber(count),
            color = ink,
            style = MaterialTheme.typography.labelMedium,
        )
        SymbolIcon(
            if (expanded) TasksIcons.KEYBOARD_ARROW_UP else TasksIcons.KEYBOARD_ARROW_DOWN,
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
internal fun Placeholder(width: Dp, height: Dp, palette: BoardPalette, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(width, height)
            .drawBehind {
                val stroke = 2.dp.toPx()
                drawRect(palette.board)
                drawRoundRect(
                    color = palette.marker.copy(alpha = 0.35f),
                    topLeft = Offset(stroke, stroke),
                    size = Size(size.width - 2 * stroke, size.height - 2 * stroke),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx())),
                    ),
                )
            },
    )
}

internal fun stickyColor(color: Int, dark: Boolean): Color = when {
    dark -> Color(tonalColor(if (color == 0) StickyYellow.toArgb() else color, ColorTone.DARK_CHIP))
    color == 0 -> StickyYellow
    else -> lerp(Color(color).copy(alpha = 1f), Color.White, 0.35f)
}

@Composable
internal fun isDarkBoard() = MaterialTheme.colorScheme.surface.luminance() < 0.5f

internal fun Color.paperBrush() = Brush.verticalGradient(
    0f to lerp(this, Color.Black, 0.07f),
    0.18f to this,
    0.85f to this,
    1f to lerp(this, Color.Black, 0.04f),
)

internal fun Color.ink() = Color(contentColor(toArgb()))

private fun tilt(id: Long) = ((id * 37 % 9).toInt() - 4) * 0.55f

private val PILE_TILTS = floatArrayOf(-1.5f, 2.5f, -3.5f)

internal val PILE_STEP_X = 5.dp
internal val PILE_STEP_Y = 6.dp

internal fun BoardCard.pileLayers() = when {
    subtasksExpanded || subtaskCount <= 0 -> 0
    else -> subtaskCount.coerceAtMost(MAX_PILE_LAYERS)
}

internal val STICKY_PADDING_X = 12.dp
internal val TOGGLE_RESERVED = 56.dp
private val CHIP_ROW_HEIGHT = 28.dp
internal const val MAX_INDENT_LEVELS = 3

private val StickyYellow = Color(0xFFFFF27A)

internal val STICKY_HEIGHT = 132.dp
internal val STICKY_TEXT_SIZE = 20.sp
internal val STICKY_LINE_HEIGHT = 22.sp

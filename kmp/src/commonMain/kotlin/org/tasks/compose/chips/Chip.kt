package org.tasks.compose.chips

import org.tasks.themes.TasksIcons
import org.tasks.compose.components.SymbolIcon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.tasks.compose.components.TasksIcon
import org.tasks.filters.Filter
import org.tasks.filters.TagFilter
import org.tasks.themes.isDarkTheme
import org.tasks.themes.contentColor
import org.tasks.compose.components.iconOr

/** Na lista de tarefas os chips viram texto discreto, sem fundo. */
val LocalQuietChips = staticCompositionLocalOf { false }

@Composable
fun Chip(
    icon: String?,
    name: String?,
    theme: Int,
    showText: Boolean,
    showIcon: Boolean,
    onClick: () -> Unit,
    colorProvider: (Int) -> Int,
    clear: (() -> Unit)? = null,
) {
    val quiet = LocalQuietChips.current
    Chip(
        color = remember(theme, quiet) {
            val color = colorProvider(theme)
            // sem cor própria: no modo discreto usa a cor padrão do texto
            if (quiet && color == colorProvider(0)) Color.Unspecified else Color(color)
        },
        text = if (showText) name else null,
        icon = if (showIcon && icon != null) icon else null,
        onClick = onClick,
        clear = clear,
    )
}

@Composable
fun Chip(
    text: String? = null,
    icon: String? = null,
    color: Color,
    onClick: () -> Unit = {},
    enabled: Boolean = true,
    clear: (() -> Unit)? = null,
) {
    val quiet = LocalQuietChips.current
    val onColor = when {
        !quiet -> Color(contentColor(color.toArgb()))
        color == Color.Unspecified || color == MaterialTheme.colorScheme.surfaceContainerHighest ->
            MaterialTheme.colorScheme.onSurfaceVariant
        else -> color
    }
    CompositionLocalProvider(
        LocalMinimumInteractiveComponentSize provides Dp.Unspecified
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = MaterialTheme.shapes.small,
            color = if (quiet) Color.Transparent else color,
            modifier = Modifier.defaultMinSize(minHeight = if (quiet) 20.dp else 26.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (quiet) 3.dp else 4.dp),
                modifier = Modifier.padding(
                    horizontal = if (quiet) 0.dp else 8.dp,
                    vertical = if (quiet) 2.dp else 4.dp,
                ),
            ) {
                icon?.let {
                    TasksIcon(label = it, tint = onColor, size = if (quiet) 14.dp else 18.dp)
                }
                text?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = onColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                clear?.let { onClearClick ->
                    SymbolIcon(
                        name = TasksIcons.CANCEL,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onClearClick() },
                        contentDescription = null,
                        tint = onColor,
                    )
                }
            }
        }
    }
}

@Composable
fun FilterChip(
    filter: Filter,
    defaultIcon: String,
    showText: Boolean,
    showIcon: Boolean,
    onClick: (Filter) -> Unit,
    colorProvider: (Int) -> Int,
) {
    val icon = filter.icon.iconOr(defaultIcon)
    // etiquetas sem cor própria ficam verdes para se distinguirem das listas
    if (LocalQuietChips.current && filter is TagFilter && colorProvider(filter.tint) == colorProvider(0)) {
        Chip(
            text = if (showText) filter.title else null,
            icon = if (showIcon) icon else null,
            color = if (isDarkTheme()) Color(0xFF6FCF97) else Color(0xFF2E7D4F),
            onClick = { onClick(filter) },
        )
    } else {
        Chip(
            icon,
            filter.title,
            filter.tint,
            showText,
            showIcon,
            onClick = { onClick(filter) },
            colorProvider = colorProvider,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(if (LocalQuietChips.current) 12.dp else 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        content()
    }
}

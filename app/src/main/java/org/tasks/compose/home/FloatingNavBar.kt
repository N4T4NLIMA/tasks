package org.tasks.compose.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.tasks.R
import java.util.Calendar

enum class NavDestination { TASKS, TODAY }

/** Floating pill with the main destinations and a separate add button. Hold it to speak a task. */
@Composable
fun FloatingNavBar(
    selected: NavDestination?,
    showAdd: Boolean,
    onTasks: () -> Unit,
    onToday: () -> Unit,
    onSearch: () -> Unit,
    onBrowse: () -> Unit,
    onAdd: () -> Unit,
    onVoice: (() -> Unit)?,
    hasOverdue: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.weight(1f),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 6.dp,
        ) {
            Row(modifier = Modifier.padding(5.dp)) {
                NavItem(R.drawable.ic_nav_tasks, R.string.nav_tasks, selected == NavDestination.TASKS, onTasks)
                NavItem(
                    icon = R.drawable.ic_nav_today,
                    label = R.string.nav_today,
                    selected = selected == NavDestination.TODAY,
                    onClick = onToday,
                    iconText = Calendar.getInstance().get(Calendar.DAY_OF_MONTH).toString(),
                    badge = hasOverdue,
                )
                NavItem(R.drawable.ic_outline_search_24px, R.string.nav_search, false, onSearch)
                NavItem(R.drawable.ic_nav_browse, R.string.nav_browse, false, onBrowse)
            }
        }
        if (showAdd) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 6.dp,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .combinedClickable(
                            role = Role.Button,
                            onClick = onAdd,
                            onLongClickLabel = onVoice?.let { stringResource(R.string.nav_voice_task) },
                            onLongClick = onVoice,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_outline_add_24px),
                        contentDescription = stringResource(R.string.action_create_new_task),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.NavItem(
    icon: Int,
    label: Int,
    selected: Boolean,
    onClick: () -> Unit,
    iconText: String? = null,
    badge: Boolean = false,
) {
    val color = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = Modifier
            .weight(1f)
            .height(56.dp)
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)
                } else {
                    Modifier.background(Color.Transparent)
                }
            )
            .clickable(role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (badge) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-1).dp)
                        .size(7.dp)
                        .background(colorResource(R.color.overdue), CircleShape)
                        .zIndex(1f)
                )
            }
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp),
            )
            if (iconText != null) {
                Text(
                    text = iconText,
                    color = color,
                    style = TextStyle(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        Text(
            text = stringResource(label),
            color = color,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

package org.tasks.tasklist

import android.content.Context
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors
import com.todoroo.astrid.core.SortHelper
import org.tasks.R
import org.tasks.filters.Filter
import org.tasks.themes.TasksTheme
import org.tasks.themes.Theme

class HeaderViewHolder(
    private val context: Context,
    view: ComposeView,
    theme: Theme,
    private val callback: (Long) -> Unit,
    private val onReschedule: () -> Unit,
) : RecyclerView.ViewHolder(view) {

    private data class Header(
        val sortGroup: Long,
        val title: String,
        val color: Int,
        val count: Int,
        val collapsed: Boolean,
        val showReschedule: Boolean,
    )

    // null when the filter has no headers, nothing is drawn
    private var header by mutableStateOf<Header?>(null)

    init {
        view.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        view.setContent {
            TasksTheme(
                theme = theme.themeBase.index,
                primary = theme.themeColor.primaryColor,
            ) {
                header?.let {
                    SectionHeaderRow(
                        title = it.title,
                        titleColor = Color(it.color),
                        count = it.count,
                        collapsed = it.collapsed,
                        showReschedule = it.showReschedule,
                        onClick = {
                            header = it.copy(collapsed = !it.collapsed)
                            callback(it.sortGroup)
                        },
                        onReschedule = onReschedule,
                    )
                }
            }
        }
    }

    fun bind(filter: Filter, groupMode: Int, section: AdapterSection) {
        val title = if (filter.supportsSorting()) section.header else null
        header = title?.let {
            val overdue = groupMode == SortHelper.SORT_DUE &&
                section.value == SectionedDataSource.HEADER_OVERDUE
            val accent = MaterialColors.getColor(context, androidx.appcompat.R.attr.colorPrimary, 0)
            Header(
                sortGroup = section.value,
                title = it,
                color = if (overdue) {
                    context.getColor(R.color.overdue)
                } else {
                    section.headerColor(context, groupMode, accent)
                },
                count = section.count,
                collapsed = section.collapsed,
                showReschedule = overdue && filter.isWritable,
            )
        }
    }
}

package org.tasks.tasklist

import android.content.Context
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isVisible
import com.todoroo.astrid.core.SortHelper
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors
import org.tasks.R
import org.tasks.filters.Filter
import org.tasks.tasklist.SectionedDataSource

class HeaderViewHolder(
        private val context: Context,
        view: View,
        callback: (Long) -> Unit,
        onReschedule: () -> Unit,
) : RecyclerView.ViewHolder(view) {
    private val title: TextView = view.findViewById(R.id.header)
    private val chevron: ImageView = view.findViewById(R.id.chevron)
    private val row = view.findViewById<View>(R.id.header_row)
    private val reschedule = view.findViewById<TextView>(R.id.reschedule)
    private val count: TextView = view.findViewById(R.id.count)
    private var sortGroup = -1L
    private var rotation = 0f

    fun bind(filter: Filter, groupMode: Int, section: AdapterSection) {
        sortGroup = section.value
        val header = if (filter.supportsSorting()) section.header else null

        if (header == null) {
            row.visibility = View.GONE
        } else {
            row.visibility = View.VISIBLE
            this.title.text = header
            val accent = MaterialColors.getColor(context, androidx.appcompat.R.attr.colorPrimary, 0)
            this.title.setTextColor(
                if (groupMode == SortHelper.SORT_DUE && section.value == SectionedDataSource.HEADER_OVERDUE) {
                    context.getColor(R.color.overdue)
                } else {
                    section.headerColor(context, groupMode, accent)
                }
            )
            count.text = section.count.toString()
            rotation = if (section.collapsed) -180f else 0f
            chevron.rotation = rotation
        }
        reschedule.isVisible = header != null &&
                groupMode == SortHelper.SORT_DUE &&
                section.value == SectionedDataSource.HEADER_OVERDUE &&
                filter.isWritable
    }

    private fun rotate() {
        rotation = if (rotation == 0f) -180f else 0f
        chevron.animate().rotation(rotation).setDuration(250).start()
    }

    init {
        reschedule.setOnClickListener { onReschedule() }
        row.setOnClickListener {
            rotate()
            callback(sortGroup)
        }
    }
}
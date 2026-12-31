package org.tasks.dialogs

import android.content.Context
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.tasks.R

class IconLayoutManager(context: Context) :
    GridLayoutManager(context, DEFAULT_SPAN_COUNT, RecyclerView.VERTICAL, false) {

    private val iconSize = context.resources.getDimension(R.dimen.icon_picker_size).toInt()

    override fun onLayoutChildren(recycler: RecyclerView.Recycler?, state: RecyclerView.State?) {
        if (spanCount == DEFAULT_SPAN_COUNT && width > 0) {
            spanCount = maxOf(1, (width - paddingRight - paddingLeft) / iconSize)
        }
        super.onLayoutChildren(recycler, state)
    }
}

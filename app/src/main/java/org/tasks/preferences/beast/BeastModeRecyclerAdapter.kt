package org.tasks.preferences.beast

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import org.tasks.R
import org.tasks.databinding.PreferenceDraggableRowBinding
import java.util.Collections

class BeastModeRecyclerAdapter(
    context: Context,
    items: List<String>,
) : RecyclerView.Adapter<BeastModeViewHolder>() {

    private val order = items.toMutableList()
    private val descriptions = buildDescriptionMap(context)
    private val itemTouchHelper = ItemTouchHelper(ItemTouchHelperCallback())

    val items: List<String>
        get() = order

    @SuppressLint("NotifyDataSetChanged")
    fun setItems(items: List<String>) {
        order.clear()
        order.addAll(items)
        notifyDataSetChanged()
    }

    fun applyToRecyclerView(recyclerView: RecyclerView) {
        recyclerView.adapter = this
        itemTouchHelper.attachToRecyclerView(recyclerView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        BeastModeViewHolder(
            PreferenceDraggableRowBinding.inflate(LayoutInflater.from(parent.context), parent, false),
            itemTouchHelper,
        )

    override fun onBindViewHolder(holder: BeastModeViewHolder, position: Int) =
        holder.setText(descriptions[order[position]])

    override fun getItemCount() = order.size

    private fun buildDescriptionMap(context: Context): Map<String, String> {
        val r = context.resources
        val keys = r.getStringArray(R.array.TEA_control_sets_prefs)
        val labels = r.getStringArray(R.array.TEA_control_sets_beast)
        val listKey = r.getString(R.string.TEA_ctrl_google_task_list)
        val result = HashMap<String, String>()
        var d = 0
        for (key in keys) {
            if (key == listKey) {
                result[key] = listsLabel()
            } else if (d < labels.size) {
                result[key] = labels[d++]
            }
        }
        return result
    }

    private inner class ItemTouchHelperCallback : ItemTouchHelper.Callback() {
        override fun isItemViewSwipeEnabled() = false

        override fun getMovementFlags(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
        ) = makeMovementFlags(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0)

        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder,
        ): Boolean {
            val from = viewHolder.bindingAdapterPosition
            val to = target.bindingAdapterPosition
            Collections.swap(order, from, to)
            notifyItemMoved(from, to)
            return true
        }

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}
    }
}

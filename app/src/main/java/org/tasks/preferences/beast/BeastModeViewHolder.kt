package org.tasks.preferences.beast

import android.annotation.SuppressLint
import android.view.MotionEvent
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import org.tasks.databinding.PreferenceDraggableRowBinding

class BeastModeViewHolder @SuppressLint("ClickableViewAccessibility") constructor(
    binding: PreferenceDraggableRowBinding,
    private val itemTouchHelper: ItemTouchHelper,
) : RecyclerView.ViewHolder(binding.root) {
    private val textView = binding.text

    init {
        binding.grabber.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                itemTouchHelper.startDrag(this)
            }
            false
        }
    }

    fun setText(text: String?) {
        textView.text = text
    }
}

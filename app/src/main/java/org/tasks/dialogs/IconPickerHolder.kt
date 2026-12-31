package org.tasks.dialogs

import android.content.Context
import androidx.recyclerview.widget.RecyclerView
import org.tasks.databinding.DialogIconPickerCellBinding
import org.tasks.themes.DrawableUtil

class IconPickerHolder(
    private val context: Context,
    binding: DialogIconPickerCellBinding,
    private val onClick: (Int) -> Unit,
) : RecyclerView.ViewHolder(binding.root) {
    private val imageView = binding.icon
    private var index = 0

    init {
        imageView.setOnClickListener { onClick(index) }
    }

    fun bind(index: Int, icon: Int, tint: Int, alpha: Float) {
        this.index = index
        imageView.alpha = alpha
        imageView.setImageDrawable(DrawableUtil.getWrapped(context, icon))
        DrawableUtil.setTint(imageView.drawable, tint)
    }
}

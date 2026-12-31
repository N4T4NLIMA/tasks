package org.tasks.location

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors
import org.tasks.R
import org.tasks.data.PlaceUsage
import org.tasks.data.entity.Place
import org.tasks.filters.PlaceFilter
import org.tasks.filters.getIcon
import org.tasks.icons.MaterialSymbolsGlyphs
import org.tasks.themes.ColorProvider
import org.tasks.themes.TasksIcons
import timber.log.Timber

class LocationPickerAdapter(
    private val context: Context,
    private val colorProvider: ColorProvider,
    private val callback: OnLocationPicked,
) : ListAdapter<PlaceUsage, LocationPickerAdapter.PlaceViewHolder>(DiffCallback()) {

    interface OnLocationPicked {
        fun picked(place: Place)

        fun settings(place: Place)
    }

    override fun getItemId(position: Int): Long = getItem(position).place.id

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        PlaceViewHolder(
            context,
            LayoutInflater.from(parent.context).inflate(R.layout.row_place, parent, false),
            callback,
        )

    override fun onBindViewHolder(holder: PlaceViewHolder, position: Int) {
        val place = getItem(position)
        val icon = PlaceFilter(place.place, 0).getIcon()
        holder.bind(place, getColor(place.color), icon)
    }

    private fun getColor(tint: Int): Int =
        if (tint != 0) {
            colorProvider.getThemeColor(tint, true).primaryColor
        } else {
            MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnSurface, 0)
        }

    class PlaceViewHolder(
        private val context: Context,
        itemView: View,
        onLocationPicked: OnLocationPicked,
    ) : RecyclerView.ViewHolder(itemView) {
        private val name: TextView = itemView.findViewById(R.id.name)
        private val address: TextView = itemView.findViewById(R.id.address)
        private val icon: ImageView = itemView.findViewById(R.id.place_icon)
        private lateinit var place: Place

        init {
            itemView.setOnClickListener { onLocationPicked.picked(place) }
            itemView
                .findViewById<View>(R.id.location_settings)
                .setOnClickListener { onLocationPicked.settings(place) }
        }

        fun bind(placeUsage: PlaceUsage, color: Int, icon: String?) {
            place = placeUsage.place
            val displayName = place.displayName
            val displayAddress = place.displayAddress
            this.icon.setImageDrawable(drawable(icon, color) ?: drawable(TasksIcons.PLACE, color))
            name.text = displayName
            if (displayAddress.isNullOrEmpty() || displayAddress == displayName) {
                address.visibility = View.GONE
            } else {
                address.text = displayAddress
                address.visibility = View.VISIBLE
            }
        }

        private fun drawable(icon: String?, color: Int) =
            try {
                icon?.let { MaterialSymbolsGlyphs.drawable(context, it, 24, color) }
            } catch (e: Exception) {
                Timber.e(e)
                null
            }
    }

    class DiffCallback : DiffUtil.ItemCallback<PlaceUsage>() {
        override fun areItemsTheSame(oldItem: PlaceUsage, newItem: PlaceUsage) =
            oldItem.place.uid == newItem.place.uid

        override fun areContentsTheSame(oldItem: PlaceUsage, newItem: PlaceUsage) =
            oldItem == newItem
    }
}

package org.tasks.location

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.recyclerview.widget.AsyncDifferConfig
import androidx.recyclerview.widget.AsyncListDiffer
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListUpdateCallback
import androidx.recyclerview.widget.RecyclerView
import org.tasks.R

class LocationSearchAdapter(
    @param:DrawableRes private val attributionRes: Int,
    private val callback: OnPredictionPicked,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), ListUpdateCallback {

    interface OnPredictionPicked {
        fun picked(prediction: PlaceSearchResult)
    }

    private val differ: AsyncListDiffer<PlaceSearchResult> =
        AsyncListDiffer(this, AsyncDifferConfig.Builder(DiffCallback()).build())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == 0) {
            SearchViewHolder(inflater.inflate(R.layout.row_place, parent, false), callback)
        } else {
            FooterViewHolder(inflater.inflate(R.layout.row_place_footer, parent, false), attributionRes)
        }
    }

    fun submitList(list: List<PlaceSearchResult>?) = differ.submitList(list)

    override fun getItemCount() = differ.currentList.size + 1

    override fun getItemViewType(position: Int) = if (position < itemCount - 1) 0 else 1

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is SearchViewHolder -> holder.bind(differ.currentList[position])
            is FooterViewHolder -> holder.bind(position)
        }
    }

    override fun onInserted(position: Int, count: Int) {
        notifyItemRangeInserted(position, count)
        updateFooter()
    }

    override fun onRemoved(position: Int, count: Int) {
        notifyItemRangeRemoved(position, count)
        updateFooter()
    }

    override fun onMoved(fromPosition: Int, toPosition: Int) = notifyItemMoved(fromPosition, toPosition)

    override fun onChanged(position: Int, count: Int, payload: Any?) =
        notifyItemRangeChanged(position, count, payload)

    private fun updateFooter() = notifyItemChanged(itemCount - 1)

    class SearchViewHolder(
        itemView: View,
        onPredictionPicked: OnPredictionPicked,
    ) : RecyclerView.ViewHolder(itemView) {
        private val name: TextView = itemView.findViewById(R.id.name)
        private val address: TextView = itemView.findViewById(R.id.address)
        private lateinit var prediction: PlaceSearchResult

        init {
            itemView.setOnClickListener { onPredictionPicked.picked(prediction) }
            itemView.findViewById<View>(R.id.place_icon).visibility = View.INVISIBLE
        }

        fun bind(prediction: PlaceSearchResult) {
            this.prediction = prediction
            name.text = prediction.name
            val text = prediction.address
            if (text.isNullOrEmpty() || text == prediction.name) {
                address.visibility = View.GONE
            } else {
                address.text = text
                address.visibility = View.VISIBLE
            }
        }
    }

    class FooterViewHolder(
        itemView: View,
        @DrawableRes attributionRes: Int,
    ) : RecyclerView.ViewHolder(itemView) {
        private val divider: View = itemView.findViewById(R.id.divider)

        init {
            itemView.findViewById<ImageView>(R.id.place_attribution).setImageResource(attributionRes)
        }

        fun bind(position: Int) {
            divider.visibility = if (position == 0) View.GONE else View.VISIBLE
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<PlaceSearchResult>() {
        override fun areItemsTheSame(oldItem: PlaceSearchResult, newItem: PlaceSearchResult) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: PlaceSearchResult, newItem: PlaceSearchResult) =
            oldItem == newItem
    }
}

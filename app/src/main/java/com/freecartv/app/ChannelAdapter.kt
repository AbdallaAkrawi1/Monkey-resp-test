package com.freecartv.app

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView

class ChannelAdapter(
    private var items: List<GridItem>,
    private val onChannelClick: (Channel) -> Unit,
    private val onChannelLongClick: (Channel) -> Unit,
    private val onAddClick: () -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_CHANNEL = 1
        private const val TYPE_ADD = 2
    }

    fun updateItems(newItems: List<GridItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    /** Headers span the full grid width; tiles occupy a single column. */
    fun isFullWidth(position: Int) = items[position] is GridItem.Header

    override fun getItemCount() = items.size

    override fun getItemViewType(position: Int) = when (items[position]) {
        is GridItem.Header -> TYPE_HEADER
        is GridItem.ChannelTile -> TYPE_CHANNEL
        GridItem.AddTile -> TYPE_ADD
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_HEADER -> HeaderViewHolder(inflater.inflate(R.layout.item_header, parent, false))
            TYPE_ADD -> AddViewHolder(inflater.inflate(R.layout.item_add_channel, parent, false))
            else -> ChannelViewHolder(inflater.inflate(R.layout.item_channel, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is GridItem.Header -> (holder as HeaderViewHolder).bind(item.title)
            is GridItem.ChannelTile ->
                (holder as ChannelViewHolder).bind(item.channel, onChannelClick, onChannelLongClick)
            GridItem.AddTile -> holder.itemView.setOnClickListener { onAddClick() }
        }
    }

    class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val title: TextView = itemView.findViewById(R.id.headerTitle)

        fun bind(text: String) {
            title.text = text
        }
    }

    class ChannelViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val card: MaterialCardView = itemView.findViewById(R.id.channelCard)
        private val name: TextView = itemView.findViewById(R.id.channelName)
        private val subtitle: TextView = itemView.findViewById(R.id.channelSubtitle)

        fun bind(channel: Channel, onClick: (Channel) -> Unit, onLongClick: (Channel) -> Unit) {
            name.text = channel.name
            subtitle.text = channel.subtitle
            val color = try {
                Color.parseColor(channel.colorHex)
            } catch (e: IllegalArgumentException) {
                Color.DKGRAY
            }
            card.setCardBackgroundColor(color)
            itemView.setOnClickListener { onClick(channel) }
            itemView.setOnLongClickListener {
                onLongClick(channel)
                true
            }
        }
    }

    class AddViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView)
}

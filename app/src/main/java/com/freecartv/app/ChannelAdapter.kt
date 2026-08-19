package com.freecartv.app

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView

class ChannelAdapter(
    private var channels: List<Channel>,
    private val onChannelClick: (Channel) -> Unit,
    private val onChannelLongClick: (Channel) -> Unit,
    private val onAddClick: () -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_CHANNEL = 0
        private const val TYPE_ADD = 1
    }

    fun updateChannels(newChannels: List<Channel>) {
        channels = newChannels
        notifyDataSetChanged()
    }

    override fun getItemCount() = channels.size + 1

    override fun getItemViewType(position: Int) =
        if (position == channels.size) TYPE_ADD else TYPE_CHANNEL

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_ADD) {
            AddViewHolder(inflater.inflate(R.layout.item_add_channel, parent, false))
        } else {
            ChannelViewHolder(inflater.inflate(R.layout.item_channel, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is ChannelViewHolder -> holder.bind(channels[position], onChannelClick, onChannelLongClick)
            is AddViewHolder -> holder.itemView.setOnClickListener { onAddClick() }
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

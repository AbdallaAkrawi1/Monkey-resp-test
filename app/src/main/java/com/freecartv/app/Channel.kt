package com.freecartv.app

data class Channel(
    val name: String,
    val url: String,
    val subtitle: String,
    val colorHex: String,
    val custom: Boolean = false
)

/** Rows rendered by the home grid: section headers, channel tiles, and the trailing "add" tile. */
sealed class GridItem {
    data class Header(val title: String) : GridItem()
    data class ChannelTile(val channel: Channel) : GridItem()
    object AddTile : GridItem()
}

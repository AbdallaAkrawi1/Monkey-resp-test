package com.freecartv.app

data class Channel(
    val name: String,
    val url: String,
    val subtitle: String,
    val colorHex: String,
    val custom: Boolean = false
)

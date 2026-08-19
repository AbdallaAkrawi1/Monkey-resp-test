package com.freecartv.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * All preset channels point at free, ad-supported streaming services.
 * "Custom" channels are user-added website URLs (their own legal
 * subscriptions, local broadcaster sites, etc.), stored locally on-device.
 */
object ChannelStore {

    private const val PREFS = "free_car_tv_prefs"
    private const val KEY_CUSTOM = "custom_channels"

    val defaultChannels = listOf(
        Channel("YouTube", "https://www.youtube.com", "Videos & free live channels", "#FF0000"),
        Channel("Pluto TV", "https://pluto.tv/live-tv", "Free ad-supported live TV", "#1F1147"),
        Channel("Tubi", "https://tubitv.com/live", "Free movies & live TV", "#F35339"),
        Channel("Plex", "https://watch.plex.tv/live-tv", "Free live TV & on demand", "#E5A00D"),
        Channel("The Roku Channel", "https://therokuchannel.roku.com/live-tv", "Free live TV channels", "#6F1AB1"),
        Channel("Samsung TV Plus", "https://www.samsungtvplus.com", "Free live TV channels", "#1428A0")
    )

    fun getCustomChannels(context: Context): List<Channel> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CUSTOM, null) ?: return emptyList()
        val array = JSONArray(raw)
        return (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            Channel(
                name = obj.getString("name"),
                url = obj.getString("url"),
                subtitle = "Custom channel",
                colorHex = "#37474F",
                custom = true
            )
        }
    }

    fun addCustomChannel(context: Context, name: String, url: String) {
        val current = getCustomChannels(context).toMutableList()
        current.add(Channel(name, url, "Custom channel", "#37474F", custom = true))
        saveCustomChannels(context, current)
    }

    fun removeCustomChannel(context: Context, channel: Channel) {
        val current = getCustomChannels(context).toMutableList()
        current.removeAll { it.name == channel.name && it.url == channel.url }
        saveCustomChannels(context, current)
    }

    private fun saveCustomChannels(context: Context, channels: List<Channel>) {
        val array = JSONArray()
        channels.forEach { channel ->
            val obj = JSONObject()
            obj.put("name", channel.name)
            obj.put("url", channel.url)
            array.put(obj)
        }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CUSTOM, array.toString()).apply()
    }
}

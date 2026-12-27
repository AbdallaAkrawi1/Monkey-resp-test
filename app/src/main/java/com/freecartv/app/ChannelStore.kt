package com.freecartv.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Channels the driver added on the car screen themselves, stored on the device.
 *
 * The preset channels are no longer here — they live in channels.json and are
 * loaded by [ChannelRepository].
 */
object ChannelStore {

    private const val PREFS = "free_car_tv_prefs"
    private const val KEY_CUSTOM = "custom_channels"

    fun getCustomChannels(context: Context): List<Channel> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CUSTOM, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val obj = array.optJSONObject(i) ?: return@mapNotNull null
                Channel(
                    name = obj.optString("name"),
                    url = obj.optString("url"),
                    subtitle = "Custom channel",
                    colorHex = "#37474F",
                    custom = true
                )
            }
        } catch (e: Exception) {
            emptyList()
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

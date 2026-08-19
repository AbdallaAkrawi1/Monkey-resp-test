package com.freecartv.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Preset channels all point at each broadcaster's own official free stream —
 * either the channel's own site or its official YouTube channel. Nothing here
 * is a third-party rebroadcast.
 *
 * Some services are geo-restricted, and a few broadcasters move their live-page
 * URLs around over time; if a tile stops working, it can be replaced with a
 * custom channel pointing at the current address.
 */
object ChannelStore {

    private const val PREFS = "free_car_tv_prefs"
    private const val KEY_CUSTOM = "custom_channels"

    /** Arabic, Iraqi and Kurdish channels — official free streams. */
    val arabicChannels = listOf(
        Channel(
            "MBC / شاهد",
            "https://shahid.mbc.net/ar/mbcchannels",
            "قنوات MBC المباشرة · مجاني مع إعلانات",
            "#0E2C55"
        ),
        Channel(
            "العربية",
            "https://www.alarabiya.net/live",
            "Al Arabiya · أخبار مباشر",
            "#B02A30"
        ),
        Channel(
            "الجزيرة مباشر",
            "https://www.youtube.com/@aljazeeramubasher/live",
            "Al Jazeera Mubasher · بث مباشر",
            "#C8912A"
        ),
        Channel(
            "الشرقية",
            "https://www.alsharqiya.com/ar/sharqiya-live",
            "Al Sharqiya · قناة عراقية",
            "#1B6B4A"
        ),
        Channel(
            "سبيستون",
            "https://spacetoongo.com",
            "Spacetoon Go · رسوم متحركة",
            "#5B2E8C"
        ),
        Channel(
            "كرتون نتورك",
            "https://www.youtube.com/@CartoonNetworkArabic.official",
            "Cartoon Network Arabic · القناة الرسمية",
            "#0F5C2E"
        ),
        Channel(
            "رووداو",
            "https://www.rudaw.net/english/onair/tv/live",
            "Rudaw · كوردستان",
            "#0B4F6C"
        ),
        Channel(
            "كوردستان24",
            "https://www.kurdistan24.net/en/live",
            "Kurdistan 24 · بث مباشر",
            "#7A3E12"
        )
    )

    /**
     * Sports. beIN's premium channels are subscription-only and are deliberately
     * not listed; what is here is free-to-air Arab sports broadcasters, beIN's own
     * free XTRA channel, and FIFA's free platform.
     */
    val sportsChannels = listOf(
        Channel(
            "الرياضية العراقية",
            "https://imn.iq/en/channels/iraqi-sports",
            "Al Iraqiya Sports · مجاني",
            "#146356"
        ),
        Channel(
            "الكأس",
            "https://www.alkass.net",
            "Al Kass · قناة مفتوحة",
            "#8C1D3F"
        ),
        Channel(
            "دبي الرياضية",
            "https://awaan.ae",
            "Dubai Sports · AWAAN",
            "#1B4D8F"
        ),
        Channel(
            "أبوظبي الرياضية",
            "https://www.admn.ae/en/brand/4197607/abu-dhabi-sports",
            "Abu Dhabi Sports · مفتوحة",
            "#5C4326"
        ),
        Channel(
            "beIN SPORTS XTRA",
            "https://pluto.tv/en/live-tv/5df975e2b27cf5000921c102",
            "beIN's free channel · US only",
            "#4A1D6B"
        ),
        Channel(
            "FIFA+",
            "https://www.plus.fifa.com/en/",
            "Free live football & archive",
            "#123F2B"
        )
    )

    /** Free ad-supported international services. */
    val internationalChannels = listOf(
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

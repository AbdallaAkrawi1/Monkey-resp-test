package com.freecartv.app

import org.json.JSONObject

data class ChannelSection(
    val title: String,
    val channels: List<Channel>
)

object ChannelListParser {

    private const val FALLBACK_COLOR = "#37474F"

    /**
     * Parses a channel-list document.
     *
     * Malformed entries are skipped rather than failing the whole document, so a
     * single bad line in channels.json cannot leave the car with a blank screen.
     * Unknown fields are ignored, which keeps older installs working when new
     * fields are added later.
     */
    fun parse(json: String): List<ChannelSection> {
        val sectionsJson = JSONObject(json).getJSONArray("sections")
        val sections = mutableListOf<ChannelSection>()

        for (i in 0 until sectionsJson.length()) {
            val sectionJson = sectionsJson.optJSONObject(i) ?: continue
            val title = sectionJson.optString("title").trim()
            if (title.isEmpty()) continue

            val channelsJson = sectionJson.optJSONArray("channels") ?: continue
            val channels = mutableListOf<Channel>()

            for (j in 0 until channelsJson.length()) {
                val channelJson = channelsJson.optJSONObject(j) ?: continue
                val name = channelJson.optString("name").trim()
                val url = channelJson.optString("url").trim()
                if (name.isEmpty() || !isSupportedUrl(url)) continue

                val color = channelJson.optString("color").trim()
                channels.add(
                    Channel(
                        name = name,
                        url = url,
                        subtitle = channelJson.optString("subtitle").trim(),
                        colorHex = if (color.isEmpty()) FALLBACK_COLOR else color
                    )
                )
            }

            if (channels.isNotEmpty()) sections.add(ChannelSection(title, channels))
        }

        return sections
    }

    fun isSupportedUrl(url: String) =
        url.startsWith("https://") || url.startsWith("http://")
}

package com.freecartv.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.ByteArrayOutputStream
import java.io.BufferedReader
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * The channel list lives in channels.json instead of in the code, so a channel
 * whose address has changed can be fixed by editing that one file — the car
 * picks it up on the next start, with no rebuild and no re-install.
 *
 * Launch never waits on the network: the grid is drawn immediately from the
 * cached copy (or the copy bundled in assets), and a background refresh updates
 * it afterwards. A failed refresh leaves the current list untouched.
 */
object ChannelRepository {

    private const val PREFS = "free_car_tv_prefs"
    private const val KEY_CACHED_JSON = "cached_channels_json"
    private const val KEY_CACHED_AT = "cached_channels_at"
    private const val KEY_SOURCE_URL = "channels_source_url"

    private const val ASSET_NAME = "channels.json"

    /** Raw copy of this project's own channels.json. Editable in the app. */
    const val DEFAULT_SOURCE_URL =
        "https://raw.githubusercontent.com/AbdallaAkrawi1/Monkey-resp-test/" +
            "claude/byd-car-screen-tv-apk-9zfvhi/app/src/main/assets/channels.json"

    private const val CONNECT_TIMEOUT_MS = 8000
    private const val READ_TIMEOUT_MS = 8000
    private const val MAX_BYTES = 512 * 1024

    fun getSourceUrl(context: Context): String =
        prefs(context).getString(KEY_SOURCE_URL, null) ?: DEFAULT_SOURCE_URL

    fun setSourceUrl(context: Context, url: String) {
        prefs(context).edit().putString(KEY_SOURCE_URL, url).apply()
    }

    /** Epoch millis of the last successful refresh, or 0 if there has not been one. */
    fun getLastUpdated(context: Context): Long =
        prefs(context).getLong(KEY_CACHED_AT, 0L)

    /** Reads cache, then bundled assets. Never touches the network. */
    fun loadLocal(context: Context): List<ChannelSection> {
        val cached = prefs(context).getString(KEY_CACHED_JSON, null)
        if (cached != null) {
            try {
                val sections = ChannelListParser.parse(cached)
                if (sections.isNotEmpty()) return sections
            } catch (e: Exception) {
                // Cached document is unusable; fall back to the bundled copy.
            }
        }
        return loadBundled(context)
    }

    private fun loadBundled(context: Context): List<ChannelSection> =
        try {
            val text = context.assets.open(ASSET_NAME)
                .bufferedReader()
                .use(BufferedReader::readText)
            ChannelListParser.parse(text)
        } catch (e: Exception) {
            emptyList()
        }

    /**
     * Downloads and caches the list on a background thread. [onResult] runs on
     * the main thread with the new sections, or null when the refresh failed and
     * the existing list should be kept.
     */
    fun refresh(context: Context, onResult: (List<ChannelSection>?) -> Unit) {
        val appContext = context.applicationContext
        val sourceUrl = getSourceUrl(appContext)
        val handler = Handler(Looper.getMainLooper())

        Thread {
            var sections: List<ChannelSection>? = null
            try {
                val body = download(sourceUrl)
                val parsed = ChannelListParser.parse(body)
                if (parsed.isNotEmpty()) {
                    prefs(appContext).edit()
                        .putString(KEY_CACHED_JSON, body)
                        .putLong(KEY_CACHED_AT, System.currentTimeMillis())
                        .apply()
                    sections = parsed
                }
            } catch (e: Exception) {
                // Offline, unreachable host, or a malformed document: keep what we have.
            }
            handler.post { onResult(sections) }
        }.start()
    }

    private fun download(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/json")

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("HTTP ${connection.responseCode}")
            }
            return connection.inputStream.use { readBounded(it) }
        } finally {
            connection.disconnect()
        }
    }

    /** Reads at most [MAX_BYTES] so an unexpectedly huge response cannot exhaust memory. */
    private fun readBounded(input: InputStream): String {
        val buffer = ByteArray(8 * 1024)
        val out = ByteArrayOutputStream()
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            if (out.size() + read > MAX_BYTES) {
                throw IllegalStateException("channel list exceeds $MAX_BYTES bytes")
            }
            out.write(buffer, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

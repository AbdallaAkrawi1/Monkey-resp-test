package com.freecartv.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.DateFormat
import java.util.Date

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: ChannelAdapter
    private var sections: List<ChannelSection> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        hideSystemBars()

        // Drawn from cache or bundled assets, so the grid appears without waiting
        // on the network.
        sections = ChannelRepository.loadLocal(this)

        val grid = findViewById<RecyclerView>(R.id.channelGrid)
        val spanCount = (resources.configuration.screenWidthDp / 200).coerceIn(3, 6)
        val layoutManager = GridLayoutManager(this, spanCount)
        layoutManager.spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
            override fun getSpanSize(position: Int) =
                if (::adapter.isInitialized && adapter.isFullWidth(position)) spanCount else 1
        }
        grid.layoutManager = layoutManager

        adapter = ChannelAdapter(
            items = buildGridItems(),
            onChannelClick = { channel ->
                val intent = Intent(this, PlayerActivity::class.java)
                intent.putExtra(PlayerActivity.EXTRA_URL, channel.url)
                intent.putExtra(PlayerActivity.EXTRA_TITLE, channel.name)
                startActivity(intent)
            },
            onChannelLongClick = { channel -> maybeConfirmRemove(channel) },
            onAddClick = { showAddChannelDialog() }
        )
        grid.adapter = adapter

        findViewById<Button>(R.id.channelsSettingsButton).setOnClickListener {
            showChannelSourceDialog()
        }

        refreshChannelList(announce = false)
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        adapter.updateItems(buildGridItems())
    }

    /** Preset sections from channels.json, then the driver's own channels. */
    private fun buildGridItems(): List<GridItem> {
        val items = mutableListOf<GridItem>()

        sections.forEach { section ->
            items.add(GridItem.Header(section.title))
            section.channels.forEach { items.add(GridItem.ChannelTile(it)) }
        }

        val custom = ChannelStore.getCustomChannels(this)
        if (custom.isNotEmpty()) {
            items.add(GridItem.Header(getString(R.string.section_custom)))
            custom.forEach { items.add(GridItem.ChannelTile(it)) }
        }

        items.add(GridItem.AddTile)
        return items
    }

    /**
     * Fetches the list in the background. A failure keeps the current list; only
     * a manual update reports that, to avoid a toast on every cold start in a
     * car with no signal.
     */
    private fun refreshChannelList(announce: Boolean) {
        ChannelRepository.refresh(this) { updated ->
            if (isFinishing || isDestroyed) return@refresh
            if (updated != null) {
                sections = updated
                adapter.updateItems(buildGridItems())
                if (announce) {
                    Toast.makeText(this, R.string.channels_updated, Toast.LENGTH_SHORT).show()
                }
            } else if (announce) {
                Toast.makeText(this, R.string.channels_update_failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showChannelSourceDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_channel_source, null)
        val urlInput = view.findViewById<EditText>(R.id.inputSourceUrl)
        val lastUpdated = view.findViewById<TextView>(R.id.lastUpdatedText)

        urlInput.setText(ChannelRepository.getSourceUrl(this))

        val updatedAt = ChannelRepository.getLastUpdated(this)
        lastUpdated.text = if (updatedAt == 0L) {
            getString(R.string.never_updated)
        } else {
            getString(
                R.string.last_updated,
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                    .format(Date(updatedAt))
            )
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_source_title)
            .setView(view)
            .setPositiveButton(R.string.action_update_now) { _, _ ->
                val entered = urlInput.text.toString().trim()
                when {
                    entered.isEmpty() ->
                        ChannelRepository.setSourceUrl(this, ChannelRepository.DEFAULT_SOURCE_URL)
                    entered.startsWith("https://") ->
                        ChannelRepository.setSourceUrl(this, entered)
                    else -> {
                        Toast.makeText(this, R.string.invalid_source_url, Toast.LENGTH_LONG).show()
                        return@setPositiveButton
                    }
                }
                refreshChannelList(announce = true)
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun maybeConfirmRemove(channel: Channel) {
        if (!channel.custom) return
        AlertDialog.Builder(this)
            .setTitle(R.string.remove_channel_title)
            .setMessage(getString(R.string.remove_channel_message, channel.name))
            .setPositiveButton(R.string.action_remove) { _, _ ->
                ChannelStore.removeCustomChannel(this, channel)
                adapter.updateItems(buildGridItems())
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun showAddChannelDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_add_channel, null)
        val nameInput = view.findViewById<EditText>(R.id.inputName)
        val urlInput = view.findViewById<EditText>(R.id.inputUrl)

        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_add_title)
            .setView(view)
            .setPositiveButton(R.string.action_save) { _, _ ->
                val name = nameInput.text.toString().trim()
                var url = urlInput.text.toString().trim()
                if (name.isEmpty()) {
                    Toast.makeText(this, R.string.invalid_name, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (url.isNotEmpty() && !ChannelListParser.isSupportedUrl(url)) {
                    url = "https://$url"
                }
                if (!ChannelListParser.isSupportedUrl(url)) {
                    Toast.makeText(this, R.string.invalid_url, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                ChannelStore.addCustomChannel(this, name, url)
                adapter.updateItems(buildGridItems())
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun hideSystemBars() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }
}

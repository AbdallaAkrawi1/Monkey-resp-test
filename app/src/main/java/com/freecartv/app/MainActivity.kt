package com.freecartv.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: ChannelAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        hideSystemBars()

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
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        adapter.updateItems(buildGridItems())
    }

    /** Arabic channels lead, then international services, then anything the driver added. */
    private fun buildGridItems(): List<GridItem> {
        val items = mutableListOf<GridItem>()

        items.add(GridItem.Header(getString(R.string.section_arabic)))
        ChannelStore.arabicChannels.forEach { items.add(GridItem.ChannelTile(it)) }

        items.add(GridItem.Header(getString(R.string.section_sports)))
        ChannelStore.sportsChannels.forEach { items.add(GridItem.ChannelTile(it)) }

        items.add(GridItem.Header(getString(R.string.section_international)))
        ChannelStore.internationalChannels.forEach { items.add(GridItem.ChannelTile(it)) }

        val custom = ChannelStore.getCustomChannels(this)
        if (custom.isNotEmpty()) {
            items.add(GridItem.Header(getString(R.string.section_custom)))
            custom.forEach { items.add(GridItem.ChannelTile(it)) }
        }

        items.add(GridItem.AddTile)
        return items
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
                if (url.isNotEmpty() && !url.startsWith("http://") && !url.startsWith("https://")) {
                    url = "https://$url"
                }
                if (!url.startsWith("https://") && !url.startsWith("http://")) {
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

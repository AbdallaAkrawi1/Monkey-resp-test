package com.fueltracker.app.backgroundlocation

import android.content.Context

/**
 * Remembers whether tracking should be running, so [BootReceiver] can
 * resume it after the device restarts — the OS kills every service on
 * reboot, but the user's intent ("keep tracking me") should survive it.
 */
object TrackingPrefs {
    private const val PREFS_NAME = "fuel_tracker_location_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_INTERVAL_MS = "intervalMs"
    private const val KEY_MIN_DISPLACEMENT_M = "minDisplacementM"
    private const val DEFAULT_INTERVAL_MS = 30_000L
    private const val DEFAULT_MIN_DISPLACEMENT_M = 25f

    fun setEnabled(context: Context, enabled: Boolean, intervalMs: Long = DEFAULT_INTERVAL_MS, minDisplacementM: Float = DEFAULT_MIN_DISPLACEMENT_M) {
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putLong(KEY_INTERVAL_MS, intervalMs)
            .putFloat(KEY_MIN_DISPLACEMENT_M, minDisplacementM)
            .apply()
    }

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)

    fun intervalMs(context: Context): Long = prefs(context).getLong(KEY_INTERVAL_MS, DEFAULT_INTERVAL_MS)

    fun minDisplacementM(context: Context): Float = prefs(context).getFloat(KEY_MIN_DISPLACEMENT_M, DEFAULT_MIN_DISPLACEMENT_M)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}

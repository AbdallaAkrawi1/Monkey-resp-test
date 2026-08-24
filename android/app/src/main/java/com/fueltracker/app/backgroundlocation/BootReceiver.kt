package com.fueltracker.app.backgroundlocation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/**
 * The OS kills every service on reboot. If tracking was on before the
 * restart, resume it — otherwise "background tracking" would silently stop
 * working after every phone reboot, unlike Google Maps Timeline.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!TrackingPrefs.isEnabled(context)) return

        val serviceIntent = Intent(context, LocationForegroundService::class.java).apply {
            putExtra(LocationForegroundService.EXTRA_INTERVAL_MS, TrackingPrefs.intervalMs(context))
            putExtra(LocationForegroundService.EXTRA_MIN_DISPLACEMENT_M, TrackingPrefs.minDisplacementM(context))
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }
}

package com.fueltracker.app.backgroundlocation

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.fueltracker.app.R
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

/**
 * Foreground service that keeps recording location after the app is
 * backgrounded or fully swiped away — the actual "background tracking"
 * behind the BackgroundLocation Capacitor plugin. Pings are written to
 * [PingStore] (SQLite) rather than pushed to the WebView directly, since the
 * WebView/JS layer may not even be alive while this runs.
 */
class LocationForegroundService : Service() {

    private lateinit var fusedClient: FusedLocationProviderClient
    private var pingStore: PingStore? = null
    private var locationCallback: LocationCallback? = null

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        pingStore = PingStore(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopTracking()
            return START_NOT_STICKY
        }

        val intervalMs = intent?.getLongExtra(EXTRA_INTERVAL_MS, DEFAULT_INTERVAL_MS) ?: DEFAULT_INTERVAL_MS
        val minDisplacementM = intent?.getFloatExtra(EXTRA_MIN_DISPLACEMENT_M, DEFAULT_MIN_DISPLACEMENT_M) ?: DEFAULT_MIN_DISPLACEMENT_M
        startTracking(intervalMs, minDisplacementM)
        // START_STICKY: ask the OS to restart this service (with a null intent)
        // if it's killed under memory pressure. TrackingPrefs + BootReceiver
        // cover the reboot case, which START_STICKY does not.
        return START_STICKY
    }

    private fun startTracking(intervalMs: Long, minDisplacementM: Float) {
        // The 3-arg startForeground(id, notification, type) overload only
        // exists from API 29 onward — calling it on an older OS throws
        // NoSuchMethodError, so the 2-arg form must be used below that.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }

        val hasFine = ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            stopTracking()
            return
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, intervalMs)
            .setMinUpdateDistanceMeters(minDisplacementM)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                pingStore?.insert(
                    StoredPing(
                        ts = location.time,
                        lat = location.latitude,
                        lng = location.longitude,
                        accuracyM = if (location.hasAccuracy()) location.accuracy else null,
                        speedMps = if (location.hasSpeed()) location.speed else null
                    )
                )
            }
        }
        locationCallback = callback
        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        isRunning = true
    }

    private fun stopTracking() {
        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        locationCallback = null
        isRunning = false
        // Same API-level split as startForeground: stopForeground(int) needs
        // API 24+; the boolean overload is deprecated but still required below that.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(CHANNEL_ID, "Background location", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Shown while Fuel Tracker records your location for the Timeline."
            }
            manager.createNotificationChannel(channel)
        }

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val contentIntent = launchIntent?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Fuel Tracker is tracking your location")
            .setContentText("Building your driving timeline in the background.")
            .setSmallIcon(R.drawable.ic_stat_location)
            .setOngoing(true)
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        isRunning = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP = "com.fueltracker.app.action.STOP_TRACKING"
        const val EXTRA_INTERVAL_MS = "intervalMs"
        const val EXTRA_MIN_DISPLACEMENT_M = "minDisplacementM"
        private const val DEFAULT_INTERVAL_MS = 30_000L
        private const val DEFAULT_MIN_DISPLACEMENT_M = 25f
        private const val CHANNEL_ID = "fuel_tracker_location"
        private const val NOTIFICATION_ID = 4210

        @Volatile
        var isRunning: Boolean = false
            private set
    }
}

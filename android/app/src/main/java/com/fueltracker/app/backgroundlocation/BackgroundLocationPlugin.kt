package com.fueltracker.app.backgroundlocation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.getcapacitor.JSArray
import com.getcapacitor.JSObject
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import com.getcapacitor.annotation.Permission
import com.getcapacitor.annotation.PermissionCallback

/**
 * JS-facing bridge for background location tracking. The actual tracking
 * happens in [LocationForegroundService]; this plugin only starts/stops it,
 * reports permission state, and hands queued pings back to the web app.
 */
@CapacitorPlugin(
    name = "BackgroundLocation",
    permissions = [
        Permission(
            strings = [
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.POST_NOTIFICATIONS
            ],
            alias = "location"
        ),
        Permission(strings = [Manifest.permission.ACCESS_BACKGROUND_LOCATION], alias = "backgroundLocation")
    ]
)
class BackgroundLocationPlugin : Plugin() {

    private var pingStore: PingStore? = null

    override fun load() {
        super.load()
        pingStore = PingStore(context)
    }

    @PluginMethod
    fun start(call: PluginCall) {
        if (!hasLocationPermission()) {
            val result = JSObject()
            result.put("started", false)
            call.resolve(result)
            return
        }
        val intervalMs = call.getLong("intervalMs", 30_000L) ?: 30_000L
        val minDisplacementM = call.getFloat("minDisplacementM", 25f) ?: 25f

        TrackingPrefs.setEnabled(context, true, intervalMs, minDisplacementM)
        val intent = Intent(context, LocationForegroundService::class.java).apply {
            putExtra(LocationForegroundService.EXTRA_INTERVAL_MS, intervalMs)
            putExtra(LocationForegroundService.EXTRA_MIN_DISPLACEMENT_M, minDisplacementM)
        }
        ContextCompat.startForegroundService(context, intent)

        val result = JSObject()
        result.put("started", true)
        call.resolve(result)
    }

    @PluginMethod
    fun stop(call: PluginCall) {
        TrackingPrefs.setEnabled(context, false)
        val intent = Intent(context, LocationForegroundService::class.java).apply {
            action = LocationForegroundService.ACTION_STOP
        }
        context.startService(intent)

        val result = JSObject()
        result.put("stopped", true)
        call.resolve(result)
    }

    @PluginMethod
    fun getStatus(call: PluginCall) {
        val result = JSObject()
        result.put("running", LocationForegroundService.isRunning)
        call.resolve(result)
    }

    // Overrides Plugin.checkPermissions(): the base implementation reports
    // raw per-alias state, but callers here want the foreground/background
    // shape used throughout the JS tracker.
    @PluginMethod
    override fun checkPermissions(call: PluginCall) {
        val result = JSObject()
        result.put("foreground", if (hasLocationPermission()) "granted" else "prompt")
        result.put("background", backgroundPermissionState())
        call.resolve(result)
    }

    @PluginMethod
    fun requestForegroundPermission(call: PluginCall) {
        if (hasLocationPermission()) {
            val result = JSObject()
            result.put("foreground", "granted")
            call.resolve(result)
            return
        }
        requestPermissionForAlias("location", call, "foregroundPermissionCallback")
    }

    @PermissionCallback
    private fun foregroundPermissionCallback(call: PluginCall) {
        val result = JSObject()
        result.put("foreground", if (hasLocationPermission()) "granted" else "denied")
        call.resolve(result)
    }

    @PluginMethod
    fun requestBackgroundPermission(call: PluginCall) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val result = JSObject()
            result.put("background", "not-applicable")
            call.resolve(result)
            return
        }
        if (backgroundPermissionState() == "granted") {
            val result = JSObject()
            result.put("background", "granted")
            call.resolve(result)
            return
        }
        requestPermissionForAlias("backgroundLocation", call, "backgroundPermissionCallback")
    }

    @PermissionCallback
    private fun backgroundPermissionCallback(call: PluginCall) {
        val result = JSObject()
        result.put("background", backgroundPermissionState())
        call.resolve(result)
    }

    @PluginMethod
    fun drainPings(call: PluginCall) {
        val pings = pingStore?.drainAll() ?: emptyList()
        val array = JSArray()
        for (p in pings) {
            val obj = JSObject()
            obj.put("ts", p.ts)
            obj.put("lat", p.lat)
            obj.put("lng", p.lng)
            p.accuracyM?.let { obj.put("accuracyM", it) }
            p.speedMps?.let { obj.put("speedMps", it) }
            array.put(obj)
        }
        val result = JSObject()
        result.put("pings", array)
        call.resolve(result)
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    private fun backgroundPermissionState(): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "not-applicable"
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
        return if (granted) "granted" else "prompt"
    }
}

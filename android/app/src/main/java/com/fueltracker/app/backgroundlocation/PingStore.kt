package com.fueltracker.app.backgroundlocation

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class StoredPing(
    val ts: Long,
    val lat: Double,
    val lng: Double,
    val accuracyM: Float?,
    val speedMps: Float?
)

/**
 * Local queue for pings collected by [LocationForegroundService]. The
 * service can run for a long time with the WebView/JS layer completely
 * unloaded (app swiped away), so pings land here first and are only handed
 * to the web app the next time it calls drainPings().
 */
class PingStore(context: Context) : SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "ts INTEGER NOT NULL," +
                "lat REAL NOT NULL," +
                "lng REAL NOT NULL," +
                "accuracy REAL," +
                "speed REAL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    @Synchronized
    fun insert(ping: StoredPing) {
        val values = ContentValues().apply {
            put("ts", ping.ts)
            put("lat", ping.lat)
            put("lng", ping.lng)
            ping.accuracyM?.let { put("accuracy", it) }
            ping.speedMps?.let { put("speed", it) }
        }
        writableDatabase.insert(TABLE, null, values)
    }

    /** Returns every queued ping, oldest first, and clears the queue. */
    @Synchronized
    fun drainAll(): List<StoredPing> {
        val db = writableDatabase
        val results = mutableListOf<StoredPing>()
        db.rawQuery("SELECT ts, lat, lng, accuracy, speed FROM $TABLE ORDER BY ts ASC", null).use { cursor ->
            while (cursor.moveToNext()) {
                results.add(
                    StoredPing(
                        ts = cursor.getLong(0),
                        lat = cursor.getDouble(1),
                        lng = cursor.getDouble(2),
                        accuracyM = if (cursor.isNull(3)) null else cursor.getFloat(3),
                        speedMps = if (cursor.isNull(4)) null else cursor.getFloat(4)
                    )
                )
            }
        }
        if (results.isNotEmpty()) {
            db.delete(TABLE, null, null)
        }
        return results
    }

    companion object {
        private const val DB_NAME = "fuel_tracker_pings.db"
        private const val DB_VERSION = 1
        private const val TABLE = "pings"
    }
}

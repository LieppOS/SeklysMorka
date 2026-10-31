package com.seklysmorka.remote.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.seklysmorka.remote.R
import com.seklysmorka.remote.SeklysMorkaApp
import com.seklysmorka.remote.data.entities.LocationTrackPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class LocationTrackingService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val app get() = application as SeklysMorkaApp
    private val fusedClient by lazy { LocationServices.getFusedLocationProviderClient(this) }
    private var lastSavedLocation: Location? = null
    private var trackingStarted = false

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.locations.forEach { location ->
                serviceScope.launch { saveIfUseful(location) }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForegroundWithType()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!app.prefs.locationTrackingEnabled) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        startTracking()
        return START_STICKY
    }

    override fun onDestroy() {
        runCatching { fusedClient.removeLocationUpdates(locationCallback) }
        serviceScope.cancel()
        trackingStarted = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("MissingPermission")
    private fun startTracking() {
        if (trackingStarted) return
        if (!hasLocationPermission()) {
            Log.w(TAG, "Location tracking requested without location permission")
            app.prefs.locationTrackingEnabled = false
            stopSelf()
            return
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, TRACK_INTERVAL_MS)
            .setMinUpdateIntervalMillis(TRACK_FASTEST_INTERVAL_MS)
            .setMinUpdateDistanceMeters(TRACK_MIN_DISTANCE_M)
            .setWaitForAccurateLocation(false)
            .build()

        runCatching {
            fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
            trackingStarted = true
            Log.d(TAG, "Location tracking started")
        }.onFailure { error ->
            Log.w(TAG, "Location tracking failed to start: ${error.message}")
            app.prefs.locationTrackingEnabled = false
            stopSelf()
        }
    }

    private suspend fun saveIfUseful(location: Location) {
        if (!location.hasAccuracy() || location.accuracy > MAX_ACCURACY_M) return

        val previous = lastSavedLocation
        if (previous != null) {
            val elapsed = location.time - previous.time
            val distance = previous.distanceTo(location)
            if (elapsed < FORCE_SAVE_INTERVAL_MS && distance < TRACK_MIN_DISTANCE_M) return
            if (elapsed > 0 && distance / (elapsed / 1000f) > MAX_REASONABLE_SPEED_MPS) return
        }

        app.database.locationTrackDao().insert(
            LocationTrackPoint(
                timestamp = location.time.takeIf { it > 0L } ?: System.currentTimeMillis(),
                latitude = location.latitude,
                longitude = location.longitude,
                accuracy = location.accuracy,
                altitude = location.altitude.takeIf { location.hasAltitude() },
                speed = location.speed.takeIf { location.hasSpeed() },
                batteryPercent = batteryPercent(),
                provider = location.provider
            )
        )
        lastSavedLocation = Location(location)
        app.database.locationTrackDao().deleteOlderThan(
            System.currentTimeMillis() - TimeUnit.DAYS.toMillis(RETENTION_DAYS)
        )
    }

    private fun batteryPercent(): Int? {
        val bm = getSystemService(BatteryManager::class.java) ?: return null
        val value = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return value.takeIf { it in 0..100 }
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun startForegroundWithType() {
        val locationType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && hasLocationPermission()) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), locationType)
        }.onFailure { error ->
            Log.w(TAG, "Could not start location foreground type: ${error.message}")
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), 0)
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, SeklysMorkaApp.TRACKING_CHANNEL_ID)
            .setContentTitle(getString(R.string.tracking_notification_title))
            .setContentText(getString(R.string.tracking_notification_text))
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val TAG = "SeklysLocationTrack"
        private const val NOTIFICATION_ID = 2
        private const val TRACK_INTERVAL_MS = 60_000L
        private const val TRACK_FASTEST_INTERVAL_MS = 30_000L
        private const val TRACK_MIN_DISTANCE_M = 25f
        private const val FORCE_SAVE_INTERVAL_MS = 5 * 60_000L
        private const val MAX_ACCURACY_M = 100f
        private const val MAX_REASONABLE_SPEED_MPS = 120f
        private const val RETENTION_DAYS = 30L

        fun setTrackingEnabled(context: Context, enabled: Boolean) {
            val app = context.applicationContext as? SeklysMorkaApp
            app?.prefs?.locationTrackingEnabled = enabled

            val intent = Intent(context.applicationContext, LocationTrackingService::class.java)
            if (enabled) {
                runCatching {
                    ContextCompat.startForegroundService(context.applicationContext, intent)
                }.onFailure { error ->
                    Log.w(TAG, "Could not start location tracking service: ${error.message}")
                }
            } else {
                context.applicationContext.stopService(intent)
            }
        }
    }
}

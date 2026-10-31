package com.seklysmorka.remote

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.google.android.material.color.DynamicColors
import com.seklysmorka.remote.data.AppDatabase
import com.seklysmorka.remote.data.entities.CommandConfig
import com.seklysmorka.remote.data.entities.CommandType
import com.seklysmorka.remote.monitor.WatchdogScheduler
import com.seklysmorka.remote.service.LocationTrackingService
import com.seklysmorka.remote.util.PrefsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SeklysMorkaApp : Application() {
    lateinit var database: AppDatabase
    lateinit var prefs: PrefsManager
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        DynamicColors.applyToActivitiesIfAvailable(this)
        database = AppDatabase.getInstance(this)
        prefs = PrefsManager(this)
        createNotificationChannels()
        seedDefaultCommands()
        if (prefs.serviceEnabled) {
            WatchdogScheduler.schedule(this)
        }
        if (prefs.locationTrackingEnabled) {
            LocationTrackingService.setTrackingEnabled(this, true)
        }
    }

    private fun createNotificationChannels() {
        val commandChannel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
        }
        val trackingChannel = NotificationChannel(
            TRACKING_CHANNEL_ID,
            getString(R.string.tracking_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.tracking_notification_channel_desc)
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(listOf(commandChannel, trackingChannel))
    }

    private fun seedDefaultCommands() {
        appScope.launch {
            val existingTypes = database.commandConfigDao().getAll()
                .map { it.commandType }
                .toSet()
            CommandType.entries
                .filter { it !in existingTypes }
                .forEach { type ->
                    database.commandConfigDao().insert(
                        CommandConfig(
                            commandType = type,
                            triggerPhrase = type.defaultTrigger,
                            enabled = true
                        )
                    )
                }
        }
    }

    companion object {
        const val CHANNEL_ID = "seklysmorka_service"
        const val TRACKING_CHANNEL_ID = "seklysmorka_location_tracking"
    }
}

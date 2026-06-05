package com.seklysmorka.remote

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.google.android.material.color.DynamicColors
import com.seklysmorka.remote.data.AppDatabase
import com.seklysmorka.remote.data.entities.CommandConfig
import com.seklysmorka.remote.data.entities.CommandType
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
        createNotificationChannel()
        seedDefaultCommands()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    private fun seedDefaultCommands() {
        appScope.launch {
            CommandType.values().forEach { type ->
                val existing = database.commandConfigDao().getByType(type)
                if (existing == null) {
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
    }

    companion object {
        const val CHANNEL_ID = "seklysmorka_service"
    }
}

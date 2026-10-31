package com.seklysmorka.remote.service

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.seklysmorka.remote.R
import com.seklysmorka.remote.SeklysMorkaApp
import com.seklysmorka.remote.commands.CommandExecutor
import com.seklysmorka.remote.commands.CommandResult
import com.seklysmorka.remote.data.entities.CommandLog
import com.seklysmorka.remote.data.entities.CommandType
import com.seklysmorka.remote.util.PhoneUtils
import kotlinx.coroutines.*

class CommandService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var executor: CommandExecutor

    override fun onCreate() {
        super.onCreate()
        executor = CommandExecutor(this)
        startForegroundWithType(specialUseForegroundServiceType())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val typeName = intent?.getStringExtra(EXTRA_COMMAND_TYPE)
        if (typeName == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val sender = intent.getStringExtra(EXTRA_SENDER)
        if (sender == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val arguments = intent.getStringExtra(EXTRA_ARGUMENTS).orEmpty()
        val pin = intent.getStringExtra(EXTRA_PIN)
        val canWipe = intent.getBooleanExtra(EXTRA_CAN_WIPE, false)

        val commandType = try {
            CommandType.valueOf(typeName)
        } catch (e: Exception) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        serviceScope.launch {
            val app = application as SeklysMorkaApp
            val testMode = app.prefs.testMode
            var result: CommandResult

            try {
                val foregroundError = upgradeForegroundTypeFor(commandType, testMode)
                result = if (foregroundError != null) {
                    foregroundError
                } else if (testMode) {
                    executor.getTestResult(commandType, arguments, pin, canWipe)
                        .withReplyPrefix("[TEST] ")
                } else {
                    executor.execute(commandType, arguments, pin, canWipe)
                }
            } catch (e: Exception) {
                result = CommandResult.failure("Error: ${e.message ?: e.javaClass.simpleName}")
            }

            val loggedResult = try {
                val smsDetails = executor.sendSmsReply(sender, result.reply)
                result.copy(details = listOfNotNull(result.details, smsDetails).joinToString("; ").ifBlank { null })
            } catch (e: Exception) {
                result.copy(
                    success = false,
                    details = "SMS reply failed: ${e.message ?: e.javaClass.simpleName}"
                )
            }

            try {
                app.database.commandLogDao().insert(
                    CommandLog(
                        sender = PhoneUtils.redact(sender),
                        commandType = commandType,
                        success = loggedResult.success,
                        message = loggedResult.logMessage()
                    )
                )
                app.database.commandLogDao().pruneOlderThan(LOG_RETENTION)
            } finally {
                stopSelf(startId)
            }
        }

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        executor.cleanup()
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, SeklysMorkaApp.CHANNEL_ID)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentText(getString(R.string.service_notification_text))
            .setSmallIcon(android.R.drawable.ic_menu_send)
            .setOngoing(true)
            .build()
    }

    private fun upgradeForegroundTypeFor(commandType: CommandType, testMode: Boolean): CommandResult? {
        if (testMode) return null

        val type = when {
            commandType == CommandType.LOCATE -> locationForegroundServiceType()
            commandType == CommandType.STATUS -> locationForegroundServiceType()
            commandType == CommandType.CAMERA_SNAP -> cameraForegroundServiceType()
            commandType.requiresPin -> cameraForegroundServiceType()
            else -> return null
        }

        return try {
            startForegroundWithType(type)
            null
        } catch (e: SecurityException) {
            if (commandType.requiresPin) {
                null // Optional: only needed if a wrong PIN triggers intruder photo capture.
            } else {
                val permissionName = if (commandType == CommandType.CAMERA_SNAP) "Camera" else "Location"
                CommandResult.failure("Error: $permissionName permission not granted")
            }
        }
    }

    private fun startForegroundWithType(type: Int) {
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
    }

    private fun specialUseForegroundServiceType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
    }

    private fun locationForegroundServiceType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        } else {
            0
        }
    }

    private fun cameraForegroundServiceType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
        } else {
            0
        }
    }

    companion object {
        const val NOTIFICATION_ID = 1
        const val EXTRA_COMMAND_TYPE = "command_type"
        const val EXTRA_SENDER = "sender"
        const val EXTRA_ARGUMENTS = "arguments"
        const val EXTRA_PIN = "pin"
        const val EXTRA_CAN_WIPE = "can_wipe"
        private const val LOG_RETENTION = 500
    }
}

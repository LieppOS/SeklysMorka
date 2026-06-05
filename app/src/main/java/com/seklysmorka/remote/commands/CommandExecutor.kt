package com.seklysmorka.remote.commands

import android.annotation.SuppressLint
import android.app.Activity
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.seklysmorka.remote.SeklysMorkaApp
import com.seklysmorka.remote.data.entities.CommandType
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

@SuppressLint("MissingPermission")
class CommandExecutor(private val context: Context) {

    private val app get() = context.applicationContext as SeklysMorkaApp

    suspend fun execute(type: CommandType, body: String, canWipe: Boolean): CommandResult {
        return when (type) {
            CommandType.HELP -> executeHelp()
            CommandType.LOCATE -> executeLocate()
            CommandType.RING -> executeRing()
            CommandType.RING_STOP -> executeRingStop()
            CommandType.STATUS -> executeStatus()
            CommandType.WIFI_ON -> executeWifiOn()
            CommandType.WIFI_OFF -> executeWifiOff()
            CommandType.MOBILE_DATA_ON -> executeMobileDataOn()
            CommandType.MOBILE_DATA_OFF -> executeMobileDataOff()
            CommandType.GPS_ON -> executeGpsOn()
            CommandType.GPS_OFF -> executeGpsOff()
            CommandType.REBOOT -> executeReboot(body)
            CommandType.SILENT_ON -> executeSilentOn()
            CommandType.SILENT_OFF -> executeSilentOff()
            CommandType.LOCK -> executeLock()
            CommandType.CAMERA_SNAP -> executeCameraSnap()
            CommandType.WIPE -> executeWipe(body, canWipe)
        }
    }

    fun getTestResult(type: CommandType, body: String, canWipe: Boolean): CommandResult {
        return when (type) {
            CommandType.HELP -> CommandResult.success(buildHelpText(CommandType.values().map {
                HelpCommand(it, it.defaultTrigger)
            }))
            CommandType.LOCATE -> CommandResult.success("\uD83D\uDCCD https://maps.google.com/?q=0.0,0.0 (accuracy: test)")
            CommandType.RING -> CommandResult.success("\uD83D\uDD14 Ringing for 60 seconds")
            CommandType.RING_STOP -> CommandResult.success("\uD83D\uDD15 Stopped")
            CommandType.STATUS -> CommandResult.success("Status: test mode")
            CommandType.WIFI_ON -> CommandResult.success("\uD83D\uDCF6 WiFi enabled")
            CommandType.WIFI_OFF -> CommandResult.success("\uD83D\uDCF6 WiFi disabled")
            CommandType.MOBILE_DATA_ON -> CommandResult.success("\uD83D\uDCF1 Mobile data enabled")
            CommandType.MOBILE_DATA_OFF -> CommandResult.success("\uD83D\uDCF1 Mobile data disabled")
            CommandType.GPS_ON -> CommandResult.success("\uD83D\uDCCD GPS enabled")
            CommandType.GPS_OFF -> CommandResult.success("\uD83D\uDCCD GPS disabled")
            CommandType.REBOOT -> if (verifyPin(body)) {
                CommandResult.success("\u267B\uFE0F Rebooting...")
            } else {
                CommandResult.failure("\u274C Invalid PIN")
            }
            CommandType.SILENT_ON -> CommandResult.success("\uD83D\uDD07 Silent mode on")
            CommandType.SILENT_OFF -> CommandResult.success("\uD83D\uDD0A Normal mode")
            CommandType.LOCK -> CommandResult.success("\uD83D\uDD12 Locked")
            CommandType.CAMERA_SNAP -> CommandResult.success("\uD83D\uDCF8 Photo saved: /test/path")
            CommandType.WIPE -> if (canWipe && verifyPin(body)) {
                CommandResult.success("\uD83D\uDC80 Wiping device...")
            } else if (!canWipe) {
                CommandResult.failure("\u274C Unauthorized")
            } else {
                CommandResult.failure("\u274C Invalid PIN")
            }
        }
    }

    private suspend fun getBestLocation(): Location? {
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val bestRef = java.util.concurrent.atomic.AtomicReference<Location?>(null)

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, LOCATION_UPDATE_INTERVAL_MS)
            .setMinUpdateIntervalMillis(LOCATION_UPDATE_INTERVAL_MS)
            .setWaitForAccurateLocation(false)
            .build()

        val streamed = withTimeoutOrNull(LOCATION_HARD_TIMEOUT_MS) {
            suspendCancellableCoroutine<Location?> { cont ->
                val callback = object : LocationCallback() {
                    override fun onLocationResult(result: LocationResult) {
                        for (loc in result.locations) {
                            val current = bestRef.get()
                            if (current == null || (loc.hasAccuracy() && loc.accuracy < (if (current.hasAccuracy()) current.accuracy else Float.MAX_VALUE))) {
                                bestRef.set(loc)
                            }
                        }
                        val current = bestRef.get()
                        if (current != null && current.hasAccuracy() && current.accuracy <= LOCATION_TARGET_ACCURACY_M) {
                            if (cont.isActive) {
                                runCatching { fusedClient.removeLocationUpdates(this) }
                                cont.resume(current)
                            }
                        }
                    }
                }
                runCatching {
                    fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
                cont.invokeOnCancellation {
                    runCatching { fusedClient.removeLocationUpdates(callback) }
                }
            }
        }
        if (streamed != null) return streamed

        // Timeout fired — return best fix received during window if any.
        bestRef.get()?.let { return it }

        // No fixes at all — fall back to last-known.
        val fusedLast = suspendCancellableCoroutine<Location?> { cont ->
            fusedClient.lastLocation
                .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }
        if (fusedLast != null) return fusedLast

        return getFrameworkCurrentLocation() ?: getFrameworkLastLocation()
    }


    private suspend fun getFrameworkCurrentLocation(): Location? {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val provider = preferredLocationProvider(locationManager) ?: return null

        return withTimeoutOrNull(15_000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (cont.isActive) cont.resume(location)
                        runCatching { locationManager.removeUpdates(this) }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                }

                runCatching {
                    @Suppress("DEPRECATION")
                    locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }

                cont.invokeOnCancellation {
                    runCatching { locationManager.removeUpdates(listener) }
                }
            }
        }
    }

    private fun getFrameworkLastLocation(): Location? {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).mapNotNull { provider ->
            runCatching {
                if (provider == LocationManager.PASSIVE_PROVIDER || locationManager.isProviderEnabled(provider)) {
                    locationManager.getLastKnownLocation(provider)
                } else {
                    null
                }
            }.getOrNull()
        }.maxWithOrNull(compareBy<Location> { it.time }.thenByDescending { it.accuracy })
    }

    private fun preferredLocationProvider(locationManager: LocationManager): String? {
        return when {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            locationManager.isProviderEnabled(LocationManager.PASSIVE_PROVIDER) -> LocationManager.PASSIVE_PROVIDER
            else -> null
        }
    }

    private suspend fun executeLocate(): CommandResult {
        val loc = getBestLocation()
        return if (loc != null) {
            CommandResult.success(formatLocationReply(loc))
        } else {
            CommandResult.failure("\uD83D\uDCCD Location unavailable")
        }
    }

    private suspend fun executeHelp(): CommandResult {
        return CommandResult.success(buildHelpText(app.database.commandConfigDao().getAll().map {
            HelpCommand(it.commandType, it.triggerPhrase, it.enabled)
        }))
    }

    private fun executeRing(): CommandResult {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.setStreamVolume(
            AudioManager.STREAM_ALARM,
            audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM),
            0
        )

        stopMediaPlayer()
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        mediaPlayer = MediaPlayer().apply {
            setDataSource(context, uri)
            setAudioStreamType(AudioManager.STREAM_ALARM)
            isLooping = true
            prepare()
            start()
        }

        val handler = Handler(context.mainLooper)
        stopRingRunnable = Runnable {
            stopMediaPlayer()
        }
        handler.postDelayed(stopRingRunnable!!, 60_000L)

        return CommandResult.success("\uD83D\uDD14 Ringing for 60 seconds")
    }

    private fun executeRingStop(): CommandResult {
        stopMediaPlayer()
        return CommandResult.success("\uD83D\uDD15 Stopped")
    }

    private suspend fun executeStatus(): CommandResult {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val batteryLevel = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val chargingType = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> "No"
        }

        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val wifiEnabled = wifiManager.isWifiEnabled
        val wifiInfo = if (wifiEnabled) wifiManager.connectionInfo?.ssid?.removeSurrounding("\"") ?: "N/A" else "off"

        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = connectivityManager.activeNetworkInfo
        val mobileData = activeNetwork?.type == ConnectivityManager.TYPE_MOBILE && activeNetwork.isConnected

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val ringerMode = when (audioManager.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            else -> "Normal"
        }

        val uptimeMs = SystemClock.elapsedRealtime()
        val uptimeHours = uptimeMs / 3_600_000
        val uptimeMinutes = (uptimeMs % 3_600_000) / 60_000
        val loc = getBestLocation()
        val locationText = if (loc != null) {
            formatLocationDetails(loc)
        } else {
            "unavailable"
        }

        return CommandResult.success(buildString {
            append("\uD83D\uDCCA Status\n")
            append("Battery: $batteryLevel% ($chargingType)\n")
            append("WiFi: ${if (wifiEnabled) "on ($wifiInfo)" else "off"}\n")
            append("Mobile data: ${if (mobileData) "on" else "off"}\n")
            append("GPS: ${if (gpsEnabled) "on" else "off"}\n")
            append("Location: $locationText\n")
            append("Ringer: $ringerMode\n")
            append("Uptime: ${uptimeHours}h ${uptimeMinutes}m")
        })
    }

    private fun formatLocationReply(loc: Location): String {
        return "\uD83D\uDCCD ${formatLocationDetails(loc)}"
    }

    private fun formatLocationDetails(loc: Location): String {
        return buildString {
            append("https://maps.google.com/?q=${loc.latitude},${loc.longitude}")
            append(" (accuracy: ${loc.accuracy.toInt()}m)")
            appendElevation(loc)
        }
    }

    private fun StringBuilder.appendElevation(loc: Location) {
        if (!loc.hasAltitude()) {
            append("\nElevation: unavailable")
            return
        }
        val hasMsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && loc.hasMslAltitude()
        val meters = if (hasMsl) loc.mslAltitudeMeters else loc.altitude
        val vAccOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && loc.hasVerticalAccuracy()
        val vAcc = if (vAccOk) loc.verticalAccuracyMeters else Float.NaN
        append("\nElevation: ${meters.toInt()}m")
        if (hasMsl) append(" MSL") else append(" (ellipsoid)")
        if (vAccOk) append(" (+/-${vAcc.toInt()}m)")
        if (!hasMsl || !vAccOk || vAcc > 10f) {
            append("\nElevation is approximate; treat as estimate.")
        }
    }

    private fun buildHelpText(commands: List<HelpCommand>): String {
        return buildString {
            append("SeklysMorka commands\n")
            commands.sortedBy { it.type.name }.forEach { command ->
                append(command.triggerPhrase)
                if (command.type.requiresPin()) append(" <PIN>")
                if (!command.enabled) append(" (disabled)")
                append(" - ")
                append(command.type.description)
                append('\n')
            }
            append("Usage: send the exact phrase from an authorized contact.")
        }.trim()
    }

    @Suppress("DEPRECATION")
    private fun executeWifiOn(): CommandResult {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        wifiManager.isWifiEnabled = true
        return CommandResult.success("\uD83D\uDCF6 WiFi enabled")
    }

    @Suppress("DEPRECATION")
    private fun executeWifiOff(): CommandResult {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        wifiManager.isWifiEnabled = false
        return CommandResult.success("\uD83D\uDCF6 WiFi disabled")
    }

    private fun executeMobileDataOn(): CommandResult {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        tm.isDataEnabled = true
        return CommandResult.success("\uD83D\uDCF1 Mobile data enabled")
    }

    private fun executeMobileDataOff(): CommandResult {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        tm.isDataEnabled = false
        return CommandResult.success("\uD83D\uDCF1 Mobile data disabled")
    }

    private fun executeGpsOn(): CommandResult {
        Settings.Secure.putInt(
            context.contentResolver,
            Settings.Secure.LOCATION_MODE,
            Settings.Secure.LOCATION_MODE_HIGH_ACCURACY
        )
        return CommandResult.success("\uD83D\uDCCD GPS enabled")
    }

    private fun executeGpsOff(): CommandResult {
        Settings.Secure.putInt(
            context.contentResolver,
            Settings.Secure.LOCATION_MODE,
            Settings.Secure.LOCATION_MODE_OFF
        )
        return CommandResult.success("\uD83D\uDCCD GPS disabled")
    }

    private fun executeReboot(body: String): CommandResult {
        if (!verifyPin(body)) return CommandResult.failure("\u274C Invalid PIN")
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.reboot(null)
        return CommandResult.success("\u267B\uFE0F Rebooting...")
    }

    private fun executeSilentOn(): CommandResult =
        setRingerModeSafe(AudioManager.RINGER_MODE_SILENT, "\uD83D\uDD07 Silent mode on")

    private fun executeSilentOff(): CommandResult =
        setRingerModeSafe(AudioManager.RINGER_MODE_NORMAL, "\uD83D\uDD0A Normal mode")

    private fun setRingerModeSafe(mode: Int, successMsg: String): CommandResult {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.ringerMode = mode
            CommandResult.success(successMsg)
        } catch (e: SecurityException) {
            val nm = context.getSystemService(NotificationManager::class.java)
            val dndGranted = nm?.isNotificationPolicyAccessGranted == true
            val accessText = if (dndGranted) "granted" else "not granted"
            CommandResult.failure(
                "\u274C Ringer change blocked. DND access is $accessText for ${context.packageName}. " +
                    "Enable: Settings -> Apps -> Special access -> Do Not Disturb -> SeklysMorka. ${e.message.orEmpty()}"
            )
        }
    }

    private fun executeLock(): CommandResult {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        dpm.lockNow()
        return CommandResult.success("\uD83D\uDD12 Locked")
    }

    private suspend fun executeCameraSnap(): CommandResult {
        val cameraCommand = CameraCommand(context)
        return cameraCommand.takePhoto()
    }

    private fun executeWipe(body: String, canWipe: Boolean): CommandResult {
        if (!canWipe) return CommandResult.failure("\u274C Unauthorized — contact not permitted to wipe")
        if (!verifyPin(body)) return CommandResult.failure("\u274C Invalid PIN")
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        dpm.wipeData(0)
        return CommandResult.success("\uD83D\uDC80 Wiping device...")
    }

    private fun verifyPin(body: String): Boolean {
        val masterPin = app.prefs.masterPin
        if (masterPin.isEmpty()) return false
        val tokens = body.trim().split("\\s+".toRegex())
        val lastToken = tokens.lastOrNull() ?: return false
        return lastToken == masterPin
    }

    suspend fun sendSmsReply(recipient: String, message: String): String {
        val (smsManager, subId) = getSmsManager()
        val parts = smsManager.divideMessage(message).ifEmpty { listOf(message) }
        val action = "$SMS_SENT_ACTION.${SystemClock.uptimeMillis()}"

        val sent = withTimeoutOrNull(60_000L) {
            suspendCancellableCoroutine<SmsSendStatus> { cont ->
                var remaining = parts.size
                var firstFailure: String? = null

                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(receiverContext: Context, intent: Intent) {
                        val part = intent.getIntExtra(EXTRA_SMS_PART, -1)
                        val result = smsResultToString(resultCode)
                        Log.d(TAG, "SMS sent callback: recipient=$recipient subId=$subId part=$part result=$result")
                        if (resultCode != Activity.RESULT_OK && firstFailure == null) {
                            firstFailure = result
                        }
                        remaining -= 1
                        if (remaining <= 0 && cont.isActive) {
                            cont.resume(SmsSendStatus(firstFailure))
                        }
                    }
                }

                registerSmsSentReceiver(receiver, action)
                cont.invokeOnCancellation {
                    runCatching { context.unregisterReceiver(receiver) }
                }

                val sentIntents = parts.indices.map { index ->
                    PendingIntent.getBroadcast(
                        context,
                        SMS_SENT_REQUEST_BASE + index,
                        Intent(action).setPackage(context.packageName).putExtra(EXTRA_SMS_PART, index),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }

                runCatching {
                    if (parts.size == 1) {
                        smsManager.sendTextMessage(recipient, null, parts.first(), sentIntents.first(), null)
                    } else {
                        smsManager.sendMultipartTextMessage(
                            recipient,
                            null,
                            ArrayList(parts),
                            ArrayList(sentIntents),
                            null
                        )
                    }
                }.onFailure { error ->
                    runCatching { context.unregisterReceiver(receiver) }
                    if (cont.isActive) {
                        cont.resume(SmsSendStatus(error.message ?: error.javaClass.simpleName))
                    }
                }
            }
        } ?: SmsSendStatus("Timed out waiting for SMS sent callback")

        if (sent.failure != null) {
            throw SmsSendException(sent.failure)
        }
        return "SMS accepted by radio on subId=$subId"
    }

    private fun getSmsManager(): Pair<SmsManager, Int> {
        val defaultSubId = SubscriptionManager.getDefaultSmsSubscriptionId()
        val subId = if (isValidSubscriptionId(defaultSubId)) {
            defaultSubId
        } else {
            val subscriptionManager = context.getSystemService(SubscriptionManager::class.java)
            subscriptionManager.activeSubscriptionInfoList?.firstOrNull()?.subscriptionId
                ?: INVALID_SUBSCRIPTION_ID
        }

        Log.d(TAG, "Using SMS subscription id: $subId")
        return if (isValidSubscriptionId(subId)) {
            SmsManager.getSmsManagerForSubscriptionId(subId) to subId
        } else {
            SmsManager.getDefault() to subId
        }
    }

    private fun isValidSubscriptionId(subId: Int): Boolean {
        return subId != INVALID_SUBSCRIPTION_ID && subId >= 0
    }

    private fun registerSmsSentReceiver(receiver: BroadcastReceiver, action: String) {
        val filter = IntentFilter(action)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
    }

    private fun smsResultToString(resultCode: Int): String {
        return when (resultCode) {
            Activity.RESULT_OK -> "OK"
            SmsManager.RESULT_ERROR_GENERIC_FAILURE -> "GENERIC_FAILURE"
            SmsManager.RESULT_ERROR_NO_SERVICE -> "NO_SERVICE"
            SmsManager.RESULT_ERROR_NULL_PDU -> "NULL_PDU"
            SmsManager.RESULT_ERROR_RADIO_OFF -> "RADIO_OFF"
            SmsManager.RESULT_ERROR_LIMIT_EXCEEDED -> "LIMIT_EXCEEDED"
            SmsManager.RESULT_ERROR_FDN_CHECK_FAILURE -> "FDN_CHECK_FAILURE"
            SmsManager.RESULT_ERROR_SHORT_CODE_NOT_ALLOWED -> "SHORT_CODE_NOT_ALLOWED"
            SmsManager.RESULT_ERROR_SHORT_CODE_NEVER_ALLOWED -> "SHORT_CODE_NEVER_ALLOWED"
            else -> "UNKNOWN_RESULT_$resultCode"
        }
    }

    fun cleanup() {
        // Ring playback is process-level so RING_STOP can work after this service stops.
    }

    private fun stopMediaPlayer() {
        stopRingRunnable?.let {
            Handler(context.mainLooper).removeCallbacks(it)
        }
        stopRingRunnable = null
        mediaPlayer?.let {
            if (it.isPlaying) it.stop()
            it.release()
        }
        mediaPlayer = null
    }

    companion object {
        private const val TAG = "SeklysCommandExecutor"
        private const val SMS_SENT_ACTION = "com.seklysmorka.remote.SMS_SENT"
        private const val EXTRA_SMS_PART = "sms_part"
        private const val SMS_SENT_REQUEST_BASE = 42_000
        private const val INVALID_SUBSCRIPTION_ID = -1
        private var mediaPlayer: MediaPlayer? = null
        private var stopRingRunnable: Runnable? = null
        private const val LOCATION_TARGET_ACCURACY_M = 10f
        private const val LOCATION_HARD_TIMEOUT_MS = 30_000L
        private const val LOCATION_UPDATE_INTERVAL_MS = 1_000L
    }

    private data class SmsSendStatus(val failure: String?)
    private data class HelpCommand(
        val type: CommandType,
        val triggerPhrase: String,
        val enabled: Boolean = true
    )

    class SmsSendException(message: String) : Exception(message)
}

private fun CommandType.requiresPin(): Boolean {
    return this == CommandType.REBOOT || this == CommandType.WIPE
}

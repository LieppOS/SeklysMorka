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
import com.seklysmorka.remote.alerts.OwnerAlertSender
import com.seklysmorka.remote.data.entities.AuthorizedContact
import com.seklysmorka.remote.data.entities.CommandType
import com.seklysmorka.remote.monitor.DeviceSnapshot
import com.seklysmorka.remote.service.LocationTrackingService
import com.seklysmorka.remote.tracking.LocationTrackStats
import com.seklysmorka.remote.util.PhoneUtils
import java.io.File
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

@SuppressLint("MissingPermission")
class CommandExecutor(private val context: Context) {

    private val app get() = context.applicationContext as SeklysMorkaApp

    suspend fun execute(type: CommandType, arguments: String, pin: String?, canWipe: Boolean): CommandResult {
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
            CommandType.REBOOT -> executeReboot(pin)
            CommandType.SILENT_ON -> executeSilentOn()
            CommandType.SILENT_OFF -> executeSilentOff()
            CommandType.LOCK -> executeLock()
            CommandType.CAMERA_SNAP -> executeCameraSnap()
            CommandType.SUPER_FLASHLIGHT -> executeSuperFlashlight()
            CommandType.CAMPLIGHT_HOLD -> executeCamplightHold()
            CommandType.ADD_CONTACT -> executeAddContact(arguments, pin)
            CommandType.REMOVE_CONTACT -> executeRemoveContact(arguments, pin)
            CommandType.LIST_CONTACTS -> executeListContacts(pin)
            CommandType.ALLOW_WIPE -> executeSetContactWipe(arguments, pin, true)
            CommandType.DENY_WIPE -> executeSetContactWipe(arguments, pin, false)
            CommandType.TRACKING_ON -> executeTrackingOn(pin)
            CommandType.TRACKING_OFF -> executeTrackingOff(pin)
            CommandType.TODAY_ROUTE -> executeTodayRoute(pin)
            CommandType.WIPE -> executeWipe(pin, canWipe)
        }
    }

    fun getTestResult(type: CommandType, arguments: String, pin: String?, canWipe: Boolean): CommandResult {
        return when (type) {
            CommandType.HELP -> CommandResult.success(buildHelpText(CommandType.entries.map {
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
            CommandType.REBOOT -> verifyPinOnly(pin) ?: CommandResult.success("\u267B\uFE0F Rebooting...")
            CommandType.SILENT_ON -> CommandResult.success("\uD83D\uDD07 Silent mode on")
            CommandType.SILENT_OFF -> CommandResult.success("\uD83D\uDD0A Normal mode")
            CommandType.LOCK -> CommandResult.success("\uD83D\uDD12 Locked")
            CommandType.CAMERA_SNAP -> CommandResult.success("\uD83D\uDCF8 Photo saved: /test/path")
            CommandType.SUPER_FLASHLIGHT -> CommandResult.success("\uD83D\uDD26 Super flashlight toggling every 1 second for 60 seconds")
            CommandType.CAMPLIGHT_HOLD -> CommandResult.success("\uD83D\uDD26 Super flashlight on for 5 minutes")
            CommandType.ADD_CONTACT -> getAddContactTestResult(arguments, pin)
            CommandType.REMOVE_CONTACT -> getPhoneCommandTestResult(arguments, pin, REMOVE_CONTACT_USAGE, "Contact removed")
            CommandType.LIST_CONTACTS -> verifyPinOnly(pin) ?: CommandResult.success("Authorized contacts: test mode")
            CommandType.ALLOW_WIPE -> getPhoneCommandTestResult(arguments, pin, ALLOW_WIPE_USAGE, "Wipe allowed")
            CommandType.DENY_WIPE -> getPhoneCommandTestResult(arguments, pin, DENY_WIPE_USAGE, "Wipe denied")
            CommandType.TRACKING_ON -> verifyPinOnly(pin) ?: CommandResult.success("✅ Daily route tracking enabled")
            CommandType.TRACKING_OFF -> verifyPinOnly(pin) ?: CommandResult.success("✅ Daily route tracking disabled")
            CommandType.TODAY_ROUTE -> verifyPinOnly(pin) ?: CommandResult.success("Today route: test mode")
            CommandType.WIPE -> if (!canWipe) {
                CommandResult.failure("\u274C Unauthorized")
            } else {
                verifyPinOnly(pin) ?: CommandResult.success("\uD83D\uDC80 Wiping device...")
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

        // Stop any prior playback first (this also restores a previously saved volume),
        // then snapshot the current alarm volume so we can restore it when ringing stops.
        stopMediaPlayer()
        previousAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
        audioManager.setStreamVolume(
            AudioManager.STREAM_ALARM,
            audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM),
            0
        )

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
        // STATUS uses a fast last-known fix; LOCATE does the full high-accuracy stream.
        val loc = getFrameworkLastLocation()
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
                command.type.argumentHint?.let { append(" $it") }
                if (command.type.requiresPin) append(" <PIN>")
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

    private suspend fun executeReboot(pin: String?): CommandResult {
        verifyPin(pin)?.let { return it }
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

    private fun executeSuperFlashlight(): CommandResult {
        if (!File(SUPER_FLASHLIGHT_SCRIPT).exists()) {
            return CommandResult.failure("\u274C Super flashlight script not found: $SUPER_FLASHLIGHT_SCRIPT")
        }

        stopSuperFlashlightLoop()
        stopCamplightHoldTimer()

        val firstToggle = runCamplightToggleScript()
        if (firstToggle.isFailure) {
            return CommandResult.failure("\u274C Super flashlight failed: ${firstToggle.errorMessage()}")
        }

        val worker = Thread {
            val endAt = SystemClock.elapsedRealtime() + SUPER_FLASHLIGHT_DURATION_MS
            var nextRunAt = SystemClock.elapsedRealtime() + SUPER_FLASHLIGHT_INTERVAL_MS

            try {
                while (!Thread.currentThread().isInterrupted && SystemClock.elapsedRealtime() < endAt) {
                    val sleepMs = nextRunAt - SystemClock.elapsedRealtime()
                    if (sleepMs > 0) {
                        try {
                            Thread.sleep(sleepMs)
                        } catch (e: InterruptedException) {
                            Thread.currentThread().interrupt()
                            break
                        }
                    }

                    if (Thread.currentThread().isInterrupted || SystemClock.elapsedRealtime() >= endAt) break

                    val toggleResult = runCamplightToggleScript()
                    if (toggleResult.isFailure) {
                        Log.w(TAG, "Super flashlight toggle failed: ${toggleResult.errorMessage()}")
                        break
                    }
                    nextRunAt += SUPER_FLASHLIGHT_INTERVAL_MS
                }
            } finally {
                if (superFlashlightThread === Thread.currentThread()) {
                    superFlashlightThread = null
                }
            }
        }.apply {
            name = "SeklysSuperFlashlight"
            isDaemon = true
        }

        superFlashlightThread = worker
        worker.start()

        return CommandResult.success("\uD83D\uDD26 Super flashlight toggling every 1 second for 60 seconds")
    }

    private fun runCamplightToggleScript(): Result<Unit> {
        return runCatching {
            val process = ProcessBuilder("/system/bin/sh", SUPER_FLASHLIGHT_SCRIPT)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(SUPER_FLASHLIGHT_SCRIPT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                throw IllegalStateException("script timed out")
            }

            val output = process.inputStream.bufferedReader().use { it.readText().trim() }
            val exitCode = process.exitValue()
            if (exitCode != 0) {
                val outputSuffix = output.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()
                throw IllegalStateException("script exited $exitCode$outputSuffix")
            }
        }
    }

    private fun Result<Unit>.errorMessage(): String {
        val error = exceptionOrNull()
        return error?.message ?: error?.javaClass?.simpleName ?: "unknown error"
    }

    private fun stopSuperFlashlightLoop() {
        superFlashlightThread?.interrupt()
        superFlashlightThread = null
    }

    private fun executeCamplightHold(): CommandResult {
        stopSuperFlashlightLoop()
        stopCamplightHoldTimer()

        val turnOn = runRootCamplightCommand(CAMPLIGHT_ON_VALUE)
        if (turnOn.isFailure) {
            return CommandResult.failure("\u274C Super flashlight failed: ${turnOn.errorMessage()}")
        }

        val worker = Thread {
            try {
                Thread.sleep(CAMPLIGHT_HOLD_DURATION_MS)
                val turnOff = runRootCamplightCommand(CAMPLIGHT_OFF_VALUE)
                if (turnOff.isFailure) {
                    Log.w(TAG, "Super flashlight turn-off failed: ${turnOff.errorMessage()}")
                }
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
            } finally {
                if (camplightHoldThread === Thread.currentThread()) {
                    camplightHoldThread = null
                }
            }
        }.apply {
            name = "SeklysCamplightHold"
            isDaemon = true
        }

        camplightHoldThread = worker
        worker.start()

        return CommandResult.success("\uD83D\uDD26 Super flashlight on for 5 minutes")
    }

    private fun runRootCamplightCommand(value: Int): Result<Unit> {
        return runCatching {
            val process = ProcessBuilder(
                "su",
                "-c",
                "echo $value > $CAMPLIGHT_CONTROL_PATH"
            ).redirectErrorStream(true).start()

            val finished = process.waitFor(CAMPLIGHT_ROOT_COMMAND_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                throw IllegalStateException("root command timed out")
            }

            val output = process.inputStream.bufferedReader().use { it.readText().trim() }
            val exitCode = process.exitValue()
            if (exitCode != 0) {
                val outputSuffix = output.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()
                throw IllegalStateException("root command exited $exitCode$outputSuffix")
            }
        }
    }

    private fun stopCamplightHoldTimer() {
        camplightHoldThread?.interrupt()
        camplightHoldThread = null
    }

    private suspend fun executeAddContact(arguments: String, pin: String?): CommandResult {
        verifyPin(pin)?.let { return it }
        val request = AddContactCommandParser.parse(arguments)
            ?: return CommandResult.failure("\u274C ${AddContactCommandParser.USAGE}")

        val contactDao = app.database.contactDao()
        val existing = contactDao.getAll()
            .firstOrNull { PhoneUtils.phonesMatch(it.phoneNumber, request.phoneNumber) }
        if (existing != null) {
            if (!existing.enabled) {
                contactDao.setEnabled(existing.id, true)
                return CommandResult.success(
                    "\u2705 Re-enabled authorized contact: ${existing.name} (${PhoneUtils.redact(existing.phoneNumber)})"
                )
            }
            return CommandResult.success(
                "\u2705 Contact already authorized: ${existing.name} (${PhoneUtils.redact(existing.phoneNumber)})"
            )
        }

        val insertResult = runCatching {
            contactDao.insert(
                AuthorizedContact(
                    name = request.name,
                    phoneNumber = request.phoneNumber,
                    canWipe = false,
                    enabled = true
                )
            )
        }
        return if (insertResult.isSuccess) {
            CommandResult.success(
                "\u2705 Authorized contact added: ${request.name} (${PhoneUtils.redact(request.phoneNumber)})"
            )
        } else {
            CommandResult.failure("\u274C Could not add contact; it may already exist")
        }
    }

    private fun getAddContactTestResult(arguments: String, pin: String?): CommandResult {
        verifyPinOnly(pin)?.let { return it }
        val request = AddContactCommandParser.parse(arguments)
            ?: return CommandResult.failure("\u274C ${AddContactCommandParser.USAGE}")
        return CommandResult.success(
            "\u2705 Authorized contact added: ${request.name} (${PhoneUtils.redact(request.phoneNumber)})"
        )
    }

    private suspend fun executeRemoveContact(arguments: String, pin: String?): CommandResult {
        verifyPin(pin)?.let { return it }
        val phone = parsePhoneArgument(arguments)
            ?: return CommandResult.failure("\u274C $REMOVE_CONTACT_USAGE")
        val contact = findContactByPhone(phone)
            ?: return CommandResult.failure("\u274C Contact not found: ${PhoneUtils.redact(phone)}")
        app.database.contactDao().delete(contact)
        return CommandResult.success("\u2705 Removed contact: ${contact.name} (${PhoneUtils.redact(contact.phoneNumber)})")
    }

    private suspend fun executeListContacts(pin: String?): CommandResult {
        verifyPin(pin)?.let { return it }
        val contacts = app.database.contactDao().getAll().sortedBy { it.name.lowercase() }
        if (contacts.isEmpty()) return CommandResult.success("No authorized contacts")

        val body = contacts.joinToString("\n") { contact ->
            val enabled = if (contact.enabled) "enabled" else "disabled"
            val wipe = if (contact.canWipe) ", can wipe" else ""
            "${contact.name}: ${PhoneUtils.redact(contact.phoneNumber)} ($enabled$wipe)"
        }
        return CommandResult.success("Authorized contacts:\n$body")
    }

    private suspend fun executeSetContactWipe(arguments: String, pin: String?, canWipe: Boolean): CommandResult {
        verifyPin(pin)?.let { return it }
        val usage = if (canWipe) ALLOW_WIPE_USAGE else DENY_WIPE_USAGE
        val phone = parsePhoneArgument(arguments)
            ?: return CommandResult.failure("\u274C $usage")
        val contact = findContactByPhone(phone)
            ?: return CommandResult.failure("\u274C Contact not found: ${PhoneUtils.redact(phone)}")

        app.database.contactDao().setCanWipe(contact.id, canWipe)
        val action = if (canWipe) "allowed to wipe" else "not allowed to wipe"
        return CommandResult.success(
            "\u2705 ${contact.name} is now $action (${PhoneUtils.redact(contact.phoneNumber)})"
        )
    }

    private suspend fun findContactByPhone(phone: String): AuthorizedContact? {
        return app.database.contactDao().getAll()
            .firstOrNull { PhoneUtils.phonesMatch(it.phoneNumber, phone) }
    }

    private fun parsePhoneArgument(arguments: String): String? {
        val phoneText = arguments.trim().split(Regex("\\s+")).firstOrNull { it.isNotBlank() }
        return phoneText?.let { PhoneUtils.normalizeToE164OrNull(it) }
    }

    private fun getPhoneCommandTestResult(
        arguments: String,
        pin: String?,
        usage: String,
        successPrefix: String
    ): CommandResult {
        verifyPinOnly(pin)?.let { return it }
        val phone = parsePhoneArgument(arguments)
            ?: return CommandResult.failure("\u274C $usage")
        return CommandResult.success("\u2705 $successPrefix: ${PhoneUtils.redact(phone)}")
    }

    private suspend fun executeTrackingOn(pin: String?): CommandResult {
        verifyPin(pin)?.let { return it }
        LocationTrackingService.setTrackingEnabled(context, true)
        return CommandResult.success("\u2705 Daily route tracking enabled")
    }

    private suspend fun executeTrackingOff(pin: String?): CommandResult {
        verifyPin(pin)?.let { return it }
        LocationTrackingService.setTrackingEnabled(context, false)
        return CommandResult.success("\u2705 Daily route tracking disabled")
    }

    private suspend fun executeTodayRoute(pin: String?): CommandResult {
        verifyPin(pin)?.let { return it }
        val (start, end) = todayRangeMillis()
        val points = app.database.locationTrackDao().getBetween(start, end)
        return CommandResult.success(LocationTrackStats.formatForSms(points))
    }

    private fun todayRangeMillis(): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = start.clone() as Calendar
        end.add(Calendar.DAY_OF_YEAR, 1)
        end.add(Calendar.MILLISECOND, -1)
        return start.timeInMillis to end.timeInMillis
    }

    private suspend fun executeWipe(pin: String?, canWipe: Boolean): CommandResult {
        if (!canWipe) return CommandResult.failure("\u274C Unauthorized — contact not permitted to wipe")
        verifyPin(pin)?.let { return it }
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        dpm.wipeData(0)
        return CommandResult.success("\uD83D\uDC80 Wiping device...")
    }

    private suspend fun verifyPin(pin: String?): CommandResult? {
        val candidate = pin?.trim().takeUnless { it.isNullOrBlank() }
            ?: return CommandResult.failure("\u274C PIN required")
        val result = app.prefs.verifyMasterPinWithRateLimit(candidate)
        if (result.accepted) return null

        if (result.lockoutStarted) {
            sendIntruderPinAlert()
        }

        return CommandResult.failure(result.message ?: "\u274C Invalid PIN")
    }

    private fun verifyPinOnly(pin: String?): CommandResult? {
        val candidate = pin?.trim().takeUnless { it.isNullOrBlank() }
            ?: return CommandResult.failure("\u274C PIN required")
        val result = app.prefs.verifyMasterPinWithRateLimit(candidate)
        return if (result.accepted) {
            null
        } else {
            CommandResult.failure(result.message ?: "\u274C Invalid PIN")
        }
    }

    private suspend fun sendIntruderPinAlert() {
        val photoResult = runCatching { CameraCommand(context).takePhoto() }.getOrElse { error ->
            CommandResult.failure("Photo failed: ${error.message ?: error.javaClass.simpleName}")
        }
        val message = buildString {
            append("SeklysMorka ALERT: wrong SMS PIN lockout\n")
            append("Battery: ${DeviceSnapshot.batterySummary(context)}\n")
            append("Location: ${DeviceSnapshot.lastKnownLocationSummary(context)}\n")
            append("Camera: ${photoResult.reply}")
        }
        val alert = OwnerAlertSender(context).send(message)
        if (!alert.sent) {
            Log.w(TAG, "Intruder PIN alert failed: ${alert.details}")
        }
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
                        Log.d(TAG, "SMS sent callback: recipient=${PhoneUtils.redact(recipient)} part=$part result=$result")
                        if (resultCode != Activity.RESULT_OK && firstFailure == null) {
                            firstFailure = result
                        }
                        remaining -= 1
                        if (remaining <= 0) {
                            runCatching { context.unregisterReceiver(this) }
                            if (cont.isActive) {
                                cont.resume(SmsSendStatus(firstFailure))
                            }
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
        return "SMS accepted by radio"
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

        Log.d(TAG, "Selected SMS subscription for reply")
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
        previousAlarmVolume?.let { volume ->
            runCatching {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                am.setStreamVolume(AudioManager.STREAM_ALARM, volume, 0)
            }
            previousAlarmVolume = null
        }
    }

    companion object {
        private const val TAG = "SeklysCommandExecutor"
        private const val SMS_SENT_ACTION = "com.seklysmorka.remote.SMS_SENT"
        private const val EXTRA_SMS_PART = "sms_part"
        private const val SMS_SENT_REQUEST_BASE = 42_000
        private const val INVALID_SUBSCRIPTION_ID = -1
        private const val SUPER_FLASHLIGHT_SCRIPT = "/system/bin/toggle_camplight.sh"
        private const val SUPER_FLASHLIGHT_DURATION_MS = 60_000L
        private const val SUPER_FLASHLIGHT_INTERVAL_MS = 1_000L
        private const val SUPER_FLASHLIGHT_SCRIPT_TIMEOUT_MS = 5_000L
        private const val CAMPLIGHT_CONTROL_PATH = "/sys/devices/platform/yft_camplight/leds_ctl"
        private const val CAMPLIGHT_ON_VALUE = 6
        private const val CAMPLIGHT_OFF_VALUE = 0
        private const val CAMPLIGHT_HOLD_DURATION_MS = 5 * 60_000L
        private const val CAMPLIGHT_ROOT_COMMAND_TIMEOUT_MS = 5_000L
        private const val REMOVE_CONTACT_USAGE = "Usage: remove contact <phone> <PIN>"
        private const val ALLOW_WIPE_USAGE = "Usage: allow wipe <phone> <PIN>"
        private const val DENY_WIPE_USAGE = "Usage: deny wipe <phone> <PIN>"
        private var mediaPlayer: MediaPlayer? = null
        private var stopRingRunnable: Runnable? = null
        private var previousAlarmVolume: Int? = null
        @Volatile private var superFlashlightThread: Thread? = null
        @Volatile private var camplightHoldThread: Thread? = null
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

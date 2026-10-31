package com.seklysmorka.remote.monitor

import android.annotation.SuppressLint
import android.content.Context
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import com.seklysmorka.remote.SeklysMorkaApp
import com.seklysmorka.remote.alerts.OwnerAlertSender

class SimChangeMonitor(private val context: Context) {
    private val app get() = context.applicationContext as SeklysMorkaApp

    suspend fun checkAndNotify(reason: String): SimCheckResult {
        if (!app.prefs.serviceEnabled) {
            return SimCheckResult(false, "service disabled")
        }

        val snapshot = readSimSnapshot()
        if (snapshot.fingerprint.isBlank()) {
            return SimCheckResult(false, "no active SIM fingerprint")
        }

        val previous = app.prefs.lastSimFingerprint
        if (previous.isBlank()) {
            app.prefs.lastSimFingerprint = snapshot.fingerprint
            return SimCheckResult(false, "stored initial SIM fingerprint")
        }

        if (previous == snapshot.fingerprint) {
            return SimCheckResult(false, "SIM unchanged")
        }

        val message = buildAlertMessage(reason, snapshot)
        val result = OwnerAlertSender(context).send(message)
        if (result.sent) {
            app.prefs.lastSimFingerprint = snapshot.fingerprint
            app.prefs.lastSimChangeAlertAt = System.currentTimeMillis()
            Log.w(TAG, "SIM-change alert sent")
            return SimCheckResult(true, result.details)
        }

        Log.w(TAG, "SIM changed but alert failed: ${result.details}")
        return SimCheckResult(false, "alert failed: ${result.details}")
    }

    private fun buildAlertMessage(reason: String, snapshot: SimSnapshot): String {
        return buildString {
            append("SeklysMorka ALERT: SIM changed")
            if (reason.isNotBlank()) append(" ($reason)")
            append('\n')
            append("SIM: ${snapshot.displayText}\n")
            append("Battery: ${DeviceSnapshot.batterySummary(context)}\n")
            append("Location: ${DeviceSnapshot.lastKnownLocationSummary(context)}")
        }
    }

    @SuppressLint("MissingPermission", "HardwareIds")
    private fun readSimSnapshot(): SimSnapshot {
        val parts = mutableListOf<String>()
        val display = mutableListOf<String>()

        val subscriptionManager = context.getSystemService(SubscriptionManager::class.java)
        val subscriptions = runCatching {
            subscriptionManager.activeSubscriptionInfoList.orEmpty()
        }.getOrElse { emptyList() }

        subscriptions.sortedBy { it.simSlotIndex }.forEach { info ->
            val simPart = info.toFingerprintPart()
            if (simPart.isNotBlank()) parts += simPart
            display += info.toDisplayPart()
        }

        if (parts.isEmpty()) {
            readTelephonyFallback()?.let {
                parts += it
                display += it
            }
        }

        return SimSnapshot(
            fingerprint = parts.sorted().joinToString("||"),
            displayText = display.ifEmpty { listOf("unknown") }.joinToString("; ")
        )
    }

    @Suppress("DEPRECATION")
    private fun SubscriptionInfo.toFingerprintPart(): String {
        val icc = runCatching { iccId.orEmpty() }.getOrDefault("")
        val number = runCatching { number.orEmpty() }.getOrDefault("")
        val carrier = runCatching { carrierName?.toString().orEmpty() }.getOrDefault("")
        val country = runCatching { countryIso.orEmpty() }.getOrDefault("")
        return listOf(
            "slot=$simSlotIndex",
            "icc=$icc",
            "number=$number",
            "carrier=$carrier",
            "country=$country"
        ).joinToString("|")
    }

    @Suppress("DEPRECATION")
    private fun SubscriptionInfo.toDisplayPart(): String {
        val number = runCatching { number.orEmpty() }.getOrDefault("").ifBlank { "unknown number" }
        val carrier = runCatching { carrierName?.toString().orEmpty() }.getOrDefault("").ifBlank { "unknown carrier" }
        val country = runCatching { countryIso.orEmpty() }.getOrDefault("").ifBlank { "unknown country" }
        return "slot $simSlotIndex, $carrier, $country, $number"
    }

    @SuppressLint("MissingPermission", "HardwareIds")
    @Suppress("DEPRECATION")
    private fun readTelephonyFallback(): String? {
        val tm = context.getSystemService(TelephonyManager::class.java) ?: return null
        val simSerial = runCatching { tm.simSerialNumber.orEmpty() }.getOrDefault("")
        val subscriber = runCatching { tm.subscriberId.orEmpty() }.getOrDefault("")
        val number = runCatching { tm.line1Number.orEmpty() }.getOrDefault("")
        val carrier = runCatching { tm.simOperatorName.orEmpty() }.getOrDefault("")
        val country = runCatching { tm.simCountryIso.orEmpty() }.getOrDefault("")
        val joined = listOf(simSerial, subscriber, number, carrier, country)
            .filter { it.isNotBlank() }
            .joinToString("|")
        return joined.takeIf { it.isNotBlank() }
    }

    companion object {
        private const val TAG = "SeklysSimMonitor"
    }
}

data class SimSnapshot(
    val fingerprint: String,
    val displayText: String
)

data class SimCheckResult(
    val alertSent: Boolean,
    val details: String
)

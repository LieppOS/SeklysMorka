package com.seklysmorka.remote.util

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import kotlin.math.ceil

class PrefsManager(context: Context) {
    private val prefs: SharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(context)

    init {
        migrateLegacyMasterPinIfNeeded()
    }

    var serviceEnabled: Boolean
        get() = prefs.getBoolean(KEY_SERVICE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_SERVICE_ENABLED, value).apply()

    val isMasterPinSet: Boolean
        get() {
            migrateLegacyMasterPinIfNeeded()
            return masterPinHash.isNotBlank()
        }

    var testMode: Boolean
        get() = prefs.getBoolean(KEY_TEST_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_TEST_MODE, value).apply()

    var locationTrackingEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOCATION_TRACKING_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_LOCATION_TRACKING_ENABLED, value).apply()

    var ownerPhoneNumber: String
        get() = prefs.getString(KEY_OWNER_PHONE, "").orEmpty()
        set(value) {
            val normalized = PhoneUtils.normalizeToE164OrNull(value.trim()).orEmpty()
            prefs.edit().putString(KEY_OWNER_PHONE, normalized).apply()
        }

    var lastSimFingerprint: String
        get() = prefs.getString(KEY_LAST_SIM_FINGERPRINT, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_LAST_SIM_FINGERPRINT, value).apply()

    var lastSimChangeAlertAt: Long
        get() = prefs.getLong(KEY_LAST_SIM_CHANGE_ALERT_AT, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SIM_CHANGE_ALERT_AT, value).apply()

    fun setMasterPin(pin: String) {
        val trimmed = pin.trim()
        val editor = prefs.edit()
            .remove(KEY_MASTER_PIN)
            .remove(KEY_PIN_FAILED_ATTEMPTS)
            .remove(KEY_PIN_LOCKOUT_UNTIL)

        if (trimmed.isBlank()) {
            editor.remove(KEY_MASTER_PIN_HASH)
        } else {
            editor.putString(KEY_MASTER_PIN_HASH, PinHasher.hash(trimmed))
        }
        editor.apply()
    }

    fun verifyMasterPinWithRateLimit(
        pin: String,
        nowMillis: Long = System.currentTimeMillis()
    ): PinCheckResult {
        migrateLegacyMasterPinIfNeeded()

        val hash = masterPinHash
        if (hash.isBlank()) {
            return PinCheckResult(false, "\u274C Master PIN is not set")
        }

        val remainingLockoutMs = remainingPinLockoutMillis(nowMillis)
        if (remainingLockoutMs > 0) {
            return PinCheckResult(
                accepted = false,
                message = "\u274C PIN locked. Try again in ${formatDuration(remainingLockoutMs)}",
                locked = true,
                remainingMillis = remainingLockoutMs
            )
        }

        if (PinHasher.verify(pin, hash)) {
            resetPinFailures()
            return PinCheckResult(true)
        }

        val attempts = prefs.getInt(KEY_PIN_FAILED_ATTEMPTS, 0) + 1
        return if (attempts >= MAX_PIN_FAILURES) {
            val lockoutUntil = nowMillis + PIN_LOCKOUT_MS
            prefs.edit()
                .putInt(KEY_PIN_FAILED_ATTEMPTS, 0)
                .putLong(KEY_PIN_LOCKOUT_UNTIL, lockoutUntil)
                .apply()
            PinCheckResult(
                accepted = false,
                message = "\u274C Invalid PIN. PIN commands locked for ${formatDuration(PIN_LOCKOUT_MS)}",
                locked = true,
                lockoutStarted = true,
                remainingMillis = PIN_LOCKOUT_MS
            )
        } else {
            prefs.edit().putInt(KEY_PIN_FAILED_ATTEMPTS, attempts).apply()
            PinCheckResult(
                accepted = false,
                message = "\u274C Invalid PIN (${MAX_PIN_FAILURES - attempts} attempts left)"
            )
        }
    }

    fun remainingPinLockoutMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        return (prefs.getLong(KEY_PIN_LOCKOUT_UNTIL, 0L) - nowMillis).coerceAtLeast(0L)
    }

    private fun resetPinFailures() {
        prefs.edit()
            .remove(KEY_PIN_FAILED_ATTEMPTS)
            .remove(KEY_PIN_LOCKOUT_UNTIL)
            .apply()
    }

    private fun migrateLegacyMasterPinIfNeeded() {
        val legacyPin = prefs.getString(KEY_MASTER_PIN, "")?.trim().orEmpty()
        if (legacyPin.isBlank() || masterPinHash.isNotBlank()) return

        prefs.edit()
            .putString(KEY_MASTER_PIN_HASH, PinHasher.hash(legacyPin))
            .remove(KEY_MASTER_PIN)
            .apply()
    }

    private val masterPinHash: String
        get() = prefs.getString(KEY_MASTER_PIN_HASH, "") ?: ""

    private fun formatDuration(durationMillis: Long): String {
        val seconds = ceil(durationMillis / 1000.0).toLong().coerceAtLeast(1L)
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        return if (minutes > 0) {
            "${minutes}m ${remainingSeconds}s"
        } else {
            "${seconds}s"
        }
    }

    companion object {
        const val KEY_SERVICE_ENABLED = "service_enabled"
        const val KEY_MASTER_PIN = "master_pin"
        const val KEY_TEST_MODE = "test_mode"
        const val KEY_LOCATION_TRACKING_ENABLED = "location_tracking_enabled"
        const val KEY_OWNER_PHONE = "owner_phone"

        private const val KEY_MASTER_PIN_HASH = "master_pin_hash"
        private const val KEY_LAST_SIM_FINGERPRINT = "last_sim_fingerprint"
        private const val KEY_LAST_SIM_CHANGE_ALERT_AT = "last_sim_change_alert_at"
        private const val KEY_PIN_FAILED_ATTEMPTS = "pin_failed_attempts"
        private const val KEY_PIN_LOCKOUT_UNTIL = "pin_lockout_until"
        private const val MAX_PIN_FAILURES = 5
        private const val PIN_LOCKOUT_MS = 5 * 60 * 1000L
    }
}

data class PinCheckResult(
    val accepted: Boolean,
    val message: String? = null,
    val locked: Boolean = false,
    val lockoutStarted: Boolean = false,
    val remainingMillis: Long = 0L
)

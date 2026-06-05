package com.seklysmorka.remote.util

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager

class PrefsManager(context: Context) {
    private val prefs: SharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(context)

    var serviceEnabled: Boolean
        get() = prefs.getBoolean(KEY_SERVICE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_SERVICE_ENABLED, value).apply()

    var masterPin: String
        get() = prefs.getString(KEY_MASTER_PIN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_MASTER_PIN, value).apply()

    var testMode: Boolean
        get() = prefs.getBoolean(KEY_TEST_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_TEST_MODE, value).apply()

    companion object {
        const val KEY_SERVICE_ENABLED = "service_enabled"
        const val KEY_MASTER_PIN = "master_pin"
        const val KEY_TEST_MODE = "test_mode"
    }
}

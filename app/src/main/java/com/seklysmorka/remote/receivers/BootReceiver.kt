package com.seklysmorka.remote.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.seklysmorka.remote.SeklysMorkaApp
import com.seklysmorka.remote.monitor.SimChangeMonitor
import com.seklysmorka.remote.monitor.WatchdogScheduler
import com.seklysmorka.remote.service.LocationTrackingService
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action.orEmpty()
        val app = context.applicationContext as SeklysMorkaApp
        if (app.prefs.locationTrackingEnabled) {
            LocationTrackingService.setTrackingEnabled(context, true)
        }
        if (!app.prefs.serviceEnabled) {
            WatchdogScheduler.cancel(context)
            return
        }

        WatchdogScheduler.schedule(context)

        if (action in MONITORED_ACTIONS) {
            val pendingResult = goAsync()
            app.appScope.launch {
                try {
                    val result = SimChangeMonitor(context.applicationContext).checkAndNotify(actionLabel(action))
                    Log.d(TAG, "SIM check after $action: ${result.details}")
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private fun actionLabel(action: String): String {
        return when (action) {
            Intent.ACTION_BOOT_COMPLETED -> "boot"
            ACTION_QUICKBOOT_POWERON -> "quick boot"
            ACTION_SIM_STATE_CHANGED -> "SIM state"
            ACTION_SIM_CARD_STATE_CHANGED -> "SIM card state"
            ACTION_SIM_APPLICATION_STATE_CHANGED -> "SIM application state"
            else -> action
        }
    }

    companion object {
        private const val TAG = "SeklysBootReceiver"
        private const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
        private const val ACTION_SIM_STATE_CHANGED = "android.intent.action.SIM_STATE_CHANGED"
        private const val ACTION_SIM_CARD_STATE_CHANGED = "android.telephony.action.SIM_CARD_STATE_CHANGED"
        private const val ACTION_SIM_APPLICATION_STATE_CHANGED = "android.telephony.action.SIM_APPLICATION_STATE_CHANGED"
        private val MONITORED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            ACTION_QUICKBOOT_POWERON,
            ACTION_SIM_STATE_CHANGED,
            ACTION_SIM_CARD_STATE_CHANGED,
            ACTION_SIM_APPLICATION_STATE_CHANGED
        )
    }
}

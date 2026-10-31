package com.seklysmorka.remote.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.seklysmorka.remote.SeklysMorkaApp
import kotlinx.coroutines.launch

class WatchdogReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as SeklysMorkaApp
        if (!app.prefs.serviceEnabled) {
            WatchdogScheduler.cancel(context)
            return
        }

        WatchdogScheduler.schedule(context)
        val pendingResult = goAsync()
        app.appScope.launch {
            try {
                val result = SimChangeMonitor(context.applicationContext).checkAndNotify("watchdog")
                Log.d(TAG, "Watchdog SIM check: ${result.details}")
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "SeklysWatchdog"
    }
}

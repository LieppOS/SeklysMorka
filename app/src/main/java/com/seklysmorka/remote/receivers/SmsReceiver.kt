package com.seklysmorka.remote.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.seklysmorka.remote.SeklysMorkaApp
import com.seklysmorka.remote.commands.CommandMatcher
import com.seklysmorka.remote.service.CommandService
import com.seklysmorka.remote.util.PhoneUtils
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "SeklysSmsReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            Log.d(TAG, "Ignored intent action: ${intent.action}")
            return
        }

        Log.d(TAG, "SMS_RECEIVED broadcast received")

        val app = context.applicationContext as SeklysMorkaApp
        if (!app.prefs.serviceEnabled) {
            Log.d(TAG, "Service is DISABLED, ignoring SMS")
            return
        }

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val senderNumber = messages.firstOrNull()?.originatingAddress ?: return
        val body = messages.joinToString("") { it.messageBody ?: "" }.trim()
        if (body.isEmpty()) return

        val normalizedSender = PhoneUtils.normalizeToE164(senderNumber)
        Log.d(TAG, "SMS received from ${PhoneUtils.redact(normalizedSender)} (${body.length} chars)")

        val pendingResult = goAsync()

        app.appScope.launch {
            try {
                val db = app.database
                val contacts = db.contactDao().getAll()
                Log.d(TAG, "Loaded ${contacts.size} authorized contact(s)")
                val contact = contacts.find { PhoneUtils.phonesMatch(it.phoneNumber, normalizedSender) }
                if (contact == null) {
                    Log.d(TAG, "Sender ${PhoneUtils.redact(normalizedSender)} is not authorized, ignoring")
                    return@launch
                }
                if (!contact.enabled) {
                    Log.d(TAG, "Authorized contact id=${contact.id} is disabled, ignoring")
                    return@launch
                }
                Log.d(TAG, "Sender matched authorized contact id=${contact.id}")

                val configs = db.commandConfigDao().getEnabled()
                Log.d(TAG, "Enabled commands: ${configs.map { it.commandType }}")

                val matched = CommandMatcher.findMatch(configs, body)
                if (matched == null) {
                    Log.d(TAG, "No trigger matched for SMS body (${body.length} chars)")
                    return@launch
                }
                Log.d(TAG, "Matched command: ${matched.config.commandType}, starting CommandService")

                val serviceIntent = Intent(context, CommandService::class.java).apply {
                    putExtra(CommandService.EXTRA_COMMAND_TYPE, matched.config.commandType.name)
                    putExtra(CommandService.EXTRA_SENDER, normalizedSender)
                    putExtra(CommandService.EXTRA_ARGUMENTS, matched.arguments)
                    putExtra(CommandService.EXTRA_PIN, matched.pin)
                    putExtra(CommandService.EXTRA_CAN_WIPE, contact.canWipe)
                }
                context.startForegroundService(serviceIntent)
            } finally {
                pendingResult.finish()
            }
        }
    }

}

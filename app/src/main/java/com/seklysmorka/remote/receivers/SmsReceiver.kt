package com.seklysmorka.remote.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.seklysmorka.remote.SeklysMorkaApp
import com.seklysmorka.remote.data.entities.CommandType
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
        Log.d(TAG, "SMS from: $normalizedSender, body: \"$body\"")

        val pendingResult = goAsync()

        app.appScope.launch {
            try {
                val db = app.database
                val contacts = db.contactDao().getAll()
                Log.d(TAG, "Authorized contacts: ${contacts.map { "${it.name}=${it.phoneNumber}" }}")
                val contact = contacts.find { PhoneUtils.phonesMatch(it.phoneNumber, normalizedSender) }
                if (contact == null) {
                    Log.d(TAG, "Sender $normalizedSender NOT in authorized contacts, ignoring")
                    return@launch
                }
                if (!contact.enabled) {
                    Log.d(TAG, "Contact ${contact.name} is DISABLED, ignoring")
                    return@launch
                }
                Log.d(TAG, "Sender matched contact: ${contact.name}")

                val configs = db.commandConfigDao().getEnabled()
                val bodyLower = body.lowercase()
                Log.d(TAG, "Enabled commands: ${configs.map { "${it.commandType}=\"${it.triggerPhrase}\"" }}")

                val matched = configs.find { config ->
                    val trigger = config.triggerPhrase.lowercase()
                    if (config.commandType.requiresPin()) {
                        bodyLower == trigger || bodyLower.startsWith("$trigger ")
                    } else {
                        bodyLower == trigger
                    }
                }
                if (matched == null) {
                    Log.d(TAG, "No trigger matched for body: \"$bodyLower\"")
                    return@launch
                }
                Log.d(TAG, "Matched command: ${matched.commandType}, starting CommandService")

                val serviceIntent = Intent(context, CommandService::class.java).apply {
                    putExtra(CommandService.EXTRA_COMMAND_TYPE, matched.commandType.name)
                    putExtra(CommandService.EXTRA_SENDER, normalizedSender)
                    putExtra(CommandService.EXTRA_MESSAGE_BODY, body)
                    putExtra(CommandService.EXTRA_CAN_WIPE, contact.canWipe)
                }
                context.startForegroundService(serviceIntent)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun CommandType.requiresPin(): Boolean {
        return this == CommandType.REBOOT || this == CommandType.WIPE
    }
}

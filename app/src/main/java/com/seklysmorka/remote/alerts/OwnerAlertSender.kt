package com.seklysmorka.remote.alerts

import android.content.Context
import com.seklysmorka.remote.SeklysMorkaApp
import com.seklysmorka.remote.commands.CommandExecutor
import com.seklysmorka.remote.util.PhoneUtils

class OwnerAlertSender(private val context: Context) {
    private val app get() = context.applicationContext as SeklysMorkaApp

    suspend fun send(message: String): OwnerAlertResult {
        val recipient = resolveRecipient()
            ?: return OwnerAlertResult(false, "No owner alert number or enabled authorized contact configured")

        return try {
            val details = CommandExecutor(context.applicationContext).sendSmsReply(recipient, message)
            OwnerAlertResult(true, details)
        } catch (e: Exception) {
            OwnerAlertResult(false, e.message ?: e.javaClass.simpleName)
        }
    }

    suspend fun resolveRecipient(): String? {
        app.prefs.ownerPhoneNumber.takeIf { it.isNotBlank() }?.let { return it }
        return app.database.contactDao().getAll()
            .firstOrNull { it.enabled }
            ?.phoneNumber
            ?.let { PhoneUtils.normalizeToE164OrNull(it) ?: it }
    }
}

data class OwnerAlertResult(
    val sent: Boolean,
    val details: String
)

package com.seklysmorka.remote.util

object PhoneUtils {
    fun normalizeToE164(phone: String): String {
        val digits = phone.replace(Regex("[^+\\d]"), "")
        return if (digits.startsWith("+")) digits else "+$digits"
    }

    fun phonesMatch(a: String, b: String): Boolean {
        val normA = normalizeToE164(a)
        val normB = normalizeToE164(b)
        return normA == normB
    }
}

package com.seklysmorka.remote.util

object PhoneUtils {
    private val e164Regex = Regex("^\\+[1-9]\\d{7,14}$")

    fun normalizeToE164(phone: String): String {
        val trimmed = phone.trim()
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return ""

        return when {
            trimmed.startsWith("+") -> "+$digits"
            digits.startsWith("00") -> "+${digits.drop(2)}"
            else -> "+$digits"
        }
    }

    fun normalizeToE164OrNull(phone: String): String? {
        val normalized = normalizeToE164(phone)
        return normalized.takeIf { e164Regex.matches(it) }
    }

    fun isValidE164(phone: String): Boolean {
        return normalizeToE164OrNull(phone) != null
    }

    fun phonesMatch(a: String, b: String): Boolean {
        val normA = normalizeToE164(a)
        val normB = normalizeToE164(b)
        return normA.isNotBlank() && normA == normB
    }

    fun redact(phone: String): String {
        val digits = normalizeToE164(phone).filter { it.isDigit() }
        return if (digits.length <= 4) {
            "****"
        } else {
            "••••${digits.takeLast(4)}"
        }
    }
}

package com.seklysmorka.remote.commands

import com.seklysmorka.remote.util.PhoneUtils

data class AddContactRequest(
    val phoneNumber: String,
    val name: String
)

object AddContactCommandParser {
    const val USAGE = "Usage: add contact <phone> <name> <PIN>"

    private val whitespace = Regex("\\s+")

    fun parse(arguments: String): AddContactRequest? {
        val tokens = arguments.trim().split(whitespace).filter { it.isNotBlank() }
        if (tokens.size < 2) return null

        val phone = PhoneUtils.normalizeToE164OrNull(tokens.first()) ?: return null
        val name = tokens.drop(1).joinToString(" ").trim()
        if (name.isBlank()) return null

        return AddContactRequest(phoneNumber = phone, name = name)
    }
}

package com.seklysmorka.remote.commands

data class CommandResult(
    val success: Boolean,
    val reply: String,
    val details: String? = null
) {
    fun withReplyPrefix(prefix: String): CommandResult = copy(reply = prefix + reply)

    fun logMessage(): String = details?.let { "$reply ($it)" } ?: reply

    companion object {
        fun success(reply: String, details: String? = null) = CommandResult(true, reply, details)
        fun failure(reply: String, details: String? = null) = CommandResult(false, reply, details)
    }
}

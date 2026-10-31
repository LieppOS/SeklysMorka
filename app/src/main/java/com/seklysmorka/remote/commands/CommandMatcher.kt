package com.seklysmorka.remote.commands

import com.seklysmorka.remote.data.entities.CommandConfig

data class MatchedCommand(
    val config: CommandConfig,
    val arguments: String = "",
    val pin: String? = null
)

object CommandMatcher {
    private val whitespace = Regex("\\s+")

    fun findMatch(configs: List<CommandConfig>, body: String): MatchedCommand? {
        val trimmedBody = body.trim()
        if (trimmedBody.isEmpty()) return null

        val bodyLower = trimmedBody.lowercase()
        return configs.firstNotNullOfOrNull { config ->
            val trigger = config.triggerPhrase.trim()
            if (trigger.isEmpty()) return@firstNotNullOfOrNull null

            val triggerLower = trigger.lowercase()
            val requiresPin = config.commandType.requiresPin
            when {
                bodyLower == triggerLower -> MatchedCommand(config)
                requiresPin && bodyLower.startsWith("$triggerLower ") -> {
                    val tail = trimmedBody.substring(trigger.length).trim()
                    val tokens = tail.split(whitespace).filter { it.isNotBlank() }
                    val pin = tokens.lastOrNull()
                    val arguments = tokens.dropLast(1).joinToString(" ")
                    MatchedCommand(config, arguments, pin)
                }
                else -> null
            }
        }
    }
}

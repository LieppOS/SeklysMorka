package com.seklysmorka.remote.commands

import com.seklysmorka.remote.data.entities.CommandConfig
import com.seklysmorka.remote.data.entities.CommandType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandMatcherTest {
    private val configs = listOf(
        CommandConfig(commandType = CommandType.STATUS, triggerPhrase = "phone status"),
        CommandConfig(commandType = CommandType.REBOOT, triggerPhrase = "reboot phone"),
        CommandConfig(commandType = CommandType.SUPER_FLASHLIGHT, triggerPhrase = "kur yra telefonas"),
        CommandConfig(commandType = CommandType.CAMPLIGHT_HOLD, triggerPhrase = "kur yra telefonas2"),
        CommandConfig(commandType = CommandType.ADD_CONTACT, triggerPhrase = "add contact"),
        CommandConfig(commandType = CommandType.REMOVE_CONTACT, triggerPhrase = "remove contact"),
        CommandConfig(commandType = CommandType.LIST_CONTACTS, triggerPhrase = "list contacts"),
        CommandConfig(commandType = CommandType.ALLOW_WIPE, triggerPhrase = "allow wipe"),
        CommandConfig(commandType = CommandType.DENY_WIPE, triggerPhrase = "deny wipe"),
        CommandConfig(commandType = CommandType.WIPE, triggerPhrase = "wipe everything DELETE")
    )

    @Test
    fun findMatch_matchesExactNonPinCommandIgnoringCase() {
        val match = CommandMatcher.findMatch(configs, "PHONE STATUS")

        assertEquals(CommandType.STATUS, match?.config?.commandType)
        assertNull(match?.pin)
    }

    @Test
    fun findMatch_rejectsExtraTextForNonPinCommand() {
        val match = CommandMatcher.findMatch(configs, "phone status 1234")

        assertNull(match)
    }

    @Test
    fun findMatch_matchesPinCommandWithoutPinSoExecutorCanReply() {
        val match = CommandMatcher.findMatch(configs, "reboot phone")

        assertEquals(CommandType.REBOOT, match?.config?.commandType)
        assertNull(match?.pin)
    }

    @Test
    fun findMatch_matchesSuperFlashlightCommand() {
        val match = CommandMatcher.findMatch(configs, "kur yra telefonas")

        assertEquals(CommandType.SUPER_FLASHLIGHT, match?.config?.commandType)
        assertNull(match?.pin)
    }

    @Test
    fun findMatch_matchesCamplightHoldCommand() {
        val match = CommandMatcher.findMatch(configs, "kur yra telefonas2")

        assertEquals(CommandType.CAMPLIGHT_HOLD, match?.config?.commandType)
        assertNull(match?.pin)
    }

    @Test
    fun findMatch_extractsPinFromPinCommand() {
        val match = CommandMatcher.findMatch(configs, "wipe everything delete 987654")

        assertEquals(CommandType.WIPE, match?.config?.commandType)
        assertEquals("987654", match?.pin)
    }

    @Test
    fun findMatch_extractsArgumentsAndPinFromAddContactCommand() {
        val match = CommandMatcher.findMatch(configs, "add contact +37061234567 Mom 123456")

        assertEquals(CommandType.ADD_CONTACT, match?.config?.commandType)
        assertEquals("+37061234567 Mom", match?.arguments)
        assertEquals("123456", match?.pin)
    }

    @Test
    fun findMatch_extractsArgumentsAndPinFromRemoveContactCommand() {
        val match = CommandMatcher.findMatch(configs, "remove contact +37061234567 123456")

        assertEquals(CommandType.REMOVE_CONTACT, match?.config?.commandType)
        assertEquals("+37061234567", match?.arguments)
        assertEquals("123456", match?.pin)
    }

    @Test
    fun findMatch_extractsPinFromListContactsCommand() {
        val match = CommandMatcher.findMatch(configs, "list contacts 123456")

        assertEquals(CommandType.LIST_CONTACTS, match?.config?.commandType)
        assertEquals("", match?.arguments)
        assertEquals("123456", match?.pin)
    }

    @Test
    fun findMatch_extractsArgumentsAndPinFromAllowWipeCommand() {
        val match = CommandMatcher.findMatch(configs, "allow wipe +37061234567 123456")

        assertEquals(CommandType.ALLOW_WIPE, match?.config?.commandType)
        assertEquals("+37061234567", match?.arguments)
        assertEquals("123456", match?.pin)
    }
}

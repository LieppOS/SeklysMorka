package com.seklysmorka.remote.commands

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AddContactCommandParserTest {
    @Test
    fun parse_acceptsPhoneAndName() {
        val request = AddContactCommandParser.parse("+37061234567 Dad")

        assertEquals("+37061234567", request?.phoneNumber)
        assertEquals("Dad", request?.name)
    }

    @Test
    fun parse_acceptsMultiWordName() {
        val request = AddContactCommandParser.parse("0037061234567 Dad Work")

        assertEquals("+37061234567", request?.phoneNumber)
        assertEquals("Dad Work", request?.name)
    }

    @Test
    fun parse_rejectsMissingName() {
        assertNull(AddContactCommandParser.parse("+37061234567"))
    }

    @Test
    fun parse_rejectsInvalidPhone() {
        assertNull(AddContactCommandParser.parse("123 Dad"))
    }
}

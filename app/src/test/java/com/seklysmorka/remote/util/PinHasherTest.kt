package com.seklysmorka.remote.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {
    @Test
    fun verify_acceptsCorrectPin() {
        val hash = PinHasher.hash("123456")

        assertTrue(PinHasher.verify("123456", hash))
    }

    @Test
    fun verify_rejectsWrongPin() {
        val hash = PinHasher.hash("123456")

        assertFalse(PinHasher.verify("000000", hash))
    }

    @Test
    fun hash_usesRandomSaltByDefault() {
        val first = PinHasher.hash("123456")
        val second = PinHasher.hash("123456")

        assertNotEquals(first, second)
    }

    @Test
    fun verify_rejectsMalformedHash() {
        assertFalse(PinHasher.verify("123456", "plaintext"))
    }
}

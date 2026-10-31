package com.seklysmorka.remote.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneUtilsTest {
    @Test
    fun normalizeToE164_preservesInternationalNumber() {
        assertEquals("+37061234567", PhoneUtils.normalizeToE164("+370 612 34567"))
    }

    @Test
    fun normalizeToE164_convertsInternationalDialPrefix() {
        assertEquals("+37061234567", PhoneUtils.normalizeToE164("00370 612 34567"))
    }

    @Test
    fun normalizeToE164OrNull_rejectsInvalidNumbers() {
        assertNull(PhoneUtils.normalizeToE164OrNull("123"))
        assertFalse(PhoneUtils.isValidE164("not a phone"))
    }

    @Test
    fun phonesMatch_comparesNormalizedNumbers() {
        assertTrue(PhoneUtils.phonesMatch("+370 612 34567", "0037061234567"))
    }

    @Test
    fun redact_keepsOnlyLastFourDigits() {
        assertEquals("••••4567", PhoneUtils.redact("+37061234567"))
    }
}

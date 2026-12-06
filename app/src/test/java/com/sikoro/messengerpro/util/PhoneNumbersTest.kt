package com.sikoro.messengerpro.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumbersTest {

    @Test
    fun `national number is prefixed with the dial code`() {
        assertEquals("+254712345678", PhoneNumbers.normalize("0712345678", "254"))
    }

    @Test
    fun `national number without a leading zero is accepted`() {
        assertEquals("+254712345678", PhoneNumbers.normalize("712345678", "254"))
    }

    @Test
    fun `full international input overrides the selected dial code`() {
        assertEquals("+254712345678", PhoneNumbers.normalize("+254 712 345 678", "44"))
    }

    @Test
    fun `spaces and dashes are ignored`() {
        assertEquals("+254712345678", PhoneNumbers.normalize("0712 345-678", "254"))
    }

    @Test
    fun `too short input is rejected`() {
        assertNull(PhoneNumbers.normalize("12345", "254"))
    }

    @Test
    fun `blank input is rejected`() {
        assertNull(PhoneNumbers.normalize("", "254"))
    }

    @Test
    fun `empty dial code is rejected`() {
        assertNull(PhoneNumbers.normalize("0712345678", ""))
    }

    @Test
    fun `e164 validation matches international numbers only`() {
        assertTrue(PhoneNumbers.isValidE164("+254712345678"))
        assertFalse(PhoneNumbers.isValidE164("0712345678"))
        assertFalse(PhoneNumbers.isValidE164("+0123456789"))
        assertFalse(PhoneNumbers.isValidE164("+2547123456789012345"))
    }

    @Test
    fun `pretty formatting keeps short numbers intact`() {
        assertEquals("+254", PhoneNumbers.pretty("+254"))
    }

    @Test
    fun `pretty formatting groups longer numbers`() {
        assertEquals("+254 712 345 678", PhoneNumbers.pretty("+254712345678"))
    }
}

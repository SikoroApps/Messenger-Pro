package com.sikoro.messengerpro.data

import org.junit.Assert.assertEquals
import org.junit.Test

class UserFacingErrorTest {

    @Test
    fun `timeouts explain the retry path`() {
        assertEquals(
            "The request timed out. Check your connection and try again.",
            RuntimeException("Request timeout while contacting auth").toUserMessage(),
        )
    }

    @Test
    fun `network failures do not leak stack details`() {
        assertEquals(
            "No connection to the server. Check your network and retry.",
            RuntimeException("Unable to resolve host: supabase.co").toUserMessage(),
        )
    }

    @Test
    fun `invalid phone errors mention the number`() {
        assertEquals(
            "That phone number was rejected. Check the country code and number.",
            RuntimeException("Invalid phone number supplied").toUserMessage(),
        )
    }

    @Test
    fun `expired token errors are actionable`() {
        assertEquals(
            "That code is invalid or expired. Request a new one.",
            RuntimeException("Token has expired or is invalid").toUserMessage(),
        )
    }

    @Test
    fun `rate limits are surfaced honestly`() {
        assertEquals(
            "Too many attempts. Wait a moment before trying again.",
            RuntimeException("Rate limit exceeded - too many requests").toUserMessage(),
        )
    }

    @Test
    fun `duplicate rows use a plain explanation`() {
        assertEquals(
            "That record already exists.",
            RuntimeException("duplicate key value violates unique constraint").toUserMessage(),
        )
    }

    @Test
    fun `blank errors fall back to the generic message`() {
        assertEquals(GENERIC_ERROR, RuntimeException("").toUserMessage())
    }
}

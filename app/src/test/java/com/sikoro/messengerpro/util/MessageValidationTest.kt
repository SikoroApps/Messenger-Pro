package com.sikoro.messengerpro.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MessageValidationTest {
    @Test fun `empty body rejected`() { assertNotNull(MessageValidation.validateTextBody("")) }
    @Test fun `blank whitespace body rejected`() { assertNotNull(MessageValidation.validateTextBody("   \n\t  ")) }
    @Test fun `simple text accepted`() { assertNull(MessageValidation.validateTextBody("hello")) }
    @Test fun `leading and trailing whitespace is trimmed`() { assertEquals("hi", MessageValidation.normalizeTextBody("  hi  ")) }
    @Test fun `max length boundary accepted`() { assertNull(MessageValidation.validateTextBody("x".repeat(MessageValidation.MAX_BODY_CHARS))) }
    @Test fun `one over max length rejected`() { assertNotNull(MessageValidation.validateTextBody("x".repeat(MessageValidation.MAX_BODY_CHARS + 1))) }
    @Test fun `unicode non-BMP counts as one character`() {
        // 10000 emoji = 10000 Unicode code points but 20000 UTF-16 units; allowed.
        assertNull(MessageValidation.validateTextBody("😀".repeat(MessageValidation.MAX_BODY_CHARS)))
        assertNotNull(MessageValidation.validateTextBody("😀".repeat(MessageValidation.MAX_BODY_CHARS + 1)))
    }
    @Test fun `unicode letters accepted`() { assertNull(MessageValidation.validateTextBody("مرحبا мир こんにちは")) }
    @Test fun `NUL and control characters rejected`() { assertNotNull(MessageValidation.validateTextBody("a\u0000b")); assertNotNull(MessageValidation.validateTextBody("a\u0007b")) }
    @Test fun `newline tab carriage return allowed inside body`() { assertNull(MessageValidation.validateTextBody("line1\nline2\tX\rY")) }
    @Test fun `newline-only body rejected`() { assertNotNull(MessageValidation.validateTextBody("\n\r\n")) }
    @Test fun `client id blank rejected`() { assertNotNull(MessageValidation.validateClientId("")); assertNotNull(MessageValidation.validateClientId("   ")) }
    @Test fun `client id valid UUID accepted`() { assertNull(MessageValidation.validateClientId("00000000-0000-0000-0000-000000000000")) }
    @Test fun `client id too long rejected`() { assertNotNull(MessageValidation.validateClientId("x".repeat(MessageValidation.MAX_CLIENT_ID_CHARS + 1))) }
}

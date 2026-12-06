package com.sikoro.messengerpro.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupValidationTest {
    @Test fun `null title is invalid`() { assertFalse(GroupValidation.isValidTitle(null)) }
    @Test fun `blank title is invalid`() { assertFalse(GroupValidation.isValidTitle("   ")) }
    @Test fun `single character title is invalid`() { assertFalse(GroupValidation.isValidTitle("a")) }
    @Test fun `single character after trimming is invalid`() { assertFalse(GroupValidation.isValidTitle(" a ")) }
    @Test fun `two character title is valid`() { assertTrue(GroupValidation.isValidTitle("ab")) }
    @Test fun `120 character title is valid`() { assertTrue(GroupValidation.isValidTitle("x".repeat(120))) }
    @Test fun `121 character title is invalid`() { assertFalse(GroupValidation.isValidTitle("x".repeat(121))) }
    @Test fun `title is trimmed before length check`() { assertTrue(GroupValidation.isValidTitle("  ab  ")) }
    @Test fun `requireValidTitle returns trimmed title`() { assertEquals("Team", GroupValidation.requireValidTitle("  Team  ")) }
    @Test(expected = IllegalArgumentException::class) fun `requireValidTitle rejects invalid`() { GroupValidation.requireValidTitle("x") }
}

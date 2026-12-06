package com.sikoro.messengerpro.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.serialization.json.Json

class OnboardingStateValidationTest {
    @Test fun `valid input accepted`() {
        assertNull(OnboardingStateValidation.validate(OnboardingStateInput(userId="u", welcomeSeen=true, entryPoint="phone", navigationRoute="home")))
    }
    @Test fun `missing user rejected`() { assertNotNull(OnboardingStateValidation.validate(OnboardingStateInput(userId=" "))) }
    @Test fun `invalid lifecycle rejected`() { assertNotNull(OnboardingStateValidation.validate(OnboardingStateInput(userId="u", lifecycle="x"))) }
    @Test fun `entry point boundary`() {
        assertNull(OnboardingStateValidation.validate(OnboardingStateInput(userId="u", entryPoint="x".repeat(OnboardingStateValidation.MAX_ENTRY_POINT))))
        assertNotNull(OnboardingStateValidation.validate(OnboardingStateInput(userId="u", entryPoint="x".repeat(OnboardingStateValidation.MAX_ENTRY_POINT+1))))
    }
    @Test fun `route boundary`() {
        assertNull(OnboardingStateValidation.validate(OnboardingStateInput(userId="u", navigationRoute="x".repeat(OnboardingStateValidation.MAX_ROUTE))))
        assertNotNull(OnboardingStateValidation.validate(OnboardingStateInput(userId="u", navigationRoute="x".repeat(OnboardingStateValidation.MAX_ROUTE+1))))
    }
    @Test fun `controls rejected`() { assertNotNull(OnboardingStateValidation.validate(OnboardingStateInput(userId="u", entryPoint="a\u0000b"))) }
    @Test fun `normalize trims and drops blank optionals`() {
        val n=OnboardingStateValidation.normalize(OnboardingStateInput(userId=" u ", entryPoint="  ", navigationRoute=" home "))
        assertEquals("u", n.userId); assertNull(n.entryPoint); assertEquals("home", n.navigationRoute)
    }
    @Test fun `in memory store save load clear compatible`() {
        val store=InMemoryOnboardingStateStore(); val state=OnboardingState(userId="u", welcomeSeen=true, entryPoint="phone", navigationRoute="home", createdAt="2026-01-01T00:00:00Z", updatedAt="2026-01-01T00:00:00Z")
        store.save(state); assertEquals(state, store.load("u")); store.clear("u"); assertNull(store.load("u"))
    }
    @Test fun `cache json tolerates unknown future fields and missing defaults`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val decoded = json.decodeFromString<OnboardingState>(
            """{"user_id":"u","welcome_seen":true,"future_field":"ignored"}""",
        )
        assertEquals("u", decoded.userId)
        assertTrue(decoded.welcomeSeen)
        assertEquals("active", decoded.lifecycle)
        assertNull(decoded.entryPoint)
    }
}

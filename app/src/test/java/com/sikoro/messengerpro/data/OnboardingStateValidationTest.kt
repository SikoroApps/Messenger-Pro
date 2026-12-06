package com.sikoro.messengerpro.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    @Test fun `field specific errors name the offending field`() {
        assertEquals("user_id", OnboardingStateValidation.validateDetailed(OnboardingStateInput(userId=" "))?.field)
        assertEquals("entry_point", OnboardingStateValidation.validateDetailed(OnboardingStateInput(userId="u", entryPoint="x".repeat(121)))?.field)
        assertEquals("navigation_route", OnboardingStateValidation.validateDetailed(OnboardingStateInput(userId="u", navigationRoute="x".repeat(241)))?.field)
        assertEquals("lifecycle", OnboardingStateValidation.validateDetailed(OnboardingStateInput(userId="u", lifecycle="x"))?.field)
        assertEquals("welcome_seen_at", OnboardingStateValidation.validateDetailed(OnboardingStateInput(userId="u", welcomeSeenAt="not-a-date"))?.field)
    }
    @Test fun `unicode code points are counted, not utf-16 units`() {
        val emoji = "\uD83D\uDE00" // one code point, two UTF-16 units
        assertEquals(61, OnboardingStateValidation.codePointLength(emoji.repeat(61)))
        assertNull(OnboardingStateValidation.validateDetailed(OnboardingStateInput(userId="u", entryPoint=emoji.repeat(61))))
        assertNotNull(OnboardingStateValidation.validateDetailed(OnboardingStateInput(userId="u", entryPoint=emoji.repeat(121))))
    }
    @Test fun `valid iso timestamp accepted`() {
        assertNull(OnboardingStateValidation.validateDetailed(OnboardingStateInput(userId="u", welcomeSeenAt="2026-12-06T10:00:00Z")))
    }
    @Test fun `rate limiter blocks repeated invalid submissions and clears`() {
        val limiter = OnboardingRateLimiter(maxFailures = 2, windowMs = 60_000, clock = { 0L })
        assertFalse(limiter.isBlocked("u"))
        limiter.recordFailure("u")
        assertFalse(limiter.isBlocked("u"))
        limiter.recordFailure("u")
        assertTrue(limiter.isBlocked("u"))
        limiter.clear("u")
        assertFalse(limiter.isBlocked("u"))
    }
    @Test fun `rate limiter window expires`() {
        var now = 0L
        val limiter = OnboardingRateLimiter(maxFailures = 1, windowMs = 1_000, clock = { now })
        limiter.recordFailure("u")
        assertTrue(limiter.isBlocked("u"))
        now = 1_001L
        assertFalse(limiter.isBlocked("u"))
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

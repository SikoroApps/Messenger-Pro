package com.sikoro.messengerpro.data

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingFailureTest {
    @Test fun `http statuses map to actionable kinds`() {
        assertEquals(OnboardingFailureKind.VALIDATION, OnboardingFailures.fromStatus(400).kind)
        assertEquals(OnboardingFailureKind.VALIDATION, OnboardingFailures.fromStatus(422).kind)
        assertEquals(OnboardingFailureKind.AUTH, OnboardingFailures.fromStatus(401).kind)
        assertEquals(OnboardingFailureKind.AUTH, OnboardingFailures.fromStatus(403).kind)
        assertEquals(OnboardingFailureKind.NOT_FOUND, OnboardingFailures.fromStatus(404).kind)
        assertEquals(OnboardingFailureKind.CONFLICT, OnboardingFailures.fromStatus(409).kind)
        assertEquals(OnboardingFailureKind.RATE_LIMIT, OnboardingFailures.fromStatus(429).kind)
        assertEquals(OnboardingFailureKind.TIMEOUT, OnboardingFailures.fromStatus(504).kind)
        assertEquals(OnboardingFailureKind.SERVER, OnboardingFailures.fromStatus(500).kind)
        assertEquals(OnboardingFailureKind.UNKNOWN, OnboardingFailures.fromStatus(418).kind)
    }

    @Test fun `transient failures are retryable and validation is not`() {
        assertTrue(OnboardingFailures.timeout().retryable)
        assertTrue(OnboardingFailures.network().retryable)
        assertTrue(OnboardingFailures.server().retryable)
        assertTrue(OnboardingFailures.rateLimited().retryable)
        assertFalse(OnboardingFailures.validation().retryable)
        assertFalse(OnboardingFailures.auth().retryable)
        assertFalse(OnboardingFailures.malformed().retryable)
        assertFalse(OnboardingFailures.conflict().retryable)
    }

    @Test fun `throwable mapping covers validation and malformed payloads`() {
        assertEquals(OnboardingFailureKind.VALIDATION, OnboardingFailures.from(IllegalArgumentException("bad")).kind)
        assertEquals(OnboardingFailureKind.MALFORMED, OnboardingFailures.from(SerializationException("bad json")).kind)
    }

    @Test fun `existing onboarding failure is preserved`() {
        val original = OnboardingFailures.server()
        assertEquals(original, OnboardingFailures.from(OnboardingException(original)))
    }

    @Test fun `retry succeeds after a transient failure`() = runTest {
        var calls = 0
        val result = OnboardingRetry.withRetry {
            calls += 1
            if (calls < 2) throw OnboardingException(OnboardingFailures.network())
            "saved"
        }
        assertEquals(2, calls)
        assertEquals("saved", result)
    }

    @Test fun `retry stops at max attempts`() = runTest {
        var calls = 0
        runCatching {
            OnboardingRetry.withRetry<Unit> {
                calls += 1
                throw OnboardingException(OnboardingFailures.server())
            }
        }
        assertEquals(OnboardingFailures.MAX_ATTEMPTS, calls)
    }

    @Test fun `non retryable failure is not repeated`() = runTest {
        var calls = 0
        runCatching {
            OnboardingRetry.withRetry<Unit> {
                calls += 1
                throw OnboardingException(OnboardingFailures.validation())
            }
        }
        assertEquals(1, calls)
    }

    @Test fun `backoff is bounded`() {
        assertEquals(1_000L, OnboardingRetry.backoffMillis(2))
        assertEquals(4_000L, OnboardingRetry.backoffMillis(100))
    }
}

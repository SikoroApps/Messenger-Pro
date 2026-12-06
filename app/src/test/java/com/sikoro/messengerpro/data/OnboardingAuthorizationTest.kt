package com.sikoro.messengerpro.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingAuthorizationTest {
    @Test fun `owner can read and mutate own state`() {
        assertTrue(OnboardingAuthorization.canRead("user-1", "user-1"))
        assertTrue(OnboardingAuthorization.canMutate("user-1", "user-1"))
    }

    @Test fun `another user or anonymous actor cannot read or mutate`() {
        assertFalse(OnboardingAuthorization.canRead("user-2", "user-1"))
        assertFalse(OnboardingAuthorization.canMutate("user-2", "user-1"))
        assertFalse(OnboardingAuthorization.canRead(null, "user-1"))
        assertFalse(OnboardingAuthorization.canRead(" ", "user-1"))
    }

    @Test fun `lifecycle transitions are monotonic`() {
        assertTrue(OnboardingAuthorization.canTransition("active", "active"))
        assertTrue(OnboardingAuthorization.canTransition("active", "completed"))
        assertTrue(OnboardingAuthorization.canTransition("active", "deleted"))
        assertTrue(OnboardingAuthorization.canTransition("completed", "deleted"))
        assertFalse(OnboardingAuthorization.canTransition("completed", "active"))
        assertFalse(OnboardingAuthorization.canTransition("deleted", "active"))
        assertFalse(OnboardingAuthorization.canTransition("unknown", "active"))
    }
}

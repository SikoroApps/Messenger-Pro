package com.sikoro.messengerpro.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnboardingReconcilerTest {
    private fun state(
        userId: String = "user-1",
        lifecycle: String = OnboardingStateValidation.LIFECYCLE_ACTIVE,
        updatedAt: String?,
        route: String = "home",
    ) = OnboardingState(
        userId = userId,
        welcomeSeen = true,
        navigationRoute = route,
        lifecycle = lifecycle,
        updatedAt = updatedAt,
    )

    @Test fun `newer row wins`() {
        val older = state(updatedAt = "2026-12-06T10:00:00Z", route = "old")
        val newer = state(updatedAt = "2026-12-06T10:01:00Z", route = "new")
        assertEquals("new", OnboardingReconciler.reconcile(older, newer)?.navigationRoute)
    }

    @Test fun `older row cannot overwrite newer local state`() {
        val newer = state(updatedAt = "2026-12-06T10:01:00Z", route = "new")
        val older = state(updatedAt = "2026-12-06T10:00:00Z", route = "old")
        assertEquals("new", OnboardingReconciler.reconcile(newer, older)?.navigationRoute)
    }

    @Test fun `stale active row never regresses completed state`() {
        val completed = state(
            lifecycle = OnboardingStateValidation.LIFECYCLE_COMPLETED,
            updatedAt = "2026-12-06T10:00:00Z",
        )
        val staleActive = state(
            lifecycle = OnboardingStateValidation.LIFECYCLE_ACTIVE,
            updatedAt = "2026-12-06T10:05:00Z",
        )
        assertEquals(
            OnboardingStateValidation.LIFECYCLE_COMPLETED,
            OnboardingReconciler.reconcile(completed, staleActive)?.lifecycle,
        )
    }

    @Test fun `completed row wins when timestamps tie`() {
        val active = state(updatedAt = "2026-12-06T10:00:00Z")
        val completed = state(
            lifecycle = OnboardingStateValidation.LIFECYCLE_COMPLETED,
            updatedAt = "2026-12-06T10:00:00Z",
        )
        assertEquals(
            OnboardingStateValidation.LIFECYCLE_COMPLETED,
            OnboardingReconciler.reconcile(active, completed)?.lifecycle,
        )
    }

    @Test fun `rows from another owner are ignored`() {
        val mine = state(userId = "user-1", updatedAt = "2026-12-06T10:00:00Z")
        val other = state(userId = "user-2", updatedAt = "2026-12-06T11:00:00Z")
        assertEquals("user-1", OnboardingReconciler.reconcile(mine, other)?.userId)
    }

    @Test fun `null handling keeps the known row`() {
        val mine = state(updatedAt = "2026-12-06T10:00:00Z")
        assertEquals(mine, OnboardingReconciler.reconcile(mine, null))
        assertEquals(mine, OnboardingReconciler.reconcile(null, mine))
        assertNull(OnboardingReconciler.reconcile(null, null))
    }

    @Test fun `dedupe keeps one newest row per owner`() {
        val first = state(userId = "user-1", updatedAt = "2026-12-06T10:00:00Z", route = "first")
        val second = state(userId = "user-1", updatedAt = "2026-12-06T10:02:00Z", route = "second")
        val other = state(userId = "user-2", updatedAt = "2026-12-06T10:01:00Z")

        val deduped = OnboardingReconciler.dedupe(listOf(first, second, other))
        assertEquals(2, deduped.size)
        assertEquals("second", deduped.first { it.userId == "user-1" }.navigationRoute)
    }

    @Test fun `offset timestamps are parsed`() {
        val older = state(updatedAt = "2026-12-06T10:00:00+02:00", route = "old")
        val newer = state(updatedAt = "2026-12-06T08:30:00Z", route = "new")
        assertEquals("new", OnboardingReconciler.reconcile(older, newer)?.navigationRoute)
    }
}

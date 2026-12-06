package com.sikoro.messengerpro.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingSyncPolicyTest {
    @Test fun `offline completion is queued and never displayed as completed`() {
        val queued = OnboardingSyncPolicy.afterOfflineCompletion()
        assertTrue(queued is OnboardingSyncState.Queued)
        assertEquals(
            OnboardingStateValidation.LIFECYCLE_ACTIVE,
            OnboardingSyncPolicy.lifecycleFor(OnboardingStateValidation.LIFECYCLE_COMPLETED, queued),
        )
    }

    @Test fun `synced completion keeps the completed lifecycle`() {
        assertEquals(
            OnboardingStateValidation.LIFECYCLE_COMPLETED,
            OnboardingSyncPolicy.lifecycleFor(
                OnboardingStateValidation.LIFECYCLE_COMPLETED,
                OnboardingSyncState.Synced,
            ),
        )
    }

    @Test fun `transient network failure during completion is queued`() {
        val state = OnboardingSyncPolicy.afterFailure(OnboardingFailures.network(), queueOffline = true)
        assertTrue(state is OnboardingSyncState.Queued)
    }

    @Test fun `timeout during completion is queued`() {
        val state = OnboardingSyncPolicy.afterFailure(OnboardingFailures.timeout(), queueOffline = true)
        assertTrue(state is OnboardingSyncState.Queued)
    }

    @Test fun `retryable server failure is shown as a retryable error, not queued`() {
        val state = OnboardingSyncPolicy.afterFailure(OnboardingFailures.server(), queueOffline = true)
        assertTrue(state is OnboardingSyncState.Failed)
        assertTrue((state as OnboardingSyncState.Failed).retryable)
    }

    @Test fun `validation failure is terminal and offers sign in repair`() {
        val state = OnboardingSyncPolicy.afterFailure(OnboardingFailures.validation(), queueOffline = true)
        assertTrue(state is OnboardingSyncState.Failed)
        assertFalse((state as OnboardingSyncState.Failed).retryable)
        assertEquals("Dismiss", OnboardingSyncPolicy.retryLabel(state))
    }

    @Test fun `status messages hide healthy states and explain unhealthy ones`() {
        assertNull(OnboardingSyncPolicy.statusMessage(OnboardingSyncState.LocalOnly))
        assertNull(OnboardingSyncPolicy.statusMessage(OnboardingSyncState.Synced))
        assertTrue(OnboardingSyncPolicy.statusMessage(OnboardingSyncState.Syncing)!!.isNotBlank())
        assertTrue(OnboardingSyncPolicy.statusMessage(OnboardingSyncState.Queued())!!.isNotBlank())
        assertTrue(
            OnboardingSyncPolicy.statusMessage(OnboardingSyncState.Failed("boom", retryable = true))!!.isNotBlank(),
        )
    }

    @Test fun `retry labels match the state`() {
        assertEquals("Retry now", OnboardingSyncPolicy.retryLabel(OnboardingSyncState.Queued()))
        assertEquals("Retry", OnboardingSyncPolicy.retryLabel(OnboardingSyncState.Failed("boom", true)))
        assertNull(OnboardingSyncPolicy.retryLabel(OnboardingSyncState.Synced))
        assertNull(OnboardingSyncPolicy.retryLabel(OnboardingSyncState.LocalOnly))
    }

    @Test fun `busy state is only syncing`() {
        assertTrue(OnboardingSyncPolicy.isBusy(OnboardingSyncState.Syncing))
        assertFalse(OnboardingSyncPolicy.isBusy(OnboardingSyncState.Queued()))
    }

    @Test fun `remote write only attempted when online`() {
        assertTrue(OnboardingSyncPolicy.shouldAttemptRemote(isOnline = true))
        assertFalse(OnboardingSyncPolicy.shouldAttemptRemote(isOnline = false))
    }

    @Test fun `pending completion marker is durable and isolated per user`() {
        val store = InMemoryOnboardingStateStore()
        val pending = PendingOnboardingCompletionStore(store)

        assertFalse(pending.isPending("user-1"))
        pending.markPending("user-1")
        assertTrue(pending.isPending("user-1"))
        assertFalse(pending.isPending("user-2"))

        val marker = store.load(PendingOnboardingCompletionStore.PREFIX + "user-1")!!
        assertEquals(OnboardingStateValidation.LIFECYCLE_ACTIVE, marker.lifecycle)

        pending.clear("user-1")
        assertFalse(pending.isPending("user-1"))
    }
}

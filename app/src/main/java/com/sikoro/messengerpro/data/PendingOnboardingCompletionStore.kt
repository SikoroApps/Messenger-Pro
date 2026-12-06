package com.sikoro.messengerpro.data

/**
 * MP-0006: durable marker for a completion that still has to reach the server.
 *
 * The marker is stored through the same encrypted store as onboarding state, so a
 * process death or offline period cannot silently turn a queued completion into a
 * successful one.
 */
class PendingOnboardingCompletionStore(private val store: OnboardingStateStore) {
    fun markPending(userId: String) {
        store.save(
            OnboardingState(
                userId = key(userId),
                welcomeSeen = true,
                entryPoint = PENDING_ENTRY,
                lifecycle = OnboardingStateValidation.LIFECYCLE_ACTIVE,
            ),
        )
    }

    fun isPending(userId: String): Boolean = store.load(key(userId)) != null

    fun clear(userId: String) {
        store.clear(key(userId))
    }

    private fun key(userId: String): String = "$PREFIX$userId"

    companion object {
        const val PREFIX = "pending:"
        const val PENDING_ENTRY = "pending_completion"
    }
}

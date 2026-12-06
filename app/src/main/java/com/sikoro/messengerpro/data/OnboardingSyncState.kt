package com.sikoro.messengerpro.data

/**
 * MP-0006: observable onboarding sync states so every failure path has a specific
 * message and a retry/repair action, and queued offline work is never shown as
 * completed.
 */
sealed interface OnboardingSyncState {
    /** No account yet; the local welcome record exists but nothing is synced. */
    data object LocalOnly : OnboardingSyncState

    data object Syncing : OnboardingSyncState

    data object Synced : OnboardingSyncState

    /** Completion is durable on-device but the remote row is still pending. */
    data class Queued(val message: String = OnboardingSyncPolicy.OFFLINE_MESSAGE) : OnboardingSyncState

    data class Failed(val message: String, val retryable: Boolean) : OnboardingSyncState
}

object OnboardingSyncPolicy {
    const val OFFLINE_MESSAGE =
        "Saved on this device. We'll finish syncing your onboarding when you're back online."
    const val EMPTY_GUIDANCE =
        "No account is signed in yet. Continue with your phone number to create your private profile and sync your welcome progress."

    private val OFFLINE_KINDS = setOf(OnboardingFailureKind.NETWORK, OnboardingFailureKind.TIMEOUT)

    fun shouldAttemptRemote(isOnline: Boolean): Boolean = isOnline

    /**
     * A queued completion must never be presented as completed. The intended
     * lifecycle only becomes [OnboardingStateValidation.LIFECYCLE_COMPLETED] once the
     * remote write has actually succeeded.
     */
    fun lifecycleFor(intended: String, sync: OnboardingSyncState): String =
        if (intended == OnboardingStateValidation.LIFECYCLE_COMPLETED && sync is OnboardingSyncState.Queued) {
            OnboardingStateValidation.LIFECYCLE_ACTIVE
        } else {
            intended
        }

    fun afterOfflineCompletion(): OnboardingSyncState =
        OnboardingSyncState.Queued(OFFLINE_MESSAGE)

    fun afterFailure(failure: OnboardingFailure, queueOffline: Boolean): OnboardingSyncState =
        if (queueOffline && failure.retryable && failure.kind in OFFLINE_KINDS) {
            OnboardingSyncState.Queued(OFFLINE_MESSAGE)
        } else {
            OnboardingSyncState.Failed(failure.userMessage, failure.retryable)
        }

    /** Message for an inline banner; `null` means nothing worth interrupting the user. */
    fun statusMessage(state: OnboardingSyncState): String? = when (state) {
        OnboardingSyncState.LocalOnly -> null
        OnboardingSyncState.Syncing -> "Saving your onboarding state…"
        OnboardingSyncState.Synced -> null
        is OnboardingSyncState.Queued -> state.message
        is OnboardingSyncState.Failed -> state.message
    }

    fun retryLabel(state: OnboardingSyncState): String? = when (state) {
        is OnboardingSyncState.Queued -> "Retry now"
        is OnboardingSyncState.Failed -> if (state.retryable) "Retry" else "Dismiss"
        else -> null
    }

    fun isBusy(state: OnboardingSyncState): Boolean = state is OnboardingSyncState.Syncing
}

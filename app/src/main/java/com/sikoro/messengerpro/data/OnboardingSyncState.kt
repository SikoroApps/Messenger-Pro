package com.sikoro.messengerpro.data

import androidx.annotation.StringRes
import com.sikoro.messengerpro.R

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
    /** Non-UI fallback carried by [OnboardingSyncState.Queued]; the banner renders a localized resource. */
    const val OFFLINE_MESSAGE =
        "Saved on this device. We'll finish syncing your onboarding when you're back online."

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

    /** Resource for an inline banner message; `null` means nothing worth interrupting the user. */
    @StringRes
    fun statusMessageRes(state: OnboardingSyncState): Int? = when (state) {
        OnboardingSyncState.LocalOnly -> null
        OnboardingSyncState.Syncing -> R.string.onboarding_syncing
        OnboardingSyncState.Synced -> null
        is OnboardingSyncState.Queued -> R.string.onboarding_offline_message
        // Failed carries a specific message from the failure classification.
        is OnboardingSyncState.Failed -> null
    }

    @StringRes
    fun retryLabelRes(state: OnboardingSyncState): Int? = when (state) {
        is OnboardingSyncState.Queued -> R.string.onboarding_retry_now
        is OnboardingSyncState.Failed ->
            if (state.retryable) R.string.onboarding_retry else R.string.onboarding_dismiss
        else -> null
    }

    fun isBusy(state: OnboardingSyncState): Boolean = state is OnboardingSyncState.Syncing
}

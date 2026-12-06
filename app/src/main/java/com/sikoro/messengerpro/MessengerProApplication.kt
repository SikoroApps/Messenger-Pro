package com.sikoro.messengerpro

import android.app.Application
import com.sikoro.messengerpro.data.AndroidNetworkStatus
import com.sikoro.messengerpro.data.EncryptedOnboardingStateStore
import com.sikoro.messengerpro.data.InMemoryOnboardingStateStore
import com.sikoro.messengerpro.data.NetworkStatus
import com.sikoro.messengerpro.data.OnboardingStateStore
import com.sikoro.messengerpro.data.PendingOnboardingCompletionStore

class MessengerProApplication : Application() {
    /**
     * Encrypted at rest via Android Keystore. If the keystore-backed store cannot be created
     * (for example on a broken/unsupported device), fall back to an in-memory store rather than
     * ever writing onboarding state in plaintext.
     */
    val onboardingStore: OnboardingStateStore by lazy {
        runCatching { EncryptedOnboardingStateStore(this) }
            .getOrElse { InMemoryOnboardingStateStore() }
    }

    /** MP-0006: durable offline completion queue. */
    val pendingOnboardingStore: PendingOnboardingCompletionStore by lazy {
        PendingOnboardingCompletionStore(onboardingStore)
    }

    /** MP-0006: observable connectivity for sync/retry decisions. */
    val networkStatus: NetworkStatus by lazy { AndroidNetworkStatus(this) }
}

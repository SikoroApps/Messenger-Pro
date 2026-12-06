package com.sikoro.messengerpro

import android.app.Application
import com.sikoro.messengerpro.data.EncryptedOnboardingStateStore
import com.sikoro.messengerpro.data.InMemoryOnboardingStateStore
import com.sikoro.messengerpro.data.OnboardingStateStore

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
}

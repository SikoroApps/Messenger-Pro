package com.sikoro.messengerpro.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sikoro.messengerpro.MessengerProApplication
import com.sikoro.messengerpro.data.OnboardingException
import com.sikoro.messengerpro.data.OnboardingRepository
import com.sikoro.messengerpro.data.OnboardingState
import com.sikoro.messengerpro.data.OnboardingStateInput
import com.sikoro.messengerpro.data.OnboardingStateValidation
import com.sikoro.messengerpro.data.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * MP-0002: durable welcome/onboarding state.
 *
 * Signed-out visitors only have an encrypted device-local record; once a real Supabase user is
 * available the device state is merged into the user-owned `public.onboarding_state` row. Remote
 * failures are surfaced as [syncError] and never block sign-in or discard the local record.
 */
class OnboardingViewModel(application: Application) : AndroidViewModel(application) {
    private val store = (application as MessengerProApplication).onboardingStore
    private val repository = OnboardingRepository()

    private val _welcomeSeen = MutableStateFlow(store.load(DEVICE_KEY)?.welcomeSeen == true)
    val welcomeSeen = _welcomeSeen.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError = _syncError.asStateFlow()

    /** Persist the first-run introduction locally before any account exists. */
    fun markWelcomeSeen() {
        val now = Instant.now().toString()
        val local = store.load(DEVICE_KEY)
        val next = (local ?: OnboardingState(userId = DEVICE_KEY)).copy(
            welcomeSeen = true,
            welcomeSeenAt = local?.welcomeSeenAt ?: now,
            entryPoint = local?.entryPoint ?: ENTRY_POINT_WELCOME,
            navigationRoute = local?.navigationRoute ?: ROUTE_HOME,
            lifecycle = OnboardingStateValidation.LIFECYCLE_ACTIVE,
        )
        store.save(next)
        _welcomeSeen.value = true
    }

    /** Merge the device record into the signed-in user's remote row exactly once. */
    fun onSignedIn(userId: String) {
        viewModelScope.launch {
            _syncError.value = null
            val local = store.load(DEVICE_KEY)
            runCatching {
                val remote = repository.load(userId)
                if (remote != null) {
                    // Remote is authoritative for a returning account; refresh the cache.
                    store.save(remote)
                } else {
                    repository.save(
                        OnboardingStateInput(
                            userId = userId,
                            welcomeSeen = local?.welcomeSeen ?: false,
                            welcomeSeenAt = local?.welcomeSeenAt,
                            entryPoint = local?.entryPoint,
                            navigationRoute = local?.navigationRoute ?: ROUTE_HOME,
                            lifecycle = OnboardingStateValidation.LIFECYCLE_ACTIVE,
                        ),
                    ).also(store::save)
                }
            }.onFailure { _syncError.value = it.onboardingMessage() }
        }
    }

    /** Profile onboarding completed; keep the lifecycle state durable and queryable. */
    fun markCompleted(userId: String) {
        viewModelScope.launch {
            _syncError.value = null
            runCatching {
                val existing = repository.load(userId)
                val local = store.load(DEVICE_KEY)
                repository.save(
                    OnboardingStateInput(
                        userId = userId,
                        welcomeSeen = existing?.welcomeSeen ?: local?.welcomeSeen ?: true,
                        welcomeSeenAt = existing?.welcomeSeenAt ?: local?.welcomeSeenAt,
                        entryPoint = existing?.entryPoint ?: local?.entryPoint,
                        navigationRoute = ROUTE_HOME,
                        lifecycle = OnboardingStateValidation.LIFECYCLE_COMPLETED,
                    ),
                ).also(store::save)
            }.onFailure { _syncError.value = it.onboardingMessage() }
        }
    }

    /** Retention/deletion: remove the local cache and the user-owned remote row. */
    fun clear(userId: String?) {
        store.clear(userId ?: DEVICE_KEY)
        _welcomeSeen.value = false
        if (userId == null) return
        viewModelScope.launch {
            runCatching { repository.clear(userId) }
                .onFailure { _syncError.value = it.onboardingMessage() }
        }
    }

    private fun Throwable.onboardingMessage(): String =
        (this as? OnboardingException)?.failure?.userMessage ?: toUserMessage()

    companion object {
        /** Local-only pseudo owner used before an authenticated user exists. */
        const val DEVICE_KEY = "device"
        const val ENTRY_POINT_WELCOME = "welcome"
        const val ROUTE_HOME = "home"
    }
}

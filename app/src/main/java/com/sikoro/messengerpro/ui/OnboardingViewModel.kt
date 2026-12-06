package com.sikoro.messengerpro.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sikoro.messengerpro.MessengerProApplication
import com.sikoro.messengerpro.data.OnboardingException
import com.sikoro.messengerpro.data.OnboardingFailure
import com.sikoro.messengerpro.data.OnboardingFailureKind
import com.sikoro.messengerpro.data.OnboardingFailures
import com.sikoro.messengerpro.data.OnboardingRepository
import com.sikoro.messengerpro.data.OnboardingState
import com.sikoro.messengerpro.data.OnboardingStateInput
import com.sikoro.messengerpro.data.OnboardingStateValidation
import com.sikoro.messengerpro.data.OnboardingSyncPolicy
import com.sikoro.messengerpro.data.OnboardingSyncState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * MP-0002/MP-0006: durable welcome/onboarding state with honest sync states.
 *
 * Signed-out visitors only have an encrypted device-local record; once a real Supabase user is
 * available the device state is merged into the user-owned `public.onboarding_state` row. A
 * completion attempted while offline is queued and retried, and it is never presented as
 * completed until the remote write succeeds.
 */
class OnboardingViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MessengerProApplication
    private val store = app.onboardingStore
    private val pendingStore = app.pendingOnboardingStore
    private val networkStatus = app.networkStatus
    private val repository = OnboardingRepository()

    private val _welcomeSeen = MutableStateFlow(store.load(DEVICE_KEY)?.welcomeSeen == true)
    val welcomeSeen = _welcomeSeen.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError = _syncError.asStateFlow()

    private val _syncState = MutableStateFlow<OnboardingSyncState>(OnboardingSyncState.LocalOnly)
    val syncState = _syncState.asStateFlow()

    private var activeUserId: String? = null

    /** Guards the sign-in merge from overwriting an in-flight completion with `active`. */
    private val completionRequested = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            networkStatus.isOnline.collect { online ->
                val userId = activeUserId ?: return@collect
                if (online && pendingStore.isPending(userId)) {
                    persistCompletion(userId)
                }
            }
        }
    }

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
        activeUserId = userId
        viewModelScope.launch {
            _syncError.value = null
            _syncState.value = OnboardingSyncState.Syncing
            runCatching {
                if (pendingStore.isPending(userId) || userId in completionRequested) {
                    saveCompletion(userId)
                } else {
                    val remote = repository.load(userId)
                    if (remote != null) {
                        // Remote is authoritative for a returning account; refresh the cache.
                        store.save(remote)
                    } else {
                        repository.save(
                            OnboardingStateInput(
                                userId = userId,
                                welcomeSeen = localWelcomeSeen(),
                                welcomeSeenAt = localWelcomeSeenAt(),
                                entryPoint = localEntryPoint(),
                                navigationRoute = ROUTE_HOME,
                                lifecycle = OnboardingStateValidation.LIFECYCLE_ACTIVE,
                            ),
                        ).also(store::save)
                    }
                }
            }.onSuccess {
                pendingStore.clear(userId)
                _syncState.value = OnboardingSyncState.Synced
            }.onFailure { throwable ->
                val failure = throwable.toOnboardingFailure()
                _syncError.value = failure.userMessage
                _syncState.value = OnboardingSyncPolicy.afterFailure(failure, queueOffline = false)
            }
        }
    }

    /** Profile onboarding completed; keep the lifecycle state durable and queryable. */
    fun markCompleted(userId: String) {
        activeUserId = userId
        completionRequested.add(userId)
        persistCompletion(userId)
    }

    /** Dismiss a terminal failure after the user has read the specific message. */
    fun dismissSyncFailure() {
        _syncError.value = null
        _syncState.value = OnboardingSyncState.LocalOnly
    }

    /** Retry or repair the current onboarding sync after a failure or offline queue. */
    fun retrySync(userId: String?) {
        val id = userId ?: activeUserId ?: return
        activeUserId = id
        if (pendingStore.isPending(id)) {
            persistCompletion(id)
        } else {
            onSignedIn(id)
        }
    }

    /** Retention/deletion: remove the local cache and the user-owned remote row. */
    fun clear(userId: String?) {
        store.clear(userId ?: DEVICE_KEY)
        _welcomeSeen.value = false
        _syncState.value = OnboardingSyncState.LocalOnly
        if (userId == null) return
        completionRequested.remove(userId)
        pendingStore.clear(userId)
        viewModelScope.launch {
            runCatching { repository.clear(userId) }
                .onFailure { _syncError.value = it.toOnboardingFailure().userMessage }
        }
    }

    private fun persistCompletion(userId: String) {
        viewModelScope.launch {
            _syncError.value = null
            _syncState.value = OnboardingSyncState.Syncing
            if (!OnboardingSyncPolicy.shouldAttemptRemote(networkStatus.isOnline.value)) {
                queueCompletion(userId)
                return@launch
            }
            runCatching { saveCompletion(userId) }
                .onSuccess {
                    pendingStore.clear(userId)
                    _syncState.value = OnboardingSyncState.Synced
                }
                .onFailure { throwable ->
                    val failure = throwable.toOnboardingFailure()
                    if (failure.retryable && failure.kind in OFFLINE_KINDS) {
                        queueCompletion(userId)
                    } else {
                        _syncError.value = failure.userMessage
                        _syncState.value = OnboardingSyncPolicy.afterFailure(failure, queueOffline = false)
                    }
                }
        }
    }

    private suspend fun saveCompletion(userId: String): OnboardingState {
        val existing = runCatching { repository.load(userId) }.getOrNull()
        val local = store.load(DEVICE_KEY)
        val saved = repository.save(
            OnboardingStateInput(
                userId = userId,
                welcomeSeen = existing?.welcomeSeen ?: local?.welcomeSeen ?: true,
                welcomeSeenAt = existing?.welcomeSeenAt ?: local?.welcomeSeenAt,
                entryPoint = existing?.entryPoint ?: local?.entryPoint,
                navigationRoute = ROUTE_HOME,
                lifecycle = OnboardingStateValidation.LIFECYCLE_COMPLETED,
            ),
        )
        store.save(saved)
        return saved
    }

    /** Offline completion: keep the local row active so it is never shown as completed. */
    private fun queueCompletion(userId: String) {
        pendingStore.markPending(userId)
        val local = store.load(DEVICE_KEY)
        val existing = store.load(userId)
        store.save(
            OnboardingState(
                userId = userId,
                welcomeSeen = existing?.welcomeSeen ?: local?.welcomeSeen ?: true,
                welcomeSeenAt = existing?.welcomeSeenAt ?: local?.welcomeSeenAt,
                entryPoint = existing?.entryPoint ?: local?.entryPoint,
                navigationRoute = ROUTE_HOME,
                lifecycle = OnboardingStateValidation.LIFECYCLE_ACTIVE,
            ),
        )
        _syncState.value = OnboardingSyncPolicy.afterOfflineCompletion()
    }

    private fun localWelcomeSeen(): Boolean =
        store.load(DEVICE_KEY)?.welcomeSeen ?: false

    private fun localWelcomeSeenAt(): String? =
        store.load(DEVICE_KEY)?.welcomeSeenAt

    private fun localEntryPoint(): String? =
        store.load(DEVICE_KEY)?.entryPoint

    private fun Throwable.toOnboardingFailure(): OnboardingFailure =
        (this as? OnboardingException)?.failure ?: OnboardingFailures.from(this)

    companion object {
        /** Local-only pseudo owner used before an authenticated user exists. */
        const val DEVICE_KEY = "device"
        const val ENTRY_POINT_WELCOME = "welcome"
        const val ROUTE_HOME = "home"

        private val OFFLINE_KINDS =
            setOf(OnboardingFailureKind.NETWORK, OnboardingFailureKind.TIMEOUT)
    }
}

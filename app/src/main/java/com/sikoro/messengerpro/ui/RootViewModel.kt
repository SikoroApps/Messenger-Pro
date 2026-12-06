package com.sikoro.messengerpro.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sikoro.messengerpro.data.AuthRepository
import com.sikoro.messengerpro.data.Profile
import com.sikoro.messengerpro.data.ProfileRepository
import com.sikoro.messengerpro.data.SupabaseProvider
import com.sikoro.messengerpro.data.toUserMessage
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface RootState {
    data object Loading : RootState
    data object NotConfigured : RootState
    data class SignedOut(val notice: String? = null) : RootState
    data class ProfileRequired(val userId: String, val phone: String?) : RootState
    data class SignedIn(val profile: Profile) : RootState
    data class Failure(val message: String) : RootState
}

class RootViewModel : ViewModel() {
    private val authRepository = AuthRepository()
    private val profileRepository = ProfileRepository()
    private val _state = MutableStateFlow<RootState>(RootState.Loading)
    val state = _state.asStateFlow()

    private var loadedUserId: String? = null
    private var observing = false

    init {
        if (!SupabaseProvider.isConfigured) {
            _state.value = RootState.NotConfigured
        } else {
            observeSession()
        }
    }

    private fun observeSession() {
        if (observing) return
        observing = true
        viewModelScope.launch {
            authRepository.sessionStatus.collect { status ->
                when (status) {
                    SessionStatus.Initializing -> _state.value = RootState.Loading
                    is SessionStatus.NotAuthenticated -> {
                        loadedUserId = null
                        _state.value = RootState.SignedOut()
                    }
                    is SessionStatus.RefreshFailure -> {
                        loadedUserId = null
                        _state.value = RootState.SignedOut(
                            "Your session could not be refreshed. Sign in again to continue.",
                        )
                    }
                    is SessionStatus.Authenticated -> {
                        val userId = status.session.user?.id
                        if (userId == null) {
                            _state.value = RootState.Failure("The session did not include a user ID.")
                            return@collect
                        }
                        if (loadedUserId == userId && _state.value is RootState.SignedIn) return@collect
                        loadedUserId = userId
                        loadProfile(userId, status.session.user?.phone)
                    }
                }
            }
        }
    }

    private suspend fun loadProfile(userId: String, phone: String?) {
        _state.value = RootState.Loading
        runCatching { profileRepository.myProfile(userId) }
            .onSuccess { profile ->
                _state.value = if (profile == null || !profile.onboardingComplete) {
                    RootState.ProfileRequired(userId = userId, phone = phone)
                } else {
                    RootState.SignedIn(profile)
                }
            }
            .onFailure { throwable ->
                loadedUserId = null
                _state.value = RootState.Failure(throwable.toUserMessage())
            }
    }

    fun profileSaved(profile: Profile) {
        loadedUserId = profile.id
        _state.value = RootState.SignedIn(profile)
    }

    fun retry() {
        val userId = authRepository.currentUserId
        if (userId == null) {
            _state.value = RootState.SignedOut()
        } else {
            viewModelScope.launch { loadProfile(userId, authRepository.currentPhone) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _state.value = RootState.Loading
            runCatching { authRepository.signOut() }
                .onFailure { throwable ->
                    _state.update {
                        RootState.Failure(throwable.toUserMessage())
                    }
                }
        }
    }
}

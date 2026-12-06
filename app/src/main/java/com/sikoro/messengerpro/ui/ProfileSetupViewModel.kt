package com.sikoro.messengerpro.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sikoro.messengerpro.data.Profile
import com.sikoro.messengerpro.data.ProfileInput
import com.sikoro.messengerpro.data.ProfileRepository
import com.sikoro.messengerpro.data.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileSetupUiState(
    val displayName: String = "",
    val avatarUrl: String = "",
    val saving: Boolean = false,
    val error: String? = null,
)

class ProfileSetupViewModel : ViewModel() {
    private val repository = ProfileRepository()
    private val _state = MutableStateFlow(ProfileSetupUiState())
    val state = _state.asStateFlow()

    fun updateName(value: String) {
        _state.update { it.copy(displayName = value.take(60), error = null) }
    }

    fun updateAvatar(value: String) {
        _state.update { it.copy(avatarUrl = value.trim().take(500), error = null) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun save(userId: String, phone: String?, onSaved: (Profile) -> Unit) {
        val name = _state.value.displayName.trim()
        if (name.length < 2) {
            _state.update { it.copy(error = "Enter a display name with at least two characters.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            runCatching {
                repository.saveProfile(
                    ProfileInput(
                        id = userId,
                        phone = phone,
                        displayName = name,
                        avatarUrl = _state.value.avatarUrl.ifBlank { null },
                        onboardingComplete = true,
                    ),
                )
            }.onSuccess { profile ->
                _state.update { it.copy(saving = false) }
                onSaved(profile)
            }.onFailure { throwable ->
                _state.update {
                    it.copy(saving = false, error = throwable.toUserMessage())
                }
            }
        }
    }
}

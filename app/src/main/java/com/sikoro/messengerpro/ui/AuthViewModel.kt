package com.sikoro.messengerpro.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sikoro.messengerpro.data.AuthRepository
import com.sikoro.messengerpro.data.toUserMessage
import com.sikoro.messengerpro.util.Country
import com.sikoro.messengerpro.util.PhoneNumbers
import com.sikoro.messengerpro.util.supportedCountries
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthStage { PHONE, OTP }

data class AuthUiState(
    val country: Country = supportedCountries.first(),
    val rawPhone: String = "",
    val otp: String = "",
    val stage: AuthStage = AuthStage.PHONE,
    val e164Phone: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val resendSeconds: Int = 0,
) {
    val canSend: Boolean
        get() = PhoneNumbers.normalize(rawPhone, country.dialCode) != null

    val canVerify: Boolean
        get() = otp.length == 6 && !loading
}

class AuthViewModel : ViewModel() {
    private val authRepository = AuthRepository()
    private val _state = MutableStateFlow(AuthUiState())
    val state = _state.asStateFlow()
    private var timerJob: Job? = null

    fun selectCountry(country: Country) {
        _state.update { it.copy(country = country, error = null) }
    }

    fun updatePhone(value: String) {
        _state.update {
            it.copy(rawPhone = value.filter { char -> char.isDigit() || char == ' ' || char == '-' }, error = null)
        }
    }

    fun updateOtp(value: String) {
        _state.update { it.copy(otp = value.filter(Char::isDigit).take(6), error = null) }
    }

    fun sendOtp() {
        val current = _state.value
        val normalized = PhoneNumbers.normalize(current.rawPhone, current.country.dialCode)
        if (normalized == null) {
            _state.update { it.copy(error = "Enter a valid phone number for the selected country.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { authRepository.requestOtp(normalized) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            loading = false,
                            stage = AuthStage.OTP,
                            e164Phone = normalized,
                            otp = "",
                        )
                    }
                    startResendTimer()
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(loading = false, error = throwable.toUserMessage())
                    }
                }
        }
    }

    fun verifyOtp() {
        val current = _state.value
        if (current.otp.length != 6) {
            _state.update { it.copy(error = "Enter the six-digit code from the SMS.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { authRepository.verifyOtp(current.e164Phone, current.otp) }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(loading = false, error = throwable.toUserMessage())
                    }
                }
            // On success the root session observer takes over navigation.
        }
    }

    fun resendOtp() {
        if (_state.value.resendSeconds > 0) return
        val phone = _state.value.e164Phone
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { authRepository.requestOtp(phone) }
                .onSuccess {
                    _state.update { it.copy(loading = false, otp = "") }
                    startResendTimer()
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(loading = false, error = throwable.toUserMessage())
                    }
                }
        }
    }

    fun backToPhone() {
        timerJob?.cancel()
        _state.update {
            it.copy(stage = AuthStage.PHONE, otp = "", error = null, loading = false, resendSeconds = 0)
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    private fun startResendTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            for (second in 60 downTo 0) {
                _state.update { it.copy(resendSeconds = second) }
                if (second > 0) delay(1_000)
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}

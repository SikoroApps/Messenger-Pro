package com.sikoro.messengerpro.data

import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow

class AuthRepository {
    private val auth get() = SupabaseProvider.requireClient().auth

    val sessionStatus: Flow<SessionStatus>
        get() = auth.sessionStatus

    val currentUserId: String?
        get() = auth.currentSessionOrNull()?.user?.id

    val currentPhone: String?
        get() = auth.currentSessionOrNull()?.user?.phone

    suspend fun requestOtp(phone: String) {
        auth.signInWith(OTP) {
            this.phone = phone
            createUser = true
        }
    }

    suspend fun verifyOtp(phone: String, token: String) {
        auth.verifyPhoneOtp(
            type = OtpType.Phone.SMS,
            phone = phone,
            token = token,
        )
    }

    suspend fun signOut() {
        auth.signOut()
    }
}

package com.sikoro.messengerpro.data

import android.content.Context
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.serialization.json.Json

/** Offline cache for MP-0002; encrypted at rest via Android Keystore + EncryptedSharedPreferences. */
interface OnboardingStateStore {
    fun load(userId: String): OnboardingState?
    fun save(state: OnboardingState)
    fun clear(userId: String)
}

class InMemoryOnboardingStateStore : OnboardingStateStore {
    private val data = mutableMapOf<String, OnboardingState>()
    override fun load(userId: String): OnboardingState? = data[userId]
    override fun save(state: OnboardingState) { data[state.userId] = state }
    override fun clear(userId: String) { data.remove(userId) }
}

class EncryptedOnboardingStateStore(context: Context) : OnboardingStateStore {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val prefs = EncryptedSharedPreferences.create(
        context.applicationContext,
        "messengerpro_onboarding_state",
        MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    override fun load(userId: String): OnboardingState? {
        val raw = prefs.getString(key(userId), null) ?: return null
        return runCatching { json.decodeFromString<OnboardingState>(raw) }.getOrNull()
    }

    override fun save(state: OnboardingState) {
        prefs.edit { putString(key(state.userId), json.encodeToString(OnboardingState.serializer(), state)) }
    }

    override fun clear(userId: String) {
        prefs.edit { remove(key(userId)) }
    }

    private fun key(userId: String): String = "onboarding:$userId"
}

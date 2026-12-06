package com.sikoro.messengerpro.data

import io.github.jan.supabase.postgrest.postgrest

/** Supabase/PostgreSQL persistence for MP-0002 onboarding state; RLS remains authoritative. */
class OnboardingRepository {
    private val postgrest get() = SupabaseProvider.requireClient().postgrest

    suspend fun load(userId: String): OnboardingState? =
        postgrest["onboarding_state"]
            .select {
                filter { eq("user_id", userId) }
                limit(1)
            }
            .decodeSingleOrNull()

    suspend fun save(input: OnboardingStateInput): OnboardingState {
        OnboardingStateValidation.validate(input)?.let { throw IllegalArgumentException(it) }
        val safe = OnboardingStateValidation.normalize(input)
        return postgrest["onboarding_state"]
            .upsert(safe) {
                select()
            }
            .decodeSingle()
    }

    suspend fun markWelcomeSeen(userId: String, entryPoint: String? = null, navigationRoute: String? = null): OnboardingState {
        val existing = runCatching { load(userId) }.getOrNull()
        return save(
            OnboardingStateInput(
                userId = userId,
                welcomeSeen = true,
                welcomeSeenAt = existing?.welcomeSeenAt ?: java.time.Instant.now().toString(),
                entryPoint = entryPoint ?: existing?.entryPoint,
                navigationRoute = navigationRoute ?: existing?.navigationRoute,
                lifecycle = OnboardingStateValidation.LIFECYCLE_ACTIVE,
            ),
        )
    }

    suspend fun clear(userId: String) {
        postgrest["onboarding_state"]
            .delete {
                filter { eq("user_id", userId) }
            }
    }
}

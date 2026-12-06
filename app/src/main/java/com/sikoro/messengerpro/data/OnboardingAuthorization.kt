package com.sikoro.messengerpro.data

/**
 * Client-side defense in depth for MP-0004. The authoritative boundary is the
 * `public.onboarding_state` RLS policy plus table grants; this guard prevents the
 * app from even presenting or mutating another user's onboarding state.
 */
object OnboardingAuthorization {
    fun canRead(actorUserId: String?, ownerUserId: String): Boolean =
        !actorUserId.isNullOrBlank() && actorUserId == ownerUserId

    fun canMutate(actorUserId: String?, ownerUserId: String): Boolean =
        canRead(actorUserId, ownerUserId)

    fun canTransition(from: String, to: String): Boolean = when (from) {
        OnboardingStateValidation.LIFECYCLE_ACTIVE ->
            to == OnboardingStateValidation.LIFECYCLE_ACTIVE ||
                to == OnboardingStateValidation.LIFECYCLE_COMPLETED ||
                to == OnboardingStateValidation.LIFECYCLE_DELETED
        OnboardingStateValidation.LIFECYCLE_COMPLETED ->
            to == OnboardingStateValidation.LIFECYCLE_COMPLETED ||
                to == OnboardingStateValidation.LIFECYCLE_DELETED
        OnboardingStateValidation.LIFECYCLE_DELETED ->
            to == OnboardingStateValidation.LIFECYCLE_DELETED
        else -> false
    }
}

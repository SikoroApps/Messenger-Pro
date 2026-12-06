package com.sikoro.messengerpro.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** User-owned onboarding state for MP-0002 (welcome/entry-point persistence). */
@Serializable
data class OnboardingState(
    @SerialName("user_id") val userId: String,
    @SerialName("welcome_seen") val welcomeSeen: Boolean = false,
    @SerialName("welcome_seen_at") val welcomeSeenAt: String? = null,
    @SerialName("entry_point") val entryPoint: String? = null,
    @SerialName("navigation_route") val navigationRoute: String? = null,
    @SerialName("lifecycle") val lifecycle: String = "active",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class OnboardingStateInput(
    @SerialName("user_id") val userId: String,
    @SerialName("welcome_seen") val welcomeSeen: Boolean = false,
    @SerialName("welcome_seen_at") val welcomeSeenAt: String? = null,
    @SerialName("entry_point") val entryPoint: String? = null,
    @SerialName("navigation_route") val navigationRoute: String? = null,
    @SerialName("lifecycle") val lifecycle: String = "active",
)

object OnboardingStateValidation {
    const val MAX_ENTRY_POINT = 120
    const val MAX_ROUTE = 240
    const val LIFECYCLE_ACTIVE = "active"
    const val LIFECYCLE_COMPLETED = "completed"
    const val LIFECYCLE_DELETED = "deleted"

    fun validate(input: OnboardingStateInput): String? {
        if (input.userId.isBlank()) return "Missing user id."
        if (input.entryPoint != null && input.entryPoint.length > MAX_ENTRY_POINT) return "Entry point too long."
        if (input.navigationRoute != null && input.navigationRoute.length > MAX_ROUTE) return "Navigation route too long."
        if (input.lifecycle !in setOf(LIFECYCLE_ACTIVE, LIFECYCLE_COMPLETED, LIFECYCLE_DELETED)) return "Invalid lifecycle."
        if (input.entryPoint?.any { it.isISOControl() } == true) return "Entry point contains control characters."
        if (input.navigationRoute?.any { it.isISOControl() } == true) return "Navigation route contains control characters."
        return null
    }

    fun normalize(input: OnboardingStateInput): OnboardingStateInput = input.copy(
        userId = input.userId.trim(),
        entryPoint = input.entryPoint?.trim()?.takeIf { it.isNotEmpty() },
        navigationRoute = input.navigationRoute?.trim()?.takeIf { it.isNotEmpty() },
    )
}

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

/** Field-specific rejection for MP-0005; no partial write happens on failure. */
data class OnboardingValidationError(val field: String, val message: String)

object OnboardingStateValidation {
    const val MAX_ENTRY_POINT = 120
    const val MAX_ROUTE = 240
    const val LIFECYCLE_ACTIVE = "active"
    const val LIFECYCLE_COMPLETED = "completed"
    const val LIFECYCLE_DELETED = "deleted"

    /** Shared local-record keys so the foreground UI and background worker agree. */
    const val DEVICE_KEY = "device"
    const val ROUTE_HOME = "home"
    const val ENTRY_POINT_WELCOME = "welcome"

    private val ISO_TIMESTAMP = Regex("""^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?(?:Z|[+-]\d{2}:\d{2})$""")

    /** UTF-16 length -> Unicode code-point length (emoji/surrogates count once). */
    fun codePointLength(value: String): Int = value.codePointCount(0, value.length)

    fun validateDetailed(input: OnboardingStateInput): OnboardingValidationError? {
        if (input.userId.isBlank()) {
            return OnboardingValidationError("user_id", "Missing user id.")
        }
        if (input.entryPoint != null) {
            if (codePointLength(input.entryPoint) > MAX_ENTRY_POINT) {
                return OnboardingValidationError("entry_point", "Entry point must be $MAX_ENTRY_POINT characters or fewer.")
            }
            if (input.entryPoint.any { it.isISOControl() }) {
                return OnboardingValidationError("entry_point", "Entry point contains control characters.")
            }
        }
        if (input.navigationRoute != null) {
            if (codePointLength(input.navigationRoute) > MAX_ROUTE) {
                return OnboardingValidationError("navigation_route", "Navigation route must be $MAX_ROUTE characters or fewer.")
            }
            if (input.navigationRoute.any { it.isISOControl() }) {
                return OnboardingValidationError("navigation_route", "Navigation route contains control characters.")
            }
        }
        if (input.lifecycle !in setOf(LIFECYCLE_ACTIVE, LIFECYCLE_COMPLETED, LIFECYCLE_DELETED)) {
            return OnboardingValidationError("lifecycle", "Invalid lifecycle.")
        }
        if (input.welcomeSeenAt != null && !ISO_TIMESTAMP.matches(input.welcomeSeenAt)) {
            return OnboardingValidationError("welcome_seen_at", "Welcome timestamp must be an ISO-8601 instant.")
        }
        return null
    }

    fun validate(input: OnboardingStateInput): String? = validateDetailed(input)?.message

    fun normalize(input: OnboardingStateInput): OnboardingStateInput = input.copy(
        userId = input.userId.trim(),
        entryPoint = input.entryPoint?.trim()?.takeIf { it.isNotEmpty() },
        navigationRoute = input.navigationRoute?.trim()?.takeIf { it.isNotEmpty() },
        welcomeSeenAt = input.welcomeSeenAt?.trim()?.takeIf { it.isNotEmpty() },
    )
}

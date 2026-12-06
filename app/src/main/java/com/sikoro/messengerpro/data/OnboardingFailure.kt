package com.sikoro.messengerpro.data

import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.serialization.SerializationException

/** Actionable onboarding failures for MP-0003 (backend contract and integration). */
enum class OnboardingFailureKind {
    VALIDATION,
    AUTH,
    NOT_FOUND,
    CONFLICT,
    RATE_LIMIT,
    TIMEOUT,
    NETWORK,
    SERVER,
    MALFORMED,
    UNKNOWN,
}

data class OnboardingFailure(
    val kind: OnboardingFailureKind,
    val userMessage: String,
    val retryable: Boolean,
)

class OnboardingException(
    val failure: OnboardingFailure,
    cause: Throwable? = null,
) : Exception(failure.userMessage, cause)

object OnboardingFailures {
    const val MAX_ATTEMPTS = 3

    fun from(throwable: Throwable): OnboardingFailure = when (throwable) {
        is OnboardingException -> throwable.failure
        is SerializationException -> malformed()
        is IllegalArgumentException -> validation()
        is HttpRequestTimeoutException, is TimeoutCancellationException -> timeout()
        is HttpRequestException -> network()
        is RestException -> fromStatus(throwable.statusCode)
        else -> unknown()
    }

    fun fromStatus(status: Int): OnboardingFailure = when {
        status == 400 || status == 422 -> validation()
        status == 401 || status == 403 -> auth()
        status == 404 -> notFound()
        status == 408 || status == 504 -> timeout()
        status == 409 -> conflict()
        status == 429 -> rateLimited()
        status in 500..599 -> server()
        else -> unknown()
    }

    /** Attempts already made is 1-based; only transient failures are retried. */
    fun shouldRetry(failure: OnboardingFailure, attemptsMade: Int): Boolean =
        failure.retryable && attemptsMade < MAX_ATTEMPTS

    fun validation() = OnboardingFailure(
        OnboardingFailureKind.VALIDATION,
        "Onboarding state was rejected. Check the values and try again.",
        retryable = false,
    )

    fun auth() = OnboardingFailure(
        OnboardingFailureKind.AUTH,
        "Your session expired. Sign in again to sync onboarding state.",
        retryable = false,
    )

    fun notFound() = OnboardingFailure(
        OnboardingFailureKind.NOT_FOUND,
        "Onboarding state was not found.",
        retryable = false,
    )

    fun conflict() = OnboardingFailure(
        OnboardingFailureKind.CONFLICT,
        "Onboarding state changed on another device. Refresh and try again.",
        retryable = false,
    )

    fun rateLimited() = OnboardingFailure(
        OnboardingFailureKind.RATE_LIMIT,
        "Too many onboarding requests. Wait a moment and try again.",
        retryable = true,
    )

    fun userBlocked() = OnboardingFailure(
        OnboardingFailureKind.RATE_LIMIT,
        "Too many invalid onboarding attempts. Wait a moment and try again.",
        retryable = false,
    )

    fun timeout() = OnboardingFailure(
        OnboardingFailureKind.TIMEOUT,
        "The onboarding request timed out. Check your connection and retry.",
        retryable = true,
    )

    fun network() = OnboardingFailure(
        OnboardingFailureKind.NETWORK,
        "No connection to the server. Check your network and retry.",
        retryable = true,
    )

    fun server() = OnboardingFailure(
        OnboardingFailureKind.SERVER,
        "The server could not save onboarding state. Try again shortly.",
        retryable = true,
    )

    fun malformed() = OnboardingFailure(
        OnboardingFailureKind.MALFORMED,
        "The server returned an unexpected onboarding response.",
        retryable = false,
    )

    fun unknown() = OnboardingFailure(
        OnboardingFailureKind.UNKNOWN,
        GENERIC_ERROR,
        retryable = false,
    )
}

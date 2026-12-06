package com.sikoro.messengerpro.data

import kotlinx.coroutines.delay

/**
 * Bounded retry for onboarding calls. The underlying PostgREST upsert is keyed by
 * `user_id`, so repeating a failed write cannot create a duplicate row.
 */
object OnboardingRetry {
    suspend fun <T> withRetry(block: suspend (attempt: Int) -> T): T {
        var attempt = 1
        while (true) {
            try {
                return block(attempt)
            } catch (failure: OnboardingException) {
                if (!OnboardingFailures.shouldRetry(failure.failure, attempt)) throw failure
                attempt += 1
                delay(backoffMillis(attempt))
            }
        }
    }

    /** Next-attempt number (2-based) -> bounded linear backoff. */
    fun backoffMillis(nextAttempt: Int): Long =
        (500L * nextAttempt.coerceAtLeast(2)).coerceAtMost(4_000L)
}

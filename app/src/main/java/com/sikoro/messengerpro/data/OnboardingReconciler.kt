package com.sikoro.messengerpro.data

import java.time.Instant
import java.time.OffsetDateTime

/**
 * MP-0007: pure reconciliation for onboarding rows arriving from a reconnect
 * resync or a realtime channel.
 *
 * The database has one row per user, so "duplicate" means the same logical row was
 * delivered more than once and "stale" means an older revision arrived after a
 * newer one. A completed row is never regressed to active by stale data.
 */
object OnboardingReconciler {
    fun reconcile(current: OnboardingState?, incoming: OnboardingState?): OnboardingState? {
        if (incoming == null) return current
        if (current == null) return incoming
        if (current.userId != incoming.userId) return current
        if (current == incoming) return current

        if (current.lifecycle == OnboardingStateValidation.LIFECYCLE_COMPLETED &&
            incoming.lifecycle != OnboardingStateValidation.LIFECYCLE_COMPLETED
        ) {
            return current
        }

        val currentAt = timestamp(current.updatedAt)
        val incomingAt = timestamp(incoming.updatedAt)
        return when {
            incomingAt > currentAt -> incoming
            incomingAt < currentAt -> current
            incoming.lifecycle == OnboardingStateValidation.LIFECYCLE_COMPLETED -> incoming
            else -> current
        }
    }

    /** Keep one row per owner, choosing the newest revision for each. */
    fun dedupe(states: List<OnboardingState>): List<OnboardingState> =
        states.groupBy { it.userId }.mapNotNull { (_, rows) ->
            rows.reduce { left, right -> reconcile(left, right) ?: left }
        }

    private fun timestamp(value: String?): Instant {
        if (value.isNullOrBlank()) return Instant.EPOCH
        return runCatching { OffsetDateTime.parse(value).toInstant() }
            .recoverCatching { Instant.parse(value) }
            .getOrElse { Instant.EPOCH }
    }
}

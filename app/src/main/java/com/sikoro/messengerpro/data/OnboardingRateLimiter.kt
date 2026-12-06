package com.sikoro.messengerpro.data

/**
 * MP-0005: bounds repeated invalid onboarding submissions per owner.
 *
 * Failures are counted only for validation rejections; a blocked owner receives a
 * non-retryable rate-limit failure and no write is attempted. The window resets
 * automatically and can be cleared explicitly after a successful write.
 */
class OnboardingRateLimiter(
    private val maxFailures: Int = MAX_FAILURES_PER_WINDOW,
    private val windowMs: Long = WINDOW_MS,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val failures = mutableMapOf<String, MutableList<Long>>()

    @Synchronized
    fun isBlocked(ownerId: String): Boolean {
        prune(ownerId)
        return (failures[ownerId]?.size ?: 0) >= maxFailures
    }

    @Synchronized
    fun recordFailure(ownerId: String) {
        val now = clock()
        prune(ownerId)
        failures.getOrPut(ownerId) { mutableListOf() }.add(now)
    }

    @Synchronized
    fun clear(ownerId: String) {
        failures.remove(ownerId)
    }

    private fun prune(ownerId: String) {
        val now = clock()
        val kept = failures[ownerId]?.filter { now - it < windowMs } ?: return
        if (kept.isEmpty()) failures.remove(ownerId) else failures[ownerId] = kept.toMutableList()
    }

    companion object {
        const val MAX_FAILURES_PER_WINDOW = 5
        const val WINDOW_MS = 60_000L
    }
}

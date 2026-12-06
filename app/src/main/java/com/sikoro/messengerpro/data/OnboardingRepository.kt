package com.sikoro.messengerpro.data

import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.cancellation.CancellationException

/**
 * Supabase/PostgreSQL persistence for MP-0002/MP-0003 onboarding state.
 *
 * Every call is bounded by a timeout and mapped to an actionable [OnboardingFailure].
 * Writes use `upsert` keyed by `user_id`, so retries are idempotent and cannot create
 * duplicate onboarding rows. RLS remains the authoritative authorization boundary.
 */
class OnboardingRepository {
    private val postgrest get() = SupabaseProvider.requireClient().postgrest
    private val realtime get() = SupabaseProvider.requireClient().realtime
    private val rateLimiter = OnboardingRateLimiter()

    suspend fun load(userId: String): OnboardingState? =
        OnboardingRetry.withRetry {
            guarded {
                postgrest["onboarding_state"]
                    .select {
                        filter { eq("user_id", userId) }
                        limit(1)
                    }
                    .decodeSingleOrNull()
            }
        }

    suspend fun save(input: OnboardingStateInput): OnboardingState {
        val safe = OnboardingStateValidation.normalize(input)
        if (rateLimiter.isBlocked(safe.userId)) {
            throw OnboardingException(OnboardingFailures.userBlocked())
        }
        OnboardingStateValidation.validate(safe)?.let {
            rateLimiter.recordFailure(safe.userId)
            throw OnboardingException(OnboardingFailures.validation())
        }
        // Explicit types at each step: the K2 compiler cannot otherwise infer
        // the reified decode type through nested generic suspend lambdas.
        val saved: OnboardingState = OnboardingRetry.withRetry {
            guarded {
                postgrest["onboarding_state"]
                    .upsert(safe) {
                        select()
                    }
                    .decodeSingle<OnboardingState>()
            }
        }
        rateLimiter.clear(safe.userId)
        return saved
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
        OnboardingRetry.withRetry {
            guarded {
                postgrest["onboarding_state"]
                    .delete {
                        filter { eq("user_id", userId) }
                    }
            }
        }
        rateLimiter.clear(userId)
    }

    /**
     * MP-0007: foreground realtime updates for the caller's onboarding row. RLS
     * limits delivery to the owner. The flow is cold: collecting subscribes, and
     * cancelling unsubscribes.
     */
    fun onboardingStateEvents(userId: String): Flow<OnboardingState> = channelFlow {
        val channel = realtime.channel("onboarding_state:$userId")
        try {
            val changes = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "onboarding_state"
                filter(
                    "user_id",
                    io.github.jan.supabase.postgrest.query.filter.FilterOperator.EQ,
                    userId,
                )
            }
            channel.subscribe()
            changes.collect { action ->
                when (action) {
                    is PostgresAction.Insert -> send(action.decodeRecord<OnboardingState>())
                    is PostgresAction.Update -> send(action.decodeRecord<OnboardingState>())
                    else -> Unit
                }
            }
        } finally {
            runCatching { channel.unsubscribe() }
        }
    }

    private suspend fun <T> guarded(block: suspend () -> T): T {
        try {
            return withTimeout(REQUEST_TIMEOUT_MS) { block() }
        } catch (cancelled: CancellationException) {
            // Timeouts are actionable failures; other cancellations must propagate.
            if (cancelled is TimeoutCancellationException) {
                throw OnboardingException(OnboardingFailures.timeout(), cancelled)
            }
            throw cancelled
        } catch (throwable: Throwable) {
            throw OnboardingException(OnboardingFailures.from(throwable), throwable)
        }
    }

    companion object {
        const val REQUEST_TIMEOUT_MS = 15_000L
    }
}

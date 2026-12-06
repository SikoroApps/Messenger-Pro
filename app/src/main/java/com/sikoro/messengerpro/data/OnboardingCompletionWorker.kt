package com.sikoro.messengerpro.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.sikoro.messengerpro.MessengerProApplication
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

/**
 * MP-0007: bounded background retry for an onboarding completion that was queued
 * while offline.
 *
 * WorkManager enforces a network constraint, exponential backoff and a hard attempt
 * cap, and the unique work name makes duplicate enqueues idempotent. The worker
 * performs the same authoritative upsert as the foreground path; it never marks a
 * completion locally without the server accepting it.
 */
class OnboardingCompletionWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val userId = inputData.getString(KEY_USER_ID) ?: return Result.failure()
        val app = applicationContext as? MessengerProApplication ?: return Result.failure()
        if (!app.networkStatus.isOnline.value) return Result.retry()

        return try {
            val repository = OnboardingRepository()
            val existing = runCatching { repository.load(userId) }.getOrNull()
            val local = app.onboardingStore.load(OnboardingStateValidation.DEVICE_KEY)
            val saved = repository.save(
                OnboardingStateInput(
                    userId = userId,
                    welcomeSeen = existing?.welcomeSeen ?: local?.welcomeSeen ?: true,
                    welcomeSeenAt = existing?.welcomeSeenAt ?: local?.welcomeSeenAt,
                    entryPoint = existing?.entryPoint ?: local?.entryPoint,
                    navigationRoute = OnboardingStateValidation.ROUTE_HOME,
                    lifecycle = OnboardingStateValidation.LIFECYCLE_COMPLETED,
                ),
            )
            app.onboardingStore.save(saved)
            app.pendingOnboardingStore.clear(userId)
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (throwable: Throwable) {
            val failure = (throwable as? OnboardingException)?.failure ?: OnboardingFailures.from(throwable)
            if (failure.retryable && runAttemptCount + 1 < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val KEY_USER_ID = "user_id"
        const val UNIQUE_WORK = "onboarding-completion"
        const val MAX_ATTEMPTS = 3
        const val BACKOFF_SECONDS = 30L
    }
}

/** Schedules or cancels the bounded offline-completion retry. */
object OnboardingBackgroundSync {
    fun enqueue(context: Context, userId: String) {
        val request = OneTimeWorkRequestBuilder<OnboardingCompletionWorker>()
            .setInputData(workDataOf(OnboardingCompletionWorker.KEY_USER_ID to userId))
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                OnboardingCompletionWorker.BACKOFF_SECONDS,
                TimeUnit.SECONDS,
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            OnboardingCompletionWorker.UNIQUE_WORK,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(OnboardingCompletionWorker.UNIQUE_WORK)
    }
}

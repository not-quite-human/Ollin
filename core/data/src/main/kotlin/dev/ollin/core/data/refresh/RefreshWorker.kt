package dev.ollin.core.data.refresh

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.ollin.core.data.limits.RemoteLimitsUpdater

/** Periodic background refresh: limits file first, then every connection's usage. */
@HiltWorker
class RefreshWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val limitsUpdater: RemoteLimitsUpdater,
        private val refresher: UsageRefresher,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            // A failed limits download keeps the current file; it never blocks the usage refresh.
            limitsUpdater.update()
            val summary = refresher.refreshAll()
            return if (summary.rateLimited && runAttemptCount < MAX_RETRIES) Result.retry() else Result.success()
        }

        private companion object {
            const val MAX_RETRIES = 3
        }
    }

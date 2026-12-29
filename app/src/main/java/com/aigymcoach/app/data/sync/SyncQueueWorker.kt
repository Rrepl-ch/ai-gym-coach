package com.aigymcoach.app.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aigymcoach.app.data.local.PendingSyncDao
import com.aigymcoach.app.data.repository.GymCoachRepository
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class SyncQueueWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    private val repository: GymCoachRepository by inject()
    private val pendingSyncDao: PendingSyncDao by inject()

    override suspend fun doWork(): Result {
        return runCatching {
            repository.flushPendingSyncQueue(force = false)
            val remainingTasks = pendingSyncDao.getAll()
            when {
                remainingTasks.isEmpty() -> Result.success()
                runAttemptCount < 5 -> Result.retry()
                else -> Result.failure()
            }
        }.getOrElse {
            if (runAttemptCount >= 3) Result.failure() else Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "ai_gym_coach_sync_queue"

        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<SyncQueueWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                request,
            )
        }
    }
}

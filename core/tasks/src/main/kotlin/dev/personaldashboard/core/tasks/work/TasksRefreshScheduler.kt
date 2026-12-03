package dev.personaldashboard.core.tasks.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

internal object TasksWork {
    const val UNIQUE_PERIODIC_NAME = "tasks-refresh"
    const val UNIQUE_MANUAL_NAME = "tasks-refresh-manual"
    const val TAG = "tasks"
    const val PERIODIC_MINUTES = 15L
}

/**
 * Owns the Tasks WorkManager entries. A single unique periodic worker keeps the
 * cadence stable across reschedules, and manual refresh enqueues a unique
 * one-time job. Both require connectivity so an offline run is not attempted.
 */
@Singleton
class TasksRefreshScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun schedulePeriodic() {
        val request = PeriodicWorkRequestBuilder<TasksRefreshWorker>(
            TasksWork.PERIODIC_MINUTES,
            TimeUnit.MINUTES,
        )
            .setConstraints(networkConstraints())
            .addTag(TasksWork.TAG)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                TasksWork.UNIQUE_PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
    }

    fun refreshNow() {
        val request = OneTimeWorkRequestBuilder<TasksRefreshWorker>()
            .setConstraints(networkConstraints())
            .addTag(TasksWork.TAG)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(TasksWork.UNIQUE_MANUAL_NAME, ExistingWorkPolicy.KEEP, request)
    }

    private fun networkConstraints(): Constraints =
        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
}

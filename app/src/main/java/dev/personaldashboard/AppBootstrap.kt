package dev.personaldashboard

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/**
 * Enqueues the one-time startup work that seeds the cache, refreshes the
 * reminder alarms and registers the weather/news cadences. The job is unique
 * with [ExistingWorkPolicy.KEEP], so a fast relaunch never stacks duplicates.
 */
object AppBootstrap {
    private const val UNIQUE_NAME = "app-bootstrap"

    fun enqueue(context: Context) {
        val request = OneTimeWorkRequestBuilder<AppBootstrapWorker>().build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(UNIQUE_NAME, ExistingWorkPolicy.KEEP, request)
    }
}

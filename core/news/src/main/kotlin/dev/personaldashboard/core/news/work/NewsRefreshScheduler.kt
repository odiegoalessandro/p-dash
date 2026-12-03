package dev.personaldashboard.core.news.work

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

internal object NewsWork {
    const val UNIQUE_PERIODIC_NAME = "news-refresh"
    const val UNIQUE_MANUAL_NAME = "news-refresh-manual"
    const val TAG = "news"
    const val INTERVAL_MINUTES = 30L
}

/**
 * Owns the news WorkManager entries: a single 30-minute periodic job kept across
 * app starts and a one-time unique job for the manual refresh. Both require a
 * connected network so a scheduled run never burns through a failed attempt.
 */
@Singleton
class NewsRefreshScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun schedule() {
        schedulePeriodic(NewsWork.INTERVAL_MINUTES)
    }

    fun schedulePeriodic(intervalMinutes: Long) {
        val request = PeriodicWorkRequestBuilder<NewsRefreshWorker>(intervalMinutes, TimeUnit.MINUTES)
            .setConstraints(networkConstraints())
            .addTag(NewsWork.TAG)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(NewsWork.UNIQUE_PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun refreshNow() {
        val request = OneTimeWorkRequestBuilder<NewsRefreshWorker>()
            .setConstraints(networkConstraints())
            .addTag(NewsWork.TAG)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(NewsWork.UNIQUE_MANUAL_NAME, ExistingWorkPolicy.KEEP, request)
    }

    private fun networkConstraints(): Constraints =
        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
}

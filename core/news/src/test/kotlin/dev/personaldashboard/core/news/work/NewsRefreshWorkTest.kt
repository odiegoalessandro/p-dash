package dev.personaldashboard.core.news.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.model.NewsSource
import dev.personaldashboard.core.news.model.NewsCategoryFeed
import dev.personaldashboard.core.news.model.NewsFailureKind
import dev.personaldashboard.core.news.model.NewsRefreshFailure
import dev.personaldashboard.core.news.model.NewsRefreshSummary
import dev.personaldashboard.core.news.model.NewsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

/**
 * Covers both halves of the news background entry point: the WorkManager
 * scheduling contract and the worker's success/retry decision. They share one
 * test WorkManager instance to avoid re-initializing it in the same sandbox.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class NewsRefreshWorkTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val workManager: WorkManager get() = WorkManager.getInstance(context)
    private val scheduler = NewsRefreshScheduler(context)

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
    }

    @After
    fun tearDown() {
        workManager.cancelAllWork().result.get()
    }

    @Test
    fun schedulingTwiceKeepsASinglePeriodicJob() {
        scheduler.schedule()
        scheduler.schedule()

        val infos = workManager.getWorkInfosForUniqueWork(NewsWork.UNIQUE_PERIODIC_NAME).get()

        assertEquals(1, infos.size)
        assertEquals(WorkInfo.State.ENQUEUED, infos.single().state)
        assertTrue(infos.single().tags.contains(NewsWork.TAG))
    }

    @Test
    fun scheduledWorkRequiresAConnectedNetwork() {
        scheduler.schedule()

        val info = workManager.getWorkInfosForUniqueWork(NewsWork.UNIQUE_PERIODIC_NAME).get().single()

        assertEquals(NetworkType.CONNECTED, info.constraints.requiredNetworkType)
    }

    @Test
    fun scheduledWorkRunsEveryThirtyMinutes() {
        scheduler.schedule()

        val info = workManager.getWorkInfosForUniqueWork(NewsWork.UNIQUE_PERIODIC_NAME).get().single()
        val interval = info.periodicityInfo?.repeatIntervalMillis

        assertEquals(TimeUnit.MINUTES.toMillis(NewsWork.INTERVAL_MINUTES), interval)
    }

    @Test
    fun manualRefreshUsesItsOwnUniqueName() {
        scheduler.refreshNow()

        val infos = workManager.getWorkInfosForUniqueWork(NewsWork.UNIQUE_MANUAL_NAME).get()

        assertEquals(1, infos.size)
        assertTrue(infos.single().tags.contains(NewsWork.TAG))
    }

    @Test
    fun aSuccessfulRefreshReturnsSuccess() = runTest {
        val result = runWorker(FakeNewsRepository(NewsRefreshSummary(8, emptyList())))

        assertTrue(result is ListenableWorker.Result.Success)
    }

    @Test
    fun aPartialFailureStillReturnsSuccess() = runTest {
        val summary = NewsRefreshSummary(
            successCount = 7,
            failures = listOf(NewsRefreshFailure("g1_tecnologia", NewsFailureKind.NOT_FOUND)),
        )

        val result = runWorker(FakeNewsRepository(summary))

        assertTrue(result is ListenableWorker.Result.Success)
    }

    @Test
    fun aTotalFailureAsksWorkManagerToRetry() = runTest {
        val summary = NewsRefreshSummary(
            successCount = 0,
            failures = listOf(NewsRefreshFailure("g1_tecnologia", NewsFailureKind.CONNECTIVITY)),
        )

        val result = runWorker(FakeNewsRepository(summary))

        assertTrue(result is ListenableWorker.Result.Retry)
    }

    @Test
    fun noConfiguredSourcesIsTreatedAsSuccess() = runTest {
        val result = runWorker(FakeNewsRepository(NewsRefreshSummary(0, emptyList())))

        assertTrue(result is ListenableWorker.Result.Success)
    }

    @Test
    fun aThrownExceptionAsksWorkManagerToRetry() = runTest {
        val result = runWorker(FakeNewsRepository(error = IllegalStateException("boom")))

        assertTrue(result is ListenableWorker.Result.Retry)
    }

    @Test
    fun everyRunReassertsThePeriodicSchedule() = runTest {
        runWorker(FakeNewsRepository(NewsRefreshSummary(1, emptyList())))

        val infos = workManager.getWorkInfosForUniqueWork(NewsWork.UNIQUE_PERIODIC_NAME).get()

        assertEquals(1, infos.size)
    }

    private suspend fun runWorker(repository: NewsRepository): ListenableWorker.Result =
        TestListenableWorkerBuilder<NewsRefreshWorker>(context)
            .setWorkerFactory(NewsWorkerFactory(repository, scheduler))
            .build()
            .doWork()

    private class NewsWorkerFactory(
        private val repository: NewsRepository,
        private val scheduler: NewsRefreshScheduler,
    ) : WorkerFactory() {
        override fun createWorker(
            appContext: Context,
            workerClassName: String,
            workerParameters: WorkerParameters,
        ): ListenableWorker? =
            if (workerClassName == NewsRefreshWorker::class.java.name) {
                NewsRefreshWorker(appContext, workerParameters, repository, scheduler)
            } else {
                null
            }
    }

    private class FakeNewsRepository(
        private val summary: NewsRefreshSummary = NewsRefreshSummary(1, emptyList()),
        private val error: Throwable? = null,
    ) : NewsRepository {
        override fun observeSources(): Flow<List<NewsSource>> = emptyFlow()

        override fun observeCategory(category: NewsCategory, limit: Int): Flow<NewsCategoryFeed> =
            emptyFlow()

        override suspend fun ensureSeeded() = Unit

        override suspend fun refresh(category: NewsCategory?): NewsRefreshSummary {
            error?.let { throw it }
            return summary
        }

        override suspend fun setSourceEnabled(sourceId: String, enabled: Boolean) = Unit
    }
}

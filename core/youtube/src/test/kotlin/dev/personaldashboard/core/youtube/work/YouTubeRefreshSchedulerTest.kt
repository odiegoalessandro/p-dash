package dev.personaldashboard.core.youtube.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.BackoffPolicy
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class YouTubeRefreshSchedulerTest {
    private lateinit var context: Context
    private lateinit var workManager: WorkManager
    private lateinit var scheduler: YouTubeRefreshScheduler

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        workManager = WorkManager.getInstance(context)
        scheduler = YouTubeRefreshScheduler(context, SchedulerClock(NOW))
    }

    @After
    fun tearDown() {
        workManager.cancelAllWork().result.get()
    }

    @Test
    fun periodicWorkIsEnqueuedOnceWithTheYouTubeTagAndAccount() {
        scheduler.schedulePeriodic(ACCOUNT)
        scheduler.schedulePeriodic(ACCOUNT)

        val infos = workManager.getWorkInfosForUniqueWork(YouTubeWork.periodicName(ACCOUNT)).get()

        assertEquals(1, infos.size)
        assertTrue(YouTubeWork.TAG in infos.single().tags)
        assertEquals(WorkInfo.State.ENQUEUED, infos.single().state)
    }

    @Test
    fun manualRefreshUsesTheManualUniqueName() {
        scheduler.refreshNow(ACCOUNT)

        val infos = workManager.getWorkInfosForUniqueWork(YouTubeWork.manualName(ACCOUNT)).get()

        assertEquals(1, infos.size)
        assertTrue(YouTubeWork.TAG in infos.single().tags)
    }

    @Test
    fun periodicRequestRunsEverySixHoursOnAnyConnection() {
        val request = scheduler.buildPeriodicRequest(ACCOUNT)

        assertEquals(TimeUnit.HOURS.toMillis(YouTubeWork.REFRESH_INTERVAL_HOURS), request.workSpec.intervalDuration)
        assertEquals(NetworkType.CONNECTED, request.workSpec.constraints.requiredNetworkType)
        assertEquals(ACCOUNT, request.workSpec.input.getString(YouTubeWork.INPUT_ACCOUNT_ID))
        assertTrue(YouTubeWork.TAG in request.tags)
    }

    @Test
    fun manualRequestBacksOffExponentiallyFromThirtySeconds() {
        val request = scheduler.buildManualRequest(ACCOUNT)

        assertEquals(BackoffPolicy.EXPONENTIAL, request.workSpec.backoffPolicy)
        assertEquals(TimeUnit.SECONDS.toMillis(YouTubeWork.BACKOFF_SECONDS), request.workSpec.backoffDelayDuration)
        assertEquals(ACCOUNT, request.workSpec.input.getString(YouTubeWork.INPUT_ACCOUNT_ID))
        assertTrue(YouTubeWork.TAG in request.tags)
    }

    @Test
    fun quotaPauseCancelsPeriodicWorkAndSchedulesAfterTheReset() {
        scheduler.schedulePeriodic(ACCOUNT)

        scheduler.scheduleAfterQuotaReset(ACCOUNT)

        val periodic = workManager.getWorkInfosForUniqueWork(YouTubeWork.periodicName(ACCOUNT)).get()
        assertTrue(periodic.all { it.state == WorkInfo.State.CANCELLED })
        val pause = workManager.getWorkInfosForUniqueWork(YouTubeWork.quotaName(ACCOUNT)).get()
        assertEquals(1, pause.size)
        assertEquals(WorkInfo.State.ENQUEUED, pause.single().state)
        assertTrue(pause.single().initialDelayMillis > 0)
        assertTrue(YouTubeWork.TAG in pause.single().tags)
    }

    @Test
    fun quotaRequestDelaysUntilTheNextPacificMidnight() {
        val request = scheduler.buildQuotaRequest(ACCOUNT)

        assertEquals(scheduler.millisUntilQuotaReset(), request.workSpec.initialDelay)
        assertEquals(ACCOUNT, request.workSpec.input.getString(YouTubeWork.INPUT_ACCOUNT_ID))
    }

    @Test
    fun millisUntilQuotaResetCountsToMidnightInLosAngeles() {
        // 2026-12-02T12:00Z is 04:00 Pacific; the next reset is 20 hours later.
        assertEquals(TimeUnit.HOURS.toMillis(20), scheduler.millisUntilQuotaReset())
    }

    private companion object {
        const val ACCOUNT = "account-1"
        val NOW: Instant = Instant.parse("2026-12-02T12:00:00Z")
    }
}

private class SchedulerClock(private val current: Instant) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = current
}

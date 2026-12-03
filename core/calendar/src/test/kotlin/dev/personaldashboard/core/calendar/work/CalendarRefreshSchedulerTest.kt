package dev.personaldashboard.core.calendar.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarRefreshSchedulerTest {
    private lateinit var workManager: WorkManager
    private lateinit var scheduler: CalendarRefreshScheduler

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        workManager = WorkManager.getInstance(context)
        scheduler = CalendarRefreshScheduler(context)
    }

    @After
    fun tearDown() {
        workManager.cancelAllWork().result.get()
    }

    @Test
    fun periodicWorkIsEnqueuedOncePerAccountWithTheCalendarTag() {
        scheduler.schedulePeriodic(ACCOUNT)
        scheduler.schedulePeriodic(ACCOUNT)

        val infos = workManager.getWorkInfosForUniqueWork(CalendarWork.periodicName(ACCOUNT)).get()

        assertEquals(1, infos.size)
        assertTrue(CalendarWork.TAG in infos.single().tags)
        assertEquals(WorkInfo.State.ENQUEUED, infos.single().state)
    }

    @Test
    fun manualRefreshUsesTheManualUniqueName() {
        scheduler.refreshNow(ACCOUNT)

        val infos = workManager.getWorkInfosForUniqueWork(CalendarWork.manualName(ACCOUNT)).get()

        assertEquals(1, infos.size)
        assertTrue(CalendarWork.TAG in infos.single().tags)
    }

    @Test
    fun differentAccountsGetDistinctUniqueWork() {
        scheduler.schedulePeriodic(ACCOUNT)
        scheduler.schedulePeriodic(OTHER_ACCOUNT)

        assertEquals(
            1,
            workManager.getWorkInfosForUniqueWork(CalendarWork.periodicName(ACCOUNT)).get().size,
        )
        assertEquals(
            1,
            workManager.getWorkInfosForUniqueWork(CalendarWork.periodicName(OTHER_ACCOUNT)).get().size,
        )
    }

    private companion object {
        const val ACCOUNT = "account-1"
        const val OTHER_ACCOUNT = "account-2"
    }
}

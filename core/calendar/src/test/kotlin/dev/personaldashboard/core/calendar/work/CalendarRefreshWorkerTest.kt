package dev.personaldashboard.core.calendar.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Data
import androidx.work.ListenableWorker
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import dev.personaldashboard.core.authentication.GoogleAccount
import dev.personaldashboard.core.authentication.InMemoryActiveAccountStore
import dev.personaldashboard.core.calendar.CalendarEventDraft
import dev.personaldashboard.core.calendar.CalendarFailure
import dev.personaldashboard.core.calendar.CalendarListResult
import dev.personaldashboard.core.calendar.CalendarRefreshOutcome
import dev.personaldashboard.core.calendar.CalendarRefreshResult
import dev.personaldashboard.core.calendar.CalendarRepository
import dev.personaldashboard.core.calendar.CalendarSyncStatus
import dev.personaldashboard.core.model.CalendarEvent
import dev.personaldashboard.core.model.SelectedCalendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarRefreshWorkerTest {
    private lateinit var context: Context
    private lateinit var workManager: WorkManager
    private lateinit var repository: FakeCalendarRepository
    private lateinit var scheduler: CalendarRefreshScheduler
    private lateinit var accountStore: InMemoryActiveAccountStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        workManager = WorkManager.getInstance(context)
        repository = FakeCalendarRepository()
        scheduler = CalendarRefreshScheduler(context)
        accountStore = InMemoryActiveAccountStore()
    }

    @After
    fun tearDown() {
        workManager.cancelAllWork().result.get()
    }

    @Test
    fun noAccountAnywhereFinishesWithoutRefreshing() = runTest {
        val result = buildWorker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(0, repository.refreshCalls)
    }

    @Test
    fun fallsBackToTheStoredAccountWhenTheInputIsMissing() = runTest {
        accountStore.save(GoogleAccount(subject = ACCOUNT))

        val result = buildWorker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(listOf(ACCOUNT), repository.refreshedAccounts)
    }

    @Test
    fun transientFailuresAskForARetry() = runTest {
        repository.result = CalendarRefreshResult(
            outcome = CalendarRefreshOutcome.PARTIAL,
            failures = listOf(CalendarFailure.ServerError(), CalendarFailure.NetworkUnavailable()),
        )

        val result = buildWorker(accountInput).doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
    }

    @Test
    fun aPermanentFailureSuppressesTheRetry() = runTest {
        repository.result = CalendarRefreshResult(
            outcome = CalendarRefreshOutcome.FAILED,
            failures = listOf(CalendarFailure.Unauthorized()),
        )

        val result = buildWorker(accountInput).doWork()

        assertEquals(ListenableWorker.Result.success(), result)
    }

    @Test
    fun mixedFailuresDoNotRetry() = runTest {
        repository.result = CalendarRefreshResult(
            outcome = CalendarRefreshOutcome.PARTIAL,
            failures = listOf(CalendarFailure.ServerError(), CalendarFailure.Forbidden()),
        )

        val result = buildWorker(accountInput).doWork()

        assertEquals(ListenableWorker.Result.success(), result)
    }

    @Test
    fun thrownFailuresAskForARetry() = runTest {
        repository.throwable = IOException("offline")

        val result = buildWorker(accountInput).doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
    }

    @Test
    fun thePeriodicScheduleIsReassertedForTheAccount() = runTest {
        buildWorker(accountInput).doWork()

        val infos = workManager.getWorkInfosForUniqueWork(CalendarWork.periodicName(ACCOUNT)).get()

        assertEquals(1, infos.size)
    }

    private fun buildWorker(inputData: Data = workDataOf()): CalendarRefreshWorker {
        val factory = object : WorkerFactory() {
            override fun createWorker(
                appContext: Context,
                workerClassName: String,
                workerParameters: WorkerParameters,
            ): ListenableWorker? =
                if (workerClassName == CalendarRefreshWorker::class.java.name) {
                    CalendarRefreshWorker(
                        appContext,
                        workerParameters,
                        repository,
                        scheduler,
                        accountStore,
                    )
                } else {
                    null
                }
        }
        return TestListenableWorkerBuilder.from(context, CalendarRefreshWorker::class.java)
            .setWorkerFactory(factory)
            .setInputData(inputData)
            .build()
    }

    private val accountInput: Data
        get() = workDataOf(CalendarWork.INPUT_ACCOUNT_ID to ACCOUNT)

    private class FakeCalendarRepository : CalendarRepository {
        var result: CalendarRefreshResult = CalendarRefreshResult(CalendarRefreshOutcome.SUCCESS)
        var throwable: Throwable? = null
        var refreshCalls = 0
        val refreshedAccounts = mutableListOf<String>()

        override fun observeSelectedCalendars(accountId: String): Flow<List<SelectedCalendar>> =
            flowOf(emptyList())

        override fun observeWindow(
            accountId: String,
            from: Instant,
            until: Instant,
        ): Flow<List<CalendarEvent>> = flowOf(emptyList())

        override fun observeSyncStatuses(accountId: String): Flow<Map<String, CalendarSyncStatus>> =
            flowOf(emptyMap())

        override suspend fun availableCalendars(accountId: String): CalendarListResult =
            CalendarListResult(emptyList())

        override suspend fun selectCalendar(accountId: String, calendarId: String, summary: String) = Unit

        override suspend fun deselectCalendar(accountId: String, calendarId: String) = Unit

        override suspend fun refresh(accountId: String): CalendarRefreshResult {
            refreshCalls++
            refreshedAccounts += accountId
            throwable?.let { throw it }
            return result
        }

        override suspend fun createEvent(
            accountId: String,
            calendarId: String,
            draft: CalendarEventDraft,
        ): CalendarEvent? = null

        override suspend fun updateEvent(
            accountId: String,
            eventId: String,
            draft: CalendarEventDraft,
        ): CalendarEvent? = null

        override suspend fun deleteEvent(accountId: String, eventId: String) = Unit
    }

    private companion object {
        const val ACCOUNT = "account-1"
    }
}

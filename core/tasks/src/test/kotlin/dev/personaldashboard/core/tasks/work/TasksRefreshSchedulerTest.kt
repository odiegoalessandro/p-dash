package dev.personaldashboard.core.tasks.work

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
class TasksRefreshSchedulerTest {
    private lateinit var workManager: WorkManager
    private lateinit var scheduler: TasksRefreshScheduler

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        workManager = WorkManager.getInstance(context)
        scheduler = TasksRefreshScheduler(context)
    }

    @After
    fun tearDown() {
        workManager.cancelAllWork().result.get()
    }

    @Test
    fun periodicWorkIsEnqueuedOnceWithTheTasksTag() {
        scheduler.schedulePeriodic()
        scheduler.schedulePeriodic()

        val infos = workManager.getWorkInfosForUniqueWork(TasksWork.UNIQUE_PERIODIC_NAME).get()

        assertEquals(1, infos.size)
        assertTrue(TasksWork.TAG in infos.single().tags)
        assertEquals(WorkInfo.State.ENQUEUED, infos.single().state)
    }

    @Test
    fun manualRefreshUsesItsOwnUniqueName() {
        scheduler.refreshNow()

        val infos = workManager.getWorkInfosForUniqueWork(TasksWork.UNIQUE_MANUAL_NAME).get()

        assertEquals(1, infos.size)
        assertTrue(TasksWork.TAG in infos.single().tags)
    }
}

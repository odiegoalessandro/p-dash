package dev.personaldashboard.core.tasks.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.personaldashboard.core.authentication.GoogleAuthSession
import dev.personaldashboard.core.tasks.TasksRefreshStatus
import dev.personaldashboard.core.tasks.repository.TasksIntegrationRepository

/**
 * Thin background entry point: re-asserts the periodic schedule, resolves the
 * active account and pulls every selected list. Only a fully successful refresh
 * (or an account with no selection) finishes the job; partial or failed runs ask
 * WorkManager to retry, and the repository leaves cached data untouched.
 */
@HiltWorker
class TasksRefreshWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: TasksIntegrationRepository,
    private val authSession: GoogleAuthSession,
    private val scheduler: TasksRefreshScheduler,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result = runCatching {
        scheduler.schedulePeriodic()
        val accountId = authSession.activeAccountSubject() ?: return Result.success()
        repository.refresh(accountId).status
    }.fold(
        onSuccess = { status -> status.toWorkerResult() },
        onFailure = { Result.retry() },
    )

    private fun TasksRefreshStatus.toWorkerResult(): Result = when (this) {
        TasksRefreshStatus.SUCCESS, TasksRefreshStatus.NO_SELECTION -> Result.success()
        TasksRefreshStatus.PARTIAL, TasksRefreshStatus.FAILED -> Result.retry()
    }
}

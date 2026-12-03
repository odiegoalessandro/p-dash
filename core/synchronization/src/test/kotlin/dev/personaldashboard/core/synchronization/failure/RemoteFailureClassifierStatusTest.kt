package dev.personaldashboard.core.synchronization.failure

import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteFailureClassifierStatusTest {
    private val classifier = RemoteFailureClassifier()

    @Test
    fun unauthorizedIsRetryable() {
        val decision = classifier.classify(
            OutboxOperationType.UPDATE,
            RemoteSyncException(401, "reauth"),
            stableClientId = false,
        )

        assertTrue(decision is FailureDecision.Retry)
        assertEquals(SyncFailureCode.UNAUTHORIZED, (decision as FailureDecision.Retry).failure.code)
    }

    @Test
    fun rateLimitAndServerErrorsAreRetryable() {
        val rateLimited = classifier.classify(
            OutboxOperationType.CREATE,
            RemoteSyncException(429, "slow down"),
            stableClientId = true,
        )
        val serverError = classifier.classify(
            OutboxOperationType.CREATE,
            RemoteSyncException(503, "unavailable"),
            stableClientId = true,
        )

        assertTrue(rateLimited is FailureDecision.Retry)
        assertEquals(SyncFailureCode.RATE_LIMITED, (rateLimited as FailureDecision.Retry).failure.code)
        assertTrue(serverError is FailureDecision.Retry)
        assertEquals(SyncFailureCode.SERVER_ERROR, (serverError as FailureDecision.Retry).failure.code)
    }

    @Test
    fun notFoundIsAcknowledgedForDeleteAndPermanentOtherwise() {
        val delete = classifier.classify(
            OutboxOperationType.DELETE,
            RemoteSyncException(404, "gone"),
            stableClientId = false,
        )
        val update = classifier.classify(
            OutboxOperationType.UPDATE,
            RemoteSyncException(404, "gone"),
            stableClientId = false,
        )

        assertTrue(delete is FailureDecision.AlreadyApplied)
        assertTrue(update is FailureDecision.Permanent)
        assertEquals(SyncFailureCode.NOT_FOUND, (update as FailureDecision.Permanent).failure.code)
    }

    @Test
    fun conflictReconcilesOnlyForStableClientIdCreates() {
        val stable = classifier.classify(
            OutboxOperationType.CREATE,
            RemoteSyncException(409, "exists"),
            stableClientId = true,
        )
        val unstable = classifier.classify(
            OutboxOperationType.CREATE,
            RemoteSyncException(409, "exists"),
            stableClientId = false,
        )

        assertTrue(stable is FailureDecision.ReconcileCreate)
        assertTrue(unstable is FailureDecision.Permanent)
    }

    @Test
    fun validationAndForbiddenArePermanent() {
        val invalid = classifier.classify(
            OutboxOperationType.UPDATE,
            RemoteSyncException(400, "invalid"),
            stableClientId = false,
        )
        val unprocessable = classifier.classify(
            OutboxOperationType.UPDATE,
            RemoteSyncException(422, "invalid"),
            stableClientId = false,
        )
        val forbidden = classifier.classify(
            OutboxOperationType.UPDATE,
            RemoteSyncException(403, "forbidden"),
            stableClientId = false,
        )

        assertEquals(SyncFailureCode.VALIDATION, (invalid as FailureDecision.Permanent).failure.code)
        assertTrue(unprocessable is FailureDecision.Permanent)
        assertEquals(SyncFailureCode.REJECTED, (forbidden as FailureDecision.Permanent).failure.code)
    }
}

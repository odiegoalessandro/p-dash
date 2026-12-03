package dev.personaldashboard.core.synchronization.failure

import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class RemoteFailureClassifierTransportTest {
    private val classifier = RemoteFailureClassifier()

    @Test
    fun transportFailureOnCreateWithoutStableIdIsAmbiguous() {
        val decision = classifier.classify(
            OutboxOperationType.CREATE,
            IOException("connection reset"),
            stableClientId = false,
        )

        assertTrue(decision is FailureDecision.ReconcileCreate)
        assertTrue((decision as FailureDecision.ReconcileCreate).failure.code == SyncFailureCode.AMBIGUOUS_CREATE)
    }

    @Test
    fun transportFailureOnUpdateIsRetryable() {
        val decision = classifier.classify(
            OutboxOperationType.UPDATE,
            IOException("connection reset"),
            stableClientId = false,
        )

        assertTrue(decision is FailureDecision.Retry)
        assertTrue((decision as FailureDecision.Retry).failure.code == SyncFailureCode.NETWORK_UNAVAILABLE)
    }

    @Test
    fun requestTimeoutOnCreateWithoutStableIdIsAmbiguous() {
        val decision = classifier.classify(
            OutboxOperationType.CREATE,
            RemoteSyncException(408, "timeout"),
            stableClientId = false,
        )

        assertTrue(decision is FailureDecision.ReconcileCreate)
        assertTrue((decision as FailureDecision.ReconcileCreate).failure.code == SyncFailureCode.AMBIGUOUS_CREATE)
    }

    @Test
    fun timeoutStatusOnCreateWithStableIdIsRetryable() {
        val decision = classifier.classify(
            OutboxOperationType.CREATE,
            RemoteSyncException(408, "timeout"),
            stableClientId = true,
        )

        assertTrue(decision is FailureDecision.Retry)
        assertTrue((decision as FailureDecision.Retry).failure.code == SyncFailureCode.TIMEOUT)
    }

    @Test
    fun unexpectedStatusIsPermanent() {
        val decision = classifier.classify(
            OutboxOperationType.UPDATE,
            RemoteSyncException(302, "redirect"),
            stableClientId = false,
        )

        assertTrue(decision is FailureDecision.Permanent)
    }

    @Test
    fun unknownThrowablePropagates() {
        assertThrows(IllegalStateException::class.java) {
            classifier.classify(
                OutboxOperationType.UPDATE,
                IllegalStateException("bug"),
                stableClientId = false,
            )
        }
    }
}

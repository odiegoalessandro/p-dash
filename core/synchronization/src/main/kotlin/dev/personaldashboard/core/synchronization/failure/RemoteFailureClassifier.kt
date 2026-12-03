package dev.personaldashboard.core.synchronization.failure

import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import java.io.IOException

/** What the processor should do with a failed operation. */
sealed interface FailureDecision {
    data class Retry(val failure: SyncFailure) : FailureDecision

    data class Permanent(val failure: SyncFailure) : FailureDecision

    /** A create may have committed remotely; look for it before doing anything. */
    data class ReconcileCreate(val failure: SyncFailure) : FailureDecision

    /** The remote effect already happened (for example, deleting a missing row). */
    data class AlreadyApplied(val failure: SyncFailure) : FailureDecision
}

/**
 * Single source of truth for mapping failures to decisions. Network failures and
 * HTTP 429/5xx/401 are retryable; 400/403/404/validation stop retrying. A create
 * that may have committed without a stable client ID is never retried blindly.
 */
class RemoteFailureClassifier {
    fun classify(
        operationType: OutboxOperationType,
        error: Throwable,
        stableClientId: Boolean,
    ): FailureDecision = when (error) {
        is RemoteSyncException -> classifyRemote(operationType, error, stableClientId)
        is IOException -> transportFailure(operationType, stableClientId, error.message)
        else -> throw error
    }

    private fun classifyRemote(
        operationType: OutboxOperationType,
        error: RemoteSyncException,
        stableClientId: Boolean,
    ): FailureDecision {
        val status = error.statusCode
        val detail = error.message ?: "remote failure"
        return when {
            status == null -> transportFailure(operationType, stableClientId, detail)
            status == HTTP_UNAUTHORIZED -> retry(SyncFailureCode.UNAUTHORIZED, detail, status)
            status == HTTP_TOO_MANY_REQUESTS -> retry(SyncFailureCode.RATE_LIMITED, detail, status)
            status in HTTP_SERVER_ERROR_RANGE -> retry(SyncFailureCode.SERVER_ERROR, detail, status)
            status == HTTP_REQUEST_TIMEOUT -> timeoutFailure(operationType, stableClientId, detail, status)
            status == HTTP_NOT_FOUND -> notFound(operationType, detail, status)
            status == HTTP_CONFLICT -> conflict(operationType, stableClientId, detail, status)
            status in VALIDATION_STATUSES -> permanent(SyncFailureCode.VALIDATION, detail, status)
            status in HTTP_CLIENT_ERROR_RANGE -> permanent(SyncFailureCode.REJECTED, detail, status)
            else -> permanent(SyncFailureCode.REJECTED, "unexpected status: $detail", status)
        }
    }

    private fun retry(code: SyncFailureCode, detail: String, status: Int): FailureDecision =
        FailureDecision.Retry(SyncFailure(code, detail, status))

    private fun permanent(code: SyncFailureCode, detail: String, status: Int): FailureDecision =
        FailureDecision.Permanent(SyncFailure(code, detail, status))

    private fun notFound(operationType: OutboxOperationType, detail: String, status: Int): FailureDecision =
        if (operationType == OutboxOperationType.DELETE) {
            FailureDecision.AlreadyApplied(SyncFailure(SyncFailureCode.NOT_FOUND, detail, status))
        } else {
            permanent(SyncFailureCode.NOT_FOUND, detail, status)
        }

    private fun conflict(
        operationType: OutboxOperationType,
        stableClientId: Boolean,
        detail: String,
        status: Int,
    ): FailureDecision =
        if (operationType == OutboxOperationType.CREATE && stableClientId) {
            FailureDecision.ReconcileCreate(SyncFailure(SyncFailureCode.DUPLICATE, detail, status))
        } else {
            permanent(SyncFailureCode.DUPLICATE, detail, status)
        }

    private fun timeoutFailure(
        operationType: OutboxOperationType,
        stableClientId: Boolean,
        detail: String,
        status: Int,
    ): FailureDecision =
        if (operationType == OutboxOperationType.CREATE && !stableClientId) {
            FailureDecision.ReconcileCreate(SyncFailure(SyncFailureCode.AMBIGUOUS_CREATE, detail, status))
        } else {
            retry(SyncFailureCode.TIMEOUT, detail, status)
        }

    private fun transportFailure(
        operationType: OutboxOperationType,
        stableClientId: Boolean,
        detail: String?,
    ): FailureDecision {
        val isUnstableCreate = operationType == OutboxOperationType.CREATE && !stableClientId
        return if (isUnstableCreate) {
            FailureDecision.ReconcileCreate(
                SyncFailure(
                    SyncFailureCode.AMBIGUOUS_CREATE,
                    detail ?: "create outcome is unknown after a transport failure",
                ),
            )
        } else {
            FailureDecision.Retry(
                SyncFailure(SyncFailureCode.NETWORK_UNAVAILABLE, detail ?: "transport failure"),
            )
        }
    }

    private companion object {
        const val HTTP_BAD_REQUEST = 400
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_NOT_FOUND = 404
        const val HTTP_REQUEST_TIMEOUT = 408
        const val HTTP_CONFLICT = 409
        const val HTTP_UNPROCESSABLE_ENTITY = 422
        const val HTTP_TOO_MANY_REQUESTS = 429
        val HTTP_CLIENT_ERROR_RANGE = 400..499
        val HTTP_SERVER_ERROR_RANGE = 500..599
        val VALIDATION_STATUSES = setOf(HTTP_BAD_REQUEST, HTTP_UNPROCESSABLE_ENTITY)
    }
}

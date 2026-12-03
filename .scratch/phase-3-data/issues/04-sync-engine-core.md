# 04 — Synchronization engine core

**What to build:** The outbox processor that executes operations against a remote port, classifies outcomes, backs off, and handles ambiguous creates correctly.

**Blocked by:** 03.

**Status:** done (2026-12-02)

- [x] Processor claims pending operations per account and updates state atomically
- [x] Transient failures (network, timeout, 429, 5xx, 401-until-reauthorised) defer with exponential backoff and a next-attempt time
- [x] Permanent failures (400/403/404 and validation errors) stop retrying and surface an actionable error
- [x] Ambiguous Tasks creates are reconciled against candidate remote entities; no blind retry of insert
- [x] Calendar creates use stable client-generated IDs
- [x] Fake-remote contract tests cover success, partial failure, duplicate prevention and restart mid-flight

**Evidence (2026-12-02)**

Implementation: new `core:synchronization` logic module (`pdash.android.library` + `pdash.logic-module`). `SyncEngine` drains one account's outbox against the entity-type-agnostic `SyncRemotePort`, claiming one operation at a time in `sequence` order and stopping at the first non-success outcome so a later operation never runs before its dependency. `RoomSyncEntityGateway` resolves/applies remote identity and tombstones for `TASK`/`TASK_LIST`; `CALENDAR_EVENT` is stubbed to a no-op local gateway until that feature lands. `RemoteFailureClassifier` maps status codes to `Retry`/`Permanent`/`ReconcileCreate`/`AlreadyApplied`; `SyncRetryPolicy` does exponential backoff (30 s × 2ⁿ, capped at 6 h). Ambiguous creates (transport failure or 408 with no stable client ID) query `findCreateCandidates` before any action: exactly one candidate adopts the remote identity, zero/multiple/failed lookup becomes a `CONFLICT` — never a blind re-insert. Deletes that 404 are acknowledged as already applied. Processor state transitions were split into `OutboxProcessorDao` so the repository-facing `OutboxOperationDao` stays within Detekt's size limits; deferrals persist the updated entity via `@Update`.

```bash
./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest
# BUILD SUCCESSFUL (432 actionable tasks)
```

| Check | Result |
|---|---|
| `SyncEngineSuccessDatabaseIntegrationTest` | 5 tests, 0 failures: create adopts remote identity and clears the operation; create→update sent in enqueue order; delete removes the local tombstone; delete of an already-gone remote entity is acknowledged; another account's operations are untouched |
| `SyncEngineFailureDatabaseIntegrationTest` | 5 tests, 0 failures: 429 defers 30 s with `RATE_LIMITED (429)`; 5xx backoff grows (attempt 2 → next attempt +90 s); 400 stops permanently with `VALIDATION (400)`; 401 defers; a failure stops the run before later operations, which resume in order |
| `SyncEngineAmbiguityDatabaseIntegrationTest` | 5 tests, 0 failures: timeout after commit reconciles to the single candidate without a duplicate; unresolved ambiguous create stays `CONFLICT` and is never re-sent; multiple candidates become a conflict naming the count; stable client ID retries with the same ID; 409 on a stable-ID create reconciles |
| `SyncEngineRestartRecoveryDatabaseIntegrationTest` | 3 tests, 0 failures: interrupted Tasks create becomes `CONFLICT` with the local title preserved; interrupted update is retried after restart; interrupted Calendar create retries with the same client ID |
| `SyncRetryPolicyTest` | 4 tests, 0 failures: 30/60/120 s progression, 6 h cap, invalid config rejected, non-positive attempt rejected |
| `RemoteFailureClassifierStatusTest` / `...TransportTest` | 5 + 6 tests, 0 failures: status-code and transport/IOException classification |
| `:core:synchronization` unit tests | 33 tests, 0 failures; `integrationTest` suite 18 tests, 0 failures |
| `:core:database` tests | 36 unit tests + 23 integration tests, 0 failures |
| Line coverage | `:core:synchronization` 268/289 = 92.7%; `:core:database` 252/259 = 97.3% — 80% gate unchanged |
| Detekt / Android Lint / `coverageVerification` / `:app` assemble + unit tests | Green |

**Acceptance**

- A timeout after a remote commit does not create a duplicate on the next run (`timeoutAfterRemoteCommitReconcilesWithoutDuplicating`).
- A 429/5xx operation is retried with increasing delay; a 400 stops permanently (`rateLimitedOperationIsDeferredWithBackoff`, `serverErrorBackoffGrowsWithEachAttempt`, `badRequestStopsPermanentlyWithAnActionableError`).
- An interrupted in-flight operation is recoverable after restart without losing user data (`interruptedUpdateIsRetriedAfterRestart`, `interruptedStableIdCreateIsRetriedWithTheSameId`, and the conservative `interruptedCreateBecomesAConflictInsteadOfBeingReinserted`).

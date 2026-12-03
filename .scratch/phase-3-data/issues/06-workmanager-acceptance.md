# 06 — WorkManager scheduling, restart recovery and phase acceptance

**What to build:** Background synchronization scheduling with Hilt, network constraints, unique work and retry policy, plus restart-recovery tests and the phase sign-off.

**Blocked by:** 05.

**Status:** done (2026-12-02)

- [x] Hilt-injected `SyncWorker` processes the outbox under a network constraint
- [x] Unique work prevents overlapping sync runs; WorkManager backoff matches the engine policy
- [x] Tests cover process-death/restart recovery of pending operations and no data loss
- [x] Full gate (quality, coverage, integration, instrumented where relevant) runs with recorded results
- [x] `IMPLEMENTATION_STATUS.md` and this tracker record the phase verdict; work stops before the integrations phase

**Acceptance**

- Pending operations created offline survive database close/reopen and are processed once connectivity returns.
- Two enqueues do not start two concurrent processors for the same account.
- The phase gate is green with real evidence, and no roadmap item 5 (network APIs/OAuth) work has started.

## Evidence

Command:

```bash
./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest --console=plain
```

Result: `BUILD SUCCESSFUL in 2m 28s` (440 actionable tasks; 215 executed, 225 up-to-date).

| Check | Real result |
|---|---|
| Worker wiring | `SyncWorker` is a `@HiltWorker` `CoroutineWorker`; requests carry `accountId` and require `NetworkType.CONNECTED`. `HiltWorkerFactory` is installed by `androidx.hilt:hilt-work` |
| Unique work | `SyncScheduler.enqueue` uses `enqueueUniqueWork(uniqueWorkName(accountId), ExistingWorkPolicy.KEEP, …)`; the test asserts a single `WorkInfo` with the first enqueue's id after two calls |
| Backoff alignment | Request uses `BackoffPolicy.EXPONENTIAL` with `retryPolicy.firstRetryDelay`; `SyncRetryPolicy` ceiling was lowered to 5 h, WorkManager's `MAX_BACKOFF_MILLIS`, so engine and worker schedules agree. `backoffMatchesTheEngineRetryPolicy` guards it |
| Retry decision | `SyncWorker` returns `Result.retry()` when the engine deferred an operation or `engine.nextDueAt(accountId)` is still in the future, else `Result.success()`; `OutboxOperationDao.nextDueAt` backs it |
| Connectivity gate | `drainsTheOutboxOnlyWhenConnectivityIsAvailable`: 0 remote calls and `ENQUEUED` before constraints, then drains to `SUCCEEDED` after `TestDriver.setAllConstraintsMet`, applying the remote id and emptying the outbox |
| Restart recovery | `recoversAnOperationInterruptedByProcessDeath` (IN_FLIGHT op reclaimed and completed) and `pendingOperationsSurviveDatabaseCloseAndReopen` (file-backed DB closed and reopened, worker drains it) |
| No data loss | `defersATransientFailureAndResumesAfterTheBackoff`: transient `IOException` leaves the operation `RETRY_WAIT`; after the backoff the worker drains it (2 remote calls, empty outbox). `aWorkerWithoutAnAccountFailsExplicitly` fails fast with no remote calls |
| Tests | `:core:synchronization` 54 unit (0 failures) + 33 integration (0 failures); `:core:database` 38 unit + 23 integration; `:app` 1 — all green |
| Coverage | `:core:synchronization` 490/529 = 92.6%; `:core:database` 281/304 = 92.4%; `:core:model` 43/43 = 100% — 80% line gate unchanged |
| Quality | Detekt (formatting + static) and Android Lint green with `abortOnError=true`, no suppressions |

The production `SyncRemotePort` binding is intentionally still an open seam: the real backend arrives with roadmap item 5, so `:app` does not depend on `:core:synchronization` yet and the production Hilt graph is unaffected. The worker/factory activation in the app is deferred to that phase together with the real client.

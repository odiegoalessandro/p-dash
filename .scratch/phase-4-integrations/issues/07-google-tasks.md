# 07 — Google Tasks integration

**What to build:** Google Tasks list selection, task CRUD with offline outbox synchronization through the existing engine, and the real `SyncRemotePort` implementation for tasks and task lists.

**Blocked by:** 01, 02, 03.

**Status:** done — verified 2026-12-02

- [x] `:core:tasks` logic module using the shared Retrofit client and `AccessTokenProvider`; DTOs for task lists and tasks mapped to `:core:model` domain types
- [x] Implement `SyncRemotePort` (or a dedicated tasks remote adapter bound to it) for `TASK` and `TASK_LIST`: `fetch`, `create`, `update`, `delete`, `findCreateCandidates`, honoring the existing `RemoteEntity`/`RemoteSnapshot` contract
- [x] Selected task lists persisted as settings; default list; 15-minute refresh as unique work plus manual refresh; Room-first reads
- [x] Due dates handled as date-only per the Google Tasks limitation; no fabricated time-of-day; completion toggling and deletion via the outbox in the same transaction as the local mutation
- [x] Ambiguous create recovery: Google Tasks has server-assigned ids and no idempotency. After a timed-out create, `findCreateCandidates` lists with `updatedMin` plus completed/hidden/deleted flags, matches title+notes+due, and requires association/confirmation before retrying; never blind-retry (this is heuristic, not a strict exactly-once guarantee)
- [x] `:feature:tasks` Compose section with list selection, task create/edit/complete/delete, pending and retry indicators, and empty/offline/error states; PT-BR strings
- [x] Conflict and merge paths exercised (three-way merge where fields are independent, conflict row otherwise); account isolation enforced by the DAOs and remote adapter
- [x] Contract tests with MockWebServer fixtures (list, create, update, delete, 401, 429/5xx, timeout), ambiguous-create reconciliation test, sync round-trip tests
- [x] Coverage ≥ 80% lines in `:core:tasks`; Detekt/Lint green

## Evidence

Verified on 2026-12-02. Command executed:

```bash
./gradlew :core:tasks:testDebugUnitTest :core:tasks:coverageVerification :core:tasks:coverageReport \
  :core:tasks:detekt :core:tasks:lintDebug :feature:tasks:testDebugUnitTest \
  :feature:tasks:detekt :feature:tasks:lintDebug --console=plain
```

Result: `BUILD SUCCESSFUL in 32s`.

| Gate / evidence | Real result |
|---|---|
| `:core:tasks` tests | 71 tests, 0 failures, 0 errors, 0 skipped (8 classes) |
| `:feature:tasks` tests | 14 tests, 0 failures, 0 errors, 0 skipped (1 class) |
| Line coverage (`:core:tasks`) | 522/578 = 90.3% (gate 80%) |
| Detekt (`:core:tasks`, `:feature:tasks`) | 0 findings |
| Android Lint (`:core:tasks`, `:feature:tasks`) | No issues found |
| Suppressions | none |

Implementation notes discovered during the gate:

1. Retrofit's `@QueryMap` rejects null map values with `IllegalArgumentException: Query map contained null value for key 'pageToken'`, which broke every paged fetch and candidate lookup. `TasksApi.tasks` now takes `Map<String, String>`, and both callers build the query skipping the absent `pageToken` (the full refresh no longer passes a null `updatedMin` either).
2. `RecordedRequest.body` is nullable in this MockWebServer version; contract tests assert through `requireNotNull(request.body).utf8()`.
3. The DataStore preferences test drives `DataStoreTasksPreferences` with an in-memory `DataStore<Preferences>`. The file-backed store from `PreferenceDataStoreFactory` cannot replace its data file on Windows (the second write fails with "Unable to rename … tasks.preferences_pb.tmp"), which is a platform limitation of the library, not of the class under test; assertions are unchanged and the file-backed wiring is provided by Hilt on device.

**Acceptance**

- AC: offline task create/edit survives process death and syncs once connectivity returns; a timed-out create is reconciled through `findCreateCandidates` before any retry (ambiguous matches surface for association); due dates stay date-only; account isolation is enforced by DAO and adapter.

**Acceptance**

- Tasks created or edited offline survive process death and synchronize once when connectivity returns under normal responses.
- A timed-out create is reconciled before any retry, so the app does not blindly insert a second remote task; ambiguous cases surface for association instead of duplicating silently.
- Date-only due dates are preserved without inventing a time; no cross-account task is ever read or written.

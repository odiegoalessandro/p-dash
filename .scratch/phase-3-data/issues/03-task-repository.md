# 03 — Offline-first task repository and use cases

**What to build:** Repository and selective use cases for local task-list/task reads and mutations, with Room as the UI's only source and outbox enqueueing in the same transaction.

**Blocked by:** 02.

**Status:** done (2026-12-02)

- [x] Repository exposes account-scoped `Flow` reads and suspend mutations
- [x] Create/edit/complete/delete work offline and enqueue the matching operation atomically
- [x] Delete uses a tombstone so an unsynced task is never silently dropped
- [x] Domain models are mapped to/from Room entities away from composables
- [x] Tests cover offline CRUD, ordering, pending counts and account isolation

**Evidence (2026-12-02)**

Implementation: `TasksRepository` (`core/database/.../repository/TasksRepository.kt`) is the account-scoped read/mutation contract; `RoomTasksRepository` observes Room only and runs every write through `LocalMutationTransaction`, mapping entities to/from domain via `EntityMappers` (no mapping in UI code). `TaskPayload`/`TaskPayloadCodec` (`.../sync/TaskPayload.kt`) serialise the exact entity snapshot into the outbox payload. `TaskUpdate` (`.../repository/TaskUpdate.kt`) is the repository's mutation input — it lives beside the repository, not in `core:model`, because it is a call parameter rather than a domain entity, and this keeps the `core:model` coverage gate honest. Outbox processing order is now the per-account monotonic `sequence` (`OutboxOperationEntity.sequence`, assigned under the write transaction by `OutboxOperationDao.nextSequence`), so operations with equal clock values keep enqueue order.

```bash
./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest
# BUILD SUCCESSFUL in 1m 39s (379 actionable tasks)
```

| Check | Result |
|---|---|
| `RoomTasksRepositoryDatabaseIntegrationTest` | 5 tests, 0 failures: create visible immediately + enqueues CREATE, append order/position, update mutates Flow + enqueues UPDATE, complete/reopen enqueues two UPDATEs, delete writes tombstone + enqueues DELETE |
| `RoomTasksRepositoryPersistenceDatabaseIntegrationTest` | 3 tests, 0 failures: recreating the repository preserves data/pending ops, another account cannot read or mutate, Hilt module provides dependencies |
| `TaskPayloadCodecTest` | 2 tests, 0 failures: round-trip preserves all fields incl. `remoteId`/`remoteVersion`, unknown future fields ignored |
| `TransactionalOutboxDatabaseIntegrationTest` | 7 tests, 0 failures; reopen test now asserts enqueue order despite deliberately out-of-order timestamps |
| `:core:database` unit tests | 36 tests, 0 failures (10 added for this ticket) |
| Line coverage | `:core:database` 252/255 = 98.8%; `:core:model` 43/43 = 100%. Remaining database lines are Kotlin synthetic/DI scaffolding (abstract Hilt module constructor, suspend state-machine edges); the 80% gate is unchanged |
| Detekt / Lint / integrationTest / `:app` assemble + unit tests | Green |
| Schema | `core/database/schemas/.../1.json` regenerated with the new `outbox_operations.sequence` column |

**Acceptance**

- With no network, create/edit/complete/delete change the observable Flow immediately and leave matching pending operations (verified by the integration tests above).
- Recreating the repository over the same database preserves both the data and the pending operations.
- No repository API can read or mutate another account's data.

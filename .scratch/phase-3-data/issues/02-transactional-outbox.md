# 02 — Transactional outbox

**What to build:** Atomic persistence of local mutations together with their outbox operations, including client-generated operation IDs, explicit states and restart survival.

**Blocked by:** 01.

**Status:** done (2026-12-02)

- [x] A single transactional boundary writes the entity change and its outbox operation
- [x] Operations carry stable client-generated IDs and explicit states (pending, in flight, retry wait, conflict, permanent failure)
- [x] Mutations roll back both rows when either write fails
- [x] Outbox rows and pending state survive database close/reopen
- [x] Tests cover atomicity, ordering and account isolation

**Evidence (2026-12-02)**

Implementation: `LocalMutationTransaction`/`MutationScope` (`core/database/.../transaction/LocalMutationTransaction.kt`) is the only sanctioned write path for syncing mutations; `OutboxWriter` (`.../outbox/OutboxWriter.kt`) stamps client-generated UUIDs and `PENDING` state, `OutboxTarget` identifies the entity per account.

```bash
./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest
# BUILD SUCCESSFUL
```

| Check | Result |
|---|---|
| `TransactionalOutboxDatabaseIntegrationTest` | 7 tests, 0 failures: atomic commit, rollback on failure after both writes, rollback on failed outbox write (FK), stable unique client IDs, close/reopen ordering (per-account monotonic `sequence`, not the client clock), cross-account isolation, all five explicit states persisted |
| `:core:database` unit tests | 26 tests, 0 failures |
| Line coverage | 152/152 = 100% (80% gate unchanged) |
| Detekt / Lint / integrationTest | Green; `*DatabaseIntegrationTest` still picked up by the root aggregate |

**Acceptance**

- Simulated failure after the entity write leaves neither the entity change nor the outbox row committed.
- Reopening the database returns the same pending operations in the original enqueue order (defended by the per-account `sequence` column so equal timestamps cannot reorder them).
- Operations from different accounts are never returned to another account's processor.

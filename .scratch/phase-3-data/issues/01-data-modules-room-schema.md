# 01 — Data modules & Room schema foundation

**What to build:** The `:core:model` and `:core:database` modules with the initial Room schema, DAOs, Hilt wiring, exported schema, and JVM database tests that make the coverage and integration gates real.

**Blocked by:** —.

**Status:** done (2026-12-02)

- [x] `:core:model` and `:core:database` are included and use the convention plugins
- [x] Room v1 schema covers accounts, task lists, tasks and outbox operations with account scoping and sync indexes
- [x] Schema is exported and destructive migration is disabled
- [x] Hilt provides the database and DAOs
- [x] JVM database tests run in `testDebugUnitTest`; `integrationTest` aggregate is non-empty
- [x] `:core:database` (and `:core:model`) meet the 80% line gate; full quality gate green

**Evidence (2026-12-02)**

```bash
./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest
# BUILD SUCCESSFUL in 1m 34s — 379 tasks
```

| Check | Result |
|---|---|
| `:core:model` unit tests | 14 tests (Account 2, TaskList 3, Task 5, SyncEnums 4), 0 failures |
| `:core:database` unit tests | 19 tests, 0 failures (`PDashDatabaseIntegrationTest` included) |
| `:core:database:integrationTest` | Runs `*DatabaseIntegrationTest`; included in root `integrationTest` |
| Line coverage (JaCoCo) | `:core:model` 43/43 = 100%; `:core:database` 120/120 = 100% of hand-written code (generated Room `_Impl` and Hilt/Dagger wiring excluded; threshold unchanged at 80%) |
| Detekt + Lint | Both modules green |
| Exported schema | `core/database/schemas/dev.personaldashboard.core.database.PDashDatabase/1.json` — version 1, tables `accounts`, `task_lists`, `tasks`, `outbox_operations`; CASCADE FKs to `accounts`; indices on `accountId`, `taskListId`, `(accountId, taskListId, position)`, `(accountId, state, nextAttemptAt)` |

**Acceptance**

- Opening the database creates all four tables; the exported schema file matches v1.
- Every DAO query is filtered by `accountId`; there is no query that can read another account's rows.
- Tests exercise insert/update/delete/observe behavior and the outbox ordering index.

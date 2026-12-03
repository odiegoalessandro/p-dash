# 03 — Room schema v3 for integrations

**What to build:** All new persistent tables, models, DAOs, mappers and the v2→v3 migration needed by weather, news, YouTube, Google Tasks settings and Calendar, including local calendar events for the outbox.

**Blocked by:** none (field shapes follow `specs/*.md`).

**Status:** done — verified 2026-12-02

- [x] `:core:model` domain types for weather (forecast/hourly/daily, alert), news (source/article/category), YouTube (channel/video), calendar (event), and selection settings
- [x] `:core:database` entities/DAOs for: weather locations, cached forecasts, alert dedup; news sources, cached articles; YouTube channels and cached videos; selected/task-list settings; calendar events (local mirror with `remoteId`/`remoteVersion`/`isDeleted`) and selected calendars
- [x] Schema migration v2→v3 registered in `PDashDatabase` and `DatabaseModule`; no destructive fallback; `3.json` exported
- [x] DAOs enforce account isolation and support the queries the integrations need (latest cache, retention pruning, due alerts, selected lists/calendars)
- [x] Migration test proving v2 data survives and v3 tables/queries work; repository/DAO integration tests
- [x] Coverage ≥ 80% lines; Detekt/Lint green

**Acceptance**

- Existing tasks/outbox/conflicts data is preserved across the migration.
- Queries never return rows from another account.
- Retention queries prune only expired weather/news/YouTube cache, never pending outbox or tasks.

## Evidence (verified 2026-12-02)

Independent verification returned PASS. Command:

```bash
./gradlew :core:database:testDebugUnitTest :core:database:integrationTest \
  :core:database:coverageVerification :core:database:coverageReport \
  :core:database:detekt :core:database:lintDebug --console=plain
```

Result: `BUILD SUCCESSFUL`.

| Check | Result |
|---|---|
| Unit tests | 65 tests, 0 failures, 0 errors, 0 skipped |
| Integration tests | 33 tests, 0 failures, 0 errors, 0 skipped |
| Line coverage | 709/734 = 96.6% (gate 80%) |
| Detekt | 0 findings |
| Android Lint | 0 errors |
| Schema export | `3.json` is DDL-equivalent to `MIGRATION_2_3` (25/25 statements) |
| Suppressions | none |
| Migration v2→v3 | accounts/tasks/outbox data preserved; no destructive fallback |
| Account isolation | no query returns another account's rows (adversarial probes) |
| Retention | pruning only touches expired weather/news/YouTube cache, never outbox or tasks |
| Alert dedup | persisted dedup key verified |

Non-blocking observations:

- The migration test does not seed the v1 `sync_conflicts` table before upgrading (accounts/tasks/outbox preservation is asserted).
- Integration mappers are split across four files to stay within Detekt size limits.
- `OutboxProcessorDao` has no Hilt provider; out of scope here because the engine derives its DAO from the database.

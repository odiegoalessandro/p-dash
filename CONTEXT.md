# PDash — Domain Context

PDash is a backendless, offline-first personal Android dashboard. `PROJECT_PLAN.md`
is the single source of truth for requirements and decisions; this file only
pins down the vocabulary used across the codebase so modules and reviews use the
same words. Architecture and constraints live in `PROJECT_PLAN.md`; current
delivery state lives in `IMPLEMENTATION_STATUS.md`.

## Core invariants

- **Room is the UI's source of truth.** Every section renders cached rows first
  and reconciles with the network afterwards; the dashboard never blocks on a
  request to open.
- **The outbox is transactional.** A local mutation and its outbox operation are
  committed in one Room transaction, so a crash cannot separate them.
- **Unsynced user data is never dropped.** Failures degrade to visible,
  actionable states (retry, conflict resolution), not silent loss.
- **Account isolation is absolute.** Every cached row and outbox operation is
  keyed by the Google account's stable `sub`; nothing leaks across accounts or
  into logs.

## Glossary

| Term | Meaning |
|---|---|
| **Account** | A signed-in Google identity, keyed by the stable `sub` claim from `userinfo` (`accountId`). Email and display name are display metadata only. |
| **Dashboard section** | One visual card in the floating dashboard: Weather, News, YouTube, Tasks, Calendar. Order and expansion are user preferences. |
| **Brief widget** | A 2×2/4×2 read-only home-screen Glance widget summarizing current weather, the next calendar event and the pending-task count from cached Room data; tapping opens the dashboard. Distinct from the 1×1 launcher widget. |
| **Integration** | An external data source (Open-Meteo, RSS feeds, YouTube Data API v3, Google Tasks, Google Calendar). |
| **Outbox operation** | A persisted pending mutation (`create`/`update`/`delete`) with a stable operation id and explicit sync state. |
| **Sync state** | Lifecycle of an outbox operation (pending, in-flight, retry-scheduled, failed-permanent, ambiguous, done). |
| **Remote identity** | The Google-side identifier and version (`remoteId`, `remoteVersion`) attached to a local entity after a successful push. |
| **Ambiguous create** | A create whose remote outcome is unknown (timeout/transport loss). Never retried blindly: reconciled by client id, or surfaced as a conflict. |
| **Stable client id** | A client-generated event id (Google Calendar) that makes a create idempotent and recoverable. |
| **Conflict** | Divergent local/remote edits. Independent fields merge automatically; the same field on both sides is surfaced for manual resolution. |
| **Tombstone** | A soft-deleted row retained so a delete can be synchronized and is not resurrected by a refresh. |
| **Freshness** | Age band of cached data: FRESH → STALE → EXPIRED, driving stale badges and suppression of expired alerts. |
| **Integration selection** | A user-chosen Google task list or calendar, scoped to one account (`accountId` + remote id + title). |
| **Refresh interval** | Best-effort WorkManager cadence: weather 30 min, news 30 min, YouTube 6 h, tasks 15 min, calendar 15 min. |
| **Notification channel** | Independent channels for weather alerts and reminders, with permission state persisted per device. |

## Phase status

Phases 1–4 (foundation, data/synchronization, integrations) are implemented and
verified locally. Phase 4 acceptance is recorded in `IMPLEMENTATION_STATUS.md`.
Roadmap item 6 (integrated tests, security review, device validation, signed APK)
was authorized by the owner on 2026-12-03 and completed locally: the instrumented
suite passes on an API 37 emulator, the full gate is green, an unsigned release
APK builds, and the security review is recorded. Signing a production APK and the
smoke test against a real Google account depend on the owner's keystore and
account.

Phase 5 (UI refresh: collapsible sections with summaries, header chrome, grouped
settings) was accepted locally on 2026-12-03. Phases 6 (incremental UI polish) and
7 (data-bearing Brief widget) were authorized by the owner on 2026-12-03; the
Phase 7 scope is the R3.02 amendment recorded in `PROJECT_PLAN.md` (version 1.1.0).

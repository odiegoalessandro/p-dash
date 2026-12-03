# 08 — Google Calendar integration

**What to build:** Google Calendar read window and approved event mutations, with a real local calendar event entity, stable client IDs, and the `RoomSyncEntityGateway` implementation that replaces the current `CALENDAR_EVENT` stub.

**Blocked by:** 01, 02, 03.

**Status:** completed (module-level; production binding lands in ticket 10)

- [x] `:core:calendar` logic module using the shared Retrofit client and `AccessTokenProvider`; DTOs and mapping to the `calendar` domain types created in ticket 03
- [x] Read window of −7 / +30 days across selected calendars; 15-minute refresh as unique work plus manual refresh; Room-first reads; offline mutations via the outbox in the same transaction
- [x] Local `CALENDAR_EVENT` entity fully implemented (remoteId/remoteVersion/isDeleted) and `RoomSyncEntityGateway` updated so remote identity and tombstones apply instead of the current no-op
- [x] `SyncRemotePort` implementation for `CALENDAR_EVENT`: fetch, create, update, delete, with client-generated ids in base32hex `[a-v0-9]` (5–1024 chars; strip UUID hyphens), and GET-by-id before retrying a timed-out create because creation-time 409 detection is not guaranteed
- [x] Scope limited to the user's own simple events (R2.06): writes require `organizer.self == true`; reject events with attendees or recurrence and events organized by others explicitly rather than silently dropping them; always `sendUpdates=none`
- [x] Selected calendars persisted as settings; per-calendar labels in the UI; events rendered with time zones correctly
- [x] `:feature:calendar` Compose section listing the window, with create/edit/delete, pending and retry indicators, and empty/offline/error states; PT-BR strings
- [x] Contract tests with MockWebServer fixtures (list window, create, update, delete, 401, 429/5xx, malformed), stable-ID dedup test, gateway tombstone test, sync round-trip tests
- [x] Coverage ≥ 80% lines in `:core:calendar`; Detekt/Lint green; this is the only ticket that edits `:core:synchronization`

**Acceptance**

- Events in the −7/+30 window render from cache offline with their timestamps and time zones.
- An event created offline synchronizes once with a stable hyphen-free base32hex ID; a timed-out create is resolved by GET-by-id before retry, and a deleted event propagates as a tombstone.
- Only the user's own simple events are writable; events with attendees, recurrence or a different organizer are rejected explicitly and never silently mangled; no cross-account read or write.

## Evidence

All commands were run from the repository root. Nothing below is predicted — each row is a command actually executed and its observed result.

| Gate | Command | Observed result |
| --- | --- | --- |
| `:core:calendar` unit tests | `./gradlew :core:calendar:testDebugUnitTest …` | `BUILD SUCCESSFUL in 16s`; 108 tests, 0 failures (JUnit XML `core/calendar/build/test-results/testDebugUnitTest`) |
| `:core:calendar` coverage | `./gradlew :core:calendar:coverageVerification :core:calendar:coverageReport` | Task passed; JaCoCo total `LINE missed=61 covered=789` → **92.8%** (≥ 80% gate) |
| `:core:calendar` static analysis | `./gradlew :core:calendar:detekt :core:calendar:lintDebug` | Both `BUILD SUCCESSFUL`; no suppressions, `build.maxIssues: 0` unchanged |
| `:feature:calendar` unit tests | `./gradlew :feature:calendar:testDebugUnitTest …` | 7 tests, 0 failures |
| `:feature:calendar` static analysis | `./gradlew :feature:calendar:detekt :feature:calendar:lintDebug` | Both passed; the `NonObservableLocale` compose lint error found in gate 4 was fixed with `LocalLocale.current.platformLocale` |
| `:core:synchronization` (gateway change) | `./gradlew :core:synchronization:testDebugUnitTest :core:synchronization:coverageVerification :core:synchronization:detekt :core:synchronization:lintDebug` | `BUILD SUCCESSFUL in 45s`; 58 tests, 0 failures; JaCoCo `LINE missed=39 covered=490` → **92.6%** |

Test inventory added by this ticket:

- `CalendarApiContractTest` — MockWebServer fixtures for list window, insert (client id + `useDefault:false`), patch (`If-Match`, cleared description), delete (`If-Match`, `sendUpdates=none`), 401, 403/quota, 429, 5xx, malformed JSON.
- `CalendarSyncRemoteAdapterTest` — GET-before-create dedup, timed-out create recovery, 409 winner read, explicit reminders, fetch cancelled→null, calendar resolution for mismatched local/remote ids, writability rejection, delete no-op/404/410, create-candidate direct id + window.
- `RoomCalendarRepositoryDatabaseIntegrationTest` — outbox committed in the same transaction, refresh protects unsynced rows, tombstone round trip.
- `RoomSyncEntityGatewayCalendarDatabaseIntegrationTest` (in `:core:synchronization`) — remote identity, merged payload, remote tombstone, local delete.
- `CalendarRefreshWorkerTest`, `CalendarRefreshSchedulerTest`, `CalendarEventIdsTest`, `CalendarEventDraftTest`, `CalendarErrorMapperTest`, `CalendarDtoMappersTest`, `CalendarRemoteReaderTest`, `CalendarSyncStatusMapperTest`, and the feature `CalendarWindowMapperTest`.

## Fixes made while closing the gate

- `EventRemindersBody.useDefault` is annotated `@EncodeDefault`; without it `encodeDefaults=false` omitted `useDefault:false` and Google would fall back to the calendar's default reminders.
- The API contract tests were updated for the `Response<T>`-returning Retrofit surface: non-2xx now asserts `!response.isSuccessful` and maps `HttpException(response)` instead of expecting a thrown exception.
- Sync-adapter fixtures use a valid base32hex client id (`evt01`, ≥ 5 chars) so `CalendarEventIds.normalize` exercises the real path instead of falling back to a random id.
- The zone test now uses an explicit one-hour `endAt` so the expected `23:00 – 00:00` label is honest.

## Coordinator gaps (ticket 10)

- `CalendarSyncRemoteAdapter` is intentionally not bound to `SyncRemotePort`: ticket 10 composes the task and calendar ports behind one dispatcher.
- `CalendarRefreshWorker` must be registered through the `@HiltWorker` factory in `:app` and its periodic work enqueued on login.
- `:app` navigation and the dashboard section for `:feature:calendar` are wired in ticket 10.

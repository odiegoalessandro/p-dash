# 09 — Notifications and reminders

**What to build:** Separate notification channels for weather alerts and reminders, runtime notification permission handling, optional exact alarms with inexact fallback, boot reschedule, and deduplication.

**Blocked by:** 04, 08.

**Status:** done — verified 2026-12-02

- [x] `:core:notifications` logic module with two independent channels created idempotently at startup: `weather_alerts` (IMPORTANCE_DEFAULT, no heads-up) and `reminders` (IMPORTANCE_HIGH); PT-BR names/descriptions, with the weather channel stating it is model-derived and not an official Defesa Civil alert
- [x] `POST_NOTIFICATIONS` runtime request on API 33+ at the point the user enables alerts/reminders; API 29–32 needs no runtime request but still checks `areNotificationsEnabled()`. Denial is persisted/surfaced and the app keeps working; deep-link to app notification settings after permanent denial
- [x] Weather alert posting fed by the ticket 04 evaluator: dedup key `(locationId, alertType, forecastWindowBucket)` persisted across restarts, suppressed when the forecast exceeds the approved max age, `setOnlyAlertOnce(true)`, stable `(tag, id)`; never `cancelAll()` (would clear reminders)
- [x] Reminder scheduling for calendar/task due times: preferred `setExactAndAllowWhileIdle` gated by `AlarmManager.canScheduleExactAlarms()` on API 31+, falling back to `setWindow`/`setAndAllowWhileIdle` when unavailable; declare `SCHEDULE_EXACT_ALARM` (not `USE_EXACT_ALARM`, which is auto-granted and Play-restricted); never assume exact alarms
- [x] Dedup must live in the `PendingIntent` identity, not extras: stable key in the Intent data URI (e.g. `pdash://reminder/{accountId}/{eventId}/{offset}`) plus `FLAG_IMMUTABLE`; re-setting the same PendingIntent replaces the alarm idempotently
- [x] Reschedule pending reminders on `BOOT_COMPLETED`, `ACTION_MY_PACKAGE_REPLACED`, `TIMEZONE_CHANGED`/`TIME_SET` and on every app start/sync (force-stop and exact-alarm revocation silently drop alarms); re-read Room before notifying
- [x] Persist notification records so a restarted process does not re-fire reminders or alerts already delivered; receivers short-lived, tap uses `PendingIntent.getActivity`
- [x] Unit/Robolectric tests for permission denial, exact→inexact fallback, dedup, stale suppression, and boot reschedule; no dependency on live services
- [x] Coverage ≥ 80% lines in `:core:notifications`; Detekt/Lint green

## Evidence

Verified on 2026-12-02. Command executed:

```bash
./gradlew :core:notifications:testDebugUnitTest :core:notifications:coverageVerification \
  :core:notifications:coverageReport :core:notifications:detekt :core:notifications:lintDebug --console=plain
```

Result: `BUILD SUCCESSFUL in 18s`.

| Gate / evidence | Real result |
|---|---|
| `:core:notifications` tests | 37 tests, 0 failures, 0 errors, 0 skipped (9 classes) |
| Line coverage (`:core:notifications`) | 219/252 = 86.9% (gate 80%) |
| Detekt (`:core:notifications`) | 0 findings |
| Android Lint (`:core:notifications`) | No issues found |
| Suppressions | none |

Test classes: `NotificationChannelsTest` (2), `NotificationStoreTest` (3), `NotificationModuleTest` (1), `NotificationPermissionManagerTest` (4), `ReminderDeliveryTest` (6), `ReminderSchedulerTest` (7), `RescheduleReceiverTest` (4), `SystemReminderAlarmSchedulerTest` (3), `WeatherAlertNotifierTest` (7).

Implementation notes discovered during the gate:

1. Lint `MissingPermission` rejected `notify` in both channels; the project rule forbids suppression and custom-gate abstractions are invisible to lint. Both channels now post through `PermissionedNotificationPoster`, one object that checks `POST_NOTIFICATIONS` in the same method as `notify` and returns whether the post happened. Delivery state is persisted only after a successful post, so a revocation between the up-front gate check and the post cannot silently consume an alert or reminder.
2. `NotificationPermissionManager` exposed a real state bug: a denial where `shouldShowRationale` is true (the permission can still be requested again) did not clear the persisted permanent-denial flag. `recordPermissionResult` now always writes the computed value (`isRuntimePermissionRequired() && !shouldShowRationale`), so the UI only deep-links to settings when the request can no longer be shown.
3. Lint `AnnotateVersionCheck`/`InlinedApi`: the SDK helper is annotated `@ChecksSdkIntAtLeast(api = TIRAMISU)` and the permission constant is guarded by an explicit `SDK_INT >= 33` check in the same expression.
4. `Intent.removeExtra` returns `void` in the SDK; the missing-extra test builds its negative case with `.apply { removeExtra(...) }` instead of chaining.
5. Detekt thresholds: `ReminderDelivery.deliver` was restructured to a single guard plus a `takeIf` (the original four-part condition hit `ComplexCondition`, and adding early returns hit `ReturnCount`).
6. Robolectric denies `POST_NOTIFICATIONS` by default even on `@Config(sdk = [35])`; posting tests grant it in `@Before`, which models the real precondition without weakening any assertion. The denial tests keep the permission blocked (or the gate closed) and assert that nothing is posted and nothing is marked.
7. The Compose request flow (launching the runtime dialog when the user enables alerts/reminders) is hosted by `:feature:settings` in ticket 10; this module owns the permission state, the gate, the settings intent and the permanent-denial persistence that flow consumes.

**Acceptance**

- A weather alert fires at most once per dedup key and never for a stale forecast (age beyond the approved evaluator limit).
- With exact-alarm permission missing or revoked, reminders still fire with an inexact window instead of failing silently; alarms are reconciled on app start because revocation deletes them without a broadcast.
- After a device restart, package update or timezone change, pending reminders are rescheduled; denied notification permission is handled without crash, and a later grant does not replay stale alerts.

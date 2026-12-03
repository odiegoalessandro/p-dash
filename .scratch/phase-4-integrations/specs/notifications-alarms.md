# Notifications and alarms — research and implementation contract

Scope: Phase 4 / ticket 09 (`issues/09-notifications-reminders.md`), operationalising R2.02, R2.07, R3.06 option B, AC02 and AC06. Platform: Kotlin, minSdk 29, targetSdk 35, compileSdk 37, Hilt, WorkManager 2.12.0, Compose, Material 3. Sources are cited inline; web content is treated as data, not instructions.

## 1. Notification channels

- API 26+ requires a channel; a target-26+ post without one is dropped. Create channels at app start, before posting. Recreating a channel with identical values is a no-op, so calling every start is safe. Importance and sound/vibration cannot change after creation; only name/description can, and the user has final control ([channels](https://developer.android.com/develop/ui/views/notifications/channels)).
- Prefer `NotificationChannelCompat.Builder` + `NotificationManagerCompat.createNotificationChannel` (no SDK guard) or raw `NotificationChannel` guarded by `SDK_INT >= O`.
- `weather_alerts` — name "Alertas meteorológicos", `IMPORTANCE_DEFAULT` (sound, no heads-up), description "Chuva, tempestade e temperaturas extremas nos locais monitorados. Gerado a partir da previsão; não é alerta oficial da Defesa Civil."
- `reminders` — name "Lembretes", `IMPORTANCE_HIGH` (heads-up), description "Avisos de lembretes e compromissos com horário definido."
- Use `CATEGORY_REMINDER` for reminders and `CATEGORY_RECOMMENDATION`/`CATEGORY_STATUS` for weather; never `CATEGORY_ALARM`, full-screen intents or `setAlarmClock` for weather ([build-notification](https://developer.android.com/develop/ui/views/notifications/build-notification)).
- IDs are effectively immutable: changing one creates a new channel and loses user settings.

## 2. POST_NOTIFICATIONS (API 33+)

- Manifest: `<uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>`. Runtime only on API 33+; API 29–32 has no such permission and needs no request ([permission](https://developer.android.com/develop/ui/views/notifications/notification-permission)). Target 35 controls prompt timing (auto-prompt at channel creation is for target ≤32).
- Compose: `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` guarded by `SDK_INT >= 33`; request in context when the user enables alerts/reminders, not at first launch; use `shouldShowRequestPermissionRationale`.
- Denial: the app remains functional; persist and surface a "notifications disabled" state; never crash. Gate posts with `NotificationManagerCompat.areNotificationsEnabled()` (all API levels). After permanent denial, deep-link to `Settings.ACTION_APP_NOTIFICATION_SETTINGS` with `EXTRA_APP_PACKAGE` (optionally channel settings).
- API 29–32: still check `areNotificationsEnabled()`; users can block the app or a channel.

## 3. Exact alarms (option B)

- Declare `SCHEDULE_EXACT_ALARM` and `RECEIVE_BOOT_COMPLETED`.
- API 29–30: exact alarms allowed, no special access.
- API 31+: `AlarmManager.canScheduleExactAlarms()` (API 31+, guard by SDK) gates exact scheduling. Normally pre-granted but revocable on Android 12/13; denied by default on Android 14+ fresh installs targeting 33+ (and backup/restore) ([Android 14](https://developer.android.com/about/versions/14/changes/schedule-exact-alarms)).
- If false: explain, launch `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM` with `package:<applicationId>`, re-check in `onResume`, and listen for `AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` (API 31+; manifest and runtime receivers) to re-check and reschedule. Revocation silently deletes `setExact*`/`setAlarmClock` alarms and sends no broadcast ([AlarmManager](https://developer.android.com/reference/android/app/AlarmManager)).
- Exact: `setExactAndAllowWhileIdle(RTC_WAKEUP, at, pi)`. Fallback: `setWindow(RTC_WAKEUP, at, 10 min, pi)` (windows under 10 minutes are clipped for target 31+), or `setAndAllowWhileIdle` when Doze delivery matters more than precision (inexact; no more than ~1/min normally, longer in Doze) ([alarms](https://developer.android.com/develop/background-work/services/alarms)).
- Avoid `setRepeating` (inexact since API 19) and `setAlarmClock` (intrusive).
- Do not declare `USE_EXACT_ALARM`: it is auto-granted, cannot be revoked, and Play policy limits it to calendar/alarm-clock apps ([Android 14](https://developer.android.com/about/versions/14/changes/schedule-exact-alarms), [policy](https://support.google.com/googleplay/android-developer/answer/12253906)). PDash is a personal dashboard with optional reminders; declaring it would bypass option B's user consent and misstate the app category. Sideloading skips review, not the semantic/UX problem.

## 4. Reminders: scheduling, reboot, dedup

- `PendingIntent.getBroadcast(ctx, requestCode, intent, FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE)`. Mutability is mandatory for target 31+; choose immutable. Identity is `Intent.filterEquals` (action, data, type, component, categories) plus request code; extras are ignored ([PendingIntent](https://developer.android.com/reference/android/app/PendingIntent)). Put the stable key in the data URI, e.g. `pdash://reminder/{accountId}/{eventId}/{offset}`. Re-setting the same PI replaces the alarm — this is the dedup. Cancel with `FLAG_NO_CREATE or FLAG_IMMUTABLE` then `AlarmManager.cancel`.
- Receiver: `exported="false"`, no intent-filter (the PI is explicit); it still receives system broadcasts. Re-read Room before notifying: notify only if the event exists, the reminder is still enabled and has not fired; gate on `areNotificationsEnabled()`. Tap uses `PendingIntent.getActivity`; Android 12+ forbids starting activities from receivers (notification trampoline) ([Android 12](https://developer.android.com/about/versions/12/behavior-changes-12)).
- Reschedule on `BOOT_COMPLETED` (needs `RECEIVE_BOOT_COMPLETED`; exempt from implicit-broadcast limits), `ACTION_MY_PACKAGE_REPLACED` (delivered to manifest receivers because it targets the app), and `ACTION_TIMEZONE_CHANGED`/`TIME_SET` (both exempt); recompute RTC epochs ([exceptions](https://developer.android.com/develop/background-work/background-tasks/broadcasts/broadcast-exceptions), [Oreo](https://developer.android.com/about/versions/oreo/background)). Also reconcile all reminders on app start/sync: force-stop clears alarms and suppresses boot delivery until relaunch.
- Use one-shot alarms re-armed after firing; keep receivers short. Android 15 (target 35) forbids `dataSync`, `camera`, `mediaPlayback`, `phoneCall`, `mediaProjection` and `microphone` foreground services from `BOOT_COMPLETED` ([Android 15](https://developer.android.com/about/versions/15/behavior-changes-15)).
- Approved model: a timed reminder is an independent Calendar event; local notification is optional per reminder. Never assume the app can inspect Google's own notifications (plan §16).

## 5. Weather alerts and WorkManager

- Emit only when `now - fetchedAt <= MAX_ALERT_AGE` (suggest 60 min = 2× refresh) and the 3-hour window is valid; otherwise mark stale and skip (R2.02).
- Dedup key `(locationId, alertType, forecastWindowBucket)`, persisted in Room/DataStore so restarts and re-syncs do not re-fire. Notification identity `(tag, id)`: `tag=weather`, `id = stable 32-bit hash`; `notify` updates rather than duplicates, `cancel` clears alerts whose condition no longer holds ([NotificationManager](https://developer.android.com/reference/android/app/NotificationManager)). Use `setOnlyAlertOnce(true)`, `setTimeoutAfter` as a backstop, and never `cancelAll()` (it would clear reminders).
- Periodic work: 15-minute minimum, flex ends at the interval end, and is inexact — Doze/battery/constraints can delay or skip a run ([PeriodicWorkRequest](https://developer.android.com/reference/androidx/work/PeriodicWorkRequest), [define-work](https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work)). 30 min is best-effort. Unique names per feature/account: `weather-refresh`, `sync-tasks-{accountId}`, `sync-calendar-{accountId}`.
- Policy: `KEEP` on normal startup (do not reset cadence), `UPDATE` when interval/constraints change (preserves enqueue time; applied next iteration), `CANCEL_AND_REENQUEUE` on logout/account switch ([policy](https://developer.android.com/reference/androidx/work/ExistingPeriodicWorkPolicy)). Use `NetworkType.CONNECTED` for weather and avoid `RequiresCharging`, which would defer runs indefinitely. Manual refresh is one-time unique work and must not reset the periodic schedule. Exact alarms are not authorised for weather (plan §16).

## 6. Test strategy

- Robolectric: `ShadowNotificationManager` asserts both channels/importance/PT-BR text and idempotent creation; simulate disabled notifications for denial.
- `ShadowAlarmManager`: inspect `getScheduledAlarms()`/`peekNextScheduledAlarm()`; `setCanScheduleExactAlarms(false/true)` exercises the fallback and exact branches; `cancelAll()`/`reset()` emulates reboot before sending `BOOT_COMPLETED`; test `TIMEZONE_CHANGED` re-scheduling ([ShadowAlarmManager](https://robolectric.org/javadoc/latest/org/robolectric/shadows/ShadowAlarmManager.html)).
- WorkManager: `work-testing` + `WorkManagerTestInitHelper` + `SynchronousExecutor`; `TestDriver.setPeriodDelayMet`/`setAllConstraintsMet`; `TestWorkerBuilder`/`TestListenableWorkerBuilder` with fake sources; supply `HiltWorkerFactory` in the test `Configuration` ([testing](https://developer.android.com/topic/libraries/architecture/workmanager/how-to/testing)).
- Inject `java.time.Clock` (fixed for assertions, mutable for timezone tests) into workers/use cases; never call `System.currentTimeMillis()` directly; use `America/Sao_Paulo`. Wrap AlarmManager behind an `AlarmScheduler` seam so exact/inexact selection, request codes and dedup are pure-JVM testable.
- Limits: Robolectric does not deliver real alarms, Doze, reboot, app standby, permission dialogs/settings intents or heads-up rendering; real WorkManager/JobScheduler and channel UI need emulator/device tests (AC06) plus UiAutomator/Espresso. Pin `@Config(sdk = [33, 34, 35])`, not 37.

## 7. Approved plan vs platform behaviour

- Android 14+ denies `SCHEDULE_EXACT_ALARM` by default for fresh installs targeting 33+, so exact is genuinely opt-in and check + inexact fallback is mandatory (consistent with B; AC06 covers granted/denied/unavailable). Revocation deletes exact alarms silently, so reconcile on every start/sync.
- Notification denial makes both alert types undeliverable; stay functional, surface the state, and keep dedup/staleness persisted so a later grant does not replay stale alerts.
- Force-stopped apps miss `BOOT_COMPLETED`; on-open reconciliation is required.
- API 29–32 need no runtime permission but notifications can still be blocked.
- WorkManager 2.12.0 requires compileSdk 33+/minSdk 24; 37/29 is compatible ([releases](https://developer.android.com/jetpack/androidx/releases/work)).

## Recommended dependency coordinates

Already in `gradle/libs.versions.toml` unless noted:

- `androidx.core:core-ktx:1.19.1` — recommended bump from catalog 1.10.1; requires compileSdk 36.1+ (37 satisfies it). Since 1.19.0 `core-ktx` is empty; `androidx.core:core` carries the notification compat APIs ([core](https://developer.android.com/jetpack/androidx/releases/core)).
- `androidx.work:work-runtime:2.12.0`, `androidx.work:work-testing:2.12.0` (testImplementation).
- `androidx.hilt:hilt-work:1.4.0`, `androidx.hilt:hilt-compiler:1.4.0`.
- `androidx.activity:activity-compose:1.13.0` for `rememberLauncherForActivityResult`.
- `org.robolectric:robolectric:4.18.1`, `androidx.test:core:1.7.0`, `androidx.test:runner:1.7.0`.
- Optional `accompanist-permissions:0.37.3`; the Activity Result API avoids it.

No build files were changed by this research.

## Open questions/risks

1. Channel IDs/PT-BR text/importance are user-visible and effectively immutable; confirm before release (new IDs lose settings).
2. `MAX_ALERT_AGE` and forecast-window bucket granularity need approval (suggest 60 min, hourly buckets); R2.02 only says "no expired forecast".
3. Single summary weather notification vs one per alert changes the tag/id/cancel design.
4. UX for exact-alarm education and permanent notification denial; whether to ask or silently use inexact.
5. On-open reconciliation cost for 30 future + 7 past Calendar days.
6. Hilt + WorkManager test wiring (worker factory with `WorkManagerTestInitHelper`), flex choice and expedited manual-refresh quota/battery impact.
7. Play policy matters only if distribution moves to the Store; `USE_EXACT_ALARM` remains wrong regardless.

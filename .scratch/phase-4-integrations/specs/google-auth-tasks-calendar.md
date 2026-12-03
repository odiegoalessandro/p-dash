# Google auth, Tasks v1 and Calendar v3 — API research

Research only; no app/build changes. Sources are Google first-party docs, accessed 2026-12-02. Operationalises R2.05–R2.07, R2.09, R3.04–R3.05, AC05, AC08.

## 1. AuthorizationClient (Play services)

- Artifact: `com.google.android.gms:play-services-auth:22.0.0` (released 2026-08-26; latest stable). 22.0.0 "Removed the APIs related to Google Sign-in"; `AuthorizationClient` itself is **not** deprecated and remains Google's recommended path for *authorization* (authentication is Credential Manager). See <https://developer.android.com/identity/authorization> and release notes <https://developers.google.com/android/guides/releases>.
- Capture flow: `Identity.getAuthorizationClient(activity).authorize(AuthorizationRequest.builder().setRequestedScopes(scopes).setAccount(account).setPrompt(Prompt.SELECT_ACCOUNT or Prompt.CONSENT).build())`.
  - `AuthorizationResult.hasResolution()==true` → launch `result.pendingIntent` via `ActivityResultContracts.StartIntentSenderForResult`, then `getAuthorizationResultFromIntent(intent)`.
  - Otherwise `result.accessToken` (≈1 h lifetime), `result.grantedScopes`.
  - There is **no `PromptApproveScopes` API**. The equivalent is `authorize()` with the scopes for the action plus `hasResolution()` handling.
- Incremental: call `authorize()` only when a feature needs its scopes; already-granted scopes are retained and skipped (`setOptOutIncludingGrantedScopes(false)` is the default). `Prompt.CONSENT` forces re-consent; `Prompt.SELECT_ACCOUNT` forces the account picker.
- Invalid token: `clearToken(ClearTokenRequest.builder().setToken(t).build())`.
- Logout: `revokeAccess(RevokeAccessRequest.builder().setAccount(a).setScopes(scopes).build())`. Documented caveat: it revokes **all** scopes for the app and clears cached tokens.
- **Account identity gap:** `AuthorizationResult` contains no email/account. Request `openid` + `email` scopes and call `GET https://www.googleapis.com/oauth2/v3/userinfo` with `Authorization: Bearer <token>`; key data by the stable `sub` claim.

## 2. Minimal scopes

| Feature | Scope | Notes |
|---|---|---|
| Tasks read+write | `https://www.googleapis.com/auth/tasks` | Single scope; no write-only variant |
| Tasks read-only | `https://www.googleapis.com/auth/tasks.readonly` | If writes are disabled |
| Calendar list | `https://www.googleapis.com/auth/calendar.calendarlist.readonly` | Required for `calendarList.list` |
| Calendar events read+write | `https://www.googleapis.com/auth/calendar.events` | "View and edit events on all your calendars" |
| Identity | `openid`, `email` | Basic identity scopes; required for `/userinfo` |

Request Tasks scopes when the Tasks section is enabled and Calendar scopes when the Calendar section is enabled (two authorize calls, incremental). Granularity is per-scope/account-wide, not per-calendar; enforce the user's selected-calendar filter locally. Official docs do not publish per-scope sensitivity tiers (the marker is in Cloud Console); treat Calendar event scopes as sensitive and require OAuth verification for public distribution.

## 3. Google Tasks v1 REST

Base `https://tasks.googleapis.com/tasks/v1`; auth `Authorization: Bearer`.

| Op | Request | Response |
|---|---|---|
| tasklists.list | `GET /users/@me/lists?maxResults=1000` | `{kind:"tasks#taskLists", etag, nextPageToken, items:[{id,title,updated,etag}]}` |
| tasks.list | `GET /lists/{tasklist}/tasks?maxResults=100&showCompleted=true&showHidden=true&showDeleted=true&updatedMin=<RFC3339>&pageToken=` | `{kind:"tasks#tasks", etag, nextPageToken, items:[Task]}` |
| tasks.get | `GET /lists/{tasklist}/tasks/{task}` | `Task` |
| tasks.insert | `POST /lists/{tasklist}/tasks` body `Task` | `Task` |
| tasks.patch | `PATCH /lists/{tasklist}/tasks/{task}` partial `Task` | `Task` |
| tasks.update | `PUT /lists/{tasklist}/tasks/{task}` full `Task` | `Task` |
| tasks.delete | `DELETE /lists/{tasklist}/tasks/{task}` | empty (204); permanent |

`Task`: `{id, etag, title, notes, status:"needsAction"|"completed", due, completed, deleted, hidden, updated, parent, position, links[], webViewLink}`. Output-only: `updated`, `selfLink`, `parent`, `position`, `links`, `webViewLink`; `hidden` read-only. `title` ≤1024, `notes` ≤8192 chars.

- `due` is RFC3339 but **date-only**; time is discarded and cannot be read/written. Send `YYYY-MM-DDT00:00:00.000Z`; store the local date separately to avoid timezone drift.
- `completed` is RFC3339 when complete and omitted otherwise; reopen with `status:"needsAction"`.
- `deleted`: use delete; to observe deletions list with `showDeleted=true`. For assigned tasks `deleted` is read-only.
- `id` is **server-assigned**: insert documents no client-ID input, duplicate rules or idempotency. No conditional requests/If-Match are documented; `etag`/`updated` are comparison snapshots only.
- Pagination: `maxResults` default 20, max 100; follow `nextPageToken`. Limits: 20,000 non-hidden tasks/list, 100,000 total.
- **Not exactly-once:** a timeout may follow a committed insert. Never blind-retry. On ambiguity call `tasks.list` with `updatedMin` around the attempt (`showCompleted/showHidden/showDeleted=true`), match `title`+`notes`+`due`, and require user confirmation/association before persisting the remote id; otherwise insert once. This is heuristic, not a guarantee.
- Errors: standard Google envelope `{error:{code,message,status,errors:[{reason,...}]}}`. 401 `authError` → re-auth; 403 `rateLimitExceeded`/`userRateLimitExceeded`/`quotaExceeded` → exponential backoff (403 is not an auth failure); 404 `notFound` → treat as gone; 429 → backoff; 5xx → backoff. Quota: 50,000 queries/day/project courtesy limit; no published per-minute/per-method units (<https://developers.google.com/workspace/tasks/limits>).

## 4. Google Calendar v3 REST

Base `https://www.googleapis.com/calendar/v3`.

| Op | Request |
|---|---|
| calendarList.list | `GET /users/me/calendarList?maxResults=250&minAccessRole=reader` → `{kind:"calendar#calendarList", etag, nextPageToken, nextSyncToken, items:[{id,summary,accessRole,primary,selected,timeZone,backgroundColor,deleted,hidden}]}` (default 100, max 250) |
| events.list | `GET /calendars/{calendarId}/events?timeMin=&timeMax=&singleEvents=true&orderBy=startTime&maxResults=250&showDeleted=false` → `{kind:"calendar#events", summary, timeZone, updated, items:[Event], nextPageToken, nextSyncToken}` (default 250, max 2500) |
| events.get | `GET /calendars/{calendarId}/events/{eventId}?timeZone=America/Sao_Paulo` → `Event` |
| events.insert | `POST /calendars/{calendarId}/events?sendUpdates=none` body `Event` → `Event` |
| events.patch | `PATCH /calendars/{calendarId}/events/{eventId}?sendUpdates=none` partial `Event` → `Event`; costs 3 quota units |
| events.delete | `DELETE /calendars/{calendarId}/events/{eventId}?sendUpdates=none` → empty |

- Window: `timeMin` is exclusive on event **end**, `timeMax` exclusive on event **start**. Use `now−7d … now+30d` with `singleEvents=true`; recurring masters are replaced by instances. Use `nextSyncToken` for incremental sync; `410 fullSyncRequired` → wipe + full resync.
- Client event `id`: base32hex `[a-v0-9]`, 5–1024 chars, unique per calendar; RFC4122 UUID recommended. Standard UUIDs contain `-`, so use `UUID.randomUUID().toString().replace("-","")` (32 chars, valid). Duplicate yields `409 duplicate` per the errors guide, **but** insert docs warn collisions may not be detected at creation — so after a timeout, `GET .../{id}` first; if present treat as created, else retry same id.
- Minimal timed event: `{id, summary, description, start:{dateTime:"2026-12-02T09:00:00-03:00",timeZone:"America/Sao_Paulo"}, end:{...}, reminders:{useDefault:false,overrides:[{method:"popup",minutes:10}]}, sequence:0}`. `start`/`end` required; RFC3339 `dateTime` needs an offset unless `timeZone` is set (IANA). `kind`, `etag`, `htmlLink`, `created`, `updated`, `creator` are output-only; `organizer` read-only except import. `sequence` is the iCal sequence number.
- Restrictions: omit `attendees`, `recurrence`, `conferenceData`; always `sendUpdates=none`. For writes require `organizer.self==true` and reject/read-only any event with `attendees` or `recurrence`. `etag`+`If-Match` enables optimistic concurrency (`412 conditionNotMet` → re-fetch/merge); `updated` is the merge baseline.
- Errors: 401 `authError` → re-auth; 403 `userRateLimitExceeded`/`rateLimitExceeded`/`quotaExceeded`; 404/410; 409 `duplicate`/`conflict`; 410 `fullSyncRequired`; 412 `conditionNotMet`; 429; 500 `backendError`. Retry with jittered exponential backoff on 403 rate-limit/429/500; never blind-retry 4xx (<https://developers.google.com/calendar/api/guides/errors>).
- Quota (2026): 10,000 req/min/project, 600 req/min/user/project, 1,000,000 req/day no-charge threshold; `events.patch`=3 units. 15-min sync is comfortably inside.

## 5. Token use and account isolation

- Header only: `Authorization: Bearer <accessToken>` (never query param). Token lifetime ≈1 h.
- 401: call `clearToken`, then `authorize()` again. Silent success → expiry; `hasResolution()==true` (consent) → interaction required (revoked/scope missing). Retry the request once with the new token only.
- 403 `forbidden`/`insufficientPermissions` is a permanent permission error: do not retry; change scope/consent. `invalid_grant` from the token endpoint means expired/revoked.
- Account key: `userinfo.sub` (stable) stored with every Room row and outbox op. On logout: `revokeAccess()`, drop in-memory token, keep the old account's outbox blocked until the same `sub` re-authorises or the user discards it. On account switch, force `Prompt.SELECT_ACCOUNT` and never reuse the previous token. This satisfies R3.05/AC08.

## 6. Test strategy

- MockWebServer for OkHttp 5.3.2: `com.squareup.okhttp3:mockwebserver3:5.3.2` (new `mockwebserver3` package: `MockWebServer`, `MockResponse.Builder`, `RecordedRequest.method/target/headers/body`); JUnit 4 rule `mockwebserver3-junit4:5.3.2` (verified on Maven Central); legacy shim `mockwebserver:5.3.2` if the old API is preferred.
- Converter: `com.squareup.retrofit2:converter-kotlinx-serialization:3.0.0` (verified; depends on kotlinx-serialization-core 1.8.1, Gradle resolves project 1.11.0).
- Use a fake `AccessTokenProvider`; enqueue fixtures for 200, 401, 403, 404, 409, 410, 412, 429, 5xx, timeout, pagination and malformed JSON; assert Bearer header, `sendUpdates=none`, `If-Match`, stable-ID GET-before-retry and Tasks candidate reconciliation. Configure JSON `ignoreUnknownKeys=true`.

## 7. Conflicts with the approved plan/tickets

1. **Tasks "exactly once"** (ticket 07 acceptance) is not achievable as a strict guarantee; the API is not idempotent. Reinterpret as "at most one duplicate under normal responses, with reconciliation + confirmation before any retry."
2. **Calendar stable ID** is compatible, but IDs must be hyphen-free base32hex; and 409 duplicate detection is not guaranteed at creation, so GET-by-id is required.
3. **"No organizer-owned events"** (ticket 08) contradicts R2.06 ("eventos simples próprios"): writes should target the user's own events (`organizer.self==true`) and reject events organized by others, not reject all organizer-owned events.
4. **Account identity**: R3.04 assumed AuthorizationClient alone; it returns no account. Add `openid`/`email` + `/userinfo` (or use Credential Manager for authentication).
5. **Consent/verification**: external OAuth in "Testing" status caps test users and 7-day refresh-token expiry, so silent renewal may require weekly interaction; public distribution needs verification. Personal use, but validate in the signed-APK spike.
6. **Quota**: Tasks 50,000/day; Calendar 600/min/user; 2027 tier changes throttle only above Standard Tier — fine for a personal 15-min sync.

## Recommended dependency coordinates

```
com.google.android.gms:play-services-auth:22.0.0
com.squareup.retrofit2:retrofit:3.0.0
com.squareup.retrofit2:converter-kotlinx-serialization:3.0.0
com.squareup.okhttp3:okhttp:5.3.2
com.squareup.okhttp3:logging-interceptor:5.3.2
org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0
com.squareup.okhttp3:mockwebserver3:5.3.2                 # test
com.squareup.okhttp3:mockwebserver3-junit4:5.3.2          # test, optional @Rule
```

## Open questions/risks

- Confirm `AuthorizationClient` still ships in `play-services-auth:22.0.0` after the Sign-In removal; verify the AAR in the auth spike.
- Choose account identity: add `openid`/`email` + `/userinfo` (recommended, no architecture change) versus Credential Manager authentication (decision change).
- Confirm each scope's actual sensitivity tier in Cloud Console; plan for verification/7-day testing-mode re-consent.
- Retrofit 3.0.0 transitively targets OkHttp 4.12 while the project pins 5.3.2; verify binary compatibility with a dependency report.
- Calendar 2027 usage tiers/per-request billing (low-volume personal use expected free); re-check at implementation.
- Tasks per-minute quota is undocumented; treat 403 rate-limit as retryable with backoff.
- Clock skew between device and Google affects `updatedMin`/`timeMin`; prefer server `updated` values and conservative windows.

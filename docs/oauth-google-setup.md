# Google OAuth setup (manual, per environment)

PDash is backendless: authorization is performed by Google Play Services
`AuthorizationClient`. The Android OAuth client is identified at runtime by
package name plus signing-certificate SHA-1, so **no client ID, client secret or
token is stored in this repository** and the app builds without any of these
steps. Until the console is configured, authorization simply fails with
`GoogleAuthFailure.AUTHORIZATION_ERROR` / a consent prompt, never a build error.

## 1. Google Cloud project

1. Open <https://console.cloud.google.com/> and create (or reuse) a project.
2. **APIs & Services → Library** and enable the APIs the enabled dashboard
   sections need:
   - Google Tasks API (Tasks section)
   - Google Calendar API (Calendar section)
   - YouTube Data API v3 (YouTube section)
   - Google People API is *not* required; identity comes from
     `https://www.googleapis.com/oauth2/v3/userinfo` (`openid` + `email`).

## 2. OAuth consent screen

1. **APIs & Services → OAuth consent screen**.
2. User type: **External** (a Workspace-internal project only works for accounts
   in that organization).
3. Fill app name (for example `PDash`), support email and developer contact.
4. While the app is in **Testing**, add every Google account that will sign in
   under **Test users**. Accounts not listed cannot consent.
5. Add scopes (all are requested incrementally, only when a section needs them):
   - `openid`
   - `email`
   - `https://www.googleapis.com/auth/tasks`
   - `https://www.googleapis.com/auth/calendar.calendarlist.readonly`
   - `https://www.googleapis.com/auth/calendar.events`
   - `https://www.googleapis.com/auth/youtube.readonly` (if YouTube is enabled)

Testing-mode caveats: refresh access is limited (Google currently expires
testing refresh tokens after 7 days), so silent renewal may require weekly
re-consent until the app is published and verified. Sensitive/restricted scopes
(Tasks, Calendar events, YouTube) require Google verification for public
distribution; personal use with test users does not.

## 3. Android OAuth client

1. **APIs & Services → Credentials → Create credentials → OAuth client ID →
   Android**.
2. Package name: `dev.personaldashboard`.
3. SHA-1 certificate fingerprint: run `./gradlew signingReport` and use the
   `SHA1` of the `debug` (and, for release builds, `release`) variant. Debug and
   release fingerprints are different clients — register both.
4. No client ID needs to be copied into the app; Play Services resolves it from
   the package + signature.

## 4. Validate on a device with Play Services

1. Install the debug app on a device/emulator image with Google Play Services and
   sign in with a **test user**.
2. Enable the Tasks section: the app requests `openid`, `email` and
   `https://www.googleapis.com/auth/tasks`. A consent screen appears once; a
   previously granted scope is skipped on later requests.
3. The session resolves the account identity from
   `GET https://www.googleapis.com/oauth2/v3/userinfo` and keys local data by the
   stable `sub` claim.
4. Sign out: the token is cleared, access is revoked for every scope, and the
   persisted active account is removed. Outbox work from the old account stays
   blocked until the same `sub` re-authorizes.
5. A 401 from Google triggers `clearToken`; the next request renews silently. If
   `hasResolution()` is returned instead, the UI must surface the consent
   `PendingIntent` (revoked access or a missing scope).

## 5. Secret hygiene

- Never commit `google-services.json`, OAuth client secrets, keystores or tokens.
- Release signing material stays in CI secrets/local properties, never in the
  repository or untrusted CI workflows.
- Account preferences store only `subject`, `email` and `display_name`; access
  tokens live in memory and Play Services's own storage.

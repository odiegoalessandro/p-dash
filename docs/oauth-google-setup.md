# Google OAuth setup (manual, per environment)

PDash is backendless: authorization is performed by Google Play Services
`AuthorizationClient`. The Android OAuth client is identified at runtime by
package name plus signing-certificate SHA-1, so **no client ID, client secret or
token is stored in this repository** and the app builds without any of these
steps. Until the console is configured, authorization fails with
`GoogleAuthFailure.APP_NOT_REGISTERED` (missing OAuth client) or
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

Local debug builds use the developer's `~/.android/debug.keystore`, so its SHA-1
(quoted in section 5) is the one to register for an APK built locally. The APK
published by the `APK` workflow runs on an ephemeral CI runner and caches its
`~/.android/debug.keystore`, so it keeps one stable certificate across builds;
register that SHA-1 as a **separate** Android client to sign in on a phone using
the downloaded APK. If the cache expires, the next build uses a new key and its
SHA-1 must be re-registered.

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

## 5. Troubleshooting: "app not registered" (`UNREGISTERED_ON_API_CONSOLE`)

Symptom: the account picker opens, an account is chosen, and the app then shows
**"Não foi possível autorizar: este app não está registrado no Google Cloud…"**
(`GoogleAuthFailure.APP_NOT_REGISTERED`). Logcat shows GmsCore reporting:

```
[GetTokenResponseHandler] Server returned error: This android application is not
registered to use OAuth2.0, please confirm the package name and SHA-1 certificate
fingerprint match what you registered in Google Developer Console.
… [status=UNREGISTERED_ON_API_CONSOLE]
```

This is a console configuration problem, not an app bug; no code change can
bypass it. Verify all three:

1. **Package name** — `dev.personaldashboard` (the current build sets no
   `applicationIdSuffix`, so debug and release share the package).
2. **Signing SHA-1** — run `./gradlew signingReport` and register the `SHA1` of
   the variant actually installed. The standard debug keystore on the owner's
   machine yields:
   `15:09:E8:19:BF:53:5C:CF:C7:D5:D6:60:4A:F5:C1:63:02:50:90:2E`.
   Release builds are signed with a different key, so register the release
   SHA-1 as a **second** Android OAuth client in the same project.
3. **The OAuth client exists** — **APIs & Services → Credentials → Create
   credentials → OAuth client ID → Android**, with the package and SHA-1 above.

Also confirm the consent screen is configured (**External**, account under
**Test users**) and the required APIs/scopes are enabled (sections 1–2). Changes
in the console can take a few minutes to propagate; force-stop the app and retry.

## 6. Secret hygiene

- Never commit `google-services.json`, OAuth client secrets, keystores or tokens.
- Release signing material stays in CI secrets/local properties, never in the
  repository or untrusted CI workflows.
- Account preferences store only `subject`, `email` and `display_name`; access
  tokens live in memory and Play Services's own storage.

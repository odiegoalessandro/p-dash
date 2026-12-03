# 02 — Google authentication

**What to build:** One-account Google authorization through Play Services `AuthorizationClient`, minimal incremental scopes, silent renewal, revocation/logout isolation, and documented manual OAuth setup.

**Blocked by:** 01.

**Status:** done

- [x] New `:core:authentication` module (`pdash.android.library` + `pdash.logic-module`) using `com.google.android.gms:play-services-auth:22.0.0` (`AuthorizationClient` remains supported after the legacy Sign-In removal; confirm in the auth spike) as specified in `specs/google-auth-tasks-calendar.md`
- [x] `GoogleAuthSession`: request only the scopes a feature needs (incremental `authorize()`; already-granted scopes are skipped), renew silently when allowed, and surface an actionable state when `hasResolution()`/consent is required. There is no `PromptApproveScopes`; use `authorize()` plus `hasResolution()`/`PendingIntent`
- [x] Account identity resolved via `openid` + `email` scopes and `GET /oauth2/v3/userinfo`; key local data by the stable `sub` claim (AuthorizationResult exposes no account)
- [x] Logout/revocation clears tokens and blocks the old account's outbox; no cross-account reads or writes; account keying is explicit
- [x] `AccessTokenProvider` implementation bound into `:core:network` (or the agreed seam), without a circular module dependency
- [x] OAuth configuration documented as exact manual steps (client registration, consent screen, testing users); no client IDs, secrets, or tokens in the repository
- [x] Unit/Robolectric tests with fake authorization sources; no dependency on a personal account or live service
- [x] Coverage ≥ 80% lines; Detekt/Lint green

**Evidence (independent verification, 2026-12-02):** gate command `./gradlew :core:authentication:testDebugUnitTest :core:authentication:coverageVerification :core:authentication:detekt :core:authentication:lintDebug` → BUILD SUCCESSFUL. Forced run `testDebugUnitTest --rerun-tasks`: 53 tests, 0 failures, 0 errors across 9 suites. Line coverage 191/221 = 86.4%, above the 80% gate; only GMS IPC (`PlayServicesIdentityClient`) and generated Hilt wiring are weakly covered, the latter excluded as generated code (`**/HiltWrapper_*.*`). Detekt 0 findings; Lint 0 errors, 2 non-blocking `UseKtx` warnings. No secrets, tokens or logging statements in `src/main`; `google-services.json` absent. Account switch/logout isolation covered by `GoogleAuthSessionAccountSwitchTest`.

**Acceptance**

- AC08: incremental authorization, expired/reauthorization paths, account switch, logout and outbox isolation are covered by tests.
- The app compiles and runs without OAuth secrets; missing configuration is a documented manual prerequisite, not a build failure.
- No token is written to logs, preferences in plaintext, or git.

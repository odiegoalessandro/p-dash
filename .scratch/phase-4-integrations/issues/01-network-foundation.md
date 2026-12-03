# 01 — Network foundation

**What to build:** A shared HTTP module for every external integration: configured OkHttp/Retrofit, Kotlin Serialization, HTTPS-only, secret-safe logging, uniform failure mapping, and a test harness.

**Blocked by:** none.

**Status:** done

- [x] New `:core:network` module (`pdash.android.library` + `pdash.logic-module`) with OkHttp 5 + Retrofit 3 + Kotlin Serialization converter
- [x] Single `OkHttpClient` with timeouts, no body logging of auth headers, HTTPS-only enforcement, and a pluggable `AccessTokenProvider` seam (no dependency on `:core:authentication`)
- [x] `ApiFailure` model mapping transport/HTTP failures (401/403/404/429/5xx/timeout) to actionable outcomes without leaking tokens in messages or logs
- [x] MockWebServer contract tests: success, malformed body, 401/403/404/429/5xx, timeout, retry-after handling
- [x] Coverage ≥ 80% lines; Detekt/Lint green; no suppressions

**Acceptance**

- Integration modules can declare a Retrofit interface and get a configured client from Hilt.
- A failing request yields a typed `ApiFailure`, never a generic crash or a token in the message.
- Contract tests run fully offline against MockWebServer and are deterministic.

**Evidence (independent verification)**

- `BUILD SUCCESSFUL` with `--rerun-tasks`; 61 tasks executed.
- `:core:network:testDebugUnitTest`: 22 tests, 0 failures/errors/skips.
- `coverageVerification`: LINE 55/56 = 98.2% (gate 80%).
- Detekt 0 code smells; Lint "No issues found"; no `@Suppress`/`@Ignore`/TODO.
- HTTPS-only proven behaviourally: production client rejected `http://` with `UnknownServiceException: CLEARTEXT communication not enabled for client` and the local server never received it.
- Token redaction proven against the real interceptor: `token`, `access_token`, `api_key`, `key`, `secret` rendered as `██`; secret values absent; benign params preserved.
- `ApiFailure` boundary probe (401/403/404/408/418/429/500/502/599/600/999 and -1/0/200/499) all map to typed outcomes.
- Resolved OkHttp 5.3.2, Retrofit 3.0.0; no `:core:authentication` dependency.

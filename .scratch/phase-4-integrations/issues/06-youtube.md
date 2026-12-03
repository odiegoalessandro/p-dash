# 06 — YouTube subscriptions

**What to build:** YouTube Data API v3 integration for recent videos from subscribed channels, cached in Room with quota-aware refresh and no scraping or recommendation mimicry.

**Blocked by:** 01, 02, 03.

**Status:** done — verified 2026-12-02

- [x] `:core:youtube` logic module (`pdash.logic-module`) using the shared Retrofit client from `:core:network`, authenticated through the `AccessTokenProvider` seam; no custom HTTP client
- [x] Fetch the signed-in user's subscriptions and recent uploads via the official `subscriptions.list` + `playlistItems.list` endpoints; configurable channel selection; 30 items total; title/thumbnail/channel/published/link only
- [x] Room-first repository: cached videos observable by the UI, atomic refresh writes, failed refresh keeps cache; 6-hour periodic refresh as unique work plus manual refresh
- [x] Quota and failure handling mapped through `ApiFailure`: 401 triggers reauthorization state, 403/quotaExceeded surfaces a non-retrying actionable state, 429/5xx retry per policy; never log tokens
- [x] 7-day retention pruning for cached videos, coordinated with the v3 DAO retention queries (never touches tasks/outbox)
- [x] `:feature:youtube` Compose section with channel grouping, thumbnails, source labels and empty/offline/stale/error states; PT-BR strings; no business logic in composables
- [x] Contract tests with MockWebServer fixtures (subscriptions, playlistItems, quota 403, 401, 429/5xx, malformed), mapping and retention tests
- [x] Coverage ≥ 80% lines in `:core:youtube`; Detekt/Lint green

## Evidence

Verified on 2026-12-02. Command executed:

```bash
./gradlew :core:youtube:testDebugUnitTest :core:youtube:coverageVerification :core:youtube:coverageReport \
  :core:youtube:detekt :core:youtube:lintDebug :feature:youtube:testDebugUnitTest \
  :feature:youtube:detekt :feature:youtube:lintDebug --console=plain
```

Result: `BUILD SUCCESSFUL in 32s`.

| Gate / evidence | Real result |
|---|---|
| `:core:youtube` tests | 64 tests, 0 failures, 0 errors, 0 skipped (8 classes) |
| `:feature:youtube` tests | 10 tests, 0 failures, 0 errors, 0 skipped (1 class) |
| Line coverage (`:core:youtube`) | 365/412 = 88.6% (gate 80%) |
| Detekt (`:core:youtube`, `:feature:youtube`) | 0 findings |
| Android Lint (`:core:youtube`, `:feature:youtube`) | No issues found |
| Suppressions | none |

Implementation notes discovered during the gate:

1. `HttpException` must wrap a Retrofit `Response<*>`. The error-mapper tests build the okhttp `Response` (to keep status code and `Retry-After` headers) and pass it through `RetrofitResponse.error<Unit>(body, rawResponse)`.
2. `toVideos` is an extension on `PlaylistItemListResponse`, not on `PlaylistItemDto`; the mapper tests wrap fixtures in a page via a `videoPage(vararg items)` helper.
3. `Instant.minusSeconds` is a Java method, so tests call it positionally (`NOW.minusSeconds(3_600)`), not with a named argument.

**Acceptance**

- AC: recent videos from selected subscribed channels render from cache with a stale indicator and timestamp; a quota-exceeded response stops retrying and surfaces an actionable state; only official API data is stored (no recommendation mimicry, no scraping).

**Acceptance**

- Recent videos from selected subscribed channels render from cache when offline, with a stale indicator and timestamp.
- A quota-exceeded response stops retrying and shows an actionable state instead of a crash or infinite loop.
- No proprietary recommendation behavior and no scraping; only official API data is stored.

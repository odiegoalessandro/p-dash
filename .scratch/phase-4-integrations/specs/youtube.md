# YouTube integration — primary-source research (Phase 4, ticket 06)

Scope: R2.04, R2.10, R3.04, AC03 — subscriptions feed, recent uploads, chronological, max 30, channel filter, 6 h refresh, cache ≤7 days with mandatory expiration. Verified against `developers.google.com/youtube` (Dec 2026).

## 1. OAuth scope; API key cannot replace it

Minimal scope: `https://www.googleapis.com/auth/youtube.readonly` — "View your YouTube account" (installed-apps guide; API library reference). `mine=true` "can only be used in a properly authorized request" (subscriptions.list). An API key is only for public data: "Use an API key for requests that only retrieve public data"; OAuth is required for "requests that retrieve private user data" (registering_an_application). The authenticated user's subscriptions are private, so an API key cannot read them — OAuth + `youtube.readonly` is mandatory. Never request `youtube`, `youtube.force-ssl` or `youtube.upload` (write scopes; least-privilege policy III.D.2.1).

Single-account use: Google Auth Platform **Personal** user type does "not require OAuth app verification, are not subject to the OAuth user cap or 7-day test user token expiration, and do not display the unverified app screen" (Cloud Help 15549945/15544987). Validate that Personal mode accepts `youtube.readonly` for an Android client. Avoid `Testing`: test-user refresh tokens expire after 7 days (Cloud Help 10311615).

## 2. Endpoints and shapes

**subscriptions.list** — `GET /youtube/v3/subscriptions?part=snippet&mine=true&maxResults=50&pageToken=…`. `part` ∈ {contentDetails, id, snippet, subscriberSnippet}; `maxResults` 0–50 (default 5); paginate via `nextPageToken`; cost 1.

```json
{"kind":"youtube#subscriptionListResponse","nextPageToken":"…",
 "pageInfo":{"totalResults":123,"resultsPerPage":50},
 "items":[{"snippet":{"publishedAt":"…","title":"Channel Name","channelTitle":"Channel Name",
   "resourceId":{"kind":"youtube#channel","channelId":"UCxxxx"},
   "thumbnails":{"default":{"url":"…","width":88,"height":88}}}}]}
```
Store `resourceId.channelId` + `title` for the channel filter.

**Uploads playlist.** Do not use `search.list`: it has indexing delays, is capped at 500 videos, and docs say "To reliably retrieve a channel's most recently uploaded videos, do not use `search.list`." Use `GET /youtube/v3/channels?part=contentDetails&id=<≤50 ids>` → `items[].contentDetails.relatedPlaylists.uploads` (1 unit/call). Cache uploads IDs for 7 days.

**playlistItems.list** — `GET /youtube/v3/playlistItems?part=snippet,contentDetails&playlistId=<uploads>&maxResults=10`. `maxResults` 0–50; `pageToken`; cost 1. Uploads playlists are newest-first.

```json
{"kind":"youtube#playlistItemListResponse","nextPageToken":"…",
 "items":[{"snippet":{"publishedAt":"…","channelId":"UCxxxx","channelTitle":"…","title":"…",
   "playlistId":"UUxxxx","position":0,"thumbnails":{"medium":{"url":"…"}},
   "resourceId":{"kind":"youtube#video","videoId":"vid123"}},
  "contentDetails":{"videoId":"vid123","videoPublishedAt":"…"}}]}
```
Merge across channels, sort by `contentDetails.videoPublishedAt` (fallback `snippet.publishedAt`) descending, take 30. This is "recent uploads from subscribed channels", not YouTube's recommendation algorithm.

**videos.list** (only if duration is shown) — `GET /youtube/v3/videos?part=snippet,contentDetails&id=<ids>`; 1 unit/call; no documented max id count (batch ≤50). `contentDetails.duration` is ISO 8601 (`PT12M34S`); `snippet` adds `channelTitle`/`thumbnails`. PlaylistItem snippet has no duration, so call only when needed.

## 3. Quota and refresh strategy

All read methods cost 1 unit. Default "10,000 units per day combined for all other endpoints"; `search.list` has a separate "100 calls per day" bucket; reset at midnight PT (determine_quota_cost, getting-started). Every request, even invalid, costs ≥1.

Per 6 h refresh (4/day), N subscriptions: subscriptions.list only when the channel cache is stale (`ceil(N/50)`); channels.list `ceil(N/50)` per refresh; playlistItems.list 1 unit per channel for one page (fetch page 2 only if merged <30); videos.list 1 unit per ≤50 IDs. Cost ≈ `ceil(N/50)+N+1` per refresh: N=100 → ~412 units/day; N=500 → ~8,016/day (near cap). If N is large, cap channels per cycle (e.g., 200) and rotate, or lengthen TTL. Avoid `search.list` entirely.

Caching: persist `fetchedAt`; items older than 7 days are expired — never present as fresh; refresh or show the expired state. 7 days is stricter than policy's 30-day cap (§5). Stop pagination at 30.

## 4. Error semantics

Google error envelope: `{"error":{"code":403,"message":"…","errors":[{"domain":"youtube.quota","reason":"quotaExceeded"}]}}`. Reasons per the errors page:

- **401** — unauthorized/expired token or `mine` without auth. No blind retry: refresh via AuthorizationClient, retry once, else require re-consent.
- **403 `quotaExceeded`** — daily quota exhausted; retrying cannot help until midnight PT. Surface a quota state; schedule after reset/next interval; never loop. Main retry-storm hazard.
- **403 `rateLimitExceeded`** — throttle + exponential backoff.
- **403 `forbidden`** (incl. insufficient permissions) — no retry; re-consent/scope.
- **404** — deleted/gone; drop from cache.
- **429** — "try again later"; backoff.
- **5xx `internalError`** — bounded exponential backoff + jitter (e.g., 3 attempts), then surface.

Classify permanent (400/401/403-forbidden/404/403-quota) vs transient (403-rateLimit/429/5xx); WorkManager backoff for transient, long non-repeating delay for quota.

## 5. Developer Policies constraints

- **Cache:** III.E.4.c — other Authorized Data stored "for no longer than 30 calendar days. After 30 calendar days, the API Client must either delete or refresh." III.E.4.d applies the same to Non-Authorized Data. Policy caps storage at **30 days**, not 7; the approved **7-day** retention is stricter and compliant.
- **Deletion:** III.E.4.g — on user request/account removal, delete "within 7 calendar days"; D.2 — on consent revocation, "within 7 calendar days". Implement explicit delete + logout cleanup (R3.05).
- **Freshness:** III.E.4.f — display the most updated data; historical data only if labelled in time.
- **No derived metrics:** III.E.4.h — do not create derived metrics or substitute independently calculated data.
- **No audiovisual caching/offline playback:** III.E.1 — must not cache/store copies of audiovisual content or make content available offline. Cache metadata/thumbnails only; play via YouTube; never promise offline playback (AC03).
- **No scraping/circumvention:** III.E.6; III.I.14 (no technology other than YouTube API Services to retrieve API Data); III.D.3 (quotas; extensions only via compliance audit).
- **Attribution:** III.F.2 — clearly display YouTube Brand Features per the Branding Guidelines; never obscure attribution.
- **Least privilege:** III.D.2.1.

## 6. Integration conflicts

- **API key:** cannot read private subscriptions — the no-backend constraint still requires an Android OAuth client; no API-key fallback.
- **Quota:** reads cost 1 unit; N near 500 makes 4×/day approach 10,000 — cap/rotate channels. `search.list`'s 100/day bucket cannot sustain 6 h refresh.
- **Consent:** `youtube.readonly` is user-data; public distribution needs verification. Personal mode is the single-user path; if unavailable, Testing's 7-day refresh-token expiry threatens silent renewal.
- **Retrofit/OkHttp:** no conflict; raw REST suffices, no Google client library.

## 7. Test strategy (MockWebServer)

Fixtures: `subscriptions_page1/page2.json` (`nextPageToken`), `channels_uploads.json`, `playlistItems_<channel>.json`, `videos_batch.json`, `error_401/403_quota/403_forbidden/404/429/500.json`, `malformed.json`. Tests: (a) follow pagination and stop at 30; (b) chronological merge + channel filter; (c) 7-day expiry forces refresh; (d) 403 quota → no retry, quota state, delayed WorkManager; (e) 401 → token refresh then one retry; (f) 429/5xx → bounded backoff + jitter; (g) 404 drops item; (h) empty subscriptions; (i) `ignoreUnknownKeys` tolerance.

## Recommended dependency coordinates

Existing catalog has Retrofit 3.0.0, OkHttp 5.3.2, logging-interceptor, kotlinx-serialization-json. Add:
- `com.squareup.retrofit2:converter-kotlinx-serialization:3.0.0` (runtime; official converter in Retrofit 3.0.0).
- `com.squareup.okhttp3:mockwebserver3:5.3.2` (test) and/or `com.squareup.okhttp3:mockwebserver3-junit4:5.3.2` (test, JUnit4 rule).
No YouTube client library.

## Open questions / risks

1. Does Personal mode accept `youtube.readonly` for Android? If not, Testing's 7-day refresh-token expiry forces weekly re-consent, breaking silent renewal (R3.04). Validate first.
2. N unknown; >~500 subscriptions exceeds quota at 4×/day — need a configurable cap/rotation and UI note.
3. `channels.list` is needed to map channel→uploads playlist; cache 7 days. The `UC`→`UU` derivation is undocumented — don't rely on it.
4. `videos.list` id-count limit is undocumented; batch ≤50.
5. 30-day max, 7-day deletion, and "most updated" display must be enforced in Room/repository, not just network.
6. Thumbnails/embedded player trigger Branding, Made-For-Kids, and no-offline-playback duties (III.E.4.i–j).

## Sources

subscriptions.list · subscriptions · playlistItems.list · playlistItems · videos.list · videos · channels.list · search.list · determine_quota_cost · getting-started · registering_an_application · errors · developer-policies (all under https://developers.google.com/youtube/...). OAuth/installed-apps: https://developers.google.com/youtube/v3/guides/auth/installed-apps. Personal mode: https://support.google.com/cloud/answer/15549945, /15544987, /10311615. Artifacts: https://repo1.maven.org/maven2/com/squareup/retrofit2/converter-kotlinx-serialization/3.0.0/ ; https://repo1.maven.org/maven2/com/squareup/okhttp3/mockwebserver3/5.3.2/ ; https://repo1.maven.org/maven2/com/squareup/okhttp3/mockwebserver3-junit4/5.3.2/

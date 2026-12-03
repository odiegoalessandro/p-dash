# 05 — RSS news

**What to build:** Configurable RSS/Atom ingestion into Room with safe XML parsing, four categories, 20 items each, 30-minute refresh and 7-day retention.

**Blocked by:** 01, 03.

**Status:** done

- [x] `:core:news` logic module (`pdash.logic-module`) with a safe built-in `XmlPullParser`-based RSS 2.0 / Atom 1.0 / RSS 1.0 (RDF) parser. Use `XmlPullParserFactory.newPullParser()` with `isNamespaceAware`, set `FEATURE_PROCESS_DOCDECL=false`, reject any payload containing `<!DOCTYPE`, cap body size (5 MB) and item count. Do **not** rely on `Xml.newPullParser()` (AOSP enables DOCDECL) or JAXP `disallow-doctype-decl` (unsupported by KXmlParser). **Deviation:** `FEATURE_VALIDATION=false` is not set because Android's `KXmlParser` throws `unsupported feature` even for `false`; validation is off by default (see evidence)
- [x] Date parsing RFC822/RFC1123 and ISO-8601 (including `dc:date`), tolerant of `-0000`/`+HHMM`; unparseable dates fall back to `fetchedAt` ordering without dropping the item
- [x] Handle real feed quirks: `<rss>`, Atom `<feed>`, `<rdf:RDF>`, explicit charset (e.g. ISO-8859-1), `xml:base` resolution, `atom:subtitle`/`media:description`/`description`/`content:encoded` for summaries (truncate ~300 chars), `guid`/link dedup
- [x] Editable source list per category (technology, economy, Brazil, world) with the verified default HTTPS feeds from `specs/weather-news.md`; 20 items per category; store title/summary/source/link/published/fetched only; no full-text scraping
- [x] Room cache is the UI source; 30-minute refresh (unique work) and manual refresh; failed sources keep existing cache; 7-day retention pruning
- [x] `:feature:news` Compose section with category grouping, source labels, per-section timestamp and empty/offline/stale/error states; strings in PT-BR
- [x] Contract tests with MockWebServer RSS 2.0/Atom/RDF fixtures (malformed, 429/5xx), retention and dedup tests, and XXE/billion-laughs regression tests proving no entity expansion and the size cap trips
- [x] Coverage ≥ 80% lines in `:core:news`; Detekt/Lint green

## Evidence

Verified on 2026-12-02. Command executed:

```bash
./gradlew :core:news:testDebugUnitTest :core:news:coverageVerification :core:news:coverageReport \
  :core:news:detekt :core:news:lintDebug :feature:news:testDebugUnitTest \
  :feature:news:detekt :feature:news:lintDebug --console=plain
```

Result: `BUILD SUCCESSFUL in 52s`.

| Gate / evidence | Real result |
|---|---|
| `:core:news` tests | 75 tests, 0 failures, 0 errors, 0 skipped (8 classes) |
| `:feature:news` tests | 10 tests, 0 failures, 0 errors, 0 skipped (1 class) |
| Line coverage (`:core:news`) | 554/572 = 96.9% (gate 80%) |
| Detekt (`:core:news`, `:feature:news`) | 0 findings |
| Android Lint (`:core:news`, `:feature:news`) | No issues found |
| Suppressions | none |

Implementation notes discovered during the gate:

1. Android's `KXmlParser` rejects `setFeature(FEATURE_VALIDATION, false)` with `XmlPullParserException: unsupported feature`. Validation is not enabled by default, so the parser only sets `FEATURE_PROCESS_NAMESPACES=true` and `FEATURE_PROCESS_DOCDECL=false`; the security posture is unchanged.
2. With namespace processing on, `KXmlParser` returns an empty string (not `null`) for no-namespace elements; the parser normalizes `""` to `null` before element matching, otherwise plain RSS `<title>` was dropped.
3. `XmlPullParserFactory.newInstance()` is an Android framework stub in plain JVM tests, so parser tests run under Robolectric (`sdk = 35`).
4. Real feeds publish wrong weekdays (`Sun, 02 Jan 2006` is a Monday). `FeedDateParser` retries after stripping the redundant weekday and accepts `GMT` zone names in addition to numeric offsets.
5. `HttpFeedFetcher` builds the request inside the `try` so `Request.Builder.url`'s `IllegalArgumentException` maps to `NewsFailureKind.UNEXPECTED` instead of escaping.

**Acceptance**

- AC03: cached news is readable offline; 20-per-category limit, filters and 7-day retention are enforced; no full-text scraping.
- A hostile XML payload cannot read local files or expand entities (DOCTYPE rejected, DOCDECL disabled), and oversized/malformed payloads keep the existing cache.

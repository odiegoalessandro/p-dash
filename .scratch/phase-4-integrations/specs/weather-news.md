# Weather & News — primary-source research (Phase 4)

Research only; no app/build code changed. Operates tickets 04 (weather/alerts), 05 (news), and inputs to 09 (notifications). Baseline: R2.01–R2.03, R2.10, AC02–AC03. Verified 2026-12-02. Web content treated as data.

## 1. Open-Meteo forecast API

Base URL: `https://api.open-meteo.com/v1/forecast` (HTTPS; free tier needs no API key). One request per location is recommended; multiple coordinates are also supported (comma-separated lat/long/timezone).

Parameters (defaults in parentheses):

| Param | Value |
|---|---|
| `latitude`,`longitude` | WGS84: Sorocaba `-23.5015,-47.4526`; Santo Amaro `-23.6558,-46.7081` |
| `timezone` | `America/Sao_Paulo` — **required when `daily` is used** |
| `forecast_days` | `7` (range 0–16; default 7) |
| `temperature_unit` | `celsius` (default) |
| `wind_speed_unit` | `kmh` (default; `ms`,`mph`,`kn`) |
| `precipitation_unit` | `mm` (default; `inch`) |
| `current` | `temperature_2m,weather_code,precipitation` |
| `hourly` | `temperature_2m,precipitation_probability,weather_code,precipitation` |
| `daily` | `weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max` |

Example:
`https://api.open-meteo.com/v1/forecast?latitude=-23.5015&longitude=-47.4526&timezone=America%2FSao_Paulo&forecast_days=7&temperature_unit=celsius&wind_speed_unit=kmh&precipitation_unit=mm&current=temperature_2m,weather_code,precipitation&hourly=temperature_2m,precipitation_probability,weather_code,precipitation&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max`

Response (single location): `latitude, longitude, elevation, generationtime_ms, utc_offset_seconds, timezone, timezone_abbreviation`; `current{time,interval,<vars>}`; `hourly{time[],<var>[]}`; `daily{time[],<var>[]}`; plus `current_units`/`hourly_units`/`daily_units`. A live call (2026-12-02) returned HTTP 200 and this shape with `utc_offset_seconds=-10800` (GMT-3). `hourly.time` is local ISO-8601 and **starts at local midnight, including past hours**, so index from the current hour. `precipitation_probability` = % chance of >0.1 mm in the preceding hour from ensembles; not duration/intensity. `daily.weather_code` = day's most severe condition.

Limits/attribution: free tier 600 calls/min, 5,000/h, 10,000/day, 300,000/month, **non-commercial only**; commercial use requires a paid plan. Data is **CC BY 4.0**: credit Open-Meteo, link the licence, indicate changes, and place a link beside displayed data (suggested: `<a href="https://open-meteo.com/">Weather data by Open-Meteo.com</a>`). Add this to the weather UI.

WMO codes (thunderstorm set = **95, 96, 99**; 96/99 hail are de-facto Central-Europe only, expect 95 in Brazil):

`0` céu limpo; `1` predominantemente limpo; `2` parcialmente nublado; `3` nublado; `45` nevoeiro; `48` nevoeiro com geada; `51/53/55` garoa leve/moderada/densa; `56/57` garoa congelante leve/densa; `61/63/65` chuva leve/moderada/forte; `66/67` chuva congelante leve/forte; `71/73/75` neve leve/moderada/forte; `77` grãos de neve; `80/81/82` pancadas de chuva leves/moderadas/violentas; `85/86` pancadas de neve leves/fortes; `95` tempestade leve/moderada; `96` tempestade com granizo leve; `99` tempestade com granizo forte.

## 2. Approved alert rules (testable)

Configurable (DataStore): `rainProbThresholdPct=70`, `rainWindowHours=3`, `tempLowC=10`, `tempHighC=35`, `thunderstormHorizonHours=24`, `maxForecastAgeMinutes=90`, `refreshIntervalMinutes=30`; both locations enabled; each location has `id/name/latitude/longitude/timezone`.

Given a snapshot and `now` from an injected `Clock`, compute `i0` = first hourly index whose local time >= `now` truncated to the hour. Evaluate per location:

- **RAIN**: `max(precipitation_probability[i0 ..< i0+rainWindowHours]) >= rainProbThresholdPct`. Bucket = local ISO hour of the first slot at/above threshold.
- **THUNDERSTORM**: any `weather_code ∈ {95,96,99}` in `[now, now+thunderstormHorizonHours]`. Bucket = local date (day).
- **TEMP_LOW**: `min(temperature_2m)` over the same forward horizon `<= tempLowC`. Bucket = local date.
- **TEMP_HIGH**: `max(temperature_2m) >= tempHighC`. Bucket = local date.

Dedup key: `"{type}|{locationId}|{eventBucket}"` where bucket is `yyyy-MM-ddTHH` for rain (earliest qualifying hour) and `yyyy-MM-dd` for storm/temperature. Persist `(locationId,type,eventBucket)` under a **unique index**; fire only if insert is new. Notification id = stable hash of the key so re-posting replaces, never duplicates. This makes 30-minute refreshes idempotent and survives process restart (ticket 09).

Freshness: `age = now - fetchedAt`; FRESH `<=60 min`, STALE `60–180`, EXPIRED `>180`. **Alert only when `age <= maxForecastAgeMinutes` (90) and the bucket window has not fully elapsed (qualifying hour/day still has a future slot)**; else suppress + mark stale. Never alert from expired cache. Notification/UI must say "previsão derivada de modelo; não é alerta oficial da Defesa Civil".

## 3. RSS / Atom feeds (verified live 2026-12-02)

All returned HTTP 200 over HTTPS. "Inspected" = root/item fields parsed; "status" = URL/type checked only. Four categories, editable source list, at least two verified per category (primary defaults in bold). None of these defaults is Atom (all RSS 2.0); Atom 1.0 parsing is still required for future/editable feeds.

| Category | Source | URL | Format | Verification |
|---|---|---|---|---|
| Technology | **G1 Tecnologia** | `https://g1.globo.com/rss/g1/tecnologia/` | RSS 2.0 | inspected |
| Technology | **TecMundo** | `https://rss.tecmundo.com.br/feed` | RSS 2.0 | inspected |
| Technology | Canaltech | `https://canaltech.com.br/rss/` | RSS 2.0 | inspected |
| Economy | **G1 Economia** | `https://g1.globo.com/rss/g1/economia/` | RSS 2.0 | status |
| Economy | **InfoMoney** | `https://www.infomoney.com.br/feed/` | RSS 2.0 | inspected |
| Brazil | **G1 Brasil** | `https://g1.globo.com/rss/g1/brasil/` | RSS 2.0 | status |
| Brazil | **Agência Brasil** | `https://agenciabrasil.ebc.com.br/rss/geral/feed.xml` | RSS 2.0 | inspected |
| Brazil | Folha | `https://feeds.folha.uol.com.br/emcimadahora/rss091.xml` | RSS (0.91) | status |
| World | **G1 Mundo** | `https://g1.globo.com/rss/g1/mundo/` | RSS 2.0 | status |
| World | **BBC Brasil** | `https://feeds.bbci.co.uk/portuguese/rss.xml` | RSS 2.0 | inspected |

Also verified 200: Tecnoblog, Exame, Money Times, Valor, UOL (ISO-8859-1) and DW (RSS 1.0/RDF); keep these as optional editable sources.

Parsing notes: G1 uses `atom:subtitle` (short) + full HTML `description`; TecMundo has no `description` (use `media:description`, truncate `content:encoded`); Agência Brasil/InfoMoney `description` may be full HTML; BBC has clean `description`+RFC822 `pubDate`; DW is RDF with `dc:date` ISO-8601; Agência Brasil uses `xml:base` (resolve via `URI.resolve`).

Ingestion: 30-min unique work + manual refresh; HTTPS only; follow redirects. Merge enabled sources per category, sort by `publishedAt` desc, keep **20 per category**. Store only `title, summary, sourceName, link, publishedAt, fetchedAt`. **No full-text scraping**: prefer the short field (`atom:subtitle`/`media:description`), else strip/truncate `description` (~300 chars), else truncate `content:encoded`; always link out. Dedup by `guid` (fallback `link`). Retain 7 days from `publishedAt` (fallback `fetchedAt`); failed refresh keeps good cache + stale mark.

## 4. XML parsing security and strategy

Recommendation: **built-in `org.xmlpull.v1.XmlPullParser`** — zero runtime dependency, Android-recommended. Use `XmlPullParserFactory.newPullParser()` (KXmlParser, DTD off by default). `Xml.newPullParser()` (Expat) sets `FEATURE_PROCESS_DOCDECL=true` in AOSP, so that default is a footgun.

Safe setup (before the first `next()`):

```kotlin
val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
val p = factory.newPullParser()
p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
p.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
p.setFeature(XmlPullParser.FEATURE_VALIDATION, false) // implies DOCDECL if true
p.setInput(inputStream, null)
```

Defense in depth: reject payloads containing `<!DOCTYPE` (case-insensitive); never call `defineEntityReplacementText`; cap body size (5 MB) and item count to bound billion-laughs/memory; catch `XmlPullParserException` and keep cache. Android's XXE guide suggests `...disallow-doctype-decl`, but AOSP `KXmlParser` implements only namespaces/docdecl/relaxed and throws on unknown features, so rely on `FEATURE_PROCESS_DOCDECL=false` + DOCTYPE rejection.

Root detection: `<rss>` → RSS 2.0, `<feed xmlns="http://www.w3.org/2005/Atom">` → Atom 1.0, `<rdf:RDF>` → RSS 1.0. Iterate `item` (RSS/RDF) or `entry` (Atom), match by namespace + local name (atom ns `http://www.w3.org/2005/Atom`, dc `http://purl.org/dc/elements/1.1/`):

| Domain field | RSS 2.0 / RDF | Atom |
|---|---|---|
| title | `title` | `title` |
| link | `link` text | `link[rel=alternate]@href` |
| summary | `description`, `atom:subtitle`, `media:description` | `summary` |
| date | `pubDate` (RFC822/RFC1123) or `dc:date` (ISO-8601) | `published`, else `updated` |
| id | `guid` | `id` |
| source | channel `title` | feed `title` |

Dates (`java.time`, available on minSdk 29): RFC822 via `DateTimeFormatter.RFC_1123_DATE_TIME` (tolerate G1's `-0000`, Agência Brasil's `-0300`, TecMundo's `+0000`; fall back to a lenient builder with optional weekday/`+HHMM`); ISO-8601 via `OffsetDateTime.parse` and `Instant.parse`. Unparseable date → `publishedAt=null`, order by `fetchedAt`, do not drop the item.

Testability: production uses the KXmlParser factory; JVM tests run under Robolectric 4.18.1 (already present) or inject the factory and add `net.sf.kxml:kxml2:2.3.0` as `testImplementation`. Robolectric is preferred so production code is exercised unchanged.

## 5. Caching, retention, Room shape

Field-level recommendations (no SQL):

- `weather_location`: `id` TEXT PK (`sorocaba`,`santo_amaro`), `name`, `latitude` REAL, `longitude` REAL, `timezone` TEXT, `enabled` BOOL, `sortOrder` INT.
- `weather_snapshot`: `locationId` PK/FK, `fetchedAtEpochMs`, `timezone`, `utcOffsetSeconds`, `currentTempC`, `currentWeatherCode`, `currentPrecipMm`, `todayMinC`, `todayMaxC`, `todayWeatherCode`, `validUntilEpochMs`, `attribution`.
- `weather_hourly`: PK(`locationId`,`validAtEpochMs`), `temperatureC`, `precipitationProbabilityPct`, `weatherCode`, `precipitationMm` (7×24 per location).
- `weather_daily`: PK(`locationId`,`date`), `weatherCode`, `tempMaxC`, `tempMinC`, `precipProbMaxPct`.
- `weather_alert_event`: `dedupKey` PK, `locationId`, `alertType`, `eventBucket`, `forecastFetchedAt`, `notifiedAt`, `notificationId`; UNIQUE(`locationId`,`alertType`,`eventBucket`).
- `news_source`: `id`, `name`, `url`, `category`, `format`, `enabled`, `lastFetchedAtEpochMs`, `lastError`.
- `news_item`: `id` PK (guid/link hash), `sourceId`, `category`, `title`, `summary`, `link`, `publishedAtEpochMs` NULL, `fetchedAtEpochMs`; index(`category`,`publishedAt` DESC).

Retention: keep only the latest snapshot/hourly/daily per location (one Room transaction). "7-day forecast" is the API horizon (`forecast_days=7`), not snapshot history. News: delete where `now - coalesce(publishedAt,fetchedAt) > 7 days`, then cap 20/category. Staleness uses per-section timestamps (FRESH/STALE/EXPIRED) + badge; failed refreshes never delete good cache; dedup via unique constraints.

## 6. Test strategy

Use MockWebServer (`mockwebserver3-junit4`):
- Weather: valid two-location JSON; missing/null/wrong types; 429, 5xx, timeout; empty. Assert mapping, error type, cache retained, stale state.
- News: RSS 2.0 (BBC/G1-like), RDF (DW-like), synthetic Atom, no-`description` (TecMundo-like), malformed, XXE, billion-laughs, 429/5xx. Assert no entity resolution and the size cap trips.
- Rules: fixed `Clock`; same event over two refreshes → one notification; age>90 min → no alert; past bucket → no alert; locations independent.
- Retention: fake clock +8 days → pruned; 20-cap enforced.
- Determinism: inject `java.time.Clock`; no `System.currentTimeMillis()`/`Instant.now()` in logic.

## 7. Conflicts, limits, attribution

- Open-Meteo free tier is non-commercial; PDash personal use fits, commercial distribution requires a paid plan.
- CC BY 4.0 attribution/link is mandatory in the weather UI (add it).
- Free-tier limits are per IP; shared carrier NAT is negligible for personal use.
- 30-minute refresh/alerts remain best-effort (WorkManager).
- Feeds embed full body in places: truncate, never scrape; editable URLs mitigate churn.
- UOL is ISO-8859-1 (explicit charset); DW is RSS 1.0/RDF (support or drop).
- `Xml.newPullParser()` enabling DOCDECL is a required override.
- No conflict with R2.01/R2.02/R2.03/R2.10.

## Sources

- Open-Meteo docs: https://open-meteo.com/en/docs
- Open-Meteo licence (CC BY 4.0): https://open-meteo.com/en/licence
- Open-Meteo pricing/limits: https://open-meteo.com/en/pricing
- Open-Meteo ECMWF precipitation_probability definition: https://open-meteo.com/en/docs/ecmwf-api
- Android XmlPullParser reference: https://developer.android.com/reference/org/xmlpull/v1/XmlPullParser
- Android XXE guidance: https://developer.android.com/privacy-and-security/risks/xml-external-entities-injection
- Android XML parsing guide: https://developer.android.com/develop/connectivity/network-ops/xml
- AOSP `Xml.newPullParser` (sets DOCDECL true): https://android.googlesource.com/platform/frameworks/base/+/HEAD/core/java/android/util/Xml.java
- AOSP `KXmlParser.setFeature`: https://android.googlesource.com/platform/libcore/+/refs/tags/android-11.0.0_r1/xml/src/main/java/com/android/org/kxml2/io/KXmlParser.java
- OkHttp changelog (MockWebServer coordinates): https://github.com/square/okhttp/blob/master/CHANGELOG.md
- Retrofit 3.0.0 converter: https://central.sonatype.com/artifact/com.squareup.retrofit2/converter-kotlinx-serialization/3.0.0
- Feed URLs verified live 2026-12-02 (HTTP 200 + root/item inspection) as listed in section 3.

## Recommended dependency coordinates

Already present: Retrofit `3.0.0`, OkHttp `5.3.2`, kotlinx-serialization-json `1.11.0`, Robolectric `4.18.1`, JUnit `4.13.2`.

```kotlin
implementation("com.squareup.retrofit2:converter-kotlinx-serialization:3.0.0")
testImplementation("com.squareup.okhttp3:mockwebserver3-junit4:5.3.2")
// optional, only if not using Robolectric for parser tests:
testImplementation("net.sf.kxml:kxml2:2.3.0")
```

No runtime XML library is required. `com.rometools:rome:2.1.0` exists but is not recommended: it pulls JAXP/JDOM weight and adds little over the built-in pull parser.

## Open questions / risks

- "Horários configuráveis" (R2.02): assume refresh cadence + thresholds; quiet hours were not approved.
- Thunderstorm horizon: 24 h (recommended) vs the full 7-day window — needs confirmation.
- Freshness numbers (60/180/90 min) are recommendations, not baseline.
- Temperature: hourly forward window (timezone-correct) vs `daily[0]`; hourly recommended.
- Summary length (~300 chars) and per-source selector need sign-off.
- Feed ToS/robots and URL stability are external risks; defaults are editable.
- If a single multi-coordinate request is chosen, verify the array shape first.

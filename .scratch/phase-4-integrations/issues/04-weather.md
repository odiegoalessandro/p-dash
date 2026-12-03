# 04 — Weather and alerts

**What to build:** Open-Meteo integration for two fixed locations with cached 7-day forecasts, 30-minute refresh, stale protection, and the approved alert evaluator.

**Blocked by:** 01, 03.

**Status:** done — verified 2026-12-02

- [x] `:core:weather` logic module (`pdash.logic-module`) with a Retrofit Open-Meteo client (`https://api.open-meteo.com/v1/forecast`), DTOs, and mapping to domain models; HTTPS only; no GPS; `timezone=America/Sao_Paulo` required for daily data
- [x] Request the documented parameters (`forecast_days=7`, celsius/kmh/mm, `current`, `hourly`, `daily`) for one location per call; WMO codes mapped to PT-BR (thunderstorm set `95,96,99`); remember `hourly.time` starts at local midnight and includes the past, so index from the current hour
- [x] Repository is Room-first: cached forecast observable by the UI, refresh writes atomically, failures keep valid cache and mark staleness (FRESH ≤60 min, STALE 60–180, EXPIRED >180)
- [x] Two configurable fixed locations (defaults Sorocaba `-23.5015,-47.4526` and Santo Amaro `-23.6558,-46.7081`), 7-day forecast horizon, 30-minute periodic refresh (unique work) plus manual refresh
- [x] Alert evaluator implements R2.02 exactly with an injected `Clock`: rain `max(precipitation_probability[i0..i0+3h]) ≥ 70%` from the current hour, thunderstorm `95/96/99` within 24 h, `min(temp) ≤ 10°C` and `max(temp) ≥ 35°C`, per location, configurable thresholds
- [x] Dedup key `"{type}|{locationId}|{eventBucket}"` (hour bucket for rain, day for storm/temperature) persisted under a unique index; fire only on a new insert; alert only when `age ≤ maxForecastAgeMinutes` (90) and the bucket still has a future slot; never alert from expired cache
- [x] `:feature:weather` Compose section shows both locations, conditions, timestamps and empty/offline/stale/error states, PT-BR strings, and the mandatory CC BY 4.0 attribution link ("Dados por Open-Meteo.com") beside the data; no business logic in composables
- [x] Contract tests with MockWebServer fixtures (WMO codes, 429/5xx, malformed), alert-rule unit tests, dedup and staleness tests
- [x] Coverage ≥ 80% lines in `:core:weather`; Detekt/Lint green

**Acceptance**

- AC02: both locations display from cache without GPS; approved thresholds fire once per dedup key and never on expired data.
- Airplane mode shows the last cached forecast with its timestamp and a stale indicator, not a blank or fabricated value.
- Attribution is visible and linked where data is shown (CC BY 4.0); free-tier use remains non-commercial as approved.

## Evidence (verified 2026-12-02)

Command:

```
./gradlew :core:weather:testDebugUnitTest :core:weather:coverageVerification :core:weather:coverageReport \
  :core:weather:detekt :core:weather:lintDebug :feature:weather:testDebugUnitTest \
  :feature:weather:detekt :feature:weather:lintDebug --console=plain
```

Result: `BUILD SUCCESSFUL`.

| Gate | Result |
| --- | --- |
| `:core:weather:testDebugUnitTest` | 58 tests, 0 failures, 0 errors |
| `:feature:weather:testDebugUnitTest` | 6 tests, 0 failures, 0 errors |
| `:core:weather:coverageVerification` | passed — 407/430 lines = 94.6% (≥ 80%) |
| `:core:weather:detekt` | 0 findings |
| `:core:weather:lintDebug` | 0 errors |
| `:feature:weather:detekt` | 0 findings |
| `:feature:weather:lintDebug` | 0 errors |

Notes:
- Tests cover contract (MockWebServer: params, decode, 403/404/429/5xx/418/malformed/empty), mapper (parallel-array tolerance, unparseable timestamps interpreted in the location zone), alert rules, dedup recorder (Room), freshness bands, DataStore settings, WorkManager scheduler, and the Room repository integration (atomic per-location writes, failure keeps cache, partial refresh, HTTP failure mapping, alerts recorded on refresh).

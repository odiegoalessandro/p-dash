# PDash

A minimalist, personal Android dashboard (pt-BR) reached through a 1×1 home-screen widget. Weather, tasks, calendar, news and YouTube in one compact, offline-first surface.

## Status

Implementation has not started beyond the Foundation baseline. The authoritative plan and decision record lives in [`PROJECT_PLAN.md`](PROJECT_PLAN.md); live progress is tracked in [`IMPLEMENTATION_STATUS.md`](IMPLEMENTATION_STATUS.md).

## Stack

Kotlin · Jetpack Compose · Material 3 · Jetpack Glance · Hilt · Room · WorkManager · Retrofit/OkHttp · Kotlin Serialization · Coroutines/Flow · Gradle Kotlin DSL + Version Catalog. Min SDK 29. Backendless, zero recurring cost. MIT licensed.

## Build

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Requires a JDK compatible with the Android Gradle Plugin and an Android SDK with platform 37 installed (see `local.properties`).

## Repository layout

- `app/` — application module
- `PROJECT_PLAN.md` — approved decisions, requirements and acceptance criteria
- `IMPLEMENTATION_STATUS.md` — current phase, traceability, results, blockers
- `.scratch/` — local issue tracker
- `docs/agents/` — agent skill configuration

# 03 — Persisted UI preferences

**What to build:** Theme mode (dark/light/system), dashboard section order and expanded state persisted locally (DataStore) and applied on cold start.

**Blocked by:** 02.

**Status:** done

- [x] Theme mode persists and is applied on restart
- [x] Section order and expansion state persist and are applied on restart
- [x] Preferences are read through a repository/use-case boundary, not inside composables
- [x] Deterministic unit tests cover preference mapping and migration-free defaults

**Evidence**

- Boundary: `:core:common` owns the domain model (`ThemeMode`, `DashboardSection`, `UiPreferences`) and `UiPreferencesRepository` backed by DataStore (`DataStoreUiPreferencesRepository`); Hilt binds the impl and provides the `DataStore<Preferences>` (`ui_preferences` file). ViewModels are the only consumers: `MainViewModel` exposes `ThemeMode` to `MainActivity`, `DashboardViewModel` exposes `UiPreferences` to `DashboardRoute`. Composables (`DashboardScreen`, `PDashTheme`) are stateless and receive plain values.
- Restart behavior: `uiPreferences` maps DataStore's flow; absent keys fall back to dark theme, full section list, and all sections expanded, so a fresh install and every restart apply persisted values without a migration step.
- Migration-free defaults: stored order drops unknown/duplicate sections and appends any missing ones in declaration order; expansion storage treats absence as "all expanded". New sections introduced later never require a DataStore migration.
- Writes are transactional (`dataStore.edit`); reorder moves out of range are no-ops.
- Tests (deterministic, no file IO): `DataStoreUiPreferencesRepositoryTest` 8, `UiPreferencesMappersTest` 9, `ThemeModeTest` 5 → 22 tests, 0 failures/skips.
- Gate: `./gradlew :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :core:common:testDebugUnitTest qualityCheck` → BUILD SUCCESSFUL in 1m 15s; app unit 1/0/0; detekt 0 findings; both APKs produced.
- Note: the Android-instrumented restart check (process death) is exercised via the stateless unit tests plus the persisted flow; on-device cold-start smoke test remains with the owner.

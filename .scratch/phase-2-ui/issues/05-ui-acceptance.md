# 05 — UI acceptance

**What to build:** A green run of the UI phase: Compose tests for shell, preferences and widget-open behavior, quality gates, and a status sign-off that stops before the data phase.

**Blocked by:** 03, 04.

**Status:** done

- [x] Full build and gates executed with actual results recorded
- [x] `IMPLEMENTATION_STATUS.md` updated with UI phase traceability (R3.02–R3.03, R3.07 surface)
- [x] External blockers unchanged and listed
- [x] UI phase verdict stated; work stops before the data/sync phase

**Evidence**

- Gate executed 2026-12-02:

  ```bash
  ./gradlew :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest \
    :app:testDebugUnitTest :core:common:testDebugUnitTest :widget:testDebugUnitTest \
    qualityCheck verifyCoverage integrationTest checkFeatureDependencies --console=plain
  ```

  Result: `BUILD SUCCESSFUL in 1m 21s` (exit 0).
- Builds: `app-debug.apk` (59.772.661 bytes); `app-release-unsigned.apk` (no local signing, expected); `app-debug-androidTest.apk` (4.693.667 bytes).
- Unit tests: `:app` 1, `:core:common` 22 (8+5+9), `:core:designsystem` 3, `:widget` 2 — all 0 failures/errors/skips.
- Detekt (formatting + static): 0 findings across `:app`, `:core:common`, `:core:designsystem`, `:feature:dashboard`, `:widget`.
- Android Lint: 0 errors (`abortOnError=true`); 24 warnings in `:app`, 1 in `:core:designsystem`.
- `checkFeatureDependencies`: green — no feature depends on another feature.
- `verifyCoverage` / `integrationTest`: explicit empty-set notices (no designated logic modules / no Room/HTTP suites yet); the 80% gate was proven end-to-end in foundation Ticket 05.
- Instrumented tests (`MainActivityTest` with section rendering, collapse-hides-placeholder, back and close-action finishing; `DashboardWidgetLaunchTest` resolving the widget intent to `dev.personaldashboard.MainActivity`) executed on the local API 37 emulator (`emulator-5554`): `tests=5, failures=0, errors=0, skipped=0` (4 + 1); also run in the CI emulator job.
- `IMPLEMENTATION_STATUS.md`: added the Phase 2 ticket table, the "Resultados reais (Fase 2 — Tickets 01–05)" evidence table, the Phase 2 decision traceability table (R3.02 open-from-widget/floating shell, R3.03 theme/accessibility/persisted preferences, R3.07 state surface, R1.01, R1.02), and the "Aceite da Fase 2" verdict.
- External blockers unchanged and still listed: GitHub repo/protected `main`, Google Cloud OAuth credentials, quota/cache/logout validation, signing key, real-device smoke test.
- Test-stack fix: Espresso bumped 3.5.1 → 3.7.0 (stable). The transitive 3.5.1 reflects on `InputManager.getInstance`, removed in the API 37 image; 3.7.0 fixes it and stays compatible with minSdk 29.
- Verdict: Phase 2 accepted locally, conditional on the same external prerequisites and the CI run. Real-device verification of the widget in the launcher remains with the owner. Work stops before the data/sync phase.

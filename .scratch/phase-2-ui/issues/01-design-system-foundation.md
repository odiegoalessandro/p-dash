# 01 — Design system foundation

**What to build:** A shared Material 3 theme owned by `:core:designsystem` — dark by default, light/system selectable — with deterministic theme-mode resolution and Compose previews. The app consumes it; the duplicate local theme is removed.

**Blocked by:** none.

**Status:** done

- [x] `:core:designsystem` exposes `PDashTheme` with `ThemeMode` (DARK default, LIGHT, SYSTEM) and its own dark/light color schemes
- [x] The app consumes the shared theme and the local duplicate theme is gone
- [x] Theme-mode resolution is deterministic and unit-tested
- [x] Dark and light Compose previews exist
- [x] `qualityCheck`, build and unit tests pass

**Evidence (2026-12-02):**

- `:core:designsystem` now carries `PDashTheme(themeMode: ThemeMode = ThemeMode.DARK)`, `ThemeMode` with `isDark(systemInDarkTheme)`, dark/light color schemes, typography, and `PDashThemeDarkPreview`/`PDashThemeLightPreview`.
- `app/src/main/java/dev/personaldashboard/ui/theme/Theme.kt` deleted; `MainActivity` consumes `dev.personaldashboard.core.designsystem.theme.PDashTheme`.
- `ThemeModeTest` — 3 tests, 0 failures (DARK always dark, LIGHT never dark, SYSTEM follows the OS setting).
- Gates: `./gradlew :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest qualityCheck` → BUILD SUCCESSFUL; app unit tests 1/0/0, designsystem unit tests 3/0/0, detekt 0 findings.

Note: theme-mode resolution reads `LocalConfiguration.current.uiMode` rather than `isSystemInDarkTheme`, because the latter did not resolve on the current Compose foundation artifact.

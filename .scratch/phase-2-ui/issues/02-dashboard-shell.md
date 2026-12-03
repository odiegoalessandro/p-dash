# 02 — Dashboard shell

**What to build:** Replace the placeholder entry screen with a dialog-style floating, scrollable dashboard hosted by `:feature:dashboard`. Closes on back or outside tap; the launcher/standard shortcut still opens it.

**Blocked by:** 01.

**Status:** done

- [x] Dashboard UI lives in `:feature:dashboard`, not in `:app`
- [x] Activity uses a floating dialog theme and closes on back or outside tap
- [x] Content is vertically scrollable with reusable section containers
- [x] Launcher/standard app shortcut opens the dashboard
- [x] Compose UI test asserts the dashboard displays and back closes it

**Evidence (2026-12-02):**

- `:feature:dashboard` owns `DashboardScreen` (title + close action + five `SectionCard` placeholders) and PT-BR strings; `:app` only wires it (`MainActivity` → `PDashTheme { DashboardScreen(onClose = ::finish) }`).
- `Theme.PDash.Dialog` (`windowIsFloating`, `windowCloseOnTouchOutside`, dim) applied to `MainActivity`; `setFinishOnTouchOutside(true)` closes on outside tap; system back finishes the activity.
- Content is a `Column` with `verticalScroll` inside a width-filling card with a max height; `SectionCard` is the reusable section container.
- The existing MAIN/LAUNCHER intent filter (standard app shortcut) still opens `MainActivity`, so the dashboard remains reachable.
- `MainActivityTest` (instrumented, `createAndroidComposeRule`) asserts all five sections display, back destroys the activity, and the close action destroys it. Executed on the local API 37 emulator (`emulator-5554`, 4/4 passing) and in the CI emulator job.
- Gates: `./gradlew :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest qualityCheck` → BUILD SUCCESSFUL; detekt 0 findings; debug and androidTest APKs produced.

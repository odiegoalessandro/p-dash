# 04 — 1×1 Glance widget

**What to build:** A 1×1 home-screen widget (Jetpack Glance) that opens the dashboard without requiring network access.

**Blocked by:** 02.

**Status:** done

- [x] Widget receiver and provider registered for a 1×1 layout
- [x] Tapping the widget opens the dashboard Activity
- [x] Widget renders with no network dependency
- [x] A preview and a Compose/Glance test cover the open action

**Evidence**

- New `:widget` library module (Glance 1.2.0): `PDashWidget` (`GlanceAppWidget`) renders a centered tinted vector icon on the themed surface; `PDashWidgetReceiver` (`GlanceAppWidgetReceiver`) is declared in the module manifest with the `APPWIDGET_UPDATE` intent-filter and `android.appwidget.provider` meta-data pointing at `res/xml/pdash_widget_info.xml`.
- 1×1 layout: `minWidth`/`minHeight` 40dp, `targetCellWidth`/`targetCellHeight` 1, `resizeMode="none"`, `widgetCategory="home_screen"`, `updatePeriodMillis="0"`; initial view uses Glance's bundled `glance_default_loading_layout`.
- Open action: `DashboardLauncher.intent(packageName)` targets `dev.personaldashboard.MainActivity` (launcher entry point kept) with `FLAG_ACTIVITY_NEW_TASK`; the widget applies it via `actionStartActivity` on the whole cell. The `:widget` module has no `:app` dependency (target referenced by stable class name).
- No network dependency: the widget renders only from bundled resources/theme; nothing is fetched or read from a repository before display.
- Preview: `PDashWidget.providePreview` (Glance 1.2.0) supplies the widget-picker preview composable.
- Tests: `:widget` unit test `DashboardLauncherTest` 2/0/0; `:app` instrumented `DashboardWidgetLaunchTest` asserts the built intent's component is `dev.personaldashboard.MainActivity` and resolves via `PackageManager` — executed on the local API 37 emulator (passing) and in the CI emulator job.
- Verified merges: app debug manifest contains the receiver plus `appwidget.provider` meta-data; MainActivity keeps its MAIN/LAUNCHER filter.
- Gate: `:widget:assembleDebug :widget:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` → BUILD SUCCESSFUL; full `qualityCheck` (Detekt + Android Lint, including `:widget`) → BUILD SUCCESSFUL.

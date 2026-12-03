# 02 — Glance 2×2 layout

**What to build:** A Glance home-screen widget (`BriefWidget`) rendered at 2×2: three stacked blocks — weather, next event, pending tasks — using the ticket-01 summary. Tap anywhere opens the dashboard activity (reuse `DashboardLauncher`). Provide a `providePreview` for the launcher picker. Dark-first theme coherent with the app; PT-BR strings. The existing 1×1 `PDashWidget` stays unchanged and its receiver untouched.

**Blocked by:** 01

**Status:** pending

- [ ] `BriefWidget` (`GlanceAppWidget`) renders the three blocks stacked for 2×2
- [ ] Tap opens the dashboard activity via `DashboardLauncher`; action has a content description (W5)
- [ ] `providePreview` renders for the widget picker
- [ ] New `GlanceAppWidgetReceiver` registered with `brief_widget_info.xml` (`targetCellWidth/Height` = 2, resizable in height per W2)
- [ ] PT-BR strings for block labels and states; no hardcoded user-facing text
- [ ] Dark-first colors matching the app theme; contrast adequate
- [ ] Robolectric/Glance tests cover the 2×2 composition and the tap action
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

Adding the Brief widget to the home screen shows weather, next event and pending tasks in a 2×2 card, and tapping it opens PDash.

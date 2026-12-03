# 04 — Update strategy

**What to build:** Keep the widget current without a new scheduling policy (W6). Recompose the widget when cached data changes (collect the summary flow and call `updateAll` / `update` on the specific widget), and refresh best-effort on the existing WorkManager cadence. No new periodic worker, no network from the widget.

**Blocked by:** 02

**Status:** pending

- [ ] Cached-data changes push widget updates (observer tied to the summary flow, scoped and cancelled correctly on process death)
- [ ] Widget refreshes on the existing sync cadence without adding a new scheduling policy
- [ ] No network request is issued from the widget path
- [ ] Updates are limited to when the computed summary actually changes (avoid redundant redraws)
- [ ] Tests cover: update triggered on summary change, no update when unchanged
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

The widget reflects fresh cached data shortly after it changes and during normal sync, with no extra battery/scheduling footprint.

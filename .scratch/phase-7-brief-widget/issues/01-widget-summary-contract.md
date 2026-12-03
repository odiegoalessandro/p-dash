# 01 — Widget summary contract

**What to build:** A single read-only summary source that the Brief widget consumes: current weather (temperature, condition, location, freshness), next calendar event (title, start time, relative day) and pending task count. Expose it as a `Flow<WidgetSummary>` composed from the existing repositories — no new data source, no network call, no business logic beyond projecting cached state. Data degrades per block to explicit `Empty`, `Stale` or `Offline` states (never fabricated values). Define the contract in a module the widget can depend on without pulling Compose feature screens.

**Blocked by:** —

**Status:** pending

- [ ] `WidgetSummary` exposes weather, next-event and pending-task blocks, each with an explicit state (available / empty / stale / offline)
- [ ] Built only from existing repository flows (weather cache, calendar cache, tasks cache); no network call originates in the widget
- [ ] Account-scoped: reads the current account's cached rows and renders nothing fabricated when no account is signed in
- [ ] Per-block `Stale` is derived from the existing `Freshness` model (FRESH/STALE/EXPIRED)
- [ ] Unit tests cover: full data, each block empty, stale weather, no signed-in account
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

The widget has one well-defined, test-covered summary contract that mirrors current cached state and never invents values.

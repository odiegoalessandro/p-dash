# Phase 7 — Brief widget (data-bearing) — spec pointer

**R3.02 amended by the owner on 2026-12-03.** In addition to the existing 1×1
launcher widget (R3.02-A, already shipped), PDash ships a "Brief" home-screen
widget that summarizes basic information and opens the app on tap — the
Samsung-Brief-like product shape the owner described.

The amendment is recorded in `PROJECT_PLAN.md` (R3.02 row and revision
history 1.1.0). This phase implements it; it does not change any other
decision.

## Scope

- **Content (fixed trio):** current weather, next calendar event, pending
  task count.
- **Sizes:** 2×2 (stacked) and 4×2 (wide).
- **Read-only:** the widget reads existing cached Room data through the
  current repositories; it never blocks on the network and adds no business
  or synchronization logic.
- **Tap:** opens the dashboard activity (same target as the 1×1 widget).
- **Themes:** dark-first, coherent light theme, PT-BR strings.
- **1×1 launcher widget stays** unchanged.

## Out of scope

- Widget configuration/favorites screen (the trio is fixed).
- New data sources, sync policy, notifications.
- Writing data from the widget.

## Decisions approved by the owner (2026-12-03)

| # | Decision |
|---|---|
| W1 | The Brief widget shows exactly three blocks: weather, next event, pending tasks. |
| W2 | Sizes are 2×2 (stacked blocks) and 4×2 (wide, horizontal blocks). |
| W3 | Data is read-only from cached Room state via existing repositories; no network call originates in the widget. |
| W4 | Stale/offline/empty data degrades per block to a short, explicit state; the widget never shows fabricated live values. |
| W5 | Tapping anywhere opens the dashboard activity; a content description announces the action. |
| W6 | Updates are pushed when cached data changes and refreshed best-effort on the existing WorkManager cadence; no new scheduling policy. |

## Tickets

| # | Ticket | Blocked by |
|---|---|---|
| 01 | Widget summary contract: read-only flows for weather, next event and pending tasks | — |
| 02 | Glance 2×2 layout: stacked blocks, theme, tap-to-open, preview, PT-BR strings | 01 |
| 03 | Glance 4×2 layout: wide horizontal blocks, responsive to both sizes | 02 |
| 04 | Update strategy: recompose on cached-data changes, periodic best-effort refresh | 02 |
| 05 | States and accessibility: per-block empty/offline/stale, descriptions, contrast, font scaling | 02, 03 |
| 06 | Phase acceptance: Glance/instrumented tests, full gate, device pass, docs | 01–05 |

## Quality bar per ticket

Same as every phase:

- New behaviour covered by unit or Compose/Glance tests; existing tests kept green.
- `qualityCheck` (Detekt + Android Lint) and coverage gates passing.
- PT-BR strings, accessibility (touch targets, contrast, font scaling).
- No business-logic changes beyond the read-only summary; no weakening of tests
  or gates; no `@Suppress`.
- A ticket is only committed when it builds and its tests pass.

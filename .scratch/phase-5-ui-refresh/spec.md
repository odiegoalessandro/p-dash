# Phase 5 — UI refresh (design system, dashboard, settings) — spec pointer

The authoritative spec and decision record is `PROJECT_PLAN.md` at the repo root.
This phase implements the UI-facing refinement of roadmap item 3 ("Design system,
dashboard, widget e navegação") **inside the approved baseline**; it does not
change the baseline or add business scope.

## Covered requirements

- **R3.03**: dark theme by default (light/system optional), expandable and
  reorderable sections, persisted UI preferences, PT-BR, Material 3
  accessibility and font scaling.
- **R3.02 (chrome)**: the floating dialog Activity panel and its header.
- **R3.07 (surface)**: per-section states and a pending-count / offline
  indicator.

## Out of scope

- New data sources, synchronization policy, conflict handling, notifications.
- The data-bearing "Brief" widget — that is **Phase 7** and needs its own
  explicit R3.02 amendment before any code (approved by the owner on 2026-12-03;
  Phase 6 is the incremental UI polish in between).
- Any change to the baseline in `PROJECT_PLAN.md`.

Summaries and the sync chip read **existing** state only; no business logic is
added.

## Decisions approved by the owner (grilled 2026-12-03)

| # | Decision |
|---|---|
| D1 | Density: balanced — clear grouping, comfortable spacing. |
| D2 | Collapsed section shows the title plus a one-line summary. |
| D3 | Settings grouped into collapsible categories. |
| D4 | Header: title + icon actions (gear, close); icons only where the affordance is obvious. |
| D5 | Reordering lives only in Settings — remove the ↑/↓ controls from dashboard cards. |
| D6 | First-launch default: Weather + Calendar expanded, others collapsed (curated). |
| D7 | Cards: filled tonal, 16dp corner radius, no heavy elevation. |
| D8 | Palette: dark-first — near-black surfaces, near-white text, teal blue→green accent; subtle gradients on the app background and a single accent (title/primary). Light theme kept coherent. |
| D9 | Settings groups (4): Conta · Integrações · Aparência · Notificações. |
| D10 | Discreet sync/offline chip in the dashboard header (pending outbox count + connectivity; no sync logic). |

## Contracts introduced

- `DashboardSectionCard` gains an optional `summary` slot rendered when the
  section is collapsed. Each feature screen supplies its summary from its own
  state; no new data source.
- `SectionHostActions` drops the move callbacks; reordering is Settings-only.
- `UiPreferences` first-launch default becomes `expandedSections = { WEATHER, CALENDAR }`
  (persisted values for existing users are preserved).
- A small `SyncStatus` provider (outbox pending count + connectivity) feeds the
  header chip. No business/sync logic added.

## Tickets

| # | Ticket | Blocked by |
|---|---|---|
| 01 | Design tokens: dark-first teal palette, gradients, 16dp card shape | — |
| 02 | Filled tonal cards + declutter section headers (remove ↑/↓) | 01 |
| 03 | Collapsed section summaries + curated first-launch default | 02 |
| 04 | Dashboard chrome: icon header + background gradient | 01, 02 |
| 05 | Discreet sync/offline chip | 04 |
| 06 | Settings: four collapsible groups | 01, 02 |
| 07 | Polish: expand/collapse animation, state consistency, accessibility, acceptance | 03, 04, 05, 06 |

## Quality bar per ticket

Every ticket lands as an atomic, tested increment:

- New behaviour covered by unit or Compose tests; existing tests kept green.
- `qualityCheck` (Detekt + Android Lint) and coverage gates passing.
- PT-BR strings, accessibility (touch targets, contrast, font scaling).
- No business-logic changes; no weakening of tests or gates.

A ticket is only committed when it builds and its tests pass.

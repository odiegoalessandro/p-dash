# Phase 6 — UI polish II (declutter & consistency) — spec pointer

Authorized by the owner on 2026-12-03, after Phase 5 closed. This phase stays
**inside the approved baseline** (R3.03 interface and accessibility; R3.07
surface states) and does not add business scope, data sources, or sync logic.

## Goal

Make the app visibly prettier, friendlier, and less cluttered in small,
atomic, tested increments. Every ticket must produce a visible difference on
its own and must build, pass `qualityCheck`, and keep all tests and coverage
gates green before it is committed.

## Out of scope

- The data-bearing "Brief" widget — that is **Phase 7** (R3.02 amended
  2026-12-03).
- New integrations, synchronization policy, conflict handling, notifications.
- Reversing any Phase 5 decision D1–D10 (filled tonal 16dp cards, collapsible
  sections with one-line summaries, icon-only dashboard header, Settings-only
  reordering, curated first-launch expansion, dark-first teal palette, four
  settings groups, discreet sync/offline chip).

## Decisions approved by the owner (2026-12-03)

| # | Decision |
|---|---|
| E1 | Duplicated controls live in Settings only. The dashboard no longer repeats News toggles, the Tasks list picker, or Calendar management; cards link to Settings instead. |
| E2 | Settings matches the dashboard chrome: title + icon actions, same background treatment; each group gets a leading icon, a one-line summary, animated disclosure, and a TalkBack state description. Inner titles that repeat the group name are removed. |
| E3 | Feedback is unified: one inline error banner with friendly PT-BR copy and a "Tentar novamente" action; empty states are centered with an icon, a short message, and an optional action. |
| E4 | One freshness signal per section. Keep the discreet sync/offline chip (D10); do not stack a freshness badge, an "Atualizado às" line, and an offline notice together. |
| E5 | Refresh is icon-only per section; the manual refresh surface moves under Settings > Integrações. |
| E6 | Typography: extend the theme with explicit title/body/label tokens and apply them consistently instead of relying on Material defaults. |
| E7 | Inputs use Material date/time pickers and unit-labeled numeric controls instead of raw text formats (`AAAA-MM-DD`, `aaaa-mm-ddThh:mm`). |

## Tickets

| # | Ticket | Blocked by |
|---|---|---|
| 01 | Settings chrome parity: icon actions + shared background, drop repeated inner group titles | — |
| 02 | Settings groups enriched: leading icons, one-line summaries, animated disclosure, state description | 01 |
| 03 | Typography tokens: explicit title/body/label hierarchy applied across screens | — |
| 04 | Unified error feedback: friendly copy + inline banner with "Tentar novamente" | — |
| 05 | Friendly empty states: centered icon + message + optional action | 04 |
| 06 | Section iconography + a single freshness signal per card | 03 |
| 07 | De-duplicate dashboard controls: News toggles, Tasks list picker and Calendar management live only in Settings | 02 |
| 08 | Refresh consolidation: icon-only refresh per card; manual refresh under Settings > Integrações | 07 |
| 09 | Date/time pickers for Calendar events and Task due dates | 03 |
| 10 | Weather thresholds with units and steppers instead of unlabeled text fields | 03 |
| 11 | Sync-state semantics: pending stays calm; conflict/failure read as errors | 04 |
| 12 | Attribution consistency: one treatment for Open-Meteo/YouTube credits | — |
| 13 | Phase acceptance: full gate, device pass, status and tracker updated | 01–12 |

## Quality bar per ticket

Every ticket lands as an atomic, tested increment:

- New behaviour covered by unit or Compose tests; existing tests kept green.
- `qualityCheck` (Detekt + Android Lint) and coverage gates passing.
- PT-BR strings, accessibility (touch targets, contrast, font scaling).
- No business-logic changes; no weakening of tests or gates; no `@Suppress`.
- A ticket is only committed when it builds and its tests pass.

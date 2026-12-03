# Phase 2 — UI foundation (design system, dashboard, widget, navigation) — spec pointer

The authoritative spec and decision record is `PROJECT_PLAN.md` at the repo root.

This effort covers **roadmap item 3** ("Design system, dashboard, widget e navegação") and the UI-facing parts of R3.02, R3.03 and R3.07, for PDash 1.0.0:

- R3.02: 1×1 widget opens a dialog-themed, scrollable Activity; closes on back or outside tap; a standard launcher shortcut is the fallback.
- R3.03: dark theme by default; light/system optional; expandable and reorderable dashboard sections; persisted UI preferences; PT-BR strings; Material 3 accessibility and font scaling.
- R3.07 (UI surface): per-section timestamp and empty/stale/error/offline states, pending counter, retry and conflict entry points — wired as the feature data arrives in later phases.

Business data (weather, news, YouTube, Google Tasks/Calendar, sync) is **out of scope** here and arrives in later roadmap items. Sections in this phase render from injected state and placeholder content, never fabricated live data.

Approved stack constraints that apply: Kotlin, Jetpack Compose, Jetpack Glance, Material 3, Hilt, DataStore, Gradle convention plugins, Detekt/Lint gates (R1.01–R1.05, R1.08–R1.09).

## Tickets

| # | Ticket | Blocked by |
|---|---|---|
| 01 | Design system foundation (theme tokens, typography, previews) | — |
| 02 | Dashboard shell (floating dialog Activity, scroll, navigation, shortcut fallback) | 01 |
| 03 | Persisted UI preferences (theme mode, section order, expansion) | 02 |
| 04 | 1×1 Glance widget opening the dashboard | 02 |
| 05 | UI acceptance (Compose tests, gates, status sign-off) | 03, 04 |

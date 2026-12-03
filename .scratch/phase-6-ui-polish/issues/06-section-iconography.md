# 06 — Section iconography and one freshness signal

**What to build:** Add a small leading icon to each dashboard section title (Weather, News, YouTube, Tasks, Calendar) via the shared section card. Collapse the duplicated freshness information into a single signal per card (keep the discreet sync/offline chip, D10): do not show a freshness badge, an "Atualizado às" line, and an offline notice stacked together.

**Blocked by:** 03

**Status:** pending

- [ ] `SectionCard` supports a leading title icon; all five sections pass one
- [ ] Each card shows a single freshness/offline signal derived from existing state
- [ ] The sync chip (D10) is unchanged
- [ ] Compose tests cover the icon presence and the single-signal rule
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

Sections are recognizable at a glance, and freshness information is not repeated.

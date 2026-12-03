# 11 — Sync-state semantics

**What to build:** Distinguish sync states by color and icon: pending stays calm/neutral, conflict and failed-permanent read as errors (error color + icon), retry-scheduled reads as warning. Apply consistently to the dashboard sync chip and Calendar/Tasks day lists where states are shown.

**Blocked by:** 04

**Status:** pending

- [ ] Pending, retry-scheduled, conflict, and failed states have distinct, accessible treatments
- [ ] Conflict/failure use the theme error color, not the tertiary accent
- [ ] The sync chip's discreet look (D10) is preserved for the calm state
- [ ] Tests cover the mapping from state to visual treatment
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

A conflict or failure is visually unmistakable without reading the label.

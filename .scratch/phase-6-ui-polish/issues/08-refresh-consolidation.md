# 08 — Refresh consolidation

**What to build:** Make per-section refresh an icon-only action in the card header with a PT-BR content description, and move the manual refresh surface under Settings > Integrações. Behavior and scheduling are unchanged; only the surface moves.

**Blocked by:** 07

**Status:** pending

- [ ] Each card's refresh is an icon-only header action with a PT-BR description
- [ ] The manual refresh component lives under Settings > Integrações
- [ ] Existing refresh behavior and callbacks are preserved
- [ ] Compose tests cover the icon action and the relocated manual refresh
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

Card headers are lighter, manual refresh has one home, and refresh still works.

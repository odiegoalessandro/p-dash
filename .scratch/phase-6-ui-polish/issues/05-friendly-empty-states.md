# 05 — Friendly empty states

**What to build:** Add a shared, centered empty-state component (icon + one-line message + optional action) and use it in Weather, News, YouTube, Tasks and Calendar where an empty list or no-data state is shown. Keep the existing meaning of each state; only the presentation changes.

**Blocked by:** 04

**Status:** pending

- [ ] Shared empty-state component exists with icon, message, optional action
- [ ] All five sections use it for their empty states
- [ ] Copy is friendly PT-BR (no raw error/technical text)
- [ ] Compose tests cover the icon, message, and optional action for at least two sections
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

Empty sections look intentional and centered rather than a stray left-aligned sentence.

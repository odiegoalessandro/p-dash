# Foundation — spec pointer

The authoritative spec and decision record for this work is `PROJECT_PLAN.md` at the repo root.

This effort covers **Phase 1: Foundation** only (implementation brief §17 / roadmap item 1). It does not implement weather, news, YouTube, Google Tasks, Google Calendar, or synchronization business logic.

Baseline decisions applied here (owner-approved):
- Reset to a clean baseline; discard the legacy mock dashboard/widget/Room/repositories.
- Multi-module `core/` + `feature/` structure.
- Namespace/applicationId `dev.personaldashboard`.
- Kotlin Serialization (no Moshi).
- No GPS, no camera dependencies.

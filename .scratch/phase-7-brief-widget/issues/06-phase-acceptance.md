# 06 — Phase acceptance

**What to build:** Integrated verification of Phase 7: full quality gate, coverage, Glance/instrumented suite, a device/emulator pass over both widget sizes and every degraded state, and the recorded phase verdict with the tracker and `IMPLEMENTATION_STATUS.md` updated.

**Blocked by:** 01–05

**Status:** pending

- [ ] Full gate (`qualityCheck verifyCoverage testDebugUnitTest :app:assembleDebug :app:compileDebugAndroidTestKotlin`) green with recorded results
- [ ] Glance/instrumented suite green on the CI emulator
- [ ] Device/emulator pass confirms 2×2 and 4×2 layouts, tap-to-open, and empty/offline/stale blocks
- [ ] Accessibility spot-check: TalkBack descriptions, contrast, font scaling
- [ ] 1×1 launcher widget confirmed unchanged
- [ ] No test or gate weakened; no `@Suppress`; coverage on logic modules still ≥80%
- [ ] `IMPLEMENTATION_STATUS.md`, this tracker and `CONTEXT.md` updated with the verdict
- [ ] R3.02 amendment traceability recorded (spec ↔ tickets ↔ delivered surfaces)

**Acceptance**

The phase gate is green with real evidence and every Phase 7 decision W1–W6 is demonstrably delivered.

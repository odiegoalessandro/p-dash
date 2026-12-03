# 13 — Phase 6 acceptance

**What to build:** Integrated verification of Phase 6: full quality gate, coverage, instrumented suite, a device/emulator pass over every polished surface, and the recorded phase verdict with the tracker and `IMPLEMENTATION_STATUS.md` updated.

**Blocked by:** 01–12

**Status:** pending

- [ ] Full gate (`qualityCheck verifyCoverage testDebugUnitTest :app:assembleDebug :app:compileDebugAndroidTestKotlin`) green with recorded results
- [ ] Instrumented suite green on the CI emulator
- [ ] Device/emulator pass confirms Settings chrome, groups, error/empty states, iconography, deduplicated controls, refresh, pickers, thresholds, sync semantics and attribution
- [ ] Accessibility spot-check: TalkBack labels/state, touch targets, contrast, font scaling
- [ ] No test or gate weakened; no `@Suppress`; coverage on logic modules still ≥80%
- [ ] `IMPLEMENTATION_STATUS.md`, this tracker and `CONTEXT.md` updated with the verdict

**Acceptance**

The phase gate is green with real evidence and every Phase 6 decision E1–E7 is demonstrably delivered.

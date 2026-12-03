# 04 — Formatting + static analysis gates

**What to build:** Automated formatting validation, Detekt, and Android Lint configured across all modules, enforceable by a single check task.

**Blocked by:** 01 — Clean baseline & Gradle foundation; 03 — Multi-module structure.

**Status:** done

- [x] Formatting check enforced in the build
- [x] Detekt configured with a baseline across modules
- [x] Android Lint configured
- [x] A single verification task runs all three and passes
- [x] Warnings are not suppressed merely to make the gates pass

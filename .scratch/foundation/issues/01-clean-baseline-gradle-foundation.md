# 01 — Clean baseline & Gradle foundation

**What to build:** A clean, reproducible Gradle baseline. The legacy mock implementation is removed and the project is reconfigured from a version catalog. Building produces a minimal installable app that runs, and its unit tests pass.

**Blocked by:** None — can start immediately.

**Status:** done

- [x] Legacy mock dashboard/widget/Room/repositories and out-of-scope dependencies (GPS location, camera, Moshi) are removed
- [x] Root Gradle Kotlin DSL plus a version catalog pinning stable, mutually compatible versions
- [x] minSdk 29; compileSdk/targetSdk stable and compatible with the approved stack
- [x] namespace and applicationId are `dev.personaldashboard`
- [x] Minimal app assembles and its unit tests pass
- [x] MIT LICENSE, `.gitignore`, README, and an `IMPLEMENTATION_STATUS.md` skeleton are present

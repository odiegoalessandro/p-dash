# 06 — CI quality gates

**What to build:** A GitHub Actions pull-request workflow that runs every mandatory gate and goes green on the default branch.

**Blocked by:** 04 — Formatting + static analysis gates; 05 — Test & coverage infrastructure.

**Status:** blocked — awaiting a GitHub repository and remote (workflow cannot be observed green locally)

- [x] PR workflow runs formatting, Android Lint, Detekt, unit tests, integration tests, coverage verification, instrumented tests on an emulator, and the Gradle build
- [x] Required checks are documented as a branch-protection prerequisite
- [x] No secrets are available to the pull-request workflow
- [ ] The workflow run is observed green and the actual result is reported — **blocked**

## Evidence

- Workflow: `.github/workflows/ci.yml` — three jobs:
  - `static-analysis`: `./gradlew qualityCheck` (Detekt + detekt-formatting + Android Lint).
  - `tests-and-build`: `./gradlew testDebugUnitTest`, `./gradlew integrationTest`, `./gradlew verifyCoverage`, `./gradlew assembleDebug`.
  - `instrumented-tests`: `reactivecircus/android-emulator-runner@v2` (API 29, x86_64) running `./gradlew connectedDebugAndroidTest`.
- New aggregate gate: root `integrationTest` task runs every module's `integrationTest` task and prints an explicit notice while the set is empty (Room/HTTP suites arrive with their modules).
- Required checks: `.github/BRANCH_PROTECTION.md` lists the three job names and the exact manual branch-protection steps (pending).
- No secrets in the PR workflow: `permissions: contents: read`, no `secrets.*` reference, and GitHub withholds secrets from fork PRs.
- **Blocker:** this directory is not a Git repository and has no GitHub remote, so no workflow run exists to observe. This is recorded as an external prerequisite, not claimed as green. The local equivalents of every gate were executed and passed (see Tickets 04–05 and 08).

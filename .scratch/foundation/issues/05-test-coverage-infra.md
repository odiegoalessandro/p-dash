# 05 — Test & coverage infrastructure

**What to build:** A working test harness — unit and instrumented tests plus a coverage verification gate for designated logic modules (80% line threshold). A deterministic sanity test proves the harness works without live services or personal accounts.

**Blocked by:** 01 — Clean baseline & Gradle foundation; 03 — Multi-module structure.

**Status:** done

- [x] Unit and instrumented test infrastructure is configured
- [x] Coverage verification enforces an 80% line threshold on the designated logic modules
- [x] The current (empty) set of logic modules is documented so the gate is not silently meaningless
- [x] At least one deterministic sanity test proves the harness end to end
- [x] No tests depend on personal accounts or live external services

## Evidence

- Unit harness: JUnit 4 injected into every Android module via `configureTestDependencies()`.
- Instrumented harness: `androidTestImplementation` Compose BOM + `ui-test-junit4`; `MainActivityTest` uses `createAndroidComposeRule<MainActivity>()` (v2 API).
- Coverage gate: `pdash.logic-module` convention plugin registers `coverageVerification`/`coverageReport` (JaCoCo, LINE COVEREDRATIO ≥ 0.80). Root `verifyCoverage` aggregates them.
- Proven end to end on a temporary probe module (`:core:common` + `pdash.logic-module` + `Probe.kt`/`ProbeTest.kt`):
  - Fully covered → `coverageVerification` PASSED (`0 of 8` lines missed, 100%).
  - One uncovered function → FAILED with `lines covered ratio is 0.50, but expected minimum is 0.80`.
  - Classes but **no tests** → `coveragePrecondition` FAILED: "compiled classes but produced no JaCoCo execution data".
  - Probe removed and `:core:common` reverted to the empty set afterwards.
- Empty set documented: `verifyCoverage` prints "no logic modules are designated yet… Apply 'pdash.logic-module' to a module to activate it."
- No vacuous pass: a dedicated `coveragePrecondition` task fails when a designated module has zero compiled classes **or** produces no execution data. It runs before `coverageVerification`, which JaCoCo would otherwise skip (its own `onlyIf`) when there is no execution data.
- Deterministic sanity tests: `FoundationSanityTest` (JVM, `assertEquals(4, 2 + 2)`) and `MainActivityTest` (instrumented). No account or live-service dependency.
- `:app:assembleDebugAndroidTest` compiles; execution on an emulator is deferred to the CI workflow (ticket 06) since no local emulator is available.

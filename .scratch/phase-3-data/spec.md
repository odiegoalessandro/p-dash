# Phase 3 — Data foundation (Room, repositories, outbox, synchronization) — spec pointer

The authoritative spec and decision record is `PROJECT_PLAN.md` at the repo root.

This effort covers **roadmap item 4** ("Room, repositories, outbox, sincronização e testes de falhas/reinício") for PDash 1.0.0, operationalising:

- R1.02–R1.05: feature/core modules, MVVM + Repository + selective use cases, Room + transactional outbox + WorkManager, Hilt/Retrofit/OkHttp/Serialization/Coroutines.
- R1.08–R1.09: integration tests in the gate, 80% line coverage on logic modules, mandatory critical scenarios.
- R2.05, R2.07–R2.10: task calendar scoping, independent reminders, merge/conflict rules, ambiguous-create rules, refresh/retention constraints that the sync layer must honour.
- R3.04–R3.05, R3.07: one account at a time, account isolation, no sensitive backup, offline/dirty/pending/conflict state surface.
- R3.09 plus acceptance scenarios AC04, AC05, AC07, AC08, AC09 from `PROJECT_PLAN.md` §15.

Network integrations (Open-Meteo, RSS, YouTube, Google Tasks/Calendar APIs) and OAuth are **out of scope** here; they arrive in roadmap item 5. This phase builds the local data layer and the synchronization machinery, tested against fakes.

## Invariants

- Room is the only observable source for the UI; no network result is shown directly.
- A local mutation that must sync commits the entity change and its outbox operation **in the same transaction**.
- Every query is scoped by account; data never crosses accounts.
- Outbox operations persist across process termination and device restart; no silent discard of unsynced user data.
- Ambiguous remote creations are never retried blindly (Tasks) and use stable client-generated identifiers where supported (Calendar).
- Permanent errors stop retrying; transient errors back off exponentially; conflicts become explicit, user-resolvable state.
- No credentials, tokens, personal account data or locations are written to the repository.

## Tickets

| # | Ticket | Blocked by |
|---|---|---|
| 01 | Data modules & Room schema foundation (entities, DAOs, Hilt, JVM DB tests, coverage + integration gate) | — |
| 02 | Transactional outbox (atomic local mutation + operation, IDs, states, persistence) | 01 |
| 03 | Offline-first task repository and selective use cases | 02 |
| 04 | Synchronization engine core (error classification, backoff, ambiguous creates, stable IDs) | 03 |
| 05 | Conflict detection, field-level merge and manual resolution | 04 |
| 06 | WorkManager scheduling, restart recovery and phase acceptance | 05 |

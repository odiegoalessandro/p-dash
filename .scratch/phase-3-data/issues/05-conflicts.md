# 05 — Conflict detection, field-level merge and manual resolution

**What to build:** Base/local/remote comparison, independent-field merge, and explicit manual resolution when the same field or a concurrent deletion conflicts.

**Blocked by:** 04.

**Status:** done (2026-12-02)

- [x] Operations persist a base snapshot and remote version for comparison
- [x] Changes to independent fields merge without user action
- [x] Same-field changes and concurrent deletions become a conflict record preserving both versions
- [x] Conflict resolution applies the user's choice and resumes synchronization
- [x] Tests cover merge, both conflict kinds, and no silent data loss

**Evidence (2026-12-02)**

Implementation: mutations enqueue a `RemoteBaseline` (base payload + remote version) alongside the local payload through `OutboxWriter`; `RemoteBaseline` replaces the two loose nullable parameters, keeping the writer within Detekt's parameter limit. `OperationExecutor` fetches the remote snapshot before every update/delete and compares versions. When the version drifted, `TaskFieldMerger` performs a three-way JSON merge: a field changed only locally takes the local value, a field changed only remotely takes the remote value, and a field changed on both sides (or a deletion racing an edit, or a remote tombstone) becomes a conflict — never last-write-wins. Identity/metadata fields (`id`, `accountId`, `remoteId`, `remoteVersion`, `updatedAt`) never conflict; the local payload stays authoritative for them. Before a merge the remote snapshot's payload is decoded for `TASK` so a remotely deleted task is treated as a concurrent deletion. Conflicts are stored in `sync_conflicts` (both payloads, base snapshot, remote version, conflicting fields) and the operation is marked `CONFLICT` in the same transaction. `SyncConflictService.resolve` applies the user's choice atomically: LOCAL re-queues the operation (re-basing the remote version for a field conflict, or clearing the remote identity and converting the operation to `CREATE` when the remote copy was deleted); REMOTE applies the remote payload (or deletes the local row for a remote deletion/tombstone) and drops the conflicting operation. A resolved conflict is never re-applied. `RemoteBaseline` conversion is covered by the outbox and repository suites; the `SyncConflictKind`/`ConflictResolution` converters moved to `ConflictConverters` to keep each converter class within Detekt's size limit.

```bash
./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest --console=plain
# BUILD SUCCESSFUL in 51s (exit 0)
```

| Check | Result |
|---|---|
| `TaskFieldMergerTest` | 5 tests, 0 failures: independent edits merge; same-field edits are a conflict that keeps the local value; identical edits are not a conflict; metadata never conflicts; a field added only remotely is merged in |
| `SyncConflictDatabaseIntegrationTest` | 8 tests, 0 failures: independent edits auto-merge (local note + remote due date) and are sent merged; same-field edits are a visible conflict keeping both versions with the remote version untouched while unresolved; LOCAL resolution keeps the local version and resumes sync; REMOTE resolution commits the remote version and clears the conflict; concurrent remote deletion keeps local data and LOCAL resolution recreates the entity; a remote edit during delete conflicts and REMOTE restores the edited copy; LOCAL on that deletion deletes the edited remote; a resolved conflict is not resolved twice |
| `:core:synchronization` tests | 46 unit tests, 0 failures; `integrationTest` suite 26 tests, 0 failures |
| `:core:database` tests | 38 unit tests + 23 integration tests, 0 failures |
| Line coverage | `:core:synchronization` 490/529 = 92,6%; `:core:database` 281/304 = 92,4% — 80% gate unchanged |
| Detekt / Android Lint / `coverageVerification` / `:app` assemble + unit tests | Green |

**Acceptance**

- Local edit of notes and remote edit of due date merge automatically (`independentLocalAndRemoteEditsMergeAutomatically`, `independentFieldEditsMergeCleanly`).
- Local and remote edits to the same field produce a visible conflict, never last-write-wins (`sameFieldEditsAreAVisibleConflictThatKeepsBothVersions`, `sameFieldEditsAreReportedAsConflictsNoneWinsSilently`).
- Resolving a conflict commits the chosen version and clears the conflict state (`localResolutionKeepsTheLocalVersionAndResumesSynchronization`, `remoteResolutionCommitsTheRemoteVersionAndClearsTheConflict`, `remoteEditDuringDeleteConflictsAndRemoteChoiceRestoresTheEditedCopy`, `localChoiceOfADeletionConflictDeletesTheEditedRemote`, `concurrentRemoteDeletionKeepsLocalDataAndLocalResolutionRecreatesTheEntity`).

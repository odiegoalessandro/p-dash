# Branch protection prerequisites (PROJECT_PLAN R3.08)

The pull-request workflow in [`.github/workflows/ci.yml`](workflows/ci.yml) becomes
enforceable only when its jobs are configured as **required status checks** on the
protected `main` branch. This directory currently has no GitHub remote, so these
checks are defined but **not yet enforced**. The setup below is manual and has not
been performed.

## Required status checks

| Check name (job `name`) | Job id |
|---|---|
| Detekt, formatting & Android Lint | `static-analysis` |
| Unit & integration tests, coverage & build | `tests-and-build` |
| Instrumented tests (emulator) | `instrumented-tests` |

Together these cover every gate required by R1.08 (formatting, Detekt, Android
Lint, unit tests, integration tests, instrumented tests on an emulator, build) and
R1.09 (80% line coverage on designated logic modules).

## Manual setup steps (pending — not performed)

1. Create the GitHub repository and push the `main` branch.
2. Open **Settings → Branches → Add branch protection rule** (or **Add classic branch protection rule**).
3. Set **Branch name pattern** to `main`.
4. Enable **Require a pull request before merging**.
5. Enable **Require status checks to pass before merging**, then add the three
   check names from the table above.
6. Enable **Require branches to be up to date before merging**.
7. Do **not** require a second reviewer — R3.08 assigns the sole reviewer to the
   project owner.
8. Leave auto-merge disabled: R3.08 requires a manual merge by the owner.
9. In **Settings → General → Merge button**, allow **Squash merging** only.
10. Disable **Allow force pushes** and **Allow deletions** on `main`.

## Secrets

The PR workflow declares `permissions: contents: read` and references no
`secrets.*` value. GitHub also withholds secrets from `pull_request` runs
originating in forks. Signing material is introduced only in the trusted,
tag-triggered release workflow (Ticket 07), never here.

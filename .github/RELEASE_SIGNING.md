# Release signing setup (PROJECT_PLAN R3.08)

> **Status: pending — not performed.** No keystore, secret, environment, or
> repository setting has been created or configured. This document records the
> exact manual steps the project owner must run before a signed release can be
> produced. No signing material is committed to this repository.

## How signing works

`app/build.gradle.kts` reads four environment variables, set only inside the
trusted `release` workflow environment:

| Variable | Purpose |
|---|---|
| `PDASH_RELEASE_KEYSTORE` | Absolute path to the decoded keystore file |
| `PDASH_RELEASE_KEYSTORE_PASSWORD` | Keystore password |
| `PDASH_RELEASE_KEY_ALIAS` | Key alias inside the keystore |
| `PDASH_RELEASE_KEY_PASSWORD` | Password for that key |

When these are absent, `assembleRelease` produces an unsigned APK, so local
debug builds and pull requests never require signing material.

The tag-triggered workflow [`.github/workflows/release.yml`](workflows/release.yml)
decodes the keystore from a base64 secret into `$RUNNER_TEMP`, exports the four
variables, builds `:app:assembleRelease`, verifies the APK with `apksigner`, and
attaches it to a GitHub release. The pull-request workflow
([`workflows/ci.yml`](workflows/ci.yml)) never references these secrets.

## Exact manual steps (pending)

1. **Generate the keystore** (run locally; keep it out of the repository):

   ```bash
   keytool -genkeypair -v \
     -keystore pdash-release.keystore \
     -alias pdash \
     -keyalg RSA -keysize 4096 -validity 10000
   ```

2. **Base64-encode the keystore:**

   ```bash
   base64 -w0 pdash-release.keystore > pdash-release.keystore.b64
   ```

   On Windows PowerShell:

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("pdash-release.keystore")) > pdash-release.keystore.b64
   ```

3. **Create a protected environment** named `release` in the GitHub repository:
   **Settings → Environments → New environment → `release`**. Optionally add
   required reviewers and a tag-deployment policy restricting it to `v*`.

4. **Add the four secrets** to the `release` environment
   (**Settings → Environments → release → Environment secrets**):

   - `RELEASE_KEYSTORE_BASE64` — contents of `pdash-release.keystore.b64`
   - `RELEASE_KEYSTORE_PASSWORD`
   - `RELEASE_KEY_ALIAS` — `pdash`
   - `RELEASE_KEY_PASSWORD`

5. **Delete the local base64 file** and store the original keystore in a secure
   vault. Never commit either file (`.gitignore` already excludes `*.jks`,
   `*.keystore`, and `keystore.properties`).

6. **Trigger a release** by pushing a version tag, e.g.:

   ```bash
   git tag v0.1.0
   git push origin v0.1.0
   ```

Until steps 1–5 are completed, the release workflow will fail fast at its
"Check that every signing secret is present" step, by design.

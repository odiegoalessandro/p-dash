# 07 — Release workflow + signing placeholders

**What to build:** A trusted, tag-triggered workflow that produces a signed release APK, with all signing secrets externalized and never committed.

**Blocked by:** 06 — CI quality gates.

**Status:** blocked — workflow defined; execution requires a GitHub remote plus owner-provided secrets

- [x] A tag-triggered workflow builds a signed release APK (definition; not yet executed)
- [x] Keystore and signing secrets live only in the trusted workflow environment, never in the repository
- [x] Release signing placeholders are documented, with exact manual setup steps reported as pending
- [x] The report does not claim secrets or repository settings are configured unless verified

## Evidence

- Workflow: `.github/workflows/release.yml` — triggers on tags `v*`, uses the protected `release` environment, checks all four secrets exist, decodes the base64 keystore into `$RUNNER_TEMP`, builds `:app:assembleRelease`, verifies with `apksigner`, uploads the APK artifact, and publishes a release via `gh release create`.
- Signing wiring: `app/build.gradle.kts` reads `PDASH_RELEASE_KEYSTORE`, `PDASH_RELEASE_KEYSTORE_PASSWORD`, `PDASH_RELEASE_KEY_ALIAS`, `PDASH_RELEASE_KEY_PASSWORD`. When absent, the release build is unsigned (`app-release-unsigned.apk`); no secret is required for local or PR builds.
- Secrets stay out of the repo: `.gitignore` excludes `*.jks`, `*.keystore`, `keystore.properties`, `*.p12`, and `*.b64` (the base64 keystore form used for the secret); the PR workflow never references signing secrets.
- Manual setup documented in `.github/RELEASE_SIGNING.md` (keystore generation, base64 encoding, `release` environment, four secrets, tagging) and **explicitly marked pending — not performed**.
- **Blocker:** no GitHub repository/remote and no owner-supplied secrets exist, so no signed APK has been produced or observed. This is an external prerequisite, not a completed result.

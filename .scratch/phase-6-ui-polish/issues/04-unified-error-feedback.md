# 04 — Unified error feedback

**What to build:** Add one shared inline error banner (design-system component) showing a friendly PT-BR message and an optional "Tentar novamente" action. Replace the bare red `bodySmall` texts in Weather, News, YouTube, Tasks and Calendar with it. Replace developer-facing strings — the OAuth "register the Android client with the package and SHA-1" message and the YouTube quota explanation — with friendly copy. No new retry logic beyond wiring the banner action to the existing refresh callback.

**Blocked by:** —

**Status:** pending

- [ ] A reusable error banner component exists in `core:designsystem` with PT-BR copy and an optional retry action
- [ ] All five sections render failures through the banner; no raw red sentence remains
- [ ] `settings_google_failure_not_registered` and `youtube_quota_exceeded` are replaced with friendly, actionable PT-BR copy
- [ ] Retry action invokes the section's existing refresh path (no new sync logic)
- [ ] Compose tests cover banner rendering, copy, and retry callback
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

Failures look consistent, explain themselves in plain Portuguese, and offer a retry.

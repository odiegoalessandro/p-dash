# 07 — De-duplicate dashboard controls

**What to build:** Remove settings-shaped controls that duplicate Settings from the dashboard cards — News category toggles, the Tasks list picker, and Calendar management — and point the affected card to Settings instead. Settings remains the single home for these controls (E1). Keep read-only summaries on the cards.

**Blocked by:** 02

**Status:** pending

- [ ] News card no longer renders category toggles; it shows content and links to Settings
- [ ] Tasks card no longer renders the list picker; selection lives in Settings
- [ ] Calendar card no longer renders calendar management; selection lives in Settings
- [ ] No functionality is lost — every removed control exists in Settings and is reachable
- [ ] Robolectric/instrumented tests updated to reflect the single home; no test weakened
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

Dashboard cards are shorter and free of duplicated settings; users can still reach every control from Settings.

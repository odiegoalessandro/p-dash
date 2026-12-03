# 03 — Typography tokens

**What to build:** Extend the theme typography with explicit title/body/label tokens (not only the three currently customized styles) and apply them consistently to section titles, summaries, body text, and action labels so the app has a deliberate hierarchy instead of Material defaults.

**Blocked by:** —

**Status:** pending

- [ ] `Type.kt` defines the title/body/label hierarchy used by the app
- [ ] Section titles, summaries, body content, and labels use the tokens
- [ ] Font scaling still works (no fixed `sp` bypassing the theme)
- [ ] A theme/token test covers the new styles
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

Text hierarchy is consistent across screens and respects the user's font scale.

# 01 — Settings chrome parity

**What to build:** Make the Settings screen use the same chrome as the dashboard: title with icon actions (close), the same background treatment (D8 gradient/tokens), and the same filled tonal cards. Remove inner card titles that repeat the group name ("Aparência" inside the "Aparência" group, etc.). No change to the settings controls themselves.

**Blocked by:** —

**Status:** pending

- [ ] Settings header renders a title plus an icon-only close action with a PT-BR content description; no plain text "Fechar" button remains
- [ ] Settings uses the shared background/theme treatment rather than a plain surface
- [ ] Each group card no longer repeats its own group title
- [ ] Compose/Robolectric tests cover the icon close action and the absence of the duplicate inner title
- [ ] `qualityCheck`, unit tests and coverage gate green; no test or gate weakened

**Acceptance**

The Settings screen visually matches the dashboard chrome, is reachable and dismissible by the icon action, and no content is lost.

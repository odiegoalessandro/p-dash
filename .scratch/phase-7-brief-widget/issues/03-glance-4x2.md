# 03 — Glance 4×2 layout

**What to build:** Make the Brief widget responsive to 4×2: the same three blocks laid out horizontally (weather | next event | pending tasks) instead of stacked. Choose layout from the available size (`LocalSize`), keeping the 2×2 stacked layout intact. Same data contract, tap target and theme.

**Blocked by:** 02

**Status:** pending

- [ ] Layout switches between stacked (2×2) and horizontal (4×2) based on available size
- [ ] `brief_widget_info.xml` advertises both sizes with resize mode horizontal|vertical as needed
- [ ] All three blocks remain legible at 4×2; text truncates rather than overflowing
- [ ] Tap-to-open still works in the wide layout
- [ ] Glance tests cover the 4×2 composition and the size-driven branch
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

Resizing the widget to 4×2 reflows the three blocks into a single wide row without breaking legibility or the tap action.

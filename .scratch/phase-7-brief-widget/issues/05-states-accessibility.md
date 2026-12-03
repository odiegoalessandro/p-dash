# 05 — States and accessibility

**What to build:** Finish the per-block degradation and accessibility of the Brief widget. Each block explicitly renders empty / offline / stale (W4) with a short PT-BR label and no fabricated live values. Content descriptions announce each block and the tap action (W5). Verify contrast in dark and light themes and that text survives font scaling without clipping.

**Blocked by:** 02, 03

**Status:** pending

- [ ] Each block has distinct empty / offline / stale renderings with explicit PT-BR copy
- [ ] No block ever shows a fabricated or zeroed live value when data is missing
- [ ] Content descriptions cover each block's meaning and the tap-to-open action
- [ ] Contrast passes for both themes at the widget's text sizes
- [ ] Layout holds at increased font scale (no clipped values)
- [ ] Glance/Robolectric tests cover each block state and the accessibility descriptions
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

A TalkBack user can understand every block and every degraded state, and no state misrepresents unknown data as live.

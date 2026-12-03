# 02 — Settings groups enriched

**What to build:** Give each of the four settings groups (Conta, Integrações, Aparência, Notificações) a leading icon, a one-line summary of its state, an animated expand/collapse (reusing the dashboard section pattern), and a TalkBack `stateDescription` ("Expandida"/"Recolhida"). Reuse the shared collapsible-card component where possible instead of duplicating behavior.

**Blocked by:** 01

**Status:** pending

- [ ] Four groups render a leading icon and a one-line summary while collapsed
- [ ] Expanding/collapsing animates consistently with dashboard sections
- [ ] The toggle exposes a PT-BR state description for TalkBack
- [ ] Group content and persisted expansion behavior are unchanged
- [ ] Compose tests cover the summary, animation target, and state description
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

Settings groups look and behave like dashboard sections: icon + summary when collapsed, animated disclosure, accessible state.

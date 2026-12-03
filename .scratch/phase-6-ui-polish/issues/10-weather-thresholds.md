# 10 — Weather thresholds with units

**What to build:** Replace the four unlabeled weather-threshold text fields with unit-labeled numeric controls (steppers/sliders with "°C", "%", hours) in Settings > Notificações. Values and persistence are unchanged; only the input surface and labels change.

**Blocked by:** 03

**Status:** pending

- [ ] Threshold controls show units and constrain input to valid ranges
- [ ] Stored values and alert evaluation semantics are unchanged
- [ ] Compose tests cover the controls and the persisted values
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

Thresholds are self-explanatory and valid, with no change to alert behavior.

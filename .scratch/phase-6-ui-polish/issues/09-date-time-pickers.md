# 09 — Date/time pickers

**What to build:** Replace raw text entry for dates and times with Material date/time pickers in the Calendar event editor and the Task due-date field. Keep the stored value/format unchanged; only the input surface changes.

**Blocked by:** 03

**Status:** pending

- [ ] Calendar event editor uses date and time pickers (no `aaaa-mm-ddThh:mm` text field)
- [ ] Task due date uses a date picker (no `AAAA-MM-DD` text field)
- [ ] Selected values round-trip into the existing state/format without change
- [ ] Compose tests cover picker selection and the resulting value
- [ ] `qualityCheck`, unit tests and coverage gate green

**Acceptance**

Users pick dates/times from native pickers and the resulting values are unchanged downstream.

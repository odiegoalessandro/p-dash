# 03 — Multi-module structure + convention plugins

**What to build:** The approved `core/` and `feature/` module skeleton wired together through shared build conventions, with explicit module boundaries. Builds stay green and feature modules do not depend on one another.

**Blocked by:** 01 — Clean baseline & Gradle foundation.

**Status:** done

- [x] Core and feature modules exist and are wired via a shared convention/build-logic setup
- [x] The app module consumes the structure
- [x] No direct feature→feature dependencies are allowed by the build
- [x] No business logic or fake implementations are added to satisfy module dependencies
- [x] Build and unit tests remain green

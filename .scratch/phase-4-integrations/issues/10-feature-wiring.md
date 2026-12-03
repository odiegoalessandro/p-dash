# 10 — Settings, dashboard wiring and production activation

**What to build:** The settings surface, replacement of placeholder dashboard sections with real feature data, and activation of the production sync/refresh workers in `:app`.

**Blocked by:** 04, 05, 06, 07, 08, 09.

**Status:** complete

- [x] `:feature:settings` Compose section: theme (dark default, light/system), dashboard section order/expansion persistence, weather locations and thresholds, RSS sources per category, selected Google task lists and calendars, manual refresh controls
- [x] Replace `feature:dashboard` placeholders with real sections that render each feature's cache, timestamps, stale/offline/pending indicators, and retry/conflict affordances; dashboard opens from cache without waiting on the network
- [x] Wire `:app` to all core/feature modules and the Hilt graph: production `SyncRemotePort` bindings for tasks/calendar, periodic refresh work for weather/news/YouTube/tasks/calendar with the approved intervals, and one-time scheduler bootstrap
- [x] Persist and restore all UI preferences; accessibility (content descriptions, font scaling) applied to new surfaces
- [x] Compose UI tests for section ordering/expansion and key states (loading, empty, offline, stale, error); composables stay logic-free (state from ViewModels)
- [x] PT-BR string resources for every new string; no hardcoded UI text; Detekt/Lint green

**Acceptance**

- The app starts offline, opens the dashboard from Room cache, and shows real data for every enabled section with freshness and pending state.
- Preferences survive process death; manual refresh works for each section.
- All periodic refreshes are scheduled with unique work at the approved intervals, and no feature module depends on another feature module.

**Resultados reais**

- `./gradlew :feature:news:testDebugUnitTest :feature:weather:testDebugUnitTest` → `BUILD SUCCESSFUL`; News 6 testes, Weather 6 testes, 0 falhas.
- `./gradlew :feature:dashboard:testDebugUnitTest` → 5 testes (ordenação, expansão, mover cima/baixo, intents), 0 falhas.
- `./gradlew testDebugUnitTest` → 734 testes em 20 módulos, 0 falhas / 0 erros / 0 ignorados.
- `:core:model` cobertura 166/167 linhas = 99,4% (após adicionar 3 arquivos de teste de contrato de modelos; gate `verifyCoverage` verde, nenhuma exclusão adicionada).
- `:app:compileDebugAndroidTestKotlin` → `BUILD SUCCESSFUL` (instrumented test `MainActivityTest` corrigido para os controles reais de `:core:designsystem`).
- Gate completo `./gradlew testDebugUnitTest :app:lintDebug detekt checkFeatureDependencies verifyCoverage :app:assembleDebug` → `BUILD SUCCESSFUL in 21s` (1262 tarefas: 19 executadas, 1243 up-to-date).
- Intervalos confirmados no código: weather 30 min (coerção ≥15), news 30 min, YouTube 6 h, tasks 15 min, calendar 15 min.

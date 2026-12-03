# 11 — Integrations phase acceptance

**What to build:** Integrated verification of every phase-4 integration, the full quality gate, security review, and the recorded phase verdict. Roadmap item 6 (integrated tests, security review, device validation, signed APK) was authorized and executed locally on 2026-12-03.

**Blocked by:** 01, 02, 03, 04, 05, 06, 07, 08, 09, 10.

**Status:** complete

- [x] Full gate (`qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest`) green with recorded results and real numbers
- [x] Cross-cutting scenario tests: offline create/edit for tasks and calendar, process death with pending outbox, network loss mid-sync, duplicate prevention, expired authorization, account switch/logout isolation, cache expiry/stale protection, notification permission denial, failed migration
- [x] Security review: HTTPS-only enforcement, no secrets/tokens/keystores in repo or logs, backup disabled for sensitive data, safe XML parsing (XXE) regression, minimal and incremental OAuth scopes
- [x] Manual OAuth prerequisite documented as exact steps (client registration, consent screen, testing users); app builds and runs without OAuth secrets
- [x] `IMPLEMENTATION_STATUS.md`, this tracker and `CONTEXT.md` updated with the phase verdict; roadmap item 6 authorized 2026-12-03, executed locally (emulator device validation + instrumented suite + full gate + unsigned release APK), signed APK and real-account smoke test left to the owner
- [x] Verify every acceptance criterion AC01–AC10 that this phase is responsible for, recording evidence per criterion

**Acceptance**

- The phase gate is green with real evidence; no coverage requirement was lowered and no test was weakened or removed.
- The app runs offline-first end to end: cached data renders, pending mutations survive restarts, and integration failures degrade to actionable states.
- Roadmap item 6 was authorized by the owner and completed locally: instrumented suite green on an API 37 emulator, full gate green, unsigned release APK built, security review recorded. Signing a production APK and the real-Google-account smoke test require the owner's keystore and account.

**Resultados reais**

Comando executado em 2026-12-02:

```bash
./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest --console=plain
```

Saída: `BUILD SUCCESSFUL in 25s` — `1213 actionable tasks: 73 executed, 1140 up-to-date`. `qualityCheck`, `verifyCoverage`, `integrationTest` (`:core:database:integrationTest` + `:core:synchronization:integrationTest`) e `:app:assembleDebug` executaram. Reexecução final após o ajuste de autorização do YouTube (mesmo comando): `BUILD SUCCESSFUL in 1m 36s` — `1209 actionable tasks: 172 executed, 1037 up-to-date`.

| Gate | Resultado real |
|---|---|
| Testes unitários (20 módulos) | **734**, 0 falhas, 0 erros, 0 ignorados |
| Testes de integração (`integrationTest`) | **70**, 0 falhas, 0 erros, 0 ignorados |
| Cobertura de linha (11 módulos de lógica) | 86,1% a 99,4% — todos ≥80% (gates `verifyCoverage` verdes) |
| Detekt (`maxIssues: 0`) | 0 findings |
| Android Lint (todos os módulos) | 0 erros |
| `:app:assembleDebug` | `BUILD SUCCESSFUL` |
| `checkFeatureDependencies` | verde (nenhuma feature depende de outra) |

Cobertura por módulo: authentication 192/223 (86,1%), calendar 789/850 (92,8%), database 709/734 (96,6%), model 166/167 (99,4%), network 55/56 (98,2%), news 554/572 (96,9%), notifications 219/252 (86,9%), synchronization 490/529 (92,6%), tasks 522/578 (90,3%), weather 407/430 (94,7%), youtube 365/412 (88,6%). Nenhuma exclusão de código escrito à mão: os filtros do `LogicModuleConventionPlugin` cobrem apenas artefatos gerados (Hilt/Dagger, implementações Room `*_Impl`, pontes `$DefaultImpls`/`$inlined$` do compilador Kotlin e `SafeCollector`/`Emitters` das corrotinas); nenhum teste enfraquecido ou removido.

Cenários transversais já cobertos (suítes existentes nos módulos, verdes no gate):
- Offline create/edit + outbox atômica: `RoomTasksRepositoryDatabaseIntegrationTest`, `DefaultTasksIntegrationRepositoryTest`, `RoomCalendarRepositoryDatabaseIntegrationTest`, `TransactionalOutboxDatabaseIntegrationTest`.
- Morte de processo com outbox pendente: `SyncWorkerRestartDatabaseIntegrationTest.pendingOperationsSurviveDatabaseCloseAndReopen`, `SyncWorkManagerDatabaseIntegrationTest.recoversAnOperationInterruptedByProcessDeath`.
- Perda de rede no meio da sincronização: `SyncEngineFailureDatabaseIntegrationTest`, `RemoteFailureClassifierTransportTest`.
- Prevenção de duplicata / resposta ambígua: `SyncEngineAmbiguityDatabaseIntegrationTest` (5 testes), `RemoteFailureClassifierStatusTest`.
- Autorização expirada (401) e reautorização: testes de contrato de tasks/calendar/YouTube + `GoogleAuthSessionLifecycleTest`.
- Troca de conta/logout e isolamento da outbox: `GoogleAuthSessionAccountSwitchTest`, `SyncEngineSuccessDatabaseIntegrationTest.processingOneAccountLeavesAnotherAccountsOperationsUntouched`, sondas de isolamento do banco.
- Expiração de cache / proteção contra dados obsoletos: `ForecastFreshnessTest`, `WeatherAlertEvaluatorTest.staleForecastIsSuppressed`, `RoomNewsRepositoryTest.freshnessMovesFromFreshToStaleToExpired`.
- Negação de permissão de notificação: `NotificationPermissionManagerTest`, `NotificationStoreTest`, `WeatherAlertNotifierTest`.
- Migração falha/preservação: `PDashDatabaseMigrationTest` (v2→v3 preserva linhas, cria tabelas, FKs).

Revisão de segurança (evidência real):
- HTTPS-only: `HttpsOnlyClientTest` afirma que todas as `connectionSpecs` do cliente de produção são TLS (`MODERN_TLS`/`COMPATIBLE_TLS`); todas as base URLs de produção são `https://`.
- Segredos/keystores: nenhum `*.jks`, `*.keystore`, `*.p12`, `*.pem`, `google-services.json`, chave privada ou `AIza…` no repositório; nenhum `secrets.*` no workflow de PR (`ci.yml`).
- Backup: `android:allowBackup="false"` no manifesto.
- Logs: apenas 3 chamadas de `Log` em `:core:notifications`, sem tokens nem dados de conta.
- XML seguro (XXE): `HttpFeedFetcher`/`RssFeedParser` rejeitam `<!DOCTYPE` antes do parser e desabilitam processamento de DTD, com regressão testada.
- Escopos OAuth mínimos e incrementais: `openid`/`email` + tasks, calendar (lista read-only + events) e youtube.readonly, solicitados por funcionalidade; o logout revoga todos eles, inclusive `youtube.readonly` (`GoogleAuthSessionLifecycleTest.signOutClearsTokenAccountAndRevokesAllScopes`).
- Telemetria: nenhuma dependência de Firebase/Analytics/Crashlytics/Sentry/Mixpanel/Amplitude.

Pré-requisito manual de OAuth: documentado em `docs/oauth-google-setup.md` (projeto Cloud, consent screen + test users, cliente Android por package/SHA-1, validação em aparelho). Nenhum segredo é necessário para compilar/rodar.

Ajuste de UX da conta Google (verificado): o painel `GoogleAccountSection` agora oferece as três autorizações incrementais — Tarefas, Agenda e **YouTube** (`GoogleAccountViewModel.authorizeYouTube` com `GoogleScopes.YOUTUBE`), além de conectar/desconectar. As mensagens de estado do YouTube em PT-BR orientam a abrir Ajustes e tocar em "Autorizar YouTube". O logout revoga também o escopo `youtube.readonly` (`GoogleAuthSession.ALL_SCOPES`), coberto por `GoogleAuthSessionLifecycleTest`. Evidência: `:core:authentication:testDebugUnitTest` + `:feature:settings:compileDebugKotlin` + `:feature:youtube:compileDebugKotlin` → `BUILD SUCCESSFUL`; gate completo reexecutado → `BUILD SUCCESSFUL in 1m 36s`, 734 unitários e 70 de integração sem falhas.

Pendências externas (requerem o proprietário): gate completo em aparelho Android 10+ (AC01/AC06) já validado localmente no emulador API 37 em 2026-12-03 (suíte instrumentada 5/5 verde, defeito de layout do cabeçalho da seção Tarefas corrigido com regressão); ainda faltam o smoke test com conta Google real, a revisão manual de theme/ordem em aparelho, o PR/merge/tag e o **APK assinado** (AC10), que depende da keystore do proprietário (`PDASH_RELEASE_*` ou environment `release`). Ver a seção "Item 6 do roadmap" em `IMPLEMENTATION_STATUS.md`.

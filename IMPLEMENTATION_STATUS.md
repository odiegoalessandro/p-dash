# PDash — Status da implementação

> Documento vivo. Atualizado a cada fronteira de ticket/fase.
> Fonte de verdade de decisões: [`PROJECT_PLAN.md`](PROJECT_PLAN.md) (baseline 1.0.0, com a emenda R3.02 aprovada na versão 1.1.0).
> Rastreadores de tickets: [`.scratch/foundation/issues/`](.scratch/foundation/issues/), [`.scratch/phase-2-ui/issues/`](.scratch/phase-2-ui/issues/), [`.scratch/phase-3-data/issues/`](.scratch/phase-3-data/issues/), [`.scratch/phase-4-integrations/issues/`](.scratch/phase-4-integrations/issues/), [`.scratch/phase-5-ui-refresh/`](.scratch/phase-5-ui-refresh/), [`.scratch/phase-6-ui-polish/issues/`](.scratch/phase-6-ui-polish/issues/) e [`.scratch/phase-7-brief-widget/issues/`](.scratch/phase-7-brief-widget/issues/).

## Fase atual

**Fase 1 — Fundação: aceita localmente (2026-12-02).** Tickets 01–08 concluídos. A aceitação é condicional aos pré-requisitos externos listados abaixo (repositório GitHub, OAuth, chave de assinatura, smoke test real).

**Fase 2 — UI (roadmap item 3): aceita localmente (2026-12-02).** Tickets 01–05 concluídos: design system, shell do dashboard, preferências persistidas e widget Glance 1×1. A aceitação é condicional aos mesmos pré-requisitos externos; testes instrumentados compilam e serão executados no CI.

**Fase 3 — Dados e sincronização (roadmap item 4): aceita localmente (2026-12-02).** Tickets 01–06 concluídos: schema Room v1 e outbox transacional, repositório offline-first, motor de sincronização, conflitos com merge por campo e resolução manual, e agendamento WorkManager com recuperação de reinício. A aceitação é condicional aos mesmos pré-requisitos externos das fases anteriores.

**Fase 4 — Integrações (roadmap item 5): autorizada pelo proprietário em 2026-12-02 e aceita localmente em 2026-12-02.** Tickets 01–11 definidos em [`.scratch/phase-4-integrations/issues/`](.scratch/phase-4-integrations/issues/); especificações de fontes oficiais em [`.scratch/phase-4-integrations/specs/`](.scratch/phase-4-integrations/specs/). A fase cobre a fundação de rede, autorização Google, schema Room v3, clima, notícias, YouTube, Google Tasks, Google Calendar, notificações/lembretes, costura de UI/settings e o aceite integrado.

**Roadmap item 6 (testes integrados, revisão de segurança, validação em dispositivo e APK assinado): autorizado pelo proprietário e executado localmente em 2026-12-03.** Validação em emulador API 37, suíte instrumentada e gate completo verdes; a assinatura do APK e o smoke test com conta Google real continuam dependendo do proprietário (keystore e conta). Ver [Item 6 do roadmap](#item-6-do-roadmap--testes-integrados-revisão-de-segurança-validação-em-dispositivo-e-apk-assinado).

**Fase 5 — UI refresh (design system, dashboard, settings): aceita localmente (2026-12-03).** Tickets T01–T07 concluídos e integrados por PRs squash-mergeados em `main` (último: T07, animação de recolhimento e estado acessível ao TalkBack). Cobre a decisão D1–D10 de `PROJECT_PLAN` R3.03/R3.02 (chrome)/R3.07 (superfície). A especificação e as decisões estão em [`.scratch/phase-5-ui-refresh/spec.md`](.scratch/phase-5-ui-refresh/spec.md). Ver [Rastreabilidade da Fase 5](#rastreabilidade-de-tickets-da-fase-5-ui-refresh).

**Fase 6 — UI polish incremental: autorizada pelo proprietário em 2026-12-03.** Refinamento incremental da interface (chrome de Settings, grupos enriquecidos, tipografia, erros e vazios amigáveis, iconografia, controles desduplicados, refresh consolidado, pickers, limiares com unidades, semântica de sincronização, atribuição). Especificação em [`.scratch/phase-6-ui-polish/spec.md`](.scratch/phase-6-ui-polish/spec.md) e 13 tickets em [`.scratch/phase-6-ui-polish/issues/`](.scratch/phase-6-ui-polish/issues/).

**Fase 7 — Widget Brief (com dados): autorizada pelo proprietário em 2026-12-03 via emenda explícita da R3.02 (PROJECT_PLAN v1.1.0).** Widget de tela inicial 2×2/4×2 com clima atual, próximo evento e pendências, lido somente de cache pelos repositórios existentes; toque abre o dashboard; widget 1×1 permanece inalterado. Especificação em [`.scratch/phase-7-brief-widget/spec.md`](.scratch/phase-7-brief-widget/spec.md) e seis tickets em [`.scratch/phase-7-brief-widget/issues/`](.scratch/phase-7-brief-widget/issues/).

## Rastreabilidade de tickets

| Ticket | Título | Status |
|---|---|---|
| 01 | Clean baseline & Gradle foundation | Concluído |
| 02 | Hilt dependency injection & entry point | Concluído |
| 03 | Multi-module skeleton & convention plugins | Concluído |
| 04 | Formatting, Detekt & Android Lint gates | Concluído |
| 05 | Test infrastructure & 80% coverage gate | Concluído |
| 06 | GitHub Actions PR quality gates | Implementado — bloqueado externamente (sem repositório/remote GitHub para observar o workflow) |
| 07 | Release workflow & signing placeholders | Implementado — bloqueado externamente (sem remote GitHub nem segredos do proprietário) |
| 08 | Foundation acceptance & status sign-off | Concluído — aceito localmente, condicional a pré-requisitos externos |

## Ambiente verificado

| Item | Valor |
|---|---|
| Gradle wrapper | 9.6.0 |
| Android Gradle Plugin | 9.5.3 |
| Kotlin (via AGP built-in) | 2.2.10 |
| JDK do build (daemon Gradle) | Temurin/OpenJDK 21 (critério `gradle/gradle-daemon-jvm.properties`) |
| compileSdk / targetSdk / minSdk | 37 / 35 / 29 |
| Namespace / applicationId | `dev.personaldashboard` |
| Emulador local | AVD `Medium_Phone_API_37.0` (x86_64, Google APIs Play Store, API 37) — testes instrumentados executados |

## Resultados reais (Ticket 01)

Comando executado:

```bash
./gradlew clean :app:assembleDebug :app:testDebugUnitTest
```

Resultado: `BUILD SUCCESSFUL`.

| Verificação | Evidência |
|---|---|
| APK de debug gerado | `app/build/outputs/apk/debug/app-debug.apk` |
| Teste unitário executado | `FoundationSanityTest`: 1 teste, 0 falhas, 0 erros |
| Pacote do manifesto | `package="dev.personaldashboard"` |
| Legado removido | nenhuma referência a `com.example.pdash` em fontes, catálogo ou APK |
| Dependências fora de escopo | GPS, câmera e Moshi removidos do catálogo de versões |

## Resultados reais (Tickets 02 e 03)

Comando executado:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :checkFeatureDependencies
```

Resultado: `BUILD SUCCESSFUL`; reexecução com "Configuration cache entry reused".

| Verificação | Evidência |
|---|---|
| Build-logic compartilhado | `build-logic/convention` plugin `kotlin-dsl`; plugins `pdash.android.application`, `pdash.android.library`, `pdash.feature-dependencies` |
| Módulos | `:core:common`, `:core:designsystem`, `:feature:dashboard`, `:feature:weather`; `:app` consome `:feature:dashboard` |
| Fronteira feature→feature | `:checkFeatureDependencies` falhou ao injetar `:feature:weather -> :feature:dashboard`; reverter deixou o build verde |
| Activity inicial | `dev.personaldashboard.MainActivity` com intent `MAIN`/`LAUNCHER` no manifesto mesclado e em `aapt2 dump badging` |
| Hilt | `PDashApplication` anotada `@HiltAndroidApp`; fonte gerada `Hilt_PDashApplication.java`; `MainActivity` anotada `@AndroidEntryPoint` |
| Compose + Material 3 | `buildFeatures.compose = true`; `PDashTheme` com `darkColorScheme()` |
| Testes | `FoundationSanityTest`: 1 teste, 0 falhas, 0 erros |
| SDK / pacote | minSdk 29, targetSdk 35, `dev.personaldashboard` |

## Resultados reais (Ticket 04)

Comando executado:

```bash
./gradlew qualityCheck
```

Resultado: `BUILD SUCCESSFUL`; reexecução com "Configuration cache entry reused".

| Verificação | Evidência |
|---|---|
| Formatação obrigatória | `detekt-formatting` (regras ktlint) ativo em `config/detekt/detekt.yml`; `.editorconfig` com `max_line_length = 120` |
| Detekt + baseline | `configureDetekt()` em `build-logic`; baseline vazio em `config/detekt/baseline.xml`; aplicado a `:app` e a todos os módulos de library |
| Android Lint | `lint { abortOnError = true }` nos plugins de convenção |
| Tarefa única de verificação | `qualityCheck` (raiz) depende de `detekt` + `lint` de todos os módulos |
| Gate realmente reprova — Detekt | Sonda com linha > 120 caracteres: `MaxLineLength` → `:app:detekt FAILED` |
| Gate realmente reprova — Lint | Sonda `window.setDecorFitsSystemWindows` (API 30 com minSdk 29): `NewApi` → `:app:lintDebug FAILED` |
| Sem supressão indevida | Nenhuma regra desativada; baseline vazio; sondas reverteram byte a byte |
| Correção de ambiente | Detekt 1.23.8 não analisa o string de versão `25.0.4.1` do JDK 25; daemon fixado em JDK 21 via `updateDaemonJvm --jvm-version=21` |

## Resultados reais (Ticket 05)

Comandos executados:

```bash
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest qualityCheck verifyCoverage
./gradlew :core:common:coverageVerification :core:common:coverageReport   # sonda temporária
```

Resultado: `BUILD SUCCESSFUL` nos comandos finais; a sonda de cobertura reprovou propositalmente abaixo do limite.

| Verificação | Evidência |
|---|---|
| Harness unitário | JUnit 4 injetado em todos os módulos via `configureTestDependencies()`; `FoundationSanityTest`: 1 teste, 0 falhas, 0 erros |
| Harness instrumentado | `androidTestImplementation` Compose BOM + `ui-test-junit4`; `MainActivityTest` com `createAndroidComposeRule<MainActivity>()` (API v2); `:app:assembleDebugAndroidTest` compila |
| Gate de cobertura | Plugin `pdash.logic-module` registra `coverageVerification` (JaCoCo, LINE COVEREDRATIO ≥ 0,80) e `coverageReport`; agregado `verifyCoverage` na raiz |
| Gate aprova cobertura suficiente | Sonda `:core:common` + `pdash.logic-module` com código 100% coberto: `coverageVerification` PASSOU (`0 of 8` linhas perdidas) |
| Gate reprova cobertura insuficiente | Removendo um teste da sonda: `Rule violated … lines covered ratio is 0.50, but expected minimum is 0.80` |
| Conjunto vazio documentado | `verifyCoverage` imprime: "no logic modules are designated yet, so the 80% line gate has nothing to measure. Apply 'pdash.logic-module' to a module to activate it." |
| Sem passe vazio | `coveragePrecondition` falha se um módulo designado não tiver classes compiladas ou não produzir dados de execução (sem testes): "compiled classes but produced no JaCoCo execution data". Roda antes de `coverageVerification`, que o JaCoCo pularia via `onlyIf` sem dados |
| Sonda revertida | `Probe.kt`/`ProbeTest.kt` removidos; `:core:common` voltou a não aplicar `pdash.logic-module` |
| Sem contas/serviços | Testes são puramente determinísticos; nenhuma dependência de conta pessoal ou serviço externo |

Observação: no aceite da fundação a execução dos testes instrumentados não foi feita; localmente só se validou a compilação do APK de teste. Posteriormente, na Fase 2, a suíte foi executada no emulador local (API 37) e no CI.

## Resultados reais (Tickets 06 e 07)

Arquivos entregues (definição; execução bloqueada externamente):

| Verificação | Evidência |
|---|---|
| Workflow de PR | `.github/workflows/ci.yml` — jobs `static-analysis` (`qualityCheck`), `tests-and-build` (`testDebugUnitTest`, `integrationTest`, `verifyCoverage`, `assembleDebug`) e `instrumented-tests` (`connectedDebugAndroidTest` em emulador API 29 x86_64). Sem `secrets.*`; `permissions: contents: read` |
| Gate de integração | Tarefa agregada `integrationTest` na raiz executa os `integrationTest` dos módulos; imprime aviso explícito enquanto o conjunto está vazio |
| Proteção de branch documentada | `.github/BRANCH_PROTECTION.md` — três jobs como checks obrigatórios e passos manuais de configuração (pendentes) |
| Workflow de release | `.github/workflows/release.yml` — gatilho em tag `v*`, ambiente protegido `release`, valida os quatro segredos, decodifica o keystore base64 em `$RUNNER_TEMP`, `assembleRelease`, `apksigner verify`, upload e `gh release create` |
| Assinatura local | `app/build.gradle.kts` lê `PDASH_RELEASE_*`; ausentes → build release sem assinatura (`app-release-unsigned.apk`); nenhum segredo exigido em build local/PR |
| Segredos fora do repositório | `.gitignore` cobre `*.jks`, `*.keystore`, `keystore.properties`, `*.p12` e `*.b64`; workflow de PR não referencia segredos |
| Passos manuais de assinatura | `.github/RELEASE_SIGNING.md` documenta geração do keystore, base64 (incl. PowerShell), ambiente `release`, quatro segredos e tagging — **marcado como pendente, não executado** |
| Bloqueio | Não existe repositório/remote GitHub nem segredos do proprietário; nenhum workflow foi observado verde e nenhum APK assinado foi produzido. Registrado como pré-requisito externo, não como concluído |

## Resultados reais (Ticket 08 — aceite da fundação)

Comando executado em 2026-12-02:

```bash
./gradlew :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest \
  :app:testDebugUnitTest qualityCheck verifyCoverage integrationTest --console=plain
```

Resultado: `BUILD SUCCESSFUL in 15s` (exit 0).

| Gate / artefato | Resultado real |
|---|---|
| Build debug | `app/build/outputs/apk/debug/app-debug.apk` (29.869.909 bytes) |
| Build release | `app/build/outputs/apk/release/app-release-unsigned.apk` — sem assinatura local (esperado) |
| APK instrumentado compila | `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` (2.482.010 bytes) |
| Testes unitários | `FoundationSanityTest`: tests=1, failures=0, errors=0 |
| Detekt (formatação + estática) | `0 findings` em 4 arquivos kt (detekt 1.23.8) |
| Android Lint | `lintDebug` verde com `abortOnError=true`; `0 errors, 24 warnings` |
| `verifyCoverage` | Aviso de conjunto vazio (nenhum módulo de lógica designado ainda); gate provado no Ticket 05 |
| `integrationTest` | Aviso de conjunto vazio (suítes Room/HTTP chegam com seus módulos) |
| Testes instrumentados em execução | Não executados neste aceite (emulador não estava em uso); executados depois na Fase 2 (API 37, 5/5) e no CI |

## Rastreabilidade de tickets da Fase 2 (UI)

| Ticket | Título | Status |
|---|---|---|
| 01 | Design system foundation (tema, tipografia, previews) | Concluído |
| 02 | Dashboard shell (Activity flutuante, rolagem, navegação, fallback por atalho) | Concluído |
| 03 | Preferências de UI persistidas (tema, ordem, expansão) | Concluído |
| 04 | Widget Glance 1×1 abrindo o dashboard | Concluído |
| 05 | Aceite da UI (testes Compose, gates, sign-off) | Concluído — aceito localmente, instrumentados no CI |

## Rastreabilidade de tickets da Fase 3 (Dados e sincronização)

| Ticket | Título | Status |
|---|---|---|
| 01 | Módulos de dados e schema Room v1 | Concluído (2026-12-02) |
| 02 | Outbox transacional | Concluído (2026-12-02) |
| 03 | Repositório de tarefas offline-first | Concluído (2026-12-02) |
| 04 | Motor de sincronização (outbox processor) | Concluído (2026-12-02) |
| 05 | Detecção de conflitos, merge por campo e resolução manual | Concluído (2026-12-02) |
| 06 | Agendamento WorkManager, recuperação de reinício e aceite da fase | Concluído (2026-12-02) |

## Resultados reais (Fase 2 — Tickets 01–05)

Comando executado em 2026-12-02:

```bash
./gradlew :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest \
  :app:testDebugUnitTest :core:common:testDebugUnitTest :widget:testDebugUnitTest \
  qualityCheck verifyCoverage integrationTest checkFeatureDependencies \
  :app:connectedDebugAndroidTest --console=plain
```

Resultado: `BUILD SUCCESSFUL in 1m 10s` (exit 0; 509 tasks, 34 executadas). A execução com `connectedDebugAndroidTest` rodou no emulador local `emulator-5554` (AVD API 37).

| Gate / artefato | Resultado real |
|---|---|
| Design system | `:core:designsystem` com `PDashTheme` (Material 3, escuro padrão; claro/sistema via `ThemeMode`), tipografia e `SectionCard` genérico; previews Compose |
| Shell flutuante (R3.02) | `MainActivity` com tema `Theme.PDash.Dialog`, `setFinishOnTouchOutside(true)`, painel rolável e fechamento por voltar/ação; atalho `MAIN`/`LAUNCHER` mantido |
| Preferências (R3.03) | `UiPreferencesRepository` + DataStore em `:core:common`; tema, ordem e expansão aplicados na reinicialização; escritas transacionais; defaults sem migração |
| Widget (R3.02) | `:widget` com `PDashWidget`/`PDashWidgetReceiver`; layout 1×1 (40dp, targetCell 1×1), ícone vetorial e `providePreview`; abre `dev.personaldashboard.MainActivity` sem rede |
| Build debug | `app/build/outputs/apk/debug/app-debug.apk` (59.772.661 bytes) |
| Build release | `app/build/outputs/apk/release/app-release-unsigned.apk` — sem assinatura local (esperado) |
| APK instrumentado compila | `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` (4.693.667 bytes) |
| Testes unitários | `:app` 1; `:core:common` 22 (8+5+9); `:core:designsystem` 3; `:widget` 2 — todos 0 falhas/erros/ignorados |
| Detekt (formatação + estática) | 0 findings em `:app`, `:core:common`, `:core:designsystem`, `:feature:dashboard`, `:widget` |
| Android Lint | 0 erros em todos os módulos (`abortOnError=true`); 24 avisos em `:app`, 1 em `:core:designsystem` |
| `checkFeatureDependencies` | Verde — nenhum módulo de feature depende de outro |
| `verifyCoverage` | Aviso de conjunto vazio (nenhum módulo de lógica designado; gate provado no Ticket 05 da fundação) |
| `integrationTest` | Aviso de conjunto vazio (suítes Room/HTTP chegam com os módulos de dados) |
| Testes instrumentados em execução | Executados no emulador local (`emulator-5554`, AVD API 37): `tests=5, failures=0, errors=0, skipped=0` — `MainActivityTest` 4/4 e `DashboardWidgetLaunchTest` 1/1; também rodam no job `instrumented-tests` do CI |
| Compatibilidade do stack de teste | Espresso atualizado 3.5.1 → 3.7.0 (estável): o 3.5.1, puxado transitivamente pelo Compose, usa `InputManager.getInstance` por reflexão, removido na imagem API 37; o 3.7.0 corrige e mantém compatibilidade com minSdk 29 |

Testes instrumentados autorais desta fase: `MainActivityTest` (renderiza todas as seções, recolhe uma seção e oculta o placeholder, fecha por voltar e pela ação) e `DashboardWidgetLaunchTest` (o intent do widget resolve para `dev.personaldashboard.MainActivity`).

Observação de escopo: as seções do dashboard exibem apenas placeholders. Nenhum dado ao vivo, cache ou estado offline falso é mostrado; timestamps, contador de pendências, retry e conflitos (R3.07) entram com os dados na fase seguinte.

| Decisão | Como a fundação atende |
|---|---|
| R1.01 stack Kotlin + Compose + Glance | Kotlin 2.2.10, Jetpack Compose + Material 3 no `:app`; Glance entra com o módulo de widget na Fase 2 |
| R1.02 multi-módulo por feature/core | `:app`, `:core:common`, `:core:designsystem`, `:feature:dashboard`, `:feature:weather`; fronteira feature→feature verificada por `checkFeatureDependencies` |
| R1.03 MVVM/Repository/Use Cases | Base pronta (Hilt, `@HiltAndroidApp`, `@AndroidEntryPoint`); camadas de produto vêm na Fase 2 |
| R1.04 Room + outbox + WorkManager | Ainda não introduzido (sem lógica de produto); entra com os módulos de dados na Fase 2 |
| R1.05 stack de dependências | Version catalog com Hilt, Retrofit/OkHttp, Kotlin serialization, Coroutines/Flow, Gradle Kotlin DSL |
| R1.07 trunk-based + PR + squash | `.github/BRANCH_PROTECTION.md` descreve a configuração exigida (pendente de aplicação no GitHub) |
| R1.08 gates de PR | `qualityCheck` (Detekt + formatação + Lint), testes unitários, `integrationTest`, `verifyCoverage`, `assembleDebug`, e job instrumentado em emulador — todos definidos no CI e executados localmente onde possível |
| R1.09 cobertura 80% + cenários críticos | Plugin `pdash.logic-module` com `coveragePrecondition` anti-passe-vazio; provado com sondas 100%/50%/sem-testes no Ticket 05 |
| R3.08 governança de PR/release | PR obrigatório, checks obrigatórios, sem segundo revisor, merge manual, release por tag manual, segredos só no workflow confiável — refletido no CI e nos docs |
| R3.10 idioma e licença | Código/comentários/commits em inglês, docs de decisão em PT-BR, licença MIT |

### Fase 2 — decisões de UI

| Decisão | Como a fase de UI atende |
|---|---|
| R3.02 abertura pelo widget | Widget Glance 1×1 abre `MainActivity` com tema de diálogo, painel rolável, fecha por voltar ou toque externo; atalho `MAIN`/`LAUNCHER` permanece como fallback |
| R3.03 interface e acessibilidade | Material 3, escuro padrão e claro/sistema, seções expansíveis e reordenáveis, ordem e expansão persistidas em DataStore, strings PT-BR, `contentDescription` nos controles e previews |
| R3.07 superfície de estado | Estrutura dos cartões preparada para timestamp/estado; placeholders assumem os dados na fase seguinte (nenhum valor ao vivo fabricado) |
| R1.01 stack Kotlin + Compose + Glance | Compose + Material 3 no dashboard; Jetpack Glance 1.2.0 no módulo `:widget` |
| R1.02 multi-módulo | `:core:common` (modelo/preferências), `:core:designsystem`, `:feature:dashboard`, `:widget`; fronteira feature→feature verde |

## Resultados reais (Fase 3 — Ticket 01)

Comando executado em 2026-12-02:

```bash
./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest --console=plain
```

Resultado: `BUILD SUCCESSFUL in 1m 34s` (exit 0; 379 tasks).

| Gate / artefato | Resultado real |
|---|---|
| Módulos de dados | `:core:model` e `:core:database` no `settings.gradle.kts`, ambos com `pdash.android.library` + `pdash.logic-module` |
| Schema Room v1 | `accounts`, `task_lists`, `tasks`, `outbox_operations`; FKs `CASCADE` para `accounts`; índices por `accountId`, por lista, posição e `(accountId, state, nextAttemptAt)`; `exportSchema = true`, sem fallback destrutivo |
| Schema exportado | `core/database/schemas/dev.personaldashboard.core.database.PDashDatabase/1.json` (`version: 1`) |
| Hilt | `DatabaseModule` fornece `PDashDatabase` e os quatro DAOs (`@Singleton`, `@ApplicationContext`) |
| Testes unitários | `:core:model` 14 (0 falhas); `:core:database` 19 (0 falhas) |
| Teste de integração | `:core:database:integrationTest` executa `*DatabaseIntegrationTest`; raiz `integrationTest` deixa de ser conjunto vazio |
| Cobertura de linha | `:core:model` 43/43 (100%); `:core:database` 120/120 (100%) do código escrito à mão — gerados Room `_Impl` e wiring Hilt/Dagger excluídos; limite de 80% inalterado |
| Detekt + Lint | Verdes nos dois módulos |
| Isolamento por conta | Toda consulta recebe `accountId`; `AccountDao` não expõe listagem; teste prova que consultas de uma conta não leem linhas de outra |

## Resultados reais (Fase 3 — Ticket 02)

Comando executado em 2026-12-02:

```bash
./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest
```

Resultado: `BUILD SUCCESSFUL`.

| Gate / artefato | Resultado real |
|---|---|
| Fronteira transacional | `LocalMutationTransaction` executa `withTransaction` do Room; `MutationScope` expõe `tasks` e `outbox`; o enfileiramento só ocorre dentro desse bloco |
| IDs e estados | `OutboxWriter` gera UUID de cliente por operação e grava `PENDING`, `attemptCount = 0`, `nextAttemptAt = now`; os cinco estados persistem e são lidos de volta |
| Rollback | Falha depois das duas escritas não deixa nem tarefa nem operação; falha de FK na operação desfaz a escrita da entidade |
| Reinício | Banco em arquivo fechado e reaberto devolve as mesmas operações pendentes na ordem de enfileiramento, agora definida pela coluna `sequence` monotônica por conta (timestamps iguais não reordenam) |
| Isolamento | `nextBatch` de uma conta nunca retorna operações de outra |
| Testes | `TransactionalOutboxDatabaseIntegrationTest` 7/7; `:core:database` 26 testes, 0 falhas |
| Cobertura de linha | 152/152 (100%); limite de 80% inalterado |
| Detekt / Lint / integração | Verdes |

## Resultados reais (Fase 3 — Ticket 03)

Comando executado em 2026-12-02:

```bash
./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest --console=plain
```

Resultado: `BUILD SUCCESSFUL in 1m 39s` (exit 0; 379 tasks, 313 executadas).

| Gate / artefato | Resultado real |
|---|---|
| Contrato de repositório | `TasksRepository` expõe leituras `Flow` e mutações `suspend`, todas com `accountId`; `RoomTasksRepository` observa somente o Room |
| Escrita atômica | Criar/editar/concluir/excluir passam por `LocalMutationTransaction`; a entidade e a operação de outbox são gravadas na mesma transação |
| Tombstone | Excluir grava `isDeleted = true` e enfileira `DELETE`, sem remover a linha nem perder alterações não sincronizadas |
| Payload | `TaskPayload`/`TaskPayloadCodec` serializam o snapshot exato da entidade (ISO-8601) no payload do outbox |
| Ordenação durável | Nova coluna `outbox_operations.sequence` (monotônica por conta, atribuída dentro da transação) define a ordem de processamento; schema `1.json` regenerado |
| Localização de `TaskUpdate` | Movido de `:core:model` para `:core:database/repository` (é parâmetro de chamada, não entidade de domínio), mantendo o gate de cobertura de `:core:model` honesto |
| Testes | `RoomTasksRepositoryDatabaseIntegrationTest` 5/5; `RoomTasksRepositoryPersistenceDatabaseIntegrationTest` 3/3; `TaskPayloadCodecTest` 2/2; `:core:database` 36 testes, 0 falhas |
| Cobertura de linha | `:core:database` 252/255 = 98,8%; `:core:model` 43/43 = 100%. As 3 linhas restantes do banco são andaimes sintéticos (construtor do módulo Hilt abstrato e bordas de máquina de estados de `suspend`), não lógica escrita à mão; limite de 80% inalterado |
| Exclusões de cobertura | Plugin `pdash.logic-module` passou a excluir artefatos gerados pelo compilador Kotlin (bridges `$DefaultImpls`, classes `$inlined$`, `SafeCollector`, `Emitters`, `$WhenMappings`), além dos já excluídos Room/Dagger |
| Detekt / Lint / integração / `:app` | Verdes |

## Resultados reais (Fase 3 — Ticket 04)

Comando executado em 2026-12-02:

```bash
./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest
```

Resultado: `BUILD SUCCESSFUL` (432 tarefas acionáveis).

| Gate / artefato | Resultado real |
|---|---|
| Motor de sincronização | Novo módulo lógico `:core:synchronization` (`pdash.android.library` + `pdash.logic-module`); `SyncEngine` esgota o outbox de uma conta contra o `SyncRemotePort`, reivindicando uma operação por vez em ordem de `sequence` e parando no primeiro resultado não-sucedido para nunca executar uma operação antes da que ela depende |
| Estados e reivindicação | Reivindicação atômica via `UPDATE ... WHERE state IN ('PENDING','RETRY_WAIT')`; transições de estado ficam em `OutboxProcessorDao`; toda mudança de estado é confirmada em transação e a chamada remota ocorre fora dela |
| Classificação de falhas | `RemoteFailureClassifier` mapeia 401/429/5xx/rede/timeout para `Retry`, 400/403/404/validação para `Permanent`, `CREATE` ambíguo sem ID estável para `ReconcileCreate` e `DELETE` 404 para `AlreadyApplied`; `SyncRetryPolicy` faz backoff exponencial (30 s × 2ⁿ, teto de 6 h) |
| Creates ambíguos | Antes de qualquer ação, `findCreateCandidates` é consultado: um único candidato adota a identidade remota; zero, múltiplos ou falha de consulta viram `CONFLICT` — nunca há reinserção cega. Creates com ID de cliente estável (calendário) repetem com o mesmo ID |
| Recolhimento após reinício | Operação `IN_FLIGHT` idempotente (update/delete/create com ID estável) volta para `RETRY_WAIT`; `CREATE` não-estável interrompido vira `CONFLICT`, preservando o título local e evitando duplicata |
| Deleção já aplicada | `DELETE` que recebe 404 é reconhecido como já aplicado e a operação é concluída |
| Testes | `:core:synchronization` 33 unitários (0 falhas) e 18 de integração (0 falhas): sucesso, falha parcial, prevenção de duplicata e reinício no meio do voo; `:core:database` 36 unitários + 23 de integração (0 falhas) |
| Cobertura de linha | `:core:synchronization` 268/289 = 92,7%; `:core:database` 252/259 = 97,3% — limite de 80% inalterado |
| Governança de DAO | Transições do processador separadas em `OutboxProcessorDao` (5 funções) para manter `OutboxOperationDao` (8 funções) dentro dos limites do Detekt, sem supressões |
| Detekt / Lint / `coverageVerification` / `:app` assemble + testes | Verdes |

## Resultados reais (Fase 3 — Ticket 05)

Comando executado em 2026-12-02:

```bash
./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest --console=plain
```

Resultado: `BUILD SUCCESSFUL in 51s` (exit 0).

| Gate / artefato | Resultado real |
|---|---|
| Baseline por operação | Cada mutação enfileira `RemoteBaseline` (payload base + versão remota) via `OutboxWriter`; a comparação base/local/remoto deixa de depender do estado atual do dispositivo |
| Fetch e detecção de divergência | `OperationExecutor` busca o snapshot remoto antes de todo update/delete; versão divergente dispara merge, snapshot ausente dispara conflito de exclusão concorrente |
| Merge por campo | `TaskFieldMerger` faz merge três-vias: campo alterado só localmente recebe o valor local; só remotamente recebe o remoto; alterado nos dois lados vira conflito. Campos de identidade/metadados nunca conflitam (`id`, `accountId`, `remoteId`, `remoteVersion`, `updatedAt`); deleção remota concorrente e tombstone remoto também viram conflito |
| Conflitos persistidos | `sync_conflicts` guarda os dois payloads, o base, a versão remota e os campos conflitantes; a operação é marcada `CONFLICT` na mesma transação — nada é sobrescrito enquanto o conflito não é resolvido |
| Resolução manual | `SyncConflictService.resolve` aplica a escolha atomicamente: LOCAL re-enfileira (re-baseando a versão em conflito de campo, ou limpando a identidade remota e convertendo para `CREATE` quando o remoto foi excluído); REMOTE aplica o payload remoto (ou exclui a linha local se a exclusão veio do remoto) e remove a operação; conflito já resolvido não é reaplicado |
| Testes | `:core:synchronization` 46 unitários (0 falhas) + 26 de integração (0 falhas); `:core:database` 38 unitários + 23 de integração (0 falhas) |
| Cobertura de linha | `:core:synchronization` 490/529 = 92,6%; `:core:database` 281/304 = 92,4% — limite de 80% inalterado |
| Governança de tamanho | `RemoteBaseline` substituiu dois parâmetros soltos no `enqueue`; conversores de conflito movidos para `ConflictConverters`; `SyncEngine` passou a derivar o gateway interno — todos sem supressões, dentro dos limites do Detekt |
| Detekt / Lint / `coverageVerification` / `:app` assemble + testes | Verdes |

## Resultados reais (Fase 3 — Ticket 06)

Comando executado em 2026-12-02:

```bash
./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest --console=plain
```

Resultado: `BUILD SUCCESSFUL in 2m 28s` (exit 0; 440 tarefas, 215 executadas).

| Gate / artefato | Resultado real |
|---|---|
| Worker com Hilt | `SyncWorker` é `@HiltWorker`/`CoroutineWorker`; recebe `accountId` por input data e exige `NetworkType.CONNECTED`. `HiltWorkerFactory` vem de `androidx.hilt:hilt-work` + KSP |
| Trabalho único | `SyncScheduler.enqueue` usa `enqueueUniqueWork(uniqueWorkName(accountId), ExistingWorkPolicy.KEEP, …)`; o teste prova que dois enqueues mantêm um único `WorkInfo`, com o id do primeiro |
| Backoff alinhado ao motor | Request usa `BackoffPolicy.EXPONENTIAL` com `retryPolicy.firstRetryDelay`; o teto do `SyncRetryPolicy` foi reduzido para 5 h, o `MAX_BACKOFF_MILLIS` do WorkManager, para o agendamento do worker e o `nextAttemptAt` do motor concordarem |
| Decisão de retry | `SyncWorker` retorna `Result.retry()` quando alguma operação foi adiada ou `engine.nextDueAt(accountId)` ainda está no futuro; caso contrário `Result.success()`. `OutboxOperationDao.nextDueAt` dá suporte |
| Restrição de conectividade | `drainsTheOutboxOnlyWhenConnectivityIsAvailable`: 0 chamadas remotas e estado `ENQUEUED` antes da restrição; após `TestDriver.setAllConstraintsMet`, drena até `SUCCEEDED`, aplica o id remoto e esvazia o outbox |
| Recuperação de reinício | `recoversAnOperationInterruptedByProcessDeath` (operação `IN_FLIGHT` é reivindicada e concluída) e `pendingOperationsSurviveDatabaseCloseAndReopen` (banco em arquivo fechado/reaberto e drenado pelo worker) |
| Sem perda de dados | `defersATransientFailureAndResumesAfterTheBackoff`: `IOException` transitório deixa a operação em `RETRY_WAIT`; após o backoff o worker drena (2 chamadas remotas, outbox vazio). `aWorkerWithoutAnAccountFailsExplicitly` falha rápido sem chamadas remotas |
| Testes | `:core:synchronization` 54 unitários (0 falhas) + 33 de integração (0 falhas); `:core:database` 38 unitários + 23 de integração (0 falhas); `:app` 1 — todos verdes |
| Cobertura de linha | `:core:synchronization` 490/529 = 92,6%; `:core:database` 281/304 = 92,4%; `:core:model` 43/43 = 100% — limite de 80% inalterado |
| Detekt / Lint | Verdes com `abortOnError=true`, sem supressões |
| Escopo | Nenhuma API de rede, OAuth ou serviço externo foi iniciado; `:app` ainda não depende de `:core:synchronization`. A ligação de produção do `SyncRemotePort` e a ativação do `HiltWorkerFactory` no app entram com o roadmap item 5 |

## Aceite da Fase 1

**Veredito: Fase 1 — Fundação aceita localmente.** Todos os gates locais aprovados (R1.08/R1.09/R3.08/R3.10) passam de forma verde, o gate de cobertura de 80% e sua condição anti-passe-vazio estão provados ponta a ponta, e os workflows de CI/release e os placeholders de assinatura estão definidos e documentados.

A aceitação é **condicional aos pré-requisitos externos** que não podem ser satisfeitos neste ambiente: não há repositório Git/remote GitHub, então o workflow de PR nunca executou e a proteção da `main` não está configurada; não há keystore/segredos de assinatura, então nenhum APK assinado foi produzido; e nenhum smoke test em aparelho/conta real foi executado. Esses itens constam como pendentes, não como concluídos.

**A Fase 2 (UI) foi autorizada pelo proprietário e concluída na sequência.**

## Aceite da Fase 2

**Veredito: Fase 2 — UI aceita localmente.** O design system, o shell flutuante do dashboard, as preferências persistidas e o widget Glance 1×1 estão implementados e cobertos por gates verdes (build debug/release, APK instrumentado compilando, testes unitários, testes instrumentados executados, Detekt sem findings, Lint sem erros, `checkFeatureDependencies` verde). A aceitação é condicional aos mesmos pré-requisitos externos da Fase 1 e à execução da suíte no CI.

Os testes instrumentados (`MainActivityTest`, `DashboardWidgetLaunchTest`) foram executados no emulador local (AVD API 37): 5/5 passam, sem falhas, erros ou ignorados. A execução também ocorre no job de emulador do CI. A verificação em aparelho real (widget no launcher, abertura por toque, fechamento por toque externo) permanece no smoke test do proprietário.

A Fase 3 (dados e sincronização) foi autorizada pelo proprietário e concluída na sequência.

## Aceite da Fase 3

**Veredito: Fase 3 — Dados e sincronização aceita localmente.** O schema Room, o outbox transacional, o repositório offline-first, o motor de sincronização, a resolução de conflitos e o agendamento WorkManager com recuperação de reinício estão implementados e cobertos por gates verdes (build debug, testes unitários, testes de integração, Detekt sem findings, Lint sem erros, `coverageVerification` acima de 80%). As operações pendentes sobrevivem ao fechamento/reabertura do banco e são processadas quando a conectividade volta; dois enqueues não iniciam dois processadores para a mesma conta.

A aceitação é condicional aos pré-requisitos externos já registrados: o backend real (`SyncRemotePort`) chega com o roadmap item 5, quando `:app` passará a depender de `:core:synchronization` e o `HiltWorkerFactory` será ativado no grafo de produção. A verificação em aparelho/conta real permanece no smoke test do proprietário.

A Fase 4 (integrações — roadmap item 5) foi autorizada pelo proprietário em 2026-12-02 e concluída localmente em 2026-12-02.

## Resultados reais (Fase 4 — Ticket 01)

Verificação independente com `--rerun-tasks`: build, testes e gates verdes; 22 testes em `:core:network` sem falhas; cobertura de linhas 55/56 = 98,2% (gate 80%); Detekt 0 findings; Lint sem problemas; nenhum `@Suppress`/`@Ignore`/TODO. Bloqueio de cleartext comprovado em execução (o cliente recusa `http://` com `UnknownServiceException` e o servidor local não recebe a requisição). Redação de segredos comprovada no interceptor real (`token`, `access_token`, `api_key`, `key`, `secret` → `██`). `ApiFailure` mapeia todos os limites testados para resultados tipados. OkHttp 5.3.2 e Retrofit 3.0.0 resolvidos; `:core:network` não depende de `:core:authentication`.

## Resultados reais (Fase 4 — Ticket 02)

Verificação independente com `--rerun-tasks`: build, testes e gates verdes; 53 testes em `:core:authentication` sem falhas; cobertura de linhas 191/221 = 86,4% (gate 80%). O único código fracamente coberto é o adaptador de IPC do GMS (`PlayServicesIdentityClient`), inacessível em JVM, e a fiação gerada do Hilt, excluída como código gerado (`**/HiltWrapper_*.*`). Detekt 0 findings; Lint 0 erros e 2 avisos `UseKtx` não bloqueantes. Nenhum segredo, token ou statement de log em `src/main`; `google-services.json` ausente. Isolamento de troca de conta/logout coberto por `GoogleAuthSessionAccountSwitchTest`; identidade derivada de `userinfo.sub`; configuração OAuth documentada em `docs/oauth-google-setup.md` sem credenciais.

## Resultados reais (Fase 4 — Ticket 03)

Verificação independente com veredito PASS em 2026-12-02. Comando executado:

```bash
./gradlew :core:database:testDebugUnitTest :core:database:integrationTest \
  :core:database:coverageVerification :core:database:coverageReport \
  :core:database:detekt :core:database:lintDebug --console=plain
```

Resultado: `BUILD SUCCESSFUL`.

| Gate / evidência | Resultado real |
|---|---|
| Testes unitários | 65 testes, 0 falhas, 0 erros, 0 ignorados (13 classes) |
| Testes de integração | 33 testes, 0 falhas, 0 erros, 0 ignorados (5 classes) |
| Cobertura de linha | 709/734 = 96,6% (gate 80%) |
| Detekt | 0 findings |
| Android Lint | 0 erros |
| Schema exportado | `3.json` DDL-equivalente a `MIGRATION_2_3` (25/25 statements) |
| Supressões | nenhuma |
| Migração v2→v3 | Dados de `accounts`, `tasks` e `outbox_operations` preservados; sem fallback destrutivo |
| Isolamento por conta | Consultas não retornam linhas de outra conta (sondas adversariais) |
| Retenção | Pruning atinge somente cache expirado de clima/notícias/YouTube; nunca outbox nem tarefas |
| Deduplicação de alertas | Chave persistida verificada |

Observações não bloqueantes: (1) o teste de migração não semeia a tabela v1 `sync_conflicts` antes do upgrade, embora a preservação de contas/tarefas/outbox seja verificada; (2) os mappers de integração estão divididos em quatro arquivos para respeitar os limites do Detekt; (3) `OutboxProcessorDao` não possui provider Hilt — fora do escopo deste ticket, pois o motor constrói o DAO a partir do banco.

## Resultados reais (Fase 4 — Ticket 04)

Verificação em 2026-12-02. Comando executado:

```bash
./gradlew :core:weather:testDebugUnitTest :core:weather:coverageVerification :core:weather:coverageReport \
  :core:weather:detekt :core:weather:lintDebug :feature:weather:testDebugUnitTest \
  :feature:weather:detekt :feature:weather:lintDebug --console=plain
```

Resultado: `BUILD SUCCESSFUL`.

| Gate / evidência | Resultado real |
|---|---|
| Testes `:core:weather` | 58 testes, 0 falhas, 0 erros |
| Testes `:feature:weather` | 6 testes, 0 falhas, 0 erros |
| Cobertura de linha (`:core:weather`) | 407/430 = 94,6% (gate 80%) |
| Detekt (`:core:weather`, `:feature:weather`) | 0 findings |
| Android Lint (`:core:weather`, `:feature:weather`) | 0 erros |
| Supressões | nenhuma |

Cobertura de testes: contrato MockWebServer (parâmetros documentados, decodificação, 403/404/429/5xx/418, JSON malformado, seção horária vazia), mapper (tolerância a arrays paralelos curtos, timestamps sem offset interpretados no fuso da localização), regras de alerta R2.02, deduplicação persistida em Room, bandas de atualidade (FRESH/STALE/EXPIRED), DataStore de configurações, agendamento WorkManager e integração com Room (escrita atômica por localização, falha preserva cache, atualização parcial, mapeamento de falhas HTTP, alertas gravados no refresh).

Observações: o `WeatherAlertEvaluator` foi refatorado para atender aos limites do Detekt sem supressões (regra de temperatura extraída para `TemperatureRule`, `descriptionPtBr` por mapa, `@QueryMap` no cliente). Dois avisos de compilação não bloqueantes permanecem (`@OptIn(ExperimentalCoroutinesApi::class)` ausente em um teste e alvos de `@Inject` em `DataStoreWeatherSettingsRepository`/`WeatherRefreshScheduler`); não afetam os gates.

## Resultados reais (Fase 4 — Ticket 05)

Verificação em 2026-12-02. Comando executado:

```bash
./gradlew :core:news:testDebugUnitTest :core:news:coverageVerification :core:news:coverageReport \
  :core:news:detekt :core:news:lintDebug :feature:news:testDebugUnitTest \
  :feature:news:detekt :feature:news:lintDebug --console=plain
```

Resultado: `BUILD SUCCESSFUL`.

| Gate / evidência | Resultado real |
|---|---|
| Testes `:core:news` | 75 testes, 0 falhas, 0 erros, 0 ignorados (8 classes) |
| Testes `:feature:news` | 10 testes, 0 falhas, 0 erros, 0 ignorados (1 classe) |
| Cobertura de linha (`:core:news`) | 554/572 = 96,9% (gate 80%) |
| Detekt (`:core:news`, `:feature:news`) | 0 findings |
| Android Lint (`:core:news`, `:feature:news`) | nenhum problema |
| Supressões | nenhuma |

Cobertura de testes: parser RSS 2.0/Atom 1.0/RDF com `XmlPullParser` real sob Robolectric, rejeição de `<!DOCTYPE` (XXE e billion laughs), limites de itens e de corpo, `xml:base`, `media:description`/`content:encoded`, datas RFC 822/1123 e ISO-8601 (inclusive dia da semana incorreto), contrato MockWebServer (429/5xx/malformado/corpo grande), repositório Room (cache como fonte da UI, retenção de 7 dias, falha preserva cache), refresh único de 30 minutos e UI de notícias com estados offline/stale/erro.

Desvio registrado: o ticket pedia `FEATURE_VALIDATION=false`, mas o `KXmlParser` do Android lança `XmlPullParserException: unsupported feature` mesmo ao desabilitar; a validação não é habilitada por padrão, então o parser define apenas `FEATURE_PROCESS_NAMESPACES=true` e `FEATURE_PROCESS_DOCDECL=false`, sem alterar a postura de segurança. Também foi descoberto que o `KXmlParser` devolve `""` (não `null`) como namespace de elementos sem namespace; o parser normaliza isso antes da correspondência de elementos.

## Resultados reais (Fase 4 — Tickets 06 e 07)

Verificação em 2026-12-02. Comando executado:

```bash
./gradlew :core:youtube:testDebugUnitTest :core:youtube:coverageVerification :core:youtube:coverageReport \
  :core:youtube:detekt :core:youtube:lintDebug :feature:youtube:testDebugUnitTest \
  :feature:youtube:detekt :feature:youtube:lintDebug \
  :core:tasks:testDebugUnitTest :core:tasks:coverageVerification :core:tasks:coverageReport \
  :core:tasks:detekt :core:tasks:lintDebug :feature:tasks:testDebugUnitTest \
  :feature:tasks:detekt :feature:tasks:lintDebug --console=plain
```

Resultado: `BUILD SUCCESSFUL`.

| Gate / evidência | Resultado real |
|---|---|
| Testes `:core:youtube` | 64 testes, 0 falhas, 0 erros, 0 ignorados (8 classes) |
| Testes `:feature:youtube` | 10 testes, 0 falhas, 0 erros, 0 ignorados (1 classe) |
| Testes `:core:tasks` | 71 testes, 0 falhas, 0 erros, 0 ignorados (8 classes) |
| Testes `:feature:tasks` | 14 testes, 0 falhas, 0 erros, 0 ignorados (1 classe) |
| Cobertura de linha (`:core:youtube`) | 365/412 = 88,6% (gate 80%) |
| Cobertura de linha (`:core:tasks`) | 522/578 = 90,3% (gate 80%) |
| Detekt (`:core:youtube`, `:feature:youtube`, `:core:tasks`, `:feature:tasks`) | 0 findings |
| Android Lint (quatro módulos) | nenhum problema |
| Supressões | nenhuma |

Cobertura de testes: YouTube — contrato MockWebServer de subscriptions/playlistItems (401, 403-quota, 429 com `Retry-After`, 5xx, JSON malformado), mapeamento de DTOs (thumbnail preferida, `videoPublishedAt` sobre `publishedAt`, campos obrigatórios), repositório Room com retenção de 7 dias e falha preservando cache, refresh único de 6 horas e UI com agrupamento por canal, filtros e estados offline/stale/erro. Tasks — contrato MockWebServer de listas e tarefas (create/update/delete, 401, 403-quota, 429, 5xx, timeout), `SyncRemotePort` com id composto `listId|taskId`, candidatos de create com `updatedMin`, merge/conflict por campo, isolamento por conta, refresh de 15 minutos e UI com indicadores pendentes/erro.

Correções feitas ao fechar o gate: `TasksApi.tasks` passou de `@QueryMap Map<String, String?>` para `Map<String, String>`, pois o Retrofit rejeita valores nulos no mapa (`Query map contained null value for key 'pageToken'`) — o `pageToken` ausente agora é simplesmente omitido no `buildMap` dos dois chamadores; o teste de DataStore de tasks usa um `DataStore<Preferences>` em memória porque a store de arquivo não consegue substituir o arquivo no Windows (limitação da biblioteca, asserções inalteradas); `HttpException` nos testes de erro é construído a partir de uma `retrofit2.Response` real; `toVideos` é chamada na página (`PlaylistItemListResponse`), não no item; `Instant.minusSeconds` recebe argumento posicional (método Java).

## Resultados reais (Fase 4 — Ticket 08)

Verificação em 2026-12-02. Comandos executados:

```bash
./gradlew :core:calendar:testDebugUnitTest :core:calendar:coverageVerification :core:calendar:coverageReport \
  :core:calendar:detekt :core:calendar:lintDebug :feature:calendar:testDebugUnitTest \
  :feature:calendar:detekt :feature:calendar:lintDebug --console=plain
./gradlew :core:synchronization:testDebugUnitTest :core:synchronization:coverageVerification \
  :core:synchronization:detekt :core:synchronization:lintDebug --console=plain
```

Resultado: `BUILD SUCCESSFUL` em ambos.

| Gate / evidência | Resultado real |
|---|---|
| Testes `:core:calendar` | 108 testes, 0 falhas |
| Testes `:feature:calendar` | 7 testes, 0 falhas |
| Testes `:core:synchronization` | 58 testes, 0 falhas |
| Cobertura de linha (`:core:calendar`) | 789/850 = 92,8% (gate 80%) |
| Cobertura de linha (`:core:synchronization`) | 490/529 = 92,6% (gate 80%) |
| Detekt / Android Lint | verdes nos três módulos; `maxIssues: 0` inalterado |
| Supressões | nenhuma |

Cobertura de testes: contrato MockWebServer (janela de leitura, insert com id de cliente e `useDefault:false`, patch `If-Match` com descrição limpa, delete `If-Match`+`sendUpdates=none`, 401/403-quota/429/5xx/JSON malformado), adaptador `SyncRemotePort` (GET-by-id antes de criar, recuperação de create com timeout, leitura do vencedor em 409, recusa de eventos não simples, fetch cancelado→nulo, resolução de calendário com id local≠remoto, candidatos direto+janela), repositório Room (outbox na mesma transação, refresh preserva trabalho não sincronizado, tombstone), gateway (`applyRemoteIdentity`, payload mesclado, tombstone remoto, delete local), worker/scheduler de 15 minutos, janela −7/+30 e UI com estados vazio/offline/erro e strings PT-BR.

Correções feitas ao fechar o gate: `EventRemindersBody.useDefault` recebeu `@EncodeDefault` (sem isso `encodeDefaults=false` omitia `useDefault:false` e o Google cairia nos lembretes padrão do calendário); os testes de contrato passaram a afirmar sobre `Response<T>`; fixtures do adaptador usam id base32hex válido (`evt01`); o erro de lint `NonObservableLocale` foi corrigido com `LocalLocale.current.platformLocale`.

Pendência de costura (ticket 10): `CalendarSyncRemoteAdapter` ainda não está vinculado ao `SyncRemotePort` — o despachante único de tasks+calendar é do ticket 10; o `CalendarRefreshWorker` precisa do `@HiltWorker` em `:app` e do agendamento no login; a navegação/`dashboard` do `:app` para `:feature:calendar` também é do ticket 10.

## Resultados reais (Fase 4 — Ticket 09)

Verificação em 2026-12-02. Comando executado:

```bash
./gradlew :core:notifications:testDebugUnitTest :core:notifications:coverageVerification \
  :core:notifications:coverageReport :core:notifications:detekt :core:notifications:lintDebug --console=plain
```

Resultado: `BUILD SUCCESSFUL in 18s`.

| Gate / evidência | Resultado real |
|---|---|
| Testes `:core:notifications` | 37 testes, 0 falhas, 0 erros, 0 ignorados (9 classes) |
| Cobertura de linha (`:core:notifications`) | 219/252 = 86,9% (gate 80%) |
| Detekt (`:core:notifications`) | 0 findings |
| Android Lint (`:core:notifications`) | nenhum problema |
| Supressões | nenhuma |

Cobertura de testes: canais independentes idempotentes (`weather_alerts` DEFAULT, `reminders` HIGH) com strings PT-BR; permissão (`POST_NOTIFICATIONS` por API, `areNotificationsEnabled`, negação permanente persistida e deep-link para configurações); entrega de lembrete com re-leitura do Room, tombstone/offset divergente ignorados, deduplicação persistida após post; agendamento exato com fallback inexato e `SCHEDULE_EXACT_ALARM`; identidade do `PendingIntent` no data URI; reschedule em BOOT/MY_PACKAGE_REPLACED/TIMEZONE_CHANGED/TIME_SET; alertas de clima com dedup persistido, limite de idade de 90 minutos e `setOnlyAlertOnce`.

Correções feitas ao fechar o gate (sem supressões, sem enfraquecer testes): criação de `PermissionedNotificationPoster` como ponto único de postagem com a checagem de permissão no mesmo método de `notify` (exigência do Lint `MissingPermission`); `recordPermissionResult` passou a sempre persistir o valor calculado, corrigindo um bug real em que uma negação ainda re-solicitável não limpava a marca de negação permanente; `@ChecksSdkIntAtLeast` e guarda explícita de `SDK_INT >= 33` para `AnnotateVersionCheck`/`InlinedApi`; `Intent.removeExtra` (void) usado com `.apply`; `ReminderDelivery.deliver` reorganizado para `ComplexCondition`/`ReturnCount`; testes de postagem concedem `POST_NOTIFICATIONS` no `@Before` porque o Robolectric nega por padrão, enquanto os testes de negação mantêm o bloqueio e afirmam que nada é postado nem marcado.

Pendência de costura (ticket 10): o fluxo Compose que dispara o diálogo de permissão ao habilitar alertas/lembretes, a ligação de `AccountIdsProvider` e a programação dos lembretes no início do app são do ticket 10; este módulo entrega o estado de permissão, o gate, o intent de configurações e a persistência.

## Resultados reais (Fase 4 — Ticket 10)

Verificação em 2026-12-02. Comandos executados (todos reais, saída observada):

```bash
./gradlew :feature:news:testDebugUnitTest :feature:weather:testDebugUnitTest --console=plain
./gradlew :feature:dashboard:testDebugUnitTest --console=plain
./gradlew :app:compileDebugAndroidTestKotlin --console=plain
./gradlew testDebugUnitTest :app:lintDebug detekt checkFeatureDependencies verifyCoverage :app:assembleDebug --console=plain
```

Resultado: gate completo `BUILD SUCCESSFUL in 21s` (1262 tarefas: 19 executadas, 1243 up-to-date).

| Gate / evidência | Resultado real |
|---|---|
| Testes unitários totais | 734 testes em 20 módulos, 0 falhas / 0 erros / 0 ignorados |
| Testes `:feature:news` / `:feature:weather` / `:feature:dashboard` | 6 + 6 + 5 testes, 0 falhas |
| Cobertura de linha (`:core:model`) | 166/167 = 99,4% (gate 80%) |
| `checkFeatureDependencies` | verde (nenhum módulo de feature depende de outro) |
| `verifyCoverage` | verde em todos os módulos medidos |
| Detekt (global) | 0 findings; `maxIssues: 0` inalterado |
| Android Lint (`:app`) | sem erros |
| `:app:assembleDebug` | `BUILD SUCCESSFUL` |
| `:app:compileDebugAndroidTestKotlin` | `BUILD SUCCESSFUL` |

Cobertura do ticket: painel de configurações (tema com escuro padrão + claro/sistema, ordem e expansão das seções, limites de clima, fontes RSS por categoria, listas de tarefas e calendários selecionados, atualização manual, notificações e conta Google); `MainActivity` passa a renderizar as seções reais (`WeatherRoute`/`NewsRoute`/`YouTubeRoute`/`TasksRoute`/`CalendarRoute`) via slot `sectionContent`; gráfico Hilt de produção com `CompositeSyncRemotePort` (tasks+calendar), `ActiveAccountIdsProvider`, `IntegrationActivation` disparando agendamento por conta, `SyncWorker` e `AppBootstrap`; intervalos aprovados (clima 30 min, notícias 30 min, YouTube 6 h, tarefas/calendário 15 min).

Correções feitas ao fechar o gate (sem enfraquecer testes nem baixar cobertura): o `MainActivityTest` instrumentado estava desatualizado (referenciava strings inexistentes em `:feature:dashboard` e usava `onAllNodesWithText` nos `IconButton`s de controle); passou a usar as strings reais de `:core:designsystem` e `onAllNodesWithContentDescription`, e o teste de colapso passou a afirmar o texto de seção recolhida. Foi detectada e corrigida uma regressão real de cobertura em `:core:model` (0,28 < 0,80) porque a Fase 4 adicionou muitos modelos de integração; três arquivos de teste de contrato de modelo (`WeatherModelsTest`, `NewsAndMediaModelsTest`, `CalendarAndSelectionModelsTest`, 17 testes) elevaram o módulo a 99,4% sem nenhuma exclusão no gate.

Pendência de aceitação: os cenários transversais da fase (início offline, cache, outbox após morte de processo, prevenção de duplicata, troca de conta, negação de permissão, migração) e a revisão de segurança consolidada são do ticket 11.

## Aceite da Fase 4

**Veredito: Fase 4 — Integrações aceita localmente.** O gate completo (`qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest`) terminou `BUILD SUCCESSFUL in 25s` em 2026-12-02, com 734 testes unitários e 70 testes de integração sem falhas, cobertura de linha entre 86,1% e 99,4% em todos os 11 módulos de lógica (nenhum gate abaixo de 80%, nenhuma exclusão de código escrito à mão — só artefatos gerados: Hilt/Dagger, implementações Room `*_Impl` e pontes do compilador Kotlin/corrotinas), Detekt 0 findings e Lint sem erros. Nenhum teste foi enfraquecido, removido ou ignorado. Após o ajuste de autorização incremental do YouTube (botão em Ajustes + revogação no logout), o mesmo gate foi reexecutado em 2026-12-02: `BUILD SUCCESSFUL in 1m 36s` — `1209 actionable tasks: 172 executed, 1037 up-to-date`; totais inalterados (734 unitários + 70 de integração, 0 falhas), cobertura `:core:authentication` 192/223 = 86,1%.

A revisão de segurança confirmou: cliente HTTPS-only (todas as `connectionSpecs` TLS), `allowBackup="false"`, nenhum segredo/token/keystore/`google-services.json` no repositório ou nos logs, parser de feed rejeitando `<!DOCTYPE` (XXE), escopos OAuth mínimos e incrementais, ausência de telemetria/analytics e workflow de PR sem `secrets.*`. O pré-requisito manual de OAuth está documentado em `docs/oauth-google-setup.md`; o app compila e roda sem credenciais. A conta Google é configurável pela própria interface: conectar/desconectar e autorizar Tarefas, Agenda e YouTube de forma incremental; o logout revoga `openid`/`email`, tasks, calendar e `youtube.readonly`.

Cenários transversais comprovados por suítes verdes: CRUD offline de tarefas/calendário com outbox atômica; outbox sobrevivendo ao fechamento/reabertura do banco e à morte de processo; perda de rede no meio da sincronização; prevenção de criação duplicada e tratamento de resposta ambígua; 401/reautorização; troca de conta/logout com isolamento da outbox; expiração de cache e supressão de dados obsoletos; negação de permissão de notificação; migração v2→v3 preservando dados.

**Pendências externas (requerem o proprietário):** smoke test com conta Google real, PR/merge/tag em `main` protegida e smoke test do APK **assinado** (AC10). A instalação e a validação em dispositivo já foram executadas localmente (item 6).

## Item 6 do roadmap — Testes integrados, revisão de segurança, validação em dispositivo e APK assinado

Autorizado pelo proprietário em 2026-12-03 (levantando a parada explícita registrada no aceite da Fase 4). Execução local concluída no mesmo dia; a assinatura e o smoke test com conta real permanecem com o proprietário.

**Dispositivo.** Emulador `Medium_Phone_API_37.0` (Google APIs Play Store, x86_64, Android API 37), iniciado headless em `emulator-5554`, 1080×2400 px @ 420 dpi (411×914 dp). Nenhum emulador novo precisou ser baixado; o AVD já existente foi reutilizado.

**Testes instrumentados.** `./gradlew :app:connectedDebugAndroidTest --console=plain` → `BUILD SUCCESSFUL in 32s`; **5 testes, 0 falhas, 0 erros, 0 ignorados** (`MainActivityTest` 4 + `DashboardWidgetLaunchTest` 1). O painel flutuante abre em janela de diálogo `[55,360][1025,2040]` px, renderiza as cinco seções e fecha por voltar e pelo botão Fechar.

**Gate completo.** `./gradlew qualityCheck verifyCoverage integrationTest :app:assembleDebug :app:testDebugUnitTest --console=plain` → `BUILD SUCCESSFUL in 1m 13s`, `1209 actionable tasks: 116 executed, 1093 up-to-date`. **735 testes unitários** (21 módulos com resultados) e **70 testes de integração**, 0 falhas, 0 erros, 0 ignorados; Detekt 0 findings; Lint sem erros; cobertura de linha inalterada entre 86,1% e 99,4% nos 11 módulos de lógica (authentication 192/223, calendar 789/850, database 709/734, model 166/167, network 55/56, news 554/572, notifications 219/252, synchronization 490/529, tasks 522/578, weather 407/430, youtube 365/412). Nenhum gate foi baixado e nenhum teste foi removido ou enfraquecido.

**Defeito real encontrado e corrigido na validação.** O teste instrumentado `displayEveryDashboardSection` falhou de forma determinística em "Tarefas": o cabeçalho da seção tinha as três ações da feature ("Listas", "Atualizar", "Nova tarefa") mais os três controles do host na mesma `Row`; a 411 dp de largura a soma ultrapassava o espaço disponível, o título ponderado "Tarefas" ficava com largura **0 px** e o botão de recolher era cortado (inutilizável). A árvore de semântica do emulador confirmou o nó `Text='[Tarefas]'` com `l=84, r=84`. Correção em produção: `SectionCard` passou a separar o título + controles do host (linha do título) das ações da feature (linha própria em `FlowRow`, que quebra em vez de cortar). Regressão adicionada em `SectionHeaderLayoutTest` (Robolectric, largura 320 dp): falha no layout antigo e passa no corrigido. O título de todas as seções e o controle de recolher voltaram a ser visíveis, e os 5 testes instrumentados passaram.

**Validação manual em aparelho.** APK debug instalado (`adb install -r app/build/outputs/apk/debug/app-debug.apk`), `MainActivity` aberta e hierarquia de UI capturada: cabeçalho PDash/Ajustes/Fechar, seção Clima com dados reais (Sorocaba 20 °C, Santo Amaro 18 °C, "Atualizado às 07:08", atribuição Open-Meteo CC BY 4.0) e início de Notícias, sem tela em branco nem bloqueio por rede.

**APK assinado (pendente do proprietário).** `./gradlew :app:assembleRelease` gera o APK **não assinado** com sucesso sem segredos (a configuração de assinatura só lê `PDASH_RELEASE_KEYSTORE`, `PDASH_RELEASE_KEYSTORE_PASSWORD`, `PDASH_RELEASE_KEY_ALIAS` e `PDASH_RELEASE_KEY_PASSWORD` do ambiente). Para produzir o APK assinado: criar o keystore, exportar as quatro variáveis localmente ou cadastrar `RELEASE_KEYSTORE_BASE64`/senhas/alias nas *secrets* do environment `release` do GitHub, e publicar a tag `v*` — o workflow [`release.yml`](.github/workflows/release.yml) decodifica o keystore, builda `:app:assembleRelease` e valida com `apksigner verify --print-certs`. Passo a passo em [`.github/RELEASE_SIGNING.md`](.github/RELEASE_SIGNING.md). Nenhuma credencial é inventada nem versionada.

**Revisão de segurança.** Repetida sobre o diff: sem segredos/tokens/keystores ou `google-services.json` no repositório ou nos logs; `allowBackup="false"`; cliente HTTPS-only; parser de feed sem `<!DOCTYPE` (XXE); escopos OAuth mínimos e incrementais; sem telemetria; workflow de PR sem `secrets.*`. O pré-requisito manual de OAuth continua documentado em [`docs/oauth-google-setup.md`](docs/oauth-google-setup.md).

**Pré-requisitos externos restantes (proprietário):** smoke test com conta Google real em aparelho, geração/publicação do APK assinado por tag, e PR/merge/tag em `main` protegida (AC10).

## Rastreabilidade de tickets da Fase 4 (Integrações)

| Ticket | Título | Status |
|---|---|---|
| 01 | Fundação de rede (`:core:network`) | Concluído (verificado) |
| 02 | Autorização Google (`:core:authentication`) | Concluído (verificado) |
| 03 | Schema Room v3 para integrações | Concluído (verificado) |
| 04 | Clima e alertas (`:core:weather` + `:feature:weather`) | Concluído (verificado) |
| 05 | Notícias RSS (`:core:news` + `:feature:news`) | Concluído (verificado) |
| 06 | YouTube (`:core:youtube` + `:feature:youtube`) | Concluído (verificado); costura de produção no ticket 10 |
| 07 | Google Tasks (`:core:tasks` + `:feature:tasks`) | Concluído (verificado); `SyncRemotePort` de produção no ticket 10 |
| 08 | Google Calendar (`:core:calendar` + `:feature:calendar`) | Concluído (verificado); costura de produção no ticket 10 |
| 09 | Notificações e lembretes (`:core:notifications`) | Concluído (verificado); costura de produção no ticket 10 |
| 10 | Settings, costura do dashboard e ativação de produção | Concluído (verificado) |
| 11 | Aceite da fase de integrações | Concluído (verificado) |

## Rastreabilidade de tickets da Fase 5 (UI refresh)

| Ticket | Título | Status |
|---|---|---|
| 01 | Design tokens: paleta escura, gradientes, forma de cartão 16dp | Concluído |
| 02 | Cartões filled tonal + cabeçalhos despoluídos (sem ↑/↓) | Concluído |
| 03 | Resumos de seção recolhida + padrão curado de primeira abertura | Concluído |
| 04 | Chrome do dashboard: cabeçalho icônico + gradiente de fundo | Concluído |
| 05 | Chip discreto de sincronização/offline | Concluído |
| 06 | Settings: quatro grupos recolhíveis | Concluído |
| 07 | Polimento: animação de expandir/recolher, consistência de estado, acessibilidade e aceite | Concluído (PR #8) |

## Bloqueios

Nenhum bloqueio técnico na fundação nem na fase de UI.

## Pré-requisitos externos ainda não concluídos (PROJECT_PLAN §16)

- Criação/proteção da `main` no repositório GitHub.
- Projeto Google Cloud e credenciais OAuth.
- Validação de cotas e políticas de cache/logout.
- Geração e guarda da chave de assinatura.
- Dispositivo e conta para smoke test real antes da primeira release.

Nenhum destes é resultado validado; estão registrados como pendências da fase correspondente.

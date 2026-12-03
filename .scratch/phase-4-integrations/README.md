# Fase 4 — Integrações (roadmap item 5)

Autorizada pelo proprietário em 2026-12-02. Fonte de verdade: `PROJECT_PLAN.md` §7 (item 5), R2.01–R2.10, §8/AC01–AC10 e §16.

## Objetivo

Ligar o PDash a dados reais mantendo o offline-first: rede compartilhada, autorização Google, schema Room v3, clima, notícias RSS, YouTube, Google Tasks, Google Calendar, notificações/lembretes e a costura final de UI/settings. Nenhum backend próprio; custo recorrente zero.

## Tickets e arestas de bloqueio

```
01 rede ─┬─> 02 auth ─┬─> 06 youtube
         │            ├─> 07 tasks
         │            └─> 08 calendar
         └─> 03 room v3 ─┬─> 04 clima ──┐
                         ├─> 05 notícias │
                         ├─> 06 youtube  │
                         ├─> 07 tasks    ├─> 09 notificações ─> 10 costura ─> 11 aceite
                         └─> 08 calendar ┘
```

- **01** Rede (`:core:network`) — sem bloqueios.
- **02** Autorização Google (`:core:authentication`) — bloqueado por 01.
- **03** Schema Room v3 — sem bloqueios (formas seguem `specs/*.md`).
- **04** Clima e alertas — bloqueado por 01, 03.
- **05** Notícias RSS — bloqueado por 01, 03.
- **06** YouTube — bloqueado por 01, 02, 03.
- **07** Google Tasks (inclui `SyncRemotePort` de tarefas) — bloqueado por 01, 02, 03.
- **08** Google Calendar (inclui entidade real e gateway; único ticket que edita `:core:synchronization`) — bloqueado por 01, 02, 03.
- **09** Notificações e lembretes — bloqueado por 04, 08.
- **10** Settings, costura do dashboard e ativação de produção — bloqueado por 04–09.
- **11** Aceite da fase — bloqueado por 01–10.

## Especificações de fontes oficiais

Em `specs/`, cada arquivo cita documentação primária e fixa versões/contratos antes da implementação:

- `network-foundation.md` — Retrofit 3, OkHttp 5, conversor de serialização, MockWebServer, HTTPS-only.
- `google-auth-tasks-calendar.md` — AuthorizationClient, escopos mínimos/incrementais, endpoints de Tasks e Calendar, limitações.
- `weather-news.md` — Open-Meteo, códigos WMO, feeds RSS/Atom e parsing seguro.
- `youtube.md` — Data API v3, endpoints, cotas, limites de cache.
- `notifications-alarms.md` — canais, permissões, exact alarms e fallback, reinício.

## Regras de execução paralela

1. **Um único runner Gradle.** Builds concorrentes travam `classes.jar` no Windows. Agentes que só editam arquivos nunca rodam `./gradlew`; a build é feita em série pelo coordenador.
2. **Posse disjunta de módulos.** Cada agente de implementação é dono de módulos que mais ninguém edita no mesmo lote. Arquivos compartilhados (`settings.gradle.kts`, `gradle/libs.versions.toml`, `:app`) são editados pelo coordenador.
3. **Fundações primeiro.** 01 (rede), 02 (auth) e 03 (schema) são pré-requisitos; features (04–08) só começam depois que as fundações compilam.
4. **Sem isolamento por worktree.** O projeto não é um repositório Git; agentes rodam no mesmo diretório, daí a regra 2.
5. **Verificação independente.** Cada lote não trivial passa por um agente de verificação antes do aceite.

## Fora de escopo desta fase

- Backend próprio ou qualquer serviço pago.
- Reproduzir o algoritmo de recomendação do YouTube ou scraping não autorizado.
- Roadmap item 6 (validação final em aparelho, APK assinado) — exige autorização explícita.

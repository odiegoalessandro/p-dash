# PDash — Plano mestre

**Versão:** 1.1.0 | **Data:** 2026-12-03 | **Estado:** definição 1.0.0 preservada; emenda R3.02 (widget Brief) aprovada pelo proprietário

## 1. Governança
- Usuário: autoridade final sobre arquitetura, tecnologias, requisitos e aceite.
- Assistente: análise, propostas, implementação, testes e documentação conforme aprovações.
- Máximo de três rodadas de perguntas, até dez perguntas de alternativas por rodada. Cada pergunta terá recomendação e justificativa.
- Registrar perguntas, alternativas, recomendações, respostas literais, decisão, motivação e consequências. Não tratar recomendação como aprovação. Alterações futuras devem preservar o histórico.
- Não implementar antes da conclusão das três rodadas. Lacunas remanescentes devem ser registradas como bloqueios, não decididas silenciosamente.
- Este arquivo deverá integrar o repositório e evoluir por commits; repositório ainda não criado.

## 2. Decisões já expressas pelo usuário
| ID | Decisão | Estado |
|---|---|---|
| D001 | Aplicativo Android de uso pessoal, acessível por widget minimalista que abre o dashboard | Aprovado |
| D002 | Clima de Sorocaba e São Paulo, próximo de Santo Amaro | Aprovado |
| D003 | Notícias e vídeos personalizados da conta YouTube | Aprovado; recomendações oficiais indisponíveis via API pública, alternativa por inscrições |
| D004 | To-do list integrada ao Google Tasks/Calendar; compromissos e lembretes | Aprovado |
| D005 | Offline-first: leitura em cache, criação de tarefas offline e sincronização ao recuperar conexão | Aprovado |
| D006 | Alertas meteorológicos | Aprovado |
| D007 | Sem funcionalidades extras sugeridas (trânsito, notas, finanças, read later, GitHub feed, flashcards) | Aprovado |
| D008 | Custo recorrente zero para uso pessoal, respeitando cotas e condições | Aprovado como restrição |
| D009 | Branch principal com esteira de testes | Aprovado; mecanismo definido em R1.06–R1.09 e R3.08 |
| D010 | Três rodadas, até dez perguntas cada; usuário decide, assistente executa; registro completo em Markdown | Aprovado |

## 3. Rodada 1 — Engenharia de software
Rodada concluída: 10/10 decisões aprovadas; todas coincidem com as recomendações. Observações literais: Nenhuma. As opções não escolhidas permanecem registradas.

| ID | Pergunta | Alternativas | Recomendação e motivo | Resposta literal / decisão |
|---|---|---|---|---|
| R1.01 | Stack Android? | A. Kotlin + Compose + Glance; B. Flutter + integração nativa; C. Java + XML | A — integração nativa, menos bridges e suporte direto ao ciclo de vida | A — Kotlin + Jetpack Compose + Glance |
| R1.02 | Estrutura de módulos? | A. Módulo app único organizado por feature; B. Multi-module por feature/core; C. Multi-module por camada de cada feature | B — isolamento de integrações e testes sem multiplicar módulos por camada | B — Multi-module por feature e core |
| R1.03 | Arquitetura de aplicação? | A. MVVM + Repository + casos de uso seletivos; B. Clean Architecture estrita; C. MVI completo | A — fluxo unidirecional de estado, separação de responsabilidades sem abstrações desnecessárias | A — MVVM + Repository + Use Cases seletivos |
| R1.04 | Persistência e sincronização? | A. Room + outbox transacional + WorkManager; B. Room + fila em memória; C. Backend de sincronização próprio | A — durabilidade offline e retomada após reinício sem infraestrutura | A — Room + Transactional Outbox + WorkManager |
| R1.05 | Dependências e build? | A. Hilt, Retrofit/OkHttp, Kotlin serialization, Coroutines/Flow, Gradle Kotlin DSL e version catalog; B. Koin e Ktor com restante equivalente; C. DI manual e clientes HTTP manuais | A — ecossistema Android consolidado e dependências centralizadas | A — Hilt + Retrofit + OkHttp + Kotlin Serialization + Coroutines/Flow + Gradle Kotlin DSL + Version Catalog |
| R1.06 | Hospedagem do código? | A. GitHub público; B. GitHub privado gratuito; C. GitHub privado com plano que suporte proteção | A — proteção nativa e CI sem cobrança de minutos padrão em repositório público; código visível, nenhum dado pessoal ou credencial versionado | A — GitHub público gratuito |
| R1.07 | Estratégia Git? | A. Trunk-based com main e branches curtas, PR e squash; B. GitFlow com develop e release; C. Commits diretos na main | A — baixo overhead e integração frequente; proteção depende de R1.06 | A — Trunk-based: main + branches curtas + PR + squash merge |
| R1.08 | Quality gates? | A. Lint, detekt, formatação, unitários, integração Room/HTTP e build em PR; testes instrumentados em emulador no PR; B. mesmos gates sem emulador em todo PR (manual ou agendado); C. somente unitários e build | A — cobre persistência, integração e regressões Android; monitorar consumo de CI | A — Lint + Detekt + formatação + testes unitários + integração + testes instrumentados em emulador + build |
| R1.09 | Política de cobertura? | A. 80% de linhas nos módulos de lógica próprios, sem código gerado/UI declarativa; cenários críticos obrigatórios; B. 90% global; C. sem percentual, cenários críticos obrigatórios | A — baseline mensurável sem premiar testes triviais; cobertura não substitui testes de comportamento | A — 80% de cobertura de linhas nos módulos de lógica + cenários críticos obrigatórios |
| R1.10 | Distribuição? | A. APK release assinado gerado por tag, instalação manual; B. APK debug manual; C. Play Store | A — atualização reproduzível sem taxa de publicação; chave de assinatura mantida fora do Git | A — APK release assinado, gerado por tag na pipeline |

### Consequências da rodada 1
- Repositório público: somente dados sintéticos em testes e documentação; coordenadas pessoais, tokens e keystore fora do Git.
- PRs devem passar todos os gates; cobertura aplicada à lógica, com exclusões documentadas.
- APK assinado por tag: segredo de assinatura protegido e backup sob controle do proprietário; não publicar credenciais.
- A política de aprovação humana de PR e os critérios operacionais finais foram definidos em R3.08 e R3.09.

## 4. Rodada 2 — Regras de negócio e integrações
Rodada concluída: 10/10. Todas as alternativas A aprovadas, com alteração explícita de YouTube de 2h para 6h em R2.10. Respostas literais na seção 12.

| ID | Pergunta | Alternativas | Recomendação e motivo | Resposta literal / decisão |
|---|---|---|---|---|
| R2.01 | Localizações meteorológicas | A. Dois pontos fixos configuráveis, inicialmente Sorocaba e Santo Amaro, sem GPS; B. Sorocaba e São Paulo pelo centro municipal; C. GPS dinâmico mais Santo Amaro | A — Maior precisão regional sem permissões de localização; coordenadas escolhidas no app. | A — Dois pontos fixos configuráveis, inicialmente Sorocaba e Santo Amaro, sem GPS |
| R2.02 | Alertas meteorológicos | A. Ambos os locais, chuva ≥70% nas próximas 3h, tempestade prevista ou temperatura ≤10°C/≥35°C; horários e limites configuráveis, deduplicação; B. Somente chuva nas próximas 3h; C. Somente alertas oficiais de autoridades | A — Útil antes do deslocamento; alertas derivados do modelo, não oficiais; sem alertar com previsão expirada. | A — Ambos os locais, chuva ≥70% nas próximas 3h, tempestade prevista ou temperatura ≤10°C/≥35°C; horários e limites configuráveis, deduplicação |
| R2.03 | Fontes de notícias | A. RSS de tecnologia, economia, Brasil e mundo, fontes editáveis, 20 itens por categoria; B. RSS exclusivamente de tecnologia; C. Somente feeds adicionados manualmente | A — Sem API paga; fontes configuráveis e volume limitado; exibir título, resumo permitido, fonte e link. | A — RSS de tecnologia, economia, Brasil e mundo, fontes editáveis, 20 itens por categoria |
| R2.04 | Feed do YouTube | A. Vídeos recentes dos canais inscritos, ordem cronológica, até 30 itens e filtro por canal; B. Apenas canais escolhidos manualmente; C. Vídeos de playlists escolhidas pelo usuário | A — Personalização pela conta sem simular o algoritmo oficial nem depender de métricas derivadas; respeitar cotas e políticas. | A — Vídeos recentes dos canais inscritos, ordem cronológica, até 30 itens e filtro por canal |
| R2.05 | Escopo Google Tasks | A. Selecionar listas existentes e uma lista padrão para criação; título, notas, data e conclusão; B. Uma lista exclusiva do dashboard; C. Todas as listas editáveis automaticamente | A — Integra tarefas existentes sem ampliar desnecessariamente o escopo; data sem horário na API. | A — Selecionar listas existentes e uma lista padrão para criação; título, notas, data e conclusão |
| R2.06 | Escopo Google Calendar | A. Ler calendários selecionados; criar, editar e excluir somente eventos simples próprios em calendário escolhido, sem convidados ou recorrência; B. Apenas consulta de eventos; C. CRUD de eventos incluindo convidados e recorrências | A — Mantém agenda útil e reduz efeitos colaterais e complexidade offline; eventos recorrentes existentes somente leitura. | A — Ler calendários selecionados; criar, editar e excluir somente eventos simples próprios em calendário escolhido, sem convidados ou recorrência |
| R2.07 | Lembretes com horário | A. Tarefa com data no Tasks; lembrete com horário como evento independente no Calendar; notificação local opcional; B. Horário de lembrete apenas local, associado à tarefa; C. Criar evento vinculado automaticamente a cada tarefa com horário | A — Evita duplicar automaticamente tarefas e eventos; horário sincronizado pelo Calendar. | A — Tarefa com data no Tasks; lembrete com horário como evento independente no Calendar; notificação local opcional |
| R2.08 | Conflitos de sincronização | A. Merge de campos independentes; conflito no mesmo campo ou exclusão concorrente exige decisão manual, preservando ambas as versões; B. Última alteração vence; C. Servidor sempre vence | A — Evita perda silenciosa; comparar snapshot base, local e remoto, com validação de versão quando disponível. | A — Merge de campos independentes; conflito no mesmo campo ou exclusão concorrente exige decisão manual, preservando ambas as versões |
| R2.09 | Criação remota ambígua | A. ID estável para Calendar; Tasks: reconciliar candidatos e exigir confirmação se resultado incerto; sem retry cego de insert; B. Repetir automaticamente qualquer insert após timeout; C. Nunca repetir nem reconciliar criação ambígua | A — Reduz duplicidades sem prometer exactly-once no Tasks; operações ambíguas persistem até resolução. | A — ID estável para Calendar; Tasks: reconciliar candidatos e exigir confirmação se resultado incerto; sem retry cego de insert |
| R2.10 | Frequência e cache | A. Clima 30min, RSS 30min, YouTube 2h, Tasks/Calendar 15min; refresh manual, outbox ao reconectar; clima 7 dias de previsão, RSS 7 dias, YouTube até 7 dias e expiração obrigatória, agenda próximos 30 dias + 7 anteriores; tarefas pendentes nunca expiram; B. Todos os feeds a cada 60min, mantendo a mesma política de retenção; C. Atualização apenas ao abrir ou manual, exceto outbox; mesma retenção | A — Equilíbrio entre bateria, cotas e disponibilidade; intervalos são metas best-effort; cache inválido ou expirado claramente identificado; dados Google sujeitos a autorização e políticas. | A — Clima 30min, RSS 30min, YouTube 6h, Tasks/Calendar 15min; refresh manual, outbox ao reconectar; clima 7 dias de previsão, RSS 7 dias, YouTube até 7 dias e expiração obrigatória, agenda próximos 30 dias + 7 anteriores; tarefas pendentes nunca expiram (alteração expressa do usuário; proposta original preservada) |

## 5. Rodada 3 — Interface, segurança e aceite
Rodada concluída: 10/10. Alternativa B em R3.06; A nas demais. Nome definitivo PDash por observação explícita. Respostas literais na seção 14.

| ID | Pergunta | Alternativas | Recomendação e motivo | Resposta literal / decisão |
|---|---|---|---|---|
| R3.01 | Compatibilidade Android | A. Android 10 (API 29) ou superior; target/compile SDK estáveis compatíveis com a stack; B. Android 8 (API 26) ou superior; C. Android 13 (API 33) ou superior | A — API 29 equilibra compatibilidade e custo de testes; validar no aparelho real. | A — Android 10 (API 29) ou superior; target/compile SDK estáveis compatíveis com a stack |
| R3.02 | Abertura do widget | A. Widget 1×1 abre Activity com tema de diálogo, painel rolável, fecha por voltar ou toque externo; atalho normal como fallback; B. Activity em tela cheia; C. Overlay com permissão de sobreposição | A — Activity temática evita permissão invasiva; dimensões dependem do launcher e do sistema. | A — Widget 1×1 abre Activity com tema de diálogo, painel rolável, fecha por voltar ou toque externo; atalho normal como fallback. **Emenda aprovada pelo proprietário em 2026-12-03:** além do widget 1×1 já entregue, o PDash passa a oferecer um widget "Brief" de tela inicial com informações básicas, nos tamanhos 2×2 e 4×2, mostrando clima atual, próximo evento da agenda e contagem de tarefas pendentes; leitura somente de dados em cache do Room pelos repositórios existentes (sem chamada de rede originada no widget, com estados explícitos de vazio/offline/desatualizado), toque abre o dashboard e o widget 1×1 permanece inalterado |
| R3.03 | Interface e acessibilidade | A. Tema escuro padrão, claro/sistema opcionais, seções expansíveis e reordenáveis, estado persistido; português BR; B. Tema escuro fixo e ordem fixa; C. Interface por abas em tela cheia | A — Mantém o painel compacto e personalizável; Material 3, contraste, TalkBack e escala de fonte. | A — Tema escuro padrão, claro/sistema opcionais, seções expansíveis e reordenáveis, estado persistido; português BR |
| R3.04 | Autorização Google | A. Uma conta por vez, AuthorizationClient do Google Play services, escopos mínimos incrementais; renovar acesso silenciosamente quando permitido e solicitar interação quando necessário; B. Autorizar todos os escopos de uma vez com o mesmo cliente; C. Autorização com backend e refresh token no servidor | A — Evita backend e segredo no APK; não garante renovação silenciosa permanente; validar OAuth, cotas e consentimento em spike. | A — Uma conta por vez, AuthorizationClient do Google Play services, escopos mínimos incrementais; renovar acesso silenciosamente quando permitido e solicitar interação quando necessário |
| R3.05 | Dados locais e privacidade | A. Room em sandbox Android, sem backup de dados sensíveis, sem telemetria; tokens geridos pelo SDK; logout preserva outbox isolada e bloqueada até mesma conta ou descarte explícito, sujeito às políticas Google; B. Mesmo modelo com criptografia adicional do banco e chaves Android Keystore; C. Apagar todos os dados locais no logout após confirmação explícita | A — Evita vazamentos entre contas e perda silenciosa; revogação exige limpeza de dados Google conforme política, sem sincronizar em outra conta. | A — Room em sandbox Android, sem backup de dados sensíveis, sem telemetria; tokens geridos pelo SDK; logout preserva outbox isolada e bloqueada até mesma conta ou descarte explícito, sujeito às políticas Google |
| R3.06 | Notificações e precisão | A. Canais separados; lembretes locais com AlarmManager inexato, deduplicação com lembretes Google, solicitar permissão de notificações quando aplicável; alertas climáticos best-effort; B. Alarmes exatos opcionais para lembretes, com permissão especial e fallback inexato; C. Somente notificações meteorológicas e lembretes do Calendar | A — Evita permissão especial e consumo excessivo; horário exato não garantido. Alertas antigos não devem disparar. | B — Alarmes exatos opcionais para lembretes, com permissão especial e fallback inexato |
| R3.07 | Estado offline e recuperação | A. Timestamp por seção, estados vazio/desatualizado/erro, contador de pendências, ação de retry e resolução de conflito; primeiro acesso offline permite rascunho local de tarefa vinculado à conta/lista após escolha explícita; B. Somente badge global offline e refresh; C. Bloquear criação até primeiro login, mantendo demais estados da alternativa A | A — Transparência e recuperação sem esconder falhas ou perder tarefas; sem enviar rascunhos a conta não confirmada. | A — Timestamp por seção, estados vazio/desatualizado/erro, contador de pendências, ação de retry e resolução de conflito; primeiro acesso offline permite rascunho local de tarefa vinculado à conta/lista após escolha explícita |
| R3.08 | Governança de PR e release | A. PR obrigatório, checks obrigatórios, sem exigência de segundo revisor, merge manual pelo usuário, sem bypass habitual; release por tag manual do usuário e segredos apenas no workflow confiável; B. Exigir aprovação de outro colaborador além dos checks; C. Auto-merge após checks e release automática por tag | A — Projeto individual não deve depender de segundo colaborador; usuário mantém autoridade; CI de PR não recebe segredos. | A — PR obrigatório, checks obrigatórios, sem exigência de segundo revisor, merge manual pelo usuário, sem bypass habitual; release por tag manual do usuário e segredos apenas no workflow confiável |
| R3.09 | Critérios de aceite e testes | A. Todos os critérios da seção 8, cobertura e gates R1, testes de contrato com mocks, testes instrumentados e smoke test real com conta pessoal e APK assinado antes da primeira release; B. Somente CI automatizado com mocks e emulador; C. CI completo mais matriz extensa de aparelhos e versões | A — Valida offline, conflitos, autenticação, permissões e instalação real sem expor credenciais no CI. | A — Todos os critérios da seção 8, cobertura e gates R1, testes de contrato com mocks, testes instrumentados e smoke test real com conta pessoal e APK assinado antes da primeira release |
| R3.10 | Identidade e configuração do projeto | A. Nome provisório Personal Dashboard, namespace de exemplo dev.personaldashboard sujeito a validação de unicidade antes de registrar OAuth; código/comentários/commits em inglês, documentação de decisões em português, licença MIT; B. Mesmo padrão com licença Apache-2.0; C. Definir nome, namespace, idiomas e licença personalizados nas observações | A — Nome neutro e licença permissiva para repositório público; namespace e assinatura devem ser estabilizados antes do OAuth. | A — Nome provisório Personal Dashboard, namespace de exemplo dev.personaldashboard sujeito a validação de unicidade antes de registrar OAuth; código/comentários/commits em inglês, documentação de decisões em português, licença MIT; nome definitivo: PDash (observação do usuário prevalece sobre o nome provisório). |

## 6. Restrições técnicas verificadas
- Google Tasks registra data de vencimento, não horário via REST; horário pode ser representado por evento do Calendar ou lembrete local conforme R2.07 e R3.06.
- Google Tasks não deve ser tratado como API de criação exatamente uma vez: respostas perdidas exigem reconciliação e tratamento explícito de ambiguidade antes de repetir criação.
- WorkManager não garante horário exato; sincronização depende de conectividade e restrições do sistema. Cache frio sem conexão deve ter estado vazio explícito. Alertas derivados de previsão antiga precisam indicar desatualização; não são alertas oficiais da Defesa Civil.
- GitHub Free oferece proteção de branches em repositórios públicos; proteção de privados exige plano compatível. CI em privados tem cotas. Nunca armazenar tokens, keystore, dados pessoais ou localizações pessoais exatas no repositório.
- OAuth precisa de configuração pelo proprietário da conta/projeto Google; verificar consentimento, expiração de tokens e política de retenção de dados YouTube antes da implementação. Não prometer operação indefinida sem reautorização.

## 7. Plano de execução (sequência proposta; não constitui autorização para iniciar)
1. Consolidar decisões, critérios de aceite e matriz de rastreabilidade.
2. Bootstrap do repositório, Gradle wrapper, CI, lint, testes e política de branches.
3. Design system, dashboard, widget e navegação.
4. Room, repositories, outbox, sincronização e testes de falhas/reinício.
5. Clima e alertas; RSS; autenticação e integrações Google Tasks/Calendar/YouTube.
6. Testes integrados, revisão de segurança, validação em dispositivo e APK assinado.

## 8. Critérios mínimos de aceite (ratificados em R3.09)
- Após sincronização inicial, abrir em modo avião e ler dados em cache, com timestamp.
- Criar/editar/concluir tarefa offline; fechar/reiniciar o app; preservar alterações; recuperar rede; reconciliar sem perda silenciosa.
- Simular timeout após escrita remota, 401, 429, 5xx, conflito e falha parcial; operação pendente ou erro acionável, sem retry infinito de falhas permanentes.
- Não bloquear UI por rede; não apagar cache válido após erro; não vazar segredos nos logs.
- CI executa checks definidos; merge protegido no GitHub público conforme R3.08; APK release reproduzível quanto ao processo de build, não necessariamente byte a byte.

## 9. Histórico de revisão
| Versão | Alteração |
|---|---|
| 0.1.0 | Consolidação do escopo e primeira rodada; nenhuma resposta nova registrada |
| 0.2.0 | Registro das dez respostas da rodada 1; abertura da rodada 2; verificação das restrições das APIs |
| 0.3.0 | Registro das dez respostas da rodada 2; YouTube a cada 6h; abertura da rodada 3 |
| 1.0.0 | Registro das dez respostas da rodada 3; nome PDash; alarmes exatos opcionais com fallback; aceite ratificado; definição encerrada |
| 1.1.0 | Emenda de escopo aprovada pelo proprietário (2026-12-03): R3.02 ampliada com widget "Brief" (clima + próximo evento + pendências; 2×2 e 4×2; leitura somente de cache; toque abre o app), preservando o widget 1×1 e toda a baseline 1.0.0 |

## 10. Referências oficiais consultadas
- https://developer.android.com/topic/architecture/data-layer/offline-first
- https://developers.google.com/workspace/tasks/reference/rest/v1/tasks
- https://developers.google.com/workspace/calendar/api/v3/reference/events
- https://developers.google.com/youtube/data/determine_quota_cost
- https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches/managing-a-branch-protection-rule
- https://github.com/pricing
- https://open-meteo.com/en/docs
- https://developers.google.com/youtube/terms/developer-policies
- https://developers.google.com/workspace/calendar/api/v3/reference/events/insert

## 11. Registro literal das respostas — rodada 1

```text
Minhas decisões da rodada 1/3:
1. Stack tecnológica: A — Kotlin + Jetpack Compose + Glance
2. Modularização do projeto: B — Multi-module por feature e core
3. Arquitetura de aplicação: A — MVVM + Repository + Use Cases seletivos
4. Persistência e sincronização: A — Room + Transactional Outbox + WorkManager
5. Bibliotecas e gerenciamento de dependências: A — Hilt + Retrofit + OkHttp + Kotlin Serialization + Coroutines/Flow + Gradle Kotlin DSL + Version Catalog
6. Repositório: A — GitHub público gratuito
7. Estratégia de branches: A — Trunk-based: main + branches curtas + PR + squash merge
8. Quality gates da pipeline: A — Lint + Detekt + formatação + testes unitários + integração + testes instrumentados em emulador + build
9. Cobertura de testes: A — 80% de cobertura de linhas nos módulos de lógica + cenários críticos obrigatórios
10. Distribuição do aplicativo: A — APK release assinado, gerado por tag na pipeline
Observações: Nenhuma
Atualize o PROJECT_PLAN.md preservando todo o histórico e prossiga para a rodada 2.
```

## 12. Registro literal das respostas — rodada 2

```text
Minhas decisões da rodada 2/3:
1. Localizações meteorológicas: A — Dois pontos fixos configuráveis, inicialmente Sorocaba e Santo Amaro, sem GPS
2. Alertas meteorológicos: A — Ambos os locais: chuva ≥70% nas próximas 3h, tempestade prevista ou temperatura ≤10°C/≥35°C; horários e limites configuráveis, deduplicação
3. Fontes de notícias: A — RSS de tecnologia, economia, Brasil e mundo, fontes editáveis, 20 itens por categoria
4. Feed do YouTube: A — Vídeos recentes dos canais inscritos, ordem cronológica, até 30 itens e filtro por canal
5. Escopo Google Tasks: A — Selecionar listas existentes e uma lista padrão para criação; título, notas, data e conclusão
6. Escopo Google Calendar: A — Ler calendários selecionados; criar, editar e excluir eventos simples próprios em calendário escolhido, sem convidados ou recorrência
7. Lembretes com horário: A — Tarefa com data no Tasks; lembrete com horário como evento independente no Calendar; notificação local opcional
8. Conflitos de sincronização: A — Merge de campos independentes; conflito no mesmo campo ou exclusão concorrente exige decisão manual, preservando ambas as versões
9. Criação remota ambígua: A — ID estável para Calendar; Tasks: reconciliar candidatos e exigir confirmação se resultado incerto; sem retry cego de insert
10. Frequência e cache: A — Clima 30min, RSS 30min, YouTube 2h, Tasks/Calendar 15min; refresh manual e outbox ao reconectar; política de retenção descrita abaixo
Política de retenção: clima 7 dias de previsão, notícias 7 dias, YouTube até 7 dias respeitando expiração obrigatória, Calendar 30 dias futuros + 7 anteriores, tarefas pendentes sem expiração.
Observações: o youtube pode ser de 6 em horas o restante da frequencia parece bom
Atualize o PROJECT_PLAN.md preservando todo o histórico e prossiga para a rodada 3.
```

## 13. Validações e bloqueios antes da implementação
- AuthorizationClient permite obter access tokens no dispositivo; refresh token de longa duração via fluxo de servidor não faz parte da arquitetura aprovada. Testar renovação silenciosa, consentimento, conta selecionada, expiração e reautorização com APK assinado. Não prometer sincronização se autorização exigir interação.
- Alarmes exatos exigem tratamento de permissões em Android moderno.
- Repositório público: workflows de PR sem segredos; assinatura somente em release confiável.
- Configuração OAuth, assinatura, cotas e políticas de cache/retirada de consentimento precisam de validação antes da integração real; não inserir segredos ou dados pessoais no Git.
- Nenhum repositório criado ou código implementado. As três rodadas estão concluídas; as validações técnicas e configurações externas continuam pendentes.
- Referências: https://developer.android.com/identity/authorization ; https://developer.android.com/develop/background-work/services/alarms ; https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches/about-protected-branches ; https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/enabling-features-for-your-repository/managing-github-actions-settings-for-a-repository

## 14. Registro literal das respostas — rodada 3

```text
Minhas decisões da rodada 3/3:
1. Compatibilidade Android: A — Android 10 (API 29) ou superior; target/compile SDK estáveis compatíveis com a stack
2. Abertura do widget: A — Widget 1×1 abre Activity com tema de diálogo, painel rolável, fecha por voltar ou toque externo; atalho normal como fallback
3. Interface e acessibilidade: A — Tema escuro padrão, claro/sistema opcionais, seções expansíveis e reordenáveis, estado persistido; português BR
4. Autorização Google: A — Uma conta por vez, AuthorizationClient do Google Play services, escopos mínimos incrementais; renovar acesso silenciosamente quando permitido e solicitar interação quando necessário
5. Dados locais e privacidade: A — Room em sandbox Android, sem backup de dados sensíveis, sem telemetria; tokens geridos pelo SDK; logout preserva outbox isolada e bloqueada até mesma conta ou descarte explícito, sujeito às políticas Google
6. Notificações e precisão: B — Alarmes exatos opcionais para lembretes, com permissão especial e fallback inexato
7. Estado offline e recuperação: A — Timestamp por seção, estados vazio/desatualizado/erro, contador de pendências, ação de retry e resolução de conflito; primeiro acesso offline permite rascunho local de tarefa vinculado à conta/lista após escolha explícita
8. Governança de PR e release: A — PR obrigatório, checks obrigatórios, sem exigência de segundo revisor, merge manual pelo usuário, sem bypass habitual; release por tag manual do usuário e segredos apenas no workflow confiável
9. Critérios de aceite e testes: A — Todos os critérios da seção 8, cobertura e gates R1, testes de contrato com mocks, testes instrumentados e smoke test real com conta pessoal e APK assinado antes da primeira release
10. Identidade e configuração do projeto: A — Nome provisório Personal Dashboard, namespace de exemplo dev.personaldashboard sujeito a validação de unicidade antes de registrar OAuth; código/comentários/commits em inglês, documentação de decisões em português, licença MIT
Observações: O nome será PDash
Atualize o PROJECT_PLAN.md preservando todo o histórico, consolide a versão 1.0.0 e encerre a etapa de definição.
```

## 15. Baseline definitiva — PDash 1.0.0

Esta versão é do documento de planejamento, não uma release do aplicativo. As decisões R1.01–R3.10 e as observações explícitas do usuário constituem a baseline; alternativas não escolhidas permanecem somente como histórico. Nenhuma quarta rodada integra este processo.

| Área | Baseline | Rastreabilidade |
|---|---|---|
| Plataforma | Android 10+, Kotlin, Compose, Glance; widget 1×1 e Activity flutuante, fallback por atalho | R1.01, R3.01–03 |
| Arquitetura | Multi-module por feature/core; MVVM, Repository, Use Cases seletivos; Room como fonte da interface, outbox transacional, WorkManager | R1.02–05 |
| Clima | Open-Meteo, dois pontos configuráveis sem GPS; Sorocaba e Santo Amaro; previsão de 7 dias, atualização 30min | R2.01, R2.10 |
| Alertas | Ambos os locais; chuva ≥70% nas próximas 3h, tempestade prevista, ≤10°C ou ≥35°C; horários e limites configuráveis, deduplicação; previsão expirada não dispara alerta | R2.02 |
| Notícias | RSS, tecnologia/economia/Brasil/mundo, fontes editáveis, 20 itens por categoria; 30min; retenção 7 dias | R2.03, R2.10 |
| YouTube | Inscrições, vídeos recentes em ordem cronológica, até 30 itens e filtro por canal; 6h; cache até 7 dias sujeito às políticas | R2.04, R2.10 |
| Tarefas | Google Tasks, listas selecionáveis e lista padrão, título/notas/data/conclusão, CRUD offline; 15min; operações pendentes sem expiração, respeitadas políticas aplicáveis | R2.05, R2.08–10 |
| Agenda | Google Calendar, leitura de calendários selecionados, CRUD de eventos simples próprios sem convidados ou recorrência; 15min; janela de 30 dias futuros e 7 anteriores | R2.06–07, R2.10 |
| Lembretes | Eventos independentes no Calendar; notificações locais opcionais; alarmes exatos opcionais mediante permissão aplicável e fallback inexato | R2.07, R3.06 |
| Sincronização | Refresh manual, outbox ao reconectar, merge de campos independentes, resolução manual de conflito no mesmo campo ou exclusão concorrente; Calendar com ID estável; Tasks sem retry cego de insert | R1.04, R2.08–10 |
| Interface | PT-BR, tema escuro padrão e opções claro/sistema; seções expansíveis, reordenáveis e persistidas; timestamp e estados por seção, contador de pendências, retry e conflitos | R3.02–03, R3.07 |
| Segurança | Uma conta por vez, AuthorizationClient, escopos mínimos incrementais, sandbox, sem backup sensível ou telemetria; outbox isolada no logout conforme políticas Google | R3.04–05 |
| Engenharia | GitHub público gratuito, trunk-based, PR e checks obrigatórios, squash, merge manual pelo usuário, cobertura de linhas 80% nos módulos de lógica, cenários críticos obrigatórios | R1.06–09, R3.08–09 |
| Distribuição | APK release assinado por tag manual do usuário, segredos restritos a workflow confiável; instalação direta; smoke test real antes da primeira release | R1.10, R3.08–09 |
| Identidade | PDash; namespace de exemplo dev.personaldashboard ainda sujeito à validação; código/comentários/commits em inglês, documentação de decisões em português, MIT | R3.10 |
| Restrições | Uso pessoal, sem backend/hospedagem, custo recorrente zero dentro das cotas; nenhuma feature extra aprovada | D007–08 |

### Critérios de verificação derivados das decisões aprovadas

Estes cenários operacionalizam os requisitos existentes; não acrescentam funcionalidades nem substituem a seção 8.

| ID | Cenário de aceite | Origem |
|---|---|---|
| AC01 | Instalar APK em Android 10+; abrir pelo widget e pelo atalho; fechar painel por voltar/toque externo; restaurar tema e ordem das seções | R3.01–03 |
| AC02 | Exibir as duas localizações e atualizar cache sem GPS; detectar os limites meteorológicos aprovados sem duplicar alertas nem disparar com previsão expirada | R2.01–02 |
| AC03 | Ler notícias e metadados YouTube em cache; aplicar limites, filtros e retenção; não simular recomendações oficiais ou prometer reprodução offline | R2.03–04, R2.10 |
| AC04 | Criar/editar/excluir/concluir tarefa offline; persistir alteração e outbox atomicamente; sobreviver a reinício; reconciliar ao recuperar rede | R1.04, R2.05, R2.08–10 |
| AC05 | Ler agenda selecionada e sincronizar CRUD permitido; não modificar recorrências nem eventos com convidados; testar criação ambígua e ID estável | R2.06–09 |
| AC06 | Testar permissão de alarmes exatos concedida, negada e indisponível; fallback inexato e notificações locais opcionais; alertas climáticos continuam best-effort | R2.07, R3.06 |
| AC07 | Simular conflitos de campos e exclusão concorrente, timeout após commit remoto, 401, 429, 5xx e falha parcial; não perder dados nem repetir criação ambígua cegamente | R2.08–09, seção 8 |
| AC08 | Testar autorização incremental, expiração, reautorização, troca de conta, logout e isolamento da outbox; sem vazamento de dados entre contas ou logs | R3.04–05 |
| AC09 | Primeiro acesso offline permite rascunho sem conta; vinculação apenas após escolha explícita; timestamp, erro e pendências visíveis | R3.07 |
| AC10 | PR com todos os gates e cobertura aprovada; main protegida; merge e tag pelo usuário; smoke test de APK assinado com conta real sem credenciais no CI de PR | R1.06–10, R3.08–09 |

## 16. Encerramento e dependências de execução

- Rodadas realizadas: 3/3. Respostas registradas: 30/30. Não há perguntas de levantamento pendentes.
- A escolha B em R3.06 substitui a recomendação A quanto à precisão dos lembretes. Não autoriza alarmes exatos para sincronização ou clima; estes continuam sujeitos ao comportamento best-effort aprovado. A implementação deve validar a disponibilidade da permissão e o fallback. A configuração detalhada dos canais/deduplicação de lembretes locais permanece matéria de implementação, sem pressupor capacidade de inspecionar notificações de outros apps.
- O nome PDash substitui Personal Dashboard; não implica mudança automática do namespace de exemplo. Validar applicationId/namespace e SHA da assinatura antes do cadastro OAuth.
- A ordem de execução da seção 7 é uma proposta operacional anterior, não uma nova decisão de arquitetura aprovada. A implementação poderá começar pelo bootstrap quando autorizada pelo usuário.
- Dependências externas ainda não concluídas: criação/configuração do repositório e proteção da main, configuração do projeto Google e credenciais OAuth, validação das cotas e políticas de cache e logout, geração e guarda da chave de assinatura, acesso a dispositivo e conta para smoke test. Não são resultados já validados.
- Versões concretas de dependências, coordenadas iniciais não pessoais, URLs RSS iniciais e configuração específica do OAuth deverão ser verificadas durante o bootstrap/integrações e registradas; não assumir aprovações para escolhas materiais que alterem a baseline.
- Alterações futuras de escopo ou decisões arquiteturais materiais exigem registro explícito e aprovação do usuário, preservando a baseline e o histórico. Não constituem uma quarta rodada de levantamento.
- Status da implementação: não iniciada. Nenhum código, pipeline, repositório, teste ou APK foi criado por esta revisão.

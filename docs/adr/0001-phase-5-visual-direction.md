# ADR 0001 — Direção visual da Phase 5

- **Status:** aceito
- **Data:** 2026-12-03
- **Autoridade:** Diego (proprietário do projeto)
- **Fase:** 5 (UI refresh)

## Contexto

O dashboard é funcional, porém visualmente cru: cards simples, três controles de
ícone por seção (↑, ↓ e o chevron de expandir), um aviso genérico de "recolhida"
e uma tela de Settings plana. O proprietário quer uma interface mais moderna e
menos poluída **antes** de transformar o PDash em um app com widget (estilo
"Samsung Brief").

A baseline aprovada (`PROJECT_PLAN.md`, R3.03) já exige tema escuro padrão
(claro/sistema opcionais), seções expansíveis e reordenáveis, preferências
persistidas, Material 3 e PT-BR. Esta fase é **somente UI**: não adiciona fontes
de dado, nem altera sincronização ou regras de negócio. O widget com dados é da
Phase 6 e exigirá emenda explícita ao R3.02.

## Decisão

- **Paleta dark-first:** superfícies quase pretas, texto quase branco, acento teal
  (azul→verde). Gradientes sutis apenas no fundo do app e em um único destaque
  (título/primário). Tema claro mantido coerente.
- **Cards:** filled tonal, cantos de 16dp, sem sombra pesada.
- **Headers de seção:** apenas o chevron de expandir/recolher; a reordenação
  passa a viver somente em Settings.
- **Seções recolhidas:** mostram um resumo de uma linha derivado do estado
  existente (sem nova fonte de dado).
- **Primeira abertura:** conjunto curado (Clima + Agenda expandidos); escolhas já
  persistidas do usuário são preservadas.
- **Settings:** quatro grupos colapsáveis — Conta, Integrações, Aparência,
  Notificações.
- **Chip de sync/offline:** discreto, lendo apenas a contagem de pendências do
  outbox e a conectividade.

## Consequências

- Mudanças transversais em `core:designsystem`, `feature:dashboard` e na tela de
  cada feature (slot de resumo).
- `SectionHostActions` simplifica; os controles de ordem em Settings passam a ser
  a única superfície de reordenação.
- Sem mudanças de schema, rede ou sincronização.
- A Phase 6 (widget com dados) deve registrar a própria emenda ao R3.02 antes de
  qualquer código.

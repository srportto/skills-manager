---
name: "ADR"
description: Registra decisão arquitetural ou gera ADRs de padrão com arquiteto-sistemas
category: Workflow
tags: [exj, arquitetura, adr]
---

Acione o agent `arquiteto-sistemas` com o pedido abaixo, escolhendo a variante:

- **Padrões de engenharia** (regras que o code review vai cobrar, checklist de PR, padrões de um serviço):
  variante `padroes`, que aplica `adr-padroes-java`.
- **Decisão arquitetural** (tecnologia, topologia, consistência, proteção ou contrato): variante `design`, com o
  template `skills/design-system-architecture/assets/adr-template.md` (instalado:
  `.claude/skills/design-system-architecture/assets/adr-template.md`); o ADR traz alternativas, trade-offs e
  gatilhos de revisão.

Entrada: $ARGUMENTS

# ADR-NNNN: Padrão de engenharia — {assunto} ({PREFIXO})

- **Status:** Proposta | Aceita | Substituída por ADR-XXXX
- **Data:** AAAA-MM-DD
- **Responsáveis:** {time dono do serviço}
- **Assunto do catálogo:** {NN} {assunto} — prefixo `{PREFIXO}`

## Contexto

- Serviço e stack detectada: {dependências e arquivos que acionaram esta ADR}.
- Por que o padrão importa aqui: {fluxos afetados, risco de negócio}.
- Hipóteses não verificadas: {hipótese} — validar por {teste/medição}.

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-NNNN) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| {ID} | {resumo da regra do catálogo} | {DEVE...} | {Crítico...} | {sim/não} |

Definição completa (como detectar, o que não é violação, prova): {link da tabela "Regras verificáveis" no
catálogo}.

## Exemplos neste serviço

Para cada regra DEVE/NÃO DEVE, um par curto com classes **deste** projeto:

**❌ {ID}** — `{Classe.java}`
```java
// trecho real ou mínimo que viola
```

**✅ {ID}**
```java
// correção esperada
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| {ex.: aceitar ack antes do efeito para simplificar} | {ex.: perda silenciosa de mensagem} |

## Consequências

- **Ganhos:** {revisão citável, menos retrabalho}
- **Custos aceitos:** {ex.: DLQ por fila, testes de integração com Docker}

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| {ID} | {novo critério ou escopo excluído} | {justificativa e dono} |

## Conformidade atual

Indícios encontrados na geração (busca do sinal "Como detectar"), não veredicto:

| ID | Indício | Local |
|---|---|---|
| {ID} | {o que foi encontrado} | `{arquivo}:{linha}` |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` (regras DEVE/NÃO DEVE) e o relatório do `java-revisor`.
- Provas: {testes e comandos da coluna Prova aplicáveis a este serviço}.

## Gatilhos de revisão

{Indicador mensurável que reabre a ADR — ex.: "nova tecnologia de mensageria adotada", "3 ajustes pedidos para
a mesma regra em 1 trimestre", "regra nova no catálogo para o prefixo {PREFIXO}".}

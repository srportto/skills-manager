# Checklist 13 — Observabilidade (métricas, tracing, alertas)

Leia este arquivo ao revisar métricas Micrometer, propagação de trace entre serviços ou regras de alerta. Logs ficam em [checklist-logs-arquitetura](checklist-logs-arquitetura.md); o mecanismo está em [monitoramento-java](../../monitoramento-java/SKILL.md).

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md).

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `OBS-CRD-01` | `traceId`, id de negócio ou valor livre virar label de métrica (explosão de cardinalidade) | NÃO DEVERIA | Importante | não | `Tag.of("pedidoId", ...)`, `tag("traceId", ...)`, URI sem template como tag | Label de domínio fechado (status, operação, resultado) | Teste/inspeção do registry: conjunto de valores do label é finito |
| `OBS-MET-01` | Contagem cumulativa (eventos, erros, rejeições) é Counter, não Gauge | DEVERIA | Importante | não | `Gauge.builder`/`gauge(...)` sobre contador incrementado; `rate()` em PromQL sobre gauge | Gauge para valor instantâneo (tamanho de fila, conexões ativas) | `MetricasProtecaoTest` |
| `OBS-TRC-01` | `traceparent` (W3C Trace Context) é propagado em chamadas HTTP e mensagens entre serviços | DEVERIA | Importante | sim | cliente HTTP criado sem instrumentação (`new RestTemplate()` fora do builder do Spring); mensagem publicada sem headers de trace | Serviço sem chamada nem mensagem a outro serviço | Teste de integração que confere o mesmo `traceId` nos dois lados |
| `OBS-ALR-01` | Alerta por consumo do orçamento de erro do SLO (burn rate), com duração `for` e runbook | DEVERIA | Importante | sim | regra de alerta por erro único ou sem `for`; alerta sem link de runbook; alerta só por CPU/memória | Alerta de saturação com limiar e `for` documentados | Revisão das regras de alerta (`promtool check rules`) |

## Onde está o mecanismo

- Métricas e cardinalidade (`OBS-CRD-01`, `OBS-MET-01`): [metricas-micrometer](../../monitoramento-java/references/metricas-micrometer.md).
- Tracing (`OBS-TRC-01`): [tracing-opentelemetry](../../monitoramento-java/references/tracing-opentelemetry.md).
- Alertas e SLO (`OBS-ALR-01`): [alertas-dashboards-probes](../../monitoramento-java/references/alertas-dashboards-probes.md),
  [slo-saturacao-java](../../monitoramento-java/references/slo-saturacao-java.md).

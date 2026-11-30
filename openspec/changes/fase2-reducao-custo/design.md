## Context

Fase 2, change 3: lacuna `CUS`. `cloud-architect/references/cost.md` (605 linhas, multi-cloud) cobre FinOps
(princípios, savings plans, spot, right-sizing, tiering S3, gp2 → gp3, NAT × VPC endpoints, CDN, Lambda ARM64,
Fargate Spot, requests por p95 + 20%, tags). `cloud-architect/SKILL.md` exige "Cost allocation tags"
(`AWS-TAG-01`) e alerta: "Autoscaling sem teto coerente com o downstream derruba o banco". `devops-cicd` exige
`requests`/`limits` (`JVM-RES-01`). Nada disso tem ID de custo nem diz o que cobrar no repositório de um serviço.

## Goals / Non-Goals

**Goals:**
- Reference curta e acionável para o repositório de um serviço Java na AWS.
- 7 regras `CUS`; nenhuma ADR "pendente no catálogo".

**Non-Goals:**
- Compra de savings plans/reservas/spot de conta: decisão financeira, fora do diff.
- Azure e GCP: a reference é AWS (o catálogo é AWS-first); `cost.md` segue multi-cloud.
- Graviton como regra: vira recomendação na reference, sem ID (depende de dependências nativas e não é verificável
  só pelo diff).

## Decisions

### D1 — Reference nova `custo-por-servico.md` em `cloud-architect`
`cost.md` é ampla e longa; a pergunta do code review é "o que neste repositório gera custo sem teto?". A reference
nova responde a isso, com antes/depois em Terraform e YAML, e linka `cost.md` para o resto.
- *Alternativa:* acrescentar seção em `cost.md` — descartada: já passa de 600 linhas e mistura nuvens.
- *Alternativa:* skill nova de FinOps — descartada: `cloud-architect` já é a dona declarada de `CUS`.

| Seção | Conteúdo | Regra |
|---|---|---|
| Retenção de logs | `aws_cloudwatch_log_group` com `retention_in_days` por ambiente; log em DEBUG em produção aumenta ingestão | `CUS-RET-01` |
| Lifecycle | S3 (expiração de temporários/logs, transição para IA/Glacier) e ECR (manter as N últimas imagens, expirar sem tag) | `CUS-LIF-01` |
| Teto de escala | HPA `maxReplicas`, ASG/ECS `max_capacity`, coerente com o downstream (`RES-BLK-01`, `DAD-POL-01`) | `CUS-ESC-01` |
| NAT × endpoint | gateway endpoint gratuito para S3/DynamoDB; interface endpoint quando o volume compensa | `CUS-NAT-01` |
| Right-sizing | `requests` por p95 medido + margem; Container Insights/Prometheus; revisar após carga (`CRG-*`) | `CUS-RSZ-01` |
| Volumes | `gp3` no lugar de `gp2` | `CUS-EBS-01` |
| Não produtivo | desligar/escalar a zero fora do horário (schedule) ou ambiente efêmero | `CUS-NPR-01` |
| Graviton/ARM64 | recomendação sem ID: imagem multi-arch, dependências nativas | — |
| Medir | Cost Explorer por tag (`AWS-TAG-01`), budget com alerta, custo por requisição | — |

### D2 — Registro `CUS`

| ID | Regra | Sev. | Ajust. | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|
| `CUS-RET-01` | Log group sem retenção | Importante | não | `aws_cloudwatch_log_group` sem `retention_in_days`; log group criado implicitamente pela Lambda/ECS sem recurso no IaC | Retenção longa exigida por norma, declarada com valor | `terraform plan` mostra `retention_in_days` |
| `CUS-LIF-01` | S3 temporário/logs/artefatos ou ECR sem lifecycle | Importante | não | `aws_s3_bucket` sem `aws_s3_bucket_lifecycle_configuration`; `aws_ecr_repository` sem `aws_ecr_lifecycle_policy` | Bucket de dado de negócio com retenção legal e versão controlada | `terraform plan` com a policy |
| `CUS-ESC-01` | Autoscaling sem teto coerente | Importante | não | KEDA sem `maxReplicaCount` (default 100); `maxReplicas`/`max_capacity` sem conta contra o downstream | Serviço sem autoscaling (réplicas fixas) | Manifest/plano com o teto e a conta contra o downstream |
| `CUS-NAT-01` | S3/DynamoDB via NAT sem gateway endpoint | Importante | sim | subnet privada com rota para NAT e uso de S3/DynamoDB sem `aws_vpc_endpoint` tipo Gateway | VPC gerida por outra equipe com endpoint existente documentado | `terraform plan` com o endpoint; métrica de bytes no NAT |
| `CUS-RSZ-01` | `requests` sem base em medição | Menor | sim | `requests` muito acima do uso medido ou sem registro de medição | Serviço novo com valor inicial declarado e revisão marcada | Comparação p95 de uso × requests |
| `CUS-EBS-01` | `gp2` onde `gp3` atende | Menor | sim | `volume_type = "gp2"` | Volume legado com migração planejada | `terraform plan` com `gp3` |
| `CUS-NPR-01` | Não produtivo 24×7 | Menor | sim | ambiente `dev`/`hml` sem schedule de desligamento nem escala a zero | Ambiente compartilhado com uso fora do horário declarado | Agenda (EventBridge Scheduler, KEDA cron) no IaC |

Justificativas: `CUS-RET-01`, `CUS-LIF-01` e `CUS-ESC-01` são `não` porque o risco é custo sem teto (regra da
anatomia). As demais são otimizações e podem ser ajustadas pelo projeto.

### D3 — Filtro e roteamento
Filtro conforme a spec. `java-revisor` e `arquiteto-sistemas` apontam `checklist-custo.md`; `arquiteto-cloud` lista
a reference nova na tabela de assuntos. `cloud-architect/SKILL.md` ganha a linha no guia de references e cita
`CUS-ESC-01` no gotcha de autoscaling sem teto.

## Risks / Trade-offs

- [Regras de IaC em PR de código] → filtro: sem IaC AWS no repositório, `CUS` é "não aplicável".
- [Menor demais para cobrar] → `CUS-RSZ-01`, `CUS-EBS-01` e `CUS-NPR-01` são RECOMENDADO: não entram no checklist de PR.
- [Sobreposição com `AWS-TAG-01`, `JVM-RES-01`, `RES-BLK-01`] → a reference linka; nenhuma regra duplica.

## Migration Plan

1. `RegrasVerificaveisTest` com os 7 IDs — RED.
2. Reference e checklist — GREEN.
3. Filtro, roteamento, citações, evals, `verify`, commits, `/exj:av` em Sonnet 5.5 medium.
4. Rollback: reverter os commits.

## Open Questions

- Nenhuma.

# Checklist 17 — Redução de custo (retenção, lifecycle, teto de escala, endpoints, right-sizing)

Leia este arquivo ao revisar Terraform ou manifests AWS do repositório de um serviço: log group, bucket S3, repositório ECR, autoscaling, subnet privada e VPC, `requests` de CPU e memória, volumes EBS e ambientes não produtivos.

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md).

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `CUS-RET-01` | Log group sem retenção definida | NÃO DEVERIA | Importante | não | `aws_cloudwatch_log_group` sem `retention_in_days`; log group criado implicitamente pela Lambda/ECS sem recurso no IaC | Retenção longa exigida por norma, declarada com valor | `terraform plan` mostra `retention_in_days` |
| `CUS-LIF-01` | S3 de temporários, logs e artefatos ou ECR sem lifecycle | NÃO DEVERIA | Importante | não | `aws_s3_bucket` sem `aws_s3_bucket_lifecycle_configuration`; `aws_ecr_repository` sem `aws_ecr_lifecycle_policy` | Bucket de dado de negócio com retenção legal e versão controlada | `terraform plan` com a policy |
| `CUS-ESC-01` | Autoscaling sem teto coerente com o downstream | NÃO DEVERIA | Importante | não | KEDA `ScaledObject` sem `maxReplicaCount` (default 100); `maxReplicas`/`max_capacity` sem conta registrada contra conexões do banco ou quota (ex.: valor copiado de outro serviço) | Serviço sem autoscaling (réplicas fixas); teto com a conta registrada no manifest, no PR ou em ADR | Manifest ou plano com o teto e a conta contra o downstream |
| `CUS-NAT-01` | S3 e DynamoDB de subnet privada por gateway endpoint, não por NAT | DEVERIA | Importante | sim | Subnet privada com rota para NAT e uso de S3/DynamoDB sem `aws_vpc_endpoint` tipo Gateway | VPC gerida por outra equipe com endpoint existente documentado | `terraform plan` com o endpoint; métrica de bytes no NAT |
| `CUS-RSZ-01` | `requests` com base em medição (p95 e margem) | RECOMENDADO | Menor | sim | `requests` muito acima do uso medido ou sem registro de medição | Serviço novo com valor inicial declarado e revisão marcada | Comparação do p95 de uso com os `requests` |
| `CUS-EBS-01` | Volume `gp3` onde `gp3` atende | RECOMENDADO | Menor | sim | `volume_type = "gp2"` | Volume legado com migração planejada | `terraform plan` com `gp3` |
| `CUS-NPR-01` | Ambiente não produtivo com schedule de desligamento ou escala a zero | RECOMENDADO | Menor | sim | Ambiente `dev` ou `hml` sem schedule de desligamento nem escala a zero | Ambiente compartilhado com uso fora do horário declarado | Agenda (EventBridge Scheduler, KEDA cron) no IaC |

## Onde está o mecanismo

- Retenção, lifecycle, teto de escala, endpoints, right-sizing, gp3, ambientes não produtivos e como medir (todas as regras `CUS-*`): [custo-por-servico](../../cloud-architect/references/custo-por-servico.md).
- FinOps amplo (savings plans, spot, CDN, multi-cloud): [cost](../../cloud-architect/references/cost.md).
- Visão geral e teto de escala contra o downstream: [cloud-architect](../../cloud-architect/SKILL.md).

## Exemplos

- ❌ `resource "aws_cloudwatch_log_group" "app" { name = "/ecs/pedidos" }` (`CUS-RET-01`). ✅ O mesmo recurso com `retention_in_days = 90`.
- ❌ KEDA `ScaledObject` sem `maxReplicaCount` (default 100) ou HPA com `maxReplicas: 50` copiado de outro serviço (`CUS-ESC-01`). ✅ `maxReplicas: 8`, vindo da conta de conexões do banco.
- ✅ Bucket de notas fiscais com retenção legal de 5 anos declarada em ADR e versionamento: não é `CUS-LIF-01`.

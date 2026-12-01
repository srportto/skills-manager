## Context

Fase 2, change 6: AWS de rede. `cloud-architect/SKILL.md` tem a tabela "Tráfego, limites e capacidade downstream"
(decisão por salto) e `references/aws.md` cita API Gateway e ALB em nível de catálogo de serviços, sem Terraform nem
regra. O `checklist-runtime-cloud.md` já tem `AWS-IAM-01`, `AWS-ENC-01` (inclui TLS em trânsito), `AWS-S3-01` e
`AWS-TAG-01`. `JVM-SHD-01` e `JVM-PRB-*` cobrem shutdown e probes no Kubernetes; `RES-*` cobre deadline e retry na
aplicação; `MSG-SNS-06` cobre o dono da infraestrutura no fan-out SNS. As regras novas cobrem só o que é próprio do
caminho de rede AWS e do dono da fila ponto a ponto.

## Goals / Non-Goals

**Goals:**
- Reference acionável do caminho API Gateway → VPC link → NLB interno → serviço, com Terraform antes/depois.
- 7 regras sem repetir `AWS-ENC-01`, `AWS-TAG-01`, `JVM-SHD-01`, `JVM-PRB-*`, `RES-*` nem `MSG-SNS-06`.

**Non-Goals:**
- CloudFront, WAF detalhado, service mesh, PrivateLink entre contas, ALB público de site.
- Runtime JVM em container (próxima change).
- Regra nova de tags: `AWS-TAG-01` já existe; a reference só mostra `default_tags` como mecanismo.

## Decisions

### D1 — Reference nova `rede-entrada-aws.md` em `cloud-architect`
`cloud-architect` é a skill dona de topologia AWS e já tem a tabela por salto; uma skill nova duplicaria. O
`SKILL.md` ganha a linha no guia de references e a tabela de saltos linka a reference.

| Seção | Conteúdo | Regra |
|---|---|---|
| Caminho | diagrama Mermaid cliente → API Gateway → VPC link → NLB interno → target group → serviço; REST API (VPC link para NLB) × HTTP API (VPC link para ALB, NLB ou Cloud Map) | — |
| LB interno | `aws_lb` com `internal = true` e `load_balancer_type = "network"` em subnets privadas; nenhum caminho público ao serviço que contorne o gateway | `AWS-NET-01` |
| Security groups | SG do serviço aceita só do SG do NLB (ou CIDR das subnets do NLB), na porta da aplicação | `AWS-NET-02` |
| Timeouts | timeout de integração do gateway (REST API: teto padrão de 29 s, conferir quota da conta) maior que o deadline do serviço e menor que o timeout do cliente; um único dono do retry | `AWS-NET-03` |
| Health check | target group com health check HTTP em `/actuator/health/readiness`, thresholds e intervalo explícitos | `AWS-NET-04` |
| Drenagem | `deregistration_delay` ≥ tempo de encerramento da aplicação (`timeout-per-shutdown-phase` + margem) e coerente com `terminationGracePeriodSeconds` | `AWS-NET-05` |
| Stage | throttling (`throttling_burst_limit`/`throttling_rate_limit`) e access log em JSON no stage | `AWS-NET-06` |
| Tags | `default_tags` no provider (mecanismo de `AWS-TAG-01`, sem regra nova) | — |
| Dono da fila | fila SQS ponto a ponto e sua DLQ no repositório do consumidor; o produtor recebe o ARN/URL por configuração e tem só `sqs:SendMessage` | `AWS-OWN-01` |

### D2 — Registro `AWS-NET` e `AWS-OWN`

| ID | Regra | Nível | Sev. | Ajust. | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `AWS-NET-01` | Serviço atrás de API Gateway exposto por LB ou IP público que contorne o gateway | NÃO DEVE | Crítico | não | `aws_lb` alvo do VPC link com `internal = false`; listener público encaminhando ao serviço; task/pod com `assign_public_ip = true` em subnet pública | LB público de outro produto (site estático), sem rota ao serviço | `terraform plan` com `internal = true`; `curl` de fora da VPC falha |
| `AWS-NET-02` | Security group do serviço aceitando entrada de `0.0.0.0/0` (ou `::/0`) | NÃO DEVE | Crítico | não | `ingress` com `cidr_blocks = ["0.0.0.0/0"]` no SG do serviço | SG do próprio LB público de internet (não do serviço) | `terraform plan`; AWS Config sem SG aberto |
| `AWS-NET-03` | Timeout de integração do gateway maior que o deadline do serviço e menor que o timeout do cliente | DEVERIA | Importante | não | `timeout_milliseconds` menor que o deadline configurado na aplicação; deadline do serviço acima do teto do gateway sem ajuste | Integração assíncrona (202 + consulta de status) documentada | Teste com dependência lenta: o serviço responde pelo próprio deadline antes do 504 do gateway |
| `AWS-NET-04` | Health check do target group em HTTP na readiness da aplicação | DEVERIA | Importante | não | `health_check` com `protocol = "TCP"` ou ausente; `path = "/"` ou liveness | Serviço sem HTTP (porta TCP pura) com prontidão equivalente documentada | `terraform plan`; deploy com alvo em aquecimento fora do pool |
| `AWS-NET-05` | `deregistration_delay` do target group maior ou igual ao tempo de encerramento da aplicação | DEVERIA | Importante | não | `deregistration_delay` menor que `timeout-per-shutdown-phase`; default de 300 s acima do `terminationGracePeriodSeconds` | Valor justificado para serviço sem requisição longa | Deploy com tráfego sem 5xx na troca de alvos |
| `AWS-NET-06` | Stage do API Gateway com throttling e access log | DEVERIA | Importante | sim | `aws_api_gateway_stage`/`aws_apigatewayv2_stage` sem `access_log_settings`; stage/método sem `throttling_*` | Throttling por usage plan/chave de API declarado | `terraform plan`; teste de carga recebendo 429 acima do limite |
| `AWS-OWN-01` | Fila SQS ponto a ponto e sua DLQ declaradas no repositório do consumidor; produtor só com `sqs:SendMessage` no ARN recebido | DEVERIA | Importante | sim | IaC do produtor criando `aws_sqs_queue` consumida por outro serviço; consumidor lendo fila ausente do próprio IaC | Plataforma central de mensageria com dono e processo documentados | Revisão do IaC de cada repositório |

Justificativas: `AWS-NET-01` e `AWS-NET-02` são Críticos porque abrem o serviço sem a autenticação, o throttling e o
log do gateway — exposição direta. As Importantes usam DEVERIA/NÃO DEVERIA (exigência do `RegrasVerificaveisTest`).

### D3 — Filtro e roteamento
`deteccao-stack.md`: `AWS-NET-*` exige API Gateway (`aws_api_gateway_*`, `aws_apigatewayv2_*`) ou load balancer
(`aws_lb`, `aws_lb_target_group`) no IaC; `AWS-NET-03` e `AWS-NET-06` exigem API Gateway; `AWS-OWN-*` exige
`aws_sqs_queue` no IaC ou consumo de SQS. `checklist-runtime-cloud.md` ganha as linhas e o item em "Onde está o
mecanismo". `arquiteto-cloud`, `java-revisor` e `engenheiro-devops` apontam a reference onde rede AWS é tratada.

## Risks / Trade-offs

- [Sobreposição com `JVM-SHD-01`] → `JVM-SHD-01` é o lado Kubernetes/aplicação; `AWS-NET-05` é o target group.
- [Sobreposição com `MSG-SNS-06`] → `AWS-OWN-01` cobre fila ponto a ponto; fan-out continua `MSG-SNS-06`.
- [Teto de 29 s ajustável por quota] → a reference diz "teto padrão" e manda conferir a quota da conta; a regra
  compara com o deadline, não com número fixo.
- [Sem emulador para API Gateway + NLB] → prova por `terraform plan` e teste em conta de homologação.

## Migration Plan

1. `RegrasVerificaveisTest` com os 7 IDs — RED.
2. Reference e checklist — GREEN.
3. Filtro, roteamento, evals, `verify`, commits, `/exj:av` em Sonnet 5.5 medium.
4. Rollback: reverter os commits.

## Open Questions

- Nenhuma.

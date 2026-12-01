## Why

A ADR 11 (AWS) só tem quatro regras (`AWS-IAM-01`, `AWS-ENC-01`, `AWS-S3-01`, `AWS-TAG-01`), e o catálogo não tem
mecanismo para o caminho de entrada mais comum de um serviço Java na AWS: API Gateway → VPC link → NLB interno →
serviço (ECS/EKS). `cloud-architect` lista os saltos (DNS → LB → gateway → serviço) só em nível conceitual. Um
Terraform que expõe o NLB publicamente ao lado do gateway, abre o security group do serviço para `0.0.0.0/0`, deixa o
timeout de integração abaixo do deadline do serviço, checa saúde só por TCP ou drena alvos em menos tempo que o
graceful shutdown passa no code review sem cobrança. O dono da infraestrutura da fila SQS ponto a ponto também não
tem regra (o SNS já tem `MSG-SNS-06`). Sexta change da fase 2.

## What Changes

- **Reference nova `cloud-architect/references/rede-entrada-aws.md`**: API Gateway (REST e HTTP API) com integração
  privada por VPC link, NLB interno, target group com health check na readiness, `deregistration_delay` coerente com o
  graceful shutdown, security groups encadeados, timeouts por salto, throttling e access log no stage, tags por
  `default_tags` e dono da infraestrutura da fila. Antes/depois em Terraform. Linkada no `SKILL.md` com "quando ler".
- **7 regras verificáveis**: `AWS-NET-01..06` e `AWS-OWN-01` no `checklist-runtime-cloud.md` de
  `revisao-de-codigo-java`.
- **`adr-padroes-java`**: filtro de `AWS-NET-*` (API Gateway ou load balancer no IaC) e `AWS-OWN-*` (fila SQS no IaC).
- **Agents**: `arquiteto-cloud`, `java-revisor` e `engenheiro-devops` apontam a reference onde o assunto é tratado.
- **Validação**: `RegrasVerificaveisTest` exige os 7 IDs.

## Capabilities

### New Capabilities
- `aws-rede`: mecanismo de entrada de tráfego AWS (gateway → VPC link → NLB) e regras `AWS-NET`/`AWS-OWN`.

### Modified Capabilities
<!-- Nenhuma. -->

## Impact

- **Skills**: `cloud-architect` (reference nova, `SKILL.md`), `revisao-de-codigo-java` (`checklist-runtime-cloud.md`),
  `adr-padroes-java` (`deteccao-stack.md`).
- **Agents**: `arquiteto-cloud`, `java-revisor`, `engenheiro-devops`.
- **Comandos**: nenhum.
- **Validação**: `RegrasVerificaveisTest`.
- **Evals**: `cloud-architect`, `revisao-de-codigo-java`, `adr-padroes-java`; `/exj:av` em Sonnet 5.5 medium.
- **Fora do escopo**: CloudFront/WAF em detalhe, ALB público para tráfego web direto, service mesh, PrivateLink entre
  contas, runtime JVM em container (próxima change); `terraform-engineer` (auxiliar, sem mudança).

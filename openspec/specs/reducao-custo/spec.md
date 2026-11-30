# reducao-custo Specification

## Purpose
Redução de custo (`CUS`): controles de custo do repositório do serviço em `cloud-architect/references/custo-por-servico.md` (retenção, lifecycle, endpoints, teto de escala, requests, gp3, Graviton, desligamento de não produtivo) e as regras `CUS` em `checklist-custo.md`.

## Requirements
### Requirement: Controles de custo no repositório do serviço
A skill `cloud-architect` SHALL ter a reference `custo-por-servico.md` com os controles de custo que vivem no
repositório de um serviço (IaC e manifests): retenção de log group, lifecycle de S3 e ECR, gateway endpoint para S3 e
DynamoDB em vez de NAT, teto de autoscaling, `requests` dimensionados por medição, gp3, Graviton/ARM64 e
desligamento de ambiente não produtivo, cada um com antes/depois e forma de medir. A reference MUST NOT repetir o
conteúdo amplo de `cost.md`: linka.

#### Scenario: Pedido de redução de custo de um serviço
- **WHEN** alguém pede "reduza o custo AWS deste serviço" com o Terraform do serviço anexado
- **THEN** a resposta prioriza o que está no repositório (retenção, lifecycle, endpoints, teto de escala, requests) com
  forma de medir por tag, sem recomendar compra de savings plan como mudança de código

### Requirement: Regras de redução de custo (CUS)
O registro SHALL definir em `revisao-de-codigo-java/references/checklist-custo.md` as regras abaixo, com skill dona
`cloud-architect`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `CUS-RET-01` | Log group sem retenção definida (`retention_in_days`) | Importante | não |
| `CUS-LIF-01` | Bucket S3 de dados temporários, logs ou artefatos, ou repositório ECR, sem lifecycle | Importante | não |
| `CUS-ESC-01` | Autoscaling sem teto coerente com o downstream (KEDA sem `maxReplicaCount`; teto sem conta) | Importante | não |
| `CUS-NAT-01` | Tráfego de subnet privada para S3/DynamoDB via NAT, sem gateway endpoint | Importante | sim |
| `CUS-RSZ-01` | `requests` de CPU/memória sem base em medição (p95 + margem) | Menor | sim |
| `CUS-EBS-01` | Volume EBS `gp2` onde `gp3` atende | Menor | sim |
| `CUS-NPR-01` | Ambiente não produtivo ligado 24×7 sem justificativa | Menor | sim |

#### Scenario: Log group sem retenção
- **WHEN** o Terraform cria `aws_cloudwatch_log_group` sem `retention_in_days`
- **THEN** o `java-revisor` reporta Importante citando `CUS-RET-01`

#### Scenario: KEDA sem máximo
- **WHEN** o diff adiciona um `ScaledObject` sem `maxReplicaCount` (default 100)
- **THEN** o achado cita `CUS-ESC-01`

### Requirement: ADR 16 deixa de ser pendente
`adr-padroes-java/references/deteccao-stack.md` SHALL declarar o filtro: `CUS-*` exige IaC AWS no repositório;
`CUS-RET-*` exige log group; `CUS-LIF-*` exige S3 ou ECR; `CUS-NAT-*` exige VPC/NAT no IaC; `CUS-ESC-*` e
`CUS-RSZ-*` exigem autoscaling ou manifests; `CUS-EBS-*` exige EBS; `CUS-NPR-*` exige mais de um ambiente no IaC.
Com as regras, nenhuma ADR sai "pendente no catálogo".

#### Scenario: Serviço com SQS e log group, sem VPC no repositório
- **WHEN** o `arquiteto-sistemas` (variante `padroes`) gera ADRs para um serviço com Terraform de SQS e log group,
  sem VPC nem EBS no repositório
- **THEN** a ADR de custo inclui `CUS-RET-01` e não cita `CUS-NAT-01` nem `CUS-EBS-01` pelo ID exato

### Requirement: Registro CUS garantido pela validação
`RegrasVerificaveisTest` SHALL exigir a definição dos 7 IDs `CUS`.

#### Scenario: ID removido
- **WHEN** a linha de `CUS-RET-01` é apagada
- **THEN** `mvn -f validation/java/pom.xml verify` falha apontando o ID ausente

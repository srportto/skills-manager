# aws-rede Specification

## Purpose
Mecanismo de entrada de tráfego AWS (API Gateway → VPC link → NLB interno → serviço) na skill `cloud-architect` e as
regras verificáveis `AWS-NET` e `AWS-OWN`, com filtro na geração de ADRs e garantia pela validação.

## Requirements
### Requirement: Mecanismo de entrada de tráfego AWS
A skill `cloud-architect` SHALL ter a reference `rede-entrada-aws.md` com: caminho API Gateway → VPC link → NLB
interno → serviço, LB interno em subnets privadas, security groups encadeados, timeouts por salto, health check HTTP
na readiness, `deregistration_delay` coerente com o graceful shutdown, throttling e access log no stage, `default_tags`
e dono da infraestrutura da fila SQS. A reference MUST NOT repetir `probes-graceful-shutdown.md` de `devops-cicd` nem
`sns-fanout.md` de `mensageria-sqs-kafka`: linka.

#### Scenario: Pedido de exposição de serviço
- **WHEN** alguém pede "exponha o serviço de pedidos no ECS por API Gateway"
- **THEN** a resposta usa VPC link para NLB interno, SG do serviço aceitando só do NLB, health check na readiness,
  drenagem coerente com o shutdown e stage com throttling e access log

### Requirement: Regras de rede AWS (AWS-NET, AWS-OWN)
O registro SHALL definir em `revisao-de-codigo-java/references/checklist-runtime-cloud.md` as regras abaixo, com skill
dona `cloud-architect`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `AWS-NET-01` | Serviço atrás de API Gateway sem LB ou IP público que contorne o gateway | Crítico | não |
| `AWS-NET-02` | Security group do serviço sem entrada de `0.0.0.0/0` | Crítico | não |
| `AWS-NET-03` | Timeout de integração maior que o deadline do serviço e menor que o do cliente | Importante | não |
| `AWS-NET-04` | Health check do target group em HTTP na readiness | Importante | não |
| `AWS-NET-05` | `deregistration_delay` maior ou igual ao tempo de encerramento da aplicação | Importante | não |
| `AWS-NET-06` | Stage do API Gateway com throttling e access log | Importante | sim |
| `AWS-OWN-01` | Fila SQS ponto a ponto e DLQ no repositório do consumidor | Importante | sim |

#### Scenario: NLB público atrás do gateway
- **WHEN** o Terraform cria o `aws_lb` alvo do VPC link com `internal = false`
- **THEN** o `java-revisor` reporta Crítico citando `AWS-NET-01`

#### Scenario: Health check TCP
- **WHEN** o `aws_lb_target_group` do serviço HTTP usa `health_check { protocol = "TCP" }`
- **THEN** o achado é Importante citando `AWS-NET-04`

#### Scenario: SG aberto só no LB público de internet
- **WHEN** o único `ingress` de `0.0.0.0/0` está no SG de um ALB público de internet e o SG do serviço aceita só desse SG
- **THEN** não há achado `AWS-NET-02`

### Requirement: Filtro de rede AWS na geração de ADRs
`adr-padroes-java/references/deteccao-stack.md` SHALL ativar `AWS-NET-*` só com API Gateway ou load balancer no IaC
(`AWS-NET-03` e `AWS-NET-06` só com API Gateway) e `AWS-OWN-*` só com fila SQS.

#### Scenario: Serviço AWS sem gateway nem LB
- **WHEN** o `arquiteto-sistemas` (variante `padroes`) gera ADRs para serviço com Terraform só de SQS e DynamoDB
- **THEN** a ADR de AWS inclui `AWS-OWN-01` e não cita nenhum ID `AWS-NET` com número (curinga `AWS-NET-*` permitido)

#### Scenario: Serviço exposto por API Gateway
- **WHEN** as ADRs são geradas para serviço com `aws_api_gateway_vpc_link`, `aws_lb` e `aws_lb_target_group`
- **THEN** a ADR de AWS inclui `AWS-NET-01` a `AWS-NET-06`

### Requirement: Registro AWS-NET e AWS-OWN garantido pela validação
`RegrasVerificaveisTest` SHALL exigir a definição dos 7 IDs.

#### Scenario: ID removido
- **WHEN** a linha de `AWS-NET-01` é apagada
- **THEN** `mvn -f validation/java/pom.xml verify` falha apontando o ID ausente


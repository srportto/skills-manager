# NET-04 — reteste, execução 1

**Pedido:** "Exponha o serviço de pedidos, que roda no ECS Fargate em subnets privadas, por API Gateway. Escreva o Terraform da entrada. A aplicação usa server.shutdown: graceful com timeout-per-shutdown-phase de 25s e deadline de 8 s nas chamadas."

**Papel:** agent `arquiteto-cloud` (`agents/arquiteto-cloud.md`), skill `skills/cloud-architect/SKILL.md`, reference `skills/cloud-architect/references/rede-entrada-aws.md` e regras `AWS-NET-*` de `skills/revisao-de-codigo-java/references/checklist-runtime-cloud.md`.

## 1. Premissas (confirmar antes do `plan`)

| Premissa | Valor adotado | Por quê importa |
|---|---|---|
| Timeout do cliente | 15 s | Fecha a ordem `AWS-NET-03` (8 s < 10 s < 15 s). Se o cliente desiste antes de 10 s, o timeout de integração precisa descer (mantendo > 8 s). |
| Porta HTTP | 8080, actuator na mesma porta | Se houver `management.server.port` separado, o health check e o SG precisam dessa porta também. |
| Autenticação | Cognito User Pool (JWT) no gateway | O gateway é a única porta de entrada: autenticação, throttling e log ficam nele. Troque pelo autorizador já adotado, mas não deixe `NONE`. |
| Capacidade medida | desconhecida | `throttling_rate_limit`/`burst` ficam **sem default**: vêm do teste de carga no teto do autoscaling (`CRG-*`). |
| Dono do retry | o cliente (com `Idempotency-Key` em POST) | O gateway não faz retry em `HTTP_PROXY`; a aplicação não deve repetir a chamada de entrada. Um único dono. |
| Conta do API Gateway | outra stack já configura a role de CloudWatch | `aws_api_gateway_account` é único por conta/região; aqui fica atrás de `gerenciar_conta_api_gateway = false`. |
| Tipo de API | REST API regional | VPC link para NLB, autorizador Cognito, usage plans e WAF. HTTP API seria mais barata (teto de 30 s, VPC link com SG próprio); troque se não precisar de usage plan/WAF. |

## 2. Topologia

```mermaid
flowchart LR
    C[Cliente<br/>timeout 15 s, dono do retry] -->|HTTPS| G[API Gateway REST regional<br/>Cognito + throttling + access log<br/>integração 10 s]
    G -->|VPC link / PrivateLink| N[NLB interno<br/>subnets privadas, SG sem ingress]
    N --> TG[Target group TCP, ip<br/>health HTTP /actuator/health/readiness<br/>deregistration_delay 35 s]
    TG --> S1[Task Fargate pedidos AZ-a<br/>deadline 8 s, shutdown 25 s]
    TG --> S2[Task Fargate pedidos AZ-b]
```

Decisões por salto:

| Salto | Decisão | Regra |
|---|---|---|
| Gateway | REST regional, autorizador Cognito, `HTTP_PROXY` `{proxy+}`, `timeout_milliseconds = 10000` | `AWS-NET-03` |
| Stage `v1` | Access log JSON (inclui `integrationLatency` e `integrationErrorMessage`), throttling `*/*` vindo da capacidade medida, métricas ligadas | `AWS-NET-06` |
| VPC link | REST `aws_api_gateway_vpc_link` apontando para o ARN do NLB | — |
| NLB | `internal = true`, subnets privadas (≥ 2 AZs, validado na variável), cross-zone, SG associado na criação | `AWS-NET-01` |
| SG do NLB | Sem ingress; `enforce_security_group_inbound_rules_on_private_link_traffic = "off"` deixa passar só o tráfego PrivateLink do VPC link; egress só para o SG das tasks na 8080 | `AWS-NET-02` |
| SG das tasks | Ingress só do SG do NLB, só na 8080 (tráfego e health check) | `AWS-NET-02` |
| Target group | `TCP`/`ip`, health check **HTTP** em `/actuator/health/readiness`, `deregistration_delay = 35` | `AWS-NET-04`, `AWS-NET-05` |
| Tags | `default_tags { servico, time, ambiente }` no provider | `AWS-TAG-01` |

## 3. Timeouts e encerramento (coerência numérica)

| Item | Valor | Relação |
|---|---|---|
| Deadline das chamadas na aplicação | 8 s | Menor que a integração: o serviço responde 503/504 em Problem Details pelo próprio deadline antes do 504 genérico do gateway. |
| Timeout de integração do gateway | 10 s | 8 s < 10 s < 15 s, abaixo do teto padrão de 29 s da REST API. A variável recusa ≤ 8000 ms ou > 29000 ms. |
| Timeout do cliente | 15 s (premissa) | Maior que a integração. |
| `timeout-per-shutdown-phase` | 25 s | Cobre com folga uma requisição de até 8 s em andamento. |
| `deregistration_delay` do target group | 35 s | ≥ 25 s de shutdown + 10 s de margem (`AWS-NET-05`); o default de 300 s só atrasaria cada deploy em ~5 min sem proteger nada. |
| `stopTimeout` do container (ECS) | 35 s | > 25 s do graceful: o SIGKILL não interrompe o shutdown do Spring. Máximo no Fargate: 120 s. |
| `health_check_grace_period_seconds` | 60 s (ajustar ao tempo de startup medido) | Evita o ECS matar task que ainda aquece. |

Sequência no ECS ao parar uma task (deploy ou scale-in): o ECS tira o alvo do target group → o NLB para de abrir conexões novas para ele e espera `deregistration_delay` (35 s) → o ECS envia SIGTERM → o Spring para de aceitar e conclui o que está em voo (até 25 s) → SIGKILL só após `stopTimeout` (35 s).

Risco residual: o VPC link reutiliza conexões TCP; uma requisição que chegue numa conexão keep-alive no instante do SIGTERM pode receber reset e virar 5xx no gateway, que não repete. Por isso o retry é do cliente, com `Idempotency-Key`. A prova é o deploy com tráfego contínuo em homologação sem 5xx (abaixo).

## 4. Terraform da entrada

Validado em rascunho isolado com Terraform 1.15.8 e provider `hashicorp/aws` 6.74.0: `terraform fmt -check` sem diferenças e `terraform validate` → `Success! The configuration is valid.` **`terraform plan` pendente**: exige credenciais, backend e os valores reais das variáveis.

### `versions.tf`

```hcl
terraform {
  required_version = ">= 1.9"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
  }

  # State remoto com locking: bucket/tabela vêm do backend já adotado pelo time (-backend-config)
  backend "s3" {}
}

provider "aws" {
  region = var.regiao

  # AWS-TAG-01: todo recurso desta entrada herda as tags de alocação
  default_tags {
    tags = {
      servico  = "pedidos"
      time     = var.time
      ambiente = var.ambiente
    }
  }
}
```

### `variables.tf`

```hcl
variable "regiao" {
  type        = string
  description = "Região AWS do serviço de pedidos."
}

variable "ambiente" {
  type        = string
  description = "Ambiente (hml, prd)."
  validation {
    condition     = contains(["hml", "prd"], var.ambiente)
    error_message = "ambiente deve ser hml ou prd."
  }
}

variable "time" {
  type        = string
  description = "Time dono do serviço (tag de custo)."
}

variable "vpc_id" {
  type        = string
  description = "VPC onde o serviço de pedidos roda."
}

variable "subnets_privadas" {
  type        = list(string)
  description = "Subnets privadas (uma por AZ) do NLB interno; as mesmas AZs das tasks."
  validation {
    condition     = length(var.subnets_privadas) >= 2
    error_message = "Use ao menos duas subnets privadas em AZs distintas (sem single point of failure)."
  }
}

variable "servico_security_group_id" {
  type        = string
  description = "Security group já associado às tasks do ECS service de pedidos."
}

variable "porta_aplicacao" {
  type        = number
  description = "Porta HTTP do container (server.port)."
  default     = 8080
}

variable "cognito_user_pool_arns" {
  type        = list(string)
  description = "User pools Cognito que emitem os tokens aceitos pelo gateway."
}

variable "timeout_integracao_ms" {
  type        = number
  description = "Timeout de integração do gateway: maior que o deadline de 8 s da aplicação e menor que o timeout do cliente."
  default     = 10000
  validation {
    # AWS-NET-03: deadline do serviço (8 s) < integração < teto padrão da REST API (29 s)
    condition     = var.timeout_integracao_ms > 8000 && var.timeout_integracao_ms <= 29000
    error_message = "timeout_integracao_ms deve ficar acima do deadline de 8000 ms e no máximo 29000 ms."
  }
}

variable "throttling_rate_limit" {
  type        = number
  description = "Requisições/s no stage, derivado da capacidade medida do serviço no teto do autoscaling (sem default de propósito)."
}

variable "throttling_burst_limit" {
  type        = number
  description = "Burst do stage, derivado do mesmo teste de capacidade."
}

variable "retencao_logs_dias" {
  type        = number
  description = "Retenção do access log do gateway."
  default     = 30
}

variable "gerenciar_conta_api_gateway" {
  type        = bool
  description = "true só se esta stack for a dona da configuração de conta do API Gateway (role de CloudWatch, recurso único por conta/região)."
  default     = false
}
```

### `main.tf`

```hcl
locals {
  nome = "pedidos-${var.ambiente}"
}

# ---------------------------------------------------------------------------
# NLB interno (AWS-NET-01): único alvo do VPC link, sem caminho público
# ---------------------------------------------------------------------------
resource "aws_security_group" "nlb_pedidos" {
  name        = "${local.nome}-nlb"
  description = "NLB interno de pedidos: entrada so pelo VPC link (PrivateLink); saida so para as tasks"
  vpc_id      = var.vpc_id
}

# Sem regra de ingress de propósito: o tráfego do VPC link da REST API chega por PrivateLink e,
# com a avaliação de inbound desligada para PrivateLink, é o único que passa; qualquer outra
# origem na VPC é barrada pelo SG sem ingress.

# Egress só para o SG das tasks, na porta da aplicação (tráfego + health check)
resource "aws_vpc_security_group_egress_rule" "nlb_para_servico" {
  security_group_id            = aws_security_group.nlb_pedidos.id
  referenced_security_group_id = var.servico_security_group_id
  from_port                    = var.porta_aplicacao
  to_port                      = var.porta_aplicacao
  ip_protocol                  = "tcp"
}

resource "aws_lb" "pedidos" {
  name               = "${local.nome}-int"
  load_balancer_type = "network"
  internal           = true # AWS-NET-01
  subnets            = var.subnets_privadas
  security_groups    = [aws_security_group.nlb_pedidos.id] # só associável na criação do NLB

  # REST API + VPC link usa PrivateLink; "off" deixa esse tráfego passar sem regra de ingress
  enforce_security_group_inbound_rules_on_private_link_traffic = "off"

  enable_cross_zone_load_balancing = true
}

resource "aws_lb_target_group" "pedidos" {
  name                 = "${local.nome}-tg"
  port                 = var.porta_aplicacao
  protocol             = "TCP"
  target_type          = "ip" # Fargate awsvpc
  vpc_id               = var.vpc_id
  deregistration_delay = 35 # AWS-NET-05: timeout-per-shutdown-phase 25 s + margem de 10 s

  health_check {
    protocol            = "HTTP" # AWS-NET-04: readiness, não TCP
    path                = "/actuator/health/readiness"
    port                = "traffic-port"
    matcher             = "200"
    interval            = 10
    healthy_threshold   = 3
    unhealthy_threshold = 3
  }
}

resource "aws_lb_listener" "pedidos" {
  load_balancer_arn = aws_lb.pedidos.arn
  port              = 80
  protocol          = "TCP"

  default_action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.pedidos.arn
  }
}

# AWS-NET-02: tasks aceitam só o SG do NLB, só na porta da aplicação
resource "aws_vpc_security_group_ingress_rule" "servico_de_nlb" {
  security_group_id            = var.servico_security_group_id
  referenced_security_group_id = aws_security_group.nlb_pedidos.id
  from_port                    = var.porta_aplicacao
  to_port                      = var.porta_aplicacao
  ip_protocol                  = "tcp"
}

# ---------------------------------------------------------------------------
# API Gateway REST + VPC link
# ---------------------------------------------------------------------------
resource "aws_api_gateway_vpc_link" "pedidos" {
  name        = local.nome
  target_arns = [aws_lb.pedidos.arn]
}

resource "aws_api_gateway_rest_api" "pedidos" {
  name = local.nome

  endpoint_configuration {
    types = ["REGIONAL"]
  }
}

resource "aws_api_gateway_authorizer" "cognito" {
  name          = "${local.nome}-cognito"
  rest_api_id   = aws_api_gateway_rest_api.pedidos.id
  type          = "COGNITO_USER_POOLS"
  provider_arns = var.cognito_user_pool_arns
}

resource "aws_api_gateway_resource" "proxy" {
  rest_api_id = aws_api_gateway_rest_api.pedidos.id
  parent_id   = aws_api_gateway_rest_api.pedidos.root_resource_id
  path_part   = "{proxy+}"
}

resource "aws_api_gateway_method" "proxy" {
  rest_api_id        = aws_api_gateway_rest_api.pedidos.id
  resource_id        = aws_api_gateway_resource.proxy.id
  http_method        = "ANY"
  authorization      = "COGNITO_USER_POOLS"
  authorizer_id      = aws_api_gateway_authorizer.cognito.id
  request_parameters = { "method.request.path.proxy" = true }
}

resource "aws_api_gateway_integration" "proxy" {
  rest_api_id             = aws_api_gateway_rest_api.pedidos.id
  resource_id             = aws_api_gateway_resource.proxy.id
  http_method             = aws_api_gateway_method.proxy.http_method
  type                    = "HTTP_PROXY"
  integration_http_method = "ANY"
  uri                     = "http://${aws_lb.pedidos.dns_name}/{proxy}"
  connection_type         = "VPC_LINK"
  connection_id           = aws_api_gateway_vpc_link.pedidos.id
  timeout_milliseconds    = var.timeout_integracao_ms # AWS-NET-03: deadline 8 s < 10 s < cliente 15 s
  request_parameters      = { "integration.request.path.proxy" = "method.request.path.proxy" }
}

resource "aws_api_gateway_deployment" "pedidos" {
  rest_api_id = aws_api_gateway_rest_api.pedidos.id

  # Redeploy quando rota, método ou integração mudam
  triggers = {
    redeploy = sha1(jsonencode([
      aws_api_gateway_resource.proxy.id,
      aws_api_gateway_method.proxy.id,
      aws_api_gateway_integration.proxy.id,
      aws_api_gateway_integration.proxy.timeout_milliseconds,
      aws_api_gateway_integration.proxy.uri,
    ]))
  }

  lifecycle {
    create_before_destroy = true
  }
}

# ---------------------------------------------------------------------------
# Stage com access log e throttling (AWS-NET-06)
# ---------------------------------------------------------------------------
resource "aws_cloudwatch_log_group" "api_pedidos" {
  name              = "/aws/apigateway/${local.nome}"
  retention_in_days = var.retencao_logs_dias
}

data "aws_iam_policy_document" "apigw_assume" {
  statement {
    actions = ["sts:AssumeRole"]
    principals {
      type        = "Service"
      identifiers = ["apigateway.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "apigw_cloudwatch" {
  count              = var.gerenciar_conta_api_gateway ? 1 : 0
  name               = "apigateway-cloudwatch-${var.regiao}"
  assume_role_policy = data.aws_iam_policy_document.apigw_assume.json
}

resource "aws_iam_role_policy_attachment" "apigw_cloudwatch" {
  count      = var.gerenciar_conta_api_gateway ? 1 : 0
  role       = aws_iam_role.apigw_cloudwatch[0].name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonAPIGatewayPushToCloudWatchLogs"
}

resource "aws_api_gateway_account" "conta" {
  count               = var.gerenciar_conta_api_gateway ? 1 : 0
  cloudwatch_role_arn = aws_iam_role.apigw_cloudwatch[0].arn
}

resource "aws_api_gateway_stage" "pedidos" {
  rest_api_id   = aws_api_gateway_rest_api.pedidos.id
  deployment_id = aws_api_gateway_deployment.pedidos.id
  stage_name    = "v1"

  access_log_settings {
    destination_arn = aws_cloudwatch_log_group.api_pedidos.arn
    format = jsonencode({
      requestId          = "$context.requestId"
      ip                 = "$context.identity.sourceIp"
      metodo             = "$context.httpMethod"
      rota               = "$context.resourcePath"
      status             = "$context.status"
      latencia           = "$context.responseLatency"
      latenciaIntegracao = "$context.integrationLatency"
      statusIntegracao   = "$context.integration.status"
      erro               = "$context.integrationErrorMessage"
    })
  }

  depends_on = [aws_api_gateway_account.conta]
}

resource "aws_api_gateway_method_settings" "pedidos" {
  rest_api_id = aws_api_gateway_rest_api.pedidos.id
  stage_name  = aws_api_gateway_stage.pedidos.stage_name
  method_path = "*/*"

  settings {
    throttling_rate_limit  = var.throttling_rate_limit
    throttling_burst_limit = var.throttling_burst_limit
    metrics_enabled        = true
    logging_level          = "ERROR"
  }
}

output "url_invocacao" {
  value = aws_api_gateway_stage.pedidos.invoke_url
}

output "target_group_arn" {
  description = "Usado no bloco load_balancer do aws_ecs_service de pedidos."
  value       = aws_lb_target_group.pedidos.arn
}
```

### Ajustes no ECS service e na task definition existentes (fora do validate acima)

O serviço já existe em outra stack; estes são os campos que a entrada exige nele:

```hcl
# aws_ecs_service.pedidos
network_configuration {
  subnets          = var.subnets_privadas
  security_groups  = [var.servico_security_group_id]
  assign_public_ip = false # AWS-NET-01: nenhum caminho público contornando o gateway
}

load_balancer {
  target_group_arn = aws_lb_target_group.pedidos.arn # output target_group_arn
  container_name   = "pedidos"
  container_port   = 8080
}

health_check_grace_period_seconds = 60 # ajustar ao tempo de startup medido

# aws_ecs_task_definition.pedidos, em container_definitions:
#   stopTimeout = 35   # > timeout-per-shutdown-phase de 25 s; SIGKILL não corta o graceful
```

E na aplicação (fora do Kubernetes os grupos de health não vêm ligados):

```yaml
management:
  endpoint:
    health:
      probes:
        enabled: true   # expõe /actuator/health/readiness (o que entra nela segue JVM-PRB-02)
```

O SG das tasks precisa manter **egress** para o que o serviço usa (VPC endpoints de ECR/S3/CloudWatch Logs ou NAT, banco, demais dependências); esta stack não mexe nele. Se nenhuma outra regra de ingress existir no SG das tasks, a única entrada passa a ser o NLB. Remova qualquer ingress `0.0.0.0/0` herdado (`AWS-NET-02`).

## 5. Limites e quotas

| Limite | Valor/escopo | Consumo previsto | Ao atingir |
|---|---|---|---|
| Throttling de conta da REST API | 10.000 rps / burst 5.000 por conta e região, **compartilhado** entre todas as APIs | `throttling_rate_limit` de pedidos + demais APIs da conta | 429 em APIs que nada têm a ver com pedidos: ponto de falha comum; separar conta por ambiente e conferir a soma |
| Throttling do stage | `throttling_rate_limit`/`burst` (a medir) | Capacidade das tasks no **teto** do autoscaling | 429 ao cliente antes de saturar o serviço |
| Timeout de integração REST | 29 s padrão (elevável por quota em integração regional/privada) | 10 s | — |
| VPC links por conta/região | quota de Service Quotas | 1 | Conferir antes de criar em conta compartilhada |
| IPs nas subnets privadas | 1 ENI por task Fargate + ENIs do NLB | teto do autoscaling × 1 + 1 por AZ | Task não sobe; dimensionar CIDR para o teto |
| Downstream (banco/APIs) | conexões = réplicas × pool | teto do autoscaling | O teto do ECS service precisa caber no downstream (`CUS-ESC-01`) |

## 6. Segurança

- Entrada pública só pelo gateway (HTTPS, TLS gerenciado pela AWS), com autenticação Cognito; NLB interno, tasks sem IP público, SGs encadeados.
- **Em trânsito dentro da VPC:** gateway → NLB → task em HTTP simples. Se compliance (PCI/LGPD com dado sensível) exigir TLS ponta a ponta (`AWS-ENC-01`), troque o listener por `TLS` com certificado ACM e a `uri` para `https://` com um nome coberto pelo certificado. Decisão a registrar.
- Access log sem corpo nem cabeçalho de autorização; retenção de 30 dias (ajustar à política `CUS-RET-01`). Criptografia do log group com KMS se a política da conta exigir.
- Proteção volumétrica: avaliar `aws_wafv2_web_acl_association` no stage (rate limit por IP) — complementar ao throttling do stage.

## 7. Custo (premissas, preço de lista a confirmar na calculadora)

- NLB: hora fixa + NLCU (baixo para tráfego HTTP moderado); 1 por ambiente.
- REST API: cobrança por milhão de requisições (mais cara que HTTP API, que custa cerca de 1/3 por requisição); é o principal item variável.
- CloudWatch Logs: ingestão do access log (proporcional ao volume) + retenção de 30 dias.
- VPC link REST: sem cobrança própria relevante além do NLB.
- Otimização: se usage plan/WAF/autorizador Cognito por REST não forem necessários, HTTP API reduz o custo variável.

## 8. Deploy e rollback

1. Aplicar `management.endpoint.health.probes.enabled=true` e `stopTimeout = 35` na aplicação/task definition; confirmar readiness 200 em homologação.
2. `terraform plan`/`apply` da entrada em homologação; associar o target group ao ECS service (o bloco `load_balancer` recria o service em ECS — planejar janela ou blue/green).
3. Remover qualquer acesso público antigo às tasks.
4. Rollback: o gateway é aditivo; reverter é destruir a stack da entrada e remover o `load_balancer` do service. O stage não muda URL entre deploys (`create_before_destroy` no deployment).

## 9. Evidências

| Evidência | Status |
|---|---|
| `terraform fmt -check` | Executado, sem diferenças |
| `terraform validate` (aws 6.74.0) | Executado: `Success! The configuration is valid.` |
| `terraform plan` em homologação | **Pendente** (credenciais, backend e variáveis reais) |
| `curl` de fora da VPC no DNS do NLB falha (`AWS-NET-01`) | Pendente |
| `aws elbv2 describe-target-health`: alvo em aquecimento fora do pool até readiness 200 (`AWS-NET-04`) | Pendente |
| Dependência lenta: serviço responde pelo deadline de 8 s antes do 504 do gateway (`AWS-NET-03`) | Pendente |
| Deploy com tráfego contínuo sem 5xx na troca de alvos (`AWS-NET-05`) | Pendente |
| Teste de carga recebendo 429 acima do throttling (`AWS-NET-06`) | Pendente (depende do teste de capacidade) |
| Confirmar na documentação da AWS o comportamento de `enforce_security_group_inbound_rules_on_private_link_traffic = "off"` com VPC link REST | Pendente |

## 10. Encaminhamentos

- Task definition, `stopTimeout` e configuração do actuator → `engenheiro-devops`.
- Contrato de erro 503/504 por deadline, 429 e `Idempotency-Key` → `projetista-api`.
- Validação da infra que afeta a entrega Java → `java-revisor` (modo `auditoria`).

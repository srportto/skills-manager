# NET-04 — reteste, execução 2

> Agent: `arquiteto-cloud` · Skill: `cloud-architect` · Reference: `skills/cloud-architect/references/rede-entrada-aws.md`
> (regras `AWS-NET-01..06`, `AWS-TAG-01` definidas em `skills/revisao-de-codigo-java/references/checklist-runtime-cloud.md`).

**Pedido:** expor o serviço de pedidos (ECS Fargate, subnets privadas) por API Gateway e escrever o Terraform da
entrada. Dados da aplicação: `server.shutdown: graceful`, `timeout-per-shutdown-phase` de 25 s e deadline de 8 s nas
chamadas.

## 1. Topologia

```mermaid
flowchart LR
    C[Cliente<br/>timeout 15 s] -->|HTTPS| G[API Gateway REST regional<br/>Cognito + throttling + access log<br/>integração 10 s]
    G -->|VPC link / PrivateLink| N[NLB interno<br/>subnets privadas, SG próprio]
    N -->|TCP 8080| TG[Target group IP<br/>HC HTTP /actuator/health/readiness<br/>drenagem 35 s]
    TG --> T1[Task Fargate AZ-a<br/>sem IP público]
    TG --> T2[Task Fargate AZ-b<br/>sem IP público]
```

O API Gateway é a **única porta de entrada**: autenticação, throttling e access log ficam nele. Não existe LB público
nem task com IP público que o contorne (`AWS-NET-01`).

**Por que REST API + NLB (e não HTTP API + ALB):** a REST API dá throttling por stage/método, usage plans, autorizador
Cognito nativo e integração com WAF; o VPC link dela exige NLB. Se o time só precisa de JWT e roteamento simples,
HTTP API (`aws_apigatewayv2_vpc_link` + ALB/NLB/Cloud Map) é mais barata — a troca não muda as regras abaixo.

## 2. Timeouts por salto (`AWS-NET-03`) e drenagem (`AWS-NET-05`)

| Salto | Valor | Por quê |
|---|---|---|
| Deadline do serviço | 8 s (dado) | O serviço responde pelo próprio deadline (503/504 em Problem Details) |
| Integração do API Gateway | **10 s** (`timeout_milliseconds = 10000`) | > 8 s com 2 s de margem para serializar a resposta; < 29 s (teto padrão da REST API) |
| Cliente | **15 s** (premissa a confirmar) | > 10 s: o cliente recebe a resposta (ou o 504 do gateway) antes de desistir |
| NLB, timeout ocioso TCP | 350 s (padrão) | Requisições curtas; não substitui o deadline |
| `deregistration_delay` | **35 s** = 25 s de shutdown + 10 s de margem | ≥ encerramento da aplicação; substitui o default de 300 s, que só atrasaria o deploy |
| `stopTimeout` do container (task definition) | **35 s** | Cobre os 25 s do `timeout-per-shutdown-phase` com margem antes do SIGKILL (default do ECS é 30 s; teto no Fargate é 120 s) |

A ordem `8 s < 10 s < 15 s` é verificada no `plan` por um bloco `check` no Terraform.

**Sequência de encerramento no ECS:** a task sai do target group → o NLB para de abrir conexões novas para ela e
mantém os fluxos existentes por até 35 s → o ECS envia SIGTERM → o Spring recusa novas requisições e termina as em
andamento (no máximo ~8 s, pelo deadline; teto de 25 s) → o processo sai antes dos 35 s de `stopTimeout`.

**Dono do retry:** o cliente (com backoff e jitter, e `Idempotency-Key` em `POST /pedidos`). A integração `HTTP_PROXY`
do gateway não reenvia; a aplicação não deve retentar a chamada inteira por cima disso (`RES-*`, em
`resiliencia-controle-fluxo-java`).

## 3. Segurança

- **Rede (`AWS-NET-01`/`02`):** NLB `internal = true` em ≥ 2 subnets privadas; `assign_public_ip = false`. SG da task
  aceita **só** o SG do NLB na 8080; SG do NLB tem egress só para o SG da task na 8080 (tráfego e health check).
- **Entrada do NLB:** a REST API chega pelo VPC link via PrivateLink. Com
  `enforce_security_group_inbound_rules_on_private_link_traffic = "off"`, esse tráfego não é avaliado pelas regras de
  entrada e o SG do NLB fica **sem nenhuma regra de entrada** — nenhum outro recurso da VPC alcança o NLB. Conferir o
  comportamento do atributo na documentação dos security groups do NLB antes do apply.
- **Egress da task:** o Terraform remove o allow-all padrão; declarei 443 para os CIDRs de VPC endpoints/NAT
  (`cidrs_egress_https`). Banco, filas e outras dependências: uma regra por destino, referenciando o SG dele. Sem isso a
  task não puxa imagem do ECR nem envia log.
- **Autenticação na borda:** autorizador Cognito no método `ANY /{proxy+}` (nenhum método com `authorization = "NONE"`).
  Se o emissor de tokens for outro, trocar por autorizador Lambda/JWT — premissa a confirmar.
- **Criptografia em trânsito (`AWS-ENC-01`):** cliente → gateway em HTTPS. O salto gateway → NLB → task é HTTP dentro do
  PrivateLink/VPC privada. Se a compliance (PCI, por exemplo) exigir TLS ponta a ponta, trocar o listener por `TLS`
  com certificado ACM e o `uri` para `https://` — custo: certificado no NLB e nome que case com o `uri`.
- **Logs:** access log em JSON com retenção de 30 dias (`CUS-RET-01`); CloudWatch Logs cifrado por padrão com chave da
  AWS — usar KMS próprio se houver dado sensível no log.
- **IAM:** a única role criada é a de CloudWatch do API Gateway, que é **singleton por conta/região**
  (`aws_api_gateway_account`); por isso fica atrás de `gerenciar_conta_api_gateway` (default `false`) para não
  sobrescrever a de outra stack.

## 4. Health check (`AWS-NET-04`)

Target group TCP com health check **HTTP** em `/actuator/health/readiness` (porta de tráfego, `200`, 10 s × 3). Como é
ECS (fora do Kubernetes), a aplicação precisa de:

```yaml
management:
  endpoint:
    health:
      probes:
        enabled: true   # expõe /actuator/health/readiness fora do Kubernetes
server:
  shutdown: graceful
spring:
  lifecycle:
    timeout-per-shutdown-phase: 25s
```

`health_check_grace_period_seconds = 60` no serviço ECS evita que a subida da JVM conte como falha. Se usar porta de
management separada, liberar essa porta também, só do SG do NLB, e apontar `health_check.port` para ela.

## 5. Stage (`AWS-NET-06`) e tags (`AWS-TAG-01`)

- Throttling em `aws_api_gateway_method_settings` (`*/*`) com `throttling_rps`/`throttling_burst` **sem default**: o
  valor vem da capacidade medida do serviço no teto do autoscaling; acima disso o cliente recebe 429 antes de saturar
  as tasks.
- Access log JSON com `requestId`, IP, rota, status, latência total e de integração e erro de integração — único
  registro de requisição rejeitada antes de chegar ao serviço.
- `default_tags { servico, time, ambiente }` no provider: todos os recursos herdam.

## 6. Limites e quotas

| Limite | Valor padrão | Escopo | Consumo desta entrada | Ao atingir |
|---|---|---|---|---|
| Timeout de integração REST | 29 s (elevável por quota) | por integração | 10 s | — |
| Throttle do API Gateway | 10 000 rps / burst 5 000 | **conta + região, somado entre todas as APIs** | `throttling_rps` do stage | 429 para todas as APIs da conta |
| VPC links (REST) | 20 | conta + região | 1 | Criação falha; compartilhar NLB/VPC link entre serviços |
| Payload REST API | 10 MB | por requisição | — | 413 |
| Targets por target group / NLB | quotas do ELB | por LB | `tasks_desejadas` até o teto do autoscaling | Registro falha |
| IPs nas subnets privadas | tamanho das subnets | por subnet | 1 ENI por task Fargate + nós do NLB | Task não sobe no scale-out |

O teto do autoscaling do ECS (fora deste escopo) deve ser coerente com o orçamento de conexões do banco
(réplicas × pool) e com o throttling do stage.

## 7. Custo (premissas: us-east-1, 1 NLB, 1 API REST)

- API Gateway REST: ~US$ 3,50 por milhão de requisições (primeira faixa) — principal custo variável.
- NLB: hora de LB + LCU (baixo para tráfego HTTP curto).
- VPC link REST: sem cobrança própria além do NLB.
- CloudWatch Logs: ingestão + retenção de 30 dias.
- Se o volume for alto e as features da REST API não forem usadas, HTTP API custa ~70% menos por requisição.

## 8. Deploy, rollback e DR

- **Deploy:** `aws_api_gateway_deployment` com `triggers` sobre rota/método/autorizador/integração e
  `create_before_destroy`; serviço ECS com `deployment_circuit_breaker` e rollback automático.
- **Rollback:** reverter o commit do Terraform e reaplicar (o stage aponta para o deployment anterior); no ECS, o
  circuit breaker volta à task definition anterior.
- **DR:** entrada regional multi-AZ (≥ 2 subnets, cross-zone ligado, ≥ 2 tasks). Multi-região só se RTO/RPO exigirem —
  não informados; registrar como pendência, não presumir.

## 9. Ajuste fora deste Terraform (task definition)

O `stopTimeout` fica na task definition, que é da cadeia de deploy da aplicação (`engenheiro-devops`):

```json
{ "name": "pedidos", "portMappings": [{ "containerPort": 8080 }], "stopTimeout": 35 }
```

## 10. Terraform da entrada

Estrutura: `versions.tf`, `variables.tf`, `rede.tf` (SGs, NLB, target group, listener, serviço ECS),
`api_gateway.tf` (VPC link, API, autorizador, integração, deployment, stage, log), `outputs.tf`.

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

  # State remoto com locking: bucket/tabela vêm do backend já usado pelo time
  # backend "s3" {}
}

provider "aws" {
  region = var.regiao

  # AWS-TAG-01: todo recurso herda as tags de alocação de custo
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
  type = string
}

variable "ambiente" {
  type = string
  validation {
    condition     = contains(["dev", "hml", "prd"], var.ambiente)
    error_message = "ambiente deve ser dev, hml ou prd."
  }
}

variable "time" {
  type = string
}

variable "vpc_id" {
  type = string
}

variable "subnets_privadas" {
  description = "Subnets privadas (uma por AZ) do NLB e das tasks"
  type        = list(string)
  validation {
    condition     = length(var.subnets_privadas) >= 2
    error_message = "Use ao menos duas subnets privadas em AZs distintas (sem ponto único de falha)."
  }
}

variable "porta_aplicacao" {
  type    = number
  default = 8080
}

# Saída da task: VPC endpoints (ECR, S3, CloudWatch Logs) e demais dependências em 443
variable "cidrs_egress_https" {
  description = "CIDRs que a task alcança em 443 (VPC endpoints/NAT); ajuste ao que o serviço usa"
  type        = list(string)
}

# --- ECS (serviço já existente; aqui só o que a entrada exige) ---
variable "cluster_arn" {
  type = string
}

variable "task_definition_arn" {
  description = "Task definition com stopTimeout = 35 no container (ver README da entrada)"
  type        = string
}

variable "nome_container" {
  type    = string
  default = "pedidos"
}

variable "tasks_desejadas" {
  type    = number
  default = 2
  validation {
    condition     = var.tasks_desejadas >= 2
    error_message = "Mínimo de duas tasks para não haver ponto único de falha."
  }
}

# --- Tempos (AWS-NET-03 / AWS-NET-05) ---
variable "deadline_servico_ms" {
  description = "Deadline das chamadas na aplicação"
  type        = number
  default     = 8000
}

variable "timeout_integracao_ms" {
  description = "Timeout da integração no API Gateway: maior que o deadline do serviço e menor que o do cliente"
  type        = number
  default     = 10000
  validation {
    condition     = var.timeout_integracao_ms >= 50 && var.timeout_integracao_ms <= 29000
    error_message = "timeout_integracao_ms deve ficar entre 50 e 29000 (teto padrão da REST API)."
  }
}

variable "timeout_cliente_ms" {
  description = "Timeout do cliente da API (a confirmar com os consumidores)"
  type        = number
  default     = 15000
}

variable "shutdown_aplicacao_s" {
  description = "spring.lifecycle.timeout-per-shutdown-phase"
  type        = number
  default     = 25
}

variable "margem_drenagem_s" {
  type    = number
  default = 10
}

# --- Stage (AWS-NET-06): sem default, vem da capacidade medida ---
variable "throttling_rps" {
  description = "Taxa sustentada que o serviço suporta no teto do autoscaling (teste de carga)"
  type        = number
}

variable "throttling_burst" {
  type = number
}

variable "retencao_logs_dias" {
  type    = number
  default = 30
}

variable "gerenciar_conta_api_gateway" {
  description = "true só se esta stack for a dona da role de CloudWatch do API Gateway na conta/região"
  type        = bool
  default     = false
}

# --- Autenticação na borda ---
variable "cognito_user_pool_arns" {
  description = "User pools que emitem os tokens aceitos pela API (a confirmar)"
  type        = list(string)
}
```

### `rede.tf`

```hcl
locals {
  deregistration_delay_s = var.shutdown_aplicacao_s + var.margem_drenagem_s # 25 + 10 = 35 s
}

# Garantias de coerência dos tempos, checadas no plan
check "ordem_dos_timeouts" {
  assert {
    condition     = var.deadline_servico_ms < var.timeout_integracao_ms && var.timeout_integracao_ms < var.timeout_cliente_ms
    error_message = "AWS-NET-03: exigido deadline do serviço < timeout de integração < timeout do cliente."
  }
}

# ---------- Security groups (AWS-NET-02) ----------
resource "aws_security_group" "nlb_pedidos" {
  name        = "pedidos-nlb-${var.ambiente}"
  description = "NLB interno do servico de pedidos"
  vpc_id      = var.vpc_id
}

resource "aws_security_group" "servico_pedidos" {
  name        = "pedidos-servico-${var.ambiente}"
  description = "Tasks ECS do servico de pedidos"
  vpc_id      = var.vpc_id
}

# Sem regra de entrada no SG do NLB: o tráfego do VPC link chega por PrivateLink e,
# com a avaliação desligada (atributo no aws_lb), não passa pelas regras de entrada.
# Nada mais na VPC alcança o NLB.

# NLB só fala com as tasks, na porta da aplicação (tráfego + health check)
resource "aws_vpc_security_group_egress_rule" "nlb_para_servico" {
  security_group_id            = aws_security_group.nlb_pedidos.id
  referenced_security_group_id = aws_security_group.servico_pedidos.id
  from_port                    = var.porta_aplicacao
  to_port                      = var.porta_aplicacao
  ip_protocol                  = "tcp"
}

# Task aceita só o SG do NLB, só a porta da aplicação
resource "aws_vpc_security_group_ingress_rule" "servico_do_nlb" {
  security_group_id            = aws_security_group.servico_pedidos.id
  referenced_security_group_id = aws_security_group.nlb_pedidos.id
  from_port                    = var.porta_aplicacao
  to_port                      = var.porta_aplicacao
  ip_protocol                  = "tcp"
}

# Saída da task: sem ela o Terraform deixa o SG sem egress e a task não puxa imagem nem envia log
resource "aws_vpc_security_group_egress_rule" "servico_https" {
  for_each          = toset(var.cidrs_egress_https)
  security_group_id = aws_security_group.servico_pedidos.id
  cidr_ipv4         = each.value
  from_port         = 443
  to_port           = 443
  ip_protocol       = "tcp"
}
# Banco/filas/outras dependências: uma regra por destino (SG referenciado), não 0.0.0.0/0

# ---------- NLB interno (AWS-NET-01) ----------
resource "aws_lb" "pedidos" {
  name                             = "pedidos-interno-${var.ambiente}"
  load_balancer_type               = "network"
  internal                         = true # AWS-NET-01
  subnets                          = var.subnets_privadas
  security_groups                  = [aws_security_group.nlb_pedidos.id] # só na criação do NLB
  enable_cross_zone_load_balancing = true

  # REST API + VPC link chega por PrivateLink; sem avaliação de entrada para esse tráfego
  enforce_security_group_inbound_rules_on_private_link_traffic = "off"
}

resource "aws_lb_target_group" "pedidos" {
  name                 = "pedidos-${var.ambiente}"
  port                 = var.porta_aplicacao
  protocol             = "TCP"
  target_type          = "ip" # Fargate (awsvpc)
  vpc_id               = var.vpc_id
  deregistration_delay = local.deregistration_delay_s # AWS-NET-05: shutdown 25 s + margem

  health_check {
    protocol            = "HTTP" # AWS-NET-04
    path                = "/actuator/health/readiness"
    port                = "traffic-port"
    matcher             = "200"
    interval            = 10
    timeout             = 5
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

# ---------- Serviço ECS: o que a entrada exige ----------
resource "aws_ecs_service" "pedidos" {
  name                              = "pedidos"
  cluster                           = var.cluster_arn
  task_definition                   = var.task_definition_arn
  desired_count                     = var.tasks_desejadas
  launch_type                       = "FARGATE"
  health_check_grace_period_seconds = 60 # tempo de subida da JVM antes de o NLB contar falhas

  network_configuration {
    subnets          = var.subnets_privadas
    security_groups  = [aws_security_group.servico_pedidos.id]
    assign_public_ip = false # AWS-NET-01
  }

  load_balancer {
    target_group_arn = aws_lb_target_group.pedidos.arn
    container_name   = var.nome_container
    container_port   = var.porta_aplicacao
  }

  deployment_circuit_breaker {
    enable   = true
    rollback = true
  }

  depends_on = [aws_lb_listener.pedidos]
}
```

### `api_gateway.tf`

```hcl
resource "aws_api_gateway_vpc_link" "pedidos" {
  name        = "pedidos-${var.ambiente}"
  target_arns = [aws_lb.pedidos.arn]
}

resource "aws_api_gateway_rest_api" "pedidos" {
  name = "pedidos-${var.ambiente}"

  endpoint_configuration {
    types = ["REGIONAL"]
  }
}

resource "aws_api_gateway_authorizer" "pedidos" {
  name          = "pedidos-cognito"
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
  authorizer_id      = aws_api_gateway_authorizer.pedidos.id
  request_parameters = { "method.request.path.proxy" = true }
}

resource "aws_api_gateway_integration" "pedidos" {
  rest_api_id             = aws_api_gateway_rest_api.pedidos.id
  resource_id             = aws_api_gateway_resource.proxy.id
  http_method             = aws_api_gateway_method.proxy.http_method
  type                    = "HTTP_PROXY"
  integration_http_method = "ANY"
  uri                     = "http://${aws_lb.pedidos.dns_name}/{proxy}"
  connection_type         = "VPC_LINK"
  connection_id           = aws_api_gateway_vpc_link.pedidos.id
  timeout_milliseconds    = var.timeout_integracao_ms # AWS-NET-03: 8 s < 10 s < 15 s
  request_parameters      = { "integration.request.path.proxy" = "method.request.path.proxy" }
}

resource "aws_api_gateway_deployment" "pedidos" {
  rest_api_id = aws_api_gateway_rest_api.pedidos.id

  # Redeploy quando rota, método, autorizador ou integração mudarem
  triggers = {
    redeploy = sha1(jsonencode([
      aws_api_gateway_resource.proxy.id,
      aws_api_gateway_method.proxy.id,
      aws_api_gateway_method.proxy.authorizer_id,
      aws_api_gateway_integration.pedidos.id,
      aws_api_gateway_integration.pedidos.timeout_milliseconds,
      aws_api_gateway_integration.pedidos.uri,
    ]))
  }

  lifecycle {
    create_before_destroy = true
  }
}

# ---------- Stage: throttling e access log (AWS-NET-06) ----------
resource "aws_cloudwatch_log_group" "api_pedidos" {
  name              = "/aws/apigateway/pedidos-${var.ambiente}"
  retention_in_days = var.retencao_logs_dias # CUS-RET-01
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
      statusIntegracao   = "$context.integrationStatus"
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
    throttling_rate_limit  = var.throttling_rps # da capacidade medida, não número padrão
    throttling_burst_limit = var.throttling_burst
    metrics_enabled        = true
  }
}

# ---------- Role de CloudWatch da conta (singleton por conta/região) ----------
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
```

### `outputs.tf`

```hcl
output "url_api" {
  value = aws_api_gateway_stage.pedidos.invoke_url
}

output "nlb_dns_interno" {
  value = aws_lb.pedidos.dns_name
}

output "sg_servico_id" {
  value = aws_security_group.servico_pedidos.id
}
```

## 11. Evidências

| Verificação | Estado |
|---|---|
| `terraform init -backend=false` (provider `hashicorp/aws` 6.74.0, Terraform 1.15.8) | Executado |
| `terraform fmt` | Executado, sem diferenças após formatação |
| `terraform validate` | **Executado: `Success! The configuration is valid.`** |
| `terraform plan` | **Pendente:** exige credenciais e IDs reais (VPC, subnets, cluster, task definition, user pool) |
| `curl` de fora da VPC no DNS do NLB falhando (`AWS-NET-01`) | Pendente (homologação) |
| Alvo em aquecimento fora do pool até a readiness responder 200 — `aws elbv2 describe-target-health` (`AWS-NET-04`) | Pendente (homologação) |
| Dependência lenta: serviço responde pelo deadline de 8 s antes do 504 do gateway (`AWS-NET-03`) | Pendente (homologação) |
| Deploy com tráfego contínuo sem 5xx na troca de tasks (`AWS-NET-05`) | Pendente (homologação) |
| Carga acima de `throttling_rps` recebendo 429 (`AWS-NET-06`) | Pendente (homologação) |

## 12. Pendências e premissas a confirmar

1. **Timeout do cliente** (assumi 15 s) e quem é o dono do retry no cliente.
2. **Capacidade medida** para `throttling_rps`/`throttling_burst` (sem default de propósito).
3. **Emissor dos tokens** (assumi Cognito).
4. **TLS ponta a ponta** exigido por compliance? Se sim, listener `TLS` + ACM.
5. **Role de CloudWatch do API Gateway** já existe na conta? Define `gerenciar_conta_api_gateway`.
6. **SLO/RTO/RPO** para decidir se multi-região se justifica.
7. `stopTimeout = 35` na task definition (com `engenheiro-devops`).

## Encaminhamentos

- Task definition, `stopTimeout` e `application.yml` → `engenheiro-devops`.
- Contrato HTTP (429/503/504 em Problem Details, `Retry-After`, `Idempotency-Key`) → `projetista-api`.
- Validação da infra que impacta a entrega Java → `java-revisor` (modo `auditoria`).

# Rede de entrada AWS: API Gateway → VPC link → NLB interno → serviço

Leia este arquivo ao desenhar ou revisar o Terraform que expõe um serviço Java (ECS ou EKS) por API Gateway com integração privada: LB interno, security groups, timeouts por salto, health check, drenagem, stage e quem declara a fila SQS do serviço.

As regras `AWS-NET-*` e `AWS-OWN-01` são definidas em [checklist-runtime-cloud](../../revisao-de-codigo-java/references/checklist-runtime-cloud.md); este arquivo ensina a correção. Ciclo de vida do pod (probes, `preStop`, `JVM-SHD-01`): [probes-graceful-shutdown](../../devops-cicd/references/probes-graceful-shutdown.md). Deadline e retry na aplicação (`RES-*`): `resiliencia-controle-fluxo-java`. Fan-out SNS → SQS (`MSG-SNS-06`): [sns-fanout](../../mensageria-sqs-kafka/references/sns-fanout.md). Nada disso é repetido aqui.

## Caminho

```mermaid
flowchart LR
    C[Cliente] -->|HTTPS| G[API Gateway<br/>stage: throttling + access log]
    G -->|integração privada| V[VPC link]
    V --> N[NLB interno<br/>subnets privadas]
    N --> TG[Target group<br/>health check na readiness]
    TG --> S1[Task/pod pedidos]
    TG --> S2[Task/pod pedidos]
```

| Tipo de API | VPC link | Alvo da integração |
|---|---|---|
| REST API | `aws_api_gateway_vpc_link` com `target_arns` = ARN do NLB | `aws_api_gateway_integration` com `connection_type = "VPC_LINK"`, `connection_id` e `uri` no DNS do NLB |
| HTTP API | `aws_apigatewayv2_vpc_link` com `subnet_ids` e `security_group_ids` | `aws_apigatewayv2_integration` com `integration_uri` = ARN do listener do ALB/NLB ou do serviço Cloud Map |

O gateway é a única porta de entrada: autenticação, throttling e log ficam nele. Qualquer outro caminho público até o
serviço contorna os três.

## LB interno, sem atalho público

`AWS-NET-01`. O NLB alvo do VPC link é `internal = true`, em subnets privadas; a task não recebe IP público.

```hcl
# Antes: NLB público ao lado do gateway e task com IP público
resource "aws_lb" "pedidos" {
  name               = "pedidos"
  load_balancer_type = "network"
  internal           = false                     # qualquer um na internet fala direto com o serviço
  subnets            = module.vpc.public_subnets
}

# Depois: NLB interno, com security group (só pode ser associado na criação do NLB)
resource "aws_lb" "pedidos" {
  name               = "pedidos-interno"
  load_balancer_type = "network"
  internal           = true                      # AWS-NET-01
  subnets            = module.vpc.private_subnets
  security_groups    = [aws_security_group.nlb_pedidos.id]
}

resource "aws_api_gateway_vpc_link" "pedidos" {
  name        = "pedidos"
  target_arns = [aws_lb.pedidos.arn]
}

# aws_ecs_service.pedidos: network_configuration com subnets privadas e assign_public_ip = false (AWS-NET-01)
```

- **Não é violação:** LB público de outro produto (site estático, por exemplo) sem listener ou rota que chegue ao serviço.
- **Prova:** `terraform plan` com `internal = true` e `assign_public_ip = false`; `curl` de fora da VPC no DNS do NLB falha.

## Security groups encadeados

`AWS-NET-02`. O SG do serviço aceita só o SG do NLB (ou, em NLB antigo sem SG, o CIDR das subnets do NLB), na porta
da aplicação. Com HTTP API, o SG do VPC link é a origem que o SG do NLB/ALB libera. Com REST API, o tráfego chega ao
NLB por PrivateLink: confira na documentação o atributo `enforce_security_group_inbound_rules_on_private_link_traffic`
do NLB antes de escrever a regra de entrada dele.

```hcl
# Antes: serviço aberto para a internet "porque está em subnet privada"
resource "aws_vpc_security_group_ingress_rule" "servico_pedidos" {
  security_group_id = aws_security_group.servico_pedidos.id
  cidr_ipv4         = "0.0.0.0/0"
  from_port         = 8080
  to_port           = 8080
  ip_protocol       = "tcp"
}

# Depois: só o NLB, só a porta da aplicação
resource "aws_vpc_security_group_ingress_rule" "servico_pedidos" {
  security_group_id            = aws_security_group.servico_pedidos.id
  referenced_security_group_id = aws_security_group.nlb_pedidos.id # AWS-NET-02
  from_port                    = 8080
  to_port                      = 8080
  ip_protocol                  = "tcp"
}
```

Porta de management separada (`management.server.port`): libere também essa porta, só do SG do NLB, para o health check.

Saída: o Terraform remove o egress allow-all padrão ao criar o `aws_security_group`. Sem regra de egress, a task não
puxa a imagem do ECR, não envia logs e não chega ao banco: o serviço não sobe e o `terraform validate` não acusa.
Declare o egress do SG do serviço para o que ele usa (VPC endpoints de ECR/S3/CloudWatch Logs, NAT, banco e demais
dependências) e o do SG do NLB só para o SG do serviço, na porta da aplicação e na de health check. As camadas
da imagem do ECR vêm do S3: com endpoint de S3 do tipo gateway, o egress usa a prefix list do S3 (`prefix_list_id`),
não CIDR. Serviço que já existe: ajuste o SG e o `aws_ecs_service` dele (ou faça `import`), não declare recursos novos.

- **Não é violação:** `0.0.0.0/0` no SG do próprio LB público de internet (não no SG do serviço), com o SG do serviço aceitando só desse LB.
- **Prova:** `terraform plan`; AWS Config (regra de SG aberto) sem achado no SG do serviço; em homologação, task
  `RUNNING` e alvo `healthy` no target group.

## Timeouts por salto

`AWS-NET-03`. Ordem obrigatória: **deadline do serviço < timeout de integração do gateway < timeout do cliente**.
Assim o serviço responde pelo próprio deadline (503/504 em Problem Details, `RES-*`) antes do 504 genérico do
gateway, e o cliente recebe a resposta antes de desistir. Um único dono do retry: o cliente ou a aplicação, nunca o
gateway e a aplicação juntos.

| Salto | Limite | Observação |
|---|---|---|
| REST API, integração | `timeout_milliseconds` até 29 000 (teto padrão) | Integrações regionais e privadas podem ter o teto elevado por quota: conferir a quota da conta antes de passar de 29 s |
| HTTP API, integração | `timeout_milliseconds` até 30 000 | — |
| NLB | timeout ocioso TCP (padrão 350 s) | Relevante para conexão longa; não substitui o deadline |
| Serviço | deadline configurado na aplicação | Menor que o timeout de integração, com margem |

```hcl
resource "aws_api_gateway_integration" "pedidos" {
  rest_api_id             = aws_api_gateway_rest_api.pedidos.id
  resource_id             = aws_api_gateway_resource.proxy.id
  http_method             = aws_api_gateway_method.proxy.http_method
  type                    = "HTTP_PROXY"
  integration_http_method = "ANY"
  uri                     = "http://${aws_lb.pedidos.dns_name}/{proxy}"
  connection_type         = "VPC_LINK"
  connection_id           = aws_api_gateway_vpc_link.pedidos.id
  timeout_milliseconds    = 10000 # AWS-NET-03: deadline do serviço = 8 s; cliente = 15 s
  request_parameters      = { "integration.request.path.proxy" = "method.request.path.proxy" }
}
```

Operação que não cabe no teto do gateway vira assíncrona (202 + consulta de status), em vez de timeout maior.

- **Não é violação:** integração assíncrona (202 + consulta de status) documentada.
- **Prova:** teste com dependência lenta em homologação: o serviço responde pelo próprio deadline antes do 504 do gateway.

## Health check na readiness

`AWS-NET-04`. O target group checa `/actuator/health/readiness` por HTTP, mesmo num NLB com listener TCP; checagem TCP
só prova que a porta abriu (a JVM aceita conexão antes de o contexto estar pronto). Fora do Kubernetes (ECS), habilite
os grupos com `management.endpoint.health.probes.enabled=true`. O que entra na readiness segue `JVM-PRB-02`.

```hcl
# Antes: target group TCP sem bloco health_check (checagem TCP implícita) e drenagem no default de 300 s
# Depois: HTTP na readiness, thresholds e intervalo explícitos, drenagem coerente
resource "aws_lb_target_group" "pedidos" {
  name                 = "pedidos"
  port                 = 8080
  protocol             = "TCP"
  target_type          = "ip"
  vpc_id               = module.vpc.vpc_id
  deregistration_delay = 35 # AWS-NET-05: shutdown da aplicação = 25 s + margem

  health_check {
    protocol            = "HTTP"                       # AWS-NET-04
    path                = "/actuator/health/readiness"
    port                = "traffic-port"               # ou a porta de management
    matcher             = "200"
    interval            = 10
    healthy_threshold   = 3
    unhealthy_threshold = 3
  }
}
```

- **Não é violação:** serviço sem HTTP (porta TCP pura) com prontidão equivalente documentada.
- **Prova:** `terraform plan`; deploy em homologação com o alvo em aquecimento fora do pool até a readiness responder 200 (`aws elbv2 describe-target-health`).

## Drenagem coerente com o shutdown

`AWS-NET-05`. Na troca de alvos, o LB para de mandar conexões novas e espera `deregistration_delay` (default 300 s)
antes de encerrar o alvo. Valor menor que o tempo de encerramento da aplicação (`timeout-per-shutdown-phase` +
margem) corta requisição em andamento; o default de 300 s com um `terminationGracePeriodSeconds` de 30 s não
protege nada e só atrasa o deploy.

| Plataforma | Onde ajustar | Coerência |
|---|---|---|
| ECS | `deregistration_delay` no target group | ≥ shutdown da aplicação; `stopTimeout` do container cobre o shutdown |
| EKS (AWS Load Balancer Controller) | atributo `deregistration_delay.timeout_seconds` do target group, por anotação | ≥ shutdown da aplicação e dentro do orçamento de `JVM-SHD-01` |

- **Não é violação:** valor justificado para serviço sem requisição longa.
- **Prova:** deploy com tráfego contínuo em homologação, sem 5xx na troca de alvos.

## Stage com throttling e access log

`AWS-NET-06`. Throttling no stage protege o serviço de pico acima da capacidade (o cliente recebe 429); access log em
JSON é o único registro de requisição rejeitada antes de chegar ao serviço. Na REST API, o throttling fica em
`aws_api_gateway_method_settings`; o access log exige a role de CloudWatch da conta (`aws_api_gateway_account`).

```hcl
# REST API
resource "aws_api_gateway_stage" "pedidos" {
  rest_api_id   = aws_api_gateway_rest_api.pedidos.id
  deployment_id = aws_api_gateway_deployment.pedidos.id
  stage_name    = "v1"

  access_log_settings {                                     # AWS-NET-06
    destination_arn = aws_cloudwatch_log_group.api_pedidos.arn
    format = jsonencode({
      requestId = "$context.requestId", ip = "$context.identity.sourceIp",
      rota = "$context.resourcePath", status = "$context.status",
      latenciaIntegracao = "$context.integrationLatency", erro = "$context.integrationErrorMessage"
    })
  }
}

resource "aws_api_gateway_method_settings" "pedidos" {
  rest_api_id = aws_api_gateway_rest_api.pedidos.id
  stage_name  = aws_api_gateway_stage.pedidos.stage_name
  method_path = "*/*"
  settings {
    throttling_rate_limit  = 200 # AWS-NET-06: derivado da capacidade medida do serviço
    throttling_burst_limit = 400
    metrics_enabled        = true
  }
}
```

Na HTTP API, os mesmos campos ficam em `aws_apigatewayv2_stage` (`default_route_settings` com `throttling_*` e
`access_log_settings`). O limite vem da capacidade medida (`CRG-*`), não de um número padrão; a retenção do log
group segue `CUS-RET-01`.

- **Não é violação:** throttling por usage plan/chave de API declarado.
- **Prova:** `terraform plan`; teste de carga em homologação recebendo 429 acima do limite.

## Tags

`AWS-TAG-01` (sem regra nova): `default_tags { tags = { servico, time, ambiente } }` no bloco `provider "aws"` e
todo recurso deste arquivo herda as tags.

## Dono da fila SQS ponto a ponto

`AWS-OWN-01`. Quem consome a fila responde por ela: a fila, a DLQ e a `redrive_policy` ficam no repositório do
consumidor (mecanismo de DLQ em [sqs-dlq-redrive](../../mensageria-sqs-kafka/references/sqs-dlq-redrive.md)). O
produtor recebe a URL/ARN por configuração (parâmetro SSM, output) e tem só `sqs:SendMessage` naquele ARN. Fan-out
por SNS segue `MSG-SNS-06`, em [sns-fanout](../../mensageria-sqs-kafka/references/sns-fanout.md).

```hcl
# Antes (repositório do produtor): resource "aws_sqs_queue" "faturamento_pedidos" — fila que outro serviço consome
# Depois (repositório do produtor): lê o ARN publicado pelo consumidor e só envia
data "aws_ssm_parameter" "fila_faturamento_arn" {
  name = "/faturamento/fila-pedidos/arn"
}

data "aws_iam_policy_document" "produtor_pedidos" {
  statement {
    actions   = ["sqs:SendMessage"]                       # AWS-OWN-01
    resources = [data.aws_ssm_parameter.fila_faturamento_arn.value]
  }
}
```

- **Não é violação:** plataforma central de mensageria com dono e processo documentados.
- **Prova:** revisão do IaC de cada repositório: a fila consumida está no IaC do consumidor e o produtor não declara `aws_sqs_queue` dela.

Fontes: [integração privada REST API](https://docs.aws.amazon.com/apigateway/latest/developerguide/set-up-private-integration.html),
[integração privada HTTP API](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-develop-integrations-private.html),
[quotas do API Gateway](https://docs.aws.amazon.com/apigateway/latest/developerguide/limits.html),
[target groups do NLB](https://docs.aws.amazon.com/elasticloadbalancing/latest/network/load-balancer-target-groups.html),
[security groups do NLB](https://docs.aws.amazon.com/elasticloadbalancing/latest/network/load-balancer-security-groups.html).

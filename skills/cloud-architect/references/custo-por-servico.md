# Custo no repositório de um serviço (AWS)

Leia este arquivo ao revisar ou reduzir o custo AWS do repositório de um serviço: Terraform (IaC) e manifests Kubernetes. A pergunta aqui é "o que neste repositório gera custo sem teto?". Visão ampla de FinOps, savings plans, spot, CDN e multi-cloud: [cost.md](cost.md); não é repetida aqui.

As regras `CUS-*` são definidas em [checklist-custo](../../revisao-de-codigo-java/references/checklist-custo.md); este arquivo ensina a correção.

## Retenção de logs

`CUS-RET-01`. Log group sem `retention_in_days` guarda tudo para sempre, e a cobrança de armazenamento só cresce. Log group criado implicitamente (Lambda, ECS) também não tem retenção: declare o recurso no IaC. Log em DEBUG em produção aumenta a ingestão, que é a parte mais cara: mantenha INFO e suba o nível só durante a investigação.

```hcl
# Antes: sem retenção, os logs ficam para sempre
resource "aws_cloudwatch_log_group" "app" {
  name = "/ecs/pedidos"
}

# Depois: retenção por ambiente (valor maior só quando a norma exigir)
resource "aws_cloudwatch_log_group" "app" {
  name              = "/ecs/pedidos"
  retention_in_days = var.ambiente == "prod" ? 90 : 14
  tags              = local.tags_custo
}
```

## Lifecycle de S3 e ECR

`CUS-LIF-01`. Bucket de logs, temporários e artefatos precisa expirar objetos; repositório ECR acumula uma imagem por build. Bucket de dado de negócio com retenção legal declarada não entra aqui (a proteção do bucket é `AWS-S3-01`).

```hcl
# Antes: bucket de logs de acesso sem lifecycle (cresce sem limite)
resource "aws_s3_bucket" "logs" {
  bucket = "pedidos-logs-acesso"
}

# Depois: transição para classe barata e expiração
resource "aws_s3_bucket_lifecycle_configuration" "logs" {
  bucket = aws_s3_bucket.logs.id

  rule {
    id     = "expira-logs"
    status = "Enabled"
    filter {}

    transition {
      days          = 30
      storage_class = "STANDARD_IA"
    }
    expiration {
      days = 180
    }
    # Uploads multipart abandonados também geram custo
    abort_incomplete_multipart_upload {
      days_after_initiation = 7
    }
  }
}

# ECR: manter só as últimas N imagens
resource "aws_ecr_lifecycle_policy" "app" {
  repository = aws_ecr_repository.app.name
  policy = jsonencode({
    rules = [{
      rulePriority = 1
      description  = "Mantém as 20 últimas imagens"
      selection = {
        tagStatus   = "any"
        countType   = "imageCountMoreThan"
        countNumber = 20
      }
      action = { type = "expire" }
    }]
  })
}
```

## Teto de escala

`CUS-ESC-01`. Autoscaling sem teto transforma um pico (ou um loop de retry) em fatura e derruba o downstream. O teto sai da conta contra o recurso mais escasso: conexões do banco por réplica (`DAD-POL-01`), quota de API externa e bulkheads (`RES-BLK-01`). Serviço de réplicas fixas não tem autoscaling e não entra na regra.

```yaml
# Antes (HPA): maxReplicas é obrigatório, então o erro é o valor sem conta,
# copiado de outro serviço
spec:
  minReplicas: 2
  maxReplicas: 50

# Antes (KEDA ScaledObject): sem maxReplicaCount o teto implícito é 100
spec:
  minReplicaCount: 2

# Depois: teto vindo da conta (pool de 10 conexões x 8 réplicas = 80 de 100 do banco)
spec:
  minReplicas: 2
  maxReplicas: 8
```

```hcl
# Antes: alvo de autoscaling sem max_capacity coerente
# Depois: max_capacity vindo da mesma conta contra o downstream
resource "aws_appautoscaling_target" "app" {
  service_namespace  = "ecs"
  resource_id        = "service/${var.cluster}/${var.servico}"
  scalable_dimension = "ecs:service:DesiredCount"
  min_capacity       = 2
  max_capacity       = 8 # 8 réplicas x 10 conexões = 80, abaixo do limite do banco
}
```

## NAT × endpoint

`CUS-NAT-01`. Todo byte de S3 ou DynamoDB que sai de subnet privada via NAT Gateway paga processamento por GB. O gateway endpoint para esses dois serviços é gratuito. Interface endpoint (outros serviços, como SQS ou ECR) tem custo fixo por hora e por AZ: só compensa quando o volume pelo NAT é maior que esse custo (veja a seção de custos de rede em [cost.md](cost.md)).

```hcl
# Antes: S3 e DynamoDB saem pela rota do NAT
# Depois: gateway endpoint gratuito, anexado às route tables privadas
resource "aws_vpc_endpoint" "s3" {
  vpc_id            = aws_vpc.principal.id
  service_name      = "com.amazonaws.${var.regiao}.s3"
  vpc_endpoint_type = "Gateway"
  route_table_ids   = aws_route_table.privadas[*].id
}

resource "aws_vpc_endpoint" "dynamodb" {
  vpc_id            = aws_vpc.principal.id
  service_name      = "com.amazonaws.${var.regiao}.dynamodb"
  vpc_endpoint_type = "Gateway"
  route_table_ids   = aws_route_table.privadas[*].id
}
```

## Right-sizing

`CUS-RSZ-01`. `requests` de CPU e memória definem a reserva paga no nó. Dimensione pelo p95 medido mais uma margem (por exemplo 20%), com Container Insights ou Prometheus, e revise depois de um ensaio de carga (`CRG-GER-01` e `CRG-PCT-01` dizem como medir). A coerência entre `requests`, `limits` e a memória da JVM é `JVM-RES-01`. Serviço novo pode começar com valor declarado, desde que a revisão fique marcada.

```yaml
# Antes: valor "de segurança" sem medição
resources:
  requests:
    cpu: "2"
    memory: 4Gi

# Depois: p95 medido em 14 dias (CPU 350m, memória 900Mi) + 20% de margem
resources:
  requests:
    cpu: 420m      # p95 350m x 1,2
    memory: 1080Mi # p95 900Mi x 1,2
```

## Volumes gp3

`CUS-EBS-01`. `gp3` custa menos que `gp2` por GB e permite IOPS e throughput independentes do tamanho. A migração é online (seção de block storage em [cost.md](cost.md)).

```hcl
# Antes
resource "aws_ebs_volume" "dados" {
  availability_zone = var.az
  size              = 100
  type              = "gp2"
}

# Depois
resource "aws_ebs_volume" "dados" {
  availability_zone = var.az
  size              = 100
  type              = "gp3"
}
```

## Ambientes não produtivos

`CUS-NPR-01`. `dev` e `hml` ligados 24x7 pagam horas sem uso. Desligue ou escale a zero fora do expediente (EventBridge Scheduler, KEDA cron) ou use ambiente efêmero por PR. Receita pronta de parada agendada: seção de automação e governança em [cost.md](cost.md).

## Graviton / ARM64

Recomendação sem regra (não é verificável só pelo diff): instâncias Graviton e imagens `linux/arm64` custam menos por unidade de desempenho. Antes de adotar: gerar imagem multi-arch (`docker buildx`), conferir dependências nativas (JNI, bibliotecas com binário) e comparar o p95 em ensaio. Para Lambda, veja [cost.md](cost.md).

## Como medir

- Custo por serviço e ambiente no Cost Explorer filtrado por tag de alocação (`AWS-TAG-01`).
- Budget com alerta por conta e por tag, para o desvio aparecer antes da fatura.
- Custo por requisição (gasto do serviço dividido pelo volume do período): se o custo sobe sem o volume, há desperdício.
- Bytes processados pelo NAT Gateway antes e depois do endpoint.
- Comparação do p95 de uso com os `requests` para o right-sizing.

Compra de savings plan, reserva e política de spot da conta são decisões financeiras fora do diff do serviço: [cost.md](cost.md).

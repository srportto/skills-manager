# Detecção de stack e seleção de regras

Leia este arquivo ao decidir quais ADRs gerar para um projeto alvo e quais regras entram em cada uma.

## Fontes lidas no projeto alvo

| Fonte | O que extrair |
|---|---|
| `pom.xml` / `build.gradle(.kts)` | dependências (`groupId:artifactId`), perfis (`integracao`, `carga`), plugins |
| `src/main/resources/application*.yml` / `.properties` | broker, datasource, cache, health groups |
| `Dockerfile`, `k8s/`, `helm/`, manifests, task definition ECS | runtime em container, probes, flags da JVM |
| `infra/`, `*.tf`, `template.yaml`, CDK | recursos AWS (SQS, SNS, DynamoDB, log groups, API Gateway, load balancer) |
| `docs/adr/` | ADRs existentes (maior número, ajustes já registrados) |

Não presuma tecnologia que não aparece nas fontes; na dúvida, registre a hipótese no Contexto da ADR.

## Gatilho por ADR

| ADR | Gerada quando | Sinais típicos |
|---|---|---|
| 01 `QCJ`, 03 `EST`, 12 `OBS`, 13 `SEG`, 14 `TST` | sempre (projeto Java) | — |
| 02 `CFG` | sempre | `application*.yml`, `spring-cloud-aws-starter-parameter-store` |
| 04 `ERR` | web **ou** mensageria | `spring-boot-starter-web`/`webmvc`/`webflux`; dependências de mensageria |
| 05 `MSG` | mensageria | `spring-kafka`, `kafka-clients`, `spring-cloud-aws-starter-sqs`/`sns`, `software.amazon.awssdk:sqs`/`sns`, `aws_sns_topic`/`aws_sns_topic_subscription` no IaC |
| 06 `CCH` | cache | `spring-boot-starter-data-redis`, `spring-boot-starter-cache`, Caffeine |
| 07 `RES` | dependência remota, fila ou executor | cliente HTTP, `resilience4j`, `@Async`, broker |
| 08 `CON` | concorrência explícita | `ExecutorService`, `@Async`, `CompletableFuture`, virtual threads habilitadas |
| 09 `JVM` | container | `Dockerfile`, manifests Kubernetes, task definition ECS |
| 10 `DAD` | persistência | `spring-boot-starter-data-jpa`, `jdbc`, driver PostgreSQL/MySQL, `software.amazon.awssdk:dynamodb`/`dynamodb-enhanced`, `aws_dynamodb_table` no IaC |
| 11 `AWS`, 16 `CUS` | AWS | SDK AWS, Spring Cloud AWS, IaC AWS |
| 15 `CRG` | serviço exposto | web ou consumidor de mensageria |

ADR sem gatilho entra no índice como **não aplicável**, com o motivo ("sem dependência de cache").

## Filtro de regras dentro da ADR

Dentro de uma ADR aplicável, a regra entra só se a tecnologia dela existe no alvo:

| Área da regra | Exige |
|---|---|
| `MSG-SQS-*` | SQS |
| `MSG-KAF-*` | Kafka |
| `MSG-SNS-*` | SNS: `aws_sns_topic`, `aws_sns_topic_subscription` no IaC ou `SnsClient`/`SnsTemplate` no código (consumidor que só tem a assinatura também conta) |
| `MSG-SNS-01` a `MSG-SNS-04` | assinatura SQS em tópico SNS (`aws_sns_topic_subscription` com `protocol = "sqs"`) no IaC do repositório |
| `MSG-SNS-05` | tópico SNS FIFO (`fifo_topic = true`, nome `.fifo`) |
| `MSG-ACK-*`, `MSG-VOO-*`, `MSG-DSC-*`, `MSG-RPL-*`, `ERR-MSG-*` | qualquer broker consumido pela aplicação |
| `MSG-OUT-*` | broker publicado pela aplicação **e** banco |
| `RES-EVL-*` | stack reativa (WebFlux, Reactor) |
| `RES-QTA-*` | limitador distribuído (Redis/Valkey) |
| `CON-VTH-*` | virtual threads habilitadas (`spring.threads.virtual.enabled`, `Executors.newVirtualThreadPerTaskExecutor`) |
| `ERR-HTTP-*`, `ERR-VAL-*`, `EST-DTO-01`, `RES-PAG-*` | camada web |
| `EST-DTO-02` | camada web **e** persistência JPA |
| `EST-TRX-*` | persistência transacional (JPA/JDBC com `@Transactional`) |
| `TST-INT-*` | banco ou broker |
| `TST-MCK-*` | `spring-boot-starter-test` |
| `CCH-*` | cache |
| `DAD-*` | persistência relacional (exceto `DAD-DDB-*`) |
| `DAD-DDB-*` | DynamoDB: `software.amazon.awssdk:dynamodb`/`dynamodb-enhanced` no build, `DynamoDbClient`/`DynamoDbEnhancedClient` no código ou `aws_dynamodb_table` no IaC |
| `DAD-DDB-07` | `aws_dynamodb_table` no IaC do repositório |
| `DAD-IDX-*`, `DAD-MIG-*` | persistência relacional **e** migrations versionadas |
| `SEG-COR-*`, `SEG-CSR-*`, `SEG-HDR-*`, `SEG-ACL-*` | camada web |
| `SEG-JWT-*` | JWT |
| `SEG-SEN-*` | armazenamento de senha |
| `OBS-MET-*`, `OBS-ALR-*`, `OBS-CRD-*` | métricas (Micrometer/Actuator) |
| `OBS-TRC-*` | chamada ou mensagem entre serviços |
| `JVM-*` | container |
| `JVM-SHD-*`, `JVM-PRB-03`, `JVM-RES-*`, `JVM-TAG-*` | manifests Kubernetes; só `Dockerfile` não basta |
| `JVM-PRB-01`, `JVM-PRB-02` | manifests Kubernetes ou health checks do Actuator (grupos `liveness`/`readiness`) |
| `JVM-GC-*`, `JVM-OOM-*`, `JVM-SIG-*` | `Dockerfile` ou manifest de deploy (Kubernetes ou task definition ECS) |
| `JVM-CPU-*`, `JVM-STA-*` | manifest Kubernetes ou task definition ECS (`aws_ecs_task_definition`, `taskdef.json`); só `Dockerfile` não basta |
| `AWS-*` | AWS |
| `AWS-NET-*` | API Gateway (`aws_api_gateway_*`, `aws_apigatewayv2_*`) ou load balancer (`aws_lb`, `aws_lb_target_group`) no IaC do repositório |
| `AWS-NET-03`, `AWS-NET-06` | API Gateway (`aws_api_gateway_*`, `aws_apigatewayv2_*`) no IaC do repositório |
| `AWS-OWN-*` | SQS: `aws_sqs_queue` no IaC ou fila SQS consumida pela aplicação |
| `CFG-PRF-*` | manifest de deploy ou `spring.profiles.default` |
| `CFG-IMP-*` | `spring.config.import` remoto ou starter Spring Cloud AWS (Parameter Store/Secrets Manager) |
| `CFG-ACT-*` | Actuator |
| `CRG-*` | serviço exposto (web ou consumidor de mensageria) |
| `CRG-REG-*` | módulo ou perfil de carga versionado no repositório |
| `CUS-*` | IaC AWS (Terraform, CloudFormation) ou manifests no repositório |
| `CUS-RET-*` | log group no IaC |
| `CUS-LIF-*` | S3 ou ECR no IaC |
| `CUS-NAT-*` | VPC ou NAT no IaC |
| `CUS-ESC-*`, `CUS-RSZ-*` | autoscaling ou manifests Kubernetes |
| `CUS-EBS-*` | volume EBS no IaC |
| `CUS-NPR-*` | mais de um ambiente no IaC |
| `AWS-S3-*` | S3 |
| demais (ex.: `ERR-CAT-*`, `ERR-EXC-*`, `QCJ-*`, `TST-EVD-*`) | sempre que a ADR for aplicável |

## Regras disponíveis

Colete as regras das tabelas "Regras verificáveis" das skills do catálogo (fonte: `skills/<skill>/references/`;
instalado: `.claude/skills/<skill>/references/`). O registro é `revisao-de-codigo-java`
(`checklist-*.md`); as skills donas só citam os IDs. Prefixo sem nenhuma regra definida = ADR **pendente no catálogo**: não gere a ADR e
registre no índice; nunca escreva regra que não exista no registro.

## Conformidade atual

Para cada regra incluída, procure o sinal de "Como detectar" no código e na IaC do alvo e liste os
**indícios** com `arquivo:linha`, descartando o que casa com "Não é violação". Indício não é veredicto: a seção
termina remetendo ao `java-revisor` (modo `auditoria`).

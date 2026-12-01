# mensageria-sns Specification

## Purpose
Mensageria SNS (`MSG-SNS`): publicação e fan-out SNS → SQS em `mensageria-sqs-kafka/references/sns-fanout.md` (DLQ da assinatura, policy da fila, filtro, envelope, FIFO, dono da infraestrutura) e as regras `MSG-SNS` em `checklist-mensageria.md`.

## Requirements
### Requirement: Mecanismo de publicação e fan-out SNS
A skill `mensageria-sqs-kafka` SHALL ter a reference `sns-fanout.md` com: publicação em tópico SNS por porta de saída
e relay da outbox, atributos de mensagem, assinatura SQS com DLQ própria, policy da fila restrita ao tópico,
`filter_policy`, `raw_message_delivery`, tópico FIFO com `MessageGroupId` e deduplicação, idempotência do consumidor
e dono da infraestrutura (consumidor declara fila, DLQ, assinatura e policy). A reference MUST NOT repetir o conteúdo
de `sqs-dlq-redrive.md` nem de `idempotencia-outbox-replay-java.md`: linka.

#### Scenario: Pedido de fan-out
- **WHEN** alguém pede "publique o evento PedidoCriado para três serviços via SNS"
- **THEN** a resposta usa um tópico com uma fila por consumidor, cada assinatura com DLQ própria, policy da fila
  restrita ao ARN do tópico e infraestrutura da fila no repositório de cada consumidor

### Requirement: Regras de SNS (MSG-SNS)
O registro SHALL definir em `revisao-de-codigo-java/references/checklist-mensageria.md` as regras abaixo, com skill
dona `mensageria-sqs-kafka`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `MSG-SNS-01` | Assinatura SQS de tópico SNS tem DLQ própria (`redrive_policy`) | Crítico | não |
| `MSG-SNS-02` | Policy da fila aceita `sns:SendMessage` só do tópico assinado (`aws:SourceArn`) | Importante | não |
| `MSG-SNS-03` | Filtro por `filter_policy` na assinatura em vez de descarte no consumidor | Importante | sim |
| `MSG-SNS-04` | Formato entregue coerente com a desserialização (`raw_message_delivery` ou desembrulho explícito) | Importante | não |
| `MSG-SNS-05` | Tópico FIFO com `MessageGroupId` = id de negócio e deduplicação definida | Importante | sim |
| `MSG-SNS-06` | Fila, DLQ, assinatura e policy no repositório do consumidor | Importante | sim |

#### Scenario: Assinatura sem DLQ
- **WHEN** o Terraform cria `aws_sns_topic_subscription` com `protocol = "sqs"` sem `redrive_policy`
- **THEN** o `java-revisor` reporta Crítico citando `MSG-SNS-01`

#### Scenario: Policy da fila aberta
- **WHEN** a `aws_sqs_queue_policy` libera `sns.amazonaws.com` sem condição `aws:SourceArn`
- **THEN** o achado é Importante citando `MSG-SNS-02`

#### Scenario: Consumidor que processa todos os tipos
- **WHEN** a assinatura não tem `filter_policy` e o consumidor processa todos os tipos publicados no tópico
- **THEN** não há achado `MSG-SNS-03`

### Requirement: Filtro de SNS na geração de ADRs
`adr-padroes-java/references/deteccao-stack.md` SHALL detectar SNS também por `aws_sns_topic`,
`aws_sns_topic_subscription` ou `SnsClient`, e declarar que `MSG-SNS-05` exige tópico FIFO.

#### Scenario: Serviço só com Kafka
- **WHEN** o `arquiteto-sistemas` (variante `padroes`) gera ADRs para serviço com Kafka e sem SNS
- **THEN** a ADR de mensageria não cita nenhum ID `MSG-SNS` com número (curinga `MSG-SNS-*` permitido)

#### Scenario: Consumidor de fan-out padrão
- **WHEN** as ADRs são geradas para serviço com Terraform de fila SQS assinada em tópico SNS standard
- **THEN** a ADR de mensageria inclui `MSG-SNS-01` e `MSG-SQS-01` e não cita `MSG-SNS-05` pelo ID exato

### Requirement: Registro MSG-SNS garantido pela validação
`RegrasVerificaveisTest` SHALL exigir a definição dos 6 IDs `MSG-SNS`.

#### Scenario: ID removido
- **WHEN** a linha de `MSG-SNS-01` é apagada
- **THEN** `mvn -f validation/java/pom.xml verify` falha apontando o ID ausente

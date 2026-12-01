# SNS: publicação e fan-out para SQS

Leia este arquivo ao publicar evento em tópico SNS ou ao consumir uma fila SQS assinada num tópico (fan-out): assinatura, DLQ da assinatura, policy da fila, filtro, formato entregue, tópico FIFO e quem declara cada recurso.

As regras `MSG-SNS-*` são definidas em [checklist-mensageria](../../revisao-de-codigo-java/references/checklist-mensageria.md); este arquivo ensina a correção. A fila do consumidor segue as regras de SQS de sempre (DLQ da fila, visibility, em voo): [sqs-dlq-redrive.md](sqs-dlq-redrive.md). Idempotência e outbox: [idempotencia-outbox-replay-java.md](idempotencia-outbox-replay-java.md). Nada disso é repetido aqui.

## Forma do fan-out

Um tópico por tipo de fato publicado pelo produtor; **uma fila por consumidor**, cada uma assinada no tópico. Cada
consumidor tem sua fila, sua DLQ e seu ritmo: um consumidor lento ou fora do ar não afeta os outros.

```mermaid
flowchart LR
    R[Relay da outbox<br/>pedidos] --> T[(SNS pedido-eventos)]
    T -->|assinatura + DLQ da assinatura| F1[(SQS faturamento-pedidos)]
    T -->|assinatura + DLQ da assinatura| F2[(SQS estoque-pedidos)]
    T -->|assinatura + DLQ da assinatura| F3[(SQS notificacao-pedidos)]
```

## Publicação

O domínio não conhece SNS: o caso de uso grava o efeito e o evento na outbox na mesma transação (`MSG-OUT-01`), e o
relay chama uma `port/out` cujo adapter em `infrastructure/messaging/` publica no tópico. Publicar direto no
`@Transactional` perde ou duplica o evento numa falha entre commit e publish.

- **Atributo de mensagem com o tipo do evento** (`tipoEvento`): é o que a `filter_policy` do consumidor usa.
- **Limite de 256 KB** por mensagem (corpo + atributos). Evento maior: grave o payload no S3 e publique a
  referência (claim-check); evento de domínio costuma caber se carregar ids, não o agregado inteiro.

```java
// ANTES: caso de uso publica direto no SNS, dentro da transação e sem tipo do evento
@Transactional
public void criar(Pedido pedido) {
    repositorio.salvar(pedido);
    sns.publish(r -> r.topicArn(topicoArn).message(json.escrever(pedido))); // commit pode falhar depois do publish
}
```

```java
// DEPOIS: adapter da port/out chamado pelo relay da outbox (AWS SDK v2)
public final class PedidoEventoSnsPublisher implements PublicadorEventoPedido {

    private final SnsClient sns;
    private final String topicoArn;

    public PedidoEventoSnsPublisher(SnsClient sns, String topicoArn) {
        this.sns = sns;
        this.topicoArn = topicoArn;
    }

    @Override
    public void publicar(EventoOutbox evento) {
        sns.publish(r -> r.topicArn(topicoArn)
                .message(evento.payload()) // JSON pequeno: ids e campos do fato, não o agregado inteiro
                .messageAttributes(Map.of("tipoEvento", MessageAttributeValue.builder()
                        .dataType("String").stringValue(evento.tipo()).build())));
    }
}
```

Com Spring Cloud AWS, `SnsTemplate` faz o mesmo papel no adapter; a regra (publicar pelo relay, com o tipo em
atributo) não muda.

## Assinatura com DLQ própria

`MSG-SNS-01`. A DLQ da fila (`MSG-SQS-01`) cobre falha **no consumidor**. A falha **de entrega do SNS para a fila**
(policy errada, chave KMS sem permissão, fila apagada) é outro ponto de perda: sem `redrive_policy` na assinatura, o
SNS descarta a mensagem depois dos retries dele, sem rastro. A DLQ da assinatura é uma fila SQS comum (FIFO se o
tópico for FIFO) e também precisa de policy que aceite o tópico.

```hcl
# Antes: assinatura sem DLQ - falha de entrega some em silêncio
resource "aws_sns_topic_subscription" "faturamento" {
  topic_arn = data.aws_sns_topic.pedido_eventos.arn
  protocol  = "sqs"
  endpoint  = aws_sqs_queue.faturamento_pedidos.arn
}

# Depois: DLQ da assinatura, filtro e entrega crua
resource "aws_sqs_queue" "faturamento_pedidos_assinatura_dlq" {
  name                      = "faturamento-pedidos-assinatura-dlq"
  message_retention_seconds = 1209600 # 14 dias para investigar
}

resource "aws_sns_topic_subscription" "faturamento" {
  topic_arn            = data.aws_sns_topic.pedido_eventos.arn
  protocol             = "sqs"
  endpoint             = aws_sqs_queue.faturamento_pedidos.arn
  raw_message_delivery = true # MSG-SNS-04
  filter_policy_scope  = "MessageAttributes"
  filter_policy        = jsonencode({ tipoEvento = ["PedidoCriado", "PedidoCancelado"] }) # MSG-SNS-03
  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.faturamento_pedidos_assinatura_dlq.arn # MSG-SNS-01
  })
}
```

Alarme na profundidade da DLQ da assinatura: mensagem ali quase sempre é configuração quebrada, não dado ruim.

## Policy da fila restrita ao tópico

`MSG-SNS-02`. A fila só aceita `sqs:SendMessage` do serviço SNS **vindo do tópico assinado**. Principal
`sns.amazonaws.com` sem condição deixa qualquer tópico de qualquer conta escrever na fila; `Principal: "*"` é pior.
A mesma policy vale para a DLQ da assinatura.

```hcl
# Antes: qualquer tópico SNS pode escrever na fila
data "aws_iam_policy_document" "fila_faturamento" {
  statement {
    actions   = ["sqs:SendMessage"]
    resources = [aws_sqs_queue.faturamento_pedidos.arn]
    principals {
      type        = "Service"
      identifiers = ["sns.amazonaws.com"]
    }
  }
}

# Depois: só o tópico assinado
data "aws_iam_policy_document" "fila_faturamento" {
  statement {
    actions   = ["sqs:SendMessage"]
    resources = [aws_sqs_queue.faturamento_pedidos.arn]
    principals {
      type        = "Service"
      identifiers = ["sns.amazonaws.com"]
    }
    condition {
      test     = "ArnEquals"
      variable = "aws:SourceArn"
      values   = [data.aws_sns_topic.pedido_eventos.arn]
    }
  }
}

resource "aws_sqs_queue_policy" "faturamento_pedidos" {
  queue_url = aws_sqs_queue.faturamento_pedidos.id
  policy    = data.aws_iam_policy_document.fila_faturamento.json
}
```

Fila e tópico com KMS gerenciado pelo cliente: a key policy precisa liberar `kms:GenerateDataKey`/`kms:Decrypt`
para `sns.amazonaws.com`; sem isso a entrega falha e cai na DLQ da assinatura.

## Filtro na assinatura

`MSG-SNS-03`. Se o consumidor só trata alguns tipos, filtre na assinatura (`filter_policy`, escopo
`MessageAttributes` ou `MessageBody`). Receber tudo e confirmar sem processar os tipos ignorados paga entrega,
recebimento e processamento à toa e esconde descarte no código. Consumidor que processa **todos** os tipos do
tópico não precisa de filtro. Mensagem que chega e não pode ser tratada continua indo para a quarentena
(`MSG-DSC-01`), não para um `if` que confirma.

## Formato entregue: envelope ou mensagem crua

`MSG-SNS-04`. Sem `raw_message_delivery` (default `false`), o SNS entrega na fila um **envelope JSON** (`Type`,
`MessageId`, `TopicArn`, `Message` como string, `MessageAttributes`, `Timestamp`); o evento está dentro de
`Message`. Desserializar o corpo direto no evento de domínio falha ou, pior, produz objeto vazio.

Escolha um dos dois e deixe coerente:

- **`raw_message_delivery = true`** (preferível): o corpo na fila é o `Message` publicado, e os atributos SNS chegam
  como atributos SQS. O listener desserializa o corpo direto.
- **Envelope**: um adapter dedicado desembrulha (`Message`, `MessageAttributes`) antes de chamar a `port/in`. Com
  Spring Cloud AWS, `@SnsNotificationMessage` no parâmetro do `@SqsListener` faz esse desembrulho.

```java
// ANTES: assinatura sem raw_message_delivery e listener lendo o envelope como se fosse o evento
@SqsListener("${filas.faturamento-pedidos}")
void receber(PedidoCriado evento) { // campos nulos: o JSON é o envelope SNS
    faturarPedido.executar(evento);
}

// DEPOIS (raw_message_delivery = true na assinatura): corpo = evento publicado
@SqsListener("${filas.faturamento-pedidos}")
void receber(PedidoCriado evento) {
    faturarPedido.executar(evento); // decisão de erro e ack seguem o ponto central (ERR-MSG-01)
}
```

## Tópico FIFO

`MSG-SNS-05`. Só quando o contrato declara ordem. Tópico `.fifo` entrega só para fila `.fifo` (e a DLQ da
assinatura também é `.fifo`).

- `MessageGroupId` = id de negócio cuja ordem importa (pedido, conta). Constante serializa tudo num grupo; aleatório
  não ordena nada.
- Deduplicação definida: `MessageDeduplicationId` = id do evento da outbox, ou `content_based_deduplication = true`
  no tópico quando o corpo identifica o evento. A janela de deduplicação é de 5 minutos; o consumidor continua
  idempotente.

```java
// ANTES: grupo constante e sem deduplicação
sns.publish(r -> r.topicArn(topicoFifoArn).message(payload).messageGroupId("pedidos"));

// DEPOIS: ordem por pedido e deduplicação pelo id do evento da outbox
sns.publish(r -> r.topicArn(topicoFifoArn).message(evento.payload())
        .messageGroupId(evento.pedidoId().toString())
        .messageDeduplicationId(evento.id().toString()));
```

## Quem declara cada recurso

`MSG-SNS-06`. Quem precisa da fila é quem responde por ela.

| Repositório | Declara |
|---|---|
| Produtor | Tópico, policy do tópico (quem publica; `sns:Subscribe` para as contas consumidoras), saída com o ARN do tópico (output, parâmetro SSM) |
| Cada consumidor | Fila, DLQ da fila, DLQ da assinatura, assinatura (filtro, `raw_message_delivery`, `redrive_policy`) e policy das filas |

O consumidor lê o ARN do tópico (`data "aws_sns_topic"` ou parâmetro publicado pelo produtor); o produtor não cria
fila nem assinatura de outro serviço. Plataforma central de mensageria com dono e processo documentados é a exceção.

## Idempotência do consumidor

SNS também entrega **at-least-once**: a mesma mensagem pode chegar duas vezes na fila, e o relay da outbox republica
em falha. O consumidor deduplica pela restrição única na transação do efeito, usando o id do evento publicado (não o
`MessageId` do SQS, que muda a cada entrega). Mecanismo: [idempotencia-outbox-replay-java.md](idempotencia-outbox-replay-java.md).

## Prova local (Floci)

Floci na porta 4566 com credenciais `test`/`test`, como em [sqs-dlq-redrive.md](sqs-dlq-redrive.md). A prova local
cobre criação, assinatura, publicação e entrega; filtro e FIFO têm prova por `terraform plan` e teste em conta de
homologação quando o emulador não cobrir.

```bash
E=http://localhost:4566
TOPICO=$(aws --endpoint-url=$E sns create-topic --name pedido-eventos --query TopicArn --output text)
aws --endpoint-url=$E sqs create-queue --queue-name faturamento-pedidos-assinatura-dlq
aws --endpoint-url=$E sqs create-queue --queue-name faturamento-pedidos   # com RedrivePolicy, ver sqs-dlq-redrive.md
ARN_FILA=$(aws --endpoint-url=$E sqs get-queue-attributes \
  --queue-url $E/000000000000/faturamento-pedidos \
  --attribute-names QueueArn --query 'Attributes.QueueArn' --output text)
ARN_DLQ_ASSINATURA=$(aws --endpoint-url=$E sqs get-queue-attributes \
  --queue-url $E/000000000000/faturamento-pedidos-assinatura-dlq \
  --attribute-names QueueArn --query 'Attributes.QueueArn' --output text)
aws --endpoint-url=$E sns subscribe --topic-arn $TOPICO --protocol sqs --notification-endpoint $ARN_FILA \
  --attributes "{\"RawMessageDelivery\":\"true\",\"RedrivePolicy\":\"{\\\"deadLetterTargetArn\\\":\\\"$ARN_DLQ_ASSINATURA\\\"}\"}"
aws --endpoint-url=$E sns publish --topic-arn $TOPICO --message '{"pedidoId":"42"}' \
  --message-attributes '{"tipoEvento":{"DataType":"String","StringValue":"PedidoCriado"}}'
aws --endpoint-url=$E sqs receive-message --queue-url $E/000000000000/faturamento-pedidos --wait-time-seconds 5
```

Em teste de integração, o mesmo roteiro com `FlociContainer` (Testcontainers), `SnsClient` e `SqsClient` apontados
para `FLOCI.getEndpoint()`, como em
[ConsumidorSqsLimitadoExternoIT](../../../examples/java/integracao/src/test/java/br/com/srportto/exemplos/ConsumidorSqsLimitadoExternoIT.java):

```java
// IT: publicar no tópico e ler o evento cru na fila assinada
String topico = sns.createTopic(r -> r.name("pedido-eventos")).topicArn();
sns.subscribe(r -> r.topicArn(topico).protocol("sqs").endpoint(arnFila).attributes(Map.of(
        "RawMessageDelivery", "true",
        "RedrivePolicy", "{\"deadLetterTargetArn\":\"" + arnDlqAssinatura + "\"}")));
sns.publish(r -> r.topicArn(topico).message("{\"pedidoId\":\"42\"}"));

var recebidas = sqs.receiveMessage(r -> r.queueUrl(urlFila).waitTimeSeconds(5)).messages();
assertEquals("{\"pedidoId\":\"42\"}", recebidas.getFirst().body()); // corpo cru, sem envelope (MSG-SNS-04)
```

Quota de publish por conta e região e throughput somado entre produtores: tema de `cloud-architect`.

Fontes: [SNS → SQS](https://docs.aws.amazon.com/sns/latest/dg/subscribe-sqs-queue-to-sns-topic.html),
[DLQ de assinatura](https://docs.aws.amazon.com/sns/latest/dg/sns-dead-letter-queues.html),
[raw message delivery](https://docs.aws.amazon.com/sns/latest/dg/sns-large-payload-raw-message-delivery.html),
[filter policy](https://docs.aws.amazon.com/sns/latest/dg/sns-message-filtering.html),
[SNS FIFO](https://docs.aws.amazon.com/sns/latest/dg/sns-fifo-topics.html).

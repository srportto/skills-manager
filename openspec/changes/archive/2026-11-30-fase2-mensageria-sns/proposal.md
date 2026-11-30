## Why

A ADR 05 (Mensageria) declara SNS como tecnologia coberta e o filtro de `adr-padroes-java` já reserva a área
`MSG-SNS-*`, mas o catálogo não tem nenhuma regra `MSG-SNS` nem mecanismo de SNS: `mensageria-sqs-kafka` só cita
"fan-out via SNS" na tabela de escolha de broker. Um serviço que publica em SNS ou consome uma fila assinada num
tópico passa no code review sem cobrança de DLQ da assinatura, permissão da fila, filtro, formato do envelope,
ordem em FIFO e dono da infraestrutura. Quarta change da fase 2.

## What Changes

- **Reference nova `mensageria-sqs-kafka/references/sns-fanout.md`**: publicação em tópico SNS (porta de saída,
  outbox, atributos de mensagem), fan-out SNS → SQS (assinatura com `redrive_policy`, policy da fila restrita ao
  tópico, `filter_policy`, `raw_message_delivery`), tópico FIFO (`MessageGroupId`, deduplicação), idempotência do
  consumidor e dono da infraestrutura (fila, DLQ, assinatura e policy no repositório do consumidor). Antes/depois em
  Terraform e Java, e prova local com Floci. Linkada no `SKILL.md` com "quando ler".
- **6 regras verificáveis `MSG-SNS`** no `checklist-mensageria.md` de `revisao-de-codigo-java`.
- **`adr-padroes-java`**: detecção de SNS também por `aws_sns_topic`/`aws_sns_topic_subscription` no IaC (consumidor
  que só tem a assinatura).
- **Agents**: `java-revisor`, `arquiteto-sistemas` e `arquiteto-cloud` apontam a reference ou o checklist onde o
  assunto já é tratado.
- **Validação**: `RegrasVerificaveisTest` exige os 6 IDs `MSG-SNS`.

## Capabilities

### New Capabilities
- `mensageria-sns`: mecanismo de publicação e fan-out SNS e regras `MSG-SNS`.

### Modified Capabilities
<!-- Nenhuma. -->

## Impact

- **Skills**: `mensageria-sqs-kafka` (reference nova, `SKILL.md`, tabela de escolha de broker), `revisao-de-codigo-java`
  (`checklist-mensageria.md`), `adr-padroes-java` (`deteccao-stack.md`).
- **Agents**: `java-revisor`, `arquiteto-sistemas`, `arquiteto-cloud`.
- **Comandos**: nenhum.
- **Validação**: `RegrasVerificaveisTest`.
- **Evals**: `mensageria-sqs-kafka`, `revisao-de-codigo-java`, `adr-padroes-java`; `/exj:av` em Sonnet 5.5 medium.
- **Fora do escopo**: variante SNS em `criar-aplicacao-java` e exemplo executável em `examples/java` (change própria
  se houver demanda); EventBridge; SNS para SMS/e-mail/push; DynamoDB e AWS de rede (próximas changes);
  `terraform-engineer` (auxiliar, sem mudança).

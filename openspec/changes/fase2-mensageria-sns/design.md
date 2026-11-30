## Context

Fase 2, change 4: lacuna SNS. `mensageria-sqs-kafka` cobre SQS (DLQ, visibility, em voo), Kafka, outbox/inbox e
replay; SNS aparece só como "fan-out via SNS" em `escolha-broker.md` e como destino de outbox num diagrama.
`arquitetura-limpa-java` já posiciona o publicador SNS como driven adapter em `infrastructure/messaging/`.
`adr-padroes-java` lista SNS como gatilho da ADR 05 e reserva `MSG-SNS-*` no filtro, sem regras. As regras gerais
(`MSG-ACK-01`, `MSG-DSC-01`, `MSG-OUT-01`, `MSG-SQS-01`, `ERR-MSG-01`) já valem para o consumidor da fila assinada e
para o publicador: as regras novas cobrem só o que é próprio de SNS.

## Goals / Non-Goals

**Goals:**
- Reference curta e acionável de SNS para serviço Java hexagonal (publicador e consumidor de fan-out).
- 6 regras `MSG-SNS` sem repetir as regras gerais de mensageria.

**Non-Goals:**
- Variante SNS no gerador de aplicação e exemplo executável: change própria.
- EventBridge, SNS para SMS/e-mail/push mobile.
- Limites de throughput de conta (quota de publish): tema de `cloud-architect`, linkado.

## Decisions

### D1 — Reference nova `sns-fanout.md` em `mensageria-sqs-kafka`
SNS é a outra metade do par SQS e a skill já é dona de mensageria; uma skill nova só para SNS duplicaria ack,
DLQ e idempotência. `SKILL.md` ganha a linha no guia de references ("quando ler") e `escolha-broker.md` linka a
reference na linha de fan-out.
- *Alternativa:* seção em `sqs-dlq-redrive.md` — descartada: mistura publicador e assinatura com o ciclo da fila.

| Seção | Conteúdo | Regra |
|---|---|---|
| Publicação | porta de saída, adapter com `SnsClient`/`SnsTemplate`, atributos de mensagem (tipo do evento), publicação pelo relay da outbox (`MSG-OUT-01`), limite de 256 KB e claim-check | — |
| Assinatura SQS | `aws_sns_topic_subscription` com `redrive_policy` para DLQ própria | `MSG-SNS-01` |
| Policy da fila | `aws_sqs_queue_policy` com `sns.amazonaws.com` e condição `aws:SourceArn` = ARN do tópico | `MSG-SNS-02` |
| Filtro | `filter_policy` (escopo `MessageAttributes` ou `MessageBody`) em vez de descartar no consumidor | `MSG-SNS-03` |
| Envelope | `raw_message_delivery = true`, ou desembrulho explícito do envelope SNS, coerente com a desserialização | `MSG-SNS-04` |
| FIFO | tópico e fila `.fifo`, `MessageGroupId` = id de negócio da ordem, deduplicação por id ou content-based | `MSG-SNS-05` |
| Dono da infraestrutura | produtor: tópico e policy de publish; consumidor: fila, DLQ, assinatura e policy da fila | `MSG-SNS-06` |
| Idempotência | entrega at-least-once também no SNS; inbox/restrição única (linka `idempotencia-outbox-replay-java.md`) | — |
| Prova local | Floci: criar tópico, fila, DLQ, assinatura; publicar e ler da fila (IT com Testcontainers) | — |

### D2 — Registro `MSG-SNS`

| ID | Regra | Sev. | Ajust. | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|
| `MSG-SNS-01` | Assinatura SQS de tópico SNS tem DLQ própria (`redrive_policy` na assinatura) | Crítico | não | `aws_sns_topic_subscription` com `protocol = "sqs"` sem `redrive_policy`; `Subscribe` sem atributo `RedrivePolicy` | Assinatura de protocolo que não entrega a fila (HTTP com retry próprio documentado) | `terraform plan` com a `redrive_policy`; IT com fila sem permissão: mensagem chega à DLQ da assinatura |
| `MSG-SNS-02` | Policy da fila aceita `sns:SendMessage` só do tópico assinado (`aws:SourceArn`) | Importante | não | `aws_sqs_queue_policy` com principal `sns.amazonaws.com` sem condição `aws:SourceArn`; `Principal: "*"` | Fila consumida só dentro da conta, sem principal de serviço | `terraform plan`/Access Analyzer sem acesso amplo |
| `MSG-SNS-03` | Filtrar por `filter_policy` na assinatura em vez de receber tudo e descartar no consumidor | Importante | sim | listener que lê o tipo do evento e confirma sem processar os tipos que não interessam; assinatura sem `filter_policy` com consumidor que ignora tipos | Consumidor que processa todos os tipos publicados no tópico | `terraform plan` com a `filter_policy`; IT que publica tipo não assinado e verifica fila vazia |
| `MSG-SNS-04` | Formato entregue coerente com a desserialização: `raw_message_delivery = true` ou desembrulho explícito do envelope | Importante | não | assinatura sem `raw_message_delivery` (default `false`) e consumidor que desserializa o corpo direto no evento de domínio | Consumidor que desembrulha o envelope (`Message`, `MessageAttributes`) por um adapter dedicado | IT que publica no tópico e lê o evento na fila |
| `MSG-SNS-05` | Tópico FIFO publica com `MessageGroupId` = id de negócio da ordem e deduplicação definida | Importante | sim | `MessageGroupId` constante ou aleatório; FIFO sem `MessageDeduplicationId` nem `content_based_deduplication` | Tópico standard sem relação de ordem declarada no contrato | IT que publica eventos do mesmo agregado e verifica ordem na fila FIFO |
| `MSG-SNS-06` | Fila, DLQ, assinatura e policy da fila no repositório do consumidor; o produtor só declara o tópico | Importante | sim | IaC do produtor criando `aws_sqs_queue`/`aws_sns_topic_subscription` de outro serviço; consumidor sem a assinatura no próprio IaC | Plataforma central de mensageria com dono e processo documentados | Revisão do IaC: recursos de cada lado no repositório dono |

Justificativas: `MSG-SNS-01` é Crítico porque falha de entrega do SNS para a fila (policy, KMS, fila apagada) é
descartada após os retries do SNS — perda silenciosa, como `MSG-SQS-01`. `MSG-SNS-02` e `MSG-SNS-04` são `não`:
segurança e correção, sem escolha de projeto. `MSG-SNS-03`, `MSG-SNS-05` e `MSG-SNS-06` admitem ajuste por ADR.

### D3 — Filtro e roteamento
`deteccao-stack.md`: SNS também é detectado por `aws_sns_topic`, `aws_sns_topic_subscription` ou `SnsClient`;
`MSG-SNS-05` exige tópico FIFO; `MSG-SNS-01`..`04` exigem assinatura SQS no IaC do repositório. `checklist-mensageria.md`
ganha as linhas e o item em "Onde está o mecanismo". `java-revisor`, `arquiteto-sistemas` e `arquiteto-cloud`
apontam a reference onde mensageria AWS já é tratada; sem tabela nova.

## Risks / Trade-offs

- [Regras de IaC num checklist de código] → o filtro só ativa `MSG-SNS` com SNS no repositório.
- [Sobreposição com `MSG-SQS-01` e `MSG-DSC-01`] → a DLQ da fila continua `MSG-SQS-01`; `MSG-SNS-01` é a DLQ da
  assinatura (outro ponto de perda). `MSG-SNS-03` aponta o filtro; o descarte sem quarentena segue `MSG-DSC-01`.
- [Floci sem suporte completo a filter policy/FIFO] → a prova local cobre publicação e entrega; filtro e FIFO têm
  prova por `terraform plan` e teste em conta de homologação quando o emulador não cobrir.

## Migration Plan

1. `RegrasVerificaveisTest` com os 6 IDs — RED.
2. Reference e checklist — GREEN.
3. Filtro, roteamento, evals, `verify`, commits, `/exj:av` em Sonnet 5.5 medium.
4. Rollback: reverter os commits.

## Open Questions

- Nenhuma.

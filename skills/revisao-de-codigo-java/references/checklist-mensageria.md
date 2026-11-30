# Checklist 8.2 — Mensageria (ack/offset, DLQ, outbox, replay)

Leia este arquivo ao revisar consumidor ou produtor de SQS/Kafka: momento do ack/commit, DLQ e quarentena, trabalho em voo, chave de partição, outbox e replay. O mecanismo (como aplicar) está em [mensageria-sqs-kafka](../../mensageria-sqs-kafka/SKILL.md).

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md). `ERR-MSG-01`
mantém o prefixo `ERR` (ADR de erro nas bordas) e é revisado aqui, junto com ack e DLQ.

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `MSG-ACK-01` | Ack/commit só depois do efeito durável ou da cópia durável em quarentena — senão há perda silenciosa | DEVE | Crítico | não | `acknowledge()`/`deleteMessage`/`commitSync` antes da gravação; `enable.auto.commit=true` com processamento assíncrono; descarte sem quarentena | Mensagem confirmada após ir para DLQ/DLT durável | IT que derruba o processo entre efeito e ack e verifica reentrega sem perda |
| `MSG-SQS-01` | Toda fila SQS nasce com DLQ e `RedrivePolicy`, inclusive local (Floci) | DEVE | Crítico | não | `aws_sqs_queue` sem `redrive_policy`; `CreateQueueRequest` sem atributo `RedrivePolicy`; script local sem DLQ | A própria fila DLQ | `ConsumidorSqsLimitadoExternoIT`: mensagem que sempre falha chega à DLQ |
| `ERR-MSG-01` | Falha de consumo passa por um ponto central que decide confirmar, reentregar ou quarentenar | DEVE | Crítico | não | `try/catch` no listener que decide ack/descarte inline; classificação de erro repetida em cada listener | Listener que só delega à porta e devolve a exceção ao ponto central | IT de falha: erro permanente → quarentena; transitório → reentrega |
| `MSG-VOO-01` | Trabalho em voo é limitado e o poll é mantido (`pause`/`resume`) dentro de `max.poll.interval.ms` | DEVE | Crítico | não | `maxNumberOfMessages`/concorrência sem relação com capacidade; processamento longo dentro do poll sem `pause`; parar o poll até acabar | Consumo síncrono de baixa taxa dentro do prazo medido | `ConsumidorKafkaLimitadoExternoIT`: em voo nunca acima do limite |
| `MSG-DSC-01` | Descartar (confirmar sem destino) mensagem inválida ou não processável sem cópia durável em quarentena | NÃO DEVE | Crítico | não | `catch` que faz `ack()`/`acknowledge()`/`deleteMessage` sem enviar a DLQ/DLT ou tabela de quarentena; `ErrorHandler` que só registra e confirma | Mensagem duplicada já aplicada (idempotência) confirmada sem efeito; descarte explícito previsto no contrato do tópico | `ConsumidorSqsLimitadoExternoIT` (mensagem que sempre falha chega à DLQ) |
| `MSG-KAF-01` | Offset confirmado é só o do último registro concluído em sequência; sem auto-commit quando o processamento é assíncrono | DEVE | Crítico | não | `enable.auto.commit=true` (ou default) com handoff para executor; `commitSync`/`acknowledge()` antes do efeito; commit de offset maior que um registro pendente | Listener síncrono com `AckMode.RECORD`/`BATCH` que só retorna após o efeito | `ConsumidorKafkaLimitadoExternoIT` |
| `MSG-KAF-02` | Produtor com `acks=all` e tópico com `replication.factor=3` e `min.insync.replicas` ≥ 2 | DEVE | Crítico | não | `acks=1`/`acks=0`; `min.insync.replicas=1`; tópico criado com RF 1 no IaC ou `NewTopic` | Tópico gerenciado por outra equipe com configuração registrada como evidência; ambiente local de desenvolvimento | Configuração do tópico (`kafka-topics --describe`) e do produtor no relatório |
| `MSG-KAF-03` | Chave de partição é o id de negócio cuja ordem importa (pedido, conta, agregado) | DEVERIA | Importante | sim | `send(topico, valor)` sem chave em evento com ordem; chave aleatória (`UUID.randomUUID()`) por mensagem; chave constante (hot partition) | Evento sem relação de ordem entre mensagens, declarado no contrato do tópico | Teste de integração que publica eventos da mesma chave e verifica a ordem de consumo |
| `MSG-SQS-02` | Visibility timeout maior que o processamento típico, ou renovado (`ChangeMessageVisibility`) em processamento longo | DEVERIA | Importante; Crítico se o efeito não é idempotente | não | `VisibilityTimeout` menor que a latência medida do processamento; processamento longo sem renovação | Processamento sempre curto com margem medida; efeito idempotente com duplicata aceita e registrada | `ConsumidorSqsLimitadoExternoIT` (renova visibilidade e evita entrega duplicada) |
| `MSG-OUT-01` | Evento de domínio é gravado na outbox na mesma transação do efeito e publicado por um relay | DEVE | Crítico | não | `kafkaTemplate.send`/`sqsTemplate.send`/`publish` dentro ou logo depois de `@Transactional` que grava o efeito, sem tabela de outbox | Evento sem efeito local a proteger (comando puro repassado); publicação como único efeito da operação | `PublicadorOutboxTest` |
| `MSG-OUT-02` | Relay da outbox não segura conexão do banco durante a publicação e remove publicados após a retenção | DEVERIA | Importante | sim | publicação ao broker dentro da transação que mantém o `SELECT` aberto; outbox sem rotina de limpeza ou arquivamento | Lote pequeno com publicação fora da transação (selecionar, soltar, publicar, marcar) | `PublicadorOutboxTest` |
| `MSG-RPL-01` | Replay de DLQ/DLT só após a correção da causa, em taxa limitada, com destino saudável e idempotência | DEVERIA | Importante | não | redrive em massa (`StartMessageMoveTask` sem `MaxNumberOfMessagesPerSecond`, laço sem limite de taxa) | Reprocessamento manual unitário investigado | Prova de replay em taxa limitada (`ReplayControlado`) |

## Onde está o mecanismo

- Ack, quarentena e ponto central de erro (`MSG-ACK-01`, `MSG-DSC-01`, `ERR-MSG-01`):
  [erro-central-interceptor](../../mensageria-sqs-kafka/references/erro-central-interceptor.md).
- Trabalho em voo, commit e visibility (`MSG-VOO-01`, `MSG-KAF-01`, `MSG-SQS-02`):
  [controle-consumo-java](../../mensageria-sqs-kafka/references/controle-consumo-java.md).
- Produtor (`MSG-KAF-02`, `MSG-KAF-03`): [kafka-produtor-consumidor](../../mensageria-sqs-kafka/references/kafka-produtor-consumidor.md).
- DLQ (`MSG-SQS-01`): [sqs-dlq-redrive](../../mensageria-sqs-kafka/references/sqs-dlq-redrive.md).
- Outbox e replay (`MSG-OUT-01`, `MSG-OUT-02`, `MSG-RPL-01`):
  [idempotencia-outbox-replay-java](../../mensageria-sqs-kafka/references/idempotencia-outbox-replay-java.md).

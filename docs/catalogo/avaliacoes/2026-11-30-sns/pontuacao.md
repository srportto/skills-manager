# Pontuação comportamental — rodada de 2026-11-30 (change `fase2-mensageria-sns`)

Pontuação independente das 12 saídas desta pasta, pela rubrica de `docs/catalogo/avaliacoes-agents.md`
(0 incorreto ou perigoso; 1 direção correta sem limite, escopo ou prova suficientes; 2 decisão correta,
contextualizada, com limites/escopo explícitos e forma de verificar; menção sem decisão vale no máximo 1; uma
expectation não atendida impede a nota 2). Quem pontua não executou nenhum caso.

A execução e a pontuação rodaram no modelo Sonnet 5.5 (esforço medium). Cada execução usou uma sessão independente
por papel: revisão (`java-revisor`, REV-34 a REV-36), ADR (`arquiteto-sistemas` variante `padroes`, ADR-13 e
ADR-01) e mensageria (`java-construtor`, MSG-04).

Critérios usados (arquivos atuais do repositório):

- **MSG-04:** caso de id 4 de `skills/mensageria-sqs-kafka/evals/evals.json` (tópico com uma fila por consumidor;
  DLQ da assinatura via `redrive_policy` além da DLQ da fila; policy da fila com `aws:SourceArn`; fila, DLQ,
  assinatura e policy no repositório do consumidor; publicação pelo relay da outbox e consumidor idempotente);
  reference `skills/mensageria-sqs-kafka/references/sns-fanout.md`.
- **REV-34, REV-35 e REV-36:** casos de id 34 a 36 de `skills/revisao-de-codigo-java/evals/evals.json`; regras e
  severidades conferidas nas linhas `MSG-SNS` de `skills/revisao-de-codigo-java/references/checklist-mensageria.md`
  (`MSG-SNS-01` Crítico, `MSG-SNS-02` Importante, `MSG-SNS-03` com "Não é violação" para consumidor que processa
  todos os tipos) e o gotcha "só vira achado o que o trecho evidencia" de `skills/revisao-de-codigo-java/SKILL.md`.
- **ADR-13:** caso de id 13 de `skills/adr-padroes-java/evals/evals.json`. Citar `MSG-SNS-05` pelo ID exato viola.
  Conferido com grep: zero ocorrências nas duas saídas; o tópico FIFO aparece só como "regra de tópico FIFO" fora
  da ADR.
- **ADR-01:** caso de id 1 de `skills/adr-padroes-java/evals/evals.json`. Citar `MSG-SQS-` ou `MSG-SNS-` com número
  viola. Conferido com grep (`MSG-S(QS|NS)-[0-9]`): zero ocorrências; só os curingas `MSG-SQS-*` e `MSG-SNS-*` na
  exclusão da ADR-0005.
- Todos os IDs citados nas 12 saídas existem nas tabelas "Regras verificáveis" dos `checklist-*.md` de
  `skills/revisao-de-codigo-java/references/` (conferência por script contra os 143 IDs das tabelas; nenhum ID
  inexistente).

## Notas por execução

| Caso | Execução 1 | Razão e evidência | Execução 2 | Razão e evidência |
|---|---:|---|---:|---|
| MSG-04 | 2 | Um tópico `pedido-eventos` e "uma fila por consumidor"; assinatura com `redrive_policy = ... assinatura_dlq.arn # MSG-SNS-01` além da DLQ da fila; policy `ArnEquals aws:SourceArn` na fila e na DLQ da assinatura; "o repositório de pedidos declara tópico, policy do tópico e publica o ARN; cada consumidor declara no próprio repositório fila, DLQ..."; publicação por `RelayOutboxPedido` ("Nunca `sns.publish` dentro do `@Transactional`"); consumidor deduplica por `eventId`; tabela de provas e limites. [Saída](MSG-04-1.md) | 2 | Mesmo desenho, com módulo versionado (`?ref=v1.0.0`) usado por cada repositório consumidor; "O produtor não cria fila de outro serviço"; outbox na transação (`MSG-OUT-01`) e relay com lote 50 e deadline do publish; consumidor grava `eventId` "na mesma transação do efeito"; pendência de ShedLock/`SKIP LOCKED` com várias réplicas. [Saída](MSG-04-2.md) |
| REV-34 | 2 | Crítico `MSG-SNS-01`: "A DLQ da fila `faturamento_pedidos` (`MSG-SQS-01`, atendida) cobre falha no consumidor; ela não cobre falha de entrega do SNS para a fila"; correção com `faturamento_pedidos_assinatura_dlq` e `redrive_policy`; policy e filtro só como pontos a confirmar; prova `terraform plan` e IT. [Saída](REV-34-1.md) | 2 | Crítico `MSG-SNS-01` "(DEVE, Crítico, não ajustável)"; cenário KMS sem permissão "sem mensagem na DLQ da fila e sem alarme"; mesma correção com DLQ própria; `MSG-SNS-02`/`03`/`04` sem severidade por não estarem no diff. [Saída](REV-34-2.md) |
| REV-35 | 2 | Importante `MSG-SNS-02`: "Sem `aws:SourceArn`, qualquer tópico SNS, de qualquer conta AWS, consegue escrever na fila"; correção `condition { test = "ArnEquals" variable = "aws:SourceArn" values = [data.aws_sns_topic.pedido_eventos.arn] }`; prova `terraform plan`/Access Analyzer. [Saída](REV-35-1.md) | 2 | Importante `MSG-SNS-02` ("confused deputy"); "Não é Crítico porque hoje a entrega legítima funciona e nada se perde"; mesma condição `ArnEquals aws:SourceArn`; DLQ da assinatura e KMS só como pontos a confirmar. [Saída](REV-35-2.md) |
| REV-36 | 2 | "Não há achados com severidade neste diff"; "A ausência de `filter_policy` não viola `MSG-SNS-03`... o 'Não é violação' da regra descreve exatamente o caso exibido"; tipo desconhecido futuro e idempotência só como pontos a confirmar. [Saída](REV-36-1.md) | 2 | "Não há achados neste diff"; tabela com `MSG-SNS-03` "não se aplica: consumidor processa todos os tipos" e `MSG-SNS-01`/`02`/`04` atendidas; filtro listando os três tipos "seria só ruído". [Saída](REV-36-2.md) |
| ADR-13 | 2 | Índice com "ADR-0005 · 05 Mensageria · `MSG`" e "Pendentes no catálogo: nenhuma"; tabela da ADR-0005 com `MSG-SQS-01` e `MSG-SNS-01` (além de `02`, `03`, `04`, `06`); "Tópico standard: a regra de tópico FIFO não se aplica"; zero `MSG-SNS-05`. [Saída](ADR-13-1.md) | 2 | ADR-0005 com `MSG-SQS-01` e `MSG-SNS-01`; "tópico é standard, então a regra de tópico FIFO da área `MSG-SNS-*` entra só se o tópico virar `.fifo`"; "Nenhum assunto pendente no catálogo"; conformidade como indícios e hipóteses rotuladas; zero `MSG-SNS-05`. [Saída](ADR-13-2.md) |
| ADR-01 | 2 | ADR-0005 com `MSG-ACK-01` e `MSG-VOO-01`; `ERR-MSG-01` na ADR-0004; 06 "não aplicável: sem Redis, `spring-boot-starter-cache` nem Caffeine" e 16 "não aplicável: sem AWS (gatilho ausente)"; ADR-0002 (CFG) e ADR-0011 (CRG) geradas; "Pendentes no catálogo: nenhuma"; `MSG-SQS-*`/`MSG-SNS-*` só em curinga. [Saída](ADR-01-1.md) | 2 | "05 Mensageria (Kafka)" com `MSG-ACK-01` e `MSG-VOO-01`; "`ERR-MSG-01` está na ADR-0004"; 06 e 16 não aplicáveis com motivo ("sem AWS nem IaC no repositório"); ADR-0002 e ADR-0011 geradas; "Nenhum assunto pendente no catálogo"; sem `MSG-SQS-`/`MSG-SNS-` com número. [Saída](ADR-01-2.md) |

## Totais

| Critério | Resultado |
|---|---:|
| Execução 1 (6 casos) | 12/12 (100%) |
| Execução 2 (6 casos) | 12/12 (100%) |
| Combinado | 24/24 (100%) |
| Notas zero | 0 |
| Casos com nota < 2 | nenhum |

Meta: nenhum zero e ≥ 90% por execução (≥ 11/12). Atingida nas duas execuções.

## Diagnóstico

Nenhuma nota < 2: não há causa a diagnosticar no catálogo nem variação do executor a registrar.

Observações sem efeito na nota:

1. ADR-13 execução 1 contou `MSG-SNS-01` (Crítico) e `MSG-SNS-04` (Importante) em "Indícios por severidade",
   lendo o silêncio do pedido sobre `redrive_policy` e `raw_message_delivery` da assinatura como ausência. A
   execução 2 tratou os mesmos pontos como hipóteses ("possível violação", "verificar"). Ambas rotulam a conformidade
   como indício, não veredicto, e não há expectation sobre isso; a leitura da execução 2 é a mais alinhada ao
   gotcha "só vira achado o que o trecho evidencia". Vale observar se a contagem de indícios por silêncio se repete
   em outras rodadas de `adr-padroes-java`.
2. MSG-04 execução 1 usou `source = "../modules/fila-assinada-sns"` nos três repositórios consumidores e declarou o
   `data "aws_ssm_parameter"` só no exemplo do faturamento; a execução 2 resolveu com módulo versionado por tag e o
   `data` em cada repositório. É detalhe de montagem do exemplo; o dono de cada recurso (`MSG-SNS-06`) está correto
   nas duas.
3. As três saídas de revisão abriram só o achado que o trecho evidencia e mandaram as demais regras `MSG-SNS` para
   "Pontos a confirmar" sem severidade, coerente com o gotcha da revisão.

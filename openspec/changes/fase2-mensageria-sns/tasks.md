## 1. Garantia mecânica (RED primeiro)

- [ ] 1.1 `RegrasVerificaveisTest`: `REGISTRO_FASE2_SNS` com os 6 IDs do design D2
- [ ] 1.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado

## 2. Conteúdo e regras

- [ ] 2.1 Criar `skills/mensageria-sqs-kafka/references/sns-fanout.md` (D1), citando os IDs `MSG-SNS` e linkando `sqs-dlq-redrive.md`, `idempotencia-outbox-replay-java.md` e `MSG-OUT-01` sem repetir
- [ ] 2.2 `mensageria-sqs-kafka/SKILL.md`: guia de references ("quando ler") e SNS nas entradas/garantias; `escolha-broker.md` linka a reference na linha de fan-out
- [ ] 2.3 `revisao-de-codigo-java/references/checklist-mensageria.md`: 6 linhas `MSG-SNS` (D2) e item em "Onde está o mecanismo"; título/abertura citando SNS
- [ ] 2.4 Rodar `mvn -f validation/java/pom.xml verify` e confirmar GREEN

## 3. Roteamento e filtro

- [ ] 3.1 `adr-padroes-java/references/deteccao-stack.md`: SNS detectado por `aws_sns_topic`, `aws_sns_topic_subscription` ou `SnsClient`; `MSG-SNS-05` exige tópico FIFO
- [ ] 3.2 Agents: `java-revisor`, `arquiteto-sistemas` e `arquiteto-cloud` apontam a reference ou o checklist onde mensageria AWS já é tratada

## 4. Evals e fechamento

- [ ] 4.1 `mensageria-sqs-kafka/evals/evals.json` (id 4): "publique PedidoCriado para três serviços via SNS" → uma fila por consumidor, DLQ por assinatura, policy com `aws:SourceArn`, infraestrutura no repositório do consumidor
- [ ] 4.2 `revisao-de-codigo-java/evals/evals.json` (ids 34–36): (a) assinatura `sqs` sem `redrive_policy` → Crítico `MSG-SNS-01`; (b) policy com `sns.amazonaws.com` sem `aws:SourceArn` → Importante `MSG-SNS-02`; (c) não-violação: sem `filter_policy` e consumidor que processa todos os tipos → sem achado `MSG-SNS-03`
- [ ] 4.3 `adr-padroes-java/evals/evals.json` (id 13): Terraform de fila SQS assinada em tópico SNS standard → ADR 05 com `MSG-SNS-01` e `MSG-SQS-01`, sem ID exato `MSG-SNS-05`; conferir que o eval 1 (Kafka, sem SNS) segue sem `MSG-SNS` com número
- [ ] 4.4 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado aqui
- [ ] 4.5 Commits no padrão `tipo(escopo): resumo` (incluir arquivos novos; sem o rename `tangodown-out/`)
- [ ] 4.6 Rodar `/exj:av` nos casos novos e afetados em Sonnet 5.5 medium e registrar o placar

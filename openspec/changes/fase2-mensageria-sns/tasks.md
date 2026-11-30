## 1. Garantia mecânica (RED primeiro)

- [x] 1.1 `RegrasVerificaveisTest`: `REGISTRO_FASE2_SNS` com os 6 IDs do design D2
- [x] 1.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado
  - Resultado (2026-11-30): RED em `RegrasVerificaveisTest.citacoesDevemTerDefinicao`, "registro da fase 2 (SNS) sem definição" para os 6 IDs; 50 testes, 1 falha

## 2. Conteúdo e regras

- [x] 2.1 Criar `skills/mensageria-sqs-kafka/references/sns-fanout.md` (D1), citando os IDs `MSG-SNS` e linkando `sqs-dlq-redrive.md`, `idempotencia-outbox-replay-java.md` e `MSG-OUT-01` sem repetir
- [x] 2.2 `mensageria-sqs-kafka/SKILL.md`: guia de references ("quando ler") e SNS nas entradas/garantias; `escolha-broker.md` linka a reference na linha de fan-out
- [x] 2.3 `revisao-de-codigo-java/references/checklist-mensageria.md`: 6 linhas `MSG-SNS` (D2) e item em "Onde está o mecanismo"; título/abertura citando SNS
- [x] 2.4 Rodar `mvn -f validation/java/pom.xml verify` e confirmar GREEN

## 3. Roteamento e filtro

- [x] 3.1 `adr-padroes-java/references/deteccao-stack.md`: SNS detectado por `aws_sns_topic`, `aws_sns_topic_subscription` ou `SnsClient`; `MSG-SNS-05` exige tópico FIFO
- [x] 3.2 Agents: `java-revisor`, `arquiteto-sistemas` e `arquiteto-cloud` apontam a reference ou o checklist onde mensageria AWS já é tratada

## 4. Evals e fechamento

- [x] 4.1 `mensageria-sqs-kafka/evals/evals.json` (id 4): "publique PedidoCriado para três serviços via SNS" → uma fila por consumidor, DLQ por assinatura, policy com `aws:SourceArn`, infraestrutura no repositório do consumidor
- [x] 4.2 `revisao-de-codigo-java/evals/evals.json` (ids 34–36): (a) assinatura `sqs` sem `redrive_policy` → Crítico `MSG-SNS-01`; (b) policy com `sns.amazonaws.com` sem `aws:SourceArn` → Importante `MSG-SNS-02`; (c) não-violação: sem `filter_policy` e consumidor que processa todos os tipos → sem achado `MSG-SNS-03`
- [x] 4.3 `adr-padroes-java/evals/evals.json` (id 13): Terraform de fila SQS assinada em tópico SNS standard → ADR 05 com `MSG-SNS-01` e `MSG-SQS-01`, sem ID exato `MSG-SNS-05`; conferir que o eval 1 (Kafka, sem SNS) segue sem `MSG-SNS` com número
- [x] 4.4 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado aqui
  - Resultado (2026-11-30): `mvn -f validation/java/pom.xml verify` verde, 50 testes, 0 falhas, BUILD SUCCESS
  - Eval 1 de `adr-padroes-java` (Kafka, sem SNS): expectativa estendida para não citar `MSG-SNS` com número (curinga permitido), cobrindo o cenário "Serviço só com Kafka" da spec.
  - `arquiteto-cloud`: a menção à reference ficou no item IAM de "Foco", não na tabela de resolução, porque `mensageria-sqs-kafka` não está no frontmatter `skills` do agent e nenhuma tabela de agent cita skill fora dele.
- [x] 4.5 Commits no padrão `tipo(escopo): resumo` (incluir arquivos novos; sem o rename `tangodown-out/`)
- [x] 4.6 Rodar `/exj:av` nos casos novos e afetados em Sonnet 5.5 medium e registrar o placar
  - Resultado (2026-11-30): 24/24 (12/12 por execução), sem zeros nem retestes; pontuação em `docs/catalogo/avaliacoes/2026-11-30-sns/pontuacao.md`

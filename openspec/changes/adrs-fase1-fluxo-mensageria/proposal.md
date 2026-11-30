## Why

O grupo 1a (`adrs-fase1-codigo-estrutura`, arquivado em 2026-11-30) completou `QCJ`, `EST`, `ERR` e `TST`. As
ADRs de mensageria (`MSG`), resiliência (`RES`), concorrência (`CON`) e cache (`CCH`) continuam só com as regras
da fase 0, embora `mensageria-sqs-kafka`, `resiliencia-controle-fluxo-java`, `spring-data-redis` e `java-moderno`
ensinem — em gotchas e critérios de revisão — várias regras de perda de dado, duplicidade e cascata sob falha
sem ID. São justamente as regras de maior severidade do catálogo, e hoje não chegam ao checklist de PR do alvo.
Esta change é o grupo 1b de 3 da fase 1 e inclui o erro de producer/outbox adiado no 1a.

## What Changes

- **24 regras verificáveis novas**, todas promovidas do que as skills donas já ensinam:
  - `MSG` (8): descarte sem quarentena, commit Kafka só do concluído, `acks=all` com `min.insync.replicas ≥ 2`,
    chave de partição pela ordem de negócio, visibility timeout coberto ou renovado, evento pela outbox, relay
    sem conexão presa, replay em taxa limitada.
  - `RES` (7): deadline monotônico, interrupção restaurada, timeout derivado do deadline restante, breaker só
    por falha técnica, limite por dependência somando réplicas, bloqueio fora do event loop, quota distribuída
    atômica com identidade confiável.
  - `CON` (3): admissão antes do recurso escasso com virtual threads, `ThreadLocal` × `ScopedValue`, encerramento
    com drenagem.
  - `CCH` (6): TTL com jitter, serialização JSON, cachear DTO e não entidade, proteção de chave quente, cache
    fora de decisão crítica, `@EnableCaching`.
- **Checklists novos em `revisao-de-codigo-java`**: `checklist-mensageria.md` e `checklist-cache.md` (aplicando a
  regra de local do 1a). As linhas já existentes `MSG-ACK-01`, `MSG-SQS-01`, `MSG-VOO-01`, `ERR-MSG-01` e
  `CCH-FAL-01` mudam de arquivo, com o mesmo ID e o mesmo conteúdo. `RES` e `CON` novos ficam em
  `checklist-testes-resiliencia.md`.
- **Agents**: `java-revisor` e `arquiteto-sistemas` passam a apontar os checklists novos (roteamento, sem regra
  nova no agent).
- **`adr-padroes-java`**: filtro por tecnologia das áreas novas em `references/deteccao-stack.md`.
- **Skills donas**: citação do ID no trecho que ensina.
- **Validação**: `RegrasVerificaveisTest` exige os 24 IDs do grupo 1b.

## Capabilities

### New Capabilities
- `regras-fluxo-mensageria`: o conjunto de regras `MSG`, `RES`, `CON` e `CCH` da fase 1, em que checklist cada uma
  vive, a skill dona e o filtro por tecnologia na geração de ADR.

### Modified Capabilities
<!-- Nenhuma: a regra de local de definição (regras-verificaveis) já prevê checklist por assunto. -->

## Impact

- **Skills**: `revisao-de-codigo-java` (2 checklists novos, `checklist-testes-resiliencia.md`, `SKILL.md`),
  `adr-padroes-java` (`deteccao-stack.md`) e citações em `mensageria-sqs-kafka`, `resiliencia-controle-fluxo-java`,
  `spring-data-redis`, `java-moderno`.
- **Agents**: `java-revisor` (tabela de skills e bloco de mensageria), `arquiteto-sistemas` (lista de checklists).
- **Validação**: `validation/java/.../RegrasVerificaveisTest.java`.
- **Evals**: `revisao-de-codigo-java` e `adr-padroes-java`; `/exj:av` nos casos novos (execução e pontuação em
  Sonnet 5.5, esforço medium).
- **Fora do escopo**: grupo 1c (`DAD`, `OBS`, `SEG`, `JVM`, `AWS`), inclusive orçamento de conexões do banco;
  fase 2 (`CFG`, `CRG`, `CUS`, SNS, DynamoDB); regras de Redis Streams e agendamento por sorted set (sem regra
  dura nas skills); `Catalogo.AUXILIARES`.

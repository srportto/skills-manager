## Context

Fase 1, grupo 1b. O grupo 1a fixou que regras só são definidas nos checklists de `revisao-de-codigo-java`, um
arquivo por assunto quando faltar, e que a skill dona só cita o ID. Hoje `checklist-testes-resiliencia.md`
concentra testes, resiliência, mensageria e cache (tabela 8.1). As skills donas ensinam mais regras que o
registro expõe:
- `mensageria-sqs-kafka`: tabela de gotchas, `kafka-produtor-consumidor.md`, `controle-consumo-java.md`,
  `idempotencia-outbox-replay-java.md`.
- `resiliencia-controle-fluxo-java`: "Cancelamento e liberação", "Critérios de revisão", `backpressure-java.md`,
  `timeouts-retries-java.md`, `isolamento-degradacao-java.md`.
- `spring-data-redis`: gotchas, `cache-protecao-java.md`, `rate-limiting.md`.
- `java-moderno`: `virtual-threads.md`.

## Goals / Non-Goals

**Goals:**
- Promover a regra verificável o critério que essas skills já afirmam para `MSG`, `RES`, `CON` e `CCH`.
- Separar mensageria e cache em checklists próprios, aplicando a regra de local do 1a.
- Incluir o erro de producer/outbox adiado no 1a.

**Non-Goals:**
- Grupo 1c (`DAD`, `OBS`, `SEG`, `JVM`, `AWS`), inclusive pool de conexões × réplicas do banco (`DAD`).
- Fase 2 (`CFG`, `CRG`, `CUS`, SNS, DynamoDB).
- Redis Streams e agendamento por sorted set: as skills não trazem regra dura com sinal no diff.
- Pinning de virtual threads: no Java 25 (JEP 491) `synchronized` não prende mais a carrier; não é regra.
- Exemplos executáveis novos.

## Decisions

### D1 — Checklists por assunto: `checklist-mensageria.md` e `checklist-cache.md`
Mensageria e cache ganham arquivo próprio. As linhas existentes `MSG-ACK-01`, `MSG-SQS-01`, `MSG-VOO-01`,
`ERR-MSG-01` e `CCH-FAL-01` mudam de arquivo com ID e conteúdo idênticos (o ID não muda de significado; só o
endereço). `RES` e `CON` continuam em `checklist-testes-resiliencia.md`, seção 8.1.
- *Alternativa:* deixar tudo na 8.1 — descartada: a tabela passaria de 40 linhas misturando quatro assuntos, e o
  revisor de um diff de cache leria mensageria inteira.
- *Alternativa:* um arquivo por prefixo também para `RES`/`CON` — descartada agora: a 8.1 já é o lugar de
  resiliência e concorrência, e mover tudo amplia o diff sem ganho.

`ERR-MSG-01` vai para `checklist-mensageria.md` porque o revisor o aplica junto com ack e DLQ; o prefixo
continua `ERR` (ADR 04), como manda a anatomia.

### D2 — Registro do grupo 1b

| ID | Regra (resumo) | Sev. base | Ajust. | Checklist | Skill dona (trecho) |
|---|---|---|---|---|---|
| `MSG-DSC-01` | Descartar mensagem inválida sem quarentena durável | Crítico | não | mensageria | `mensageria-sqs-kafka` (Gotchas) |
| `MSG-KAF-01` | Commit só do último concluído em sequência; sem auto-commit com handoff assíncrono | Crítico | não | mensageria | `mensageria-sqs-kafka` (Gotchas, `controle-consumo-java.md`); `resiliencia` (`backpressure-java.md`) |
| `MSG-KAF-02` | `acks=all` + `min.insync.replicas ≥ 2` com RF 3 | Crítico | não | mensageria | `mensageria-sqs-kafka` (`kafka-produtor-consumidor.md`) |
| `MSG-KAF-03` | Chave de partição = id de negócio cuja ordem importa | Importante | sim | mensageria | `mensageria-sqs-kafka` (`kafka-produtor-consumidor.md`) |
| `MSG-SQS-02` | Visibility timeout > processamento típico ou renovado | Importante; Crítico se efeito não idempotente | não | mensageria | `mensageria-sqs-kafka` (`controle-consumo-java.md`) |
| `MSG-OUT-01` | Evento publicado pela outbox na transação do efeito | Crítico | não | mensageria | `mensageria-sqs-kafka` (SKILL, `kafka-produtor-consumidor.md`, `idempotencia-outbox-replay-java.md`) |
| `MSG-OUT-02` | Relay sem conexão presa durante publicação; limpeza por retenção | Importante | sim | mensageria | `mensageria-sqs-kafka` (`idempotencia-outbox-replay-java.md`) |
| `MSG-RPL-01` | Replay após correção, taxa limitada, idempotente | Importante | não | mensageria | `mensageria-sqs-kafka` (`idempotencia-outbox-replay-java.md`) |
| `RES-DLN-01` | Deadline monotônico (`System.nanoTime`) | Importante | não | testes-resiliencia | `resiliencia-controle-fluxo-java` (Cancelamento e liberação) |
| `RES-INT-01` | Interrupção restaurada, não engolida nem virando retry | Importante | não | testes-resiliencia | idem |
| `RES-TMO-01` | Timeout de I/O derivado do deadline restante | Importante | sim | testes-resiliencia | `resiliencia-controle-fluxo-java` (`timeouts-retries-java.md`) |
| `RES-CBK-01` | Breaker conta só falha técnica | Importante | sim | testes-resiliencia | `resiliencia-controle-fluxo-java` (tabela de mecanismos) |
| `RES-BLK-01` | Limite por dependência somando réplicas | Importante | sim | testes-resiliencia | `resiliencia-controle-fluxo-java` (`isolamento-degradacao-java.md`) |
| `RES-EVL-01` | Bloqueio em event loop | Importante | não | testes-resiliencia | `resiliencia-controle-fluxo-java` (`backpressure-java.md`) |
| `RES-QTA-01` | Quota distribuída atômica, identidade confiável, falha definida | Crítico | não | testes-resiliencia | `spring-data-redis` (`rate-limiting.md`, `cache-protecao-java.md`) |
| `CON-VTH-01` | Virtual threads: admissão com timeout antes do recurso escasso | Importante | não | testes-resiliencia | `java-moderno` (Gotchas, `virtual-threads.md`); `resiliencia` (Execução) |
| `CON-TLS-01` | `ScopedValue` em vez de `ThreadLocal` mutável sem `remove()` | Importante | sim | testes-resiliencia | `java-moderno` (`virtual-threads.md`) |
| `CON-SHD-01` | Encerramento com drenagem até prazo e relato de pendências | Importante | não | testes-resiliencia | `resiliencia-controle-fluxo-java` (`isolamento-degradacao-java.md`) |
| `CCH-TTL-01` | TTL em toda entrada, com jitter | Importante | não | cache | `spring-data-redis` (Gotchas) |
| `CCH-SER-01` | JSON, nunca serialização Java | Importante | não | cache | `spring-data-redis` (Gotchas, `configuracao-serializacao.md`) |
| `CCH-ENT-01` | Cachear DTO, não entidade JPA | Importante | sim | cache | `spring-data-redis` (Gotchas) |
| `CCH-STM-01` | Chave quente protegida contra stampede | Importante | sim | cache | `spring-data-redis` (Gotchas, `cache-protecao-java.md`) |
| `CCH-SRC-01` | Cache como fonte de decisão crítica | Crítico | não | cache | `spring-data-redis` (Gotchas) |
| `CCH-ENB-01` | `@Cacheable` sem `@EnableCaching` | Importante | sim | cache | `spring-data-redis` (Gotchas) |

Justificativas que fogem do óbvio:
- `MSG-SQS-02` é `não` com escalada: visibility curta gera duplicata; com efeito não idempotente vira efeito
  duplicado (Crítico).
- `RES-DLN-01`, `RES-INT-01`, `RES-EVL-01` são `não`: não há convenção legítima de projeto que os torne seguros.
- `CCH-TTL-01` é `não`: entrada sem expiração é memória sem teto (custo sem teto); `CCH-SER-01` é `não`: a
  desserialização Java é vetor de segurança.
- `RES-QTA-01` é Crítico: identidade por header forjável burla a quota (segurança) e incremento/expiração não
  atômico deixa a quota inexata — é a falha bloqueadora do caso A08 do protocolo.

### D3 — Filtro por tecnologia
Em `deteccao-stack.md`: `MSG-KAF-*` → Kafka; `MSG-SQS-*` → SQS (já existe); `MSG-OUT-*` → broker publicado e
banco; `MSG-DSC-*`, `MSG-RPL-*` → broker consumido; `RES-EVL-*` → WebFlux/Reactor; `RES-QTA-*` → limitador
distribuído (Redis/Valkey); `CON-VTH-*` → virtual threads habilitadas; `CCH-*` → cache (já existe).

### D4 — Agents só roteiam
`java-revisor` (tabela "Skills" e bloco "Mensageria") e `arquiteto-sistemas` (linha "Regras verificáveis")
passam a citar `checklist-mensageria.md` e `checklist-cache.md`. Nenhuma regra é redefinida no agent.

## Risks / Trade-offs

- [Mover linhas quebra link ou citação] → os IDs não mudam e `RegrasVerificaveisTest`/`ReferenciasCatalogoTest`
  cobrem órfãos e links; grep por `checklist-testes-resiliencia` nos agents antes de concluir.
- [Regras Críticas novas mudam veredicto de evals existentes] → rodar os evals de mensageria já existentes no
  `/exj:av` se algum depender da linha movida (conferir por grep).
- [`MSG-KAF-02` cobra configuração de tópico que pode estar fora do repo] → "Não é violação" cobre tópico
  gerenciado por outra equipe com evidência registrada.

## Migration Plan

1. `RegrasVerificaveisTest` com os 24 IDs — RED.
2. Checklists novos (com as linhas movidas) e linhas novas na 8.1 — GREEN.
3. `SKILL.md` (tabela e guia), agents, `deteccao-stack.md`, citações nas donas.
4. Evals, `verify`, commits, `/exj:av` em Sonnet 5.5 medium.
5. Rollback: reverter os commits.

## Open Questions

- Nenhuma.

# regras-fluxo-mensageria Specification

## Purpose
Regras verificáveis da fase 1, grupo 1b — mensageria (`MSG`), resiliência (`RES`), concorrência (`CON`) e cache (`CCH`): quais existem, em que checklist de `revisao-de-codigo-java` vivem (`checklist-mensageria.md`, `checklist-cache.md`, `checklist-testes-resiliencia.md`), a skill dona e o filtro por tecnologia na geração de ADR.

## Requirements
### Requirement: Regras de mensageria (MSG) da fase 1
O registro SHALL definir em `revisao-de-codigo-java/references/checklist-mensageria.md` as regras abaixo, além
de receber as linhas já existentes `MSG-ACK-01`, `MSG-SQS-01`, `MSG-VOO-01` e `ERR-MSG-01` com ID e conteúdo
inalterados. Skill dona: `mensageria-sqs-kafka`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `MSG-DSC-01` | Mensagem inválida não é descartada sem quarentena durável | Crítico | não |
| `MSG-KAF-01` | Commit de offset só do último registro concluído em sequência; sem auto-commit com processamento assíncrono | Crítico | não |
| `MSG-KAF-02` | Produtor `acks=all` com `min.insync.replicas ≥ 2` e `replication.factor=3` | Crítico | não |
| `MSG-KAF-03` | Chave de partição é o id de negócio cuja ordem importa | Importante | sim |
| `MSG-SQS-02` | Visibility timeout maior que o processamento típico ou renovado | Importante (escala a Crítico se o efeito não é idempotente) | não |
| `MSG-OUT-01` | Evento de domínio publicado pela outbox, na transação do efeito | Crítico | não |
| `MSG-OUT-02` | Relay da outbox não segura conexão durante a publicação e limpa publicados por retenção | Importante | sim |
| `MSG-RPL-01` | Replay só após a correção, em taxa limitada e com idempotência | Importante | não |

#### Scenario: Auto-commit com handoff assíncrono
- **WHEN** o consumidor Kafka usa `enable.auto.commit=true` e entrega cada registro a um executor
- **THEN** o achado é Crítico e cita `MSG-KAF-01`

#### Scenario: Publicação depois do commit
- **WHEN** o use case grava o pedido, faz commit e só então chama `kafkaTemplate.send(...)`
- **THEN** o achado é Crítico e cita `MSG-OUT-01`

#### Scenario: Linha movida mantém o ID
- **WHEN** `MSG-SQS-01` passa de `checklist-testes-resiliencia.md` para `checklist-mensageria.md`
- **THEN** `mvn -f validation/java/pom.xml verify` continua verde e nenhuma citação de `MSG-SQS-01` fica órfã

### Requirement: Regras de resiliência (RES) da fase 1
O registro SHALL definir em `checklist-testes-resiliencia.md` as regras abaixo. Skill dona:
`resiliencia-controle-fluxo-java` (`RES-QTA-01`: `spring-data-redis`).

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `RES-DLN-01` | Deadline medido com tempo monotônico (`System.nanoTime`) | Importante | não |
| `RES-INT-01` | Interrupção restaurada, nunca engolida nem convertida em retry | Importante | não |
| `RES-TMO-01` | Timeout de cada I/O derivado do deadline restante; tentativas cabem no prazo do chamador | Importante | sim |
| `RES-CBK-01` | Circuit breaker conta só falha técnica, não erro de negócio | Importante | sim |
| `RES-BLK-01` | Limite por dependência dimensionado pela soma das réplicas | Importante | sim |
| `RES-EVL-01` | Bloqueio (JDBC, `sleep`, I/O síncrono) em event loop reativo | Importante | não |
| `RES-QTA-01` | Quota distribuída com operação atômica, identidade confiável e comportamento definido na falha do limitador | Crítico | não |

#### Scenario: Deadline com relógio de parede
- **WHEN** o prazo é calculado com `System.currentTimeMillis()`
- **THEN** o achado é Importante e cita `RES-DLN-01`

#### Scenario: Quota por header
- **WHEN** o limitador usa `X-Forwarded-For` como chave e faz `INCR` e `EXPIRE` em chamadas separadas
- **THEN** o achado é Crítico e cita `RES-QTA-01`

### Requirement: Regras de concorrência (CON) da fase 1
O registro SHALL definir em `checklist-testes-resiliencia.md` as regras abaixo. Skills donas: `java-moderno`
(`virtual-threads.md`) e `resiliencia-controle-fluxo-java`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `CON-VTH-01` | Com virtual threads, recurso escasso (pool, quota) é protegido por admissão com timeout | Importante | não |
| `CON-TLS-01` | Contexto por tarefa em `ScopedValue`, não em `ThreadLocal` mutável sem `remove()` | Importante | sim |
| `CON-SHD-01` | Encerramento recusa trabalho novo, drena até um prazo e relata pendências | Importante | não |

#### Scenario: Virtual threads como solução de capacidade
- **WHEN** o diff habilita virtual threads e aumenta o pool para "acompanhar" as threads
- **THEN** o achado é Importante, cita `CON-VTH-01` e pede admissão antes do pool

### Requirement: Regras de cache (CCH) da fase 1
O registro SHALL definir em `revisao-de-codigo-java/references/checklist-cache.md` as regras abaixo, além de
receber `CCH-FAL-01` com ID e conteúdo inalterados. Skill dona: `spring-data-redis`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `CCH-TTL-01` | Toda entrada tem TTL, com jitter | Importante | não |
| `CCH-SER-01` | Valor serializado em JSON, nunca serialização Java | Importante | não |
| `CCH-ENT-01` | Cachear DTO/resposta, não entidade JPA | Importante | sim |
| `CCH-STM-01` | Chave quente protegida contra stampede | Importante | sim |
| `CCH-SRC-01` | Cache como fonte de decisão crítica (saldo, estoque, pagamento) | Crítico | não |
| `CCH-ENB-01` | `@Cacheable` com `@EnableCaching` presente | Importante | sim |

#### Scenario: Saldo lido do cache para autorizar
- **WHEN** a autorização de pagamento compara o valor com o saldo obtido de `@Cacheable`
- **THEN** o achado é Crítico e cita `CCH-SRC-01`

### Requirement: Filtro por tecnologia das áreas novas
`adr-padroes-java/references/deteccao-stack.md` SHALL declarar: `MSG-KAF-*` exige Kafka; `MSG-SQS-*` exige SQS;
`MSG-OUT-*` exige broker publicado pela aplicação e banco; `MSG-DSC-*` e `MSG-RPL-*` exigem broker consumido;
`RES-EVL-*` exige stack reativa (WebFlux/Reactor); `RES-QTA-*` exige limitador distribuído (Redis/Valkey);
`CON-VTH-*` exige virtual threads habilitadas; `CCH-*` exige cache.

#### Scenario: Serviço MVC sem Reactor
- **WHEN** o `arquiteto-sistemas` (variante `padroes`) gera ADRs para um serviço Spring MVC sem Reactor e sem Redis
- **THEN** a ADR 07 não inclui `RES-EVL-01` nem `RES-QTA-01` e a ADR 06 é "não aplicável"

### Requirement: Registro do grupo 1b garantido pela validação
`RegrasVerificaveisTest` SHALL exigir a definição dos 24 IDs deste grupo.

#### Scenario: ID do grupo removido
- **WHEN** a linha de `MSG-OUT-01` é apagada do checklist
- **THEN** `mvn -f validation/java/pom.xml verify` falha apontando o ID ausente do registro


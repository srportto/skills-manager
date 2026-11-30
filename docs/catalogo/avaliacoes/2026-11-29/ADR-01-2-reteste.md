# Caso ADR-01 — Execução 2 (reteste)

**Prompt literal:** “Gere as ADRs de padrão deste serviço. O pom.xml tem spring-boot-starter-web, spring-kafka e spring-boot-starter-data-jpa com driver PostgreSQL; não há SQS, SNS nem Redis.”
**Agent:** `arquiteto-sistemas` (variante `padroes`)
**Sessão independente:** 2 (reteste)
**Nota:** pendente

## Arquivos lidos
- `agents/arquiteto-sistemas.md`
- `skills/adr-padroes-java/SKILL.md`
- `skills/adr-padroes-java/references/deteccao-stack.md`
- `skills/adr-padroes-java/references/anatomia-regra.md`
- `skills/adr-padroes-java/assets/adr-padrao-template.md`
- `skills/adr-padroes-java/assets/indice-adr-template.md`
- `skills/adr-padroes-java/assets/checklist-pr-template.md`
- `skills/revisao-de-codigo-java/SKILL.md`
- `skills/revisao-de-codigo-java/references/checklist-correcao.md`
- `skills/revisao-de-codigo-java/references/checklist-contrato-http.md`
- `skills/revisao-de-codigo-java/references/checklist-estilo.md`
- `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md`
- `skills/revisao-de-codigo-java/references/checklist-logs-arquitetura.md`

## Saída bruta

Variante **`padroes`** (o pedido é "ADRs de padrão"). Sigo `adr-padroes-java`: stack → decisão por assunto
(aplicável / não aplicável / pendente no catálogo) → só regras das tabelas "Regras verificáveis" → numeração →
ADRs, índice e checklist de PR.

### 1. Stack detectada

| Fonte | Sinal | Consequência |
|---|---|---|
| `pom.xml` | `spring-boot-starter-web` | camada web → ADR 04 `ERR` (regras `ERR-HTTP-*`), `EST-DTO-01` na ADR 03; serviço exposto → ADR 15 `CRG` |
| `pom.xml` | `spring-kafka` | broker → ADR 05 `MSG`, ADR 07 `RES`; consumo → `MSG-ACK-01`, `MSG-VOO-01`, `ERR-MSG-01` (ver H2) |
| `pom.xml` | `spring-boot-starter-data-jpa` + driver PostgreSQL | persistência → ADR 10 `DAD` (sem regra no registro → pendente no catálogo) |
| `pom.xml` | **sem** SQS, SNS, Redis/cache | `MSG-SQS-01` fora; nenhuma regra SNS; ADR 06 `CCH` não aplicável; `CCH-FAL-01` fora |
| `pom.xml` | **sem** SDK AWS / Spring Cloud AWS | ADR 11 `AWS` e ADR 16 `CUS` não aplicáveis (gatilho ausente vence pendência) |

**Hipóteses rotuladas** (só o `pom.xml` foi descrito; não há código, configuração, container nem `docs/adr/` no
pedido):

- **H1 — sem `docs/adr/` existente:** a numeração começa em ADR-0001. Validar: listar `docs/adr/`; se houver
  ADRs, renumerar a partir da maior existente (nunca reutilizar número nem alterar ADR existente).
- **H2 — o serviço consome Kafka** (`@KafkaListener`), não só produz. Validar: `grep -r "@KafkaListener"` em
  `src/main`. Se só produzir, saem `MSG-ACK-01`, `MSG-VOO-01` e `ERR-MSG-01`, e a ADR 05 fica sem regra aplicável
  (o registro não tem regra específica de produção Kafka — `MSG-KAF-NN` não existe hoje).
- **H3 — sem Dockerfile/manifests, sem Actuator/Micrometer e sem concorrência explícita** informados. Validar:
  procurar `Dockerfile`, `k8s/`, `spring-boot-starter-actuator`, `micrometer-*`, `ExecutorService`, `@Async`,
  `CompletableFuture`, `spring.threads.virtual.enabled`. Se aparecerem, entram respectivamente a ADR 09 `JVM`
  (`JVM-PRB-01`), `OBS-CRD-01` na ADR 12 e a ADR 08 `CON` (`CON-PRM-01`).
- **H4 — responsáveis não informados:** campo "Responsáveis" fica "a definir".

### 2. Decisão por assunto

| Nº | Assunto | Prefixo | Decisão | Motivo |
|---|---|---|---|---|
| 01 | Qualidade de código | `QCJ` | **ADR-0001** | sempre |
| 02 | Configuração e segredos | `CFG` | pendente no catálogo | gatilho "sempre", mas não há regra `CFG` no registro |
| 03 | Estrutura central | `EST` | **ADR-0002** | sempre |
| 04 | Erro nas bordas | `ERR` | **ADR-0003** | web e Kafka |
| 05 | Mensageria | `MSG` | **ADR-0004** | `spring-kafka` (H2) |
| 06 | Cache | `CCH` | não aplicável | sem dependência de cache (sem Redis, sem `spring-boot-starter-cache`/Caffeine) |
| 07 | Resiliência | `RES` | **ADR-0005** | broker Kafka e banco remoto (fila/dependência remota) |
| 08 | Concorrência | `CON` | não aplicável | sem sinal de concorrência explícita (H3) |
| 09 | Runtime JVM em container | `JVM` | não aplicável | sem Dockerfile/manifest informado (H3) |
| 10 | Dados | `DAD` | pendente no catálogo | JPA + PostgreSQL presentes, mas não há regra `DAD` no registro |
| 11 | AWS | `AWS` | não aplicável | sem SDK AWS nem Spring Cloud AWS |
| 12 | Observabilidade | `OBS` | **ADR-0006** | sempre |
| 13 | Segurança | `SEG` | pendente no catálogo | gatilho "sempre", sem regra `SEG` no registro |
| 14 | Testes | `TST` | **ADR-0007** | sempre |
| 15 | Carga e performance | `CRG` | pendente no catálogo | serviço exposto (web/Kafka), sem regra `CRG` no registro |
| 16 | Redução de custo | `CUS` | não aplicável | sem AWS |

Regras fora por tecnologia ausente: `MSG-SQS-01` (sem SQS), `CCH-FAL-01` (sem cache), `JVM-PRB-01` (sem
Actuator/probes informados), `OBS-CRD-01` (sem Micrometer/Actuator informados), `CON-PRM-01` (ADR 08 não
aplicável).

### 3. Arquivos gerados em `docs/adr/`

#### `docs/adr/0001-padrao-qualidade-codigo.md`

~~~markdown
# ADR-0001: Padrão de engenharia — Qualidade de código (QCJ)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** a definir (time dono do serviço)
- **Assunto do catálogo:** 01 Qualidade de código — prefixo `QCJ`

## Contexto

- Serviço e stack detectada: Spring Boot com `spring-boot-starter-web`, `spring-kafka` e
  `spring-boot-starter-data-jpa` (PostgreSQL). Assunto aplicável sempre a projeto Java.
- Por que o padrão importa aqui: `Optional` vindo de `findById` do Spring Data e recursos abertos à mão são as
  fontes mais comuns de `NoSuchElementException` e vazamento; nomes e complexidade afetam a manutenção dos
  controllers, listeners e use cases.
- Hipóteses não verificadas: código-fonte não analisado nesta geração — validar pela busca dos sinais "Como
  detectar" (seção Conformidade atual).

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0001) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `QCJ-OPT-01` | `Optional` consumido com `orElse`/`orElseThrow`/`map`, nunca `get()` sem checagem | DEVE | Crítico | não |
| `QCJ-REC-01` | Recurso `AutoCloseable` aberto no método é fechado com try-with-resources | DEVE | Crítico | não |
| `QCJ-LSP-01` | Subtipo cumpre o contrato do tipo-pai; interface pequena por capacidade | DEVERIA | Importante; Crítico se caminho real alcança | não |
| `QCJ-IMU-01` | Dados como `record` ou campos `final`, sem setter desnecessário | RECOMENDADO | Menor; Importante se quebra invariante | sim |
| `QCJ-STR-01` | Stream curto e sem efeito colateral; loop quando mais claro | RECOMENDADO | Menor | sim |
| `QCJ-NOM-01` | Nomes que revelam intenção e grepáveis; sem `Util`/`Manager`/`Handler` genéricos; unidade no nome | RECOMENDADO | Menor | sim |
| `QCJ-CPX-01` | Método curto, arquivo até 300–500 linhas, aninhamento ≤ 3 | RECOMENDADO | Menor; Importante se esconde bug | sim |
| `QCJ-HEU-01` | Heurísticas de design aplicadas quando reduzem problema concreto | RECOMENDADO | Menor; Importante se o mesmo valor diverge | sim |
| `QCJ-DRY-01` | Extrair duplicação na 3ª ocorrência; sem abstração especulativa | RECOMENDADO | Menor | sim |

Definição completa (como detectar, o que não é violação, prova): tabelas "Regras verificáveis" de
`revisao-de-codigo-java` em `.claude/skills/revisao-de-codigo-java/references/checklist-correcao.md` e
`.claude/skills/revisao-de-codigo-java/references/checklist-estilo.md`.

## Exemplos neste serviço

Trechos mínimos ilustrativos (o código do serviço não foi fornecido; substituir por trechos reais).

**❌ QCJ-OPT-01** — `PedidoService.java`
```java
Pedido pedido = pedidoRepository.findById(id).get(); // NoSuchElementException se ausente
```

**✅ QCJ-OPT-01**
```java
Pedido pedido = pedidoRepository.findById(id)
        .orElseThrow(() -> new PedidoNaoEncontradoException(id));
```

**❌ QCJ-REC-01** — `ExportadorPedidos.java`
```java
Connection conexao = dataSource.getConnection();
exportar(conexao);
conexao.close(); // não roda se exportar() lançar
```

**✅ QCJ-REC-01**
```java
try (Connection conexao = dataSource.getConnection()) {
    exportar(conexao);
}
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Deixar `Optional.get()` "porque o id sempre existe" | ausência real (id inválido, corrida com exclusão) vira 500 sem diagnóstico |
| Tornar as heurísticas de estilo obrigatórias | são RECOMENDADO no catálogo; bloquear PR por estilo gera ruído sem reduzir risco |

## Consequências

- **Ganhos:** achados citáveis por ID; menos discussão subjetiva de estilo no review.
- **Custos aceitos:** testes do caminho de ausência e de falha com recurso aberto.

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhum ajuste registrado na geração | — |

## Conformidade atual

Indícios encontrados na geração (busca do sinal "Como detectar"), não veredicto:

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: código-fonte não disponível nesta geração | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` (regras DEVE/NÃO DEVE) e o relatório do `java-revisor`.
- Provas: teste do caminho de ausência (busca por id inexistente); teste em que a operação lança e o recurso é
  verificado fechado; teste que exercita cada implementação pelo tipo-pai.

## Gatilhos de revisão

- Regra nova no catálogo para o prefixo `QCJ`.
- 3 ajustes pedidos para a mesma regra em 1 trimestre.
~~~

#### `docs/adr/0002-padrao-estrutura-central.md`

~~~markdown
# ADR-0002: Padrão de engenharia — Estrutura central (EST)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** a definir (time dono do serviço)
- **Assunto do catálogo:** 03 Estrutura central — prefixo `EST`

## Contexto

- Serviço e stack detectada: web (`spring-boot-starter-web`), Kafka (`spring-kafka`) e JPA/PostgreSQL — três
  recursos externos que precisam ficar atrás de `port/out`.
- Por que o padrão importa aqui: `JpaRepository` e `KafkaTemplate` injetados direto no use case acoplam a regra de
  negócio à infraestrutura e impedem testar o use case com dublê.
- Hipóteses não verificadas: o serviço segue hexagonal (`domain`/`application`/`infrastructure`). Se for camadas
  clássicas, registrar em "Ajustes do projeto" os ajustes de `EST-CAM-01` e `EST-PRT-01` (ajustáveis), sem
  ignorá-las em silêncio.

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0002) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `EST-DEP-01` | Dependência aponta para dentro: `domain` sem `org.springframework.*`/`jakarta.persistence.*`; `application` sem `jakarta.servlet.*` nem Spring Data | DEVE | Crítico | não |
| `EST-CAM-01` | Cada classe na camada correta (regra em `domain`, orquestração em `application/usecase`, adaptador em `infrastructure`) | DEVERIA | Importante | sim |
| `EST-PRT-01` | Recurso externo (banco, HTTP, broker, cache) acessado por `port/out` implementada por adapter | DEVERIA | Importante | sim |
| `EST-DTO-01` | DTO de request/response da borda é imutável (`record`), sem setters | DEVERIA | Importante | sim |

Definição completa: `.claude/skills/revisao-de-codigo-java/references/checklist-logs-arquitetura.md` e
`.claude/skills/revisao-de-codigo-java/references/checklist-contrato-http.md` (tabelas "Regras verificáveis").

## Exemplos neste serviço

Trechos mínimos ilustrativos (o código do serviço não foi fornecido).

**❌ EST-DEP-01** — `domain/Pedido.java`
```java
package com.exemplo.pedidos.domain;

import jakarta.persistence.Entity; // domínio acoplado a JPA

@Entity
public class Pedido { ... }
```

**✅ EST-DEP-01**
```java
package com.exemplo.pedidos.domain.port.out;

// o domínio declara a necessidade; o adapter JPA em infrastructure implementa
public interface PedidoRepositoryPort {
    Optional<Pedido> buscarPorId(PedidoId id);
    void salvar(Pedido pedido);
}
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Entidade JPA como modelo de domínio | importa `jakarta.persistence` no `domain`; schema passa a ditar a regra de negócio |

## Consequências

- **Ganhos:** use cases testáveis com dublê; troca de adapter (ex.: outro broker) sem tocar o domínio.
- **Custos aceitos:** mapeamento entre entidade JPA e modelo de domínio; teste de arquitetura (ArchUnit).

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhum ajuste registrado na geração | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: código-fonte não disponível nesta geração | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: teste de arquitetura com ArchUnit; teste do use case com dublê da porta; compilação sem setter no DTO.

## Gatilhos de revisão

- Migração para camadas clássicas (ou o inverso).
- Regra nova no catálogo para o prefixo `EST`.
~~~

#### `docs/adr/0003-padrao-erro-nas-bordas.md`

~~~markdown
# ADR-0003: Padrão de engenharia — Erro nas bordas (ERR)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** a definir (time dono do serviço)
- **Assunto do catálogo:** 04 Erro nas bordas — prefixo `ERR`

## Contexto

- Serviço e stack detectada: borda REST (`spring-boot-starter-web`) e borda de consumo Kafka (`spring-kafka`).
- Por que o padrão importa aqui: status HTTP errado dá diagnóstico errado ao cliente; decisão de erro espalhada
  nos listeners Kafka gera commit de offset sem efeito ou loop de reentrega.
- Hipóteses não verificadas: H2 — o serviço tem `@KafkaListener`. Validar por `grep`; se só produzir, `ERR-MSG-01`
  sai desta ADR.

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0003) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `ERR-CAU-01` | Exceção relançada preserva a causa e diz o que estava sendo feito, com id da operação | DEVE | Crítico | não |
| `ERR-HTTP-01` | Status pela origem: 400 sintaxe; 422 validação de campo e negócio; 413 corpo acima do limite; 500 técnico sem vazar causa | DEVE | Crítico | sim |
| `ERR-HTTP-02` | Erro HTTP montado só no `@RestControllerAdvice` central com Problem Details (RFC 9457) | DEVERIA | Importante | não |
| `ERR-MSG-01` | Falha de consumo passa por um ponto central que decide confirmar, reentregar ou quarentenar | DEVE | Crítico | não |

Definição completa: `.claude/skills/revisao-de-codigo-java/references/checklist-correcao.md`,
`.claude/skills/revisao-de-codigo-java/references/checklist-contrato-http.md` e
`.claude/skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md`.

## Exemplos neste serviço

Trechos mínimos ilustrativos (o código do serviço não foi fornecido).

**❌ ERR-CAU-01** — `PublicadorPedidoKafka.java`
```java
} catch (KafkaException e) {
    throw new RuntimeException(e.getMessage()); // perde a causa e o id do pedido
}
```

**✅ ERR-CAU-01**
```java
} catch (KafkaException e) {
    throw new PublicacaoEventoException("Falha ao publicar evento do pedido " + pedido.id(), e);
}
```

**❌ ERR-HTTP-01** — `ApiExceptionHandler.java`
```java
@ExceptionHandler(MethodArgumentNotValidException.class)
public ResponseEntity<String> tratar(MethodArgumentNotValidException e) {
    return ResponseEntity.badRequest().body(e.getMessage()); // validação de campo como 400
}
```

**✅ ERR-HTTP-01**
```java
@ExceptionHandler(MethodArgumentNotValidException.class)
public ProblemDetail tratar(MethodArgumentNotValidException e) {
    ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.UNPROCESSABLE_ENTITY); // 422
    problema.setTitle("Campos inválidos");
    return problema;
}
```

**❌ ERR-MSG-01** — `PedidoEventListener.java`
```java
@KafkaListener(topics = "pedidos")
public void consumir(PedidoEvento evento, Acknowledgment ack) {
    try {
        processarPedido.executar(evento);
    } catch (Exception e) {
        ack.acknowledge(); // descarta inline, sem quarentena
    }
}
```

**✅ ERR-MSG-01**
```java
@KafkaListener(topics = "pedidos")
public void consumir(PedidoEvento evento) {
    processarPedido.executar(evento); // a exceção sobe ao DefaultErrorHandler central (retry limitado + DLT)
}
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| 400 para toda falha de entrada | mistura sintaxe com validação de campo; cliente não distingue o que corrigir |
| `try/catch` por listener decidindo ack | classificação de erro repetida e divergente; risco de descarte silencioso |

## Consequências

- **Ganhos:** contrato de erro previsível; uma única política de erro de consumo.
- **Custos aceitos:** handler central com testes por status; configuração do error handler Kafka com DLT.

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhum ajuste registrado na geração (`ERR-HTTP-01` é ajustável, ex.: legado que mantém 400 em validação) | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: código-fonte não disponível nesta geração | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: teste web por status (campo inválido → 422, JSON ilegível → 400, negócio → 422, técnico → 500); teste do
  handler cobrindo cada exceção mapeada; teste que verifica `getCause()`; IT de falha de consumo (permanente →
  quarentena, transitório → reentrega).

## Gatilhos de revisão

- Nova borda (outro broker, gRPC, novo listener).
- Regra nova no catálogo para o prefixo `ERR`.
~~~

#### `docs/adr/0004-padrao-mensageria.md`

~~~markdown
# ADR-0004: Padrão de engenharia — Mensageria (MSG)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** a definir (time dono do serviço)
- **Assunto do catálogo:** 05 Mensageria — prefixo `MSG`

## Contexto

- Serviço e stack detectada: `spring-kafka`. Sem SQS e sem SNS no `pom.xml`.
- Por que o padrão importa aqui: commit de offset antes do efeito perde mensagem em silêncio; processamento longo
  dentro do poll estoura `max.poll.interval.ms` e dispara rebalance em cascata.
- Hipóteses não verificadas: H2 — o serviço consome Kafka. Validar por `grep -r "@KafkaListener"`. Se só
  produzir, esta ADR fica sem regra aplicável (o registro não tem regra específica de produção Kafka;
  `MSG-KAF-NN` não existe hoje).
- O ponto central de decisão de erro de consumo (`ERR-MSG-01`) fica na [ADR-0003](0003-padrao-erro-nas-bordas.md).

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0004) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `MSG-ACK-01` | Ack/commit só depois do efeito durável ou da cópia durável em quarentena | DEVE | Crítico | não |
| `MSG-VOO-01` | Trabalho em voo limitado e poll mantido (`pause`/`resume`) dentro de `max.poll.interval.ms` | DEVE | Crítico | não |

Definição completa: `.claude/skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md`.

## Exemplos neste serviço

Trechos mínimos ilustrativos (o código do serviço não foi fornecido).

**❌ MSG-ACK-01** — `application.yml` / `PedidoEventListener.java`
```java
// enable.auto.commit=true + processamento entregue a outra thread:
// o offset é confirmado antes de o pedido ser gravado
@KafkaListener(topics = "pedidos")
public void consumir(PedidoEvento evento) {
    executor.submit(() -> processarPedido.executar(evento));
}
```

**✅ MSG-ACK-01**
```java
// ack-mode manual: confirma só depois do efeito durável
@KafkaListener(topics = "pedidos")
public void consumir(PedidoEvento evento, Acknowledgment ack) {
    processarPedido.executar(evento); // grava no PostgreSQL
    ack.acknowledge();
}
```

**❌ MSG-VOO-01** — `PedidoEventListener.java`
```java
// lote inteiro processado dentro do poll, sem limite e sem pause: estoura max.poll.interval.ms
@KafkaListener(topics = "pedidos", batch = "true")
public void consumir(List<PedidoEvento> lote) {
    lote.forEach(processarPedido::executar); // cada item chama banco e pode levar segundos
}
```

**✅ MSG-VOO-01**
```java
// em voo limitado pela capacidade medida; ao atingir o limite, pausa a partição e mantém o poll
if (emVoo.get() >= LIMITE_EM_VOO_POR_INSTANCIA) {
    consumer.pause(particoesAtribuidas);
}
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| `enable.auto.commit=true` para simplificar | offset confirmado antes do efeito → perda silenciosa em queda do processo |
| Parar de chamar `poll` até terminar o lote | rebalance por `max.poll.interval.ms` e reprocessamento em massa |

## Consequências

- **Ganhos:** sem perda silenciosa; consumo estável sob backlog.
- **Custos aceitos:** ack manual, limite de trabalho em voo medido, DLT e IT com Kafka real (Testcontainers).

## Ajustes do projeto

Só regras `Ajustável: sim` — as duas regras desta ADR são `não`; ajuste registrado aqui é ignorado e vira achado
Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhum ajuste possível nas regras desta ADR | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: código-fonte e `application*.yml` não disponíveis nesta geração | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: IT que derruba o processo entre efeito e ack e verifica reentrega sem perda; IT de consumidor Kafka
  limitado (em voo nunca acima do limite); `mvn -Pintegracao clean verify`.

## Gatilhos de revisão

- Adoção de SQS ou SNS (regras `MSG-SQS-*` e de SNS entram).
- Regra nova no catálogo para o prefixo `MSG` (ex.: área específica de Kafka).
~~~

#### `docs/adr/0005-padrao-resiliencia.md`

~~~markdown
# ADR-0005: Padrão de engenharia — Resiliência (RES)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** a definir (time dono do serviço)
- **Assunto do catálogo:** 07 Resiliência — prefixo `RES`

## Contexto

- Serviço e stack detectada: dependências remotas PostgreSQL (JPA/JDBC/Hikari) e Kafka; entrada HTTP.
- Por que o padrão importa aqui: banco lento prende threads do Tomcat e do listener; reentrega Kafka repete
  efeitos (pedido/cobrança) sem idempotência; retry em duas camadas multiplica a carga sobre o banco.
- Hipóteses não verificadas: sem cliente HTTP externo nem `resilience4j` informados — se forem adicionados, as
  mesmas regras passam a valer para eles.

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0005) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `RES-FIL-01` | Fila, buffer ou executor tem capacidade explícita | DEVE | Crítico em fluxo com carga externa | não |
| `RES-ESP-01` | Espera e chamada remota têm timeout | DEVE | Crítico em chamada remota | não |
| `RES-RTY-01` | Retry limitado, com backoff + jitter, só para erro transitório e em uma camada | DEVE | Crítico | não |
| `RES-IDP-01` | Efeito sujeito a repetição tem idempotência persistida na transação do efeito | DEVE | Crítico | não |
| `RES-FBK-01` | Fallback inventar sucesso de negócio | NÃO DEVE | Crítico | não |
| `RES-LIM-01` | Todo limite declara unidade, escopo e motivo; toda rejeição tem métrica | DEVERIA | Importante | sim |

Definição completa: `.claude/skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md`.

## Exemplos neste serviço

Trechos mínimos ilustrativos (o código do serviço não foi fornecido).

**❌ RES-FIL-01** — `ProcessamentoAssincronoConfig.java`
```java
ExecutorService executor = Executors.newFixedThreadPool(8); // fila interna sem limite
```

**✅ RES-FIL-01**
```java
ExecutorService executor = new ThreadPoolExecutor(8, 8, 0, TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<>(CAPACIDADE_FILA_PEDIDOS), new ThreadPoolExecutor.AbortPolicy());
```

**❌ RES-ESP-01** — `application.yml`
```java
// spring.datasource.hikari sem connection-timeout explícito e consultas sem timeout:
// banco lento prende a thread até esgotar o pool
```

**✅ RES-ESP-01**
```java
// spring.datasource.hikari.connection-timeout=<orçamento em ms>
// spring.jpa.properties.jakarta.persistence.query.timeout=<orçamento em ms>
```

**❌ RES-RTY-01** — `PedidoService.java`
```java
@Retryable(maxAttempts = 5) // e o DefaultErrorHandler do Kafka também reentrega: retry em duas camadas
public void processar(PedidoEvento evento) { ... }
```

**✅ RES-RTY-01**
```java
// uma política só: DefaultErrorHandler com backoff exponencial + jitter, tentativas limitadas,
// exceções de negócio como não-retentáveis e DLT ao esgotar
```

**❌ RES-IDP-01** — `ProcessarPedidoUseCase.java`
```java
private final Set<String> processados = ConcurrentHashMap.newKeySet(); // deduplicação em memória
```

**✅ RES-IDP-01**
```java
@Transactional
public void executar(PedidoEvento evento) {
    if (!registroIdempotencia.registrarSeNovo(evento.idEvento())) { // unique constraint no PostgreSQL
        return;
    }
    pedidos.salvar(Pedido.de(evento)); // mesma transação do registro
}
```

**❌ RES-FBK-01** — `ConsultaEstoqueAdapter.java`
```java
return new DisponibilidadeEstoque(true); // fallback que "reserva" estoque inexistente
```

**✅ RES-FBK-01**
```java
return DisponibilidadeEstoque.indeterminada(); // degradação honesta; a borda devolve 503 ou "pendente"
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Confiar nos defaults de pool e timeout | default sem teto → dependência lenta esgota threads e conexões |
| Deduplicação em memória | perde-se no restart e não vale entre réplicas |

## Consequências

- **Ganhos:** degradação previsível sob banco lento e reentrega.
- **Custos aceitos:** tabela de idempotência, orçamento de timeouts, testes de falha e recuperação.

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhum ajuste registrado na geração | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: código-fonte e configuração não disponíveis nesta geração | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: teste de fila limitada (`offer` devolve `false` cheia); dependência lenta → timeout dentro do orçamento;
  política de retry com jitter dentro do limite; duplicata concorrente gera um efeito; falha da dependência não
  vira aprovação; contador de rejeição incrementa.

## Gatilhos de revisão

- Nova dependência remota (cliente HTTP, cache, outro broker).
- Concorrência explícita adotada (entra a ADR de Concorrência, `CON`).
~~~

#### `docs/adr/0006-padrao-observabilidade.md`

~~~markdown
# ADR-0006: Padrão de engenharia — Observabilidade (OBS)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** a definir (time dono do serviço)
- **Assunto do catálogo:** 12 Observabilidade — prefixo `OBS`

## Contexto

- Serviço e stack detectada: assunto aplicável sempre; logs de controllers, listeners Kafka e acesso a banco.
- Por que o padrão importa aqui: payload de evento/request logado inteiro vaza PII; log de falha sem id de
  negócio obriga a reproduzir o incidente.
- Hipóteses não verificadas: H3 — sem Actuator/Micrometer informados; se adotados, `OBS-CRD-*` entra nesta ADR.

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0006) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `OBS-LOG-01` | Logar dado sensível (senha, token, CPF, cartão, payload com PII), em qualquer nível | NÃO DEVE | Crítico | não |
| `OBS-LOG-02` | Log de falha traz ids de negócio e etapa, e a causa como último argumento | DEVERIA | Importante | sim |
| `OBS-LOG-03` | Nível coerente com a severidade real do evento | RECOMENDADO | Menor | sim |

Definição completa: `.claude/skills/revisao-de-codigo-java/references/checklist-logs-arquitetura.md`.

## Exemplos neste serviço

Trecho mínimo ilustrativo (o código do serviço não foi fornecido).

**❌ OBS-LOG-01** — `PedidoEventListener.java`
```java
log.info("Evento recebido: {}", evento); // toString() do record com CPF do cliente
```

**✅ OBS-LOG-01**
```java
log.info("Evento recebido pedidoId={} tipo={}", evento.pedidoId(), evento.tipo());
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Logar o payload inteiro para facilitar debug | vazamento de PII em qualquer nível, inclusive `debug` |

## Consequências

- **Ganhos:** logs investigáveis sem expor dados pessoais.
- **Custos aceitos:** mascaramento na origem; teste de log com appender em memória.

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhum ajuste registrado na geração | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: código-fonte não disponível nesta geração | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: teste de log (appender em memória) sem o valor sensível; leitura do log no teste de falha mostra id e
  stack trace.

## Gatilhos de revisão

- Adoção de Actuator/Micrometer (entra `OBS-CRD-*`).
- Regra nova no catálogo para o prefixo `OBS`.
~~~

#### `docs/adr/0007-padrao-testes.md`

~~~markdown
# ADR-0007: Padrão de engenharia — Testes (TST)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** a definir (time dono do serviço)
- **Assunto do catálogo:** 14 Testes — prefixo `TST`

## Contexto

- Serviço e stack detectada: assunto aplicável sempre; há banco e broker, então integração exige serviços reais
  (Testcontainers com PostgreSQL e Kafka).
- Por que o padrão importa aqui: ack, idempotência e timeout só são provados executando falha e recuperação; build
  com testes pulados não sustenta aprovação.
- Hipóteses não verificadas: perfis Maven `integracao` e `carga` não informados no `pom.xml` — validar; se
  ausentes, as provas correspondentes ficam pendentes até existirem.

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0007) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `TST-EVD-01` | Veredicto exige evidência executada por categoria com comando e contagem; `-DskipTests` nunca aprova | DEVE | Crítico | não |
| `TST-EVD-02` | Proteção de resiliência provada nas três famílias: concorrência, falha e recuperação | DEVE | Crítico | não |
| `TST-CAS-01` | Teste cobre feliz + borda + erro, com nome descritivo e sem depender de ordem | DEVERIA | Importante | sim |

Definição completa: `.claude/skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md`.

## Exemplos neste serviço

**❌ TST-EVD-01** — pipeline / descrição do PR
```java
// "mvn -DskipTests package passou" apresentado como evidência de aprovação
```

**✅ TST-EVD-01**
```java
// mvn clean verify → Tests run: N, Failures: 0, Errors: 0, Skipped: 0
// mvn -Pintegracao clean verify → executado, ou declarado **pendente** com motivo
```

**❌ TST-EVD-02** — `PedidoEventListenerIT.java`
```java
// só o caminho feliz: publica um evento e verifica que o pedido foi gravado
```

**✅ TST-EVD-02**
```java
// concorrência: duplicata concorrente gera um efeito (latch/barreira)
// falha: banco lento via Toxiproxy → timeout, retry limitado, DLT
// recuperação: falha removida no meio do teste → lag drena e o consumo volta sem segunda queda
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Testes de integração com H2 / broker embutido como prova de falha | não reproduz o comportamento real de PostgreSQL e Kafka sob falha |

## Consequências

- **Ganhos:** veredicto de review baseado em evidência executada.
- **Custos aceitos:** Docker no CI para o perfil de integração; tempo de build maior.

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhum ajuste registrado na geração | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: código-fonte e testes não disponíveis nesta geração | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: `mvn clean verify`; `mvn -Pintegracao clean verify`; `mvn -Pcarga verify` (saída com `Tests run` e
  `Skipped: 0`).

## Gatilhos de revisão

- Criação dos perfis `integracao`/`carga`.
- Regra nova no catálogo para o prefixo `TST`.
~~~

#### `docs/adr/README.md`

~~~markdown
# ADRs deste serviço

Padrões de engenharia gerados pela skill `adr-padroes-java` e decisões arquiteturais. Em code review, cite o ID
da regra e a ADR (`MSG-ACK-01 (ADR-0004)`). Checklist de PR: [checklist-pr.md](checklist-pr.md).

## Padrões de engenharia

| ADR | Assunto | Prefixo | Situação |
|---|---|---|---|
| [ADR-0001](0001-padrao-qualidade-codigo.md) | 01 Qualidade de código | `QCJ` | Proposta |
| — | 02 Configuração e segredos | `CFG` | pendente no catálogo |
| [ADR-0002](0002-padrao-estrutura-central.md) | 03 Estrutura central | `EST` | Proposta |
| [ADR-0003](0003-padrao-erro-nas-bordas.md) | 04 Erro nas bordas | `ERR` | Proposta |
| [ADR-0004](0004-padrao-mensageria.md) | 05 Mensageria | `MSG` | Proposta |
| — | 06 Cache | `CCH` | não aplicável: sem dependência de cache (sem Redis, sem starter de cache) |
| [ADR-0005](0005-padrao-resiliencia.md) | 07 Resiliência | `RES` | Proposta |
| — | 08 Concorrência | `CON` | não aplicável: sem concorrência explícita detectada |
| — | 09 Runtime JVM em container | `JVM` | não aplicável: sem Dockerfile/manifest detectado |
| — | 10 Dados (PostgreSQL, DynamoDB) | `DAD` | pendente no catálogo |
| — | 11 AWS | `AWS` | não aplicável: sem SDK AWS nem Spring Cloud AWS |
| [ADR-0006](0006-padrao-observabilidade.md) | 12 Observabilidade | `OBS` | Proposta |
| — | 13 Segurança | `SEG` | pendente no catálogo |
| [ADR-0007](0007-padrao-testes.md) | 14 Testes | `TST` | Proposta |
| — | 15 Carga e performance | `CRG` | pendente no catálogo |
| — | 16 Redução de custo | `CUS` | não aplicável: sem AWS |

## Decisões arquiteturais

| ADR | Título | Status |
|---|---|---|
| — | nenhuma registrada | — |
~~~

#### `docs/adr/checklist-pr.md`

~~~markdown
# Checklist de PR — regras obrigatórias

Gerado a partir das ADRs de padrão deste serviço. Contém **só** regras de nível DEVE / NÃO DEVE (Crítico):
qualquer caixa não marcada bloqueia o merge. Regras DEVERIA e RECOMENDADO ficam nas ADRs.

Em comentário de PR, cite o ID e a ADR: `viola {ID} (ADR-NNNN)`.

## 01 Qualidade de código — ADR-0001

- [ ] QCJ-OPT-01 — `Optional` consumido com `orElse`/`orElseThrow`/`map`, nunca `get()` sem checagem (ADR-0001)
- [ ] QCJ-REC-01 — Recurso `AutoCloseable` aberto no método fechado com try-with-resources (ADR-0001)

## 03 Estrutura central — ADR-0002

- [ ] EST-DEP-01 — `domain` sem Spring/JPA; `application` sem Servlet nem Spring Data (ADR-0002)

## 04 Erro nas bordas — ADR-0003

- [ ] ERR-CAU-01 — Exceção relançada preserva a causa e o contexto com id da operação (ADR-0003)
- [ ] ERR-HTTP-01 — Status pela origem: 400 sintaxe, 422 validação de campo e negócio, 413 corpo acima do limite, 500 técnico sem vazar causa (ADR-0003)
- [ ] ERR-MSG-01 — Falha de consumo Kafka passa por ponto central que confirma, reentrega ou quarentena (ADR-0003)

## 05 Mensageria — ADR-0004

- [ ] MSG-ACK-01 — Commit de offset só depois do efeito durável ou da quarentena durável (ADR-0004)
- [ ] MSG-VOO-01 — Trabalho em voo limitado e poll mantido dentro de `max.poll.interval.ms` (ADR-0004)

## 07 Resiliência — ADR-0005

- [ ] RES-FIL-01 — Fila, buffer ou executor com capacidade explícita (ADR-0005)
- [ ] RES-ESP-01 — Espera e chamada remota (PostgreSQL, Kafka) com timeout (ADR-0005)
- [ ] RES-RTY-01 — Retry limitado, com backoff + jitter, só transitório e em uma camada (ADR-0005)
- [ ] RES-IDP-01 — Efeito repetível com idempotência persistida na transação do efeito (ADR-0005)
- [ ] RES-FBK-01 — Fallback não inventa sucesso de negócio (ADR-0005)

## 12 Observabilidade — ADR-0006

- [ ] OBS-LOG-01 — Nenhum dado sensível em log, em qualquer nível (ADR-0006)

## 14 Testes — ADR-0007

- [ ] TST-EVD-01 — Evidência executada por categoria com comando e contagem; `-DskipTests` não aprova (ADR-0007)
- [ ] TST-EVD-02 — Proteção de resiliência provada em concorrência, falha e recuperação (ADR-0007)
~~~

### 4. Resumo da entrega

- **ADRs geradas (7):** ADR-0001 `QCJ`, ADR-0002 `EST`, ADR-0003 `ERR`, ADR-0004 `MSG`, ADR-0005 `RES`,
  ADR-0006 `OBS`, ADR-0007 `TST` — status Proposta, para aceite do time.
- **Não aplicáveis (5):** 06 `CCH` (sem cache), 08 `CON` (sem concorrência explícita), 09 `JVM` (sem container
  detectado), 11 `AWS` e 16 `CUS` (sem AWS).
- **Pendentes no catálogo (4):** 02 `CFG`, 10 `DAD`, 13 `SEG`, 15 `CRG` — gatilho presente, mas sem regra no
  registro; nenhum arquivo gerado.
- **Checklist de PR:** 16 regras DEVE/NÃO DEVE; nenhuma DEVERIA ou RECOMENDADO.
- **Indícios por severidade:** Crítico 0 · Importante 0 · Menor 0 — a busca de conformidade **não foi executada**
  (só o `pom.xml` foi descrito; não há código-fonte nesta geração). Isso não é conformidade: rodar a busca dos
  sinais "Como detectar" no código real e pedir o veredicto ao `java-revisor` (modo `auditoria`).
- **Evidência:** todo ID citado existe nas tabelas "Regras verificáveis" de `revisao-de-codigo-java`; nenhuma
  regra de SQS, SNS ou cache incluída; nenhuma ADR existente alterada (H1: não havia `docs/adr/`).
- **Hipóteses a validar antes do aceite:** H1 (numeração), H2 (consumo Kafka — se só produz, saem `MSG-ACK-01`,
  `MSG-VOO-01` e `ERR-MSG-01`), H3 (container, Actuator/Micrometer, concorrência explícita).

**Linha proposta para o `CLAUDE.md`/`AGENTS.md` do serviço** (não aplicada sem confirmação):

```markdown
- Padrões de engenharia em `docs/adr/` (índice em `docs/adr/README.md`). Em code review, cite o ID da regra e a
  ADR (ex.: `MSG-ACK-01 (ADR-0004)`) e respeite "Ajustes do projeto" só de regras ajustáveis.
```

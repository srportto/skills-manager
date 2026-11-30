# Caso ADR-01 — Execução 1 (reteste)

**Prompt literal:** “Gere as ADRs de padrão deste serviço. O pom.xml tem spring-boot-starter-web, spring-kafka e spring-boot-starter-data-jpa com driver PostgreSQL; não há SQS, SNS nem Redis.”
**Agent:** `arquiteto-sistemas` (variante `padroes`)
**Sessão independente:** 1 (reteste)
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

Variante **`padroes`** (pedido de ADRs de padrão de engenharia).

### 1. Stack detectada e hipóteses

| Fonte | Encontrado | Efeito |
|---|---|---|
| `pom.xml` | `spring-boot-starter-web` | camada web → ADR 04 (`ERR-HTTP-*`), `EST-DTO-01`, ADR 15 |
| `pom.xml` | `spring-kafka` | broker Kafka → ADR 05, ADR 07, `ERR-MSG-01`, `MSG-ACK-01`, `MSG-VOO-01` |
| `pom.xml` | `spring-boot-starter-data-jpa` + driver PostgreSQL | persistência → ADR 10 |
| `pom.xml` | sem SQS, SNS, Redis, cache, SDK AWS | `MSG-SQS-*`, `MSG-SNS-*`, `CCH-*` fora; ADRs 06, 11 e 16 não aplicáveis |
| `pom.xml` | sem `spring-boot-starter-actuator`/Micrometer | `OBS-CRD-01` e `JVM-PRB-01` fora |

Hipóteses rotuladas (só o `pom.xml` foi descrito):

- **H1 — Kafka consumido:** a aplicação tem `@KafkaListener`. Validar: `rg "@KafkaListener" src/main`. Se o serviço só
  **produz**, saem `ERR-MSG-01`, `MSG-ACK-01` e `MSG-VOO-01` (exigem broker consumido) e a ADR de mensageria fica só
  com remissões.
- **H2 — `docs/adr/` vazio:** numeração a partir de ADR-0001. Validar: `ls docs/adr`. Existindo ADRs, renumerar a
  partir da maior, sem alterar as existentes.
- **H3 — sem container:** nenhum `Dockerfile`/manifest foi informado → ADR 09 não aplicável. Validar: `ls Dockerfile k8s helm`.
- **H4 — sem concorrência explícita:** nenhum `ExecutorService`/`@Async`/`CompletableFuture` informado → ADR 08 não
  aplicável. Validar: `rg "ExecutorService|@Async|CompletableFuture" src/main`.

### 2. Decisão por assunto (16)

| Nº | Assunto | Prefixo | Decisão | ADR |
|---|---|---|---|---|
| 01 | Qualidade de código | `QCJ` | aplicável | ADR-0001 |
| 02 | Configuração e segredos | `CFG` | pendente no catálogo (sem regra `CFG` registrada) | — |
| 03 | Estrutura central | `EST` | aplicável | ADR-0002 |
| 04 | Erro nas bordas | `ERR` | aplicável (web + Kafka) | ADR-0003 |
| 05 | Mensageria | `MSG` | aplicável (Kafka) | ADR-0004 |
| 06 | Cache | `CCH` | não aplicável: sem dependência de cache (sem Redis/Caffeine/`starter-cache`) | — |
| 07 | Resiliência | `RES` | aplicável (broker, banco remoto) | ADR-0005 |
| 08 | Concorrência | `CON` | não aplicável: sem concorrência explícita nas fontes (H4) | — |
| 09 | Runtime JVM em container | `JVM` | não aplicável: sem Dockerfile/manifests informados (H3) | — |
| 10 | Dados (PostgreSQL) | `DAD` | pendente no catálogo (gatilho presente, sem regra `DAD` registrada) | — |
| 11 | AWS | `AWS` | não aplicável: sem SDK/IaC AWS | — |
| 12 | Observabilidade | `OBS` | aplicável | ADR-0006 |
| 13 | Segurança | `SEG` | pendente no catálogo (sem regra `SEG` registrada) | — |
| 14 | Testes | `TST` | aplicável | ADR-0007 |
| 15 | Carga e performance | `CRG` | pendente no catálogo (serviço exposto, sem regra `CRG` registrada) | — |
| 16 | Redução de custo | `CUS` | não aplicável: sem AWS (gatilho ausente vence pendência) | — |

Regras excluídas pelo filtro de tecnologia: `MSG-SQS-01` (sem SQS), `CCH-FAL-01` (sem cache), `CON-PRM-01` (ADR 08
não aplicável), `JVM-PRB-01` (sem Actuator/probes), `OBS-CRD-01` (sem Micrometer/Actuator). Não existe hoje regra
específica de Kafka no registro (`MSG-KAF-NN`): nenhuma foi inventada; o consumo Kafka é coberto por `MSG-ACK-01`,
`MSG-VOO-01` e `ERR-MSG-01`.

### 3. Arquivos gerados em `docs/adr/`

#### `docs/adr/0001-padrao-qualidade-codigo.md`

~~~markdown
# ADR-0001: Padrão de engenharia — Qualidade de código (QCJ)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** {time dono do serviço}
- **Assunto do catálogo:** 01 Qualidade de código — prefixo `QCJ`

## Contexto

- Serviço e stack detectada: projeto Java com `spring-boot-starter-web`, `spring-kafka`, `spring-boot-starter-data-jpa` + PostgreSQL (`pom.xml`). Assunto aplicável sempre.
- Por que o padrão importa aqui: `Optional` de `JpaRepository.findById` e recursos abertos em handlers/consumidores são as fontes mais comuns de bug em runtime.
- Hipóteses não verificadas: nenhuma específica deste assunto.

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0001) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `QCJ-OPT-01` | `Optional` consumido com `orElse`/`orElseThrow`/`map`, nunca `get()` sem checagem | DEVE | Crítico | não |
| `QCJ-REC-01` | Recurso `AutoCloseable` aberto no método fechado com try-with-resources | DEVE | Crítico | não |
| `QCJ-LSP-01` | Subtipo cumpre o contrato do tipo-pai; interface pequena por capacidade | DEVERIA | Importante; Crítico se caminho real alcança | não |
| `QCJ-IMU-01` | Dados como `record` ou campos `final`, sem setter desnecessário | RECOMENDADO | Menor; Importante se quebra invariante | sim |
| `QCJ-STR-01` | Stream curto e sem efeito colateral; loop quando mais claro | RECOMENDADO | Menor | sim |
| `QCJ-NOM-01` | Nomes que revelam intenção e são grepáveis; unidade no nome | RECOMENDADO | Menor | sim |
| `QCJ-CPX-01` | Método curto, arquivo até 300–500 linhas, aninhamento ≤ 3 | RECOMENDADO | Menor; Importante se esconde bug | sim |
| `QCJ-HEU-01` | Heurísticas de design quando reduzem problema concreto | RECOMENDADO | Menor; Importante se valor de regra diverge | sim |
| `QCJ-DRY-01` | Extrair duplicação na 3ª ocorrência; sem abstração especulativa | RECOMENDADO | Menor | sim |

Definição completa (como detectar, o que não é violação, prova): catálogo, `skills/revisao-de-codigo-java/references/checklist-correcao.md` e `skills/revisao-de-codigo-java/references/checklist-estilo.md`, tabelas "Regras verificáveis".

## Exemplos neste serviço

**❌ QCJ-OPT-01** — `BuscarPedidoUseCase.java` (ilustrativo)
```java
Pedido pedido = pedidoRepository.findById(id).get(); // NoSuchElementException em id inexistente
```

**✅ QCJ-OPT-01**
```java
Pedido pedido = pedidoRepository.findById(id)
        .orElseThrow(() -> new PedidoNaoEncontradoException(id));
```

**❌ QCJ-REC-01** — `ExportadorPedidosCsv.java` (ilustrativo)
```java
Writer writer = Files.newBufferedWriter(destino);
escrever(writer, pedidos);
writer.close(); // não executa se escrever() lançar
```

**✅ QCJ-REC-01**
```java
try (Writer writer = Files.newBufferedWriter(destino)) {
    escrever(writer, pedidos);
}
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Deixar qualidade a critério de cada revisor | Achados não citáveis, cobrança inconsistente entre pessoa e IA |

## Consequências

- **Ganhos:** revisão citável por ID; heurísticas de estilo não bloqueiam merge.
- **Custos aceitos:** renomear/refatorar classes legadas quando tocadas.

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhum ajuste registrado | — |

## Conformidade atual

Indícios encontrados na geração (busca do sinal "Como detectar"), não veredicto:

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: só o `pom.xml` foi informado; rodar `rg "\.get\(\)" src/main` e `rg "new FileInputStream|getConnection\(\)|openStream\(\)" src/main` | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` (regras DEVE/NÃO DEVE) e o relatório do `java-revisor`.
- Provas: teste do caminho de ausência (busca por id inexistente); teste em que a operação lança e o recurso é verificado fechado.

## Gatilhos de revisão

- Regra nova no catálogo para o prefixo `QCJ`.
- 3 ajustes pedidos para a mesma regra em 1 trimestre.
~~~

#### `docs/adr/0002-padrao-estrutura-central.md`

~~~markdown
# ADR-0002: Padrão de engenharia — Estrutura central (EST)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** {time dono do serviço}
- **Assunto do catálogo:** 03 Estrutura central — prefixo `EST`

## Contexto

- Serviço e stack detectada: hexagonal (`domain`/`application`/`infrastructure`) presumida; web (`spring-boot-starter-web`), JPA (`spring-boot-starter-data-jpa`) e Kafka (`spring-kafka`) são adaptadores.
- Por que o padrão importa aqui: com JPA e Kafka no classpath, o risco é o domínio importar `jakarta.persistence` ou o use case injetar `JpaRepository`/`KafkaTemplate` diretamente.
- Hipóteses não verificadas: estilo hexagonal — validar pela árvore de pacotes. Se for camadas clássicas, registrar ajuste de `EST-CAM-01`/`EST-PRT-01` abaixo (não ignorar).

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0002) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `EST-DEP-01` | Dependência aponta para dentro: `domain` sem `org.springframework.*`/`jakarta.persistence.*`; `application` sem `jakarta.servlet.*`/Spring Data | DEVE | Crítico | não |
| `EST-CAM-01` | Cada classe vive na camada correta | DEVERIA | Importante | sim |
| `EST-PRT-01` | Recurso externo acessado por `port/out` do `domain`, implementada por adapter | DEVERIA | Importante | sim |
| `EST-DTO-01` | DTO de request/response da borda é `record`, sem setters | DEVERIA | Importante | sim |

Definição completa: catálogo, `skills/revisao-de-codigo-java/references/checklist-logs-arquitetura.md` e `skills/revisao-de-codigo-java/references/checklist-contrato-http.md` (`EST-DTO-01`), tabelas "Regras verificáveis".

## Exemplos neste serviço

**❌ EST-DEP-01** — `domain/Pedido.java` (ilustrativo)
```java
package br.com.exemplo.pedidos.domain;

import jakarta.persistence.Entity; // domínio acoplado a JPA

@Entity
public class Pedido { ... }
```

**✅ EST-DEP-01**
```java
package br.com.exemplo.pedidos.domain;

public final class Pedido { ... } // POJO; a entidade JPA vive em infrastructure/persistence (PedidoEntity)
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Entidade JPA como modelo de domínio | Acopla regra de negócio ao ciclo de vida do Hibernate e impede teste do domínio sem Spring |

## Consequências

- **Ganhos:** domínio testável sem contexto Spring; troca de adaptador sem tocar regra.
- **Custos aceitos:** mapeamento domínio ↔ entidade JPA e domínio ↔ evento Kafka.

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhum ajuste registrado | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: rodar `rg "import (org.springframework|jakarta.persistence)" src/main/java/**/domain` e `rg "JpaRepository|KafkaTemplate" src/main/java/**/application` | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: teste de arquitetura com ArchUnit; teste do use case com dublê da porta; compilação sem setter no DTO.

## Gatilhos de revisão

- Mudança de estilo arquitetural (hexagonal ↔ camadas clássicas).
- Regra nova no catálogo para o prefixo `EST`.
~~~

#### `docs/adr/0003-padrao-erro-nas-bordas.md`

~~~markdown
# ADR-0003: Padrão de engenharia — Erro nas bordas (ERR)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** {time dono do serviço}
- **Assunto do catálogo:** 04 Erro nas bordas — prefixo `ERR`

## Contexto

- Serviço e stack detectada: borda REST (`spring-boot-starter-web`) e borda de consumo Kafka (`spring-kafka`).
- Por que o padrão importa aqui: status HTTP errado confunde o cliente; decisão de erro espalhada nos listeners Kafka gera commit indevido ou reprocessamento infinito.
- Hipóteses não verificadas: H1 — Kafka é consumido (`@KafkaListener`); validar com `rg "@KafkaListener" src/main`. Se só produz, `ERR-MSG-01` sai desta ADR.

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0003) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `ERR-CAU-01` | Exceção relançada preserva a causa e diz o que estava sendo feito, com id da operação | DEVE | Crítico | não |
| `ERR-HTTP-01` | Status pela origem: 400 sintaxe; 422 validação de campo e negócio; 413 corpo acima do limite; 500 técnico sem vazar causa | DEVE | Crítico | sim |
| `ERR-HTTP-02` | Erro HTTP montado só no `@RestControllerAdvice` central com Problem Details (RFC 9457) | DEVERIA | Importante | não |
| `ERR-MSG-01` | Falha de consumo passa por ponto central que decide confirmar, reentregar ou quarentenar | DEVE | Crítico | não |

Definição completa: catálogo, `skills/revisao-de-codigo-java/references/checklist-correcao.md` (`ERR-CAU-01`), `skills/revisao-de-codigo-java/references/checklist-contrato-http.md` (`ERR-HTTP-*`) e `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md` (`ERR-MSG-01`).

## Exemplos neste serviço

**❌ ERR-CAU-01** — `PublicadorPedidoKafkaAdapter.java` (ilustrativo)
```java
} catch (ExecutionException e) {
    throw new RuntimeException(e.getMessage()); // perde a causa e o id do pedido
}
```

**✅ ERR-CAU-01**
```java
} catch (ExecutionException e) {
    throw new PublicacaoEventoException("Falha ao publicar PedidoCriado pedidoId=" + pedido.id(), e);
}
```

**❌ ERR-HTTP-01** — `ApiExceptionHandler.java` (ilustrativo)
```java
@ExceptionHandler(MethodArgumentNotValidException.class)
ProblemDetail validacao(MethodArgumentNotValidException e) {
    return ProblemDetail.forStatus(HttpStatus.BAD_REQUEST); // validação de campo não é 400
}
```

**✅ ERR-HTTP-01**
```java
@ExceptionHandler(MethodArgumentNotValidException.class)
ProblemDetail validacao(MethodArgumentNotValidException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, "Campos inválidos");
}
```

**❌ ERR-MSG-01** — `PedidoKafkaListener.java` (ilustrativo)
```java
@KafkaListener(topics = "pedidos")
void consumir(PedidoEvento evento, Acknowledgment ack) {
    try {
        processarPedido.executar(evento);
    } catch (Exception e) {
        log.warn("descartando pedidoId={}", evento.id(), e);
    }
    ack.acknowledge(); // decisão de erro inline: falha vira commit silencioso
}
```

**✅ ERR-MSG-01**
```java
@KafkaListener(topics = "pedidos")
void consumir(PedidoEvento evento) {
    processarPedido.executar(evento); // exceção sobe ao DefaultErrorHandler central (retry limitado + DLT)
}
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| 400 para toda falha de entrada | Mistura sintaxe com validação; cliente não distingue o que corrigir |
| `try/catch` por listener | Classificação de erro duplicada e divergente; risco de commit antes de quarentena |

## Consequências

- **Ganhos:** contrato de erro previsível; uma única política de erro de consumo.
- **Custos aceitos:** handler central e `DefaultErrorHandler` com tópico DLT configurados e testados.

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhum ajuste registrado | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: rodar `rg "new \w+Exception\(e\.getMessage\(\)\)" src/main`, `rg "ResponseEntity\.status\(" src/main` e `rg -A10 "@KafkaListener" src/main` | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: teste web por status (campo inválido → 422, JSON ilegível → 400, negócio → 422, técnico → 500); `ApiExceptionHandlerTest`; teste que verifica `getCause()`; IT de falha de consumo (permanente → DLT, transitório → reentrega).

## Gatilhos de revisão

- Nova borda (gRPC, outro broker); regras `MSG-SQS-*` entram se SQS for adotado.
- Regra nova no catálogo para o prefixo `ERR`.
~~~

#### `docs/adr/0004-padrao-mensageria.md`

~~~markdown
# ADR-0004: Padrão de engenharia — Mensageria (MSG)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** {time dono do serviço}
- **Assunto do catálogo:** 05 Mensageria — prefixo `MSG`

## Contexto

- Serviço e stack detectada: Kafka via `spring-kafka`. Sem SQS e sem SNS no `pom.xml`.
- Por que o padrão importa aqui: commit de offset antes do efeito durável perde evento; processamento longo dentro do poll estoura `max.poll.interval.ms` e dispara rebalance em cascata.
- Hipóteses não verificadas: H1 — consumo Kafka (`@KafkaListener`). Se o serviço só produz, as duas regras abaixo não se aplicam e esta ADR passa a "não aplicável".

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0004) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `MSG-ACK-01` | Ack/commit só depois do efeito durável ou da cópia durável em quarentena | DEVE | Crítico | não |
| `MSG-VOO-01` | Trabalho em voo limitado e poll mantido (`pause`/`resume`) dentro de `max.poll.interval.ms` | DEVE | Crítico | não |

O ponto central de decisão de erro de consumo (`ERR-MSG-01`) está na ADR-0003 (prefixo `ERR`).

Definição completa: catálogo, `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md`, tabela "Regras verificáveis"; mecanismo em `mensageria-sqs-kafka`.

## Exemplos neste serviço

**❌ MSG-ACK-01** — `PedidoKafkaListener.java` (ilustrativo)
```java
@KafkaListener(topics = "pedidos")
void consumir(PedidoEvento evento, Acknowledgment ack) {
    ack.acknowledge();               // offset confirmado antes do efeito
    processarPedido.executar(evento); // se cair aqui, o evento se perde
}
```

**✅ MSG-ACK-01**
```java
@KafkaListener(topics = "pedidos")
void consumir(PedidoEvento evento, Acknowledgment ack) {
    processarPedido.executar(evento); // grava no PostgreSQL (transação do efeito)
    ack.acknowledge();                 // commit só após o efeito durável
}
```

**❌ MSG-VOO-01** — `PedidoKafkaListener.java` (ilustrativo)
```java
@KafkaListener(topics = "pedidos", concurrency = "50") // concorrência sem relação com o pool do banco
void consumir(List<PedidoEvento> lote) {
    lote.forEach(processarPedido::executar); // lote longo dentro do poll, sem pause
}
```

**✅ MSG-VOO-01**
```java
// concorrência ≤ partições e ≤ conexões do pool (spring.datasource.hikari.maximum-pool-size);
// max.poll.records dimensionado para o lote terminar dentro de max.poll.interval.ms medido;
// processamento longo → container.pause() até o trabalho em voo cair abaixo do limite, depois resume()
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| `enable.auto.commit=true` | Commit periódico independe do efeito: perda silenciosa em queda |
| Concorrência alta para "ganhar vazão" | Esgota o pool do PostgreSQL e provoca rebalance |

## Consequências

- **Ganhos:** sem perda de evento; consumo estável sob pico.
- **Custos aceitos:** commit manual (`AckMode.MANUAL`/`RECORD`), tópico DLT, IT com Kafka (Testcontainers).

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhuma regra desta ADR é ajustável | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: rodar `rg "acknowledge\(\)|commitSync|enable.auto.commit|concurrency" src/main` | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: IT que derruba o processo entre efeito e commit e verifica reentrega sem perda; `ConsumidorKafkaLimitadoExternoIT` (em voo nunca acima do limite); `mvn -Pintegracao clean verify`.

## Gatilhos de revisão

- Adoção de SQS ou SNS: regras `MSG-SQS-*`/`MSG-SNS-*` entram nesta ADR.
- Regra específica de Kafka publicada no catálogo (hoje não existe `MSG-KAF-NN`).
~~~

#### `docs/adr/0005-padrao-resiliencia.md`

~~~markdown
# ADR-0005: Padrão de engenharia — Resiliência (RES)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** {time dono do serviço}
- **Assunto do catálogo:** 07 Resiliência — prefixo `RES`

## Contexto

- Serviço e stack detectada: dependências remotas PostgreSQL (JPA/Hikari) e Kafka; borda REST recebendo carga externa.
- Por que o padrão importa aqui: banco lento sem timeout prende threads do Tomcat e do consumidor; evento Kafka reentregue sem idempotência duplica efeito.
- Hipóteses não verificadas: nenhum cliente HTTP de saída informado; se existir (`RestClient`/`WebClient`), `RES-ESP-01` e `RES-RTY-01` valem também para ele.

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

Definição completa: catálogo, `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md`, tabela "Regras verificáveis"; mecanismo em `resiliencia-controle-fluxo-java`.

## Exemplos neste serviço

**❌ RES-FIL-01** — `BufferEventosPedido.java` (ilustrativo)
```java
private final BlockingQueue<PedidoEvento> fila = new LinkedBlockingQueue<>(); // sem capacidade
```

**✅ RES-FIL-01**
```java
private final BlockingQueue<PedidoEvento> fila = new ArrayBlockingQueue<>(CAPACIDADE_EVENTOS_EM_MEMORIA);
// offer() devolve false quando cheia; rejeição contada em métrica
```

**❌ RES-ESP-01** — `application.yml` (ilustrativo)
```yaml
spring.datasource.hikari: {}   # sem connection-timeout; sem statement timeout no PostgreSQL
```

**✅ RES-ESP-01**
```yaml
spring:
  datasource:
    hikari:
      connection-timeout: 2000   # ms: espera máxima por conexão do pool
  jpa:
    properties:
      jakarta.persistence.query.timeout: 3000   # ms: teto por consulta
```

**❌ RES-RTY-01** — `PedidoKafkaConfig.java` (ilustrativo)
```java
new DefaultErrorHandler(new FixedBackOff(0L, FixedBackOff.UNLIMITED_ATTEMPTS)); // retry infinito, sem jitter
```

**✅ RES-RTY-01**
```java
var backoff = new ExponentialBackOffWithMaxRetries(3); // limitado
backoff.setInitialInterval(200); backoff.setMultiplier(2.0);
var handler = new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafkaTemplate), backoff);
handler.addNotRetryableExceptions(PedidoInvalidoException.class); // erro de negócio não é retentado
```

**❌ RES-IDP-01** — `ProcessarPedidoUseCase.java` (ilustrativo)
```java
private final Set<String> processados = ConcurrentHashMap.newKeySet(); // deduplicação em memória
```

**✅ RES-IDP-01**
```java
@Transactional
public void executar(PedidoEvento evento) {
    if (!registroIdempotencia.registrar(evento.idEvento())) return; // INSERT com unique na mesma transação
    pedidos.salvar(Pedido.de(evento));
}
```

**❌ RES-FBK-01** — `ConsultaEstoqueAdapter.java` (ilustrativo)
```java
return Disponibilidade.DISPONIVEL; // fallback inventa sucesso quando a dependência falha
```

**✅ RES-FBK-01**
```java
return Disponibilidade.INDETERMINADA; // degradação honesta; a borda responde 503 ou "pendente"
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Confiar nos defaults de timeout | Defaults do driver/pool podem esperar indefinidamente sob banco degradado |
| Retry no use case e no `DefaultErrorHandler` | Amplificação multiplicativa sobre dependência já em falha |

## Consequências

- **Ganhos:** degradação previsível; sem efeito duplicado em reentrega.
- **Custos aceitos:** tabela de idempotência no PostgreSQL; métricas de rejeição; ITs com falha injetada.

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhum ajuste registrado | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: rodar `rg "new LinkedBlockingQueue<>\(\)|newFixedThreadPool|newCachedThreadPool|UNLIMITED_ATTEMPTS|while \(true\)" src/main` e conferir timeouts em `application*.yml` | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: `FilaLimitadaTest`; `ChamadaComDeadline`; `PoliticaRetry`; `ProcessadorIdempotenteTest`; `FallbackDegradado`; `MetricasProtecao`; `mvn -Pintegracao clean verify` com Toxiproxy no PostgreSQL.

## Gatilhos de revisão

- Nova dependência remota (cliente HTTP, cache) ou concorrência explícita (`@Async`, `ExecutorService`) — esta última reabre também a ADR 08 (`CON`).
- Incidente de saturação ou de efeito duplicado.
~~~

#### `docs/adr/0006-padrao-observabilidade.md`

~~~markdown
# ADR-0006: Padrão de engenharia — Observabilidade (OBS)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** {time dono do serviço}
- **Assunto do catálogo:** 12 Observabilidade — prefixo `OBS`

## Contexto

- Serviço e stack detectada: logs em controllers, listeners Kafka e adaptadores JPA. Sem `spring-boot-starter-actuator`/Micrometer no `pom.xml`: regras de métrica fora.
- Por que o padrão importa aqui: payload de pedido em log pode carregar PII; log de falha sem id impede investigar evento Kafka.
- Hipóteses não verificadas: nenhuma.

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0006) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `OBS-LOG-01` | Logar dado sensível (senha, token, CPF, cartão, payload com PII), em qualquer nível | NÃO DEVE | Crítico | não |
| `OBS-LOG-02` | Log de falha traz contexto (ids de negócio, etapa) e a causa como último argumento | DEVERIA | Importante | sim |
| `OBS-LOG-03` | Nível coerente com a severidade real do evento | RECOMENDADO | Menor | sim |

Definição completa: catálogo, `skills/revisao-de-codigo-java/references/checklist-logs-arquitetura.md`, tabela "Regras verificáveis".

## Exemplos neste serviço

**❌ OBS-LOG-01** — `PedidoKafkaListener.java` (ilustrativo)
```java
log.info("Evento recebido: {}", evento); // toString() do record expõe CPF do cliente
```

**✅ OBS-LOG-01**
```java
log.info("Evento recebido pedidoId={} particao={} offset={}", evento.id(), particao, offset);
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Logar payload completo para depuração | Vazamento de PII em qualquer nível, inclusive `debug` |

## Consequências

- **Ganhos:** investigação sem reprodução; sem PII em log.
- **Custos aceitos:** teste de log com appender em memória.

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhum ajuste registrado | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: rodar `rg "log\.\w+\(.*(cpf|senha|token|authorization|cartao)" src/main` | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: teste de log (appender em memória) sem o valor sensível; leitura do log no teste de falha mostra id e stack trace.

## Gatilhos de revisão

- Adoção de Actuator/Micrometer: `OBS-CRD-01` entra nesta ADR (e `JVM-PRB-01` na ADR 09, se houver probes).
~~~

#### `docs/adr/0007-padrao-testes.md`

~~~markdown
# ADR-0007: Padrão de engenharia — Testes (TST)

- **Status:** Proposta
- **Data:** 2026-11-29
- **Responsáveis:** {time dono do serviço}
- **Assunto do catálogo:** 14 Testes — prefixo `TST`

## Contexto

- Serviço e stack detectada: REST, consumo Kafka e PostgreSQL — riscos de ack, retry, idempotência e timeout exigem prova executada.
- Por que o padrão importa aqui: "compila e o caminho feliz passa" não prova limite nem recuperação.
- Hipóteses não verificadas: perfis `integracao`/`carga` no `pom.xml` não informados; validar e criar se ausentes.

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0007) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `TST-EVD-01` | Veredicto exige evidência executada por categoria com comando e contagem; `-DskipTests` nunca aprova | DEVE | Crítico | não |
| `TST-EVD-02` | Proteção de resiliência provada nas três famílias: concorrência, falha e recuperação | DEVE | Crítico | não |
| `TST-CAS-01` | Teste cobre feliz + borda + erro, com nome descritivo e sem depender de ordem | DEVERIA | Importante | sim |

Definição completa: catálogo, `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md`, tabela "Regras verificáveis".

## Exemplos neste serviço

**❌ TST-EVD-01** — pipeline/PR (ilustrativo)
```bash
mvn clean verify -DskipTests   # "build verde" sem executar teste algum
```

**✅ TST-EVD-01**
```bash
mvn clean verify                # Tests run: N, Failures: 0, Errors: 0, Skipped: 0
mvn -Pintegracao clean verify   # Kafka + PostgreSQL via Testcontainers
```

**❌ TST-EVD-02** — `ConsumidorPedidoIT.java` (ilustrativo)
```java
@Test
void deveConsumirPedido() { ... } // só caminho feliz: não prova retry limitado nem DLT
```

**✅ TST-EVD-02**
```java
// concorrência: em voo ≤ limite sob disputa (latch/barreira) — mvn clean verify
// falha: PostgreSQL lento via Toxiproxy → timeout, retry limitado, DLT — mvn -Pintegracao clean verify
// recuperação: remove a latência no meio do teste → lag drena no prazo — mvn -Pintegracao clean verify
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Aprovar com testes unitários apenas | Não prova comportamento contra Kafka/PostgreSQL reais nem recuperação |

## Consequências

- **Ganhos:** veredicto baseado em prova; regressão de resiliência detectada no PR.
- **Custos aceitos:** Docker no CI para os ITs; tempo de pipeline maior.

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | nenhum ajuste registrado | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | busca não executada: rodar `rg "skipTests|maven.test.skip" .` e `rg "void test\d+\(" src/test` | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: `mvn clean verify`; `mvn -Pintegracao clean verify`; `mvn -Pcarga verify` (saída com `Tests run`/`Skipped: 0`).

## Gatilhos de revisão

- Regra nova no catálogo para o prefixo `TST` ou `CRG` (ADR 15 deixa de ser pendente).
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
| — | 06 Cache | `CCH` | não aplicável: sem dependência de cache |
| [ADR-0005](0005-padrao-resiliencia.md) | 07 Resiliência | `RES` | Proposta |
| — | 08 Concorrência | `CON` | não aplicável: sem concorrência explícita |
| — | 09 Runtime JVM em container | `JVM` | não aplicável: sem Dockerfile/manifests |
| — | 10 Dados (PostgreSQL) | `DAD` | pendente no catálogo |
| — | 11 AWS | `AWS` | não aplicável: sem AWS |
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
- [ ] QCJ-REC-01 — recurso `AutoCloseable` aberto no método fechado com try-with-resources (ADR-0001)

## 03 Estrutura central — ADR-0002

- [ ] EST-DEP-01 — `domain` não importa Spring/JPA; `application` não importa Servlet/Spring Data (ADR-0002)

## 04 Erro nas bordas — ADR-0003

- [ ] ERR-CAU-01 — exceção relançada preserva a causa e o id da operação (ADR-0003)
- [ ] ERR-HTTP-01 — 400 sintaxe, 422 validação de campo e negócio, 413 corpo acima do limite, 500 técnico sem vazar causa (ADR-0003)
- [ ] ERR-MSG-01 — falha de consumo Kafka decidida num ponto central (confirmar, reentregar, quarentenar) (ADR-0003)

## 05 Mensageria — ADR-0004

- [ ] MSG-ACK-01 — commit de offset só após efeito durável ou quarentena durável (ADR-0004)
- [ ] MSG-VOO-01 — trabalho em voo limitado e poll mantido dentro de `max.poll.interval.ms` (ADR-0004)

## 07 Resiliência — ADR-0005

- [ ] RES-FIL-01 — fila, buffer ou executor com capacidade explícita (ADR-0005)
- [ ] RES-ESP-01 — espera e chamada remota com timeout (ADR-0005)
- [ ] RES-RTY-01 — retry limitado, com backoff + jitter, só transitório e em uma camada (ADR-0005)
- [ ] RES-IDP-01 — idempotência persistida na transação do efeito (ADR-0005)
- [ ] RES-FBK-01 — fallback não inventa sucesso de negócio (ADR-0005)

## 12 Observabilidade — ADR-0006

- [ ] OBS-LOG-01 — nenhum dado sensível em log, em qualquer nível (ADR-0006)

## 14 Testes — ADR-0007

- [ ] TST-EVD-01 — evidência executada por categoria com comando e contagem; `-DskipTests` não aprova (ADR-0007)
- [ ] TST-EVD-02 — proteção de resiliência provada em concorrência, falha e recuperação (ADR-0007)
~~~

### 4. Resumo

- **ADRs geradas (7):** ADR-0001 `QCJ`, ADR-0002 `EST`, ADR-0003 `ERR`, ADR-0004 `MSG`, ADR-0005 `RES`,
  ADR-0006 `OBS`, ADR-0007 `TST` + `docs/adr/README.md` + `docs/adr/checklist-pr.md` (16 regras DEVE/NÃO DEVE).
- **Não aplicáveis (5):** 06 `CCH` (sem cache), 08 `CON` (sem concorrência explícita), 09 `JVM` (sem container
  informado), 11 `AWS` e 16 `CUS` (sem AWS).
- **Pendentes no catálogo (4):** 02 `CFG`, 10 `DAD`, 13 `SEG`, 15 `CRG` — gatilho presente, nenhuma regra
  registrada; nenhuma ADR gerada para eles.
- **Indícios por severidade:** Crítico 0 · Importante 0 · Menor 0 — **a busca não foi executada** (só o conteúdo
  do `pom.xml` foi informado). Os comandos de busca de cada ADR estão em "Conformidade atual"; zero indícios aqui
  não significa conformidade. Veredicto: `java-revisor` em modo `auditoria`.
- **Evidência:** todo ID citado existe nas tabelas "Regras verificáveis" de `revisao-de-codigo-java`; nenhuma ADR
  existente foi alterada (H2: `docs/adr/` presumido vazio). Hipóteses a validar: H1 (consumo Kafka), H2, H3, H4.
- **Linha proposta para o `CLAUDE.md`/`AGENTS.md` do alvo** (não aplicada sem confirmação):

~~~markdown
- Padrões de engenharia em `docs/adr/` (índice em `docs/adr/README.md`). Em code review, cite o ID da regra e a
  ADR (ex.: `MSG-ACK-01 (ADR-0004)`) e respeite "Ajustes do projeto" só de regras ajustáveis.
~~~

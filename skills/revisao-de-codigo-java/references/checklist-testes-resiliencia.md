# Checklist 8 — Testes, evidência executada e resiliência

Leia este arquivo ao revisar testes (nomes, bordas, independência), ao montar a tabela de evidência de um veredicto, ou ao varrer fila/espera/retry/ack sem limite. Mecanismos de resiliência: `resiliencia-controle-fluxo-java`; provas: `testes-sistemas-java`.

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md). Regras de
mensageria: [checklist-mensageria](checklist-mensageria.md); de cache: [checklist-cache](checklist-cache.md).

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `TST-CAS-01` | Teste cobre feliz + borda + erro, com nome descritivo e sem depender de ordem ou de estado de outro teste | DEVERIA | Importante | sim | `void test1()`; só caminho feliz; campo estático mutável compartilhado entre testes | `assertEquals`/`assertThrows` (JUnit 5 puro) em vez de AssertJ | O próprio teste rodando isolado (`-Dtest=Classe#metodo`) |
| `TST-EVD-01` | Veredicto exige evidência executada por categoria (compilação, unitários, integração, carga) com comando e contagem; `-DskipTests` nunca aprova | DEVE | Crítico | não | relatório sem contagem; `-DskipTests`/`-Dmaven.test.skip`; `Skipped` > 0 em teste do risco | Categoria declarada como **pendente** (sem aprovar) | Saída do `mvn` com `Tests run`/`Skipped: 0` |
| `TST-EVD-02` | Proteção de resiliência é provada nas três famílias: concorrência, falha e recuperação | DEVE | Crítico | não | limite/retry/breaker/ack novo sem teste com latch/barreira, sem falha injetada ou sem remoção da falha no meio | Código sem fluxo concorrente, dependência remota ou fila (proporcionalidade) | `mvn clean verify`; `mvn -Pintegracao clean verify`; `mvn -Pcarga verify` |
| `RES-FIL-01` | Fila, buffer ou executor tem capacidade explícita — sem limite, o pico vira `OutOfMemoryError` e latência ilimitada | DEVE | Crítico em fluxo com carga externa | não | `new LinkedBlockingQueue<>()` sem capacidade; `Executors.newFixedThreadPool`/`newCachedThreadPool`; `onBackpressureBuffer()` sem tamanho | Fila interna de tamanho fixo por construção (ex.: lista de N itens conhecidos) | `FilaLimitadaTest`: `offer` devolve `false` cheia e conta rejeição |
| `RES-ESP-01` | Espera e chamada remota têm timeout — dependência lenta prende threads/conexões até esgotar | DEVE | Crítico em chamada remota | não | `acquire()`, `get()`, `join()` sem prazo; cliente HTTP/JDBC sem timeout; pool sem `connection-timeout` | Espera local sobre trabalho já limitado por deadline externo explícito | `ChamadaComDeadline`: dependência lenta → timeout dentro do orçamento |
| `RES-RTY-01` | Retry é limitado, com backoff + jitter, só para erro transitório e em uma camada — senão amplifica a carga sobre quem já falha | DEVE | Crítico | não | `while(true)` de tentativa; `maxAttempts` ausente; retry de 4xx/erro de negócio; retry no cliente HTTP **e** no use case | Reentrega do broker governada por `maxReceiveCount`/DLT (é a política única) | `PoliticaRetry`: tentativas e intervalos com jitter dentro do limite |
| `RES-IDP-01` | Efeito sujeito a repetição (cobrança, pedido, evento) tem idempotência persistida na transação do efeito | DEVE | Crítico | não | consumidor/endpoint de efeito sem chave idempotente; deduplicação em `Map`/memória | Operação naturalmente idempotente (PUT de estado absoluto, leitura) | `ProcessadorIdempotenteTest`: duplicata concorrente gera um efeito |
| `RES-FBK-01` | Fallback inventar sucesso de negócio (pagamento "aprovado", estoque "reservado") | NÃO DEVE | Crítico | não | `fallback` que devolve status de sucesso, valor padrão de negócio ou `true` | Fallback honesto: resposta degradada marcada, 503, "pendente" | `FallbackDegradado`: falha da dependência não vira aprovação |
| `CON-PRM-01` | Permissão/recurso de concorrência só é liberado no fim do trabalho assíncrono | DEVE | Crítico | não | `semaphore.release()` logo após disparar `CompletableFuture`/`submit`; `finally` fora do callback | Liberação no `whenComplete`/`finally` do próprio trabalho | `ControleConcorrenciaTest`: máximo ativo ≤ limite e permissão liberada após falha |
| `RES-LIM-01` | Todo limite declara unidade, escopo e motivo; toda rejeição tem métrica | DEVERIA | Importante | sim | número mágico de capacidade; rejeição sem contador | Limite herdado de configuração documentada com unidade | `MetricasProtecao`: contador de rejeição incrementa |
| `JVM-PRB-01` | Liveness depender de serviço externo — a queda da dependência reinicia todas as réplicas | NÃO DEVERIA | Importante | não | grupo `liveness` incluindo `db`, `redis`, broker ou HTTP externo | Dependência externa no grupo de readiness | `SaudeAplicacao`: dependência fora não derruba liveness |
| `OBS-CRD-01` | `traceId`, id de negócio ou valor livre virar label de métrica (explosão de cardinalidade) | NÃO DEVERIA | Importante | não | `Tag.of("pedidoId", ...)`, `tag("traceId", ...)`, URI sem template como tag | Label de domínio fechado (status, operação, resultado) | Teste/inspeção do registry: conjunto de valores do label é finito |
| `TST-SLP-01` | `Thread.sleep` como sincronização em teste (ou em produção só para o teste esperar) | NÃO DEVERIA | Importante | sim | `Thread.sleep(`/`TimeUnit.*.sleep(` em `src/test` aguardando outra thread ou efeito | Stub de dependência lenta que simula latência; teste de carga que dosa a taxa | `ControleConcorrenciaTest` (latch e barreira) |
| `TST-INT-01` | Comportamento de banco ou broker real (SQL do dialeto, lock, ack/offset, DLQ) é provado com o componente real (Testcontainers) | DEVERIA | Importante | não | `jdbc:h2` ou broker em memória (`@EmbeddedKafka`) como única prova de query nativa, lock, ack/offset ou DLQ | H2 em teste determinístico de lógica que não depende do dialeto | `ProcessadorIdempotenteExternoIT`, `ConsumidorSqsLimitadoExternoIT` |
| `TST-EVD-03` | Perfil de integração sem Docker termina em falha; ausência de infraestrutura nunca vira verde | DEVE | Crítico | não | `@Testcontainers(disabledWithoutDocker = true)`; `assumeTrue(DockerClientFactory...)`; `@EnabledIf` que pula `*ExternoIT` | Teste de carga em perfil próprio fora do CI padrão, declarado como pendência no relatório | `mvn -f examples/java/pom.xml -Pintegracao verify` sem Docker falha |
| `TST-MCK-01` | Teste Spring Boot 4 usa `@MockitoBean`/`@MockitoSpyBean`; `@MockBean`/`@SpyBean` foram removidos | DEVE | Crítico | não | `import org.springframework.boot.test.mock.mockito.MockBean` ou `SpyBean` | `@Mock` do Mockito puro em teste unitário sem contexto Spring | `mvn test-compile` |
| `TST-ARQ-01` | Regra de dependência entre camadas (`EST-DEP-01`) é provada por teste de arquitetura (ArchUnit) que falha com o import proibido | DEVERIA | Importante | sim | app hexagonal sem classe de teste com `ArchRule`/`@AnalyzeClasses` | App em camadas clássicas com outra regra registrada em ADR | Regra ArchUnit de `contratos-arquitetura` falhando com import temporário |
| `RES-DLN-01` | Deadline e tempo restante medidos com tempo monotônico (`System.nanoTime`) | DEVERIA | Importante | não | `System.currentTimeMillis()`/`Instant.now()`/`LocalDateTime.now()` para calcular prazo ou tempo restante | Relógio de parede para registrar data de evento ou log | `ChamadaComDeadlineTest` |
| `RES-INT-01` | Interrupção é restaurada (`Thread.currentThread().interrupt()`), nunca engolida nem convertida em retry | DEVERIA | Importante | não | `catch (InterruptedException e)` vazio, só com log, ou seguido de nova tentativa | Relançar a interrupção embrulhada após restaurar o flag | Teste que interrompe a thread e verifica o flag e a saída sem retry |
| `RES-TMO-01` | Timeout de cada I/O é derivado do deadline restante; tentativas e backoff cabem no prazo do chamador | DEVERIA | Importante | sim | timeouts fixos por camada cuja soma (tentativas × timeout + backoff) passa do prazo do chamador; nova tentativa sem checar o restante | Chamada única sem retry com timeout menor que o prazo do chamador | `PoliticaRetryTest`, `ChamadaComDeadlineTest` |
| `RES-CBK-01` | Circuit breaker conta só falha técnica (timeout, 5xx, conexão), não erro de negócio nem 4xx | DEVERIA | Importante | sim | `recordExceptions` amplo (`Exception`) ou sem `ignoreExceptions` para exceção de negócio; 404/422 abrindo o breaker | Breaker de dependência cujo contrato não distingue erro de negócio | Teste com erro de negócio repetido em que o breaker continua fechado |
| `RES-BLK-01` | Limite por dependência (bulkhead, pool) é dimensionado pela soma das réplicas contra a capacidade do recurso | DEVERIA | Importante | sim | limite por instância sem conta de réplicas; `maxConcurrentCalls`/pool que, somado no autoscaling máximo, passa da capacidade declarada | Recurso dedicado por instância (não compartilhado) | Conta registrada (réplicas × limite ≤ capacidade) e teste do limite por instância |
| `RES-EVL-01` | Executar bloqueio (JDBC, `Thread.sleep`, I/O síncrono) em thread de event loop reativo | NÃO DEVERIA | Importante | não | chamada bloqueante dentro de `map`/`flatMap` de `Mono`/`Flux` sem `subscribeOn(Schedulers.boundedElastic())`; `block()` em handler WebFlux | Bloqueio isolado em scheduler próprio limitado | `FluxoSobDemandaTest`; BlockHound no teste |
| `RES-QTA-01` | Quota distribuída usa operação atômica no coordenador, identidade confiável e comportamento definido quando o limitador falha | DEVE | Crítico | não | `INCR` e `EXPIRE` em chamadas separadas; chave por `X-Forwarded-For`/header livre; `catch` do Redis que libera tudo sem decisão registrada | Quota local por instância declarada como tal | `LimiteDistribuidoExternoIT` |
| `CON-VTH-01` | Com virtual threads, recurso escasso (pool de conexões, quota externa) é protegido por admissão com timeout antes do recurso | DEVERIA | Importante | não | virtual threads habilitadas e pool aumentado para acompanhar as threads; ausência de `Semaphore`/bulkhead antes do pool; `acquire()` sem timeout | Serviço sem recurso compartilhado escasso no caminho | `ControleConcorrenciaTest` (máximo ativo medido) |
| `CON-TLS-01` | Contexto por tarefa em `ScopedValue`, não em `ThreadLocal` mutável sem `remove()` | DEVERIA | Importante | sim | `ThreadLocal.set` sem `remove()` em `finally`; `ThreadLocal` com buffer grande sob virtual threads | MDC de logging gerenciado pelo framework | Teste que executa duas tarefas na mesma thread e verifica que o contexto não vaza |
| `CON-SHD-01` | Encerramento recusa trabalho novo, drena o que está em andamento até um prazo e relata pendências | DEVERIA | Importante | não | `shutdownNow()` direto; executor sem `shutdown` + `awaitTermination`; ausência de `server.shutdown=graceful` com consumidores | Processo sem trabalho em andamento (CLI curta) | `EncerramentoControladoTest` |

### 8. Testes (`TST-CAS-01`)

Caso feliz + bordas + erro; nomes descritivos; sem dependência de ordem.

**[❌ Código Não Aderente]:**
```java
// nome nao descreve cenario, sem cobertura de borda/erro, so caminho feliz
@Test
void test1() {
    Produto produto = service.criar(request);
    assertEquals(produto.nome(), "Mouse");
}
```

**[🚨 Violação e Explicação]:** nome `test1` não diz o que está sendo testado; não há cobertura
de borda ou erro — quando o build quebrar, o agente tem que abrir o teste para entender o que
deveria estar passando.

**[✅ Exemplo de Refatoração]:**
```java
// nomes descritivos (deveXQuandoY), casos feliz + erro independentes
// (exemplo com AssertJ fluente; JUnit 5 puro tambem e valido, ver observacao abaixo)
@Test
void deveCriarProdutoQuandoDadosValidos() {
    Produto produto = service.criar(requestValido());

    assertThat(produto.nome()).isEqualTo("Mouse");
}

@Test
void deveLancarBusinessExceptionQuandoPrecoForZero() {
    assertThatThrownBy(() -> service.criar(requestComPrecoZero()))
            .isInstanceOf(BusinessException.class);
}
```

Use JUnit 5. AssertJ (`assertThat(...)`) é bem-vindo quando já está disponível no projeto — confira o
`pom.xml` antes de sugeri-lo em uma revisão — mas JUnit 5 puro (`assertEquals`, `assertThrows`,
`assertDoesNotThrow`) também é válido e é o padrão usado nos assets deste catálogo (`ProdutoTest`,
`PedidoTest`, `PublicarEventoServiceTest`, nenhum dos quais depende de AssertJ). Não marque
`assertEquals`/`assertThrows` como achado de revisão só por não ser AssertJ. Independente da
biblioteca de asserção, cada teste deve poder rodar sozinho (sem depender de estado deixado por um
teste anterior) e cobrir pelo menos um caso de borda (lista vazia, valor limite) além do feliz e do
erro.

**Evidência executada (`TST-EVD-01`, vale para todo veredicto):** relate separadamente **compilação**, **testes unitários**,
**integração** (serviços reais) e **carga**, cada um com comando e resultado (passou/falhou/pulado e
contagem). Teste não executado é **pendência**, nunca aprovação; build com `-DskipTests` não sustenta
aprovação de regra de negócio nem de resiliência. Se o código toca concorrência, mensageria ou limites, exija a
prova correspondente (ver `testes-sistemas-java`) — "compila e o caminho feliz passa" não prova limite.

Para resiliência, a evidência tem **três famílias** (`TST-EVD-02`). O veredicto (PENDENTE inclusive) nomeia as três, cada uma
com teste e comando:

| Família | O que prova | Teste típico (`testes-sistemas-java`) | Comando |
|---|---|---|---|
| Concorrência | Limite respeitado sob disputa; permissão liberada após falha/cancelamento | Unitário com latch/barreira (`ControleConcorrenciaTest`) | `mvn clean verify` |
| Falha | Dependência lenta/fora → timeout, retry limitado, rejeição/fallback honesto, ack/DLQ correto | Integração com falha injetada (Toxiproxy, Testcontainers) | `mvn -Pintegracao clean verify` |
| Recuperação | Falha removida → volta a atender (breaker fecha), backlog/lag drena no prazo, replay/retry em taxa limitada sem segunda queda | O mesmo IT removendo a falha no meio (`ExperimentoCoordenadorLentoExternoIT`); carga com drenagem após o pico (`CheckoutSobCargaSimulationCargaIT`) | `mvn -Pintegracao clean verify`; `mvn -Pcarga verify` |

Faltou recuperação, o veredicto não pode ser APROVADO: provar que o sistema aguenta a falha não prova que ele
volta.

### 8.0. Evidência confiável (fase 1)

`TST-SLP-01`, `TST-INT-01` e `TST-EVD-03` vêm dos gotchas de [testes-sistemas-java](../../testes-sistemas-java/SKILL.md);
`TST-MCK-01` de [testes-slice-spring](../../testes-sistemas-java/references/testes-slice-spring.md); `TST-ARQ-01`
de [contratos-arquitetura](../../testes-sistemas-java/references/contratos-arquitetura.md). `TST-EVD-03` reprova o
veredicto como `TST-EVD-01`: teste pulado não é aprovação.

### 8.1. Resiliência, efeitos e limites

As regras deste grupo estão na tabela "Regras verificáveis" acima: `RES-FIL-01`, `RES-ESP-01`, `RES-RTY-01`,
`RES-IDP-01`, `RES-FBK-01`, `CON-PRM-01`, `RES-LIM-01`, `JVM-PRB-01`, `OBS-CRD-01` e, da fase 1, `RES-DLN-01`,
`RES-INT-01`, `RES-TMO-01`, `RES-CBK-01`, `RES-BLK-01`, `RES-EVL-01`, `RES-QTA-01`, `CON-VTH-01`, `CON-TLS-01`,
`CON-SHD-01`. Ack, DLQ, offset e outbox: [checklist-mensageria](checklist-mensageria.md); cache:
[checklist-cache](checklist-cache.md).

Fontes das regras da fase 1: "Cancelamento e liberação" e a tabela de mecanismos de
[resiliencia-controle-fluxo-java](../../resiliencia-controle-fluxo-java/SKILL.md),
[timeouts-retries-java](../../resiliencia-controle-fluxo-java/references/timeouts-retries-java.md),
[isolamento-degradacao-java](../../resiliencia-controle-fluxo-java/references/isolamento-degradacao-java.md) e
[backpressure-java](../../resiliencia-controle-fluxo-java/references/backpressure-java.md); `RES-QTA-01` em
[rate-limiting](../../spring-data-redis/references/rate-limiting.md); `CON-VTH-01` e `CON-TLS-01` em
[virtual-threads](../../java-moderno/references/virtual-threads.md).

Referência dos mecanismos: `resiliencia-controle-fluxo-java`; ack/offset/DLQ: `mensageria-sqs-kafka`. Não
exija breaker, reatividade ou broker onde não há dependência/carga que justifique (proporcionalidade).


## Exemplo antes/depois — fila sem limite (`RES-FIL-01`, Crítico)

**[❌ Código Não Aderente]:**
```java
// fila ilimitada: pico de carga vira OutOfMemoryError e latencia sem teto
private final BlockingQueue<Pedido> fila = new LinkedBlockingQueue<>();

public void receber(Pedido pedido) {
    fila.add(pedido); // nunca rejeita
}
```

**[✅ Exemplo de Refatoração]:**
```java
// capacidade explicita e rejeicao observavel quando cheia (o chamador decide: 429/503, DLQ, etc.)
private final BlockingQueue<Pedido> fila = new ArrayBlockingQueue<>(1_000);

public boolean receber(Pedido pedido) {
    boolean aceito = fila.offer(pedido); // false = cheia, sem bloquear
    if (!aceito) {
        metricas.contarRejeicao("fila-pedidos"); // rejeicao sempre com metrica
    }
    return aceito;
}
```

Fonte executável: [FilaLimitada](../../../examples/java/fundamentos/src/main/java/br/com/srportto/exemplos/FilaLimitada.java), provada por [FilaLimitadaTest](../../../examples/java/fundamentos/src/test/java/br/com/srportto/exemplos/FilaLimitadaTest.java).

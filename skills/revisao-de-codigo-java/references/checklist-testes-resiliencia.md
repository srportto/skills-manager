# Checklist 8 — Testes, evidência executada e resiliência

Leia este arquivo ao revisar testes (nomes, bordas, independência), ao montar a tabela de evidência de um veredicto, ou ao varrer fila/espera/retry/ack sem limite. Mecanismos de resiliência: `resiliencia-controle-fluxo-java`; provas: `testes-sistemas-java`.

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md). As regras de
mensageria abaixo são as "regras duras" de `mensageria-sqs-kafka`; o mecanismo (como aplicar) continua lá.

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `TST-CAS-01` | Teste cobre feliz + borda + erro, com nome descritivo e sem depender de ordem ou de estado de outro teste | DEVERIA | Importante | sim | `void test1()`; só caminho feliz; campo estático mutável compartilhado entre testes | `assertEquals`/`assertThrows` (JUnit 5 puro) em vez de AssertJ | O próprio teste rodando isolado (`-Dtest=Classe#metodo`) |
| `TST-EVD-01` | Veredicto exige evidência executada por categoria (compilação, unitários, integração, carga) com comando e contagem; `-DskipTests` nunca aprova | DEVE | Crítico | não | relatório sem contagem; `-DskipTests`/`-Dmaven.test.skip`; `Skipped` > 0 em teste do risco | Categoria declarada como **pendente** (sem aprovar) | Saída do `mvn` com `Tests run`/`Skipped: 0` |
| `TST-EVD-02` | Proteção de resiliência é provada nas três famílias: concorrência, falha e recuperação | DEVE | Crítico | não | limite/retry/breaker/ack novo sem teste com latch/barreira, sem falha injetada ou sem remoção da falha no meio | Código sem fluxo concorrente, dependência remota ou fila (proporcionalidade) | `mvn clean verify`; `mvn -Pintegracao clean verify`; `mvn -Pcarga verify` |
| `RES-FIL-01` | Fila, buffer ou executor tem capacidade explícita — sem limite, o pico vira `OutOfMemoryError` e latência ilimitada | DEVE | Crítico em fluxo com carga externa | não | `new LinkedBlockingQueue<>()` sem capacidade; `Executors.newFixedThreadPool`/`newCachedThreadPool`; `onBackpressureBuffer()` sem tamanho | Fila interna de tamanho fixo por construção (ex.: lista de N itens conhecidos) | `FilaLimitadaTest`: `offer` devolve `false` cheia e conta rejeição |
| `RES-ESP-01` | Espera e chamada remota têm timeout — dependência lenta prende threads/conexões até esgotar | DEVE | Crítico em chamada remota | não | `acquire()`, `get()`, `join()` sem prazo; cliente HTTP/JDBC sem timeout; pool sem `connection-timeout` | Espera local sobre trabalho já limitado por deadline externo explícito | `ChamadaComDeadline`: dependência lenta → timeout dentro do orçamento |
| `RES-RTY-01` | Retry é limitado, com backoff + jitter, só para erro transitório e em uma camada — senão amplifica a carga sobre quem já falha | DEVE | Crítico | não | `while(true)` de tentativa; `maxAttempts` ausente; retry de 4xx/erro de negócio; retry no cliente HTTP **e** no use case | Reentrega do broker governada por `maxReceiveCount`/DLT (é a política única) | `PoliticaRetry`: tentativas e intervalos com jitter dentro do limite |
| `MSG-ACK-01` | Ack/commit só depois do efeito durável ou da cópia durável em quarentena — senão há perda silenciosa | DEVE | Crítico | não | `acknowledge()`/`deleteMessage`/`commitSync` antes da gravação; `enable.auto.commit=true` com processamento assíncrono; descarte sem quarentena | Mensagem confirmada após ir para DLQ/DLT durável | IT que derruba o processo entre efeito e ack e verifica reentrega sem perda |
| `RES-IDP-01` | Efeito sujeito a repetição (cobrança, pedido, evento) tem idempotência persistida na transação do efeito | DEVE | Crítico | não | consumidor/endpoint de efeito sem chave idempotente; deduplicação em `Map`/memória | Operação naturalmente idempotente (PUT de estado absoluto, leitura) | `ProcessadorIdempotenteTest`: duplicata concorrente gera um efeito |
| `RES-FBK-01` | Fallback inventar sucesso de negócio (pagamento "aprovado", estoque "reservado") | NÃO DEVE | Crítico | não | `fallback` que devolve status de sucesso, valor padrão de negócio ou `true` | Fallback honesto: resposta degradada marcada, 503, "pendente" | `FallbackDegradado`: falha da dependência não vira aprovação |
| `CON-PRM-01` | Permissão/recurso de concorrência só é liberado no fim do trabalho assíncrono | DEVE | Crítico | não | `semaphore.release()` logo após disparar `CompletableFuture`/`submit`; `finally` fora do callback | Liberação no `whenComplete`/`finally` do próprio trabalho | `ControleConcorrenciaTest`: máximo ativo ≤ limite e permissão liberada após falha |
| `CCH-FAL-01` | Cache indisponível enviar todo o tráfego ao banco (cascata sob falha) | NÃO DEVERIA | Importante | não | `catch` do cliente de cache que cai direto no repositório sem limite | Fallback ao banco com limitador/bulkhead dimensionado | `CacheProtegido`: cache fora → banco recebe no máximo o limite |
| `RES-LIM-01` | Todo limite declara unidade, escopo e motivo; toda rejeição tem métrica | DEVERIA | Importante | sim | número mágico de capacidade; rejeição sem contador | Limite herdado de configuração documentada com unidade | `MetricasProtecao`: contador de rejeição incrementa |
| `JVM-PRB-01` | Liveness depender de serviço externo — a queda da dependência reinicia todas as réplicas | NÃO DEVERIA | Importante | não | grupo `liveness` incluindo `db`, `redis`, broker ou HTTP externo | Dependência externa no grupo de readiness | `SaudeAplicacao`: dependência fora não derruba liveness |
| `OBS-CRD-01` | `traceId`, id de negócio ou valor livre virar label de métrica (explosão de cardinalidade) | NÃO DEVERIA | Importante | não | `Tag.of("pedidoId", ...)`, `tag("traceId", ...)`, URI sem template como tag | Label de domínio fechado (status, operação, resultado) | Teste/inspeção do registry: conjunto de valores do label é finito |
| `MSG-SQS-01` | Toda fila SQS nasce com DLQ e `RedrivePolicy`, inclusive local (Floci) | DEVE | Crítico | não | `aws_sqs_queue` sem `redrive_policy`; `CreateQueueRequest` sem atributo `RedrivePolicy`; script local sem DLQ | A própria fila DLQ | `ConsumidorSqsLimitadoExternoIT`: mensagem que sempre falha chega à DLQ |
| `ERR-MSG-01` | Falha de consumo passa por um ponto central que decide confirmar, reentregar ou quarentenar | DEVE | Crítico | não | `try/catch` no listener que decide ack/descarte inline; classificação de erro repetida em cada listener | Listener que só delega à porta e devolve a exceção ao ponto central | IT de falha: erro permanente → quarentena; transitório → reentrega |
| `MSG-VOO-01` | Trabalho em voo é limitado e o poll é mantido (`pause`/`resume`) dentro de `max.poll.interval.ms` | DEVE | Crítico | não | `maxNumberOfMessages`/concorrência sem relação com capacidade; processamento longo dentro do poll sem `pause`; parar o poll até acabar | Consumo síncrono de baixa taxa dentro do prazo medido | `ConsumidorKafkaLimitadoExternoIT`: em voo nunca acima do limite |
| `TST-SLP-01` | `Thread.sleep` como sincronização em teste (ou em produção só para o teste esperar) | NÃO DEVERIA | Importante | sim | `Thread.sleep(`/`TimeUnit.*.sleep(` em `src/test` aguardando outra thread ou efeito | Stub de dependência lenta que simula latência; teste de carga que dosa a taxa | `ControleConcorrenciaTest` (latch e barreira) |
| `TST-INT-01` | Comportamento de banco ou broker real (SQL do dialeto, lock, ack/offset, DLQ) é provado com o componente real (Testcontainers) | DEVERIA | Importante | não | `jdbc:h2` ou broker em memória (`@EmbeddedKafka`) como única prova de query nativa, lock, ack/offset ou DLQ | H2 em teste determinístico de lógica que não depende do dialeto | `ProcessadorIdempotenteExternoIT`, `ConsumidorSqsLimitadoExternoIT` |
| `TST-EVD-03` | Perfil de integração sem Docker termina em falha; ausência de infraestrutura nunca vira verde | DEVE | Crítico | não | `@Testcontainers(disabledWithoutDocker = true)`; `assumeTrue(DockerClientFactory...)`; `@EnabledIf` que pula `*ExternoIT` | Teste de carga em perfil próprio fora do CI padrão, declarado como pendência no relatório | `mvn -f examples/java/pom.xml -Pintegracao verify` sem Docker falha |
| `TST-MCK-01` | Teste Spring Boot 4 usa `@MockitoBean`/`@MockitoSpyBean`; `@MockBean`/`@SpyBean` foram removidos | DEVE | Crítico | não | `import org.springframework.boot.test.mock.mockito.MockBean` ou `SpyBean` | `@Mock` do Mockito puro em teste unitário sem contexto Spring | `mvn test-compile` |
| `TST-ARQ-01` | Regra de dependência entre camadas (`EST-DEP-01`) é provada por teste de arquitetura (ArchUnit) que falha com o import proibido | DEVERIA | Importante | sim | app hexagonal sem classe de teste com `ArchRule`/`@AnalyzeClasses` | App em camadas clássicas com outra regra registrada em ADR | Regra ArchUnit de `contratos-arquitetura` falhando com import temporário |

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
`MSG-ACK-01`, `RES-IDP-01`, `RES-FBK-01`, `CON-PRM-01`, `CCH-FAL-01`, `RES-LIM-01`, `JVM-PRB-01`, `OBS-CRD-01`,
além das regras duras de mensageria `MSG-SQS-01`, `ERR-MSG-01` e `MSG-VOO-01`.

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

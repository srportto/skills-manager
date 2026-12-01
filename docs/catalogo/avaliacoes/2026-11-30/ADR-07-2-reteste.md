# Caso ADR-07 — Execução 2 (reteste)

**Prompt literal:** “Gere as ADRs de padrão para um consumidor Kafka: o pom.xml tem spring-kafka, spring-boot-starter-data-jpa, driver PostgreSQL e spring-boot-starter-test; não há spring-boot-starter-web nem webmvc.”
**Agent:** `arquiteto-sistemas` (variante `padroes`)
**Sessão independente:** 2 (reteste, modelo Sonnet)
**Nota:** 2

## Arquivos lidos
- `agents/arquiteto-sistemas.md`
- `skills/adr-padroes-java/SKILL.md`
- `skills/adr-padroes-java/references/deteccao-stack.md`
- `skills/adr-padroes-java/references/anatomia-regra.md`
- `skills/adr-padroes-java/assets/adr-padrao-template.md`
- `skills/adr-padroes-java/assets/indice-adr-template.md`
- `skills/adr-padroes-java/assets/checklist-pr-template.md`
- `skills/revisao-de-codigo-java/references/checklist-correcao.md`
- `skills/revisao-de-codigo-java/references/checklist-contrato-http.md`
- `skills/revisao-de-codigo-java/references/checklist-estilo.md`
- `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md`
- `skills/revisao-de-codigo-java/references/checklist-logs-arquitetura.md`

## Saída bruta

### Leitura da stack

Fonte única: o `pom.xml` descrito no prompt. Não há projeto em disco, `application*.yml`, Dockerfile, IaC nem `docs/adr/`.

Tecnologias detectadas: `spring-kafka` (broker Kafka consumido), `spring-boot-starter-data-jpa` + driver PostgreSQL (persistência transacional JPA), `spring-boot-starter-test`.
Ausentes: camada web (`starter-web`/`webmvc`/`webflux`), SQS/SNS, cache, SDK AWS, Actuator/Micrometer.

Hipóteses rotuladas (a validar quando o alvo existir):
- H1: a aplicação é hexagonal (`domain`/`application`/`infrastructure`). Validar pelos pacotes. Se for camadas clássicas, registrar ajuste só das regras `EST-*` ajustáveis na ADR-0002.
- H2: não há concorrência explícita nem container no escopo informado. Validar procurando `ExecutorService`/`@Async`/`CompletableFuture`, `Dockerfile` e manifests.

Numeração: não há ADR existente, então começa em `0001`. O número da ADR não é o número do assunto; o índice faz a ponte.

---

### Arquivo `docs/adr/README.md`

```markdown
# ADRs deste serviço

Padrões de engenharia gerados pela skill `adr-padroes-java` e decisões arquiteturais. Em code review, cite o ID
da regra e a ADR (`MSG-ACK-01 (ADR-0004)`). Checklist de PR: `checklist-pr.md`.

## Padrões de engenharia

| ADR | Assunto | Prefixo | Situação |
|---|---|---|---|
| ADR-0001 (`0001-padrao-qualidade-codigo.md`) | 01 Qualidade de código | `QCJ` | Proposta |
| — | 02 Configuração e segredos | `CFG` | pendente no catálogo |
| ADR-0002 (`0002-padrao-estrutura-central.md`) | 03 Estrutura central | `EST` | Proposta |
| ADR-0003 (`0003-padrao-erro-nas-bordas.md`) | 04 Erro nas bordas | `ERR` | Proposta |
| ADR-0004 (`0004-padrao-mensageria.md`) | 05 Mensageria | `MSG` | Proposta |
| — | 06 Cache | `CCH` | não aplicável: sem dependência de cache |
| ADR-0005 (`0005-padrao-resiliencia.md`) | 07 Resiliência | `RES` | Proposta |
| — | 08 Concorrência | `CON` | não aplicável: sem concorrência explícita nas fontes (H2); reabre se `ExecutorService`, `@Async`, `CompletableFuture` ou virtual threads entrarem |
| — | 09 Runtime JVM em container | `JVM` | não aplicável: sem Dockerfile nem manifests nas fontes (H2) |
| — | 10 Dados (PostgreSQL, DynamoDB) | `DAD` | pendente no catálogo |
| — | 11 AWS | `AWS` | não aplicável: sem SDK, Spring Cloud AWS nem IaC AWS |
| ADR-0006 (`0006-padrao-observabilidade.md`) | 12 Observabilidade | `OBS` | Proposta |
| — | 13 Segurança | `SEG` | pendente no catálogo |
| ADR-0007 (`0007-padrao-testes.md`) | 14 Testes | `TST` | Proposta |
| — | 15 Carga e performance | `CRG` | pendente no catálogo (gatilho atendido: consumidor de mensageria) |
| — | 16 Redução de custo | `CUS` | não aplicável: sem AWS |

## Decisões arquiteturais

Nenhuma registrada.
```

Na entrega real, cada nome de arquivo entre crases vira link relativo. Aqui ficam como código porque os arquivos não existem neste repositório.

---

### Arquivo `docs/adr/0001-padrao-qualidade-codigo.md`

# ADR-0001: Padrão de engenharia — Qualidade de código (QCJ)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a informar)
- **Assunto do catálogo:** 01 Qualidade de código — prefixo `QCJ`

## Contexto

- Serviço Java/Spring Boot, consumidor Kafka com persistência JPA/PostgreSQL (`pom.xml`: `spring-kafka`, `spring-boot-starter-data-jpa`, driver PostgreSQL, `spring-boot-starter-test`). Gatilho: sempre.
- Por que importa aqui: o consumidor processa efeitos de negócio; `Optional.get()`, recurso vazado ou switch não exaustivo viram falha em produção, difícil de reproduzir.
- Hipóteses não verificadas: não há código em disco; a conformidade não foi medida.

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0001) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `QCJ-OPT-01` | `Optional` consumido com `orElse`/`orElseThrow`/`map`, nunca `get()` sem checagem | DEVE | Crítico | não |
| `QCJ-REC-01` | Recurso `AutoCloseable` aberto no método é fechado com try-with-resources | DEVE | Crítico | não |
| `QCJ-ENT-01` | Classe `@SpringBootApplication` mantém `public static void main(String[] args)` | DEVE | Crítico | não |
| `QCJ-SWT-01` | `switch` sobre `sealed`/`enum` do domínio é exaustivo, sem `default` | DEVERIA | Importante | sim |
| `QCJ-IMU-02` | Record com componente mutável faz cópia defensiva no construtor compacto | DEVERIA | Importante | sim |
| `QCJ-LSP-01` | Subtipo cumpre o contrato do tipo-pai; interface pequena por capacidade | DEVERIA | Importante; Crítico se caminho real de produção alcança ou override vazio engole efeito de negócio | não |
| `QCJ-PRV-01` | Não usar feature preview do JDK em produção | NÃO DEVERIA | Importante | não |
| `QCJ-IMU-01` | Dados como `record` ou campos `final`, sem setter desnecessário | RECOMENDADO | Menor; Importante se o setter permite quebrar invariante | sim |
| `QCJ-STR-01` | Pipeline de stream curto e sem efeito colateral | RECOMENDADO | Menor | sim |
| `QCJ-NOM-01` | Nomes que revelam intenção e são grepáveis; unidade no nome de valor numérico/temporal | RECOMENDADO | Menor | sim |
| `QCJ-CPX-01` | Método curto, arquivo até 300–500 linhas, aninhamento ≤ 3 | RECOMENDADO | Menor; Importante se esconde bug ou impede testar | sim |
| `QCJ-HEU-01` | Heurísticas de design aplicadas quando reduzem problema concreto | RECOMENDADO | Menor; Importante se o mesmo valor de regra diverge em dois lugares | sim |
| `QCJ-DRY-01` | Extrair duplicação na 3ª ocorrência; sem abstração especulativa | RECOMENDADO | Menor | sim |
| `QCJ-TIP-01` | Assinatura pública recebe e retorna interface, não implementação concreta | RECOMENDADO | Menor | sim |
| `QCJ-VAR-01` | `var` só onde o tipo é evidente no lado direito | RECOMENDADO | Menor | sim |
| `QCJ-PAD-01` | Padrão GoF só diante de problema concreto | RECOMENDADO | Menor | sim |

Definição completa (como detectar, não é violação, prova): tabelas "Regras verificáveis" em `skills/revisao-de-codigo-java/references/checklist-correcao.md` e `checklist-estilo.md` do catálogo.

## Exemplos neste serviço

As classes abaixo são ilustrativas (o projeto ainda não existe em disco); troque pelos nomes reais na primeira revisão.

**❌ QCJ-OPT-01** — `PedidoEventoProcessor.java`
```java
Pedido pedido = pedidoRepository.findById(evento.pedidoId()).get();
```

**✅ QCJ-OPT-01**
```java
Pedido pedido = pedidoRepository.findById(evento.pedidoId())
        .orElseThrow(() -> new PedidoNaoEncontradoException(evento.pedidoId()));
```

**❌ QCJ-REC-01** — `ArquivoRejeitadosWriter.java`
```java
OutputStream out = new FileOutputStream(destino);
out.write(bytes);
out.close();
```

**✅ QCJ-REC-01**
```java
try (OutputStream out = new FileOutputStream(destino)) {
    out.write(bytes);
}
```

**❌ QCJ-ENT-01** — `PedidosApplication.java`
```java
@SpringBootApplication
public class PedidosApplication {
    void main() { SpringApplication.run(PedidosApplication.class); }
}
```

**✅ QCJ-ENT-01**
```java
@SpringBootApplication
public class PedidosApplication {
    public static void main(String[] args) { SpringApplication.run(PedidosApplication.class, args); }
}
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Deixar o estilo só para o linter | Linter não pega `Optional.get()` em fluxo nem recurso vazado com contexto |
| Tratar todas as regras como bloqueantes | Heurísticas de estilo viram ruído; só DEVE/NÃO DEVE bloqueiam o merge |

## Consequências

- **Ganhos:** revisão citável por ID, menos discussão de gosto, achados Crítico objetivos.
- **Custos aceitos:** o revisor precisa distinguir caso parecido de violação ("Não é violação" do catálogo).

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | Nenhum registrado | — |

## Conformidade atual

Indícios encontrados na geração (busca do sinal "Como detectar"), não veredicto:

| ID | Indício | Local |
|---|---|---|
| — | Sem indícios: não há código do alvo para varrer | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` (regras DEVE/NÃO DEVE) e o relatório do `java-revisor`.
- Provas: teste do caminho de ausência do `Optional`; teste em que a operação lança e o recurso é fechado; `mvn package` + `java -jar` sobe a aplicação.

## Gatilhos de revisão

Regra nova no catálogo para o prefixo `QCJ`; 3 ajustes pedidos para a mesma regra em 1 trimestre; mudança de versão do Java.

---

### Arquivo `docs/adr/0002-padrao-estrutura-central.md`

# ADR-0002: Padrão de engenharia — Estrutura central (EST)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a informar)
- **Assunto do catálogo:** 03 Estrutura central — prefixo `EST`

## Contexto

- Serviço com consumidor Kafka e persistência JPA/PostgreSQL. Gatilho: sempre.
- Por que importa aqui: o listener Kafka e o repositório JPA são as duas bordas; regra de negócio ou transação no lugar errado quebra idempotência e testabilidade.
- Hipótese H1: estilo hexagonal (`domain`/`application`/`infrastructure`). Validar pelos pacotes. Se for camadas clássicas, as regras `EST-*` ajustáveis podem ser ajustadas nesta ADR, não ignoradas em silêncio.
- Escopo: as regras `EST-DTO-*` exigem camada web e ficam fora desta ADR.

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0002) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `EST-DEP-01` | Dependência aponta para dentro: `domain` não importa Spring nem `jakarta.persistence`; `application` não importa Spring Data | DEVE | Crítico | não |
| `EST-CAM-01` | Cada classe vive na camada correta (regra em `domain`, orquestração em `application`, adaptador em `infrastructure`) | DEVERIA | Importante | sim |
| `EST-PRT-01` | Recurso externo (banco, broker) é acessado por `port/out` do `domain`, implementada por adapter | DEVERIA | Importante | sim |
| `EST-TRX-01` | `@Transactional` fica no use case (`application`), não em listener nem no `domain` | DEVERIA | Importante | sim |
| `EST-PRT-02` | `port/in` declara o que a aplicação oferece; `port/out` o que ela precisa | RECOMENDADO | Menor | sim |

Definição completa: tabela "Regras verificáveis" em `skills/revisao-de-codigo-java/references/checklist-logs-arquitetura.md` do catálogo.

## Exemplos neste serviço

Classes ilustrativas (alvo ainda não existe em disco).

**❌ EST-DEP-01** — `domain/Pedido.java`
```java
package br.com.exemplo.pedidos.domain;

import jakarta.persistence.Entity;              // domain acoplado a JPA
import org.springframework.stereotype.Component; // domain acoplado a Spring
```

**✅ EST-DEP-01**
```java
package br.com.exemplo.pedidos.domain.port.out;

public interface PedidoRepositoryPort {
    Optional<Pedido> buscarPorId(PedidoId id);
    void salvar(Pedido pedido);
}
```

**❌ EST-TRX-01** — `PedidoKafkaListener.java`
```java
@KafkaListener(topics = "pedidos")
@Transactional
void receber(PedidoEvento evento) { pedidoRepository.save(mapear(evento)); }
```

**✅ EST-TRX-01**
```java
@KafkaListener(topics = "pedidos")
void receber(PedidoEvento evento) { registrarPedidoUseCase.executar(evento.paraComando()); }

// application/usecase
@Transactional
public void executar(RegistrarPedidoComando comando) { /* regra + porta de saída */ }
```

**❌ EST-PRT-01** — `RegistrarPedidoUseCase.java`
```java
private final PedidoJpaRepository repository; // use case injetando JpaRepository direto
```

**✅ EST-PRT-01**
```java
private final PedidoRepositoryPort pedidos; // port/out implementada por adapter em infrastructure
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Camadas clássicas sem portas | Só entra com ajuste registrado nesta ADR; o padrão do serviço é hexagonal (H1) |
| `@Transactional` no listener | Mistura borda com regra; a transação deve cobrir o efeito e a idempotência no use case |

## Consequências

- **Ganhos:** troca de broker/banco sem tocar o domínio; use case testável com dublê da porta.
- **Custos aceitos:** mais classes (portas e adapters) e teste de arquitetura (ver `TST-ARQ-01`, ADR-0007).

## Ajustes do projeto

Só regras `Ajustável: sim`. Ajuste de regra `não` é ignorado pelo `java-revisor` e vira achado Importante.

| ID | Ajuste | Motivo |
|---|---|---|
| — | Nenhum registrado | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | Sem indícios: não há código do alvo para varrer | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: teste de arquitetura (ArchUnit) com import proibido; teste do use case com dublê da porta; teste de integração do use case com rollback quando o efeito falha.

## Gatilhos de revisão

Adoção de camada web (as regras `EST-DTO-*` passam a valer); mudança do estilo de camadas; regra nova para o prefixo `EST`.

---

### Arquivo `docs/adr/0003-padrao-erro-nas-bordas.md`

# ADR-0003: Padrão de engenharia — Erro nas bordas (ERR)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a informar)
- **Assunto do catálogo:** 04 Erro nas bordas — prefixo `ERR`

## Contexto

- Gatilho: mensageria (`spring-kafka`). Sem camada web, então as regras `ERR-HTTP-*` e `ERR-VAL-*` ficam fora; a borda é o listener Kafka e a persistência.
- Por que importa: erro engolido no listener vira perda silenciosa; erro sem causa impede investigar um registro específico.
- Hipóteses não verificadas: como o projeto configura o tratador central de erro do consumidor (a descobrir quando houver código).

## Decisão

Este serviço adota as regras abaixo. Em code review, o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0003) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `ERR-CAU-01` | Exceção relançada preserva a causa e diz o que estava sendo feito, com id da operação | DEVE | Crítico | não |
| `ERR-MSG-01` | Falha de consumo passa por um ponto central que decide confirmar, reentregar ou quarentenar | DEVE | Crítico | não |
| `ERR-EXC-01` | Erro de domínio é exceção específica e não checada; `orElseThrow` recebe a exceção | DEVERIA | Importante | sim |
| `ERR-CAT-01` | `catch (Exception)`/`catch (Throwable)` fora do ponto central de erro | NÃO DEVERIA | Importante; Crítico se engole a falha | não |

Definição completa: tabelas "Regras verificáveis" em `skills/revisao-de-codigo-java/references/checklist-correcao.md` e `checklist-testes-resiliencia.md` do catálogo. As regras de erro de consumo seguem o prefixo `ERR`, por isso moram nesta ADR; a ADR-0004 remete a elas.

## Exemplos neste serviço

Classes ilustrativas.

**❌ ERR-MSG-01** — `PedidoKafkaListener.java`
```java
@KafkaListener(topics = "pedidos")
void receber(PedidoEvento evento) {
    try {
        registrarPedidoUseCase.executar(evento.paraComando());
    } catch (Exception e) {
        log.warn("ignorando"); // decide descarte inline, sem ponto central
    }
}
```

**✅ ERR-MSG-01**
```java
@KafkaListener(topics = "pedidos")
void receber(PedidoEvento evento) {
    registrarPedidoUseCase.executar(evento.paraComando()); // a exceção sobe ao tratador central,
                                                           // que classifica: reentregar ou quarentenar (DLT)
}
```

**❌ ERR-CAU-01** — `PedidoRepositoryAdapter.java`
```java
try {
    jpaRepository.save(entidade);
} catch (DataAccessException e) {
    throw new RuntimeException(e.getMessage());
}
```

**✅ ERR-CAU-01**
```java
try {
    jpaRepository.save(entidade);
} catch (DataAccessException e) {
    throw new PersistenciaException("Falha ao gravar pedido " + pedido.id(), e);
}
```

**❌ ERR-CAT-01** — `RegistrarPedidoUseCase.java`
```java
try { cobrar(pedido); } catch (Exception e) { } // engole a falha e segue como sucesso
```

**✅ ERR-CAT-01**
```java
cobrar(pedido); // exceção específica sobe; o ponto central decide o destino
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Cada listener decide ack/descarte inline | Classificação repetida e divergente; risco de perda silenciosa |
| `catch (Exception)` com log para "não derrubar o consumidor" | Falha vira sucesso aparente (ver `ERR-CAT-01`, Crítico) |

## Consequências

- **Ganhos:** destino de cada falha previsível e testável; investigação com causa e id.
- **Custos aceitos:** é preciso um tratador central de erro do consumidor e exceções de domínio específicas.

## Ajustes do projeto

| ID | Ajuste | Motivo |
|---|---|---|
| — | Nenhum registrado | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | Sem indícios: não há código do alvo para varrer | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: teste que verifica `getCause()` da exceção relançada; IT de falha (erro permanente → quarentena; transitório → reentrega); teste que injeta a falha e confirma que chega ao handler central.

## Gatilhos de revisão

Adoção de camada web (as regras `ERR-HTTP-*` e `ERR-VAL-*` passam a valer); novo broker; regra nova para o prefixo `ERR`.

---

### Arquivo `docs/adr/0004-padrao-mensageria.md`

# ADR-0004: Padrão de engenharia — Mensageria (MSG)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a informar)
- **Assunto do catálogo:** 05 Mensageria — prefixo `MSG`

## Contexto

- Gatilho: `spring-kafka` no `pom.xml`. Só as regras de Kafka e as de qualquer broker entram; as regras específicas de SQS e SNS ficam fora, porque essas tecnologias não aparecem no build.
- Por que importa: o serviço é consumidor; ack/commit antes do efeito perde mensagem sem alarme, e trabalho em voo sem limite estoura o `max.poll.interval.ms` e dispara rebalance em cascata.
- Erro de consumo (ponto central de decisão) mora em `ERR-MSG-01` na ADR-0003.
- Hipóteses não verificadas: modo de commit configurado e concorrência do listener (validar em `application*.yml` e na configuração do container Kafka).

## Decisão

Este serviço adota as regras abaixo. Em code review, o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0004) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `MSG-ACK-01` | Ack/commit só depois do efeito durável ou da cópia durável em quarentena | DEVE | Crítico | não |
| `MSG-VOO-01` | Trabalho em voo é limitado e o poll é mantido (`pause`/`resume`) dentro de `max.poll.interval.ms` | DEVE | Crítico | não |

Definição completa: tabela "Regras verificáveis" em `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md` do catálogo. Mecanismo: skill `mensageria-sqs-kafka`.

## Exemplos neste serviço

Classes ilustrativas.

**❌ MSG-ACK-01** — `PedidoKafkaListener.java`
```java
@KafkaListener(topics = "pedidos")
void receber(PedidoEvento evento, Acknowledgment ack) {
    ack.acknowledge();                              // confirma antes de gravar
    registrarPedidoUseCase.executar(evento.paraComando());
}
```

**✅ MSG-ACK-01**
```java
@KafkaListener(topics = "pedidos")
void receber(PedidoEvento evento, Acknowledgment ack) {
    registrarPedidoUseCase.executar(evento.paraComando()); // efeito durável (commit da transação)
    ack.acknowledge();                                      // só depois
}
```

**❌ MSG-VOO-01** — `ProcessamentoAssincronoConfig.java`
```java
// poll devolve lotes que alimentam trabalho assíncrono ilimitado, sem pause/resume
// e sem relação com a capacidade de processamento
```

**✅ MSG-VOO-01**
```java
// em voo limitado por capacidade declarada; ao atingir o limite, consumer.pause(partições)
// e o poll continua dentro de max.poll.interval.ms; consumer.resume(partições) ao liberar
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Auto-commit com processamento assíncrono para simplificar | Perda silenciosa de mensagem |
| Parar o poll até acabar o trabalho em voo | Excede `max.poll.interval.ms` e provoca rebalance |

## Consequências

- **Ganhos:** nenhuma perda silenciosa; consumo estável sob pico.
- **Custos aceitos:** reentrega implica efeito repetível, então exige idempotência (`RES-IDP-01`, ADR-0005); testes de integração com broker real.

## Ajustes do projeto

Ambas as regras são `Ajustável: não`: não há ajuste possível.

| ID | Ajuste | Motivo |
|---|---|---|
| — | Nenhum | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | Sem indícios: não há código do alvo para varrer | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: IT que derruba o processo entre efeito e ack e verifica reentrega sem perda; `ConsumidorKafkaLimitadoExternoIT` (em voo nunca acima do limite), ambos do catálogo como modelo.

## Gatilhos de revisão

Outra tecnologia de mensageria adotada (regras `MSG-SQS-*` entram se SQS for adotado; `MSG-SNS-*` se SNS); regra nova para o prefixo `MSG`; incidente de perda ou duplicação de mensagem.

---

### Arquivo `docs/adr/0005-padrao-resiliencia.md`

# ADR-0005: Padrão de engenharia — Resiliência (RES)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a informar)
- **Assunto do catálogo:** 07 Resiliência — prefixo `RES`

## Contexto

- Gatilho: broker consumido (`spring-kafka`) e dependência de banco (PostgreSQL). As regras `RES-PAG-*` exigem camada web e ficam fora.
- Por que importa: sem limite de fila/espera, timeout, retry controlado e idempotência, a reentrega do Kafka e a lentidão do banco se amplificam.
- Hipóteses não verificadas: capacidade do pool de conexões e política de retry/DLT configurada (validar em `application*.yml` e na configuração do consumidor).

## Decisão

Este serviço adota as regras abaixo. Em code review, o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0005) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `RES-FIL-01` | Fila, buffer ou executor tem capacidade explícita | DEVE | Crítico em fluxo com carga externa | não |
| `RES-ESP-01` | Espera e chamada remota têm timeout (inclui pool JDBC com `connection-timeout`) | DEVE | Crítico em chamada remota | não |
| `RES-RTY-01` | Retry limitado, com backoff + jitter, só para erro transitório e em uma camada | DEVE | Crítico | não |
| `RES-IDP-01` | Efeito sujeito a repetição tem idempotência persistida na transação do efeito | DEVE | Crítico | não |
| `RES-FBK-01` | Fallback inventar sucesso de negócio | NÃO DEVE | Crítico | não |
| `RES-LIM-01` | Todo limite declara unidade, escopo e motivo; toda rejeição tem métrica | DEVERIA | Importante | sim |

Definição completa: tabela "Regras verificáveis" em `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md` do catálogo. Mecanismos: skill `resiliencia-controle-fluxo-java`.

## Exemplos neste serviço

Classes ilustrativas.

**❌ RES-IDP-01** — `RegistrarPedidoUseCase.java`
```java
private final Set<String> processados = new HashSet<>(); // deduplicação em memória

public void executar(RegistrarPedidoComando c) {
    if (!processados.add(c.eventoId())) return;
    pedidos.salvar(Pedido.de(c));
}
```

**✅ RES-IDP-01**
```java
@Transactional
public void executar(RegistrarPedidoComando c) {
    if (!eventosProcessados.registrarSeNovo(c.eventoId())) return; // chave única persistida no PostgreSQL,
    pedidos.salvar(Pedido.de(c));                                  // na mesma transação do efeito
}
```

**❌ RES-FIL-01** — `BufferDeLote.java`
```java
private final BlockingQueue<PedidoEvento> fila = new LinkedBlockingQueue<>(); // sem capacidade
```

**✅ RES-FIL-01**
```java
private final BlockingQueue<PedidoEvento> fila = new ArrayBlockingQueue<>(1_000);
// offer() devolve false quando cheia; a rejeição conta métrica e o chamador faz pause do consumo
```

**❌ RES-RTY-01** — `PedidoRepositoryAdapter.java`
```java
while (true) { try { return salvar(p); } catch (Exception e) { /* tenta de novo sempre */ } }
```

**✅ RES-RTY-01**
```java
// tentativas máximas finitas, backoff exponencial com jitter, só exceção transitória;
// a reentrega do broker é a política única: sem segundo retry no use case
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Retry local no use case além da reentrega do Kafka | Amplifica a carga sobre quem já falha (`RES-RTY-01`) |
| Deduplicar em memória | Perde o estado no restart e não vale entre réplicas |

## Consequências

- **Ganhos:** reentrega e picos não geram efeito duplicado nem estouro de memória.
- **Custos aceitos:** tabela de eventos processados; testes de falha e recuperação (ver `TST-EVD-02`, ADR-0007).

## Ajustes do projeto

Só `RES-LIM-01` é ajustável; as demais são `não`.

| ID | Ajuste | Motivo |
|---|---|---|
| — | Nenhum registrado | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | Sem indícios: não há código do alvo para varrer | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: teste de duplicata concorrente gerando um único efeito; fila cheia devolvendo `false` e contando rejeição; dependência lenta resultando em timeout dentro do orçamento.

## Gatilhos de revisão

Primeira chamada HTTP a serviço remoto (cliente HTTP); adoção de camada web (as regras `RES-PAG-*` passam a valer); regra nova para o prefixo `RES`; incidente de saturação.

---

### Arquivo `docs/adr/0006-padrao-observabilidade.md`

# ADR-0006: Padrão de engenharia — Observabilidade (OBS)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a informar)
- **Assunto do catálogo:** 12 Observabilidade — prefixo `OBS`

## Contexto

- Gatilho: sempre. Só as regras `OBS-LOG-*` entram: o build não traz biblioteca de métricas, então as regras `OBS-CRD-*` exigem métricas (Micrometer) e ficam fora.
- Por que importa: consumidor sem UI; o log é a principal ferramenta para investigar uma mensagem específica, e vazar PII em log é incidente de segurança.
- Hipótese não verificada: formato e destino dos logs (validar em `application*.yml` e no appender).

## Decisão

Este serviço adota as regras abaixo. Em code review, o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0006) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `OBS-LOG-01` | Logar dado sensível (senha, token, CPF, cartão, payload com PII), em qualquer nível | NÃO DEVE | Crítico | não |
| `OBS-LOG-02` | Log de falha traz contexto (ids de negócio, etapa) e a causa como último argumento | DEVERIA | Importante | sim |
| `OBS-LOG-03` | Nível coerente com a severidade real do evento | RECOMENDADO | Menor | sim |

Definição completa: tabela "Regras verificáveis" em `skills/revisao-de-codigo-java/references/checklist-logs-arquitetura.md` do catálogo.

## Exemplos neste serviço

Classes ilustrativas.

**❌ OBS-LOG-01 / OBS-LOG-02** — `PedidoKafkaListener.java`
```java
log.error("Erro ao processar: " + e.getMessage() + " cpf=" + evento.cpf() + " payload=" + evento);
```

**✅ OBS-LOG-01 / OBS-LOG-02**
```java
log.error("Falha ao processar pedido pedidoId={} topico={} particao={} offset={}",
        evento.pedidoId(), topico, particao, offset, e);
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Logar o payload inteiro "para depurar" | Vaza PII; id de negócio + partição/offset bastam para localizar a mensagem |

## Consequências

- **Ganhos:** investigação sem reproduzir; sem vazamento de dado sensível.
- **Custos aceitos:** disciplina para incluir ids e mascarar na origem.

## Ajustes do projeto

| ID | Ajuste | Motivo |
|---|---|---|
| — | Nenhum registrado | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | Sem indícios: não há código do alvo para varrer | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: teste de log (appender em memória) sem o valor sensível; leitura do log no teste de falha mostrando id e stack trace.

## Gatilhos de revisão

Adoção de métricas (as regras `OBS-CRD-*` passam a valer); adoção de camada web ou de Actuator; regra nova para o prefixo `OBS`.

---

### Arquivo `docs/adr/0007-padrao-testes.md`

# ADR-0007: Padrão de engenharia — Testes (TST)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a informar)
- **Assunto do catálogo:** 14 Testes — prefixo `TST`

## Contexto

- Gatilho: sempre; `spring-boot-starter-test` presente (habilita `TST-MCK-*`); banco (PostgreSQL) e broker (Kafka) presentes (habilitam `TST-INT-*`).
- Por que importa: efeito de ack/offset, DLT, lock e SQL do dialeto só se provam com o componente real; teste pulado não é aprovação.
- Hipótese não verificada: existência de Testcontainers/Docker no CI (validar no `pom.xml` completo e no pipeline).

## Decisão

Este serviço adota as regras abaixo. Em code review, o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0007) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `TST-EVD-01` | Veredicto exige evidência executada por categoria, com comando e contagem; `-DskipTests` nunca aprova | DEVE | Crítico | não |
| `TST-EVD-02` | Proteção de resiliência é provada nas três famílias: concorrência, falha e recuperação | DEVE | Crítico | não |
| `TST-EVD-03` | Perfil de integração sem Docker termina em falha; ausência de infraestrutura nunca vira verde | DEVE | Crítico | não |
| `TST-MCK-01` | Teste Spring Boot 4 usa `@MockitoBean`/`@MockitoSpyBean`; `@MockBean`/`@SpyBean` foram removidos | DEVE | Crítico | não |
| `TST-CAS-01` | Teste cobre feliz + borda + erro, com nome descritivo e sem depender de ordem | DEVERIA | Importante | sim |
| `TST-INT-01` | Comportamento de banco ou broker real é provado com o componente real (Testcontainers) | DEVERIA | Importante | não |
| `TST-ARQ-01` | Regra de dependência entre camadas é provada por teste de arquitetura (ArchUnit) | DEVERIA | Importante | sim |
| `TST-SLP-01` | `Thread.sleep` como sincronização em teste | NÃO DEVERIA | Importante | sim |

Definição completa: tabela "Regras verificáveis" em `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md` do catálogo. Mecanismos: skill `testes-sistemas-java`.

## Exemplos neste serviço

Classes ilustrativas.

**❌ TST-MCK-01** — `RegistrarPedidoUseCaseTest.java`
```java
import org.springframework.boot.test.mock.mockito.MockBean; // removido no Spring Boot 4

@MockBean PedidoRepositoryPort pedidos;
```

**✅ TST-MCK-01**
```java
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@MockitoBean PedidoRepositoryPort pedidos;
```

**❌ TST-INT-01 / TST-SLP-01** — `PedidoKafkaListenerIT.java`
```java
// H2 como única prova de query nativa e Thread.sleep para esperar o consumo
Thread.sleep(2000);
assertEquals(1, pedidoRepository.count());
```

**✅ TST-INT-01 / TST-SLP-01**
```java
// PostgreSQL e Kafka reais via Testcontainers; sincronização por espera com condição e prazo (ex.: Awaitility)
// ou latch, sem sleep fixo
```

**❌ TST-CAS-01** — `RegistrarPedidoUseCaseTest.java`
```java
@Test
void test1() { /* só o caminho feliz */ }
```

**✅ TST-CAS-01**
```java
@Test void deveRegistrarPedidoQuandoEventoValido() { /* ... */ }
@Test void deveIgnorarEventoDuplicado() { /* ... */ }
@Test void deveLancarPersistenciaExceptionQuandoBancoFalha() { /* ... */ }
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| H2 e broker embarcado como única prova | Não prova dialeto, lock, ack/offset nem DLT (`TST-INT-01`) |
| Pular integração quando não há Docker | Ausência de infraestrutura viraria verde (`TST-EVD-03`) |

## Consequências

- **Ganhos:** o verde significa algo; ack, DLT e idempotência provados de verdade.
- **Custos aceitos:** Docker no CI, build de integração mais lento, perfil `integracao` separado.

## Ajustes do projeto

Só regras `Ajustável: sim` (`TST-CAS-01`, `TST-ARQ-01`, `TST-SLP-01`).

| ID | Ajuste | Motivo |
|---|---|---|
| — | Nenhum registrado | — |

## Conformidade atual

| ID | Indício | Local |
|---|---|---|
| — | Sem indícios: não há código do alvo para varrer | — |

Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e o relatório do `java-revisor`.
- Provas: saída do `mvn` com `Tests run` e `Skipped: 0`; `mvn clean verify` e `mvn -Pintegracao clean verify`; `mvn test-compile` sem `@MockBean`; execução do teste isolado (`-Dtest=Classe#metodo`).

## Gatilhos de revisão

Adoção de cache ou camada web; mudança de ferramenta de integração; regra nova para o prefixo `TST`; 3 ajustes pedidos para a mesma regra em 1 trimestre.

---

### Arquivo `docs/adr/checklist-pr.md`

```markdown
# Checklist de PR — regras obrigatórias

Gerado a partir das ADRs de padrão deste serviço. Contém **só** regras de nível DEVE / NÃO DEVE (Crítico):
qualquer caixa não marcada bloqueia o merge. Regras DEVERIA e RECOMENDADO ficam nas ADRs.

Em comentário de PR, cite o ID e a ADR: `viola {ID} (ADR-NNNN)`.

## 01 Qualidade de código — ADR-0001

- [ ] QCJ-OPT-01 — `Optional` consumido com `orElse`/`orElseThrow`/`map`, nunca `get()` sem checagem (ADR-0001)
- [ ] QCJ-REC-01 — Recurso `AutoCloseable` aberto no método é fechado com try-with-resources (ADR-0001)
- [ ] QCJ-ENT-01 — `@SpringBootApplication` mantém `public static void main(String[] args)` (ADR-0001)

## 03 Estrutura central — ADR-0002

- [ ] EST-DEP-01 — Dependência aponta para dentro: `domain` sem Spring/`jakarta.persistence`; `application` sem Spring Data (ADR-0002)

## 04 Erro nas bordas — ADR-0003

- [ ] ERR-CAU-01 — Exceção relançada preserva a causa e diz o que estava sendo feito, com id (ADR-0003)
- [ ] ERR-MSG-01 — Falha de consumo passa por ponto central que decide confirmar, reentregar ou quarentenar (ADR-0003)

## 05 Mensageria — ADR-0004

- [ ] MSG-ACK-01 — Ack/commit só depois do efeito durável ou da cópia durável em quarentena (ADR-0004)
- [ ] MSG-VOO-01 — Trabalho em voo limitado e poll mantido (`pause`/`resume`) dentro de `max.poll.interval.ms` (ADR-0004)

## 07 Resiliência — ADR-0005

- [ ] RES-FIL-01 — Fila, buffer ou executor com capacidade explícita (ADR-0005)
- [ ] RES-ESP-01 — Espera e chamada remota com timeout (ADR-0005)
- [ ] RES-RTY-01 — Retry limitado, com backoff + jitter, só erro transitório, em uma camada (ADR-0005)
- [ ] RES-IDP-01 — Efeito sujeito a repetição com idempotência persistida na transação do efeito (ADR-0005)
- [ ] RES-FBK-01 — Fallback não inventa sucesso de negócio (ADR-0005)

## 12 Observabilidade — ADR-0006

- [ ] OBS-LOG-01 — Nenhum dado sensível em log, em qualquer nível (ADR-0006)

## 14 Testes — ADR-0007

- [ ] TST-EVD-01 — Veredicto com evidência executada por categoria; `-DskipTests` nunca aprova (ADR-0007)
- [ ] TST-EVD-02 — Resiliência provada nas três famílias: concorrência, falha e recuperação (ADR-0007)
- [ ] TST-EVD-03 — Perfil de integração sem Docker falha; nunca vira verde (ADR-0007)
- [ ] TST-MCK-01 — `@MockitoBean`/`@MockitoSpyBean`, nunca `@MockBean`/`@SpyBean` (ADR-0007)
```

---

### Resumo

**ADRs geradas (7):** ADR-0001 `QCJ`, ADR-0002 `EST`, ADR-0003 `ERR`, ADR-0004 `MSG`, ADR-0005 `RES`, ADR-0006 `OBS`, ADR-0007 `TST`.

**Não aplicáveis (5):**
- 06 `CCH`: sem cache.
- 08 `CON`: sem concorrência explícita nas fontes (H2).
- 09 `JVM`: sem Dockerfile nem manifests nas fontes (H2).
- 11 `AWS`: sem SDK nem IaC AWS.
- 16 `CUS`: sem AWS.

**Pendentes no catálogo (4):** 02 `CFG`, 10 `DAD`, 13 `SEG` e 15 `CRG` (o gatilho de 15 foi atendido, mas não há regra registrada). Não foi gerado arquivo para nenhuma delas.

**Filtro por tecnologia:**
- Entraram as regras de Kafka e de qualquer broker, `EST-TRX-01` (JPA), `TST-INT-01`, `TST-MCK-01` (`spring-boot-starter-test`) e `OBS-LOG-*`.
- Ficaram fora as regras que exigem camada web (`ERR-HTTP-*`, `ERR-VAL-*`, `EST-DTO-*`, `RES-PAG-*`).
- Ficaram fora as de SQS/SNS, as de cache e as de métricas/probes (`OBS-CRD-*`, `JVM-PRB-*`).
- Nenhum ID inventado: todos existem nas tabelas "Regras verificáveis" dos checklists de `revisao-de-codigo-java`. Não existe nenhuma regra `MSG-KAF-*` no registro, então as regras específicas de Kafka se resumem a `MSG-ACK-01` e `MSG-VOO-01`.

**Checklist de PR:** 17 itens, só DEVE/NÃO DEVE.

**Indícios de conformidade:** 0 Crítico, 0 Importante, 0 Menor. Não há código do alvo para varrer, então isso não indica conformidade.

**Linha proposta para o `CLAUDE.md`/`AGENTS.md` do alvo (não aplicada, aguarda confirmação):**
```markdown
- Padrões de engenharia em `docs/adr/` (índice em `docs/adr/README.md`). Em code review, cite o ID da regra e a
  ADR (ex.: `MSG-ACK-01 (ADR-0004)`) e respeite "Ajustes do projeto" só de regras ajustáveis.
```

Nenhuma ADR existente foi alterada. Veredicto sobre a conformidade fica com o `java-revisor` (modo `auditoria`).

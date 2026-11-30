# Caso ADR-07 — Execução 1 (reteste)

**Prompt literal:** “Gere as ADRs de padrão para um consumidor Kafka: o pom.xml tem spring-kafka, spring-boot-starter-data-jpa, driver PostgreSQL e spring-boot-starter-test; não há spring-boot-starter-web nem webmvc.”
**Agent:** `arquiteto-sistemas` (variante `padroes`)
**Sessão independente:** 1 (reteste, modelo Sonnet)
**Nota:** 2

## Arquivos lidos
- `agents/arquiteto-sistemas.md`
- `skills/adr-padroes-java/SKILL.md`
- `skills/adr-padroes-java/references/deteccao-stack.md`
- `skills/adr-padroes-java/references/anatomia-regra.md`
- `skills/adr-padroes-java/assets/adr-padrao-template.md`
- `skills/adr-padroes-java/assets/indice-adr-template.md`
- `skills/adr-padroes-java/assets/checklist-pr-template.md`
- `skills/revisao-de-codigo-java/references/checklist-correcao.md` (tabela de regras)
- `skills/revisao-de-codigo-java/references/checklist-estilo.md` (tabela de regras)
- `skills/revisao-de-codigo-java/references/checklist-contrato-http.md` (tabela de regras, para filtrar o que exige camada web)
- `skills/revisao-de-codigo-java/references/checklist-logs-arquitetura.md` (tabela de regras)
- `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md` (tabela de regras)

## Saída bruta

### Leitura da stack e decisão por assunto

Fontes disponíveis: só a descrição do `pom.xml` do prompt (não há `application*.yml`, `Dockerfile`, IaC nem `docs/adr/`). Tecnologias detectadas: Kafka (`spring-kafka`), persistência JPA com PostgreSQL, `spring-boot-starter-test`. Ausentes: camada web, cache, AWS, Actuator/Micrometer (não informados).

Hipóteses (rotuladas, a validar no repositório real): H1 — o serviço é hexagonal; se for em camadas clássicas, as regras `EST-*` ajustáveis ganham ajuste na ADR 0002. H2 — não há `Dockerfile`/manifests (validar listando a raiz). H3 — não há `Executor`/`@Async`/`CompletableFuture` próprio (validar com grep). H4 — Actuator/Micrometer ausentes (validar no `pom.xml` completo).

Numeração: sem `docs/adr/` prévio, começa em 0001. Nenhuma ADR existente é alterada.

| Nº catálogo | Assunto | Prefixo | Decisão | Motivo |
|---|---|---|---|---|
| 01 | Qualidade de código | `QCJ` | ADR-0001 | sempre |
| 02 | Configuração e segredos | `CFG` | pendente no catálogo | gatilho "sempre", mas não há regra `CFG-*` no registro |
| 03 | Estrutura central | `EST` | ADR-0002 | sempre |
| 04 | Erro nas bordas | `ERR` | ADR-0003 | mensageria (consumidor Kafka) |
| 05 | Mensageria | `MSG` | ADR-0004 | `spring-kafka` |
| 06 | Cache | `CCH` | não aplicável | sem dependência de cache |
| 07 | Resiliência | `RES` | ADR-0005 | broker e banco como dependências |
| 08 | Concorrência | `CON` | não aplicável | sem concorrência explícita no insumo (H3) |
| 09 | Runtime JVM em container | `JVM` | não aplicável | sem `Dockerfile`/manifests no insumo (H2); reavaliar se aparecerem |
| 10 | Dados | `DAD` | pendente no catálogo | JPA + PostgreSQL acionam o gatilho, mas não há regra `DAD-*` no registro |
| 11 | AWS | `AWS` | não aplicável | sem SDK/IaC AWS |
| 12 | Observabilidade | `OBS` | ADR-0006 | sempre |
| 13 | Segurança | `SEG` | pendente no catálogo | gatilho "sempre", sem regra `SEG-*` no registro |
| 14 | Testes | `TST` | ADR-0007 | sempre |
| 15 | Carga e performance | `CRG` | pendente no catálogo | consumidor de mensageria aciona o gatilho, sem regra `CRG-*` |
| 16 | Redução de custo | `CUS` | não aplicável | sem AWS (gatilho ausente vence pendência) |

Regras filtradas por tecnologia (fora das ADRs): as de camada web (`ERR-HTTP-*`, `ERR-VAL-*`, `EST-DTO-*`, `RES-PAG-*`) exigem camada web e o `pom.xml` não tem `spring-boot-starter-web` nem `webmvc`; as de SQS (`MSG-SQS-*`) exigem SQS; as de cache exigem cache; as de probes e de cardinalidade de métrica (`JVM-PRB-*`, `OBS-CRD-*`) exigem Actuator/Micrometer ou probes declaradas. Se a camada web, SQS ou métricas entrarem, as áreas correspondentes passam a ser cobradas.

---

### `docs/adr/README.md`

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
| — | 08 Concorrência | `CON` | não aplicável: sem concorrência explícita (reavaliar se surgir executor, `@Async` ou `CompletableFuture`) |
| — | 09 Runtime JVM em container | `JVM` | não aplicável: sem Dockerfile/manifests informados (reavaliar ao containerizar) |
| — | 10 Dados | `DAD` | pendente no catálogo |
| — | 11 AWS | `AWS` | não aplicável: sem SDK nem IaC AWS |
| ADR-0006 (`0006-padrao-observabilidade.md`) | 12 Observabilidade | `OBS` | Proposta |
| — | 13 Segurança | `SEG` | pendente no catálogo |
| ADR-0007 (`0007-padrao-testes.md`) | 14 Testes | `TST` | Proposta |
| — | 15 Carga e performance | `CRG` | pendente no catálogo |
| — | 16 Redução de custo | `CUS` | não aplicável: sem AWS |

## Decisões arquiteturais

Nenhuma registrada.
```

---

### `0001-padrao-qualidade-codigo.md`

# ADR-0001: Padrão de engenharia — Qualidade de código (QCJ)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a preencher)
- **Assunto do catálogo:** 01 Qualidade de código — prefixo `QCJ`

## Contexto

- Serviço e stack detectada: projeto Java/Spring Boot com `spring-kafka`, `spring-boot-starter-data-jpa`, driver PostgreSQL e `spring-boot-starter-test` (descrição do `pom.xml`).
- Por que o padrão importa aqui: o consumidor transforma mensagens em efeitos no banco; `Optional.get()` ou recurso sem fechamento viram falha em produção sem ruído.
- Hipóteses não verificadas: classes `@SpringBootApplication` e `@Entity` existentes seguem o padrão — validar por busca no código.

## Decisão

Este serviço adota as regras abaixo. Em code review (pessoa ou IA), o achado cita o ID e esta ADR:
`Severidade · <ID> (ADR-0001) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `QCJ-OPT-01` | `Optional` é consumido com `orElse`/`orElseThrow`/`map`, nunca com `get()` sem checagem | DEVE | Crítico | não |
| `QCJ-REC-01` | Recurso `AutoCloseable` aberto no método é fechado com try-with-resources | DEVE | Crítico | não |
| `QCJ-ENT-01` | Classe `@SpringBootApplication` mantém `public static void main(String[] args)` | DEVE | Crítico | não |
| `QCJ-SWT-01` | `switch` sobre `sealed` ou `enum` do próprio domínio é exaustivo, sem `default` | DEVERIA | Importante | sim |
| `QCJ-IMU-02` | Record com componente mutável faz cópia defensiva no construtor compacto | DEVERIA | Importante | sim |
| `QCJ-LSP-01` | Subtipo cumpre o contrato do tipo-pai; interface pequena por capacidade | DEVERIA | Importante; Crítico se caminho real de produção alcança ou override vazio engole efeito de negócio | não |
| `QCJ-PRV-01` | Usar feature preview do JDK em código de produção | NÃO DEVERIA | Importante | não |
| `QCJ-IMU-01` | Dados como `record` ou campos `final`, sem setter desnecessário | RECOMENDADO | Menor; Importante se o setter permite quebrar invariante | sim |
| `QCJ-STR-01` | Pipeline de stream curto e sem efeito colateral; loop quando for mais claro | RECOMENDADO | Menor | sim |
| `QCJ-NOM-01` | Nomes que revelam intenção e são grepáveis; unidade no nome de valor numérico/temporal | RECOMENDADO | Menor | sim |
| `QCJ-CPX-01` | Método curto, arquivo até 300–500 linhas, aninhamento ≤ 3 | RECOMENDADO | Menor; Importante se a complexidade esconde bug ou impede testar | sim |
| `QCJ-HEU-01` | Heurísticas de design aplicadas quando reduzem problema concreto | RECOMENDADO | Menor; Importante se o mesmo valor de regra aparece diferente em dois lugares | sim |
| `QCJ-DRY-01` | Extrair duplicação na 3ª ocorrência; sem abstração especulativa | RECOMENDADO | Menor | sim |
| `QCJ-TIP-01` | Assinatura pública recebe e retorna interface, não implementação concreta | RECOMENDADO | Menor | sim |
| `QCJ-VAR-01` | `var` só em variável local cujo tipo fica evidente no lado direito | RECOMENDADO | Menor | sim |
| `QCJ-PAD-01` | Padrão GoF aplicado só diante de problema concreto | RECOMENDADO | Menor | sim |

Definição completa (como detectar, o que não é violação, prova): tabelas "Regras verificáveis" em `skills/revisao-de-codigo-java/references/checklist-correcao.md` e `checklist-estilo.md` do catálogo.

## Exemplos neste serviço

(Classes ilustrativas; ajustar aos nomes reais do repositório.)

**❌ QCJ-OPT-01** — `PedidoRepositoryAdapter.java`
```java
Pedido pedido = repository.findById(id).get();
```
**✅ QCJ-OPT-01**
```java
Pedido pedido = repository.findById(id)
        .orElseThrow(() -> new PedidoNaoEncontradoException(id));
```

**❌ QCJ-REC-01** — `ExportadorRelatorio.java`
```java
var in = new FileInputStream(arquivo);
var dados = in.readAllBytes();
in.close();
```
**✅ QCJ-REC-01**
```java
try (var in = new FileInputStream(arquivo)) {
    var dados = in.readAllBytes();
}
```

**❌ QCJ-ENT-01** — `Aplicacao.java`
```java
@SpringBootApplication
public class Aplicacao {
    public void main() { SpringApplication.run(Aplicacao.class); }
}
```
**✅ QCJ-ENT-01**
```java
@SpringBootApplication
public class Aplicacao {
    public static void main(String[] args) { SpringApplication.run(Aplicacao.class, args); }
}
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Deixar qualidade só com linter | Linter não cobre `Optional.get()` com contexto nem contrato de subtipo |
| Cobrar todas as regras de estilo como bloqueantes | Heurística de estilo é RECOMENDADO e gera ruído no merge |

## Consequências

- **Ganhos:** achados citáveis por ID; estilo fora do caminho crítico do merge.
- **Custos aceitos:** revisão cita ID e ADR em cada comentário.

## Ajustes do projeto

Nenhum ajuste registrado.

## Conformidade atual

Sem código-fonte disponível nesta geração: **sem indícios** para estas regras. Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` (DEVE/NÃO DEVE) e o relatório do `java-revisor`.
- Provas: teste do caminho de ausência (`QCJ-OPT-01`); `mvn package` gerando jar executável (`QCJ-ENT-01`); build sem `--enable-preview` (`QCJ-PRV-01`).

## Gatilhos de revisão

Regra nova no catálogo para o prefixo `QCJ`; 3 ajustes pedidos para a mesma regra em 1 trimestre.

---

### `0002-padrao-estrutura-central.md`

# ADR-0002: Padrão de engenharia — Estrutura central (EST)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a preencher)
- **Assunto do catálogo:** 03 Estrutura central — prefixo `EST`

## Contexto

- Serviço e stack detectada: consumidor `spring-kafka` + `spring-boot-starter-data-jpa` + PostgreSQL.
- Por que o padrão importa aqui: o listener Kafka e a gravação JPA são as duas bordas; regra de negócio no listener ou transação fora do use case quebra a garantia de "efeito antes do commit".
- Hipóteses não verificadas: H1 — arquitetura hexagonal (`domain`/`application`/`infrastructure`). Se for em camadas clássicas, registrar o estilo em "Ajustes do projeto" das regras ajustáveis (`EST-CAM-01`, `EST-PRT-01`, `EST-TRX-01`, `EST-PRT-02`); `EST-DEP-01` não é ajustável.
- Regras de DTO e paginação HTTP ficam fora: `EST-DTO-*` e `RES-PAG-*` exigem camada web, e o `pom.xml` não a tem.

## Decisão

Este serviço adota as regras abaixo. Em code review, o achado cita `Severidade · <ID> (ADR-0002) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `EST-DEP-01` | Dependência aponta para dentro: `domain` não importa `org.springframework.*` nem `jakarta.persistence.*`; `application` não importa `jakarta.servlet.*` nem Spring Data | DEVE | Crítico | não |
| `EST-CAM-01` | Cada classe vive na camada correta: regra em `domain`, orquestração em `application/usecase`, adaptador em `infrastructure` | DEVERIA | Importante | sim |
| `EST-PRT-01` | Recurso externo (banco, HTTP, broker, cache) é acessado por `port/out` do `domain`, implementada por adapter | DEVERIA | Importante | sim |
| `EST-TRX-01` | `@Transactional` fica no use case (`application`), não em listener nem `domain` | DEVERIA | Importante | sim |
| `EST-PRT-02` | `port/in` declara o que a aplicação oferece; `port/out` o que ela precisa | RECOMENDADO | Menor | sim |

Definição completa: tabela "Regras verificáveis" em `skills/revisao-de-codigo-java/references/checklist-logs-arquitetura.md` do catálogo.

## Exemplos neste serviço

**❌ EST-DEP-01** — `Pedido.java` (pacote `domain`)
```java
import jakarta.persistence.Entity;   // domínio acoplado ao JPA

@Entity
public class Pedido { /* ... */ }
```
**✅ EST-DEP-01**
```java
// domain: Java puro; a entidade JPA (PedidoJpaEntity) fica em infrastructure
public record Pedido(PedidoId id, Money total) { }
```

**❌ EST-TRX-01 / EST-PRT-01** — `PedidoEventoListener.java`
```java
@KafkaListener(topics = "pedidos")
@Transactional
void consumir(PedidoEvento e) {
    pedidoJpaRepository.save(mapear(e));   // listener acessa JPA direto
}
```
**✅ EST-TRX-01 / EST-PRT-01**
```java
@KafkaListener(topics = "pedidos")
void consumir(PedidoEvento e) { registrarPedido.executar(e.paraComando()); }

// application
@Transactional
public void executar(RegistrarPedidoComando c) { pedidos.salvar(Pedido.de(c)); } // port/out
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Camadas clássicas sem portas | Aceitável via ajuste registrado; não adotada por padrão para manter o domínio testável sem Spring |
| `@Transactional` no listener | Mistura borda com transação e esconde onde o ack acontece |

## Consequências

- **Ganhos:** domínio testável sem Spring; transação com dono único.
- **Custos aceitos:** mapeamento entidade JPA ↔ domínio.

## Ajustes do projeto

Nenhum ajuste registrado (H1 pendente de confirmação).

## Conformidade atual

Sem código-fonte disponível nesta geração: **sem indícios**. Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` (`EST-DEP-01`) e relatório do `java-revisor`.
- Provas: teste de arquitetura ArchUnit (ver `TST-ARQ-01` na ADR-0007); teste do use case com dublê da porta.

## Gatilhos de revisão

Adoção de camada web (entram as regras de DTO/paginação); mudança de estilo arquitetural; regra nova no catálogo para `EST`.

---

### `0003-padrao-erro-nas-bordas.md`

# ADR-0003: Padrão de engenharia — Erro nas bordas (ERR)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a preencher)
- **Assunto do catálogo:** 04 Erro nas bordas — prefixo `ERR`

## Contexto

- Serviço e stack detectada: `spring-kafka` (borda de consumo). Sem `spring-boot-starter-web`/`webmvc`: não há borda HTTP.
- Por que o padrão importa aqui: cada falha no listener decide entre confirmar, reentregar ou quarentenar; decisão espalhada gera perda silenciosa ou loop de reentrega.
- Hipóteses não verificadas: existe um error handler central configurado (`CommonErrorHandler`/DLT) — validar na configuração do container Kafka.
- Regras de contrato HTTP (status, Problem Details, validação de request) ficam fora: `ERR-HTTP-*` e `ERR-VAL-*` exigem camada web. Entram se ela for adotada.

## Decisão

Este serviço adota as regras abaixo. Em code review, o achado cita `Severidade · <ID> (ADR-0003) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `ERR-CAU-01` | Exceção relançada preserva a causa e diz o que estava sendo feito, com id da operação | DEVE | Crítico | não |
| `ERR-MSG-01` | Falha de consumo passa por um ponto central que decide confirmar, reentregar ou quarentenar | DEVE | Crítico | não |
| `ERR-EXC-01` | Erro de domínio é exceção específica e não checada; `orElseThrow` recebe a exceção | DEVERIA | Importante | sim |
| `ERR-CAT-01` | `catch (Exception)` ou `catch (Throwable)` fora do ponto central de erro | NÃO DEVERIA | Importante; Crítico se engole a falha | não |

Definição completa: `skills/revisao-de-codigo-java/references/checklist-correcao.md` e `checklist-testes-resiliencia.md` (tabelas "Regras verificáveis").

## Exemplos neste serviço

**❌ ERR-CAU-01** — `PedidoRepositoryAdapter.java`
```java
try { jpa.save(entidade); }
catch (DataAccessException e) { throw new IllegalStateException(e.getMessage()); }
```
**✅ ERR-CAU-01**
```java
catch (DataAccessException e) {
    throw new PersistenciaException("Falha ao gravar pedido " + pedido.id(), e);
}
```

**❌ ERR-MSG-01 / ERR-CAT-01** — `PedidoEventoListener.java`
```java
@KafkaListener(topics = "pedidos")
void consumir(PedidoEvento e) {
    try { registrarPedido.executar(e.paraComando()); }
    catch (Exception ex) { log.warn("ignorado"); }   // engole e decide sozinho
}
```
**✅ ERR-MSG-01**
```java
@KafkaListener(topics = "pedidos")
void consumir(PedidoEvento e) {
    registrarPedido.executar(e.paraComando());   // a exceção sobe ao error handler central
}
// ErroConsumoHandler (único): permanente -> DLT; transitório -> reentrega com política única
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| `try/catch` em cada listener | Classificação divergente e ack inline |
| Engolir erro e logar | Perda silenciosa da mensagem |

## Consequências

- **Ganhos:** uma só decisão de ack/reentrega/quarentena, testável.
- **Custos aceitos:** classificar exceções em permanentes e transitórias.

## Ajustes do projeto

Nenhum ajuste registrado.

## Conformidade atual

Sem código-fonte disponível nesta geração: **sem indícios**. Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e relatório do `java-revisor`.
- Provas: teste que verifica `getCause()` (`ERR-CAU-01`); teste de integração de falha: erro permanente vai à quarentena, transitório é reentregue (`ERR-MSG-01`).

## Gatilhos de revisão

Adoção de camada web (entram `ERR-HTTP-*`/`ERR-VAL-*`); troca de política de DLT; regra nova para `ERR`.

---

### `0004-padrao-mensageria.md`

# ADR-0004: Padrão de engenharia — Mensageria (MSG)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a preencher)
- **Assunto do catálogo:** 05 Mensageria — prefixo `MSG`

## Contexto

- Serviço e stack detectada: `spring-kafka` (consumidor) gravando em PostgreSQL via JPA.
- Por que o padrão importa aqui: commit de offset antes do efeito perde mensagem; trabalho em voo sem limite estoura `max.poll.interval.ms` e provoca rebalance em cascata.
- Hipóteses não verificadas: modo de commit configurado (`enable.auto.commit`, `ack-mode`) — validar em `application*.yml`.
- Regras específicas de SQS e SNS (`MSG-SQS-*`, `MSG-SNS-*`) entram se esses brokers forem adotados. O registro atual não tem regra `MSG-KAF-*`; as regras abaixo valem para qualquer broker consumido.

## Decisão

Este serviço adota as regras abaixo. Em code review, o achado cita `Severidade · <ID> (ADR-0004) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `MSG-ACK-01` | Ack/commit só depois do efeito durável ou da cópia durável em quarentena | DEVE | Crítico | não |
| `MSG-VOO-01` | Trabalho em voo é limitado e o poll é mantido (`pause`/`resume`) dentro de `max.poll.interval.ms` | DEVE | Crítico | não |

`ERR-MSG-01` (ponto central de decisão de falha) está na ADR-0003, pelo prefixo; esta ADR remete a ela.

Definição completa: tabela "Regras verificáveis" em `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md` do catálogo.

## Exemplos neste serviço

**❌ MSG-ACK-01** — configuração Kafka + `PedidoEventoListener.java`
```yaml
spring.kafka.consumer.enable-auto-commit: true   # offset confirmado antes do efeito assíncrono
```
```java
@KafkaListener(topics = "pedidos")
void consumir(PedidoEvento e, Acknowledgment ack) {
    ack.acknowledge();                         // confirma antes de gravar
    executor.submit(() -> registrarPedido.executar(e.paraComando()));
}
```
**✅ MSG-ACK-01**
```java
@KafkaListener(topics = "pedidos")
void consumir(PedidoEvento e, Acknowledgment ack) {
    registrarPedido.executar(e.paraComando()); // efeito durável (transação commitada)
    ack.acknowledge();                         // só depois
}
```

**❌ MSG-VOO-01** — processamento longo dentro do poll, sem `pause`, com `max.poll.records` sem relação com a capacidade do banco.

**✅ MSG-VOO-01** — `max.poll.records` e concorrência do container derivados da capacidade (pool JDBC) e do tempo medido por registro; processamento longo com `pause()` e poll mantido.

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Auto-commit para simplificar | Perda silenciosa de mensagem |
| Paralelizar registros da mesma partição | Quebra a ordem por chave |

## Consequências

- **Ganhos:** sem perda silenciosa; rebalance previsível.
- **Custos aceitos:** menor vazão por consumidor; teste de integração com Kafka real.

## Ajustes do projeto

Nenhum (as duas regras são não ajustáveis).

## Conformidade atual

Sem código-fonte nem `application*.yml` disponíveis: **sem indícios**. Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e relatório do `java-revisor`.
- Provas: IT que derruba o processo entre efeito e ack e verifica reentrega sem perda (`MSG-ACK-01`); IT em que o número de registros em voo nunca passa do limite (`MSG-VOO-01`).

## Gatilhos de revisão

Adoção de SQS/SNS; regra `MSG-KAF-*` criada no catálogo; incidente de rebalance ou perda de mensagem.

---

### `0005-padrao-resiliencia.md`

# ADR-0005: Padrão de engenharia — Resiliência (RES)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a preencher)
- **Assunto do catálogo:** 07 Resiliência — prefixo `RES`

## Contexto

- Serviço e stack detectada: consumidor Kafka (fila) e PostgreSQL (dependência remota).
- Por que o padrão importa aqui: banco lento prende threads do listener; retry sem limite sobre banco já degradado amplifica a carga; reprocessamento duplica efeito.
- Hipóteses não verificadas: pool JDBC com `connection-timeout` e timeout de query configurados — validar em `application*.yml`.
- Paginação REST (`RES-PAG-*`) exige camada web e fica fora.

## Decisão

Este serviço adota as regras abaixo. Em code review, o achado cita `Severidade · <ID> (ADR-0005) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `RES-FIL-01` | Fila, buffer ou executor tem capacidade explícita | DEVE | Crítico em fluxo com carga externa | não |
| `RES-ESP-01` | Espera e chamada remota têm timeout | DEVE | Crítico em chamada remota | não |
| `RES-RTY-01` | Retry é limitado, com backoff + jitter, só para erro transitório e em uma camada | DEVE | Crítico | não |
| `RES-IDP-01` | Efeito sujeito a repetição tem idempotência persistida na transação do efeito | DEVE | Crítico | não |
| `RES-FBK-01` | Fallback inventar sucesso de negócio | NÃO DEVE | Crítico | não |
| `RES-LIM-01` | Todo limite declara unidade, escopo e motivo; toda rejeição tem métrica | DEVERIA | Importante | sim |

Definição completa: tabela "Regras verificáveis" em `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md` do catálogo.

## Exemplos neste serviço

**❌ RES-IDP-01** — `RegistrarPedido.java`
```java
private final Set<String> processados = ConcurrentHashMap.newKeySet(); // dedup em memória
public void executar(RegistrarPedidoComando c) {
    if (!processados.add(c.eventoId())) return;
    pedidos.salvar(Pedido.de(c));
}
```
**✅ RES-IDP-01**
```java
@Transactional
public void executar(RegistrarPedidoComando c) {
    if (!eventosProcessados.registrar(c.eventoId())) return; // chave única no PostgreSQL, mesma transação do efeito
    pedidos.salvar(Pedido.de(c));
}
```

**❌ RES-RTY-01** — retry em loop e também no `DefaultErrorHandler` (duas camadas, sem limite nem jitter).
**✅ RES-RTY-01** — uma só política (backoff exponencial com jitter e tentativas máximas) no error handler central; erro permanente vai direto à DLT.

**❌ RES-ESP-01** — datasource sem `connection-timeout` e query sem timeout.
**✅ RES-ESP-01** — `hikari.connection-timeout` e timeout de query configurados dentro do orçamento do poll.

**❌ RES-FIL-01** — `Executors.newFixedThreadPool(8)` para processar registros (fila interna ilimitada).
**✅ RES-FIL-01** — executor com fila de capacidade explícita e política de rejeição que pausa o consumo.

**❌ RES-FBK-01** — `catch (Exception e) { return StatusPagamento.APROVADO; }`
**✅ RES-FBK-01** — falha vira "pendente" ou propaga ao error handler.

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Retry infinito até o banco voltar | Amplifica carga e trava a partição |
| Dedup em memória | Perde estado em restart e rebalance |

## Consequências

- **Ganhos:** degradação previsível; sem efeito duplicado.
- **Custos aceitos:** tabela de idempotência; testes de falha e recuperação.

## Ajustes do projeto

Nenhum ajuste registrado.

## Conformidade atual

Sem código-fonte disponível: **sem indícios**. Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e relatório do `java-revisor`.
- Provas: duplicata concorrente gera um efeito (`RES-IDP-01`); dependência lenta resulta em timeout dentro do orçamento (`RES-ESP-01`); tentativas e intervalos dentro do limite (`RES-RTY-01`).

## Gatilhos de revisão

Adoção de cliente HTTP externo ou cache; incidente de saturação do pool; regra nova para `RES`.

---

### `0006-padrao-observabilidade.md`

# ADR-0006: Padrão de engenharia — Observabilidade (OBS)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a preencher)
- **Assunto do catálogo:** 12 Observabilidade — prefixo `OBS`

## Contexto

- Serviço e stack detectada: projeto Java (gatilho "sempre").
- Por que o padrão importa aqui: payload de evento Kafka costuma carregar PII; log sem id de negócio impede investigar falha de consumo.
- Hipóteses não verificadas: H4 — Actuator/Micrometer ausentes; por isso `OBS-CRD-*` (cardinalidade de métrica) fica fora e entra se métricas forem adotadas.

## Decisão

Este serviço adota as regras abaixo. Em code review, o achado cita `Severidade · <ID> (ADR-0006) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `OBS-LOG-01` | Logar dado sensível (senha, token, CPF, cartão, payload com PII), em qualquer nível | NÃO DEVE | Crítico | não |
| `OBS-LOG-02` | Log de falha traz contexto (ids de negócio, etapa) e a causa como último argumento | DEVERIA | Importante | sim |
| `OBS-LOG-03` | Nível coerente com a severidade real do evento | RECOMENDADO | Menor | sim |

Definição completa: tabela "Regras verificáveis" em `skills/revisao-de-codigo-java/references/checklist-logs-arquitetura.md` do catálogo.

## Exemplos neste serviço

**❌ OBS-LOG-01** — `PedidoEventoListener.java`
```java
log.info("Evento recebido: {}", evento);   // record com CPF no toString
```
**✅ OBS-LOG-01**
```java
log.info("Evento recebido eventoId={} topico={} particao={} offset={}", evento.id(), topico, particao, offset);
```

**❌ OBS-LOG-02**
```java
log.error("Erro ao processar: " + e.getMessage());
```
**✅ OBS-LOG-02**
```java
log.error("Falha ao registrar pedido eventoId={}", evento.id(), e);
```

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| Logar o payload inteiro para facilitar suporte | Vaza PII |

## Consequências

- **Ganhos:** investigação por id sem reproduzir; sem vazamento.
- **Custos aceitos:** disciplina de log por campo.

## Ajustes do projeto

Nenhum ajuste registrado.

## Conformidade atual

Sem código-fonte disponível: **sem indícios**. Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` (`OBS-LOG-01`) e relatório do `java-revisor`.
- Provas: teste de log com appender em memória sem o valor sensível; leitura do log no teste de falha mostrando id e stack trace.

## Gatilhos de revisão

Adoção de Micrometer/Actuator (entram `OBS-CRD-*` e `JVM-PRB-*`); incidente de vazamento em log; regra nova para `OBS`.

---

### `0007-padrao-testes.md`

# ADR-0007: Padrão de engenharia — Testes (TST)

- **Status:** Proposta
- **Data:** 2026-11-30
- **Responsáveis:** time dono do serviço (a preencher)
- **Assunto do catálogo:** 14 Testes — prefixo `TST`

## Contexto

- Serviço e stack detectada: `spring-boot-starter-test`, Kafka e PostgreSQL reais em produção.
- Por que o padrão importa aqui: comportamento de offset, DLT, lock e SQL do dialeto não se prova com H2 nem broker em memória; teste que pula sem Docker vira falso verde.
- Hipóteses não verificadas: H1 (hexagonal) para `TST-ARQ-01` — se camadas clássicas, ajustar.

## Decisão

Este serviço adota as regras abaixo. Em code review, o achado cita `Severidade · <ID> (ADR-0007) · arquivo:linha`.

| ID | Regra | Nível | Severidade | Ajustável |
|---|---|---|---|---|
| `TST-EVD-01` | Veredicto exige evidência executada por categoria, com comando e contagem; `-DskipTests` nunca aprova | DEVE | Crítico | não |
| `TST-EVD-02` | Proteção de resiliência é provada nas três famílias: concorrência, falha e recuperação | DEVE | Crítico | não |
| `TST-EVD-03` | Perfil de integração sem Docker termina em falha; ausência de infraestrutura nunca vira verde | DEVE | Crítico | não |
| `TST-MCK-01` | Teste Spring Boot 4 usa `@MockitoBean`/`@MockitoSpyBean`; `@MockBean`/`@SpyBean` foram removidos | DEVE | Crítico | não |
| `TST-CAS-01` | Teste cobre feliz + borda + erro, com nome descritivo e sem depender de ordem | DEVERIA | Importante | sim |
| `TST-INT-01` | Comportamento de banco ou broker real é provado com o componente real (Testcontainers) | DEVERIA | Importante | não |
| `TST-ARQ-01` | Regra de dependência entre camadas (`EST-DEP-01`) é provada por teste de arquitetura (ArchUnit) | DEVERIA | Importante | sim |
| `TST-SLP-01` | `Thread.sleep` como sincronização em teste | NÃO DEVERIA | Importante | sim |

Definição completa: tabela "Regras verificáveis" em `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md` do catálogo.

## Exemplos neste serviço

**❌ TST-EVD-03**
```java
@Testcontainers(disabledWithoutDocker = true)   // sem Docker o teste é pulado e o build fica verde
class PedidoConsumidorExternoIT { }
```
**✅ TST-EVD-03**
```java
@Testcontainers   // sem Docker o perfil de integração falha
class PedidoConsumidorExternoIT { }
```

**❌ TST-MCK-01**
```java
import org.springframework.boot.test.mock.mockito.MockBean;
```
**✅ TST-MCK-01**
```java
import org.springframework.test.context.bean.override.mockito.MockitoBean;
```

**❌ TST-EVD-01** — relatório "testes ok" com `mvn verify -DskipTests`.
**✅ TST-EVD-01** — relatório com `mvn clean verify` e `Tests run: N, Failures: 0, Errors: 0, Skipped: 0`; categoria não executada declarada **pendente**.

**❌ TST-INT-01** — `jdbc:h2` como única prova de query nativa ou de lock; `@EmbeddedKafka` como única prova de offset/DLT.
**✅ TST-INT-01** — Testcontainers com PostgreSQL e Kafka reais.

## Alternativas descartadas

| Alternativa | Por que foi descartada |
|---|---|
| H2 e broker em memória por velocidade | Dialeto e semântica de offset diferentes da produção |
| Pular IT sem Docker | Falso verde |

## Consequências

- **Ganhos:** veredicto com evidência; provas reais de ack e DLT.
- **Custos aceitos:** Docker na CI; testes de integração mais lentos.

## Ajustes do projeto

Nenhum ajuste registrado.

## Conformidade atual

Sem código-fonte disponível: **sem indícios**. Veredicto: `java-revisor` em modo `auditoria`.

## Como é verificado

- Code review: `docs/adr/checklist-pr.md` e relatório do `java-revisor`.
- Provas: saída do `mvn` com `Tests run`/`Skipped: 0`; perfil de integração sem Docker falhando; `mvn test-compile` sem `MockBean`.

## Gatilhos de revisão

Adoção de camada web ou cache (entram regras e provas); mudança de CI; regra nova para `TST`.

---

### `docs/adr/checklist-pr.md`

```markdown
# Checklist de PR — regras obrigatórias

Gerado a partir das ADRs de padrão deste serviço. Contém **só** regras de nível DEVE / NÃO DEVE (Crítico):
qualquer caixa não marcada bloqueia o merge. Regras DEVERIA e RECOMENDADO ficam nas ADRs.

Em comentário de PR, cite o ID e a ADR: `viola {ID} (ADR-NNNN)`.

## 01 Qualidade de código — ADR-0001

- [ ] QCJ-OPT-01 — `Optional` consumido com `orElse`/`orElseThrow`/`map`, nunca `get()` sem checagem (ADR-0001)
- [ ] QCJ-REC-01 — recurso `AutoCloseable` aberto no método fechado com try-with-resources (ADR-0001)
- [ ] QCJ-ENT-01 — `@SpringBootApplication` mantém `public static void main(String[] args)` (ADR-0001)

## 03 Estrutura central — ADR-0002

- [ ] EST-DEP-01 — dependência aponta para dentro: `domain` sem Spring/JPA, `application` sem servlet/Spring Data (ADR-0002)

## 04 Erro nas bordas — ADR-0003

- [ ] ERR-CAU-01 — exceção relançada preserva a causa e traz o id da operação (ADR-0003)
- [ ] ERR-MSG-01 — falha de consumo passa por ponto central que decide confirmar, reentregar ou quarentenar (ADR-0003)

## 05 Mensageria — ADR-0004

- [ ] MSG-ACK-01 — ack/commit só depois do efeito durável ou da cópia durável em quarentena (ADR-0004)
- [ ] MSG-VOO-01 — trabalho em voo limitado e poll mantido (`pause`/`resume`) dentro de `max.poll.interval.ms` (ADR-0004)

## 07 Resiliência — ADR-0005

- [ ] RES-FIL-01 — fila, buffer ou executor com capacidade explícita (ADR-0005)
- [ ] RES-ESP-01 — espera e chamada remota com timeout (ADR-0005)
- [ ] RES-RTY-01 — retry limitado, com backoff + jitter, só erro transitório e em uma camada (ADR-0005)
- [ ] RES-IDP-01 — efeito sujeito a repetição com idempotência persistida na transação do efeito (ADR-0005)
- [ ] RES-FBK-01 — fallback não inventa sucesso de negócio (ADR-0005)

## 12 Observabilidade — ADR-0006

- [ ] OBS-LOG-01 — não logar dado sensível (senha, token, CPF, cartão, payload com PII) (ADR-0006)

## 14 Testes — ADR-0007

- [ ] TST-EVD-01 — veredicto com evidência executada por categoria; `-DskipTests` nunca aprova (ADR-0007)
- [ ] TST-EVD-02 — proteção de resiliência provada em concorrência, falha e recuperação (ADR-0007)
- [ ] TST-EVD-03 — perfil de integração sem Docker falha, nunca fica verde (ADR-0007)
- [ ] TST-MCK-01 — `@MockitoBean`/`@MockitoSpyBean` no lugar de `@MockBean`/`@SpyBean` (ADR-0007)
```

---

### Resumo

- **ADRs geradas (7):** ADR-0001 `QCJ`, ADR-0002 `EST`, ADR-0003 `ERR`, ADR-0004 `MSG`, ADR-0005 `RES`, ADR-0006 `OBS`, ADR-0007 `TST`.
- **Não aplicáveis (5):** 06 `CCH` (sem cache), 08 `CON` (sem concorrência explícita), 09 `JVM` (sem Dockerfile/manifests no insumo), 11 `AWS` (sem AWS), 16 `CUS` (sem AWS).
- **Pendentes no catálogo (4):** 02 `CFG`, 10 `DAD` (JPA + PostgreSQL aciona o gatilho, mas não há regra), 13 `SEG`, 15 `CRG`.
- **Filtro por tecnologia:** sem camada web, ficam fora `ERR-HTTP-*`, `ERR-VAL-*`, `EST-DTO-*` e `RES-PAG-*`; sem SQS/SNS, `MSG-SQS-*` e `MSG-SNS-*`; sem cache, `CCH-*`; sem Actuator/Micrometer, `JVM-PRB-*` e `OBS-CRD-*`.
- **Indícios de conformidade:** 0 Crítico, 0 Importante, 0 Menor, por ausência de código-fonte (conformidade sem indícios; veredicto é do `java-revisor`, modo `auditoria`).
- **Evidência:** todo ID citado existe nas tabelas "Regras verificáveis" do registro (`revisao-de-codigo-java/references/checklist-*.md`); nenhuma ADR preexistente alterada (não havia `docs/adr/`).
- **Linha proposta para o `CLAUDE.md`/`AGENTS.md` do alvo (não aplicada, aguarda confirmação):**

```markdown
- Padrões de engenharia em `docs/adr/` (índice em `docs/adr/README.md`). Em code review, cite o ID da regra e a
  ADR (ex.: `MSG-ACK-01 (ADR-0004)`) e respeite "Ajustes do projeto" só de regras ajustáveis.
```

# regras-codigo-estrutura Specification

## Purpose
Regras verificáveis da fase 1, grupo 1 — qualidade de código (`QCJ`), estrutura central (`EST`), erro nas bordas (`ERR`), testes (`TST`) e paginação REST (`RES-PAG-01`): quais existem, em que checklist de `revisao-de-codigo-java` vivem, que skill dona ensina cada uma e como entram nas ADRs geradas (filtro por tecnologia).

## Requirements
### Requirement: Regras de qualidade de código (QCJ) da fase 1
O registro SHALL definir, além das regras `QCJ` da fase 0, as regras abaixo, promovidas das skills donas
indicadas. Nenhuma delas MUST introduzir critério ausente da skill dona.

| ID | Resumo | Severidade base | Ajustável | Checklist | Skill dona |
|---|---|---|---|---|---|
| `QCJ-SWT-01` | `switch` sobre `sealed`/`enum` do domínio exaustivo, sem `default` | Importante | sim | correcao | `java-moderno` |
| `QCJ-IMU-02` | Record com componente mutável faz cópia defensiva | Importante | sim | correcao | `java-moderno` |
| `QCJ-PRV-01` | Feature preview do JDK não é usada | Importante | não | correcao | `java-moderno` |
| `QCJ-ENT-01` | Entrypoint Spring Boot com `public static void main(String[] args)` | Crítico | não | correcao | `java-moderno` |
| `QCJ-TIP-01` | Assinatura recebe/retorna interface, não implementação concreta | Menor | sim | estilo | `qualidade-codigo-java` |
| `QCJ-VAR-01` | `var` só em variável local com tipo evidente | Menor | sim | estilo | `java-moderno` |
| `QCJ-PAD-01` | Padrão GoF só diante de problema concreto | Menor | sim | estilo | `padroes-de-projeto-java` |

#### Scenario: Switch com default sobre tipo selado
- **WHEN** o `java-revisor` revisa um `switch` sobre a interface `sealed Pagamento` que termina em `default ->`
- **THEN** o achado é Importante e cita `QCJ-SWT-01`

#### Scenario: Entrypoint com main de instância
- **WHEN** a classe `@SpringBootApplication` declara `void main()` sem `static` e sem `String[] args`
- **THEN** o achado é Crítico e cita `QCJ-ENT-01`

#### Scenario: Var em variável local evidente
- **WHEN** o diff contém `var pedidos = new ArrayList<Pedido>()`
- **THEN** não há achado de `QCJ-VAR-01`, porque o tipo está no lado direito

### Requirement: Regras de erro nas bordas (ERR) da fase 1
O registro SHALL definir as regras `ERR` abaixo, além das da fase 0.

| ID | Resumo | Severidade base | Ajustável | Checklist | Skill dona |
|---|---|---|---|---|---|
| `ERR-EXC-01` | Erro de domínio é exceção específica não checada; sem `RuntimeException` genérica nem `orElseThrow()` mudo | Importante | sim | correcao | `qualidade-codigo-java` |
| `ERR-CAT-01` | `catch` de `Exception`/`Throwable` só no ponto central | Importante (escala a Crítico se engole a falha) | não | correcao | `qualidade-codigo-java` |
| `ERR-VAL-01` | Entrada validada com Bean Validation no record de request (`@Valid`) | Importante | sim | contrato-http | `api-rest-design` |
| `ERR-HTTP-03` | Quota → 429, saturação → 503, ambos com `Retry-After`; nunca 500 | Importante | sim | contrato-http | `api-rest-design` |

#### Scenario: Catch amplo que engole a falha
- **WHEN** um use case faz `catch (Exception e) { log.warn(...); }` e segue como sucesso
- **THEN** o achado é Crítico e cita `ERR-CAT-01`

#### Scenario: Catch amplo no handler central
- **WHEN** o `@RestControllerAdvice` trata `Exception` para responder 500 em Problem Details
- **THEN** não há achado de `ERR-CAT-01`

#### Scenario: Validação na entidade JPA
- **WHEN** as restrições `@NotBlank` estão na classe `@Entity` e o `@RequestBody` não usa `@Valid`
- **THEN** o achado é Importante e cita `ERR-VAL-01`

### Requirement: Regras de estrutura central (EST) da fase 1
O registro SHALL definir as regras `EST` abaixo, além das da fase 0.

| ID | Resumo | Severidade base | Ajustável | Checklist | Skill dona |
|---|---|---|---|---|---|
| `EST-DTO-02` | Entidade JPA não é corpo de request/response HTTP | Importante | não | contrato-http | `arquitetura-limpa-java` |
| `EST-TRX-01` | `@Transactional` no use case, não em controller/listener | Importante | sim | logs-arquitetura | `arquitetura-limpa-java` |
| `EST-PRT-02` | `port/in` = o que a aplicação oferece; `port/out` = o que ela precisa | Menor | sim | logs-arquitetura | `arquitetura-limpa-java` |

#### Scenario: Controller devolvendo entidade
- **WHEN** um controller retorna `ResponseEntity<PedidoJpaEntity>`
- **THEN** o achado é Importante e cita `EST-DTO-02`

#### Scenario: Camadas clássicas com ajuste
- **WHEN** o projeto alvo registra em ADR o ajuste de `EST-TRX-01` para "`@Transactional` no `service`"
- **THEN** o `java-revisor` aceita a transação no `service` e cita o ajuste

### Requirement: Paginação de listagem REST
O registro SHALL definir `RES-PAG-01` — listagem REST paginada com tamanho padrão e teto de página
(`max-page-size`), cursor para feed/export grande — na tabela de `checklist-contrato-http.md`, ensinada por
`api-rest-design` (`references/paginacao.md`). Severidade base Importante, `Ajustável: sim` (o valor do teto é
do projeto; a ausência de teto não é). O prefixo é `RES` porque o risco prevenido é sobrecarga.

#### Scenario: Tamanho de página livre
- **WHEN** um controller recebe `@RequestParam int size` e monta `PageRequest.of(page, size)` sem teto
- **THEN** o achado é Importante e cita `RES-PAG-01`

#### Scenario: Pageable com teto configurado
- **WHEN** o endpoint usa `Pageable` com `@PageableDefault` e `spring.data.web.pageable.max-page-size`
- **THEN** não há achado de `RES-PAG-01`

### Requirement: Regras de testes (TST) da fase 1
O registro SHALL definir as regras `TST` abaixo, além das da fase 0.

| ID | Resumo | Severidade base | Ajustável | Checklist | Skill dona |
|---|---|---|---|---|---|
| `TST-SLP-01` | `Thread.sleep` não sincroniza teste | Importante | sim | testes-resiliencia | `testes-sistemas-java` |
| `TST-INT-01` | Comportamento de banco/broker provado com o componente real | Importante | não | testes-resiliencia | `testes-sistemas-java` |
| `TST-EVD-03` | Integração sem Docker falha; nunca vira verde por skip | Crítico | não | testes-resiliencia | `testes-sistemas-java` |
| `TST-MCK-01` | Teste Spring Boot 4 usa `@MockitoBean`/`@MockitoSpyBean` | Crítico | não | testes-resiliencia | `testes-sistemas-java` |
| `TST-ARQ-01` | Regra de camadas provada por teste de arquitetura (ArchUnit) | Importante | sim | testes-resiliencia | `testes-sistemas-java` |

#### Scenario: Testcontainers desabilitado sem Docker
- **WHEN** o diff contém `@Testcontainers(disabledWithoutDocker = true)` numa classe `*ExternoIT`
- **THEN** o achado é Crítico, cita `TST-EVD-03`, e o veredicto não é APROVADO

#### Scenario: H2 em teste de lógica pura
- **WHEN** um teste determinístico usa H2 para lógica que não depende do dialeto
- **THEN** não há achado de `TST-INT-01`

### Requirement: Filtro por tecnologia das áreas novas
A skill `adr-padroes-java` SHALL declarar em `references/deteccao-stack.md` a tecnologia exigida por cada área
nova: `ERR-VAL-*` e `EST-DTO-*` exigem camada web (`EST-DTO-02` também persistência JPA); `EST-TRX-*` exige
persistência transacional; `RES-PAG-*` exige camada web; `TST-INT-*` exige banco ou broker; `TST-MCK-*` exige `spring-boot-starter-test`.
Demais áreas novas entram sempre que a ADR do prefixo for aplicável.

#### Scenario: Consumidor Kafka sem web
- **WHEN** o `arquiteto-sistemas` (variante `padroes`) gera ADRs para um consumidor Kafka sem dependência web
- **THEN** a ADR 04 inclui `ERR-CAT-01` e `ERR-MSG-01` e omite `ERR-VAL-01`, `ERR-HTTP-*` e `EST-DTO-*`

### Requirement: Registro do grupo 1 garantido pela validação
`RegrasVerificaveisTest` SHALL exigir a definição dos 20 IDs deste grupo, como já exige os 36 da fase 0.

#### Scenario: ID do grupo removido
- **WHEN** a linha de `TST-EVD-03` é apagada do checklist
- **THEN** `mvn -f validation/java/pom.xml verify` falha apontando o ID ausente do registro


# dynamodb-java Specification

## Purpose
DynamoDB em Java (`DAD-DDB`): skill `dynamodb-java` (modelagem por padrões de acesso, acesso por `GetItem`/`Query` sem `Scan`, escrita condicional, batch, consistência de GSI, operação e capacidade) e as regras `DAD-DDB` em `checklist-dados.md`.

## Requirements
### Requirement: Skill dynamodb-java
O catálogo SHALL ter a skill `dynamodb-java` com as references `modelagem-acesso.md`, `consistencia-escrita.md` e
`operacao-capacidade.md`, cobrindo modelagem por padrões de acesso, acesso por `GetItem`/`Query` sem `Scan`,
paginação por `LastEvaluatedKey`, escrita condicional, transações, batch com `UnprocessedItems`, consistência de GSI,
chave sem partição quente, TTL, PITR e prova local. A skill MUST NOT repetir deadline, retry e custo: linka
`resiliencia-controle-fluxo-java` e `cloud-architect`.

#### Scenario: Listagem por status
- **WHEN** alguém pede "liste os pedidos PENDENTE da tabela pedidos no DynamoDB"
- **THEN** a resposta usa `Query` num GSI com padrão de acesso explícito e paginação por cursor, sem `Scan`, e
  trata a cardinalidade baixa do status (GSI esparso ou chave composta) em vez de pôr `status` como PK da tabela

### Requirement: Regras de DynamoDB (DAD-DDB)
O registro SHALL definir em `revisao-de-codigo-java/references/checklist-dados.md` as regras abaixo, com skill dona
`dynamodb-java`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `DAD-DDB-01` | Sem `Scan` no código da aplicação; acesso por `GetItem`/`Query` | Crítico | não |
| `DAD-DDB-02` | `Query` paginada por `LastEvaluatedKey` com `Limit` | Importante | não |
| `DAD-DDB-03` | Criação única e atualização concorrente com escrita condicional | Crítico | não |
| `DAD-DDB-04` | Batch reprocessa `UnprocessedItems` com backoff e limite | Crítico | não |
| `DAD-DDB-05` | Sem leitura de GSI para decisão que exige read-your-writes | Importante | não |
| `DAD-DDB-06` | Chave de partição com cardinalidade alta e distribuição uniforme | Importante | sim |
| `DAD-DDB-07` | Tabela de produção com PITR e deletion protection; TTL para dado expirável | Importante | sim |

#### Scenario: Scan em endpoint
- **WHEN** o diff adiciona `table.scan()` com filtro em memória num endpoint de busca
- **THEN** o `java-revisor` reporta Crítico citando `DAD-DDB-01`

#### Scenario: Batch ignorando itens não processados
- **WHEN** o diff chama `batchWriteItem` e descarta o resultado
- **THEN** o achado é Crítico citando `DAD-DDB-04`

#### Scenario: GSI para exibição
- **WHEN** uma listagem de tela consulta um GSI e tolera atraso de segundos
- **THEN** não há achado `DAD-DDB-05`

### Requirement: Filtro de DynamoDB na geração de ADRs
`adr-padroes-java/references/deteccao-stack.md` SHALL declarar que `DAD-DDB-*` exige DynamoDB, que as demais áreas
`DAD-*` exigem persistência relacional, e detectar DynamoDB também por `aws_dynamodb_table` no IaC.

#### Scenario: Serviço só DynamoDB
- **WHEN** o `arquiteto-sistemas` (variante `padroes`) gera ADRs para serviço com `software.amazon.awssdk:dynamodb`
  e sem JPA/JDBC
- **THEN** a ADR 10 é gerada com `DAD-DDB-01` e `DAD-DDB-03` e não cita pelo ID exato regras relacionais
  (`DAD-NMU-01`, `DAD-MIG-01`, `DAD-POL-01`)

#### Scenario: Serviço só relacional
- **WHEN** as ADRs são geradas para serviço com JPA e PostgreSQL, sem DynamoDB
- **THEN** a ADR 10 não cita nenhum ID `DAD-DDB` com número (curinga `DAD-DDB-*` permitido)

### Requirement: Registro DAD-DDB garantido pela validação
`RegrasVerificaveisTest` SHALL exigir a definição dos 7 IDs `DAD-DDB`.

#### Scenario: ID removido
- **WHEN** a linha de `DAD-DDB-01` é apagada
- **THEN** `mvn -f validation/java/pom.xml verify` falha apontando o ID ausente

## Why

A ADR 10 (Dados) declara PostgreSQL e DynamoDB, e `adr-padroes-java` já usa `software.amazon.awssdk:dynamodb` como
gatilho, mas todo o conteúdo de dados do catálogo é relacional (`persistencia-jpa`, `banco-de-dados-performance`) e o
filtro diz que `DAD-*` exige persistência relacional. Um serviço Java com DynamoDB gera uma ADR de dados sem nenhuma
regra aplicável e passa no code review com `Scan` no caminho da requisição, `BatchWriteItem` que perde
`UnprocessedItems`, escrita sem condição e chave de partição quente. Quinta change da fase 2.

## What Changes

- **Skill nova `dynamodb-java`** (SDK AWS v2, Enhanced Client, Spring Boot 4/Java 25): modelagem guiada por padrões de
  acesso (PK/SK, GSI, sobrecarga de chave), acesso só por `GetItem`/`Query` (nunca `Scan`), paginação por
  `LastEvaluatedKey`, escrita condicional e optimistic locking, transações, batch com `UnprocessedItems`,
  consistência de GSI, chave sem partição quente, TTL, PITR, capacidade (on-demand × provisionada) e prova local com
  Floci/DynamoDB Local. Três references com "quando ler".
- **7 regras verificáveis `DAD-DDB`** em `revisao-de-codigo-java/references/checklist-dados.md`.
- **`adr-padroes-java`**: assunto 10 aponta `dynamodb-java`; filtro `DAD-DDB-*` exige DynamoDB e as demais áreas
  `DAD-*` continuam exigindo persistência relacional; gatilho também por `aws_dynamodb_table` no IaC.
- **Registro e roteamento**: `README.md`, `skills/exj/SKILL.md`, agents `java-construtor`, `java-revisor`,
  `arquiteto-sistemas`; fronteira explícita em `especialista-banco-dados` (só relacional).
- **Validação**: `RegrasVerificaveisTest` exige os 7 IDs `DAD-DDB`.

## Capabilities

### New Capabilities
- `dynamodb-java`: skill de DynamoDB em Java e regras `DAD-DDB`.

### Modified Capabilities
<!-- Nenhuma. -->

## Impact

- **Skills**: `dynamodb-java` (nova), `revisao-de-codigo-java` (`checklist-dados.md`, `SKILL.md`), `adr-padroes-java`
  (`SKILL.md`, `deteccao-stack.md`), `exj` (roteamento).
- **Agents**: `java-construtor`, `java-revisor`, `arquiteto-sistemas`, `especialista-banco-dados` (só a fronteira).
- **Comandos**: nenhum.
- **Validação**: `RegrasVerificaveisTest`; inventário do `README.md`.
- **Evals**: `dynamodb-java` (novo), `revisao-de-codigo-java`, `adr-padroes-java`; `/exj:av` em Sonnet 5.5 medium.
- **Fora do escopo**: variante DynamoDB em `criar-aplicacao-java` e exemplo executável em `examples/java`; Spring Data
  DynamoDB de terceiros; DynamoDB Streams como mensageria (CDC); Global Tables; DAX; AWS de rede (próxima change);
  `terraform-engineer` (auxiliar, sem mudança).

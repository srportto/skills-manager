---
name: dynamodb-java
description: "Referência de DynamoDB em app Java/Spring Boot hexagonal com SDK AWS v2 e Enhanced Client — modelagem guiada por padrões de acesso (PK/SK, GSI, sobrecarga de chave), acesso só por GetItem/Query (nunca Scan), paginação por LastEvaluatedKey, escrita condicional e optimistic locking, transações, batch com UnprocessedItems, consistência de GSI, chave sem partição quente, TTL, PITR, capacidade e prova local com Floci. Use ao modelar tabela, escrever ou revisar adapter DynamoDB ou `aws_dynamodb_table`. Uso: agents `java-construtor`/`java-revisor`/`arquiteto-sistemas` ou `/dynamodb-java`; não carregar proativamente."
license: MIT
metadata:
  author: https://github.com/srportto/srportto
  version: "1.0.0"
  domain: persistence
  triggers: DynamoDB, DynamoDbEnhancedClient, DynamoDbTable, "@DynamoDbBean", GSI, partition key, sort key, Scan, Query, LastEvaluatedKey, ConditionExpression, TransactWriteItems, BatchWriteItem, UnprocessedItems, aws_dynamodb_table, TTL, PITR
  role: specialist
  scope: persistence
  output-format: code
  related-skills: resiliencia-controle-fluxo-java, cloud-architect, arquitetura-limpa-java, testes-sistemas-java, api-rest-design, revisao-de-codigo-java
---

# DynamoDB em Java

DynamoDB não é banco relacional sem join: o modelo nasce dos **padrões de acesso**, cada leitura vai direto a uma
chave (`GetItem`) ou a um intervalo de chave (`Query`), e a integridade que o SQL daria por constraint e transação
vem de **escrita condicional**. Regras verificáveis `DAD-DDB-*` em
[checklist-dados](../revisao-de-codigo-java/references/checklist-dados.md).

O catálogo usa o **Enhanced Client oficial** do SDK AWS v2 (`software.amazon.awssdk:dynamodb-enhanced`) num
adapter em `infrastructure/`; o domínio não conhece `@DynamoDbBean` nem `AttributeValue`
([arquitetura-limpa-java](../arquitetura-limpa-java/SKILL.md)).

## Quando usar / Quando NÃO usar

- **Usar:** modelar tabela e GSIs, escrever ou revisar adapter DynamoDB, listagem paginada, criação única,
  atualização concorrente, batch, transação, revisar `aws_dynamodb_table` (PITR, TTL, deletion protection,
  capacidade).
- **NÃO usar:** banco relacional e JPA → `persistencia-jpa` e `banco-de-dados-performance`; deadline, timeout e
  retry do cliente → `resiliencia-controle-fluxo-java` (`RES-*`); custo e escolha de região/topologia →
  `cloud-architect` (`CUS-*`); idempotência de consumidor de fila → `mensageria-sqs-kafka`. Fora do catálogo:
  Streams/CDC, Global Tables, DAX, PartiQL e bibliotecas Spring Data DynamoDB de terceiros.

## Entradas

Padrões de acesso (quem lê o quê, por qual chave, com que frequência e tamanho de página); volume e pico por
padrão; invariantes de unicidade e concorrência; dado que expira; exigência de leitura logo após escrita;
ambiente (IaC no repositório, Terraform ou CloudFormation).

Sem a lista de padrões de acesso, peça-a antes de desenhar a chave: é a única entrada que muda o modelo.

## Decisão: como acessar

| O fluxo precisa... | Use | Nunca |
|---|---|---|
| Um item pela chave | `GetItem` (`table.getItem(key)`) | `Scan` com filtro |
| Itens de uma entidade/coleção (pedidos de um cliente) | `Query` na tabela base com PK + condição de SK | `Scan` |
| Itens por outro atributo (pedidos por status) | `Query` num GSI desenhado para esse padrão (esparso ou chave composta) | GSI com PK de baixa cardinalidade em tabela de alto volume |
| Lista para tela/API | `Query` com `Limit` e cursor `LastEvaluatedKey` | `items()` iterado até o fim |
| Varredura analítica ou migração | Export para S3 (`ExportTableToPointInTime`) | `Scan` no caminho da requisição ou em job |
| Decisão logo após escrever (unicidade, saldo) | Tabela base com `consistentRead(true)` | GSI (eventualmente consistente) |
| Criar só se não existe / atualizar sem perder escrita | Escrita condicional (`attribute_not_exists`, versão) | `putItem` cego, read-modify-write sem condição |

## Passo a passo

- [ ] Liste os padrões de acesso e desenhe PK/SK e GSIs a partir deles — [modelagem-acesso](references/modelagem-acesso.md).
- [ ] Confira a cardinalidade da PK de tabela e de cada GSI; sem status, data ou constante como PK (`DAD-DDB-06`).
- [ ] Implemente leituras só com `GetItem`/`Query`, sem `Scan` em `src/main` (`DAD-DDB-01`).
- [ ] Pagine listagens com `Limit` e cursor opaco derivado de `LastEvaluatedKey` (`DAD-DDB-02`).
- [ ] Proteja criação única e atualização concorrente com condição ou `@DynamoDbVersionAttribute`, mapeando
      `ConditionalCheckFailedException` para 409 (`DAD-DDB-03`) — [consistencia-escrita](references/consistencia-escrita.md).
- [ ] Reprocesse `UnprocessedItems`/`UnprocessedKeys` com backoff e limite (`DAD-DDB-04`).
- [ ] Decisões que exigem read-your-writes leem a tabela base com leitura consistente (`DAD-DDB-05`).
- [ ] Na IaC: PITR, deletion protection, TTL para dado expirável e modo de capacidade justificado (`DAD-DDB-07`) —
      [operacao-capacidade](references/operacao-capacidade.md).
- [ ] Cliente com timeouts de chamada e tentativa conforme `RES-*` (não repita aqui; [timeouts-retries-java](../resiliencia-controle-fluxo-java/references/timeouts-retries-java.md)).
- [ ] Prove com testes de integração no Floci: escrita concorrente, paginação e batch parcial.

## Saída

Tabela de padrões de acesso → operação → chave/índice; entidade do adapter (`@DynamoDbBean` ou
`@DynamoDbImmutable`) separada do domínio; adapter com `GetItem`/`Query`, paginação por cursor e escrita
condicional; `aws_dynamodb_table` com PITR, deletion protection e TTL; testes de integração que provam as regras
`DAD-DDB` aplicáveis.

## Validação

- Busca por `scan(`, `ScanRequest` e `ScanEnhancedRequest` em `src/main` não retorna nada (`DAD-DDB-01`).
- Teste pagina com cursor e confere o tamanho da página (`DAD-DDB-02`).
- IT com duas escritas concorrentes: uma recebe `ConditionalCheckFailedException`, mapeada para 409 (`DAD-DDB-03`).
- Teste com cliente que devolve `UnprocessedItems` verifica reenvio e falha após o limite (`DAD-DDB-04`).
- `terraform plan` mostra `point_in_time_recovery { enabled = true }`, `deletion_protection_enabled = true` e
  `ttl` quando há dado expirável (`DAD-DDB-07`).

## Gotchas (armadilhas)

- Agent usa `table.scan()` com `filterExpression` "porque a tabela é pequena" — o filtro roda **depois** da
  leitura: a capacidade consumida é a da tabela inteira e cresce com os dados (`DAD-DDB-01`).
- `FilterExpression` em `Query` também não reduz o consumo: lê a partição e descarta; use a SK ou um GSI.
- `Limit` limita itens **avaliados**, não devolvidos: com filtro, a página pode vir vazia e ainda ter
  `LastEvaluatedKey`. Continue pelo cursor; página vazia não significa fim.
- `table.query(...).items()` itera **todas** as páginas sob demanda; numa API isso carrega a partição inteira
  (`DAD-DDB-02`). Use `.pages()` e pare na primeira, ou `limit` + `exclusiveStartKey`.
- `putItem` sobrescreve o item inteiro sem avisar; criação única exige `attribute_not_exists(pk)` (`DAD-DDB-03`).
- `batchWriteItem` "sucesso" não quer dizer que tudo foi gravado: `UnprocessedItems` volta com HTTP 200 sob
  throttling (`DAD-DDB-04`).
- GSI é eventualmente consistente e **não aceita** `ConsistentRead`; conferir unicidade por GSI deixa passar
  duplicata (`DAD-DDB-05`). Unicidade de atributo secundário usa item de trava na tabela base + transação.
- `status` como PK de GSI concentra o tráfego em 3–5 partições (`DAD-DDB-06`); prefira GSI esparso (atributo só
  presente enquanto `PENDENTE`) ou chave composta com shard.
- Item tem teto de 400 KB; anexo e payload grande vão para S3 com ponteiro no item (claim-check).
- TTL apaga com atraso (tipicamente até dias): consultas devem filtrar itens expirados pelo atributo.
- Agent emula AWS com outra ferramenta: o catálogo usa **Floci** (`FlociContainer`, porta 4566); DynamoDB Local
  (Testcontainers) só quando o Floci não cobrir a API usada.

## Guia de references

| Arquivo | Quando ler |
|---|---|
| [modelagem-acesso.md](references/modelagem-acesso.md) | Desenhar PK/SK e GSIs, escolher tabela por agregado ou single-table, implementar leitura e paginação, suspeitar de partição quente |
| [consistencia-escrita.md](references/consistencia-escrita.md) | Criar item único, atualizar com concorrência, usar transação ou batch, decidir entre GSI e leitura consistente |
| [operacao-capacidade.md](references/operacao-capacidade.md) | Escrever `aws_dynamodb_table`, escolher on-demand ou provisionada, investigar throttling, item grande, TTL, PITR ou montar teste de integração local |

## Quem aplica o quê

| Papel | Uso desta skill |
|---|---|
| `java-construtor` | Modela pelos padrões de acesso e gera o adapter com `GetItem`/`Query`, cursor, escrita condicional e ITs no Floci |
| `java-revisor` | Cobra as regras `DAD-DDB-*` do [checklist-dados](../revisao-de-codigo-java/references/checklist-dados.md) no diff e na IaC |
| `arquiteto-sistemas` | Decide DynamoDB × relacional, consistência e capacidade; gera a ADR 10 com `DAD-DDB-*` quando há DynamoDB |
| `especialista-banco-dados` | Não atua: escopo só relacional; encaminha DynamoDB para esta skill |

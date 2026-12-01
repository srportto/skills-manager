## Context

Fase 2, change 5: lacuna DynamoDB. `adr-padroes-java` lista DynamoDB no assunto 10 (`DAD`) e no gatilho
(`software.amazon.awssdk:dynamodb`), mas as skills donas do assunto são relacionais e o filtro limita `DAD-*` a
persistência relacional. O catálogo só cita DynamoDB em `CUS-NAT-01` (gateway endpoint) e no backend do Terraform.
Já existem regras gerais que valem para o cliente DynamoDB e não serão repetidas: deadline e retry
(`resiliencia-controle-fluxo-java`, `RES-*`), idempotência de consumidor (`mensageria-sqs-kafka`), tags e custo
(`AWS-TAG-01`, `CUS-*`).

## Goals / Non-Goals

**Goals:**
- Skill curta e acionável para serviço Java hexagonal que persiste em DynamoDB (adapter em `infrastructure/`).
- 7 regras `DAD-DDB`; a ADR 10 passa a ter regras aplicáveis quando o serviço usa DynamoDB.

**Non-Goals:**
- Variante no gerador e exemplo executável: change própria.
- Streams/CDC, Global Tables, DAX, PartiQL.
- Bibliotecas Spring Data DynamoDB de terceiros: o catálogo usa o Enhanced Client oficial.

## Decisions

### D1 — Skill nova `dynamodb-java`
DynamoDB não tem nada em comum com JPA (sem ORM, sem join, sem transação de banco aberta); colocar em
`persistencia-jpa` confundiria os gatilhos. A skill segue o contrato de `docs/catalogo/convencoes.md`
(frontmatter, "Quando usar / NÃO usar", gotchas, guia de references com "quando ler", quem aplica o quê).
- *Alternativa:* reference dentro de `banco-de-dados-performance` — descartada: a skill é de SQL/SGBD relacional.

| Reference | Conteúdo | Regras |
|---|---|---|
| `modelagem-acesso.md` | padrões de acesso antes do modelo; PK/SK, sobrecarga de chave, GSI esparso, tabela por agregado × single-table; `GetItem`/`Query`, nunca `Scan`; paginação por `LastEvaluatedKey` com `Limit`; chave com cardinalidade alta (sem status/data/constante na PK); write sharding | `DAD-DDB-01`, `DAD-DDB-02`, `DAD-DDB-06` |
| `consistencia-escrita.md` | `ConditionExpression` (`attribute_not_exists` para criação única, versão com `@DynamoDbVersionAttribute`), `ConditionalCheckFailedException` → 409, `TransactWriteItems` (limite de itens, idempotência por `ClientRequestToken`), batch com `UnprocessedItems` e backoff limitado, GSI eventualmente consistente × `ConsistentRead` na tabela base | `DAD-DDB-03`, `DAD-DDB-04`, `DAD-DDB-05` |
| `operacao-capacidade.md` | on-demand × provisionada com auto scaling, throttling e métricas (`ThrottledRequests`, `ConsumedReadCapacityUnits`), item ≤ 400 KB e claim-check em S3, TTL, PITR e deletion protection, cliente com timeouts (linka `RES-*`), prova local com Floci ou DynamoDB Local (Testcontainers) | `DAD-DDB-07` |

### D2 — Registro `DAD-DDB`

| ID | Regra | Nível | Sev. | Ajust. | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `DAD-DDB-01` | `Scan` no código da aplicação; acesso só por `GetItem`/`Query` em chave ou GSI | NÃO DEVE | Crítico | não | `scan(`/`ScanRequest`/`table.scan()` em adapter, endpoint, consumidor ou job | Exportação para S3 (`ExportTableToPointInTime`) para análise; tabela de teste em IT | Teste do adapter que verifica `Query` com a chave; grep sem `scan(` em `src/main` |
| `DAD-DDB-02` | `Query` paginada por `LastEvaluatedKey` com `Limit`; sem carregar todas as páginas em memória | DEVE | Importante | não | iteração de `items()`/`pages()` sem limite numa resposta de API; `Query` sem `Limit` em listagem | Consulta por chave com cardinalidade limitada por contrato (ex.: itens de um pedido com teto) | Teste que pagina com cursor e verifica o tamanho da página |
| `DAD-DDB-03` | Criação única e atualização concorrente usam escrita condicional (`attribute_not_exists` ou versão) | DEVE | Crítico | não | `putItem` sem `ConditionExpression` para entidade que deve ser única; `updateItem` read-modify-write sem `@DynamoDbVersionAttribute` nem condição | Item imutável escrito uma vez por chave determinística e idempotente (sobrescrita igual) | IT com duas escritas concorrentes: uma recebe `ConditionalCheckFailedException` (→ 409) |
| `DAD-DDB-04` | `BatchWriteItem`/`BatchGetItem` reprocessa `UnprocessedItems`/`UnprocessedKeys` com backoff e limite de tentativas | DEVE | Crítico | não | resultado do batch ignorado; laço sem backoff ou sem limite | Escrita item a item com tratamento de erro | Teste com cliente que devolve `UnprocessedItems` e verifica reenvio e falha após o limite |
| `DAD-DDB-05` | Ler de GSI (eventualmente consistente) para decisão que exige read-your-writes | NÃO DEVE | Importante | não | leitura em `index(...)` logo após escrita para validar unicidade, saldo ou estado | Listagem/consulta de exibição que tolera atraso | Teste do fluxo usando `GetItem`/`Query` na tabela base com `consistentRead(true)` |
| `DAD-DDB-06` | Chave de partição com cardinalidade alta e distribuição uniforme (sem status, data ou constante como PK) | DEVERIA | Importante | sim | PK `status`, `data`, `tipo`, valor fixo; GSI com PK de baixa cardinalidade em tabela de alto volume | Tabela pequena de configuração com volume baixo declarado | Revisão do modelo com padrões de acesso; métrica de throttling por partição (Contributor Insights) |
| `DAD-DDB-07` | Tabela de produção com PITR e deletion protection; TTL para dado expirável | DEVERIA | Importante | sim | `aws_dynamodb_table` sem `point_in_time_recovery { enabled = true }` ou sem `deletion_protection_enabled`; dado temporário sem `ttl` | Tabela efêmera de ambiente não produtivo; cache reconstruível declarado | `terraform plan` com PITR, deletion protection e TTL |

Justificativas: `DAD-DDB-01` é Crítico porque `Scan` lê a tabela inteira a cada chamada (custo e latência crescem com
os dados e consomem a capacidade dos outros fluxos). `DAD-DDB-03` e `DAD-DDB-04` são Crítico porque produzem
duplicata/lost update e perda silenciosa. `DAD-DDB-06` e `DAD-DDB-07` admitem ajuste por ADR.

### D3 — Filtro, registro e roteamento
- `deteccao-stack.md`: gatilho da ADR 10 também por `aws_dynamodb_table`; filtro `DAD-DDB-*` exige DynamoDB; a linha
  `DAD-*` passa a "persistência relacional (exceto `DAD-DDB-*`)"; `DAD-DDB-07` exige a tabela no IaC do repositório.
- `adr-padroes-java/SKILL.md`: assunto 10 lista `dynamodb-java` como skill dona.
- `checklist-dados.md`: 7 linhas e item em "Onde está o mecanismo"; `revisao-de-codigo-java/SKILL.md` cita DynamoDB
  na linha de dados.
- `README.md` (inventário e "quando usar"), `skills/exj/SKILL.md` (roteamento), `java-construtor` (frontmatter e
  tabela), `java-revisor` (tabela), `arquiteto-sistemas` (registro de IDs), `especialista-banco-dados` (fronteira:
  DynamoDB → `dynamodb-java`).

## Risks / Trade-offs

- [`DAD-*` relacional aplicado a serviço só DynamoDB] → filtro explícito por área.
- ["Nunca Scan" rígido demais] → a exceção é exportação fora do caminho de produção e IT; job que precisa varrer a
  tabela deve usar export para S3 ou um GSI, não `Scan`.
- [Sobreposição com `RES-*` e `CUS-*`] → a skill linka; nenhuma regra duplica deadline, retry ou custo.

## Migration Plan

1. `RegrasVerificaveisTest` com os 7 IDs — RED.
2. Skill, references e checklist — GREEN.
3. Filtro, registro, roteamento, evals, `verify`, commits, `/exj:av` em Sonnet 5.5 medium.
4. Rollback: reverter os commits.

## Open Questions

- Nenhuma.

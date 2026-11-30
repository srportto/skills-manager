# Modelagem por padrões de acesso e leitura

Leia este arquivo ao desenhar PK/SK e GSIs, escolher entre tabela por agregado e single-table, implementar leitura
e paginação ou suspeitar de partição quente. Regras: `DAD-DDB-01`, `DAD-DDB-02`, `DAD-DDB-06`
([checklist-dados](../../revisao-de-codigo-java/references/checklist-dados.md)).

## Padrões de acesso antes do modelo

Escreva a tabela antes de qualquer `@DynamoDbBean`. Cada linha vira uma operação com chave; linha sem chave
correspondente é sinal de que falta um GSI ou de que o padrão não cabe no DynamoDB.

| Padrão de acesso | Frequência / página | Operação | Chave |
|---|---|---|---|
| Buscar pedido pelo id | alta | `GetItem` | `PK = PEDIDO#<id>`, `SK = PEDIDO` |
| Listar pedidos de um cliente, mais recentes primeiro | média, 20 por página | `Query` tabela base | `PK = CLIENTE#<id>`, `SK begins_with PEDIDO#`, ordem decrescente |
| Listar pedidos pendentes para o operador | baixa, 50 por página | `Query` GSI esparso | `GSI1PK = PENDENTE#<shard>`, `GSI1SK = <criadoEm>` |

## Chave primária, sobrecarga de chave e GSI

- **PK** distribui (partição física); **SK** ordena dentro da partição e permite `begins_with`/`between`.
- **Sobrecarga de chave:** nomes genéricos (`pk`, `sk`, `gsi1pk`, `gsi1sk`) com valores prefixados
  (`CLIENTE#42`, `PEDIDO#2026-11-30#981`) deixam tipos diferentes conviverem e criam coleções de itens.
- **GSI esparso:** só itens com o atributo da chave do índice entram nele. Grave `gsi1pk` enquanto o pedido está
  `PENDENTE` e remova o atributo ao concluir: o índice contém só o que o operador precisa listar.
- **Tabela por agregado × single-table:** o catálogo usa **tabela por agregado** por padrão (uma tabela por
  bounded context/agregado, IAM e PITR por tabela, menos acoplamento entre serviços). Single-table só quando
  um mesmo padrão de acesso precisa ler tipos diferentes numa única `Query` e os tipos pertencem ao mesmo
  serviço. Nunca compartilhe tabela entre serviços.

## Entidade do adapter (Enhanced Client)

```java
// infrastructure/persistencia/dynamo/PedidoItem.java — modelo de persistência, não o domínio
@DynamoDbBean
public class PedidoItem {
    private String pk;          // CLIENTE#<clienteId>
    private String sk;          // PEDIDO#<criadoEm ISO>#<pedidoId>
    private String gsi1pk;      // PENDENTE#<shard>; ausente quando não está pendente (GSI esparso)
    private String gsi1sk;      // criadoEm ISO
    private String status;
    private Long versao;

    @DynamoDbPartitionKey public String getPk() { return pk; }
    @DynamoDbSortKey public String getSk() { return sk; }
    @DynamoDbSecondaryPartitionKey(indexNames = "gsi1") public String getGsi1pk() { return gsi1pk; }
    @DynamoDbSecondarySortKey(indexNames = "gsi1") public String getGsi1sk() { return gsi1sk; }
    @DynamoDbVersionAttribute public Long getVersao() { return versao; }
    // demais getters/setters omitidos; o adapter converte de/para o record do domínio
}
```

O adapter converte `PedidoItem` ↔ `Pedido` (record do domínio). O domínio não importa nada de
`software.amazon.awssdk`.

## Leitura sem Scan (`DAD-DDB-01`)

Antes — lê a tabela inteira a cada chamada e filtra em memória:

```java
// NÃO: Scan no caminho da requisição (DAD-DDB-01, Crítico)
public List<Pedido> pendentes() {
    return tabela.scan().items().stream()
            .filter(i -> "PENDENTE".equals(i.getStatus()))
            .map(this::paraDominio)
            .toList();
}
```

Depois — `Query` no GSI esparso, que só contém pendentes:

```java
public Pagina<Pedido> pendentes(int shard, int tamanho, String cursor) {
    var requisicao = QueryEnhancedRequest.builder()
            .queryConditional(QueryConditional.keyEqualTo(k -> k.partitionValue("PENDENTE#" + shard)))
            .limit(tamanho)
            .exclusiveStartKey(Cursor.decodificar(cursor)) // null na primeira página
            .build();
    // pages() devolve página a página; pegamos só a primeira (DAD-DDB-02)
    var pagina = tabela.index("gsi1").query(requisicao).iterator().next();
    return new Pagina<>(pagina.items().stream().map(this::paraDominio).toList(),
            Cursor.codificar(pagina.lastEvaluatedKey()));
}
```

Varredura legítima (relatório, migração, reprocessamento total) vai por **export para S3**
(`ExportTableToPointInTime`, exige PITR) e é processada fora do caminho de produção. Job que "precisa" de
`Scan` normalmente precisa de um GSI.

## Paginação por cursor (`DAD-DDB-02`)

- `limit(n)` com `n` do contrato da API (teto declarado; ver [paginacao](../../api-rest-design/references/paginacao.md)).
- `LastEvaluatedKey` vira **cursor opaco** (Base64 do JSON da chave); o cliente não monta chave.
- Ausência de `LastEvaluatedKey` = fim. Página vazia **com** `LastEvaluatedKey` não é fim (filtro descartou itens).
- Nunca `.items()` numa resposta de API: o iterável busca todas as páginas.

```java
// Cursor opaco: o cliente devolve o que recebeu, sem conhecer a estrutura da chave
final class Cursor {
    static String codificar(Map<String, AttributeValue> chave) { /* null → null; senão Base64(JSON) */ }
    static Map<String, AttributeValue> decodificar(String cursor) { /* null → null; inválido → 400 */ }
}
```

Exceção aceita: `Query` cuja cardinalidade é limitada por contrato (itens de um pedido com teto de 100) pode ler
tudo de uma vez — declare o teto no código.

## Cardinalidade e partição quente (`DAD-DDB-06`)

Cada partição física suporta em torno de 3.000 RCU e 1.000 WCU; o tráfego concentrado numa chave sofre
throttling mesmo com capacidade total sobrando.

| PK candidata | Problema | Alternativa |
|---|---|---|
| `status` | 3–5 valores; todo tráfego em poucas partições | GSI esparso + shard |
| `data` (dia) | todas as escritas do dia na mesma partição | id da entidade como PK; data na SK |
| `tipo` ou constante (`"PEDIDO"`) | uma partição só | sobrecarga de chave com id |
| `clienteId` | ok se clientes são muitos e equilibrados | — |

**Write sharding:** quando o padrão exige agrupar por valor de baixa cardinalidade, sufixe com um shard calculado
(`PENDENTE#` + `Math.floorMod(pedidoId.hashCode(), 10)`). Leitura consulta os N shards (em paralelo, com limite de
concorrência) e combina. Escolha N pelo pico de escrita ÷ 1.000 WCU, com folga.

Exceção aceita: tabela pequena de configuração com volume baixo declarado (ajuste por ADR).

Prova: revisão do modelo contra a tabela de padrões de acesso; **CloudWatch Contributor Insights** na tabela e
no GSI mostra as chaves mais acessadas e as que sofrem throttling.

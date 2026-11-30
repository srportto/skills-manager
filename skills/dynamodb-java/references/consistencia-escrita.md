# Escrita condicional, transação, batch e consistência

Leia este arquivo ao criar item único, atualizar com concorrência, usar transação ou batch, ou decidir entre GSI e
leitura consistente. Regras: `DAD-DDB-03`, `DAD-DDB-04`, `DAD-DDB-05`
([checklist-dados](../../revisao-de-codigo-java/references/checklist-dados.md)). Retry do cliente e deadline são
de [resiliencia-controle-fluxo-java](../../resiliencia-controle-fluxo-java/SKILL.md) (`RES-*`); aqui só o que é
específico do DynamoDB.

## Criação única (`DAD-DDB-03`)

DynamoDB não tem unique constraint: `putItem` sobrescreve o item da mesma chave sem erro.

Antes — duas requisições simultâneas criam e a segunda apaga a primeira:

```java
// NÃO: verifica e grava em passos separados (corrida) e putItem sobrescreve
if (tabela.getItem(chave) == null) {
    tabela.putItem(item);
}
```

Depois — a condição é avaliada atomicamente no servidor:

```java
var condicao = Expression.builder()
        .expression("attribute_not_exists(pk)")
        .build();
try {
    tabela.putItem(PutItemEnhancedRequest.builder(PedidoItem.class)
            .item(item)
            .conditionExpression(condicao)
            .build());
} catch (ConditionalCheckFailedException e) {
    // já existe: o adapter traduz para exceção do domínio, a borda HTTP responde 409
    throw new PedidoJaExiste(item.getPk());
}
```

Não é violação: item imutável com chave determinística e conteúdo idêntico (sobrescrita igual é idempotente).

## Atualização concorrente: optimistic locking (`DAD-DDB-03`)

Read-modify-write sem condição perde a escrita de quem gravou entre a leitura e a gravação (lost update).
Com `@DynamoDbVersionAttribute` na entidade, o Enhanced Client inclui `versao = :lida` na condição e incrementa a
versão em `putItem`/`updateItem`:

```java
var atual = tabela.getItem(r -> r.key(chave).consistentRead(true));
atual.setStatus("PAGO");
try {
    tabela.updateItem(atual); // condição de versão gerada pela extensão de versionamento
} catch (ConditionalCheckFailedException e) {
    throw new ConflitoDeVersao(chave); // 409; o cliente relê e decide
}
```

Contadores e saldos: prefira atualização atômica com condição no servidor, sem ler antes:

```java
// UpdateExpression atômica: SET saldo = saldo - :valor com condição saldo >= :valor
var requisicao = UpdateItemRequest.builder()
        .tableName(nomeTabela)
        .key(Map.of("pk", s("CONTA#" + contaId), "sk", s("SALDO")))
        .updateExpression("SET saldo = saldo - :valor")
        .conditionExpression("saldo >= :valor")
        .expressionAttributeValues(Map.of(":valor", n(valor)))
        .build();
cliente.updateItem(requisicao); // ConditionalCheckFailedException = saldo insuficiente
```

## Transação (`TransactWriteItems`)

Use quando duas ou mais escritas precisam ser tudo-ou-nada (item principal + item de trava de unicidade, débito
+ crédito).

- Limite de **100 ações** por transação e 4 MB no total; mais que isso é sinal de modelo errado.
- Custa o dobro de capacidade de uma escrita comum.
- `TransactionCanceledException` traz `cancellationReasons()` por ação: distinga `ConditionalCheckFailed`
  (conflito de negócio, 409) de `TransactionConflict`/throttling (transitório, retry conforme `RES-*`).
- Idempotência de retry: `clientRequestToken` igual em até 10 minutos não reaplica a transação. Derive o token
  da chave de idempotência da operação, não de um UUID novo a cada tentativa.

Unicidade de atributo secundário (e-mail único) — item de trava na mesma transação:

```java
cliente.transactWriteItems(TransactWriteItemsEnhancedRequest.builder()
        .addPutItem(usuarios, PutItemEnhancedRequest.builder(UsuarioItem.class)
                .item(usuario).conditionExpression(naoExiste).build())
        .addPutItem(travas, PutItemEnhancedRequest.builder(TravaItem.class)
                .item(new TravaItem("EMAIL#" + email)).conditionExpression(naoExiste).build())
        .clientRequestToken(chaveIdempotencia)
        .build());
```

## Batch com itens não processados (`DAD-DDB-04`)

`BatchWriteItem` (até 25 itens) e `BatchGetItem` (até 100 chaves) devolvem sucesso HTTP mesmo quando parte não foi
processada por throttling; o que faltou vem em `UnprocessedItems`/`UnprocessedKeys`.

Antes — perda silenciosa:

```java
// NÃO: resultado descartado
cliente.batchWriteItem(requisicao);
```

Depois — reenvia só o que faltou, com backoff exponencial com jitter e limite de tentativas:

```java
BatchWriteResult resultado = cliente.batchWriteItem(requisicao);
var pendentes = resultado.unprocessedPutItemsForTable(tabela);
for (int tentativa = 1; !pendentes.isEmpty(); tentativa++) {
    if (tentativa > MAX_TENTATIVAS) {
        // falha explícita: o chamador decide (DLQ, erro 503, reprocessamento)
        throw new EscritaParcialException(pendentes.size());
    }
    Thread.sleep(backoff.atraso(tentativa)); // exponencial com teto e jitter (RES-*)
    var reenvio = WriteBatch.builder(PedidoItem.class).mappedTableResource(tabela);
    pendentes.forEach(reenvio::addPutItem);
    resultado = cliente.batchWriteItem(r -> r.writeBatches(reenvio.build()));
    pendentes = resultado.unprocessedPutItemsForTable(tabela);
}
```

Não é violação: escrita item a item com tratamento de erro de cada chamada.

Prova: teste com cliente falso (ou `DynamoDbClient` de mock) que devolve `UnprocessedItems` nas primeiras
chamadas e verifica o reenvio e a exceção após o limite.

## GSI × leitura consistente (`DAD-DDB-05`)

| Leitura | Consistência | Uso |
|---|---|---|
| `GetItem`/`Query` na tabela base com `consistentRead(true)` | forte (read-your-writes) | validar unicidade, saldo, estado antes de decidir |
| `GetItem`/`Query` na tabela base sem flag | eventual (padrão) | exibição |
| `Query` em GSI | sempre eventual; `ConsistentRead` não é aceito | listagens que toleram atraso de segundos |

Antes — grava e confere no GSI (o item pode ainda não estar lá):

```java
tabela.putItem(usuario);
boolean duplicado = tabela.index("por-email").query(porEmail(email)).stream()
        .flatMap(p -> p.items().stream()).count() > 1; // NÃO: GSI eventualmente consistente
```

Depois — a decisão usa condição na escrita (item de trava acima) ou leitura consistente da tabela base. Listagem
de tela num GSI, que tolera atraso, não é violação.

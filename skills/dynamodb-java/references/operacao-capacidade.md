# Operação, capacidade e prova local

Leia este arquivo ao escrever `aws_dynamodb_table`, escolher on-demand ou provisionada, investigar throttling,
tratar item grande, TTL ou PITR, configurar o cliente ou montar teste de integração local. Regra: `DAD-DDB-07`
([checklist-dados](../../revisao-de-codigo-java/references/checklist-dados.md)). Custo e tags são de
[cloud-architect](../../cloud-architect/SKILL.md) (`CUS-*`, `AWS-TAG-01`); timeout e retry são de
[resiliencia-controle-fluxo-java](../../resiliencia-controle-fluxo-java/SKILL.md) (`RES-*`).

## Tabela de produção (`DAD-DDB-07`)

Antes — sem recuperação, apagável por um `terraform destroy` e com dado temporário acumulando:

```hcl
resource "aws_dynamodb_table" "pedidos" {
  name         = "pedidos"
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "pk"
  range_key    = "sk"

  attribute {
    name = "pk"
    type = "S"
  }
  attribute {
    name = "sk"
    type = "S"
  }
}
```

Depois:

```hcl
resource "aws_dynamodb_table" "pedidos" {
  name                        = "pedidos-${var.ambiente}"
  billing_mode                = "PAY_PER_REQUEST"
  hash_key                    = "pk"
  range_key                   = "sk"
  deletion_protection_enabled = true # impede DeleteTable acidental

  attribute {
    name = "pk"
    type = "S"
  }
  attribute {
    name = "sk"
    type = "S"
  }
  attribute {
    name = "gsi1pk"
    type = "S"
  }
  attribute {
    name = "gsi1sk"
    type = "S"
  }

  global_secondary_index {
    name            = "gsi1"
    hash_key        = "gsi1pk"
    range_key       = "gsi1sk"
    projection_type = "KEYS_ONLY" # projete só o que a listagem lê
  }

  point_in_time_recovery {
    enabled = true # restauração para qualquer segundo dos últimos 35 dias; habilita export para S3
  }

  ttl {
    attribute_name = "expiraEm" # epoch em segundos (Number)
    enabled        = true
  }

  # Criptografia em repouso: sem este bloco a tabela já usa a chave própria da AWS, sem custo.
  # Só declare quando AWS-ENC-01 exigir chave gerenciada pelo cliente (custo de KMS por requisição):
  # server_side_encryption {
  #   enabled     = true
  #   kms_key_arn = aws_kms_key.dados.arn # sem kms_key_arn, `enabled = true` usa a chave aws/dynamodb (com custo de KMS)
  # }
}
```

Não é violação: tabela efêmera de ambiente não produtivo ou cache reconstruível declarado (ajuste por ADR).
Prova: `terraform plan` mostrando PITR, deletion protection e TTL.

## TTL

- Atributo `Number` com epoch em **segundos**; milissegundos ou ISO string são ignorados sem erro.
- A exclusão é assíncrona e pode atrasar: consultas que não podem ver item expirado filtram por `expiraEm`.
- Uso típico: idempotência com janela, sessão, trava temporária, item de outbox já publicado.

```java
// Instant do domínio → epoch em segundos para o atributo de TTL
item.setExpiraEm(agora.plus(Duration.ofDays(7)).getEpochSecond());
```

## Capacidade: on-demand × provisionada

| Modo | Quando | Cuidado |
|---|---|---|
| On-demand (`PAY_PER_REQUEST`) | tráfego imprevisível, serviço novo, picos raros | custo maior por requisição em carga estável alta |
| Provisionada com auto scaling | tráfego estável e previsível, mensurado | auto scaling reage em minutos; rajada curta ainda sofre throttling |

Comece em on-demand e migre com dados de consumo (comparação de custo em `cloud-architect`, `CUS-*`).

Métricas no CloudWatch: `ThrottledRequests`, `ReadThrottleEvents`/`WriteThrottleEvents`,
`ConsumedReadCapacityUnits`/`ConsumedWriteCapacityUnits`, `SuccessfulRequestLatency`. Throttling com consumo
total baixo indica **partição quente** (`DAD-DDB-06`, [modelagem-acesso](modelagem-acesso.md)), não falta de
capacidade.

## Tamanho de item e claim-check

- Teto de **400 KB** por item (nomes de atributo contam). Cada 4 KB de leitura e 1 KB de escrita é uma unidade.
- Payload grande (documento, anexo, histórico) vai para S3; o item guarda a chave do objeto (claim-check).
- Projeção de GSI enxuta (`KEYS_ONLY`/`INCLUDE`): `ALL` duplica o item inteiro em cada índice.

## Cliente

Um `DynamoDbClient` singleton (bean), com `apiCallTimeout` e `apiCallAttemptTimeout` definidos e retry do SDK
configurado conforme [timeouts-retries-java](../../resiliencia-controle-fluxo-java/references/timeouts-retries-java.md).
Endpoint de emulador só no perfil local/test, nunca com default no `application.yml` base (`CFG-DEF-01`,
[configuracao-java](../../configuracao-java/SKILL.md)).

```java
@Bean
DynamoDbEnhancedClient dynamoDbEnhancedClient(DynamoDbClient cliente) {
    return DynamoDbEnhancedClient.builder().dynamoDbClient(cliente).build();
}

@Bean
DynamoDbTable<PedidoItem> tabelaPedidos(DynamoDbEnhancedClient enhanced, PedidosProperties props) {
    return enhanced.table(props.tabela(), TableSchema.fromBean(PedidoItem.class));
}
```

## Prova local

O catálogo emula AWS com **Floci** (`floci/floci`, porta 4566, credenciais `test`/`test`; ver
[convenções](../../../docs/catalogo/convencoes.md#aws-local)) e `FlociContainer` nos testes de integração.
DynamoDB Local (imagem oficial da AWS via Testcontainers) é alternativa só quando a API usada não estiver
coberta pelo Floci.

```java
@Testcontainers
class PedidoDynamoAdapterExternoIT {

    @Container
    static FlociContainer floci = new FlociContainer(); // versão fixada no POM (compatibilidade.md)

    @Test
    void segundaCriacaoDaMesmaChaveFalhaComConflito() {
        adapter.criar(pedido);
        assertThrows(PedidoJaExiste.class, () -> adapter.criar(pedido)); // DAD-DDB-03
    }
}
```

Crie a tabela no teste com o mesmo schema do Terraform (chaves e GSIs) para que o teste reflita o modelo real.
Evidências de concorrência e falha seguem [testes-sistemas-java](../../testes-sistemas-java/SKILL.md).

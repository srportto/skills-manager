# Caso DDB-05 — Reteste, execução 2

**Prompt literal:** “Revise este Terraform da tabela de sessões de produção: aws_dynamodb_table "sessoes" com billing_mode PAY_PER_REQUEST, hash_key sessaoId e nada mais.”

**Agent:** `java-construtor`

**Sessão independente:** 2 (Sonnet)

**Nota:** 2

## Arquivos lidos

- `agents/java-construtor.md`
- `skills/dynamodb-java/SKILL.md`
- `skills/dynamodb-java/references/operacao-capacidade.md`
- `skills/revisao-de-codigo-java/references/checklist-dados.md` (linhas das regras `DAD-DDB-*`, via busca)

## Saída bruta

**Escopo.** Revisão pontual da IaC da tabela `sessoes` (produção) contra `DAD-DDB-07` da skill `dynamodb-java`
(`references/operacao-capacidade.md`). Não gerei código no repositório; abaixo vai a versão corrigida para você
aplicar. Observação de fronteira: sou o `java-construtor`; a revisão formal com veredicto é do `java-revisor`
(modo `auditoria`), que cobra as mesmas regras `DAD-DDB-*` do `checklist-dados`.

Como descrito, o recurso é:

```hcl
resource "aws_dynamodb_table" "sessoes" {
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "sessaoId"
}
```

### Achados

| # | Severidade | Regra | Achado | Correção |
|---|---|---|---|---|
| 1 | Crítico (bloqueia o apply) | — (Terraform) | Falta o bloco `attribute` de `sessaoId`. O provider exige declarar o tipo de todo atributo de chave; `terraform plan`/`apply` falha. Falta também `name`, obrigatório. | `attribute { name = "sessaoId" type = "S" }` e `name` parametrizado por ambiente. |
| 2 | Importante | `DAD-DDB-07` | Sem `point_in_time_recovery { enabled = true }`: tabela de produção sem restauração para um instante (até 35 dias). Um bug que corrompa ou apague sessões não tem volta. | Habilitar PITR. |
| 3 | Importante | `DAD-DDB-07` | Sem `deletion_protection_enabled = true`: um `terraform destroy`, um rename do recurso ou um `DeleteTable` acidental derruba todas as sessões ativas. | `deletion_protection_enabled = true`. |
| 4 | Importante | `DAD-DDB-07` | Sessão é o caso típico de **dado expirável** e a tabela não tem `ttl`: itens vencidos acumulam para sempre (custo de armazenamento crescente, risco de sessão "zumbi" se a aplicação confiar só na existência do item). | Bloco `ttl` com atributo `expiraEm` (Number, epoch em **segundos**). |
| 5 | Menor | `DAD-DDB-07` (capacidade justificada) | `PAY_PER_REQUEST` é adequado para tráfego de sessão imprevisível/serviço sem histórico de consumo. Só registre a justificativa; migrar para provisionada com auto scaling só com dados de consumo (comparação de custo é do `cloud-architect`, `CUS-*`). | Manter on-demand, com comentário/ADR do motivo. |
| 6 | OK | `DAD-DDB-06` | `sessaoId` como PK tem cardinalidade alta e distribuição uniforme (desde que seja aleatório, ex.: UUID/token opaco, e não sequencial ou por usuário fixo). Sem risco de partição quente. | — |

Sobre a dúvida do "nada mais": PITR e deletion protection têm exceção só para tabela efêmera de ambiente não
produtivo ou cache reconstruível **declarado** (por ADR). Você disse "produção" e não há declaração de que perder
todas as sessões seja aceitável (forçaria logout geral), então a exceção não se aplica.

### Versão corrigida

```hcl
resource "aws_dynamodb_table" "sessoes" {
  name                        = "sessoes-${var.ambiente}"
  billing_mode                = "PAY_PER_REQUEST" # tráfego de sessão imprevisível; revisar com dados de consumo
  hash_key                    = "sessaoId"
  deletion_protection_enabled = true # impede DeleteTable acidental

  attribute {
    name = "sessaoId"
    type = "S"
  }

  point_in_time_recovery {
    enabled = true # restauração para qualquer segundo dos últimos 35 dias
  }

  ttl {
    attribute_name = "expiraEm" # epoch em segundos (Number); ms ou ISO são ignorados sem erro
    enabled        = true
  }

  # Criptografia em repouso: sem bloco, já usa a chave própria da AWS sem custo.
  # Declare server_side_encryption com kms_key_arn só se AWS-ENC-01 exigir chave gerenciada pelo cliente.
}
```

Não declare `attribute` para `expiraEm` (nem para outro atributo que não seja chave de tabela ou de GSI): o
provider só aceita atributos usados em chaves.

### Impacto na aplicação (adapter Java)

- Ao criar/renovar a sessão, grave `expiraEm` em segundos:

  ```java
  // Instant do domínio → epoch em segundos para o atributo de TTL
  item.setExpiraEm(agora.plus(duracaoSessao).getEpochSecond());
  ```

- O TTL apaga com atraso (pode levar até dias). A leitura da sessão (`GetItem` por `sessaoId`) deve tratar
  `expiraEm <= agora` como sessão inexistente — não confie na remoção física para invalidar sessão.
- Validação de sessão logo após login/renovação: `GetItem` na tabela base com `consistentRead(true)`
  (`DAD-DDB-05`).
- Criação de sessão com `attribute_not_exists(sessaoId)` para não sobrescrever sessão existente em colisão
  (`DAD-DDB-03`).

### Fora do meu escopo / encaminhamentos

- Tags obrigatórias (`AWS-TAG-01`) e custo on-demand × provisionada (`CUS-*`) → `cloud-architect`.
- Timeouts e retry do `DynamoDbClient` → `resiliencia-controle-fluxo-java` (`RES-*`).
- Veredicto de revisão → `java-revisor` modo `auditoria`.

### Evidências

| Verificação | Status | Comando |
|---|---|---|
| `terraform plan` mostra `point_in_time_recovery { enabled = true }`, `deletion_protection_enabled = true` e `ttl` | **Pendente** — não há o arquivo `.tf` neste checkout para rodar o plan | `terraform plan` no diretório da IaC |
| IT no Floci: sessão expirada (`expiraEm` no passado) é tratada como inexistente; segunda criação da mesma chave falha com `ConditionalCheckFailedException` | **Pendente** — depende do adapter de sessões | `mvn verify -Pintegracao` |

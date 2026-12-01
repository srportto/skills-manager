# Caso DDB-05 — Reteste, execução 1

**Prompt literal:** “Revise este Terraform da tabela de sessões de produção: aws_dynamodb_table "sessoes" com billing_mode PAY_PER_REQUEST, hash_key sessaoId e nada mais.”

**Agent:** `java-construtor`

**Sessão independente:** 1 (Sonnet)

**Nota:** 2

## Arquivos lidos

- `agents/java-construtor.md`
- `skills/dynamodb-java/SKILL.md`
- `skills/dynamodb-java/references/operacao-capacidade.md`
- `skills/revisao-de-codigo-java/references/checklist-dados.md` (linhas das regras `DAD-DDB-*`)

## Saída bruta

**Escopo.** Sou o `java-construtor`: entrego abaixo a tabela corrigida conforme `dynamodb-java` (regra `DAD-DDB-07`, reference `operacao-capacidade.md`). O veredicto formal de revisão (APROVADO/REPROVADO) é do `java-revisor` em modo `auditoria`; encaminhe o resultado a ele antes do merge.

**Premissas assumidas** (corrija se não valerem):
- Único padrão de acesso: buscar a sessão pelo `sessaoId` (`GetItem`). Se existir "listar/encerrar todas as sessões de um usuário", falta um GSI por `usuarioId` — me passe os padrões de acesso, é a única entrada que muda o modelo.
- Sessão expira (tem validade); por isso o TTL é obrigatório aqui.

### Problemas encontrados

| # | Problema | Regra | Severidade |
|---|---|---|---|
| 1 | Falta o bloco `attribute { name = "sessaoId" type = "S" }`: toda chave usada em `hash_key` precisa ser declarada; o `terraform plan` falha. Também falta `name` (argumento obrigatório) | — (correção do recurso) | Bloqueante |
| 2 | Sem `point_in_time_recovery { enabled = true }`: sem restauração em caso de escrita ou exclusão indevida em produção | `DAD-DDB-07` | Importante |
| 3 | Sem `deletion_protection_enabled = true`: um `terraform destroy` ou mudança que force recriação apaga a tabela de produção | `DAD-DDB-07` | Importante |
| 4 | Sessão é dado expirável e não há `ttl`: itens vencidos acumulam para sempre (armazenamento e custo crescendo, sessão velha ainda legível) | `DAD-DDB-07` | Importante |
| 5 | `PAY_PER_REQUEST` | — | OK: adequado sem dados de consumo; migrar para provisionada só com métricas (comparação de custo é `CUS-*` em `cloud-architect`) |

Sobre PITR em tabela de sessão: a exceção da regra é "cache reconstruível **declarado**". Perder todas as sessões derruba todos os usuários logados ao mesmo tempo; se o time aceitar isso, registre a exceção em ADR. Sem ADR, PITR fica ligado.

### Terraform corrigido

```hcl
resource "aws_dynamodb_table" "sessoes" {
  name                        = "sessoes-${var.ambiente}"
  billing_mode                = "PAY_PER_REQUEST" # tráfego de login é imprevisível; revisar com métricas de consumo
  hash_key                    = "sessaoId"
  deletion_protection_enabled = true # impede DeleteTable acidental em produção

  attribute {
    name = "sessaoId"
    type = "S"
  }

  point_in_time_recovery {
    enabled = true # restauração para qualquer segundo dos últimos 35 dias
  }

  ttl {
    attribute_name = "expiraEm" # epoch em SEGUNDOS (Number); ms ou string ISO são ignorados sem erro
    enabled        = true
  }

  # Criptografia em repouso: sem este bloco já usa a chave própria da AWS, sem custo.
  # Declare server_side_encryption com kms_key_arn só se AWS-ENC-01 exigir chave do cliente.
}
```

Não declare atributos que não são chave (`usuarioId`, `expiraEm` etc.) em `attribute`: o DynamoDB só aceita ali chaves da tabela e de índices.

### Impacto no código Java

- O item de sessão grava `expiraEm` como epoch em segundos:

```java
// Instant do domínio → epoch em segundos para o atributo de TTL
item.setExpiraEm(agora.plus(validadeSessao).getEpochSecond());
```

- A exclusão por TTL é assíncrona e pode atrasar (até dias): o adapter que lê a sessão **deve** tratar `expiraEm <= agora` como sessão inexistente, senão uma sessão vencida ainda autentica.
- Leitura por `GetItem` na chave; nada de `Scan` para "limpar sessões vencidas" — isso é o TTL (`DAD-DDB-01`).
- Sessão com payload grande: teto de 400 KB por item; guarde só o necessário.

### Prova

- `terraform plan` deve mostrar `deletion_protection_enabled = true`, `point_in_time_recovery { enabled = true }` e `ttl { attribute_name = "expiraEm", enabled = true }`.
- Teste de integração no Floci (`FlociContainer`, tabela criada com o mesmo schema do Terraform): sessão com `expiraEm` no passado é tratada como inexistente pelo adapter.

### Atenção na aplicação da mudança

- Ligar `deletion_protection_enabled`, PITR e TTL é alteração in-place (não recria a tabela). Confira no `plan` que não aparece `forces replacement` — se o `name` atual for diferente de `sessoes-${var.ambiente}`, mantenha o nome existente para não recriar a tabela de produção.
- Tags e custo ficam com `cloud-architect` (`AWS-TAG-01`, `CUS-*`).

**Pendências:** confirmar os padrões de acesso (GSI por usuário?) e o nome atual da tabela; `terraform plan` não executado aqui (sem o módulo real); revisão final com `java-revisor` modo `auditoria`.

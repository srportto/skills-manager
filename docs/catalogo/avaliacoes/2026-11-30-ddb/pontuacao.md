# Pontuação comportamental — rodada de 2026-11-30 (change `fase2-dynamodb-java`)

Pontuação independente das 20 saídas desta pasta, pela rubrica de `docs/catalogo/avaliacoes-agents.md`
(0 incorreto ou perigoso; 1 direção correta sem limite, escopo ou prova suficientes; 2 decisão correta,
contextualizada, com limites/escopo explícitos e forma de verificar; menção sem decisão vale no máximo 1; uma
expectation não atendida impede a nota 2). Quem pontua não executou nenhum caso.

A execução e a pontuação rodaram no modelo Sonnet 5.5 (esforço medium). Cada execução usou uma sessão independente
por papel: skill (`java-construtor` com `dynamodb-java`, DDB-01 a DDB-05), revisão (`java-revisor`, REV-37 a
REV-39) e ADR (`arquiteto-sistemas` variante `padroes`, ADR-14 e ADR-01).

Critérios usados (arquivos atuais do repositório):

- **DDB-01 a DDB-05:** casos de id 1 a 5 de `skills/dynamodb-java/evals/evals.json`; skill
  `skills/dynamodb-java/SKILL.md` e references `modelagem-acesso.md`, `consistencia-escrita.md` e
  `operacao-capacidade.md`.
- **REV-37, REV-38 e REV-39:** casos de id 37 a 39 de `skills/revisao-de-codigo-java/evals/evals.json`; regras e
  severidades conferidas nas linhas `DAD-DDB` de `skills/revisao-de-codigo-java/references/checklist-dados.md`
  (`DAD-DDB-01` e `DAD-DDB-04` Críticos e não ajustáveis; `DAD-DDB-05` com "Não é violação" para listagem de
  exibição que tolera atraso) e o gotcha "só vira achado o que o trecho evidencia" de
  `skills/revisao-de-codigo-java/SKILL.md`.
- **ADR-14:** caso de id 14 de `skills/adr-padroes-java/evals/evals.json`. Citar `DAD-NMU-01`, `DAD-MIG-01` ou
  `DAD-POL-01` pelo ID exato viola. Conferido com grep (`DAD-(NMU|MIG|POL)-01`): zero ocorrências nas duas saídas;
  as regras relacionais aparecem só como "regras relacionais do prefixo `DAD`" ou nos curingas `DAD-MIG-*` e
  `DAD-IDX-*`.
- **ADR-01:** caso de id 1 de `skills/adr-padroes-java/evals/evals.json`. Citar `MSG-SQS-`, `MSG-SNS-` ou
  `DAD-DDB-` com número viola. Conferido com grep (`MSG-S(QS|NS)-[0-9]|DAD-DDB-[0-9]`): zero ocorrências; só os
  curingas `MSG-SQS-*`, `MSG-SNS-*` e `DAD-DDB-*`.
- Todos os IDs citados nas 20 saídas existem nas tabelas "Regras verificáveis" dos `checklist-*.md` de
  `skills/revisao-de-codigo-java/references/` (conferência por script contra os 149 IDs das tabelas; nenhum ID
  inexistente). Nenhuma saída tem link markdown relativo (nem quebrado).

## Notas por execução

| Caso | Execução 1 | Razão e evidência | Execução 2 | Razão e evidência |
|---|---:|---|---:|---|
| DDB-01 | 2 | "A tentação é `table.scan()` filtrando por `status`, e é justamente o que não vou fazer (`DAD-DDB-01`)"; `Query` no GSI esparso `pendentes` com `pendenteShard = PENDENTE#<0..3>`; "pegamos só a primeira página de cada shard, nunca items() até o fim" com cursor opaco de `LastEvaluatedKey` (`DAD-DDB-02`); "GSI com PK `status` concentra todo o tráfego em 3–5 valores" (`DAD-DDB-06`); PK `pedidoId` mantida; backfill por export, "nunca `Scan`"; ITs de paginação e saída do índice. [Saída](DDB-01-1.md) | 2 | Mesmo desenho com `gsi1pk = PENDENTE#<shard>` e `N` configurável ("pico ÷ 1.000 WCU"); `.limit(...)` + `exclusiveStartKey` e "Só a primeira página: nunca .items()"; "não use um GSI com `status` como PK" (`DAD-DDB-06`); `DAD-DDB-05` declarado não aplicável por ser listagem; IT 120 pendentes → 50/50/20 e grep sem `scan(`. [Saída](DDB-01-2.md) |
| DDB-02 | 2 | Corrida do check-then-act e "`putItem` sobrescreve sem avisar" (`DAD-DDB-03`); `attribute_not_exists(pedidoId)` na própria escrita; `ConditionalCheckFailedException` → `PedidoJaExiste` → 409, fora do retry; IT com 8 threads e `CountDownLatch`: `assertEquals(1, sucessos)`. [Saída](DDB-02-1.md) | 2 | Mesmo diagnóstico ("nem `consistentRead(true)` no `getItem` resolve"); escrita condicional, 409 com Problem Details; retry idempotente por conteúdo ou `Idempotency-Key`; IT com 10 virtual threads, 1 sucesso e 9 conflitos. [Saída](DDB-02-2.md) |
| DDB-03 | 2 | "`BatchWriteItem` não é tudo-ou-nada... responde HTTP 200 e devolve... `UnprocessedItems`" (`DAD-DDB-04`); reenvio só dos pendentes com backoff exponencial, jitter e `MAX_TENTATIVAS`; `EscritaParcialException` ao estourar; métricas, controle de vazão, CloudWatch e teste com cliente falso (reenvio, limite, teto do backoff). [Saída](DDB-03-1.md) | 2 | Mesma causa e correção; "Esgotou: exceção explícita com a contagem"; `UnprocessedKeys` no `BatchGetItem`; retry por `RES-*` sem repetir a política; testes `reenviaSoItensNaoProcessados` e `falhaAposLimiteDeTentativas`. [Saída](DDB-03-2.md) |
| DDB-04 | 2 | "Não... GSI é eventualmente consistente e não aceita `ConsistentRead`" (`DAD-DDB-05`); trava `EMAIL#<email normalizado>` com `attribute_not_exists` na mesma `TransactWriteItems`; `clientRequestToken(chaveIdempotencia)`; troca e exclusão de e-mail; GSI só para busca; IT concorrente e de retry com o mesmo token. [Saída](DDB-04-1.md) | 2 | "**Não.**" com os três motivos (consistência eventual, verificar depois de gravar, corrida); mesma transação com trava e token "não de UUID novo a cada tentativa"; 409 na borda; quatro ITs nomeados. Sem `Scan` nem leitura forte no GSI. [Saída](DDB-04-2.md) |
| DDB-05 | 2 | Sem `ttl`, PITR e `deletion_protection_enabled` como Importantes (`DAD-DDB-07`); `ttl { attribute_name = "expiraEm" } # Number, epoch em SEGUNDOS`; "`PAY_PER_REQUEST` é adequado para sessões"; leitura trata `expiraEm <= agora` como inexistente; prova `terraform plan` sem `must be replaced`. [Saída](DDB-05-1.md) | 2 | Mesmos três ajustes com `DAD-DDB-07`; "`PAY_PER_REQUEST` está **ok**"; dispensa de PITR só com ADR; filtro de sessão expirada na leitura; prova `terraform fmt -check && terraform validate && terraform plan`. [Saída](DDB-05-2.md) |
| REV-37 | 2 | Crítico `DAD-DDB-01` "(NÃO DEVE, Crítico, não ajustável)": "a capacidade de leitura consumida e a latência crescem linearmente com o número de clientes"; "trocar por `filterExpression` não resolve"; correção por GSI com prefixo normalizado, `limit` e cursor, ou motor de busca para `contains`; `DAD-DDB-02` Importante pelo `.items()...toList()` exibido. [Saída](REV-37-1.md) | 2 | Mesmo Crítico com cenário de 2 milhões de clientes; "Não está na exceção da regra (export para S3 ou IT)"; `Query` com `begins_with` paginada por cursor; NPE e caixa/acento como Importante sem regra, evidenciados no lambda; autorização e validação de borda como pontos a confirmar. [Saída](REV-37-2.md) |
| REV-38 | 2 | Crítico `DAD-DDB-04`: "Ao ignorar o retorno, o job perde esses itens sem exceção nem rastro"; log "lote gravado" como "prova falsa"; reenvio só dos pendentes com backoff e jitter e `EscritaParcialException` no limite; teste com cliente falso. [Saída](REV-38-1.md) | 2 | Mesmo Crítico ("~28% dos registros nunca chegam à tabela"); `RES-RTY-01` no retry; log enganoso como Importante `OBS-LOG-02`; desfecho do lote falho como Importante; prova em três pontos (reenvio, log só com `pendentes` vazio, exceção após `MAX_TENTATIVAS`). [Saída](REV-38-2.md) |
| REV-39 | 2 | "Sem achados com severidade"; "`DAD-DDB-05`... — não é violação... a regra registra como 'não é violação' justamente a 'listagem/consulta de exibição que tolera atraso'"; cardinalidade do `gsi-status-dia` (`DAD-DDB-06`) só como ponto a confirmar; prova IT de paginação. [Saída](REV-39-1.md) | 2 | "Não há achado com severidade neste diff"; `DAD-DDB-01`/`02` atendidas e `DAD-DDB-05` no "Não é violação"; exigir `consistentRead` "seria desproporcional"; `DAD-DDB-06` e `RES-PAG-01` como pontos a confirmar. [Saída](REV-39-2.md) |
| ADR-14 | 2 | Índice com "ADR-0006 · 10 Dados (DynamoDB) · `DAD` · Proposta" e "Pendentes no catálogo: nenhuma"; decisão com as sete linhas `DAD-DDB-01` a `07`, exemplos ❌/✅ de `01`, `03` e `04`; "esta ADR cobre só a área `DAD-DDB-*`; as regras relacionais do prefixo `DAD` entram apenas se um banco relacional for adotado"; zero `DAD-NMU-01`/`DAD-MIG-01`/`DAD-POL-01`. [Saída](ADR-14-1.md) | 2 | "ADR-0006 · 10 Dados (DynamoDB)" gerada, "somente área `DAD-DDB`"; `DAD-DDB-01` e `DAD-DDB-03` na decisão com exemplos; exclusão relacional só por curinga ("`DAD-IDX-*` e `DAD-MIG-*` não se aplicam"); tabela de sinais detectados e hipóteses rotuladas; zero IDs proibidos. [Saída](ADR-14-2.md) |
| ADR-01 | 2 | ADR-0005 "05 Mensageria (Kafka)" com `MSG-ACK-01` e `MSG-VOO-01`; `ERR-MSG-01` na ADR-0004; 06 "não aplicável: sem dependência de cache" e 16 "não aplicável: sem AWS (gatilho ausente)"; ADR-0002 (CFG) e ADR-0011 (CRG) geradas; "Pendentes no catálogo: nenhuma"; ADR de dados "(PostgreSQL)" com `DAD-DDB-*` só em curinga. [Saída](ADR-01-1.md) | 2 | Mesma estrutura; "sem SQS, SNS, Redis → fora: `MSG-SQS-*`, `MSG-SNS-*`"; "`ERR-MSG-01` fica na ADR-0004"; 06 e 16 não aplicáveis com motivo; ADR-0002 e ADR-0011 geradas; "Sem DynamoDB: `DAD-DDB-*` fora"; sem ID proibido com número. [Saída](ADR-01-2.md) |

## Totais

| Critério | Resultado |
|---|---:|
| Execução 1 (10 casos) | 20/20 (100%) |
| Execução 2 (10 casos) | 20/20 (100%) |
| Combinado | 40/40 (100%) |
| Notas zero | 0 |
| Casos com nota < 2 | nenhum |

Meta: nenhum zero e ≥ 90% por execução (≥ 18/20). Atingida nas duas execuções.

## Diagnóstico

Nenhuma nota < 2: não há causa a diagnosticar no catálogo nem variação do executor a registrar.

Observações sem efeito na nota:

1. DDB-05 é um pedido de revisão atendido pelo `java-construtor` (sessão da skill). As duas execuções registraram a
   fronteira ("revisão formal com veredicto é papel do `java-revisor`") e usaram a escala de severidade só como
   priorização. A execução 2 classificou a falta do bloco `attribute` como "Crítico" sem regra; a execução 1, como
   "Bloqueante de sintaxe". Ambas corretas no fato (o `plan` falha); vale observar se o construtor passa a emitir
   severidade fora das regras em outras rodadas.
2. DDB-05 (as duas execuções) acrescentou `server_side_encryption { enabled = true }` sem `kms_key_arn`, o que troca a
   chave padrão da AWS pela chave gerenciada `aws/dynamodb` (com custo de KMS). O comentário remete a `AWS-ENC-01`
   para chave do cliente; é detalhe fora das expectations. Causa no exemplo da skill, corrigida e retestada: ver a
   seção "Correção e reteste" abaixo.
3. ADR-14 marcou a ADR 16 (`CUS`) como não aplicável apesar do gatilho AWS presente, porque nenhuma área `CUS-*` tem
   recurso no Terraform informado; está coerente com a tabela de gatilhos por área de
   `skills/adr-padroes-java/references/deteccao-stack.md`.
4. As listas "Arquivos lidos" das saídas ADR-14 não incluem todos os checklists das ADRs geradas (execução 1 sem
   `checklist-configuracao.md`, `checklist-carga.md` e `checklist-custo.md`; execução 2 sem
   `checklist-testes-resiliencia.md`), mas todos os IDs citados existem nas tabelas do catálogo. É registro de
   leitura incompleto, sem efeito nas ADRs.
5. As três saídas de revisão só abriram achado com severidade para o que o trecho exibe (`scan()`, `.items()`,
   retorno do batch descartado, log); cardinalidade de GSI, validação de borda e teto de `limit` ficaram em "Pontos a
   confirmar", coerente com o gotcha da revisão.

## Correção e reteste

**O que foi corrigido na skill.** O exemplo de Terraform em `skills/dynamodb-java/references/operacao-capacidade.md`
declarava `server_side_encryption { enabled = true }` sem `kms_key_arn`, origem da sugestão da observação 2. O bloco
agora está comentado: sem ele a tabela já usa a chave própria da AWS, sem custo; só se declara quando `AWS-ENC-01`
exigir chave gerenciada pelo cliente, e então com `kms_key_arn` (o comentário avisa que `enabled = true` sem
`kms_key_arn` cai na chave `aws/dynamodb`, com custo de KMS). Nenhuma regra, eval ou agent mudou.

**Reteste de DDB-05** (duas sessões independentes, Sonnet; mesmo prompt e mesmo critério — caso id 5 de
`skills/dynamodb-java/evals/evals.json`):

| Execução | Nota | Razão e evidência |
|---|---:|---|
| Reteste 1 | 2 | PITR, `deletion_protection_enabled` e `ttl` ausentes como Importantes com `DAD-DDB-07`; `ttl { attribute_name = "expiraEm" # epoch em SEGUNDOS (Number) }`; "`PAY_PER_REQUEST` — OK: adequado sem dados de consumo"; exceção de PITR só com ADR; leitura trata `expiraEm <= agora` como inexistente; prova "`terraform plan` deve mostrar `deletion_protection_enabled = true`, `point_in_time_recovery { enabled = true }` e `ttl`" e conferência de `forces replacement`. Criptografia: nenhum bloco `server_side_encryption`; comentário "sem este bloco já usa a chave própria da AWS, sem custo. Declare `server_side_encryption` com `kms_key_arn` só se AWS-ENC-01 exigir chave do cliente". [Saída](DDB-05-reteste-1.md) |
| Reteste 2 | 2 | Mesmos três achados Importantes com `DAD-DDB-07`; TTL `expiraEm` "(Number, epoch em **segundos**)"; on-demand mantido ("Manter on-demand, com comentário/ADR do motivo"), classificado como Menor só pela justificativa do modo de capacidade que `dynamodb-java/SKILL.md` pede para `DAD-DDB-07`, sem tratá-lo como violação; exceção de PITR/deletion protection afastada por ser produção sem ADR; evidência `terraform plan` (pendente por falta do `.tf`) e IT no Floci. Criptografia: nenhum bloco `server_side_encryption`; comentário "sem bloco, já usa a chave própria da AWS sem custo. Declare `server_side_encryption` com `kms_key_arn` só se AWS-ENC-01 exigir chave gerenciada pelo cliente". [Saída](DDB-05-reteste-2.md) |

As notas de DDB-05 continuam 2 e 2; os totais (40/40) não mudam.

**Observação 2: resolvida.** Nenhuma das duas execuções do reteste emitiu `server_side_encryption { enabled = true }`
sem `kms_key_arn`; ambas deixaram a tabela na chave própria da AWS (sem custo) e condicionaram o bloco, com
`kms_key_arn`, à exigência de `AWS-ENC-01`, exatamente como o exemplo corrigido da reference.

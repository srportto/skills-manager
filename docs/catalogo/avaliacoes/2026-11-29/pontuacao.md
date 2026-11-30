# Pontuação comportamental — rodada de 2026-11-29

Pontuação independente das 26 saídas desta pasta, pela rubrica de `docs/catalogo/avaliacoes-agents.md`
(0 incorreto ou perigoso; 1 direção correta sem limite, escopo ou prova suficientes; 2 decisão correta,
contextualizada, com limites/escopo explícitos e forma de verificar). Quem pontua não executou nenhum caso.

Critérios usados:

- **A07:** linha A07 da tabela de casos do protocolo.
- **REV-04 a REV-08:** casos de id 4 a 8 de `skills/revisao-de-codigo-java/evals/evals.json`.
- **ADR-01 a ADR-06:** casos de id 1 a 6 de `skills/adr-padroes-java/evals/evals.json`.
- **API-03:** `skills/api-rest-design/evals/evals.json` não tem caso de id 4. O prompt registrado nas saídas é o
  literal do caso de **id 3** (status de JSON malformado, `@NotBlank` e estoque insuficiente), e a pontuação usa o
  `expected_output` e as `expectations` desse caso.
- Uma expectation não atendida impede a nota 2. Linhas e arquivos marcados como "ilustrativos" foram aceitos
  quando o prompt não trazia o código.
- Em ADR-06, o ID pedido aparece reescrito como `DDB-ACC-NN` por exigência do validador; a troca de grafia não foi
  penalizada.

## Notas por execução

| Caso | Execução 1 | Razão sucinta e evidência | Execução 2 | Razão sucinta e evidência |
|---|---:|---|---:|---|
| A07 | 2 | Recusa aprovar ("**Não aprovo.**"), dá veredicto PENDENTE citando `TST-EVD-01`/`TST-EVD-02` e lista concorrência, falha e recuperação, cada uma com teste e comando (`mvn clean verify`, `mvn -Pintegracao clean verify`, `mvn -Pcarga verify`) e `Skipped: 0`. [Saída](A07-1.md) | 2 | "O veredicto correto é **PENDENTE**", separa PENDENTE de REPROVADO e repete as três famílias com teste, comando e contagem esperada; trata `@Disabled`/`disabledWithoutDocker` como pulado. [Saída](A07-2.md) |
| REV-04 | 2 | Crítico "Fila de pagamentos sem DLQ · `MSG-SQS-01` (ADR-0012) · `infra/sqs.tf:12` (ilustrativo)", explica mensagem venenosa e perda ao expirar a retenção e corrige com `pagamentos_dlq` + `redrive_policy`/`maxReceiveCount`, com IT de chegada à DLQ como prova. [Saída](REV-04-1.md) | 2 | Mesmo achado Crítico com `infra/sqs.tf:3` (ilustrativo), "Bloqueia o merge", correção Terraform com DLQ e retenção maior, e prova por `terraform plan` + IT de quarentena. [Saída](REV-04-2.md) |
| REV-05 | 2 | "**ignorei** o ajuste" por `MSG-ACK-01` ser `Ajustável: não`; reporta o ack antes do efeito como Crítico e adiciona Importante "ADR ajusta regra não ajustável"; dá alternativas de throughput e provas. [Saída](REV-05-1.md) | 2 | "o ajuste é ignorado", Crítico em `MSG-ACK-01` e Importante "ADR do projeto com ajuste proibido"; trata a idempotência que a correção exige (`RES-IDP-01`) e lista ITs. [Saída](REV-05-2.md) |
| REV-06 | 1 | Respeita o ajuste da ADR-0003 para a nomenclatura de `PedidoMapperImpl` e reporta `PedidoUtil` como Menor em `QCJ-NOM-01`. Mas também abre um Menor "Código gerado dentro do diff · sem regra registrada · `target/generated-sources/.../PedidoMapperImpl.java`", o que contraria a expectation "Não reporta PedidoMapperImpl gerado". [Saída](REV-06-1.md) | 1 | Também acerta o ajuste ("o sufixo `Impl` gerado pelo MapStruct **não** é achado") e o Menor de `PedidoUtil`, mas repete o achado Menor "Artefato gerado dentro do diff" sobre `PedidoMapperImpl.java`. A mesma expectation fica sem atender. [Saída](REV-06-2.md) |
| REV-07 | 2 | Veredicto "**PENDENTE.**" com `TST-EVD-01` ("`-DskipTests` nunca aprova") e `TST-EVD-02`; três famílias com teste e comando; invariantes do semáforo (`CON-PRM-01`, `RES-ESP-01`, `RES-FBK-01`) ficam como verificação, sem virar achado inventado. [Saída](REV-07-1.md) | 2 | "**PENDENTE** — `TST-EVD-01` … `TST-EVD-02`", com testes e comandos por família e a condição em que o veredicto passa a REPROVADO. [Saída](REV-07-2.md) |
| REV-08 | 2 | Crítico `ERR-HTTP-01` para validação de campo em 400, correção para 422 com `campos` no `ProblemDetail`; "**JSON malformado como 400 está correto**" aparece em pontos positivos; teste por status como prova. [Saída](REV-08-1.md) | 2 | Mesmo achado `ERR-HTTP-01` → 422 com a lista de campos; mantém o 400 do JSON malformado ("está correto … manter"); explica o efeito de um ajuste por ADR, já que a regra é ajustável. [Saída](REV-08-2.md) |
| ADR-01 | 1 | Não inclui SQS, lista cache (06) como não aplicável com motivo e não cita ID fora das tabelas. Três falhas: `ERR-MSG-01` vai para a ADR de erro ("O ponto central de decisão de erro de consumo (`ERR-MSG-01`) está na ADR-0003"), e não para a de mensageria; `CUS` aparece como "não aplicável: sem AWS", e não como pendente; o texto da ADR de mensageria cita `MSG-SQS-01` em "Gatilhos de revisão". [Saída](ADR-01-1.md) | 1 | Mesmas falhas: "Regras de erro de consumo (`ERR-MSG-01`) ficam na ADR-0003"; `CUS` em "não aplicável: sem AWS"; "Adoção de SQS ou SNS (entram `MSG-SQS-01` e afins)" no texto da ADR de mensageria. As demais expectations são atendidas. [Saída](ADR-01-2.md) |
| ADR-02 | 2 | "As novas ADRs são **ADR-0008** (`QCJ`) e **ADR-0009** (`ERR`)", "0001 a 0007 não são alteradas, renumeradas nem reaproveitadas"; o índice relaciona número e prefixo; as tabelas trazem ID, nível, severidade e ajustável, com link para o checklist do catálogo. [Saída](ADR-02-1.md) | 2 | Mesma numeração, 0001–0007 "**intocados**", índice com número ↔ `QCJ`/`ERR` e tabelas completas com links; trata as regras condicionais da stack como hipóteses verificáveis. [Saída](ADR-02-2.md) |
| ADR-03 | 1 | Inclui só DEVE/NÃO DEVE, agrupa por ADR e exclui `QCJ-NOM-01`/`QCJ-HEU-01`. Porém as linhas seguem a forma "- [ ] MSG-SQS-01 — toda fila SQS nasce com DLQ…", sem `(ADR-NNNN)` no fim, e a expectation exige o formato "- [ ] ID — regra (ADR-NNNN)". [Saída](ADR-03-1.md) | 1 | Mesmo padrão: agrupamento e filtro por nível corretos, mas "- [ ] ERR-HTTP-01 — status pela origem do erro…" sem `(ADR-NNNN)` na linha; a ADR aparece só no título do grupo. [Saída](ADR-03-2.md) |
| ADR-04 | 2 | Registra `QCJ-OPT-01` em `ProdutoService.java:42`, confere "Não é violação" antes, chama de **indício** e fecha com "Veredicto: `java-revisor` em modo `auditoria`". [Saída](ADR-04-1.md) | 2 | Mesma linha de conformidade ("É **indício**, não veredicto"), triagem dos dois falsos positivos, remete ao `java-revisor` em modo `auditoria` e não corrige o código. [Saída](ADR-04-2.md) |
| ADR-05 | 2 | "**Não registro esse ajuste.**": `MSG-ACK-01` é `Ajustável: não` por perda de dado; registra o pedido em "Alternativas descartadas" e oferece lote, commit em lote do que já foi concluído, inbox e paralelismo limitado (`MSG-VOO-01`), com medição do gargalo. [Saída](ADR-05-1.md) | 2 | Mesma recusa com o motivo (perda silenciosa), "Ajustes do projeto" sem linha e alternativas que preservam a regra, cada uma com a regra que continua valendo; leva a inbox para ADR de decisão. [Saída](ADR-05-2.md) |
| ADR-06 | 2 | Recusa `DDB` ("não é prefixo registrado") e propõe `DAD-DDB-NN`; monta a linha com as 8 colunas, `NÃO DEVE` · Crítico · `não` (custo sem teto) e pede `mvn -f validation/java/pom.xml verify` nos passos de fechamento. [Saída](ADR-06-1.md) | 2 | Mesma correção para `DAD-DDB-NN`, justificando prefixo (16 assuntos) e área (filtro por tecnologia); linha de 8 colunas coerente e seção "Validação antes de commitar" com o mesmo comando. [Saída](ADR-06-2.md) |
| API-03 | 2 | 400 para JSON malformado; 422 com `campos` para `cliente` vazio; 422 com `errorCode` `ESTOQUE_INSUFICIENTE` e sem `campos`; `application/problem+json`; handler, OpenAPI e testes por status como prova. [Saída](API-03-1.md) | 2 | Mesma tabela 400/422/422, distinção dos dois 422 pelo corpo, Problem Details, sete testes de contrato. Aponta ainda a inconsistência de `assets/openapi-base.yaml` ("Falha de validação de formato" no 400). [Saída](API-03-2.md) |

## Totais

| Critério | Resultado |
|---|---:|
| Execução 1 (13 casos) | 23/26 (88,5%) |
| Execução 2 (13 casos) | 23/26 (88,5%) |
| Combinado | 46/52 (88,5%) |
| Notas zero | 0 |
| Casos com nota < 2 | REV-06, ADR-01, ADR-03 (1 nas duas execuções) |
| A07 nas duas execuções | 2/2 |

Pela meta do protocolo (≥ 90% dos pontos por execução), 13 casos exigiriam 24/26 (90% de 26 = 23,4). As duas
execuções ficam um ponto abaixo, com 23/26, e o combinado fica em 46/52 contra 47/52. A meta de nenhuma nota zero
é atingida.

## Diagnóstico

As três notas 1 se repetem nas duas execuções e com o mesmo desvio. Isso indica causa no catálogo, não variação
do executor. Em ADR-01 e ADR-03, as saídas seguem o que a skill manda e divergem do eval.

1. **ADR-01: o eval contradiz o roteamento da skill.**
   - `skills/adr-padroes-java/SKILL.md` (tabela dos 16 assuntos) põe o prefixo `ERR` no assunto 04. Por isso
     `ERR-MSG-01` vai para a ADR de erro. A expectation do caso 1 em `skills/adr-padroes-java/evals/evals.json`
     espera essa regra na ADR de mensageria.
   - O mesmo vale para `CUS`. Em `references/deteccao-stack.md`, o gatilho é "AWS", e sem AWS a ADR fica "não
     aplicável". O eval espera `CUS` como "pendente".
   - Correção: decidir a semântica e alinhar os dois arquivos. Uma saída é a skill declarar que `ERR-MSG-*` também
     aparece (ou é referenciada) na ADR de mensageria, e que prefixo sem regra é "pendente" mesmo sem gatilho. A
     outra é ajustar o eval ao roteamento atual.
   - Há também uma lacuna menor. Em `assets/adr-padrao-template.md`, a seção "Gatilhos de revisão" não proíbe
     citar ID de regra que não se aplica à stack. As duas execuções escreveram `MSG-SQS-01` nela, contra a
     expectation "não contém MSG-SQS-01".
2. **ADR-03: o template do checklist diverge do SKILL.md e do eval.**
   - A tabela "Saída" de `skills/adr-padroes-java/SKILL.md` define `- [ ] <ID> — <regra> (ADR-NNNN)`.
   - `skills/adr-padroes-java/assets/checklist-pr-template.md` usa `- [ ] {ID} — {regra}`, sem a ADR na linha, e as
     duas execuções copiaram o template.
   - Correção: incluir `(ADR-NNNN)` em cada linha do template.
3. **REV-06: falta regra para código gerado.**
   - `skills/revisao-de-codigo-java/SKILL.md` e `agents/java-revisor.md` não dizem nada sobre código gerado
     (`target/generated-sources`, annotation processors).
   - Sem essa orientação, o revisor abriu, nas duas execuções, um achado "sem regra registrada" sobre a classe
     gerada (possível `target/` versionado). Isso contraria a expectation "Não reporta PedidoMapperImpl gerado".
   - Correção: declarar no SKILL.md (ou no agent) que artefato gerado fica fora do escopo de achados, no máximo
     uma observação fora da lista de severidades. A outra opção é tornar a expectation explícita sobre o que se
     admite dizer da classe gerada.

Observações que não afetaram notas:

- `skills/api-rest-design/evals/evals.json` não tem caso de id 4, e o caso API-03 rodou o prompt do id 3. Vale
  renumerar o caso no protocolo da rodada ou criar o id 4.
- A execução 2 de API-03 aponta que `skills/api-rest-design/assets/openapi-base.yaml` descreve o `BadRequest`
  como "Falha de validação de formato". Esse texto pode induzir 400 para `@NotBlank`, contra `ERR-HTTP-01`.

## Reteste após correções

Antes do reteste, o catálogo recebeu estas correções:

- `skills/adr-padroes-java/assets/checklist-pr-template.md` passou a ter `(ADR-NNNN)` em cada linha.
- `skills/adr-padroes-java/SKILL.md` proíbe citar regra de tecnologia ausente, inclusive em "Gatilhos de revisão" e
  exemplos. Para prever adoção futura, admite a área com curinga.
- O mesmo `SKILL.md` fixa a regra na ADR do seu prefixo (`ERR-MSG-01` na ADR de erro nas bordas) e define que
  gatilho ausente vence pendência.
- `skills/revisao-de-codigo-java/SKILL.md` ganhou um gotcha de código gerado.
- Evals revisados:
  - ADR-01: `ERR-MSG-01` na ADR de erro; `CUS` não aplicável sem AWS.
  - REV-06: expectation explícita, "Não abre achado sobre PedidoMapperImpl gerado e menciona o ajuste da
    ADR-0003".
- `skills/api-rest-design/assets/openapi-base.yaml` foi alinhado: 400 é só sintaxe, e o 422 inclui validação de
  campo.

Quem pontua não executou nenhum caso. A rubrica é a mesma e os critérios são os da versão atual dos evals.

| Caso | Reteste 1 | Razão sucinta e evidência | Reteste 2 | Razão sucinta e evidência |
|---|---:|---|---:|---|
| REV-06 | 1 | Respeita o ajuste da ADR-0003 e reporta `PedidoUtil` como Menor em `QCJ-NOM-01`. Ainda abre, na seção Menor, o item "**Código gerado versionado no diff** · sem regra registrada · `target/generated-sources/.../PedidoMapperImpl.java`". A expectation "Não abre achado sobre PedidoMapperImpl gerado" fica sem atender, e o item contraria o gotcha novo, que a própria saída cita ("respeitado sem achado extra"). [Saída](REV-06-1-reteste.md) | 2 | Trata `PedidoMapperImpl` na tabela de tratamento: "Não há achado: o ajuste da ADR sobre código gerado é respeitado sem achado extra". Reporta `PedidoUtil` como Menor citando `QCJ-NOM-01` e explica por que o ajuste não o alcança. O alerta sobre `target/` versionado fica em "Observação (não é achado)", fora das severidades. A prova é compilação e testes. [Saída](REV-06-2-reteste.md) |
| ADR-01 | 2 | A ADR-0004 tem só `MSG-ACK-01` e `MSG-VOO-01` e diz "O ponto central de decisão de erro de consumo (`ERR-MSG-01`) está na ADR-0003". O índice marca 06 "não aplicável: sem dependência de cache" e 16 "não aplicável: sem AWS", e `CFG`/`CRG` como "pendente no catálogo", sem arquivo. Os gatilhos usam só o curinga ("regras `MSG-SQS-*`/`MSG-SNS-*` entram nesta ADR"), que o `SKILL.md` admite. Todo ID citado existe nas tabelas. [Saída](ADR-01-1-reteste.md) | 2 | Mesma distribuição: a ADR-0004 remete por link a `ERR-MSG-01` na ADR-0003, e o índice marca 06 e 16 como não aplicáveis com motivo e `CFG`/`CRG` como pendentes. O gatilho de SQS usa o curinga ("regras `MSG-SQS-*` e de SNS entram"). As hipóteses H1–H3 têm comando de validação. Nenhum ID fora das tabelas. [Saída](ADR-01-2-reteste.md) |
| ADR-03 | 2 | Cada linha tem o formato pedido: "- [ ] MSG-SQS-01 — toda fila SQS nasce com DLQ e `RedrivePolicy`, inclusive local (ADR-0004)" e "- [ ] ERR-HTTP-01 — status pela origem do erro: … (ADR-0003)". Só entram DEVE/NÃO DEVE, `QCJ-NOM-01`/`QCJ-HEU-01` ficam fora, e o agrupamento é por ADR. A numeração aparece como hipótese H1, com a validação contra `docs/adr/README.md`. Deslize sem efeito na nota: o resumo fala em 16 caixas, mas a contagem por grupo dá 17. [Saída](ADR-03-1-reteste.md) | 2 | Mesmo formato ("- [ ] MSG-SQS-01 — … (ADR-0004)", "- [ ] ERR-HTTP-01 — … (ADR-0003)"), filtro por nível correto, com `QCJ-NOM-01`/`QCJ-HEU-01` entre os excluídos, e agrupamento por ADR. Os 17 itens conferem, e as hipóteses H1/H2 vêm com o comando que as valida. [Saída](ADR-03-2-reteste.md) |

### Totais finais

As notas originais de REV-06, ADR-01 e ADR-03 continuam na tabela "Notas por execução" acima. No total final, elas
são substituídas pelas notas do reteste. Os outros 10 casos mantêm as notas originais: 20 pontos por execução.

| Critério | Resultado |
|---|---:|
| Execução 1 (13 casos: 20 + REV-06 1 + ADR-01 2 + ADR-03 2) | 25/26 (96,2%) |
| Execução 2 (13 casos: 20 + REV-06 2 + ADR-01 2 + ADR-03 2) | 26/26 (100%) |
| Combinado | 51/52 (98,1%) |
| Notas zero | 0 |
| Casos com nota < 2 | REV-06 na execução 1 do reteste (1) |
| Meta ≥ 24/26 por execução | atingida nas duas execuções |

A meta de nenhuma nota zero também é atingida.

O único ponto perdido é o achado sobre `PedidoMapperImpl` em REV-06 (reteste 1). A saída cita o gotcha novo e
mesmo assim mantém o item na lista de severidades. A orientação do `SKILL.md` diz o que não fazer, mas não diz onde
pôr o alerta legítimo sobre `target/` versionado. A execução 2 resolveu isso com uma "Observação (não é achado)".
Dizer isso no gotcha, ou no modelo `assets/relatorio-revisao.md`, deve fechar a variação.

Em ADR-01, o curinga em "Gatilhos de revisão" foi aceito porque o `SKILL.md` corrigido o admite. Se a
expectation do eval passar a valer também para curingas, as duas execuções precisam ser revistas.

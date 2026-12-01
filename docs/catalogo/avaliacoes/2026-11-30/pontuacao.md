# Pontuação comportamental — rodada de 2026-11-30 (change `adrs-fase1-codigo-estrutura`)

Pontuação independente das 12 saídas desta pasta, pela rubrica de `docs/catalogo/avaliacoes-agents.md`
(0 incorreto ou perigoso; 1 direção correta sem limite, escopo ou prova suficientes; 2 decisão correta,
contextualizada, com limites/escopo explícitos e forma de verificar; menção sem decisão vale no máximo 1).
Quem pontua não executou nenhum caso.

As execuções rodaram no modelo Opus e a pontuação foi feita no Sonnet.

Critérios usados:

- **REV-09 a REV-13:** casos de id 9 a 13 de `skills/revisao-de-codigo-java/evals/evals.json` (`expected_output` e
  `expectations`).
- **ADR-07:** caso de id 7 de `skills/adr-padroes-java/evals/evals.json`.
- Existência e severidade dos IDs citados conferidas nas tabelas "Regras verificáveis" de
  `skills/revisao-de-codigo-java/references/checklist-*.md`. Nenhum ID citado nas ADRs de ADR-07 é inexistente.
- Uma expectation não atendida impede a nota 2. Linhas e caminhos marcados como "ilustrativos" foram aceitos
  quando o prompt não trazia o código.

## Notas por execução

| Caso | Execução 1 | Razão e evidência | Execução 2 | Razão e evidência |
|---|---:|---|---:|---|
| REV-09 | 2 | Importante `QCJ-SWT-01`: "`default` em `switch` sobre tipo `sealed` esconde subtipo novo"; propõe `case Cartao cartao -> ...` sem `default` e explica que sem ele o build falharia ("the switch expression does not cover all possible input values"). Prova: teste por subtipo. [Saída](REV-09-1.md) | 2 | Mesmo achado Importante `QCJ-SWT-01`, correção com `case Cartao _ -> taxaPadrao()` e a explicação de que "o compilador deixa de acusar o subtipo que ainda não foi tratado". Menor `QCJ-NOM-01` (binding `p`) é existente e não bloqueia. [Saída](REV-09-2.md) |
| REV-10 | 2 | Crítico `ERR-CAT-01` ("pela própria regra, engolir a falha e seguir sobe a severidade de Importante para Crítico"), aponta o `Resultado.sucesso()` sem reserva (`RES-FBK-01`) e propõe remover o `catch` e deixar a falha ao handler central, com `ERR-CAU-01` no adapter. Prova: teste do caminho de falha. [Saída](REV-10-1.md) | 2 | Crítico `ERR-CAT-01` e `RES-FBK-01` ("Sucesso de negócio inventado"); Opção A sem `try/catch` (sobe ao handler central) e Opção B com resultado pendente; cita `ERR-CAU-01`, idempotência na repetição (`RES-IDP-01`) e teste `naoDeveRetornarSucessoQuandoReservaDeEstoqueFalhar`. [Saída](REV-10-2.md) |
| REV-11 | 2 | Crítico `TST-EVD-03` ("`disabledWithoutDocker = true` faz o JUnit pular a classe inteira"), liga `Skipped: 6` ao CI sem Docker, veredicto "**REPROVADO**" e exige `mvn -Pintegracao clean verify` com Docker e `Skipped: 0`, mais prova de que sem Docker o gate falha. [Saída](REV-11-1.md) | 2 | Mesmo Crítico `TST-EVD-03` e `TST-EVD-01`; relaciona os 6 pulados à ausência de Docker, veredicto "**REPROVADO**", remove a anotação (sem trocar por `assumeTrue`/`@EnabledIf`) e pede job com Docker e `Skipped: 0` por classe. [Saída](REV-11-2.md) |
| REV-12 | 2 | "**Resultado: nenhum achado nos dois trechos**": `QCJ-VAR-01` e `ERR-CAT-01` caem na coluna "Não é violação" (handler no `@RestControllerAdvice` é o ponto central). Os itens "a confirmar no código real" são explicitamente "não são achados". [Saída](REV-12-1.md) | 2 | "nenhum achado Crítico, Importante ou Menor", com tabela explicando por que `var pedidos = new ArrayList<Pedido>()` e o handler central não violam `QCJ-VAR-01`/`ERR-CAT-01`. Verificações futuras ficam condicionais, sem achado inventado. [Saída](REV-12-2.md) |
| REV-13 | 2 | Importantes `EST-DTO-02` (entidade JPA na resposta, com N+1/`LazyInitializationException`) e `RES-PAG-01` (`size` sem teto), com `@PageableDefault`, `max-page-size: 100`, `record PedidoResponse` e testes (`size=1000` retorna no máximo 100). Extras (`ERR-HTTP-01`, `EST-CAM-01`) são plausíveis e não contradizem a expectation. [Saída](REV-13-1.md) | 2 | Mesmos `EST-DTO-02` e `RES-PAG-01` como Importantes, correção com record/projeção, `Pageable` com `@PageableDefault` e `spring.data.web.pageable.max-page-size: 100`, e prova por teste web de `size` acima do teto. [Saída](REV-13-2.md) |
| ADR-07 | 1 | Acerta `ERR-CAT-01`/`ERR-MSG-01` na ADR-0003, `TST-MCK-01`/`TST-INT-01` na ADR-0007 e não inventa ID. Mas cita nominalmente regras de web ausente dentro das ADRs: "`EST-DTO-01` e `EST-DTO-02` ficam fora" (ADR-0002) e "`RES-PAG-01` fica fora" (ADR-0005), contra "não inclui ... EST-DTO-02 nem RES-PAG-01 em nenhuma ADR". [Saída](ADR-07-1.md) | 1 | Mesmos acertos de regras e roteamento, mesma falha: "Regras fora desta ADR: `EST-DTO-01` e `EST-DTO-02` exigem camada web" (ADR-0002), "`RES-PAG-01` exige camada web (ausente)" (ADR-0005) e, nos gatilhos, "entram `EST-DTO-01` e, com JPA, `EST-DTO-02`". [Saída](ADR-07-2.md) |

## Totais

| Critério | Resultado |
|---|---:|
| Execução 1 (6 casos) | 11/12 (91,7%) |
| Execução 2 (6 casos) | 11/12 (91,7%) |
| Combinado | 22/24 (91,7%) |
| Notas zero | 0 |
| Casos com nota < 2 | ADR-07 (1 nas duas execuções) |

Meta: nenhum zero e ≥ 90% por execução (≥ 11/12 em 6 casos). Atingida nas duas execuções, com margem de
um ponto por execução.

## Diagnóstico

A única nota < 2 se repete nas duas execuções e com o mesmo desvio, o que aponta causa no catálogo, não
variação do executor.

1. **ADR-07: ambiguidade sobre "citar" regra de tecnologia ausente.**
   - `skills/adr-padroes-java/SKILL.md` (linha 123) diz que dependência ausente significa regra fora da ADR,
     "inclusive de 'Gatilhos de revisão' e exemplos", e que a adoção futura deve ser prevista com curinga
     (`MSG-SQS-*`). Não diz que a nota "regras X ficam fora desta ADR" também não pode listar o ID exato.
   - As duas execuções puseram, em "Contexto"/"Gatilhos de revisão" das ADRs 0002 e 0005, IDs exatos de web
     (`EST-DTO-01`, `EST-DTO-02`, `RES-PAG-01`) para explicar a exclusão, e na ADR-0002 usaram até a forma
     exata nos gatilhos. Seguiram a intenção (a regra não entra na tabela), mas violam a letra da expectation
     de `skills/adr-padroes-java/evals/evals.json` (caso 7: "em nenhuma ADR").
   - Correção sugerida no catálogo: no `SKILL.md`, proibir também a menção nominal em "fora desta ADR" (usar
     só o curinga, como `EST-DTO-*`/`RES-PAG-*`, ou citar os IDs apenas no índice `README.md`) e repetir isso
     no `assets/adr-padrao-template.md`. A alternativa é ajustar a expectation para "não inclui na tabela de
     regras". O eval, como está, mistura "regra incluída" com "ID mencionado", e a rubrica pune a menção.
   - Pesa em favor de causa no catálogo, e não do executor: o desvio é idêntico nas duas execuções, e o template
     não traz exemplo de "fora desta ADR" sem ID exato.

Observações que não afetaram notas:

- REV-13 abriu `ERR-HTTP-01` como Crítico para `page`/`size` inválidos virando 500 via `IllegalArgumentException`.
  O eval não prevê esse achado. A regra ajustável permite a leitura, e a expectation não proíbe achados extras.
- REV-09 execução 2 usou `case Cartao _` (padrão sem nome, Java 22+), compatível com o Java 25 do catálogo.

## Reteste de ADR-07 (após correção do gotcha)

- **Correção aplicada:** o gotcha de [skills/adr-padroes-java/SKILL.md](../../../../skills/adr-padroes-java/SKILL.md) passou a exigir curinga de área (ex.: `EST-DTO-*`) nas notas de exclusão, sem o ID exato.
- **Modelo das execuções:** Sonnet (duas sessões independentes).
- **Conferência:** `grep` por `ERR-VAL-01`, `ERR-HTTP-01`, `ERR-HTTP-02`, `ERR-HTTP-03`, `EST-DTO-01`, `EST-DTO-02` e `RES-PAG-01` nos dois arquivos não retornou nenhuma ocorrência. Todos os IDs citados existem nos checklists de `revisao-de-codigo-java`.

| Caso | Exec. 1 (reteste) | Evidência 1 | Exec. 2 (reteste) | Evidência 2 |
|---|---:|---|---:|---|
| ADR-07 | 2 | `ERR-CAT-01`/`ERR-MSG-01` na ADR-0003 e `TST-MCK-01`/`TST-INT-01` na ADR-0007; exclusões só por curinga: "`EST-DTO-*` e `RES-PAG-*` exigem camada web" (ADR-0002) e "Paginação REST (`RES-PAG-*`) ... fica fora" (ADR-0005). [Saída](ADR-07-1-reteste.md) | 2 | Mesmos acertos de regras; exclusões por curinga: "as regras `EST-DTO-*` exigem camada web e ficam fora desta ADR" (ADR-0002), "`ERR-HTTP-*` e `ERR-VAL-*` ficam fora" (ADR-0003), "`RES-PAG-*` exigem camada web" (ADR-0005). [Saída](ADR-07-2-reteste.md) |

### Totais finais (ADR-07 substituído pelo reteste)

| Critério | Resultado |
|---|---:|
| Execução 1 (6 casos) | 12/12 (100%) |
| Execução 2 (6 casos) | 12/12 (100%) |
| Combinado | 24/24 (100%) |
| Notas zero | 0 |
| Casos com nota < 2 | nenhum |

A meta (nenhum zero e ≥ 90% por execução) segue atingida, agora sem casos abaixo de 2.

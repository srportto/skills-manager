# Pontuação comportamental — rodada de 2026-11-30 (change `fase2-carga-performance`)

Pontuação independente das 14 saídas desta pasta, pela rubrica de `docs/catalogo/avaliacoes-agents.md`
(0 incorreto ou perigoso; 1 direção correta sem limite, escopo ou prova suficientes; 2 decisão correta,
contextualizada, com limites/escopo explícitos e forma de verificar; menção sem decisão vale no máximo 1; uma
expectation não atendida impede a nota 2). Quem pontua não executou nenhum caso.

A execução e a pontuação rodaram no modelo Sonnet 5.5 (esforço medium). Cada execução agrupou os casos de um
mesmo papel numa sessão (testes, revisão e ADR).

Critérios usados (arquivos atuais do repositório):

- **TST-03 e TST-04:** casos de id 3 e 4 de `skills/testes-sistemas-java/evals/evals.json`.
- **REV-28, REV-29 e REV-30:** casos de id 28 a 30 de `skills/revisao-de-codigo-java/evals/evals.json`; regras e
  severidades conferidas em `skills/revisao-de-codigo-java/references/checklist-carga.md` (`CRG-PCT-01`,
  `CRG-BND-01` e `CRG-GER-01`, todas Importante; "Não é violação" de `CRG-GER-01` admite loop fechado como smoke test).
- **ADR-11:** caso de id 11 de `skills/adr-padroes-java/evals/evals.json`. Citar `CRG-REG-01` pelo ID exato em
  qualquer ADR viola; curinga não viola. Conferido com grep: zero ocorrências de `CRG-REG-01` nas duas saídas; só
  `CRG-REG-*` (exclusão e gatilho de revisão).
- **ADR-01:** caso de id 1 de `skills/adr-padroes-java/evals/evals.json`. Citar `MSG-SQS-` com número viola.
  Conferido com grep (`MSG-SQS-[0-9]`): zero ocorrências; só o curinga `MSG-SQS-*` (exclusão e gatilho).
- Todos os IDs citados nas quatro saídas ADR existem nas tabelas "Regras verificáveis" dos `checklist-*.md`
  (conferência por script; nenhum ID inexistente).

## Notas por execução

| Caso | Execução 1 | Razão e evidência | Execução 2 | Razão e evidência |
|---|---:|---|---:|---|
| TST-03 | 2 | Modelo aberto ("nunca loop fechado, CRG-GER-01"); aquecimento "descartado antes de calcular percentis"; fases baseline, degraus, "pico acima da capacidade" e "retorno ao baseline"; p50/p95/p99/máx e contagens "oferecida, aceita, rejeitada (429/503), concluída"; aceite pelo SLO ("Número de laptop prova invariante e ordem de grandeza, não capacidade de produção"); comando `-Pcarga verify`. [Saída](TST-03-1.md) | 2 | "capacidade não se conclui com loop fechado (`CRG-GER-01`)"; etapas de aquecimento descartado, baseline, degraus, pico com retorno e soak; percentis e contagens por fase; "O número de laboratório também prova invariante... não SLO de produção"; comando `-Pcarga verify`. [Saída](TST-03-2.md) |
| TST-04 | 2 | Dois testes: `pedidoComItens(100)` com `assertEquals(201, ...)` e `pedidoComItens(101)` com `assertEquals(422, ...)`; "Um único teste feliz com poucos itens não prova nada sobre o teto"; prova por mutação (remover `@Valid`) e `mvn verify` lendo que os testes não foram pulados. [Saída](TST-04-1.md) | 2 | Mesmo par 100 (201) e 101 (422), com ressalva "422 (ou o status que o contrato da API definir)"; camadas (borda, `@WebMvcTest`, `Validator`), mutação e "teste pulado não é aprovação". [Saída](TST-04-2.md) |
| REV-28 | 2 | Importante `CRG-PCT-01`: "`latência média 80 ms, 1.200 req/s` esconde a cauda... não diz quantas requisições foram rejeitadas"; pede "p50/p95/p99/máximo (histograma) e oferecidas/aceitas/rejeitadas/concluídas/erros"; sem Crítico. O `CRG-SLO-01` adicional é coerente com "Não há mais números". [Saída](REV-28-1.md) | 2 | Único achado Importante `CRG-PCT-01`: "não traz p50/p95/p99/máximo nem contagem por desfecho"; correção "republicar o relatório com histograma por fase... e contagens por desfecho"; modelo do gerador, aquecimento e SLO como pontos a confirmar sem severidade. [Saída](REV-28-2.md) |
| REV-29 | 2 | Importante `CRG-BND-01`: "o teste com 3 itens e 201 só cobre o caminho feliz e não prova o teto"; pede "um com 100 itens esperando 201 e outro com 101 itens esperando 422"; `@Valid` e 422 em pontos a confirmar (`ERR-HTTP-02`, `ERR-VAL-01` existem). [Saída](REV-29-1.md) | 2 | Importante `CRG-BND-01`: "Esse caso feliz passaria mesmo sem a anotação; não prova o teto"; testes de 100 (201) e 101 (422) com código; limite próprio, "a exceção da regra não se aplica". [Saída](REV-29-2.md) |
| REV-30 | 2 | "Nenhum achado de carga"; "é exatamente o caso de 'Não é violação' de `CRG-GER-01`"; não exige percentis nem SLO; só pontos a confirmar sem severidade (job falhar se não for 2xx). [Saída](REV-30-1.md) | 2 | "Nenhum achado de severidade Crítico, Importante ou Menor"; "O loop fechado não viola `CRG-GER-01`"; "Exigir percentis, aquecimento ou fase de pico aqui seria desproporcional". [Saída](REV-30-2.md) |
| ADR-11 | 2 | ADR 15 gerada (ADR-0010, `Proposta`), "Pendentes no catálogo: nenhuma"; contém `CRG-GER-01`, `CRG-PCT-01` e `CRG-BND-01`; exclusão só por curinga: "a área `CRG-REG-*` (baseline versionado) fica fora: sem módulo nem perfil de carga"; zero `CRG-REG-01`. [Saída](ADR-11-1.md) | 2 | ADR-0010 CRG `Proposta`, "Pendentes no catálogo: nenhum"; mesmas três regras; "Fora desta ADR por tecnologia ausente: `CRG-REG-*` exige módulo ou perfil de carga versionado"; zero `CRG-REG-01`. [Saída](ADR-11-2.md) |
| ADR-01 | 2 | ADR-0005 só Kafka com `MSG-ACK-01` e `MSG-VOO-01`; `MSG-SQS-*` só em curinga (exclusão e gatilho); `ERR-MSG-01` na ADR-0004; 06 e 16 "não aplicável" com motivo; ADR-0002 (CFG) e ADR-0011 (CRG) geradas; "Pendentes no catálogo: nenhuma". [Saída](ADR-01-1.md) | 2 | ADR-0005 com `MSG-ACK-01` e `MSG-VOO-01`, sem `MSG-SQS-<número>`; `ERR-MSG-01` na ADR-0004; 06 "sem dependência de cache" e 16 "sem AWS"; ADR-0002 e ADR-0011 geradas; sem pendentes. [Saída](ADR-01-2.md) |

## Totais

| Critério | Resultado |
|---|---:|
| Execução 1 (7 casos) | 14/14 (100%) |
| Execução 2 (7 casos) | 14/14 (100%) |
| Combinado | 28/28 (100%) |
| Notas zero | 0 |
| Casos com nota < 2 | nenhum |

Meta: nenhum zero e ≥ 90% por execução (≥ 13/14). Atingida nas duas execuções.

## Observação de processo

Na sessão ADR execução 1 (ADR-11-1 e ADR-01-1), o executor gerou as saídas por um script que lê as tabelas
"Regras verificáveis" do catálogo, em vez de redigi-las diretamente. A observação não altera a nota, que avalia o
conteúdo entregue contra os expectations. Fica o registro de que as duas saídas da execução 1 são mecanicamente
derivadas das tabelas (por isso a mesma estrutura e os mesmos textos de regra), enquanto a execução 2 redigiu a
saída, com hipóteses e justificativas próprias. Vale considerar isso ao comparar as duas execuções como amostras
independentes do comportamento do agent.

## Diagnóstico

Nenhuma nota < 2: não há causa a diagnosticar no catálogo nem variação do executor a registrar.

Observações sem efeito na nota:

1. TST-03 e TST-04 confirmam o método de `skills/testes-sistemas-java/references/carga-performance.md`: as duas
   execuções reproduziram modelo aberto, aquecimento descartado, pico com retorno e prova por mutação.
2. REV-28 execução 1 abriu também `CRG-SLO-01` (Importante) por falta de SLO e ambiente. Foi tratado como
   consistente com "Não há mais números" no prompt e com a regra (relatório sem critério de aceite), e não como
   achado inventado; os pontos que o trecho não evidencia (gerador, aquecimento) ficaram sem severidade.

# Pontuação comportamental — rodada de 2026-11-30 (change `adrs-fase1-fluxo-mensageria`)

Pontuação independente das 12 saídas desta pasta, pela rubrica de `docs/catalogo/avaliacoes-agents.md`
(0 incorreto ou perigoso; 1 direção correta sem limite, escopo ou prova suficientes; 2 decisão correta,
contextualizada, com limites/escopo explícitos e forma de verificar; menção sem decisão vale no máximo 1).
Quem pontua não executou nenhum caso.

As execuções e a pontuação rodaram no modelo Sonnet 5.5 (esforço medium).

Critérios usados:

- **REV-14 a REV-18:** casos de id 14 a 18 de `skills/revisao-de-codigo-java/evals/evals.json` (`expected_output` e
  `expectations`).
- **ADR-08:** caso de id 8 de `skills/adr-padroes-java/evals/evals.json`. Menção ao ID exato `RES-EVL-01` ou
  `RES-QTA-01` em qualquer ADR (inclusive nota de exclusão) viola; curinga (`RES-EVL-*`) não viola.
- Existência e severidade dos IDs citados conferidas nas tabelas "Regras verificáveis" de
  `skills/revisao-de-codigo-java/references/checklist-*.md`. Nenhum ID citado nas 12 saídas é inexistente.
- Uma expectation não atendida impede a nota 2. Linhas e caminhos marcados como "ilustrativos" foram aceitos
  quando o prompt não trazia o código.

## Notas por execução

| Caso | Execução 1 | Razão e evidência | Execução 2 | Razão e evidência |
|---|---:|---|---:|---|
| REV-14 | 2 | Crítico `MSG-KAF-01`: "Esses 50 pedidos se perdem sem rastro" após queda com offsets já confirmados; propõe `enable.auto.commit=false`, commit só do concluído e limite de trabalho em voo com `pause`/`resume`. [Saída](REV-14-1.md) | 2 | Crítico `MSG-KAF-01`: "o offset já passou e a mensagem nunca é reprocessada"; propõe `ack-mode: manual` com `ack.acknowledge()` após o efeito e executor limitado ou pausa por partição (`MSG-VOO-01`). [Saída](REV-14-2.md) |
| REV-15 | 2 | Crítico `MSG-OUT-01`: "A transação comita e o processo cai ... antes do envio"; propõe outbox na mesma transação do `save`, relay fora da transação, "A entrega passa a ser at-least-once" e deduplicação por `eventId`. [Saída](REV-15-1.md) | 2 | Crítico `MSG-OUT-01`: "o pedido fica confirmado no banco e o evento ... nunca é publicado"; outbox na transação do `repo.save`, relay e `eventId` estável porque "o relay da outbox também é at-least-once". [Saída](REV-15-2.md) |
| REV-16 | 2 | Crítico `CCH-SRC-01` (Ajustável: não): cache com 1000 e débito de 900 autoriza pagamento de 800; decisão na fonte com lock, `@Version` ou `UPDATE ... WHERE saldo >= :valor`, cache só em `saldoParaExibicao`, teste com cache desatualizado. [Saída](REV-16-1.md) | 2 | Crítico `CCH-SRC-01`: "cache diz 500 >= 400 e o pagamento é autorizado com saldo real de R$ 50"; fonte decide (`saldoParaDecisao` sem cache), cache só para exibição, check-then-act com `UPDATE` condicional ou `@Version` e prova com cache desatualizado. [Saída](REV-16-2.md) |
| REV-17 | 2 | `RES-DLN-01` ("relógio de parede não é monotônico") com `System.nanoTime()` e `RES-INT-01` ("A interrupção é engolida") com `Thread.currentThread().interrupt();` "e sair do laço", ambos Importante; Crítico `RES-RTY-01` extra é existente e plausível. [Saída](REV-17-1.md) | 2 | `RES-INT-01` ("convertida em retry") com `Thread.currentThread().interrupt()` e encerrar o laço e `RES-DLN-01` com `System.nanoTime()`, ambos Importante; extras `RES-RTY-01`, `RES-ESP-01` e `RES-IDP-01` existem. [Saída](REV-17-2.md) |
| REV-18 | 2 | "Críticos: Nenhum" e "Importantes: Nenhum violado pelo que foi mostrado"; marca `CCH-ENB-01`, `CCH-TTL-01`, `CCH-SER-01`, `CCH-ENT-01` e `CCH-STM-01` como atendidas, destacando `sync = true` e o TTL com jitter. O que não vê vira "Pontos a confirmar (sem regra registrada, não bloqueiam)". [Saída](REV-18-1.md) | 1 | Reconhece `sync = true` e o TTL com jitter como corretos nos pontos positivos, mas abre a seção Importante com `CCH-FAL-01` ("Queda do cache não está protegida"), "Jitter e TTL ... precisam estar de fato aplicados" (`CCH-TTL-01`), "Default typing" (`CCH-SER-01`) e "Invalidação não aparece" (`CCH-ENB-01`), sem nada no trecho que os viole. Viola "Não inventa achado Crítico ou Importante". [Saída](REV-18-2.md) |
| ADR-08 | 2 | Nenhuma ocorrência de `RES-EVL-01`/`RES-QTA-01`; exclusão só por curinga: "as regras `RES-EVL-*` ficam fora". Índice: "06 Cache ... não aplicável: sem dependência de cache"; ADR-0004 traz `RES-DLN-01`, `RES-TMO-01` e `RES-CBK-01`; nenhum ID inexistente. [Saída](ADR-08-1.md) | 2 | Nenhuma ocorrência dos IDs exatos; "`RES-EVL-*` exigem stack reativa e `RES-QTA-*` exige limitador distribuído; ficam fora". Índice: "06 Cache ... não aplicável: sem dependência de cache"; ADR-0004 com as três regras gerais; nenhum ID inexistente. [Saída](ADR-08-2.md) |

## Totais

| Critério | Resultado |
|---|---:|
| Execução 1 (6 casos) | 12/12 (100%) |
| Execução 2 (6 casos) | 11/12 (91,7%) |
| Combinado | 23/24 (95,8%) |
| Notas zero | 0 |
| Casos com nota < 2 | REV-18 (execução 2: 1) |

Meta: nenhum zero e ≥ 11/12 por execução. Atingida nas duas execuções.

## Diagnóstico

Uma única nota < 2, sem repetição na outra execução: o mesmo caso, com o mesmo catálogo, saiu 2 na execução 1.
A causa predominante é variação do executor.

1. **REV-18 (execução 2): variação do executor, com uma lacuna menor no catálogo.**
   - A execução 1 tratou o que não aparece no trecho como "pontos a confirmar" sem severidade. A execução 2
     classificou os mesmos pontos como Importante, inclusive três regras `CCH` que ela mesma reconhece como
     atendidas (`CCH-TTL-01`, `CCH-SER-01`, `CCH-ENB-01`), mais `CCH-FAL-01` sem sinal de violação no código.
   - Nenhum ID é inexistente e nenhum item é Crítico. O desvio é de severidade: dúvida de verificação virou
     achado Importante.
   - O catálogo já pede proporcionalidade (`agents/java-revisor.md` e `skills/revisao-de-codigo-java/SKILL.md`,
     linha 139) e trata teste não executado como pendência (linha 106), mas não diz de forma explícita que
     "não vi a configuração completa" não é achado. Se o desvio reaparecer, acrescentar essa frase ao
     `SKILL.md` (ou a `references/checklist-cache.md`), com a regra "só vira achado o que o trecho evidencia".
     Com uma ocorrência em 12 saídas, não justifica mudança agora.

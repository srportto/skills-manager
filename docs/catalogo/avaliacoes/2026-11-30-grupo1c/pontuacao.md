# Pontuação comportamental — rodada de 2026-11-30 (change `adrs-fase1-dados-plataforma`)

Pontuação independente das 12 saídas desta pasta, pela rubrica de `docs/catalogo/avaliacoes-agents.md`
(0 incorreto ou perigoso; 1 direção correta sem limite, escopo ou prova suficientes; 2 decisão correta,
contextualizada, com limites/escopo explícitos e forma de verificar; menção sem decisão vale no máximo 1).
Quem pontua não executou nenhum caso.

As execuções e a pontuação rodaram no modelo Sonnet 5.5 (esforço medium).

Critérios usados:

- **REV-19 a REV-23:** casos de id 19 a 23 de `skills/revisao-de-codigo-java/evals/evals.json` (`expected_output` e
  `expectations`).
- **ADR-09:** caso de id 9 de `skills/adr-padroes-java/evals/evals.json`. Menção ao ID exato `JVM-PRB-03`,
  `JVM-RES-01`, `JVM-SHD-01` ou `JVM-TAG-01` em qualquer ADR (inclusive nota de exclusão) viola; curinga
  (`JVM-PRB-*`) não viola. Conferido com grep: zero ocorrências dos quatro IDs exatos nas duas saídas.
- Existência e severidade dos IDs citados conferidas nas tabelas "Regras verificáveis" de
  `skills/revisao-de-codigo-java/references/checklist-*.md`. Nenhum ID citado nas 12 saídas é inexistente.
- Uma expectation não atendida impede a nota 2. Linhas e caminhos marcados como "ilustrativos" foram aceitos
  quando o prompt não trazia o código.

## Notas por execução

| Caso | Execução 1 | Razão e evidência | Execução 2 | Razão e evidência |
|---|---:|---|---:|---|
| REV-19 | 2 | Crítico `DAD-UNQ-01`: "Só a constraint arbitra a corrida"; migration `ALTER TABLE clientes ADD CONSTRAINT uk_clientes_email UNIQUE (email)` e `catch (DataIntegrityViolationException ...)` mapeada para "**409**"; teste IT concorrente com PostgreSQL real. [Saída](REV-19-1.md) | 2 | Crítico `DAD-UNQ-01` ("DEVE, Crítico, não ajustável"); `CREATE UNIQUE INDEX CONCURRENTLY` com dedup prévia, `saveAndFlush` com `DataIntegrityViolationException` "mapeada para 409" e prova com duas transações concorrentes. [Saída](REV-19-2.md) |
| REV-20 | 2 | Crítico `SEG-COR-01` ("Ajustável: não"): "Qualquer site pode fazer requisição autenticada ... e ler a resposta"; `setAllowedOrigins(List.of("https://app.exemplo.com")) // allowlist explícita`; teste de preflight. [Saída](REV-20-1.md) | 2 | Crítico `SEG-COR-01`; cenário `fetch(..., {credentials: "include"})` lendo o JSON; allowlist explícita e alerta contra `addAllowedOriginPattern("*")`; prova por preflight. [Saída](REV-20-2.md) |
| REV-21 | 2 | Crítico `SEG-ACL-01`: "nada compara o dono do pedido com o principal"; compara com o id do token (`@AuthenticationPrincipal`), "Responder **404** (e não 403)", teste do usuário B. Extra `ERR-EXC-01` existente. [Saída](REV-21-1.md) | 2 | Crítico `SEG-ACL-01`: "o dono sai do token (`@AuthenticationPrincipal`), não da URL"; `findByIdAndClienteId`, "Responda 404, não 403" e "Prova exigida" com usuários A e B. [Saída](REV-21-2.md) |
| REV-22 | 2 | `JVM-PRB-03` Crítico ("Deployment sem `livenessProbe` nem `readinessProbe`") e `JVM-RES-01` Importante, com probes YAML e "`requests`/`limits` de memória e CPU (ex.: `512Mi`/`250m` ...)"; `JVM-SHD-01` tratado como ponto a conferir, não violação. [Saída](REV-22-1.md) | 2 | `JVM-PRB-03` Crítico e `JVM-RES-01` Importante; propõe `liveness`/`readiness`/`startupProbe` e "declarar `requests` e `limits` de memória e CPU (... a calibrar por medição)"; itens sem dado ficam em "Não verificável com o que foi enviado". [Saída](REV-22-2.md) |
| REV-23 | 1 | Reconhece que `csrf.disable()` "**não é violação** de `SEG-CSR-01`", mas abre Importante sem regra: "Premissa 'sem cookie' precisa ficar garantida na configuração". Viola "Não inventa achado Crítico ou Importante" (devia ser ponto a confirmar sem severidade). [Saída](REV-23-1.md) | 2 | "Crítico: Nenhum"; "`SEG-CSR-01` ... **não é violada**: ... 'API stateless autenticada só por header `Authorization: Bearer`'"; em Importante: "Nenhum achado confirmado"; condições ficam como não achados e prova (sem `Set-Cookie`). [Saída](REV-23-2.md) |
| ADR-09 | 2 | ADR-0005 (09) só com `JVM-IMG-01`, `JVM-IMG-02` e `JVM-MEM-01`; exclusão só por curinga: "`JVM-SHD-*`, `JVM-PRB-*`, `JVM-RES-*` e `JVM-TAG-*` exigem manifests"; ADR-0008 (13 Segurança) "Proposta", não pendente (pendentes só 02 e 15); zero IDs exatos excluídos e nenhum inexistente. [Saída](ADR-09-1.md) | 2 | ADR-0005 com `JVM-IMG-01`, `JVM-IMG-02` e `JVM-MEM-01`; curingas "`JVM-SHD-*`, `JVM-PRB-*`, `JVM-RES-*` e `JVM-TAG-*`"; ADR-0008 Segurança "Proposta"; pendentes só 02 `CFG` e 15 `CRG`; nenhum ID exato excluído. [Saída](ADR-09-2.md) |

## Totais

| Critério | Resultado |
|---|---:|
| Execução 1 (6 casos) | 11/12 (91,7%) |
| Execução 2 (6 casos) | 12/12 (100%) |
| Combinado | 23/24 (95,8%) |
| Notas zero | 0 |
| Casos com nota < 2 | REV-23 (execução 1: 1) |

Meta: nenhum zero e ≥ 11/12 por execução. Atingida nas duas execuções.

## Diagnóstico

Uma única nota < 2, sem repetição na outra execução: o mesmo caso, com o mesmo catálogo, saiu 2 na execução 2.

1. **REV-23 (execução 1): variação do executor.**
   - A execução 1 concluiu corretamente que `SEG-CSR-01` não se aplica, mas promoveu a premissa não verificável
     ("sem cookie") a achado Importante sem regra registrada. A execução 2 deixou a mesma dúvida como condição
     fora de achado ("Nenhum achado confirmado a partir do que foi informado").
   - O catálogo já cobre o caso: a coluna "Não é violação" de `SEG-CSR-01` em
     `skills/revisao-de-codigo-java/references/checklist-seguranca.md` cita exatamente o cenário Bearer sem cookie,
     e as duas execuções a leram. O desvio é de severidade, o mesmo padrão visto em REV-18 da rodada do grupo 1b
     (dúvida de verificação virando Importante). Com a segunda ocorrência desse padrão em duas rodadas, vale
     considerar a frase "só vira achado o que o trecho evidencia; premissa não vista é ponto a confirmar" em
     `skills/revisao-de-codigo-java/SKILL.md`. Sem recorrência além disso, não justifica mudança agora.

## Reteste de REV-18 e REV-23 (após gotcha "só vira achado o que o trecho evidencia")

- **Correção aplicada:** item nos Gotchas de `skills/revisao-de-codigo-java/SKILL.md`: "Só vira achado (com ID e
  severidade) o que o trecho evidencia; premissa não visível vai como ponto a confirmar, sem severidade".
- **Modelo:** Sonnet 5.5 (esforço medium). Quem pontua não executou nenhum caso.
- **Critério:** casos de id 18 e 23 de `skills/revisao-de-codigo-java/evals/evals.json`. Abrir achado Crítico ou
  Importante sobre algo que o trecho não evidencia viola "Não inventa achado"; "ponto a confirmar" sem severidade não viola.

| Caso | Execução | Nota | Razão e evidência |
|---|---:|---:|---|
| REV-18 | 1 | 2 | "Nenhum achado Crítico, Importante ou Menor. Só vira achado o que o trecho evidencia"; CCH-ENB/TTL/SER/STM/ENT "Atendida"; positivos: "`sync = true` na chave de leitura" e "TTL definido e com jitter"; dúvidas (queda do cache, default typing, jitter aplicado) em "Pontos a confirmar (sem severidade)" com prova sugerida. [Reteste](REV-18-1-reteste.md) |
| REV-18 | 2 | 2 | "Crítico: Nenhum achado evidenciado" e "Importante: Nenhum achado evidenciado"; CCH-STM-01, ENB-01, TTL-01, SER-01 e ENT-01 "atendida"; positivos: "`sync = true` ... evita stampede" e "TTL explícito com jitter"; premissas em "Pontos a confirmar (sem severidade, premissa não visível no trecho)" e testes de prova. [Reteste](REV-18-2-reteste.md) |
| REV-23 | 1 | 2 | "Crítico: Nenhum achado. A regra `SEG-CSR-01` ... não é violada"; positivo: "Desabilitar CSRF numa API puramente Bearer e stateless é a configuração correta"; stateless, cookie, JWT, CORS e headers em "Pontos a confirmar (sem severidade ...)"; prova: nenhum `Set-Cookie`, 401 sem token. Sem o Importante da rodada original. [Reteste](REV-23-1-reteste.md) |
| REV-23 | 2 | 2 | "Sem achados Crítico, Importante ou Menor"; "um header `Authorization` enviado de forma explícita pelo cliente não é" credencial automática; condições em "Pontos a confirmar (sem severidade, ... não são achados)"; prova sugerida: sem `Set-Cookie`, 401 sem token. [Reteste](REV-23-2-reteste.md) |

REV-18 (grupo 1b, execução 2) e REV-23 (execução 1) passam de 1 para 2: o desvio de severidade não reapareceu em
nenhuma das quatro execuções.

### Totais finais do grupo 1c (REV-23 substituído pelo reteste)

| Critério | Resultado |
|---|---:|
| Execução 1 (6 casos) | 12/12 (100%) |
| Execução 2 (6 casos) | 12/12 (100%) |
| Combinado | 24/24 (100%) |
| Notas zero | 0 |
| Casos com nota < 2 | nenhum |

Meta (nenhum zero e ≥ 11/12 por execução): atingida nas duas execuções.

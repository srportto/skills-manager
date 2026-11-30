# Checklist 16 — Carga e performance (ensaio, percentis, limites de entrada, baseline)

Leia este arquivo ao revisar relatório ou plano de ensaio de carga, gerador de carga, teste de limite de entrada (`@Size`, corpo, página) e PR em caminho quente com impacto de desempenho: modelo aberto, medição por percentis, aceite pelo SLO e prova no limite.

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md).

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `CRG-GER-01` | Concluir capacidade a partir de gerador em loop fechado | NÃO DEVERIA | Importante | não | Laço que só envia após a resposta; número fixo de usuários virtuais sem taxa-alvo, usado para afirmar capacidade | Loop fechado usado só como smoke test ou para provar invariante, sem conclusão de capacidade | `CheckoutSobCargaSimulationCargaIT` |
| `CRG-PCT-01` | Resultado de carga com histograma e contagens por desfecho | DEVERIA | Importante | não | Relatório só com média ou só com req/s; sem p95/p99/máximo; sem contagem de rejeitadas | Ensaio de invariante sem medição de latência | Relatório do `-Pcarga` com percentis e contagens |
| `CRG-WRM-01` | Aquecimento excluído da medição | DEVERIA | Importante | sim | Medição desde o primeiro segundo; plano sem fase de aquecimento descartada | Medida de cold start explícita (é o objetivo do ensaio) | Fase de aquecimento descartada no relatório |
| `CRG-SLO-01` | Critério de aceite derivado do SLO; número de laboratório não vira SLO | DEVERIA | Importante | sim | Ensaio sem critério de aceite ou sem SLO; número de laptop publicado como capacidade de produção | Ensaio exploratório marcado como tal | Plano de ensaio com SLO e ambiente declarados |
| `CRG-PER-01` | Ensaio de serviço exposto cobre pico acima da capacidade com retorno e resistência | DEVERIA | Importante | sim | Plano com só fase constante abaixo da capacidade; pico sem fase de retorno | Job batch sem tráfego externo | Fases do plano: baseline, pico, retorno, soak |
| `CRG-BND-01` | Limite de entrada provado no limite e no limite + 1 | DEVERIA | Importante | não | `@Size(max)`, limite de corpo ou de página no diff sem teste com N e N + 1 | Limite herdado de framework e testado no próprio framework | Teste com N e N + 1 itens e o status esperado (2xx e 422 ou 413) |
| `CRG-REG-01` | Mudança em caminho quente comparada a baseline versionado com tolerância | RECOMENDADO | Menor; Importante quando há SLO de latência | sim | PR em caminho quente sem comparação de percentis com baseline | Projeto sem baseline ainda, com a pendência registrada | Comparação de p99 com tolerância declarada |

## Onde está o mecanismo

- Perfis, modelo aberto, aquecimento, histograma, aceite pelo SLO, limite no limite e regressão (todas as regras `CRG-*`): [carga-performance](../../testes-sistemas-java/references/carga-performance.md).
- Gerador de taxa oferecida e perfil `-Pcarga` (`CRG-GER-01`, `CRG-PCT-01`): [integracao-carga](../../testes-sistemas-java/references/integracao-carga.md).
- SLO e capacidade (`CRG-SLO-01`): [capacidade-slos](../../design-system-architecture/references/capacidade-slos.md).
- Onde pôr o limite de entrada e qual valor (`CRG-BND-01`): [abuso-recursos-quotas](../../seguranca-aplicacao-java/references/abuso-recursos-quotas.md).
- Visão geral e tabela de decisão: [testes-sistemas-java](../../testes-sistemas-java/SKILL.md).

## Exemplos

- ❌ Relatório "latência média 80 ms, 1.200 req/s" (`CRG-PCT-01`): falta p95/p99/máximo e a contagem de rejeitadas. ✅ Percentis por fase e oferecidas/aceitas/rejeitadas/concluídas.
- ❌ `@Size(max = 100)` na lista e teste só com 3 itens (`CRG-BND-01`). ✅ Um teste com 100 itens (2xx) e outro com 101 (422).
- ✅ Loop fechado de 10 requisições como smoke test pós-deploy, sem concluir capacidade: não é `CRG-GER-01`.

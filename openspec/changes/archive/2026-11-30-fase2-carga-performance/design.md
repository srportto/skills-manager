## Context

Fase 2, change 2: lacuna `CRG`. Conteúdo existente:
- `testes-sistemas-java/references/integracao-carga.md`: gerador limitado por taxa oferecida, coordinated omission,
  separar fila do gerador e do alvo, registrar oferecida/aceita/rejeitada/concluída/percentis/máximo ativo/
  recuperação; "número de laboratório prova invariante, não SLO"; exemplo `CheckoutSobCargaSimulationCargaIT`
  (fases baseline, pico, retorno) no perfil `-Pcarga`.
- `testes-sistemas-java/SKILL.md` Gotchas: loop fechado causa coordinated omission.
- `design-system-architecture/references/capacidade-slos.md`: fórmulas, SLI/SLO, drenagem pós-pico.
- `seguranca-aplicacao-java/references/abuso-recursos-quotas.md`: limites de corpo, página, consulta.

Falta: aquecimento, histograma, soak, estresse até a quebra, critério de aceite pelo SLO, prova do limite de
entrada no limite + 1, regressão contra baseline.

## Goals / Non-Goals

**Goals:**
- Método de ensaio cobrável em code review, sem impor ferramenta.
- 7 regras `CRG`; ADR 15 deixa de ser pendente.

**Non-Goals:**
- Ferramenta obrigatória (Gatling, k6, JMeter): a reference compara e aceita qualquer gerador de modelo aberto.
- Profiling (JFR, async-profiler) além de citar como evidência de diagnóstico.
- Exemplo executável novo: as provas usam `CheckoutSobCargaSimulationCargaIT` e comandos.

## Decisions

### D1 — Reference nova em `testes-sistemas-java`, não skill nova
O mapa das ADRs já declara `testes-sistemas-java` dona de `CRG`, e o gerador e o perfil `-Pcarga` já vivem lá. Uma
reference `carga-performance.md` (método) complementa `integracao-carga.md` (infra de teste com serviços reais),
que passa a apontar para ela na parte de carga.
- *Alternativa:* skill `carga-performance-java` — descartada: duplicaria o gerador e o perfil `-Pcarga`, e o
  catálogo já tem 25 skills; o assunto cabe numa reference.

Conteúdo de `carga-performance.md`:
| Seção | Conteúdo |
|---|---|
| Perfis de ensaio | baseline, pico acima da capacidade + retorno, resistência (soak: horas, vazamento de memória/conexão), estresse até a quebra (achar o joelho) |
| Modelo aberto | taxa oferecida, nunca loop fechado para concluir capacidade (cita `CRG-GER-01`) |
| Aquecimento | JIT, pools, caches: fase descartada antes de medir (`CRG-WRM-01`) |
| Medição | histograma (HdrHistogram ou o do gerador), p50/p95/p99/máximo, contagens por desfecho, máximo ativo, uso de pool (`CRG-PCT-01`) |
| Critério de aceite | derivado do SLO e da capacidade de `design-system-architecture`; ambiente e dados representativos ou a limitação declarada (`CRG-SLO-01`) |
| Limites de entrada | corpo, itens por lista/lote, página: teste no limite e no limite + 1 com o status esperado (413/422) (`CRG-BND-01`); controles em `seguranca-aplicacao-java` |
| Regressão | baseline versionado, mesma máquina/perfil, tolerância declarada (ex.: p99 +10%), em PR de caminho quente (`CRG-REG-01`) |
| Ferramentas | gerador Java do catálogo, Gatling, k6, JMeter: só modelo aberto; o que registrar no relatório |

### D2 — Registro `CRG`

| ID | Regra | Sev. | Ajust. | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|
| `CRG-GER-01` | Concluir capacidade com gerador em loop fechado | Importante | não | laço que só envia após a resposta; número fixo de usuários virtuais sem taxa-alvo | Loop fechado usado só para smoke ou para provar invariante, sem conclusão de capacidade | `CheckoutSobCargaSimulationCargaIT` |
| `CRG-PCT-01` | Resultado com histograma e contagens por desfecho | Importante | não | relatório só com média ou só com req/s; sem rejeitadas | Ensaio de invariante sem medição de latência | Relatório do `-Pcarga` com percentis |
| `CRG-WRM-01` | Aquecimento excluído da medição | Importante | sim | medição desde o primeiro segundo; sem fase de aquecimento | Medida de cold start explícita (é o objetivo) | Fase "aquecimento" descartada no relatório |
| `CRG-SLO-01` | Aceite pelo SLO; laboratório não vira SLO | Importante | sim | critério de aceite sem SLO; número de laptop publicado como capacidade de produção | Ensaio exploratório marcado como tal | Plano de ensaio com SLO e ambiente |
| `CRG-PER-01` | Pico acima da capacidade com retorno, e resistência | Importante | sim | só fase constante abaixo da capacidade | Job batch sem tráfego externo | Fases do plano (baseline, pico, retorno, soak) |
| `CRG-BND-01` | Limite de entrada provado no limite e no limite + 1 | Importante | não | `@Size(max)`/limite de corpo/página sem teste nos dois valores | Limite herdado de framework testado no próprio framework | Teste com N e N + 1 itens e o status esperado |
| `CRG-REG-01` | Caminho quente comparado a baseline | Menor; Importante com SLO de latência | sim | PR em caminho quente sem comparação | Projeto sem baseline ainda, com pendência registrada | Comparação de percentis com tolerância |

Justificativas: `CRG-GER-01` e `CRG-PCT-01` são `não` porque concluir capacidade com coordinated omission ou só por
média gera decisão errada de dimensionamento (risco de queda). `CRG-BND-01` é `não` porque limite não provado é
vetor de abuso (custo sem teto).

### D3 — Filtro e roteamento
`deteccao-stack.md`: `CRG-*` exige serviço exposto; `CRG-REG-*` exige módulo/perfil de carga versionado.
`java-revisor` e `arquiteto-sistemas` apontam `checklist-carga.md`. `testes-sistemas-java/SKILL.md` ganha a
reference no guia e a linha na tabela de decisão (carga → `carga-performance.md`).

## Risks / Trade-offs

- [Regras de carga cobradas em PR comum] → filtro "serviço exposto" e "Não é violação" (smoke, batch); `CRG-REG-01`
  é Menor por padrão.
- [Conteúdo genérico demais] → exemplos concretos com o gerador do catálogo e o que registrar.
- [Sobreposição com `RES-LIM-01`/`TST-EVD-02`] → `CRG` mede desempenho e limites sob carga; resiliência prova
  proteção; a reference linka, não repete.

## Migration Plan

1. `RegrasVerificaveisTest` com os 7 IDs — RED.
2. Reference e checklist — GREEN.
3. Roteamento, filtro, citações; evals; `verify`; commits; `/exj:av` em Sonnet 5.5 medium.
4. Rollback: reverter os commits.

## Open Questions

- Nenhuma.

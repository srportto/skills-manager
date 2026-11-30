## Why

Com `CFG` resolvido, a ADR 15 Carga e performance (`CRG`) é a pendência do catálogo que se aplica a todo serviço
exposto (web ou consumidor). `testes-sistemas-java` já ensina o gerador de taxa oferecida, a coordinated omission e
o perfil `-Pcarga`, e `design-system-architecture` ensina capacidade e SLO, mas falta o método de ensaio que o
code review possa cobrar: perfis de carga (pico, retorno, resistência), aquecimento da JVM, percentis em vez de
média, critério de aceite derivado do SLO, limites de entrada provados no limite e regressão contra baseline.
Esta é a segunda change da fase 2.

## What Changes

- **Reference nova `testes-sistemas-java/references/carga-performance.md`**: plano de ensaio (perfis baseline,
  pico acima da capacidade com retorno, resistência/soak, estresse até a quebra), modelo aberto, aquecimento
  excluído da medição, histograma de latência (HdrHistogram ou equivalente) com p50/p95/p99/máximo, critério de
  aceite ligado ao SLO, limites de entrada testados no limite e no limite + 1, regressão de performance com
  baseline versionado e tolerância. Linkada no `SKILL.md` com "quando ler"; `integracao-carga.md` aponta para ela.
- **7 regras verificáveis `CRG`** em `revisao-de-codigo-java/references/checklist-carga.md`.
- **`adr-padroes-java`**: ADR 15 deixa de ser pendente; filtro por tecnologia das áreas `CRG`.
- **Agents**: `java-revisor` e `arquiteto-sistemas` apontam o checklist novo.
- **Validação**: `RegrasVerificaveisTest` exige os 7 IDs `CRG`.

## Capabilities

### New Capabilities
- `carga-performance`: método de ensaio de carga e performance, regras `CRG` e o vínculo com SLO e limites de
  entrada.

### Modified Capabilities
<!-- Nenhuma. -->

## Impact

- **Skills**: `testes-sistemas-java` (reference nova, `SKILL.md`, `integracao-carga.md`), `revisao-de-codigo-java`
  (checklist novo, `SKILL.md`), `adr-padroes-java` (`deteccao-stack.md`), citações em `design-system-architecture`
  (`capacidade-slos.md`) e `seguranca-aplicacao-java` (`abuso-recursos-quotas.md`) se ensinarem a regra.
- **Agents**: `java-revisor`, `arquiteto-sistemas` (roteamento).
- **Exemplos**: nenhum código novo; as provas apontam `CheckoutSobCargaSimulationCargaIT` e comandos.
- **Validação**: `RegrasVerificaveisTest`.
- **Evals**: `testes-sistemas-java`, `revisao-de-codigo-java`, `adr-padroes-java`; `/exj:av` em Sonnet 5.5 medium.
- **Fora do escopo**: ferramenta de carga específica (Gatling, k6, JMeter) como obrigatória; `CUS`, SNS,
  DynamoDB, AWS de rede; profiling de JVM (JFR, async-profiler) além de citar como evidência.

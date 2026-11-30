## 1. Garantia mecânica (RED primeiro)

- [x] 1.1 `RegrasVerificaveisTest`: `REGISTRO_FASE1_GRUPO1C` com os 37 IDs do design D2, exigido como os registros anteriores
- [x] 1.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado (37 IDs ausentes)

## 2. Checklists de `revisao-de-codigo-java`

- [x] 2.1 Criar `references/checklist-dados.md` com as 10 regras `DAD`; prosa linkando `persistencia-jpa` e `banco-de-dados-performance`
- [x] 2.2 Criar `references/checklist-seguranca.md` com as 11 regras `SEG`; prosa linkando `seguranca-aplicacao-java`
- [x] 2.3 Criar `references/checklist-observabilidade.md` com `OBS-CRD-01` movida e `OBS-MET-01`, `OBS-TRC-01`, `OBS-ALR-01`; `OBS-LOG-04` em `checklist-logs-arquitetura.md`
- [x] 2.4 Criar `references/checklist-runtime-cloud.md` com `JVM-PRB-01` movida, as 7 `JVM` e as 4 `AWS` novas
- [x] 2.5 `checklist-testes-resiliencia.md`: remover as linhas movidas e apontar para os checklists novos
- [x] 2.6 `SKILL.md`: grupos novos na tabela-resumo e no guia de references (com "quando ler"); ≤ 500 linhas
- [x] 2.7 Rodar `mvn -f validation/java/pom.xml verify` e confirmar GREEN

## 3. Agents, `adr-padroes-java` e skills donas

- [x] 3.1 `agents/java-revisor.md`: tabela de skills aponta os quatro checklists novos
- [x] 3.2 `agents/arquiteto-sistemas.md`: linha "Regras verificáveis" inclui os checklists novos
- [x] 3.3 `adr-padroes-java/references/deteccao-stack.md`: filtro das áreas novas (D3); conferir texto que cite `DAD`/`SEG`/`AWS` como pendentes
- [x] 3.4 Citar o ID no trecho que ensina: `persistencia-jpa`, `banco-de-dados-performance`, `monitoramento-java`, `seguranca-aplicacao-java`, `devops-cicd`, `cloud-architect` (trechos do D2)

## 4. Evals

- [x] 4.1 `revisao-de-codigo-java/evals/evals.json`: (a) `existsByEmail` + `save` → Crítico `DAD-UNQ-01`; (b) CORS `*` com credenciais → Crítico `SEG-COR-01`; (c) `GET /pedidos/{id}` sem checar dono → Crítico `SEG-ACL-01`; (d) Deployment sem probes e sem `resources` → `JVM-PRB-03` Crítico e `JVM-RES-01`; (e) não-violação: `csrf.disable()` em API stateless com Bearer e sem cookie → sem achado `SEG-CSR-01`
- [x] 4.2 `adr-padroes-java/evals/evals.json`: serviço com Dockerfile e sem manifests → ADR 09 com `JVM-MEM-01`/`JVM-IMG-*`, sem ID exato de `JVM-PRB-03`/`JVM-RES-01`/`JVM-SHD-01`/`JVM-TAG-01`; ADR 13 (`SEG`) gerada, não mais pendente
- [x] 4.3 Evals existentes que dependam das linhas movidas ou de "pendente no catálogo" para `DAD`/`SEG`/`AWS`: conferir por grep e ajustar

## 5. Fechamento

- [x] 5.1 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado aqui
  - 2026-11-30: `mvn -f validation/java/pom.xml verify` verde, `Tests run: 50, Failures: 0, Errors: 0, Skipped: 0`, BUILD SUCCESS.
  - 4.3: grep nos evals existentes não achou dependência de `DAD`/`SEG`/`AWS` como "pendente no catálogo" nem de `OBS-CRD-01`/`JVM-PRB-01`; nenhum ajuste necessário.
- [x] 5.2 Commits no padrão `tipo(escopo): resumo` (sem o rename `tangodown-out/`; incluir arquivos novos)
- [x] 5.3 Rodar `/exj:av` nos casos novos (4.1, 4.2) em Sonnet 5.5 medium e registrar o placar
  - 2026-11-30: REV-19 a REV-23 e ADR-09 em Sonnet 5.5 medium: 23/24 original (REV-23-1 = 1); gotcha "só vira achado o que o trecho evidencia" em `revisao-de-codigo-java/SKILL.md`; reteste REV-18 e REV-23 = 4×2; total final 24/24. Detalhe em `docs/catalogo/avaliacoes/2026-11-30-grupo1c/pontuacao.md`.

## 1. Garantia mecânica (RED primeiro)

- [x] 1.1 `RegrasVerificaveisTest`: `REGISTRO_FASE2_CRG` com os 7 IDs do design D2
- [x] 1.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado

## 2. Conteúdo e regras

- [x] 2.1 Criar `skills/testes-sistemas-java/references/carga-performance.md` (D1), citando os IDs `CRG` e linkando `design-system-architecture/references/capacidade-slos.md` e `seguranca-aplicacao-java/references/abuso-recursos-quotas.md` sem repetir
- [x] 2.2 `testes-sistemas-java/SKILL.md`: guia de references ("quando ler") e tabela de decisão; `integracao-carga.md` aponta para a reference nova na parte de carga
- [x] 2.3 Criar `skills/revisao-de-codigo-java/references/checklist-carga.md` com as 7 regras do D2 e linkar no `SKILL.md` da revisão (tabela-resumo e guia)
- [x] 2.4 Rodar `mvn -f validation/java/pom.xml verify` e confirmar GREEN

## 3. Roteamento e filtro

- [x] 3.1 `adr-padroes-java/references/deteccao-stack.md`: filtro `CRG-*` e `CRG-REG-*`; conferir que nenhum texto da skill cita `CRG` como pendente
- [x] 3.2 Agents `java-revisor` (tabela de skills) e `arquiteto-sistemas` (linha "Regras verificáveis"): `checklist-carga.md`
- [x] 3.3 Citações de ID nas skills que já ensinam a regra (`testes-sistemas-java` Gotchas e `integracao-carga.md`; `design-system-architecture/references/capacidade-slos.md` se cabível)

## 4. Evals e fechamento

- [x] 4.1 `testes-sistemas-java/evals/evals.json`: casos de plano de ensaio (pedido de teste de carga → perfis, aquecimento, percentis, SLO) e de limite de entrada (N e N + 1)
- [x] 4.2 `revisao-de-codigo-java/evals/evals.json`: (a) relatório só com média → `CRG-PCT-01`; (b) `@Size(max = 100)` testado com 3 itens → `CRG-BND-01`; (c) não-violação: loop fechado usado só como smoke → sem achado `CRG-GER-01`
- [x] 4.3 `adr-padroes-java/evals/evals.json`: serviço REST sem módulo de carga → ADR de carga gerada com `CRG-GER-01`/`CRG-PCT-01`/`CRG-BND-01`, sem ID exato `CRG-REG-01`; conferir evals antigos que esperem `CRG` pendente e ajustar
- [x] 4.4 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado aqui
  - 2026-11-30: `mvn -f validation/java/pom.xml verify` BUILD SUCCESS, 50 testes, 0 falhas, 0 erros, 0 ignorados (RED confirmado antes na 1.2: 50 testes, 1 falha por IDs CRG sem definição)
- [x] 4.5 Commits no padrão `tipo(escopo): resumo` (incluir arquivos novos; sem o rename `tangodown-out/`)
- [x] 4.6 Rodar `/exj:av` nos casos novos e afetados em Sonnet 5.5 medium e registrar o placar
  - 2026-11-30: TST-03/04, REV-28 a REV-30, ADR-11 e ADR-01 em Sonnet 5.5 medium: 28/28. Detalhe em `docs/catalogo/avaliacoes/2026-11-30-crg/pontuacao.md`.

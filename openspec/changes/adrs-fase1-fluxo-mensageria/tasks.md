## 1. Garantia mecânica (RED primeiro)

- [x] 1.1 `RegrasVerificaveisTest`: `REGISTRO_FASE1_GRUPO1B` com os 24 IDs do design D2, exigido como os registros anteriores
- [x] 1.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado (24 IDs ausentes)

## 2. Checklists de `revisao-de-codigo-java`

- [x] 2.1 Criar `references/checklist-mensageria.md` (frase "Leia este arquivo quando…", tabela "Regras verificáveis") com as linhas movidas `MSG-ACK-01`, `MSG-SQS-01`, `MSG-VOO-01`, `ERR-MSG-01` e as novas `MSG-*` do D2; prosa curta linkando `mensageria-sqs-kafka`
- [x] 2.2 Criar `references/checklist-cache.md` com `CCH-FAL-01` movida e as novas `CCH-*`; prosa linkando `spring-data-redis`
- [x] 2.3 `references/checklist-testes-resiliencia.md`: remover as linhas movidas, adicionar `RES-*` e `CON-*` novas na tabela e apontar para os checklists novos
- [x] 2.4 `SKILL.md`: grupo 8.1 dividido em resiliência/concorrência, mensageria e cache na tabela-resumo; guia de references com os dois arquivos novos; ≤ 500 linhas
- [x] 2.5 Rodar `mvn -f validation/java/pom.xml verify` e confirmar GREEN

## 3. Agents, `adr-padroes-java` e skills donas

- [x] 3.1 `agents/java-revisor.md`: tabela de skills e bloco "Mensageria" apontam `checklist-mensageria.md`; cache aponta `checklist-cache.md`
- [x] 3.2 `agents/arquiteto-sistemas.md`: linha "Regras verificáveis" inclui os dois checklists novos
- [x] 3.3 `adr-padroes-java/references/deteccao-stack.md`: filtro das áreas novas (D3)
- [x] 3.4 Citar o ID no trecho que ensina: `mensageria-sqs-kafka` (Gotchas, `kafka-produtor-consumidor.md`, `controle-consumo-java.md`, `idempotencia-outbox-replay-java.md`), `resiliencia-controle-fluxo-java` (Cancelamento e liberação, tabela de mecanismos, `timeouts-retries-java.md`, `isolamento-degradacao-java.md`, `backpressure-java.md`), `spring-data-redis` (Gotchas, `rate-limiting.md`), `java-moderno` (`virtual-threads.md`)

## 4. Evals

- [x] 4.1 `revisao-de-codigo-java/evals/evals.json`: (a) auto-commit com executor → Crítico `MSG-KAF-01`; (b) `send` após commit → Crítico `MSG-OUT-01`; (c) saldo de `@Cacheable` para autorizar → Crítico `CCH-SRC-01`; (d) `System.currentTimeMillis` em deadline + `catch (InterruptedException)` vazio → `RES-DLN-01` e `RES-INT-01`; (e) não-violação: `@Cacheable(sync = true)` com TTL e jitter em DTO → sem achado `CCH-*`
- [x] 4.2 `adr-padroes-java/evals/evals.json`: serviço MVC sem Reactor e sem Redis → ADR 07 sem `RES-EVL-*`/`RES-QTA-*`, ADR 06 "não aplicável"
- [x] 4.3 Evals existentes que dependam das linhas movidas: conferir por grep e ajustar só se necessário

## 5. Fechamento

- [x] 5.1 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado aqui
  - 2026-11-30: `Tests run: 50, Failures: 0, Errors: 0, Skipped: 0` — BUILD SUCCESS. RED anterior: 24 IDs do grupo 1b sem definição; `PadraoAnthropicTest` acusou os checklists novos sem 'quando ler' até a 2.4.
  - 4.3: nenhum eval referencia as linhas movidas; sem ajuste.
- [x] 5.2 Commits no padrão `tipo(escopo): resumo` (sem o rename `tangodown-out/` do usuário)
- [x] 5.3 Rodar `/exj:av` nos casos novos (4.1, 4.2) em Sonnet 5.5 medium e registrar o placar
  - 2026-11-30: REV-14 a REV-18 e ADR-08, 2 execuções em Sonnet 5.5 medium: 12/12 e 11/12 (23/24, 95,8%), sem zeros. Nota 1 só em REV-18-2 (achados inventados sobre configuração não exibida; variação do executor). Detalhe em `docs/catalogo/avaliacoes/2026-11-30-grupo1b/pontuacao.md`.

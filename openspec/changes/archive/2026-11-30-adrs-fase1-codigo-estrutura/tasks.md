## 1. Garantia mecânica (RED primeiro)

- [x] 1.1 `RegrasVerificaveisTest`: adicionar `REGISTRO_FASE1_GRUPO1` com os 20 IDs do design D3 e exigir sua definição (mesma mensagem do registro inicial)
- [x] 1.2 `RegrasVerificaveisTest`: novo teste que falha quando uma definição (linha de tabela "Regras verificáveis" fora de bloco cercado) está fora de `skills/revisao-de-codigo-java/references/` (design D1)
- [x] 1.3 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado (20 IDs ausentes; nenhuma definição fora do registro)

## 2. Regras nos checklists de `revisao-de-codigo-java`

- [x] 2.1 `references/checklist-correcao.md`: linhas `QCJ-SWT-01`, `QCJ-IMU-02`, `QCJ-PRV-01`, `QCJ-ENT-01`, `ERR-EXC-01`, `ERR-CAT-01` (com escalada a Crítico) e prosa curta com link para a skill dona
- [x] 2.2 `references/checklist-estilo.md`: linhas `QCJ-TIP-01`, `QCJ-VAR-01`, `QCJ-PAD-01`
- [x] 2.3 `references/checklist-contrato-http.md`: linhas `ERR-VAL-01`, `ERR-HTTP-03` (prova `CheckoutApplicationTest`), `EST-DTO-02`, `RES-PAG-01`
- [x] 2.4 `references/checklist-logs-arquitetura.md`: linhas `EST-TRX-01`, `EST-PRT-02`
- [x] 2.5 `references/checklist-testes-resiliencia.md`: linhas `TST-SLP-01`, `TST-INT-01`, `TST-EVD-03`, `TST-MCK-01`, `TST-ARQ-01`
- [x] 2.6 `SKILL.md` de `revisao-de-codigo-java`: tabela-resumo dos grupos cita os IDs novos; manter ≤ 500 linhas
- [x] 2.7 Rodar `mvn -f validation/java/pom.xml verify` e confirmar GREEN do `RegrasVerificaveisTest`

## 3. Skills donas e `adr-padroes-java`

- [x] 3.1 Citar o ID no trecho que ensina, sem copiar definição (design D5): `qualidade-codigo-java` (`excecoes.md`, `genericos-tipos.md`, `solid.md`), `java-moderno` (`SKILL.md` Gotchas, `records.md`, `sealed-e-switch.md`, `text-blocks-var.md`, `migracao-por-versao.md`), `padroes-de-projeto-java` (`quando-nao-aplicar.md`), `arquitetura-limpa-java` (`anti-padroes-e-gotchas.md`), `api-rest-design` (`validacao-borda.md`, `paginacao.md`, Gotchas), `testes-sistemas-java` (Gotchas, `testes-slice-spring.md`, `contratos-arquitetura.md`)
- [x] 3.2 `adr-padroes-java/references/deteccao-stack.md`: filtro das áreas novas (design D4)
- [x] 3.3 `adr-padroes-java/references/anatomia-regra.md`: "Onde a regra é definida" vira regra definitiva (checklist por assunto em `revisao-de-codigo-java`, skill dona só cita); `SKILL.md` da skill sem "hoje em" provisório

## 4. Evals

- [x] 4.1 `revisao-de-codigo-java/evals/evals.json`: casos (a) `switch` com `default` sobre `sealed` → Importante `QCJ-SWT-01`; (b) `catch (Exception)` que engole falha → Crítico `ERR-CAT-01`; (c) `@Testcontainers(disabledWithoutDocker = true)` → Crítico `TST-EVD-03`, veredicto não APROVADO; (d) não-violação: `var pedidos = new ArrayList<Pedido>()` e `catch (Exception)` no `@RestControllerAdvice` sem achado
- [x] 4.2 `adr-padroes-java/evals/evals.json`: consumidor Kafka sem web → ADR 04 com `ERR-CAT-01`/`ERR-MSG-01`, sem `ERR-VAL-01`/`ERR-HTTP-*`/`EST-DTO-*`
- [x] 4.3 Evals das skills donas citadas: ajustar só se algum caso depender do texto alterado

## 5. Fechamento

- [x] 5.1 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado (contagens) aqui
  - 2026-11-30: `Tests run: 50, Failures: 0, Errors: 0, Skipped: 0` — BUILD SUCCESS (`RegrasVerificaveisTest`: 5 testes, inclusive o novo `definicoesDevemFicarNoRegistro`). RED anterior: 20 IDs do grupo 1 sem definição.
  - 4.3: nenhum caso dos evals das skills donas depende do texto alterado (só citação de ID); sem ajuste.
- [x] 5.2 Commits no padrão `tipo(escopo): resumo` (sem incluir o rename `tangodown-out/` do usuário)
- [x] 5.3 Rodar `/exj:av` nos casos afetados (4.1, 4.2) e registrar o placar
  - 2026-11-30: REV-09 a REV-13 e ADR-07, 2 execuções. Original 22/24 (91,7%), sem zeros; ADR-07 = 1/1 (ID exato em nota de exclusão). Gotcha corrigido em `adr-padroes-java/SKILL.md`; reteste 2/2 → 24/24. Detalhe em `docs/catalogo/avaliacoes/2026-11-30/pontuacao.md`.

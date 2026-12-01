## Why

O `java-revisor` aplica um critério consistente (Crítico / Importante / Menor), mas esse critério vive espalhado
em ~12 skills e não tem forma de "contrato" que um time — ou o próprio Claude Code — cite num code review. Não
há como dizer "este PR viola a regra X da ADR Y": as regras não têm identificador, não dizem como detectar a
violação nem o que **não** é violação, e o catálogo se contradiz sobre `@Valid` (400 no checklist do revisor e
no esqueleto, 422 em `arquitetura-limpa-java`) — o próprio revisor reprovaria a convenção da skill de
arquitetura. Esta change cria a **fundação** para gerar ADRs de padrão de engenharia Java por projeto, usadas
para cobrar pontos em revisão humana ou por IA.

## What Changes

- **Anatomia de regra verificável**: toda regra cobrável ganha ID estável (`PREFIXO-AREA-NN`), nível normativo
  mapeado da severidade (Crítico → DEVE/NÃO DEVE, Importante → DEVERIA, Menor → RECOMENDADO), "como detectar
  no diff", "não é violação", "ajustável pelo projeto" (sim/não), prova e skill-fonte.
- **Skill nova `adr-padroes-java`**: template de ADR de padrão, mapa das 16 ADRs → skills donas das regras,
  geração por stack do projeto alvo (lê `pom.xml`/`build.gradle`), seção "Conformidade atual",
  `checklist-pr.md` gerado (só DEVE/NÃO DEVE) e linha proposta para o `CLAUDE.md`/`AGENTS.md` do alvo.
- **Agent `arquiteto-sistemas`** ganha a variante `padroes` (dono da geração); a variante `design` continua
  dona das ADRs de decisão arquitetural.
- **Comando `/exj:adr`** encaminha decisão arquitetural (variante `design`) × padrão de engenharia (variante
  `padroes`), continuando fino.
- **`revisao-de-codigo-java`**: os itens dos checklists recebem IDs de regra; relatório passa a citar
  `ID (ADR-NNNN)` quando houver ADR.
- **Agent `java-revisor`**: lê `docs/adr/` do projeto alvo com precedência sobre o default do catálogo, apenas
  para regras marcadas "ajustável: sim"; Crítico não ajustável nunca é rebaixado.
- **BREAKING (contrato HTTP do esqueleto)**: validação de campo (`MethodArgumentNotValidException`,
  `HandlerMethodValidationException`, `ConstraintViolationException`) passa a responder **422**; erro de
  sintaxe (JSON ilegível, header obrigatório ausente, tipo incompatível) continua **400**. Aplicado no
  esqueleto de `criar-aplicacao-java` (`ApiExceptionHandler` + teste) e alinhado em `revisao-de-codigo-java`,
  `api-rest-design`, `criar-aplicacao-java`, `arquitetura-limpa-java` e nos evals afetados.
- **Validação**: teste novo em `validation/java` garante formato e unicidade dos IDs e que todo ID citado
  (mapa de ADRs, agents, checklists) está definido numa skill.

## Capabilities

### New Capabilities
- `regras-verificaveis`: anatomia da regra cobrável, esquema de IDs, mapeamento severidade → nível normativo e
  a garantia de validação de IDs.
- `geracao-adr-padroes`: skill `adr-padroes-java`, as 16 ADRs e suas skills donas, geração por stack,
  conformidade atual, checklist de PR, variante `padroes` do `arquiteto-sistemas` e roteamento do `/exj:adr`.
- `revisao-guiada-por-adr`: `java-revisor` e `revisao-de-codigo-java` citando IDs, precedência das ADRs do
  projeto alvo e limite do que pode ser ajustado.
- `contrato-erro-validacao`: 422 para validação de campo e 400 para sintaxe, no esqueleto e nas skills.

### Modified Capabilities
<!-- openspec/specs/ está vazio: primeira change OpenSpec do repositório. -->

## Impact

- **Skills**: nova `adr-padroes-java`; alteradas `revisao-de-codigo-java`, `api-rest-design`,
  `criar-aplicacao-java` (inclui `assets/esqueleto`), `arquitetura-limpa-java`, `design-system-architecture`
  (aponta o template de padrão para a skill nova).
- **Agents**: `arquiteto-sistemas` (variante `padroes`, skills), `java-revisor` (precedência e citação de ID).
- **Comandos**: `commands/adr.md`.
- **Índices**: `README.md` (inventário, tabela de skills e `/exj:adr`) e `docs/catalogo/matriz-cobertura.md`.
- **Validação**: novo teste em `validation/java/src/test/java/br/com/srportto/catalogo/`.
- **Evals**: `evals/evals.json` das skills tocadas e da skill nova; `/exj:av` nos casos afetados.
- **Fora do escopo** (changes próprias das fases 1 e 2): conteúdo normativo completo das 16 ADRs; lacunas SNS,
  skill `dynamodb-java` (acesso só por PK/GSI, nunca `Scan`), configuração e segredos (yml, `${X:default}` em
  produção = Crítico, Parameter Store), runtime JVM em container, carga e bounds, AWS (gateway → VPC link →
  NLB, tags, ownership da fila) e redução de custo; ADRs de amostra versionadas neste repositório; edição de
  `Catalogo.AUXILIARES` (ex.: `terraform-engineer`).

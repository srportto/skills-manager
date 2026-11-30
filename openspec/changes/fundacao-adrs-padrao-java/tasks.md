## 1. Garantia mecânica dos IDs (RED primeiro)

- [x] 1.1 Criar `validation/java/src/test/java/br/com/srportto/catalogo/RegrasVerificaveisTest.java` (D9): coleta definições em tabelas "Regras verificáveis", valida formato/prefixo (lista fechada de 16), colunas na ordem `ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova`, unicidade, par severidade base → nível e `Ajustável` ∈ {sim, não}; exige definição para todo ID citado em `Catalogo.markdownDaTrilha()`, `commands/` e `README.md`; exige os 36 IDs do registro inicial (design D4)
- [x] 1.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado (36 IDs sem definição)

## 2. Registro inicial nos checklists de `revisao-de-codigo-java`

- [x] 2.1 `references/checklist-correcao.md`: tabela "Regras verificáveis" com `QCJ-OPT-01`, `ERR-CAU-01`, `QCJ-REC-01`; exemplos ❌/🚨/✅ preservados e citando o ID
- [x] 2.2 `references/checklist-contrato-http.md`: `ERR-HTTP-01` (400 sintaxe, 422 validação de campo e negócio, 500 técnico; ajustável), `ERR-HTTP-02`, `EST-DTO-01`; reescrever o exemplo ✅ do grupo 2 para 422 em validação de campo
- [x] 2.3 `references/checklist-estilo.md`: `QCJ-IMU-01`, `QCJ-STR-01`, `QCJ-NOM-01`, `QCJ-CPX-01`, `QCJ-HEU-01`, `QCJ-LSP-01`, `QCJ-DRY-01`, com escaladas condicionais na coluna Severidade
- [x] 2.4 `references/checklist-testes-resiliencia.md`: converter a tabela 8.1 para o formato de 8 colunas (`RES-FIL-01`, `RES-ESP-01`, `RES-RTY-01`, `MSG-ACK-01`, `RES-IDP-01`, `RES-FBK-01`, `CON-PRM-01`, `CCH-FAL-01`, `RES-LIM-01`, `JVM-PRB-01`, `OBS-CRD-01`) e adicionar `TST-CAS-01`, `TST-EVD-01`, `TST-EVD-02`, `MSG-SQS-01`, `ERR-MSG-01`, `MSG-VOO-01`
- [x] 2.5 `references/checklist-logs-arquitetura.md`: `OBS-LOG-01` (Crítico), `OBS-LOG-02`, `OBS-LOG-03`, `EST-CAM-01`, `EST-DEP-01`, `EST-PRT-01`
- [x] 2.6 `SKILL.md` de `revisao-de-codigo-java`: tabela-resumo passa a citar os IDs por grupo, explica a anatomia (link para `adr-padroes-java`), atualiza a linha do grupo 2 para 422/400 e o grupo 9 para Crítico em dado sensível; formato do achado `Severidade · ID (ADR-NNNN) · arquivo:linha`; manter ≤ 500 linhas
- [x] 2.7 `assets/relatorio-revisao.md`: achado individual com campo de ID e, quando houver, ADR do projeto
- [x] 2.8 Rodar `mvn -f validation/java/pom.xml verify` e confirmar GREEN do `RegrasVerificaveisTest`

## 3. `java-revisor` guiado por ADR

- [x] 3.1 `agents/java-revisor.md`: no Fluxo, passo 0 lê `docs/adr/` do alvo (índice + "Ajustes do projeto"); regra de precedência (só `Ajustável: sim`; ajuste em regra `não` é ignorado e vira achado Importante sobre a ADR); "O que verificar além do checklist base" passa a citar `MSG-SQS-01`, `ERR-MSG-01`, `MSG-ACK-01`, `MSG-VOO-01`, `TST-EVD-02` em vez de redefinir; veredicto inalterado
- [x] 3.2 `revisao-de-codigo-java/evals/evals.json`: casos (a) fila SQS sem DLQ em projeto com ADR → achado cita `MSG-SQS-01 (ADR-NNNN)`; (b) ajuste proibido de `MSG-ACK-01` → Crítico + achado Importante sobre a ADR; (c) ajuste permitido de `QCJ-NOM-01` respeitado; (d) `-DskipTests` → PENDENTE citando `TST-EVD-01`
- [x] 3.3 Rodar `mvn -f validation/java/pom.xml verify` (tabela de resolução do agent e IDs citados)

## 4. Skill `adr-padroes-java` e geração

- [x] 4.1 Criar `skills/adr-padroes-java/SKILL.md` seguindo `docs/catalogo/convencoes.md` (quando usar / não usar, entradas, decisão, passo a passo, saída, validação, gotchas, guia de references, quem aplica o quê): mapa das 16 ADRs (prefixo, skills donas, gatilho de stack — design D3), regra "nenhuma regra inventada", saída em `docs/adr/` (numeração contínua, índice, `checklist-pr.md`), conformidade como indício, linha proposta para `CLAUDE.md`/`AGENTS.md`
- [x] 4.2 `skills/adr-padroes-java/assets/adr-padrao-template.md`: seções do spec `geracao-adr-padroes` (inclui "Ajustes do projeto" e "Conformidade atual")
- [x] 4.3 `skills/adr-padroes-java/assets/checklist-pr-template.md` e `assets/indice-adr-template.md`
- [x] 4.4 `skills/adr-padroes-java/references/anatomia-regra.md`: formato da tabela, esquema de ID, severidade → nível, ajustabilidade, como escrever "Como detectar" e "Não é violação" (quando ler: ao criar ou revisar regra)
- [x] 4.5 `skills/adr-padroes-java/references/deteccao-stack.md`: dependências/arquivos → ADRs aplicáveis e regras por tecnologia (quando ler: ao decidir quais ADRs gerar)
- [x] 4.6 `skills/adr-padroes-java/evals/evals.json`: (a) projeto só Kafka → sem regras `MSG-SQS-*`; (b) sem cache → ADR 06 "não aplicável"; (c) prefixo sem regras (`CUS`) → "pendente no catálogo"; (d) alvo com `0007-*.md` → primeira gerada `0008`; (e) `checklist-pr.md` só com DEVE/NÃO DEVE; (f) indício de `QCJ-OPT-01` com `arquivo:linha` remetido ao `java-revisor`; fixture = esqueleto de `criar-aplicacao-java`; gatilhos should/should_not
- [x] 4.7 `design-system-architecture/assets/adr-template.md`: nota apontando ADR de padrão de engenharia para `adr-padroes-java`

## 5. Dono da geração e roteamento

- [x] 5.1 `agents/arquiteto-sistemas.md`: variante `padroes` na tabela de Variantes; `adr-padroes-java` e `revisao-de-codigo-java` no frontmatter `skills`; linhas na tabela de resolução; entregas e evidências da variante (ADRs, índice, checklist, indícios); fronteira: não emite veredicto (→ `java-revisor`)
- [x] 5.2 `commands/adr.md`: encaminha padrão de engenharia → variante `padroes`, decisão arquitetural → variante `design` com o template atual; continuar fino
- [x] 5.3 `README.md`: skill nova no inventário e na tabela de skills, linha do `/exj:adr` e do `arquiteto-sistemas` atualizadas
- [x] 5.4 `docs/catalogo/matriz-cobertura.md`: rastrear `adr-padroes-java`
- [x] 5.5 Rodar `mvn -f validation/java/pom.xml verify` (comandos, agents, inventário, matriz, links)

## 6. Contrato 422/400 no esqueleto (RED → GREEN)

- [x] 6.1 `assets/esqueleto/src/test/.../ApiExceptionHandlerTest.java` (e/ou teste web do esqueleto): casos novos — `@Valid` com campo ausente → 422 com lista de campos; `@RequestParam @Min(1)` = 0 → 422; JSON malformado → 400; header obrigatório ausente → 400; tipo incompatível → 400; corpo acima do limite → 413 preservado; `BusinessException` → 422 sem lista de campos
- [x] 6.2 Rodar `mvn -f skills/criar-aplicacao-java/assets/esqueleto/pom.xml verify` e registrar o RED dos casos de 422
- [x] 6.3 `ApiExceptionHandler.java`: sobrescrever `handleMethodArgumentNotValid` e `handleHandlerMethodValidationException` para 422 com campos; `@ExceptionHandler(ConstraintViolationException.class)` → 422; atualizar o Javadoc (comentários em português)
- [x] 6.4 Rodar `mvn -f skills/criar-aplicacao-java/assets/esqueleto/pom.xml verify` e registrar GREEN com `Skipped: 0`
- [x] 6.5 Conferir `examples/java` (`CheckoutApplication` e demais) por mapeamento de Bean Validation para 400; ajustar e rodar o módulo afetado se houver

## 7. Alinhamento das skills ao contrato 422/400

- [x] 7.1 `arquitetura-limpa-java/SKILL.md`: "Mapa de erros" com 422 validação de campo / 400 sintaxe; substituir a nota "D3 de 2026-08-09" por referência a `ERR-HTTP-01`
- [x] 7.2 `api-rest-design`: `SKILL.md`, `references/convencoes-rest.md` (HTTP Status Mapping), `references/validacao-borda.md`, `references/problem-details-rfc9457.md` alinhados
- [x] 7.3 `criar-aplicacao-java`: `SKILL.md` e `references/variante-rest.md` alinhados ao novo `ApiExceptionHandler`
- [x] 7.4 Evals: `api-rest-design` ganha caso com asserção 422 validação de campo / 400 JSON ilegível; revisar `criar-aplicacao-java`, `arquitetura-limpa-java` e `seguranca-aplicacao-java` por asserções de 400 em validação
- [x] 7.5 Busca de contradição: `grep` em `skills/` por Bean Validation/`@Valid` associado a 400 retorna vazio (excluindo `Catalogo.AUXILIARES`)

## 8. Verificação final

- [x] 8.1 Auditoria do `java-revisor` (modo `auditoria`) sobre o diff Java (esqueleto e `examples/java`, se tocado) com veredicto APROVADO
- [x] 8.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado (contagem de testes, `Skipped: 0`)
- [ ] 8.3 (PENDENTE: protocolo exige 2 sessões independentes + avaliador distinto, isto é, subagents — aguarda autorização) Rodar `/exj:av` nos casos afetados de `revisao-de-codigo-java`, `adr-padroes-java`, `api-rest-design`, `criar-aplicacao-java`, `arquitetura-limpa-java` e do agent `java-revisor`/`arquiteto-sistemas`; registrar em `docs/catalogo/avaliacoes/`
- [x] 8.4 Commits no padrão `tipo(escopo): resumo` em português (ex.: `feat(revisao): ids de regra verificável nos checklists`)

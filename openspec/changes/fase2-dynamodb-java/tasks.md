## 1. Garantia mecânica (RED primeiro)

- [ ] 1.1 `RegrasVerificaveisTest`: `REGISTRO_FASE2_DDB` com os 7 IDs do design D2
- [ ] 1.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado

## 2. Skill `dynamodb-java` e regras

- [ ] 2.1 Criar `skills/dynamodb-java/SKILL.md` (frontmatter no padrão das demais skills; contrato de `docs/catalogo/convencoes.md`; gotchas; guia de references com "quando ler"; quem aplica o quê; linkar `resiliencia-controle-fluxo-java` e `cloud-architect` sem repetir)
- [ ] 2.2 Criar `references/modelagem-acesso.md`, `references/consistencia-escrita.md`, `references/operacao-capacidade.md` (D1), com antes/depois em Java (Enhanced Client, SDK v2) e Terraform, citando os IDs `DAD-DDB`
- [ ] 2.3 `revisao-de-codigo-java/references/checklist-dados.md`: 7 linhas `DAD-DDB` (D2, 8 colunas) e item em "Onde está o mecanismo"; `revisao-de-codigo-java/SKILL.md` cita DynamoDB na linha de dados
- [ ] 2.4 Criar `skills/dynamodb-java/evals/evals.json` (casos de decisão + `trigger` should/should_not, no formato de `configuracao-java`)
- [ ] 2.5 Rodar `mvn -f validation/java/pom.xml verify` e corrigir inventário/anatomia até GREEN

## 3. Registro e roteamento (D3)

- [ ] 3.1 `README.md`: inventário de skills e tabela "quando usar"
- [ ] 3.2 `skills/exj/SKILL.md`: linha de roteamento para `dynamodb-java`
- [ ] 3.3 `adr-padroes-java/SKILL.md` (assunto 10 → `dynamodb-java`) e `references/deteccao-stack.md` (gatilho `aws_dynamodb_table`; filtro `DAD-DDB-*` e `DAD-*` relacional exceto `DAD-DDB-*`)
- [ ] 3.4 Agents: `java-construtor` (skill no frontmatter e tabela), `java-revisor` (tabela de skills/checklists), `arquiteto-sistemas` (registro de IDs), `especialista-banco-dados` (fronteira: DynamoDB → `dynamodb-java`)
- [ ] 3.5 `docs/catalogo/matriz-cobertura.md`: linha de dados, se houver tema correspondente

## 4. Evals e fechamento

- [ ] 4.1 `revisao-de-codigo-java/evals/evals.json` (ids 37–39): (a) `table.scan()` com filtro em memória num endpoint → Crítico `DAD-DDB-01`; (b) `batchWriteItem` com resultado descartado → Crítico `DAD-DDB-04`; (c) não-violação: listagem de tela em GSI que tolera atraso → sem achado `DAD-DDB-05`
- [ ] 4.2 `adr-padroes-java/evals/evals.json` (id 14): serviço com `software.amazon.awssdk:dynamodb` e `aws_dynamodb_table`, sem JPA/JDBC → ADR 10 com `DAD-DDB-01` e `DAD-DDB-03`, sem ID exato `DAD-NMU-01`/`DAD-MIG-01`/`DAD-POL-01`; estender o eval 1 (JPA, sem DynamoDB) para não citar `DAD-DDB` com número
- [ ] 4.3 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado aqui
- [ ] 4.4 Commits no padrão `tipo(escopo): resumo` (incluir arquivos novos; sem o rename `tangodown-out/`)
- [ ] 4.5 Rodar `/exj:av` nos casos novos e afetados (skill nova, 4.1, 4.2 e ADR-01) em Sonnet 5.5 medium e registrar o placar

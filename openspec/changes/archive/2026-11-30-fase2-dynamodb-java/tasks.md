## 1. Garantia mecânica (RED primeiro)

- [x] 1.1 `RegrasVerificaveisTest`: `REGISTRO_FASE2_DDB` com os 7 IDs do design D2
- [x] 1.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado
  - Resultado (2026-11-30): RED em `RegrasVerificaveisTest.citacoesDevemTerDefinicao`, "registro da fase 2 (DDB) sem definição" para os 7 IDs; 50 testes, 1 falha

## 2. Skill `dynamodb-java` e regras

- [x] 2.1 Criar `skills/dynamodb-java/SKILL.md` (frontmatter no padrão das demais skills; contrato de `docs/catalogo/convencoes.md`; gotchas; guia de references com "quando ler"; quem aplica o quê; linkar `resiliencia-controle-fluxo-java` e `cloud-architect` sem repetir)
- [x] 2.2 Criar `references/modelagem-acesso.md`, `references/consistencia-escrita.md`, `references/operacao-capacidade.md` (D1), com antes/depois em Java (Enhanced Client, SDK v2) e Terraform, citando os IDs `DAD-DDB`
- [x] 2.3 `revisao-de-codigo-java/references/checklist-dados.md`: 7 linhas `DAD-DDB` (D2, 8 colunas) e item em "Onde está o mecanismo"; `revisao-de-codigo-java/SKILL.md` cita DynamoDB na linha de dados
  - Desvio do D2: `DAD-DDB-02` passou de DEVE para **DEVERIA** e `DAD-DDB-05` de NÃO DEVE para **NÃO DEVERIA**. O D2 combinava esses níveis com severidade Importante, mas `RegrasVerificaveisTest.nivelDeveDerivarDaSeveridade` exige DEVE/NÃO DEVE só para Crítico. A severidade Importante da spec foi mantida; o nível não consta da spec.
- [x] 2.4 Criar `skills/dynamodb-java/evals/evals.json` (casos de decisão + `trigger` should/should_not, no formato de `configuracao-java`)
- [x] 2.5 Rodar `mvn -f validation/java/pom.xml verify` e corrigir inventário/anatomia até GREEN
  - Resultado (2026-11-30): após skill e checklist, falharam só a contagem do inventário do `README.md` (34 → 35 skills) e o nível de `DAD-DDB-02`/`DAD-DDB-05` (ver 2.3); corrigidos, GREEN com 50 testes, 0 falhas

## 3. Registro e roteamento (D3)

- [x] 3.1 `README.md`: inventário de skills e tabela "quando usar"
- [x] 3.2 `skills/exj/SKILL.md`: linha de roteamento para `dynamodb-java`
- [x] 3.3 `adr-padroes-java/SKILL.md` (assunto 10 → `dynamodb-java`) e `references/deteccao-stack.md` (gatilho `aws_dynamodb_table`; filtro `DAD-DDB-*` e `DAD-*` relacional exceto `DAD-DDB-*`)
- [x] 3.4 Agents: `java-construtor` (skill no frontmatter e tabela), `java-revisor` (tabela de skills/checklists), `arquiteto-sistemas` (registro de IDs), `especialista-banco-dados` (fronteira: DynamoDB → `dynamodb-java`)
  - `java-revisor` e `arquiteto-sistemas` também receberam `dynamodb-java` no frontmatter `skills`, com linha própria na tabela de resolução, porque nenhuma tabela de agent cita skill fora do frontmatter (mesmo critério da change SNS). No `arquiteto-sistemas` a linha de registro de IDs passou a citar `DAD-DDB-*` no checklist de dados.
- [x] 3.5 `docs/catalogo/matriz-cobertura.md`: linha de dados, se houver tema correspondente
  - Linha M4 (modelos de dados SQL/NoSQL) ganhou o link para `dynamodb-java`.

## 4. Evals e fechamento

- [x] 4.1 `revisao-de-codigo-java/evals/evals.json` (ids 37–39): (a) `table.scan()` com filtro em memória num endpoint → Crítico `DAD-DDB-01`; (b) `batchWriteItem` com resultado descartado → Crítico `DAD-DDB-04`; (c) não-violação: listagem de tela em GSI que tolera atraso → sem achado `DAD-DDB-05`
- [x] 4.2 `adr-padroes-java/evals/evals.json` (id 14): serviço com `software.amazon.awssdk:dynamodb` e `aws_dynamodb_table`, sem JPA/JDBC → ADR 10 com `DAD-DDB-01` e `DAD-DDB-03`, sem ID exato `DAD-NMU-01`/`DAD-MIG-01`/`DAD-POL-01`; estender o eval 1 (JPA, sem DynamoDB) para não citar `DAD-DDB` com número
  - Eval 1 de `adr-padroes-java` (JPA + PostgreSQL, sem DynamoDB): nova expectativa de não citar `DAD-DDB` com número (curinga permitido), cobrindo o cenário "Serviço só relacional" da spec.
- [x] 4.3 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado aqui
  - Resultado (2026-11-30): `mvn -f validation/java/pom.xml verify` verde, 50 testes, 0 falhas, BUILD SUCCESS
- [x] 4.4 Commits no padrão `tipo(escopo): resumo` (incluir arquivos novos; sem o rename `tangodown-out/`)
- [x] 4.5 Rodar `/exj:av` nos casos novos e afetados (skill nova, 4.1, 4.2 e ADR-01) em Sonnet 5.5 medium e registrar o placar
  - Resultado (2026-11-30): 40/40 (20/20 por execução), sem zeros; exemplo de `server_side_encryption` corrigido em `operacao-capacidade.md` (sem `kms_key_arn` usava a chave `aws/dynamodb`, com custo) e DDB-05 retestado: 2 e 2. Pontuação em `docs/catalogo/avaliacoes/2026-11-30-ddb/pontuacao.md`

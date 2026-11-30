## ADDED Requirements

### Requirement: Local de definição das regras
Toda regra verificável SHALL ser definida numa tabela "Regras verificáveis" de um checklist de
`revisao-de-codigo-java` (`references/checklist-*.md`). Assunto que ainda não tem checklist MUST ganhar um
arquivo `references/checklist-<assunto>.md` nessa skill antes de receber a primeira regra. A skill dona do
mecanismo MUST NOT repetir a definição: ela cita o ID ao lado do trecho que ensina a regra e o checklist linka
de volta para ela.

#### Scenario: Regra nova de assunto com checklist
- **WHEN** a regra `ERR-VAL-01` é criada
- **THEN** sua linha está na tabela "Regras verificáveis" de `checklist-contrato-http.md` e
  `api-rest-design/references/validacao-borda.md` apenas cita `ERR-VAL-01`

#### Scenario: Definição fora do registro
- **WHEN** uma skill dona contém uma linha de tabela "Regras verificáveis" que define um ID
- **THEN** `mvn -f validation/java/pom.xml verify` falha apontando o arquivo fora de
  `revisao-de-codigo-java/references/`

#### Scenario: Citação na skill dona
- **WHEN** um revisor abre `qualidade-codigo-java/references/excecoes.md`
- **THEN** encontra os IDs `ERR-CAU-01`, `ERR-EXC-01` e `ERR-CAT-01` citados junto ao ensino, sem a tabela de
  definição

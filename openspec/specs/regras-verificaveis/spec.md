# regras-verificaveis Specification

## Purpose
Anatomia das regras cobráveis em code review (pessoa ou IA): ID estável `<PREFIXO>-<AREA>-<NN>`, colunas fixas, nível normativo derivado da severidade, ajustabilidade declarada e garantia de que toda citação de ID aponta para uma definição (`RegrasVerificaveisTest`).
## Requirements
### Requirement: Identificador estável de regra
Toda regra cobrável em revisão SHALL ter um identificador no formato `<PREFIXO>-<AREA>-<NN>`, em que `PREFIXO` é
um dos 16 prefixos de assunto registrados na skill `adr-padroes-java` (`QCJ`, `CFG`, `EST`, `ERR`, `MSG`, `CCH`,
`RES`, `CON`, `JVM`, `DAD`, `AWS`, `OBS`, `SEG`, `TST`, `CRG`, `CUS`), `AREA` tem de 2 a 4 caracteres
maiúsculos ou dígitos e `NN` tem dois dígitos. Um identificador publicado MUST NOT ser reutilizado para outra
regra; regra descontinuada mantém o ID marcado como descontinuado.

#### Scenario: ID bem formado
- **WHEN** uma regra é definida com o ID `MSG-SQS-01`
- **THEN** a validação do catálogo aceita o ID, porque o prefixo `MSG` está registrado e o formato confere

#### Scenario: Prefixo desconhecido
- **WHEN** uma regra é definida com o ID `XYZ-ABC-01`
- **THEN** `mvn -f validation/java/pom.xml verify` falha apontando o arquivo e o prefixo não registrado

#### Scenario: ID duplicado
- **WHEN** duas definições de regra usam o mesmo ID
- **THEN** a validação falha listando os dois arquivos

### Requirement: Anatomia da regra verificável
Cada definição de regra SHALL ser uma linha de uma tabela "Regras verificáveis" com as colunas, nesta ordem:
`ID`, `Regra`, `Nível`, `Severidade`, `Ajustável`, `Como detectar`, `Não é violação`, `Prova`. A célula
`Como detectar` MUST descrever um sinal observável no diff, no código ou na IaC (padrão de texto, anotação,
recurso ou configuração). A célula `Não é violação` MUST conter ao menos um caso que se parece com a violação e
não é.

#### Scenario: Regra completa
- **WHEN** um revisor (humano ou IA) lê a linha de `QCJ-OPT-01`
- **THEN** encontra o sinal a procurar (`Optional.get()` sem checagem de presença), um caso que não é violação e
  a prova esperada, sem precisar abrir outra skill

#### Scenario: Coluna faltando
- **WHEN** uma tabela "Regras verificáveis" omite a coluna `Não é violação`
- **THEN** a validação do catálogo falha apontando o arquivo da tabela

### Requirement: Nível normativo derivado da severidade
O `Nível` de uma regra SHALL ser derivado da severidade base: Crítico → `DEVE` ou `NÃO DEVE`; Importante →
`DEVERIA` ou `NÃO DEVERIA`; Menor → `RECOMENDADO`. A célula `Severidade` MAY declarar uma escalada condicional
(ex.: "Menor; Importante se o mesmo limite aparece com valores diferentes"), mas o `Nível` segue a severidade
base. Heurísticas de estilo (Object Calisthenics, número de atributos, biblioteca de asserção) SHALL ter
severidade base Menor.

#### Scenario: Nível incoerente
- **WHEN** uma regra declara severidade `Crítico` e nível `RECOMENDADO`
- **THEN** a validação do catálogo falha indicando o ID e o par severidade/nível

#### Scenario: Heurística de estilo
- **WHEN** a regra de "no máximo dois atributos por classe" é registrada
- **THEN** sua severidade base é Menor e seu nível é `RECOMENDADO`

### Requirement: Ajustabilidade declarada
A célula `Ajustável` SHALL conter `sim` ou `não`. Regras cujo risco é perda de dado, efeito duplicado, falha de
segurança ou custo sem teto MUST ser `não`. Regras de convenção de contrato ou de estilo MAY ser `sim`.

#### Scenario: Regra de perda de dado
- **WHEN** a regra "ack/commit só depois do efeito durável" é registrada
- **THEN** sua célula `Ajustável` é `não`

#### Scenario: Valor inválido
- **WHEN** uma regra declara `Ajustável: talvez`
- **THEN** a validação do catálogo falha apontando o ID

### Requirement: Toda citação aponta para uma definição
Todo ID citado em skills, agents, comandos, `README.md` ou nos mapas da skill `adr-padroes-java` SHALL ter uma
definição numa tabela "Regras verificáveis". Citação sem definição MUST falhar a validação.

#### Scenario: Citação órfã
- **WHEN** o agent `java-revisor` cita `RES-FIL-09` e nenhuma tabela define esse ID
- **THEN** `mvn -f validation/java/pom.xml verify` falha apontando o arquivo e o ID órfão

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


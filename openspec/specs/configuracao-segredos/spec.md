# configuracao-segredos Specification

## Purpose
Configuração e segredos (`CFG`): skill `configuracao-java` (onde cada valor mora, perfis com `SPRING_PROFILES_ACTIVE` explícito em produção, placeholders sem default, propriedades tipadas e validadas, segredos AWS, Actuator), as regras `CFG` em `checklist-configuracao.md` e o catálogo alinhado a elas.

## Requirements
### Requirement: Skill `configuracao-java`
O catálogo SHALL ter a skill `configuracao-java`, seguindo o contrato e a anatomia de `docs/catalogo/convencoes.md`,
com uma tabela de decisão "onde o valor mora": constante de código (não varia por ambiente nem por operação),
`application.yml` com valor literal (igual em todos os ambientes), placeholder **sem default** (varia por ambiente),
`application-local.yml`/`application-test.yml` (valores de desenvolvimento e teste) e secret manager (segredo). A
skill MUST NOT repetir a regra de segredo literal no código (`SEG-SEC-01`, `seguranca-aplicacao-java`): cita o ID.

#### Scenario: Pergunta de onde colocar um endpoint
- **WHEN** alguém pergunta onde configurar o endpoint do emulador SQS local e o endpoint real
- **THEN** a skill indica `application-local.yml` para o emulador e nenhum override de endpoint em produção (o SDK
  usa o padrão da região), sem `${SQS_ENDPOINT:}` no `application.yml` base

#### Scenario: Skill registrada
- **WHEN** `mvn -f validation/java/pom.xml verify` roda
- **THEN** a skill aparece no inventário do `README.md`, toda reference é linkada com "quando ler" e o `SKILL.md`
  tem no máximo 500 linhas

### Requirement: Regras de configuração (CFG)
O registro SHALL definir em `revisao-de-codigo-java/references/checklist-configuracao.md` as regras abaixo, com
skill dona `configuracao-java`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `CFG-DEF-01` | Placeholder com default (`${X:default}`) em configuração ativa em produção | Crítico | não |
| `CFG-PRF-01` | Com `spring.profiles.default` declarado, manifest de produção sem `SPRING_PROFILES_ACTIVE` explícito | Crítico | não |
| `CFG-LOC-01` | Valor de desenvolvimento (localhost, emulador, credencial de teste) fora de `application-local.yml`/`application-test.yml` | Importante (escala a Crítico se for credencial) | não |
| `CFG-PRP-01` | Configuração da aplicação em `@ConfigurationProperties` (record) com `@Validated`; sem `@Value` espalhado | Importante | sim |
| `CFG-IMP-01` | `spring.config.import` de Parameter Store/Secrets Manager com `optional:` em produção | Importante | não |
| `CFG-ACT-01` | Actuator expondo `env`, `configprops`, `heapdump` ou `*` sem proteção | Crítico | não |

#### Scenario: Default em produção
- **WHEN** o `application.yml` base tem `password: ${DB_PASSWORD:}` ou `host: ${VALKEY_HOST:localhost}`
- **THEN** o `java-revisor` reporta Crítico citando `CFG-DEF-01` e propõe placeholder sem default no base e o valor
  local em `application-local.yml`

#### Scenario: Default em perfil local
- **WHEN** `application-local.yml` tem `host: ${VALKEY_HOST:localhost}`
- **THEN** não há achado de `CFG-DEF-01`

#### Scenario: Perfil implícito em produção
- **WHEN** a aplicação declara `spring.profiles.default: local` e o Deployment de produção não define
  `SPRING_PROFILES_ACTIVE`
- **THEN** o achado é Crítico e cita `CFG-PRF-01`

### Requirement: Catálogo alinhado ao contrato de configuração
Nenhum exemplo de configuração do catálogo (`skills/**`, `examples/java/**`) SHALL usar placeholder com default em
arquivo que valha para produção; valores de desenvolvimento SHALL ficar em `application-local.yml`. Os manifests de
`devops-cicd` SHALL declarar `SPRING_PROFILES_ACTIVE`.

#### Scenario: Busca por default em placeholder
- **WHEN** se procura `${...:...}` em `application.yml` (sem sufixo de perfil) e em blocos YAML de base das skills
- **THEN** não há ocorrência fora de perfis `local`/`test`, exceto referência a propriedade do próprio Spring sem
  default

### Requirement: ADR 02 deixa de ser pendente
A skill `adr-padroes-java` SHALL mapear o assunto 02 (`CFG`) para `configuracao-java` e declarar em
`references/deteccao-stack.md` o filtro: `CFG-PRF-*` exige manifest de deploy ou `spring.profiles.default`;
`CFG-IMP-*` exige `spring.config.import` remoto ou starter Spring Cloud AWS de Parameter Store/Secrets Manager;
`CFG-ACT-*` exige Actuator; demais `CFG-*` sempre.

#### Scenario: Geração para serviço sem AWS
- **WHEN** o `arquiteto-sistemas` (variante `padroes`) gera ADRs para um serviço com Actuator e sem Spring Cloud AWS
- **THEN** a ADR de configuração é gerada (não "pendente no catálogo") com `CFG-DEF-01`, `CFG-LOC-01`, `CFG-PRP-01` e
  `CFG-ACT-01`, sem citar `CFG-IMP-01` pelo ID exato

### Requirement: Registro da fase 2 (configuração) garantido pela validação
`RegrasVerificaveisTest` SHALL exigir a definição dos 6 IDs `CFG`.

#### Scenario: ID removido
- **WHEN** a linha de `CFG-DEF-01` é apagada do checklist
- **THEN** `mvn -f validation/java/pom.xml verify` falha apontando o ID ausente


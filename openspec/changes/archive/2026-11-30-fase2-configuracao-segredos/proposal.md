## Why

Concluída a fase 1, três ADRs de padrão ainda saem "pendentes no catálogo": 02 Configuração e segredos (`CFG`),
15 Carga (`CRG`) e 16 Custo (`CUS`). `CFG` é a única gerada para **todo** projeto Java e não tem skill dona: o
catálogo não ensina onde cada valor de configuração deve morar, e ele próprio se contradiz — `spring-data-redis` usa
`${VALKEY_HOST:localhost}` e `${VALKEY_PASSWORD:}`, `variante-sqs-listener` usa `${SQS_ENDPOINT:}`, e o esqueleto
declara `spring.profiles.default: local`. Placeholder com default em produção faz a aplicação subir apontando para
localhost ou com senha vazia quando a variável falta; o time decidiu que isso é Crítico. Esta é a primeira change
da fase 2 (lacunas de conhecimento).

## What Changes

- **Skill nova `configuracao-java`** (dona de `CFG`): onde cada valor mora (constante, `application.yml` literal,
  placeholder sem default, perfil `local`/`test`, secret manager), perfis e placeholders, `@ConfigurationProperties`
  validado com falha no startup, segredos via AWS Parameter Store/Secrets Manager (`spring.config.import`) e
  exposição do Actuator.
- **Decisão do time sobre o perfil default**: o esqueleto mantém `spring.profiles.default: local` para o dev local;
  em troca, todo manifest de produção declara `SPRING_PROFILES_ACTIVE` explícito (regra Crítica).
- **6 regras verificáveis `CFG`** em `revisao-de-codigo-java/references/checklist-configuracao.md`: default em
  placeholder de produção, perfil explícito no deploy, valores locais só em perfil local/test, propriedades
  tipadas e validadas, import remoto sem `optional:` em produção, Actuator sem `env`/`configprops`/`heapdump`
  públicos.
- **Alinhamento do catálogo à regra**: `spring-data-redis` (`configuracao-serializacao.md`),
  `criar-aplicacao-java` (`variante-sqs-listener.md`, `parametros.md`), `monitoramento-java`
  (`assets/application-observabilidade.yml`) e `devops-cicd` (manifest com `SPRING_PROFILES_ACTIVE`).
- **Registro da skill**: `README.md` (inventário e "quando usar"), `exj` (roteamento), `adr-padroes-java` (ADR 02
  deixa de ser pendente; filtro por tecnologia), agents `java-construtor`, `java-revisor`, `arquiteto-sistemas`
  (roteamento e lista de skills).
- **Validação**: `RegrasVerificaveisTest` exige os 6 IDs `CFG`.

## Capabilities

### New Capabilities
- `configuracao-segredos`: skill `configuracao-java`, regras `CFG` e o contrato de configuração (onde o valor mora,
  perfil explícito em produção, falha rápida) aplicado também aos exemplos do catálogo.

### Modified Capabilities
<!-- Nenhuma: regras-verificaveis e geracao-adr-padroes já preveem skill dona e checklist por assunto. -->

## Impact

- **Skills**: nova `configuracao-java` (SKILL.md, 3 references, evals); `revisao-de-codigo-java` (checklist novo,
  `SKILL.md`); `adr-padroes-java` (`SKILL.md`, `deteccao-stack.md`); `spring-data-redis`, `criar-aplicacao-java`,
  `monitoramento-java`, `devops-cicd`, `exj` (alinhamento e roteamento).
- **Agents**: `java-construtor` (skill na lista; gera configuração), `java-revisor`, `arquiteto-sistemas`.
- **Índices**: `README.md`; `docs/catalogo/matriz-cobertura.md` se houver linha de configuração.
- **Validação**: `RegrasVerificaveisTest`; testes de inventário/anatomia existentes cobrem a skill nova.
- **Evals**: skill nova, `revisao-de-codigo-java`, `adr-padroes-java`; `/exj:av` em Sonnet 5.5 (esforço medium).
- **Fora do escopo**: `CRG` e `CUS` (próximas changes da fase 2), SNS, `dynamodb-java`, AWS de rede; Spring Cloud
  Config Server e Vault (não usados no catálogo); refresh de configuração em runtime; `Catalogo.AUXILIARES`.

## Context

Fase 2, change 1: lacuna `CFG`. Diferente da fase 1, aqui o conhecimento ainda não existe numa skill: é preciso
escrever a skill dona e, só então, registrar as regras. Pontos já existentes no catálogo:
- `seguranca-aplicacao-java`: segredo nunca no código (`SEG-SEC-01`); `criptografia-senhas.md` usa `${JWT_SECRET}`
  sem default ("a subida falha se ausente").
- `qualidade-codigo-java`/`revisao-de-codigo-java`: "configuração dispersa" (`@Value` espalhado → objeto de
  configuração).
- `criar-aplicacao-java`: `spring.profiles.default: local` (`parametros.md`); variantes com `${DB_PASSWORD}`,
  `${KAFKA_BOOTSTRAP}`, `${SQS_FILA_URL}` sem default, mas `${SQS_ENDPOINT:}` com default vazio.
- `spring-data-redis`: `${VALKEY_HOST:localhost}`, `${VALKEY_PORT:6379}`, `${VALKEY_PASSWORD:}`.
- `monitoramento-java/assets/application-observabilidade.yml`: `${spring.application.name:app}`.
- `devops-cicd`: `kubernetes-manifests.md` já põe `SPRING_PROFILES_ACTIVE: "producao"` num ConfigMap.

Decisão do usuário (2026-11-30): manter `spring.profiles.default: local` e cobrar `SPRING_PROFILES_ACTIVE` no
manifest de produção.

## Goals / Non-Goals

**Goals:**
- Skill `configuracao-java` com decisão "onde o valor mora", perfis, propriedades tipadas, segredos AWS e Actuator.
- 6 regras `CFG` verificáveis; ADR 02 deixa de ser pendente.
- Catálogo sem contradição com a regra (`${X:default}` só em perfil local/test).

**Non-Goals:**
- Spring Cloud Config Server, HashiCorp Vault, refresh em runtime (`@RefreshScope`): não usados no catálogo.
- Feature flags.
- Versões exatas de Spring Cloud AWS: a skill aponta `docs/catalogo/compatibilidade.md` e manda usar a versão
  compatível com o Spring Boot do projeto.
- `CRG`, `CUS`, SNS, DynamoDB, AWS de rede (próximas changes).

## Decisions

### D1 — Skill nova em vez de reference de outra skill
`configuracao-java` é dona de `CFG`. O assunto atravessa todas as variantes (REST, banco, filas, cache) e todo
agent que gera ou revisa aplicação; pendurá-lo em `criar-aplicacao-java` deixaria a revisão de app existente sem
fonte, e em `seguranca-aplicacao-java` misturaria configuração comum com segredo.
- *Alternativa:* reference em `criar-aplicacao-java` — descartada: só cobre geração.
- *Alternativa:* reference em `seguranca-aplicacao-java` — descartada: 80% da configuração não é segredo.

Estrutura:
| Arquivo | Conteúdo |
|---|---|
| `SKILL.md` | Quando usar/não usar, entradas, tabela "onde o valor mora", passo a passo, saída, validação, gotchas, guia de references, quem aplica |
| `references/perfis-placeholders.md` | Perfis (`default` local + `SPRING_PROFILES_ACTIVE` explícito), placeholder sem default, `application-local.yml`/`-test.yml`, antes/depois (Valkey, SQS endpoint) |
| `references/propriedades-tipadas.md` | `@ConfigurationProperties` em record com `@Validated` e restrições, `@ConfigurationPropertiesScan`, falha no startup, troca de `@Value` disperso |
| `references/segredos-aws.md` | `spring.config.import` com `aws-parameterstore:`/`aws-secretsmanager:` sem `optional:` em produção, IAM mínimo (`ssm:GetParametersByPath` no prefixo, `kms:Decrypt`), emulador local, rotação; Actuator sem `env`/`configprops`/`heapdump` |
| `evals/evals.json` | Casos e gatilhos (should/should_not) |

### D2 — Registro `CFG`

| ID | Regra | Sev. | Ajust. | Como detectar | Não é violação |
|---|---|---|---|---|---|
| `CFG-DEF-01` | Placeholder com default em configuração ativa em produção | Crítico | não | `${...:...}` em `application.yml` base, `application-prod*.yml` ou variável de manifest | `application-local.yml`/`-test.yml`; `${spring.application.name}` (propriedade do Spring, sem default) |
| `CFG-PRF-01` | Manifest de produção sem `SPRING_PROFILES_ACTIVE` quando há `spring.profiles.default` | Crítico | não | Deployment/task definition sem a variável (direta ou via ConfigMap) nem `-Dspring.profiles.active` | App sem `spring.profiles.default` e com falha no startup sem perfil |
| `CFG-LOC-01` | Valor de desenvolvimento fora de perfil local/test | Importante; Crítico se credencial | não | `localhost`, `127.0.0.1`, porta de emulador, credencial de teste no `application.yml` base | Valor igual em todos os ambientes (ex.: limite de corpo) |
| `CFG-PRP-01` | `@ConfigurationProperties` (record) + `@Validated`; sem `@Value` espalhado | Importante | sim | `@Value("${app...}")` em várias classes; properties sem restrições de validação | Propriedade única do framework lida uma vez em `@Configuration` |
| `CFG-IMP-01` | Import remoto com `optional:` em produção | Importante | não | `spring.config.import: optional:aws-parameterstore:` no base/prod | `optional:` só em `application-local.yml` |
| `CFG-ACT-01` | Actuator expondo `env`, `configprops`, `heapdump` ou `*` sem proteção | Crítico | não | `management.endpoints.web.exposure.include: "*"` ou com `env`/`configprops`/`heapdump` | Porta de gestão separada e não exposta, com autenticação, documentada |

Justificativas:
- `CFG-DEF-01` Crítico e `não` por decisão do time: a variável ausente faz a aplicação subir com valor local ou
  vazio (senha vazia, host local) em silêncio.
- `CFG-PRF-01` existe porque o time manteve `profiles.default: local`: sem perfil explícito, produção carrega
  `application-local.yml` em silêncio.
- `CFG-ACT-01` Crítico: `env`/`configprops` vazam segredos; `heapdump` vaza memória inteira.
- `CFG-IMP-01` não é Crítico porque o startup ainda falha se a propriedade obrigatória (sem default) faltar; mas
  esconde a causa e aceita configuração parcial.

### D3 — Alinhamento do catálogo
- `spring-data-redis/references/configuracao-serializacao.md`: base com `${VALKEY_HOST}`/`${VALKEY_PORT}`/
  `${VALKEY_PASSWORD}` sem default; bloco `application-local.yml` com `localhost`/`6379`.
- `criar-aplicacao-java/references/variante-sqs-listener.md`: tirar `endpoint: ${SQS_ENDPOINT:}` do base; override
  do emulador em `application-local.yml`.
- `criar-aplicacao-java/references/parametros.md`: nota ligando `spring.profiles.default: local` a `CFG-PRF-01`.
- `monitoramento-java/assets/application-observabilidade.yml`: `${spring.application.name}` sem default.
- `devops-cicd/assets/k8s-deployment.yaml`: `SPRING_PROFILES_ACTIVE` explícito (env ou ConfigMap incluído no asset),
  coerente com `kubernetes-manifests.md`.
- Código Java do esqueleto não muda (só YAML/Markdown); se algum asset Java mudar, passa pela auditoria do
  `java-revisor`.

### D4 — Registro e roteamento
`README.md` (inventário + "quando usar"), `skills/exj/SKILL.md` (linha "Configurar perfis, propriedades e segredos"),
`adr-padroes-java/SKILL.md` (assunto 02 → `configuracao-java`), `deteccao-stack.md` (filtro), agents:
`java-construtor` (skill na lista do frontmatter e tabela de assuntos), `java-revisor` (tabela de skills →
`checklist-configuracao.md` e `configuracao-java`), `arquiteto-sistemas` (registro de IDs). `matriz-cobertura.md`
só se houver linha temática correspondente.

## Risks / Trade-offs

- [Regra Crítica nova reprova exemplos antigos de projetos alvo com `${X:default}`] → é a intenção do time; a regra
  não é ajustável e o "Não é violação" cobre perfis locais.
- [Conteúdo AWS desatualizar (nomes de prefixo `aws-parameterstore:`)] → skill aponta a documentação oficial e
  `compatibilidade.md`, sem fixar versão.
- [Skill nova sem uso real] → evals com gatilhos should/should_not e casos de decisão; `/exj:av`.
- [Mudar YAML de outras skills altera evals delas] → conferir evals de `spring-data-redis` e `criar-aplicacao-java`
  por grep antes de concluir.

## Migration Plan

1. `RegrasVerificaveisTest` com os 6 IDs — RED.
2. Skill `configuracao-java` e `checklist-configuracao.md` — GREEN (inventário e anatomia verdes).
3. Alinhamento do catálogo (D3) e registro/roteamento (D4).
4. Evals, `verify`, commits, `/exj:av` em Sonnet 5.5 medium.
5. Rollback: reverter os commits.

## Open Questions

- Nenhuma (perfil default decidido pelo usuário).

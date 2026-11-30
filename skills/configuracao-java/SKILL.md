---
name: configuracao-java
description: "Guia de configuração de app Java/Spring Boot — onde cada valor mora (constante, application.yml literal, placeholder sem default, perfil local/test, secret manager), perfis e SPRING_PROFILES_ACTIVE, @ConfigurationProperties validado com falha no startup, segredos via AWS Parameter Store/Secrets Manager (spring.config.import) e exposição segura do Actuator. Use ao criar ou revisar application.yml, perfis, placeholders `${...}`, propriedades, segredos ou endpoints de gestão. Uso: agents `java-construtor`/`java-revisor`/`engenheiro-devops`/`engenheiro-seguranca` ou `/configuracao-java`; não carregar proativamente."
license: MIT
metadata:
  author: https://github.com/srportto/srportto
  version: "1.0.0"
  domain: language
  triggers: configuração, application.yml, perfil, profile, SPRING_PROFILES_ACTIVE, placeholder, "@ConfigurationProperties", "@Value", segredo, Parameter Store, Secrets Manager, spring.config.import, Actuator, variável de ambiente
  role: specialist
  scope: implementation
  output-format: code
  related-skills: seguranca-aplicacao-java, devops-cicd, monitoramento-java, criar-aplicacao-java, revisao-de-codigo-java, qualidade-codigo-java
---

# Configuração em Java/Spring Boot

Decide **onde cada valor de configuração mora** e como a aplicação falha cedo quando falta um. O objetivo é que
uma variável ausente derrube o startup em vez de subir apontando para `localhost` ou com senha vazia. Regras
verificáveis `CFG-*` em [checklist-configuracao](../revisao-de-codigo-java/references/checklist-configuracao.md).

## Quando usar / Quando NÃO usar

- **Usar:** escrever ou revisar `application.yml` e perfis, introduzir placeholder, agrupar propriedades,
  buscar segredo em Parameter Store/Secrets Manager, expor Actuator, decidir perfil do deploy.
- **NÃO usar:** segredo literal no código, hashing, JWT e CORS → `seguranca-aplicacao-java` (`SEG-SEC-01`);
  manifest, ConfigMap e pipeline → `devops-cicd`; métricas e probes → `monitoramento-java`; Spring Cloud Config
  Server, Vault, feature flags e refresh em runtime ficam fora do catálogo.

## Entradas

Ambientes existentes (local, teste, produção); se há `spring.profiles.default`; onde o app roda (Kubernetes, ECS)
e como recebe variáveis; se há AWS (Parameter Store, Secrets Manager); quais endpoints do Actuator são usados.

## Decisão: onde o valor mora

| O valor... | Mora em | Exemplo |
|---|---|---|
| Não varia por ambiente nem por operação, é regra do código | Constante de código | Tamanho máximo de um identificador do domínio |
| É igual em todos os ambientes e é ajuste, não segredo | `application.yml` com valor literal | `server.max-http-request-header-size`, timeout padrão |
| Varia por ambiente (host, porta, fila, bucket) | Placeholder **sem default** `${VALKEY_HOST}` no base | `host: ${VALKEY_HOST}` |
| É valor de desenvolvimento ou teste | `application-local.yml` / `application-test.yml` | `localhost`, emulador, credencial de teste |
| É segredo (senha, token, chave) | Secret manager, importado por `spring.config.import` | `aws-secretsmanager:app/db` |

Regras de bolso: nenhum valor de desenvolvimento no base (`CFG-LOC-01`); nenhum default em placeholder que vale
em produção (`CFG-DEF-01`); segredo literal no código é `SEG-SEC-01` de `seguranca-aplicacao-java` (cite, não
repita aqui).

## Passo a passo

- [ ] Classifique cada valor pela tabela acima; o que varia por ambiente vira placeholder sem default.
- [ ] Mova valores de desenvolvimento para `application-local.yml` e de teste para `application-test.yml` — `references/perfis-placeholders.md`.
- [ ] Agrupe a configuração da aplicação em `@ConfigurationProperties` (record) com `@Validated` — `references/propriedades-tipadas.md`.
- [ ] Segredos e parâmetros remotos por `spring.config.import`, sem `optional:` em produção — `references/segredos-aws.md`.
- [ ] Declare `SPRING_PROFILES_ACTIVE` no manifest de produção (`CFG-PRF-01`).
- [ ] Restrinja o Actuator a `health`/`info` (e métricas) — `references/segredos-aws.md`, seção Actuator (`CFG-ACT-01`).
- [ ] Prove: teste de contexto que sobe sem a variável e falha; `curl /actuator/env` responde 404.

## Saída

`application.yml` base sem defaults e sem valores locais, `application-local.yml`/`-test.yml`, records de
propriedades validados, `spring.config.import` e IAM mínimo quando há AWS, e a prova executada de cada regra
`CFG` aplicável.

## Perfis em uma linha

O catálogo mantém `spring.profiles.default: local` (decisão do time): o dev sobe sem configurar nada. Em troca,
todo manifest de produção declara `SPRING_PROFILES_ACTIVE` (`CFG-PRF-01`); sem isso, produção carregaria
`application-local.yml` em silêncio. Detalhes e antes/depois em `references/perfis-placeholders.md`.

## Validação

- Teste de contexto sem a variável obrigatória falha com mensagem do binder (`CFG-DEF-01`, `CFG-PRP-01`).
- `kubectl get deploy -o yaml` mostra `SPRING_PROFILES_ACTIVE` (`CFG-PRF-01`).
- `curl -i /actuator/env` responde 404 ou 401 (`CFG-ACT-01`).
- Busca por `\$\{[^}]+:[^}]*\}` fora de `application-local.yml`/`-test.yml` não retorna nada.

## Gotchas (armadilhas)

- Agent escreve `${X:localhost}` "para facilitar" — default em produção sobe com host errado em silêncio (`CFG-DEF-01`); o valor local vai em `application-local.yml`.
- Agent acha que `${X:}` é "sem default" — default vazio também é default: senha vazia sobe sem erro.
- `@Value` não valida: `@Value("${app.timeout}") int` aceita `0` e negativos; use propriedade tipada com Bean Validation (`CFG-PRP-01`).
- Perfil `local` vazando para produção: com `spring.profiles.default: local` e sem `SPRING_PROFILES_ACTIVE`, o app usa o emulador e credenciais de teste (`CFG-PRF-01`, `CFG-LOC-01`).
- Agent usa `optional:aws-parameterstore:` no base — se a busca falhar o app sobe com configuração parcial (`CFG-IMP-01`); `optional:` só no perfil local.
- Agent expõe `management.endpoints.web.exposure.include: "*"` — `env`, `configprops` e `heapdump` vazam segredos e memória (`CFG-ACT-01`).
- Agent fixa versão de Spring Cloud AWS de memória — use a compatível com o Spring Boot do projeto ([compatibilidade](../../docs/catalogo/compatibilidade.md)).
- Placeholder `${spring.application.name}` não é violação: é propriedade do próprio Spring, sem default.

## Guia de references

| Arquivo | Quando ler |
|---|---|
| [perfis-placeholders.md](references/perfis-placeholders.md) | Escrever `application.yml` e perfis, trocar `${X:default}`, decidir `SPRING_PROFILES_ACTIVE` |
| [propriedades-tipadas.md](references/propriedades-tipadas.md) | Agrupar configuração em `@ConfigurationProperties`, validar no startup, substituir `@Value` espalhado |
| [segredos-aws.md](references/segredos-aws.md) | Buscar segredo/parâmetro no AWS, montar IAM mínimo, expor o Actuator com segurança |

## Quem aplica o quê

| Papel | Uso desta skill |
|---|---|
| `java-construtor` | Gera `application.yml`, perfis e propriedades tipadas conforme a tabela "onde o valor mora" |
| `java-revisor` | Cobra o [checklist-configuracao](../revisao-de-codigo-java/references/checklist-configuracao.md) (`CFG-*`) |
| `engenheiro-devops` | Garante `SPRING_PROFILES_ACTIVE` e as variáveis no manifest de produção |
| `engenheiro-seguranca` | Audita segredos, IAM do secret manager e exposição do Actuator (`SEG-SEC-01`) |

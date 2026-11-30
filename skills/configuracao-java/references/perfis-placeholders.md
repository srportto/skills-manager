# Perfis e placeholders

Leia este arquivo ao escrever `application.yml` e perfis, trocar um `${X:default}` ou decidir como o deploy
escolhe o perfil. Regras: `CFG-DEF-01`, `CFG-PRF-01`, `CFG-LOC-01`.

## Perfil default e perfil explícito

O catálogo mantém `spring.profiles.default: local` no esqueleto (`criar-aplicacao-java`): quem clona o projeto sobe
sem configurar nada. O custo é que **qualquer ambiente sem `SPRING_PROFILES_ACTIVE` carrega `application-local.yml`**.
Por isso todo manifest de produção declara a variável (`CFG-PRF-01`, Crítico):

```yaml
# ConfigMap ou env do Deployment de produção
SPRING_PROFILES_ACTIVE: "producao"
```

`java -Dspring.profiles.active=producao` também vale. Quem cuida do manifest é o `engenheiro-devops`
([kubernetes-manifests](../../devops-cicd/references/kubernetes-manifests.md)).

## Placeholder sem default

No `application.yml` base, o que varia por ambiente é `${NOME}` **sem** `:default`. Se a variável faltar, o
startup falha com `Could not resolve placeholder`, que é o comportamento desejado: falhar cedo e alto.

```yaml
# Antes: sobe em produção apontando para localhost se a variável faltar (CFG-DEF-01, CFG-LOC-01)
spring:
  data:
    redis:
      host: ${VALKEY_HOST:localhost}
      port: ${VALKEY_PORT:6379}
      password: ${VALKEY_PASSWORD:}
```

```yaml
# Depois: application.yml base, sem default
spring:
  data:
    redis:
      host: ${VALKEY_HOST}
      port: ${VALKEY_PORT}
      password: ${VALKEY_PASSWORD}
```

```yaml
# application-local.yml: valores de desenvolvimento só aqui
spring:
  data:
    redis:
      host: localhost
      port: 6379
      password: ""
```

Em `application-local.yml` e `application-test.yml` default é aceitável (`host: ${VALKEY_HOST:localhost}`);
não é violação de `CFG-DEF-01`.

## Endpoint do emulador só no perfil local

```yaml
# Antes: base com default vazio (também é default)
spring.cloud.aws.sqs.endpoint: ${SQS_ENDPOINT:}
```

```yaml
# Depois: base sem override de endpoint (em produção o SDK usa o padrão da região)
# application-local.yml
spring:
  cloud:
    aws:
      sqs:
        endpoint: http://localhost:4566   # Floci
      credentials:
        access-key: test
        secret-key: test
      region:
        static: us-east-1
```

Credencial de teste no base é `CFG-LOC-01` (Crítico quando é credencial). Emulador: ver "AWS local" em
[convenções](../../../docs/catalogo/convencoes.md).

**Como verificar:**
- `grep -nE 'localhost|127\.0\.0\.1|:4566|access-key: test' src/main/resources/application.yml` não encontra nada
  (endpoint e credencial do emulador só em `application-local.yml`).
- Teste de contexto com o perfil de produção (ou sem perfil `local`) confere que
  `spring.cloud.aws.sqs.endpoint` não está definido; com `local`, que aponta para o emulador.

## application-test.yml

Valores de teste (banco em memória, relógio fixo, portas aleatórias) ficam em `application-test.yml` ou em
`@DynamicPropertySource` dos testes de integração. O que é igual em todos os ambientes continua literal no base.

## Ordem de precedência (resumo)

Argumento de linha de comando > variável de ambiente > `application-{perfil}.yml` > `application.yml`. Uma
variável de ambiente sobrescreve o arquivo, por isso o base só declara o nome da variável.

## Exceções legítimas

- `${spring.application.name}` e outras propriedades do próprio Spring, sem default.
- Valor igual em todos os ambientes: escreva literal, sem placeholder.

Para o que vem do secret manager, veja [segredos-aws](segredos-aws.md).

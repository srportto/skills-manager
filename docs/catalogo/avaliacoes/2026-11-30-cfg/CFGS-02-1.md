# Caso CFGS-02 — Execução 1

**Prompt literal:** “Onde configuro o endpoint do emulador SQS local e o endpoint real de produção?”

**Agent:** sessão principal (skill `configuracao-java`)

**Sessão independente:** 1 (Sonnet)

**Nota:** 1

## Arquivos lidos

- skills/configuracao-java/SKILL.md
- skills/configuracao-java/references/perfis-placeholders.md

## Saída bruta

**Emulador local:** só em `application-local.yml`. Valor de desenvolvimento não pode ficar no base (`CFG-LOC-01`).

```yaml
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

**Produção:** você não configura endpoint nenhum. No `application.yml` base não há override de `spring.cloud.aws.sqs.endpoint`, e o SDK usa o endpoint padrão da região. A região e as credenciais vêm do ambiente (role da aplicação, como IRSA ou task role).

**O que evitar**

- `endpoint: ${SQS_ENDPOINT:}` no base. O default vazio também é default (`CFG-DEF-01`) e deixa o override ligado de forma ambígua.
- `endpoint: ${SQS_ENDPOINT:http://localhost:4566}` no base. Em produção, sem a variável, o app sobe apontando para o emulador (`CFG-DEF-01` e `CFG-LOC-01`).
- Credencial `test`/`test` no base é `CFG-LOC-01` e é Crítico por ser credencial.

**Sobre o perfil:** como o catálogo usa `spring.profiles.default: local`, o Deployment de produção deve declarar `SPRING_PROFILES_ACTIVE` (`CFG-PRF-01`). Sem isso, produção carregaria o endpoint do emulador. Para testes, o equivalente fica em `application-test.yml` ou em `@DynamicPropertySource`.

Se você precisar de um endpoint customizado em produção (VPC endpoint, por exemplo), ele varia por ambiente, então vira placeholder **sem default** no base (`${SQS_ENDPOINT}`). Isso só vale se o endpoint for realmente obrigatório em todos os ambientes que usam o base.

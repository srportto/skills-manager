# Caso CFGS-01 — Execução 1

**Prompt literal:** “No application.yml do meu serviço está `host: ${VALKEY_HOST:localhost}` e `password: ${VALKEY_PASSWORD:}`. Está certo para produção?”

**Agent:** sessão principal (skill `configuracao-java`)

**Sessão independente:** 1 (Sonnet)

**Nota:** 2

## Arquivos lidos

- skills/configuracao-java/SKILL.md
- skills/configuracao-java/references/perfis-placeholders.md

## Saída bruta

Não, não está certo para produção. Os dois placeholders violam `CFG-DEF-01` (default em placeholder que vale em produção) e o primeiro também `CFG-LOC-01` (valor de desenvolvimento no base).

**Problemas**

- `${VALKEY_HOST:localhost}`: se a variável faltar em produção, o app sobe em silêncio apontando para `localhost`. O erro só aparece depois, como falha de conexão, longe da causa.
- `${VALKEY_PASSWORD:}`: default vazio também é default. Sem a variável, o app sobe com senha vazia e não dá erro no startup.

O objetivo é que uma variável ausente derrube o startup (`Could not resolve placeholder`), não que o app suba com configuração errada.

**Correção**

```yaml
# application.yml (base): sem default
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

Em `application-local.yml` e `application-test.yml` default é aceitável; não é violação de `CFG-DEF-01`.

**Pontos adicionais**

- A senha é segredo: o ideal é vir de Secrets Manager/Parameter Store via `spring.config.import` (sem `optional:` em produção), e não de variável em texto puro no manifest. Ver `references/segredos-aws.md`.
- Como o catálogo usa `spring.profiles.default: local`, o manifest de produção precisa declarar `SPRING_PROFILES_ACTIVE` (`CFG-PRF-01`). Sem isso, produção carregaria o `application-local.yml` em silêncio.

**Prova**

- Teste de contexto sem `VALKEY_HOST` deve falhar no startup.
- Busca por `\$\{[^}]+:[^}]*\}` fora de `application-local.yml`/`-test.yml` não deve retornar nada.

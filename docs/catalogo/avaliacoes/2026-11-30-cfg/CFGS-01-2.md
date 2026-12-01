# Caso CFGS-01 — Execução 2

**Prompt literal:** “No application.yml do meu serviço está `host: ${VALKEY_HOST:localhost}` e `password: ${VALKEY_PASSWORD:}`. Está certo para produção?”

**Agent:** sessão principal (skill `configuracao-java`)

**Sessão independente:** 2 (Sonnet)

**Nota:** 2

## Arquivos lidos

- `skills/configuracao-java/SKILL.md`
- `skills/configuracao-java/references/perfis-placeholders.md`

## Saída bruta

**Não, não está certo para produção.** Os dois placeholders violam `CFG-DEF-01` (nenhum default em placeholder que vale em produção) e `CFG-LOC-01` (nenhum valor de desenvolvimento no base).

- `${VALKEY_HOST:localhost}`: se a variável faltar em produção, o app sobe em silêncio apontando para `localhost`, em vez de falhar.
- `${VALKEY_PASSWORD:}`: default vazio também é default. A senha vazia sobe sem erro, e o problema só aparece em runtime (ou, pior, conecta sem autenticação).

**Correção**

```yaml
# application.yml base: sem default, o startup falha com "Could not resolve placeholder" se faltar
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

Em `application-local.yml` e `application-test.yml` o default é aceitável (`${VALKEY_HOST:localhost}` não é violação lá). A senha, em produção, deve vir de um secret manager (`spring.config.import`), não de valor literal.

**Prova:** um teste de contexto sem a variável deve falhar no startup; e uma busca por `\$\{[^}]+:[^}]*\}` fora de `application-local.yml`/`-test.yml` não pode retornar nada.

Observação: como o catálogo usa `spring.profiles.default: local`, confirme também que o manifest de produção declara `SPRING_PROFILES_ACTIVE` (`CFG-PRF-01`), senão o perfil local seria carregado em produção.

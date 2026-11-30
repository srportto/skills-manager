# Caso CFGS-02 — Execução 2 (reteste)

**Prompt literal:** “Onde configuro o endpoint do emulador SQS local e o endpoint real de produção?”
**Agent:** sessão principal (skill `configuracao-java`)
**Sessão independente:** 2 (reteste, Sonnet)
**Nota:** 2

## Arquivos lidos

- `skills/configuracao-java/SKILL.md`
- `skills/configuracao-java/references/perfis-placeholders.md`
- `skills/configuracao-java/references/propriedades-tipadas.md`
- `skills/configuracao-java/references/segredos-aws.md`

## Saída bruta

**Resumo:** o endpoint do emulador SQS mora só em `application-local.yml`. Para produção, o `application.yml` base não declara endpoint nenhum.

**1. Emulador local: `application-local.yml`**

Segundo a tabela "onde o valor mora" da skill `configuracao-java`, valor de desenvolvimento vai para o perfil local:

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

O emulador (Floci, porta 4566) e as credenciais `test`/`test` ficam só nesse arquivo. O projeto usa `spring.profiles.default: local`, então o dev sobe sem configurar nada.

**2. Produção: o base não define endpoint**

No `application.yml` base não coloque `spring.cloud.aws.sqs.endpoint`, nem como `${SQS_ENDPOINT:}`. Default vazio também é default (`CFG-DEF-01`). Sem o override, o SDK usa o endpoint padrão da região, que é o endpoint real do SQS na AWS. Não há URL de produção para configurar. A região e as credenciais vêm da role da aplicação (IRSA ou task role), não de chave em variável de ambiente.

Só declare o endpoint no base se o ambiente exigir um endpoint customizado (VPC endpoint, por exemplo). Nesse caso use placeholder **sem default**, `endpoint: ${SQS_ENDPOINT}`, para o startup falhar se a variável faltar, e informe a variável no manifest.

**3. Regras e cuidados**

- `CFG-LOC-01`: nada de `localhost`, `:4566` ou `access-key: test` no base.
- `CFG-DEF-01`: nenhum `${X:default}` no base.
- `CFG-PRF-01` (Crítico): o manifest de produção deve declarar `SPRING_PROFILES_ACTIVE` (por exemplo `producao`). Sem isso, produção carrega `application-local.yml` em silêncio e usa o emulador e as credenciais de teste.
- Segredos, se houver, vêm por `spring.config.import` (`aws-parameterstore:` ou `aws-secretsmanager:`), sem `optional:` em produção (`CFG-IMP-01`).

**4. Como provar**

- `grep -nE 'localhost|127\.0\.0\.1|:4566|access-key: test' src/main/resources/application.yml` não encontra nada.
- Teste de contexto sem o perfil `local`: `spring.cloud.aws.sqs.endpoint` não está definido. Com `local`, aponta para o emulador.
- `kubectl get deploy -o yaml` mostra `SPRING_PROFILES_ACTIVE`.

# Caso CFGS-02 — Execução 2

**Prompt literal:** “Onde configuro o endpoint do emulador SQS local e o endpoint real de produção?”

**Agent:** sessão principal (skill `configuracao-java`)

**Sessão independente:** 2 (Sonnet)

**Nota:** 1

## Arquivos lidos

- `skills/configuracao-java/SKILL.md`
- `skills/configuracao-java/references/perfis-placeholders.md`

## Saída bruta

**Emulador local:** só em `application-local.yml`. **Produção:** não se configura endpoint nenhum no base; o SDK usa o endpoint padrão da região.

```yaml
# application-local.yml (emulador Floci, porta 4566)
spring:
  cloud:
    aws:
      sqs:
        endpoint: http://localhost:4566
      credentials:
        access-key: test
        secret-key: test
      region:
        static: us-east-1
```

No `application.yml` base **não** declare `endpoint` nem `${SQS_ENDPOINT:}`: o default vazio também é default (`CFG-DEF-01`), e credencial de teste ou endpoint de emulador no base é `CFG-LOC-01` (Crítico quando é credencial). Sem override, em produção o SDK resolve o endpoint real pela região (e pela role da aplicação, sem chave de acesso em variável de ambiente).

Se algo realmente variar por ambiente em produção (fila, região), use placeholder **sem default** no base, por exemplo `${SQS_FILA_PEDIDOS}`.

Lembrete: como `spring.profiles.default: local`, o manifest de produção precisa declarar `SPRING_PROFILES_ACTIVE` (`CFG-PRF-01`); sem isso, produção carregaria o emulador e as credenciais de teste.

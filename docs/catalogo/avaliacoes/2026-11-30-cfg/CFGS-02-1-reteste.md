# Caso CFGS-02 — Execução 1 (reteste)

**Prompt literal:** “Onde configuro o endpoint do emulador SQS local e o endpoint real de produção?”

**Agent:** sessão principal (skill `configuracao-java`)

**Sessão independente:** 1 (reteste, Sonnet)

**Nota:** 2

## Arquivos lidos

- `skills/configuracao-java/SKILL.md`
- `skills/configuracao-java/references/perfis-placeholders.md`
- `skills/configuracao-java/references/propriedades-tipadas.md`
- `skills/configuracao-java/references/segredos-aws.md`

## Saída bruta

**Resumo:** o endpoint do emulador mora só em `application-local.yml`. Em produção você não configura endpoint nenhum: o `application.yml` base não define `spring.cloud.aws.sqs.endpoint`, e o SDK usa o endpoint padrão da região.

### 1. Emulador local (Floci): `application-local.yml`

```yaml
# application-local.yml: valores de desenvolvimento só aqui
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

O catálogo usa `spring.profiles.default: local`, então quem clona o projeto sobe com o emulador sem configurar nada.

### 2. Produção: nenhum override no base

Não escreva `endpoint: ${SQS_ENDPOINT:}` no `application.yml`. Default vazio também é default (`CFG-DEF-01`), e um endpoint ou credencial de emulador no base é `CFG-LOC-01`, Crítico quando for credencial. Sem a propriedade, o SDK resolve o endpoint real da região.

- A região de produção vem do ambiente (por exemplo `${AWS_REGION}` sem default, ou a região da role), não do arquivo local.
- As credenciais vêm da role da aplicação (IRSA ou task role), nunca de chave de acesso em variável de ambiente.
- Se o endpoint de produção precisar ser customizado (VPC endpoint, por exemplo), declare como placeholder sem default só no perfil de produção, ou como `@ConfigurationProperties` validada. Nunca com valor de desenvolvimento no base.

### 3. Perfil explícito em produção (`CFG-PRF-01`, Crítico)

Como o default é `local`, o manifest de produção deve declarar `SPRING_PROFILES_ACTIVE: "producao"`. Sem isso, produção carregaria `application-local.yml` e apontaria para `localhost:4566` com credencial `test`, em silêncio.

### 4. Como provar

- `grep -nE 'localhost|127\.0\.0\.1|:4566|access-key: test' src/main/resources/application.yml` não deve achar nada.
- Teste de contexto sem o perfil `local` confere que `spring.cloud.aws.sqs.endpoint` não está definido. Com `local`, confere que aponta para o emulador.
- `kubectl get deploy -o yaml` mostra `SPRING_PROFILES_ACTIVE`.

Detalhes do emulador: seção "AWS local" de `docs/catalogo/convencoes.md`.

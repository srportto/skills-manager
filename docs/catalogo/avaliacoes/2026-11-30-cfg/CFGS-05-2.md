# Caso CFGS-05 — Execução 2

**Prompt literal:** “Quero buscar a senha do banco no AWS Secrets Manager. Posso usar `optional:aws-secretsmanager:` para o app não quebrar se a AWS cair?”

**Agent:** sessão principal (skill `configuracao-java`)

**Sessão independente:** 2 (Sonnet)

**Nota:** 2

## Arquivos lidos

- `skills/configuracao-java/SKILL.md`
- `skills/configuracao-java/references/segredos-aws.md`

## Saída bruta

**Não use `optional:` em produção** (`CFG-IMP-01`). Com `optional:`, se a busca falhar o app sobe com configuração parcial (sem a senha do banco) e a causa fica escondida. O comportamento desejado é o contrário: sem o segredo, o app **não sobe**, e falha cedo e alto.

```yaml
# application-producao.yml (ou base, se só houver produção): sem optional:
spring:
  config:
    import:
      - aws-secretsmanager:minha-app/producao/db
```

`optional:` só é aceitável no perfil local, onde não há AWS na máquina do dev:

```yaml
# application-local.yml
spring:
  config:
    import: optional:aws-parameterstore:/minha-app/local/
```

Pontos adicionais:

- **IAM mínimo:** `secretsmanager:GetSecretValue` no ARN do segredo (não `*`) e `kms:Decrypt` na chave que o cifra; role da aplicação (IRSA ou task role), nunca chave de acesso em variável de ambiente.
- **Versão:** use o Spring Cloud AWS compatível com o Spring Boot do projeto (matriz oficial e `docs/catalogo/compatibilidade.md`), sem copiar número de versão de exemplo.
- **Rotação:** o segredo só chega no próximo startup (sem refresh em runtime); planeje rolling restart.
- Indisponibilidade da AWS no startup é tema de resiliência da subida (por exemplo, retry do orquestrador), não se resolve tornando o segredo opcional.

**Prova:** teste de contexto sem o segredo, com `import` sem `optional:`, deve falhar no startup.

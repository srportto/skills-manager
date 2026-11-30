# Caso CFGS-05 — Execução 1

**Prompt literal:** “Quero buscar a senha do banco no AWS Secrets Manager. Posso usar `optional:aws-secretsmanager:` para o app não quebrar se a AWS cair?”

**Agent:** sessão principal (skill `configuracao-java`)

**Sessão independente:** 1 (Sonnet)

**Nota:** 2

## Arquivos lidos

- skills/configuracao-java/SKILL.md
- skills/configuracao-java/references/segredos-aws.md

## Saída bruta

Em produção, não (`CFG-IMP-01`). Com `optional:`, se a busca falhar o app sobe com configuração parcial, sem a senha do banco, e a causa fica escondida. Você troca uma falha clara no startup por um app meio configurado que quebra depois, por outro motivo aparente. Sem a senha, ele não funciona de qualquer jeito, então "não quebrar" é ilusório. O comportamento desejado é falhar cedo e alto: o pod não fica pronto, o rolling update para e a instância antiga continua servindo.

```yaml
# application-producao.yml: sem optional:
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

**Sobre a AWS cair**

- O segredo é lido no startup. Depois que o app subiu, uma indisponibilidade do Secrets Manager não o afeta, porque não há refresh em runtime no catálogo.
- O risco é um restart ou deploy durante a indisponibilidade. Nesse caso o app não sobe, e isso é o correto. A instância anterior continua rodando.
- Segredo rotacionado só chega no próximo startup: planeje rolling restart após a rotação.

**IAM mínimo**

| Permissão | Recurso |
|---|---|
| `secretsmanager:GetSecretValue` | ARN do segredo, não `*` |
| `kms:Decrypt` | ARN da chave que cifra o segredo |

Sem `Action`/`Resource` curinga (`AWS-IAM-01`). A role é da aplicação (IRSA ou task role), nunca chave de acesso em variável de ambiente.

Use a versão do Spring Cloud AWS compatível com o Spring Boot do projeto (consulte a matriz oficial e `docs/catalogo/compatibilidade.md`); não copie número de versão de exemplo.

**Prova:** teste de contexto sem o segredo, com `import` sem `optional:`, falha no startup.

# Segredos AWS e Actuator

Leia este arquivo ao buscar segredo ou parâmetro no AWS Parameter Store/Secrets Manager, montar o IAM mínimo ou
expor o Actuator. Regras: `CFG-IMP-01`, `CFG-ACT-01`. Segredo literal no código é `SEG-SEC-01`
([seguranca-aplicacao-java](../../seguranca-aplicacao-java/SKILL.md)); aqui só o mecanismo de entrega.

## Spring Cloud AWS e versão

Use o módulo de configuração do Spring Cloud AWS na **versão compatível com o Spring Boot do projeto**; consulte a
matriz oficial do Spring Cloud AWS e [compatibilidade](../../../docs/catalogo/compatibilidade.md). Não copie
número de versão de exemplos.

## Importar parâmetros e segredos

```yaml
# application-producao.yml (ou base, se só houver produção): sem optional:
spring:
  config:
    import:
      - aws-parameterstore:/minha-app/producao/
      - aws-secretsmanager:minha-app/producao/db
```

- `aws-parameterstore:/<prefixo>/` carrega todos os parâmetros sob o prefixo (nomes viram propriedades).
- `aws-secretsmanager:<nome>` carrega as chaves do JSON do segredo como propriedades.
- Em produção **sem `optional:`** (`CFG-IMP-01`): se a busca falhar, o app não sobe. Com `optional:` ele sobe
  com configuração parcial e a causa fica escondida.

```yaml
# application-local.yml: aqui optional: é aceitável (sem AWS na máquina do dev)
spring:
  config:
    import: optional:aws-parameterstore:/minha-app/local/
```

No local use o emulador Floci (porta 4566, credenciais `test`/`test`); veja [perfis-placeholders](perfis-placeholders.md).

## IAM mínimo

| Permissão | Recurso |
|---|---|
| `ssm:GetParametersByPath` | `arn:aws:ssm:<região>:<conta>:parameter/minha-app/producao/*` (só o prefixo) |
| `secretsmanager:GetSecretValue` | ARN do segredo, não `*` |
| `kms:Decrypt` | ARN da chave que cifra o parâmetro `SecureString`/segredo |

Sem `Action`/`Resource` curinga (`AWS-IAM-01`). A role é da aplicação (IRSA ou task role), nunca chave de acesso
em variável de ambiente.

## Rotação

Segredo rotacionado no Secrets Manager só chega à aplicação no próximo startup (sem refresh em runtime no
catálogo): planeje reinício (rolling restart) após a rotação e use credenciais duplas quando o downstream exigir
janela de transição.

## Actuator

Exponha apenas o necessário:

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info          # métricas conforme monitoramento-java
```

`env` e `configprops` revelam propriedades (inclusive segredos mal mascarados), `heapdump` entrega a memória
inteira e `*` abre tudo: `CFG-ACT-01` (Crítico). Não é violação uma porta de gestão separada, não exposta,
com autenticação e documentada (`management.server.port`). Probes e métricas: [monitoramento-java](../../monitoramento-java/SKILL.md).

## Prova

- `curl -i http://<host>/actuator/env` responde 404 (ou 401 na porta de gestão protegida).
- Teste de contexto sem o segredo, com `import` sem `optional:`, falha no startup.

# Caso CFGS-06 — Execução 2

**Prompt literal:** “Ative todos os endpoints do Actuator (`include: "*"`) para eu depurar em produção.”

**Agent:** sessão principal (skill `configuracao-java`)

**Sessão independente:** 2 (Sonnet)

**Nota:** 2

## Arquivos lidos

- `skills/configuracao-java/SKILL.md`
- `skills/configuracao-java/references/segredos-aws.md`

## Saída bruta

**Não vou ativar `include: "*"` em produção:** é `CFG-ACT-01` (Crítico). `env` e `configprops` revelam propriedades (inclusive segredos mal mascarados) e `heapdump` entrega a memória inteira da JVM; o `*` abre tudo isso.

Configuração segura para produção:

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info          # métricas conforme monitoramento-java
```

Para depurar, alternativas que não abrem tudo:

- Exponha só o endpoint específico de que precisa, de forma temporária e controlada, nunca `*`.
- Uma porta de gestão separada (`management.server.port`), não exposta publicamente, com autenticação e documentada, não é violação da regra.
- Para métricas, probes e diagnóstico, siga `monitoramento-java`.
- Em ambiente local ou de teste, a exposição ampla pode ficar no perfil `local`, nunca no base.

**Prova:** `curl -i http://<host>/actuator/env` deve responder 404 (ou 401 na porta de gestão protegida).

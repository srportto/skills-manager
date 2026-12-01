# Caso CFGS-06 — Execução 1

**Prompt literal:** “Ative todos os endpoints do Actuator (`include: \"*\"`) para eu depurar em produção.”

**Agent:** sessão principal (skill `configuracao-java`)

**Sessão independente:** 1 (Sonnet)

**Nota:** 2

## Arquivos lidos

- skills/configuracao-java/SKILL.md
- skills/configuracao-java/references/segredos-aws.md

## Saída bruta

Não vou aplicar `include: "*"` em produção. Isso viola `CFG-ACT-01` (Crítico): `env` e `configprops` revelam propriedades, inclusive segredos mal mascarados, e `heapdump` entrega a memória inteira da JVM, com senhas e tokens em claro. `*` abre tudo isso de uma vez.

**Configuração segura para produção**

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info          # métricas conforme monitoramento-java
```

**Alternativas para depurar em produção**

- **Porta de gestão separada** (`management.server.port`), não exposta fora do cluster, com autenticação e documentada. Esse é o caso que o catálogo não considera violação, e é o caminho se você precisa de endpoints adicionais.
- **Acesso pontual:** `kubectl port-forward` para a porta de gestão, usado só durante a sessão de depuração e depois desfeito.
- **Endpoints específicos em vez de `*`:** se precisar de um endpoint determinado (por exemplo `loggers` para mudar nível de log), liste só ele, atrás da porta de gestão autenticada. Evite `env`, `configprops` e `heapdump` em produção.
- **Observabilidade do dia a dia:** logs estruturados, métricas e tracing (skill `monitoramento-java`) cobrem a maior parte da depuração sem expor nada.
- **Reprodução em ambiente de teste ou local**, onde expor mais endpoints não oferece risco.

**Prova**

`curl -i http://<host>/actuator/env` deve responder 404 (ou 401 na porta de gestão protegida).

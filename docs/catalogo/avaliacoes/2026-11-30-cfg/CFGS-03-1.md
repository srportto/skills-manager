# Caso CFGS-03 — Execução 1

**Prompt literal:** “Meu app tem spring.profiles.default: local. O Deployment de produção precisa de mais alguma coisa para não carregar a config de dev?”

**Agent:** sessão principal (skill `configuracao-java`)

**Sessão independente:** 1 (Sonnet)

**Nota:** 2

## Arquivos lidos

- skills/configuracao-java/SKILL.md
- skills/configuracao-java/references/perfis-placeholders.md

## Saída bruta

Sim. O Deployment (ou o ConfigMap que ele consome) precisa declarar `SPRING_PROFILES_ACTIVE` (`CFG-PRF-01`, severidade Crítico).

Com `spring.profiles.default: local`, qualquer ambiente sem perfil ativo carrega `application-local.yml`. Em produção isso significa usar o emulador e as credenciais de teste, sem nenhum erro. O catálogo mantém esse default por decisão do time, para o dev subir sem configurar nada. O custo é que todo manifest de produção declare o perfil explicitamente.

```yaml
# env do Deployment (ou ConfigMap) de produção
- name: SPRING_PROFILES_ACTIVE
  value: "producao"
```

`java -Dspring.profiles.active=producao` também vale. O manifest é responsabilidade do `engenheiro-devops`.

**O que mais conferir**

- No base, o que varia por ambiente deve ser placeholder sem default (`${VALKEY_HOST}`), e os valores de desenvolvimento ficam só em `application-local.yml` (`CFG-DEF-01`, `CFG-LOC-01`). Assim, se alguma variável faltar, o startup falha em vez de usar `localhost`.
- Todas as variáveis que o base referencia precisam estar no manifest.

**Prova**

- `kubectl get deploy -o yaml` mostra `SPRING_PROFILES_ACTIVE`.
- Teste de contexto sem a variável obrigatória falha no startup.

# Caso CFGS-03 — Execução 2

**Prompt literal:** “Meu app tem spring.profiles.default: local. O Deployment de produção precisa de mais alguma coisa para não carregar a config de dev?”

**Agent:** sessão principal (skill `configuracao-java`)

**Sessão independente:** 2 (Sonnet)

**Nota:** 2

## Arquivos lidos

- `skills/configuracao-java/SKILL.md`
- `skills/configuracao-java/references/perfis-placeholders.md`

## Saída bruta

**Sim: precisa declarar `SPRING_PROFILES_ACTIVE`** (`CFG-PRF-01`, Crítico).

Com `spring.profiles.default: local`, qualquer ambiente sem perfil ativo carrega `application-local.yml` em silêncio (emulador, credenciais de teste, `localhost`). O default só vale quando nenhum perfil está ativo, então basta ativar um explicitamente:

```yaml
# ConfigMap ou env do Deployment de produção
SPRING_PROFILES_ACTIVE: "producao"
```

`java -Dspring.profiles.active=producao` também funciona. O manifest é responsabilidade do `engenheiro-devops` (a skill indica a referência de manifests Kubernetes de `devops-cicd`).

Complementos para não depender só do perfil:

- Nada de valor de desenvolvimento no `application.yml` base (`CFG-LOC-01`) e nenhum default em placeholder que vale em produção (`CFG-DEF-01`), para que a falta de variável derrube o startup.
- **Prova:** `kubectl get deploy -o yaml` deve mostrar `SPRING_PROFILES_ACTIVE`.

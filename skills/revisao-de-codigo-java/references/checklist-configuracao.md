# Checklist 15 — Configuração (placeholders, perfis, segredos, Actuator)

Leia este arquivo ao revisar `application*.yml`, manifests de deploy, classes de propriedades, `spring.config.import` e exposição do Actuator: onde cada valor mora, perfil explícito em produção e falha rápida.

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md).

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `CFG-DEF-01` | Placeholder com default em configuração ativa em produção | NÃO DEVE | Crítico | não | `${...:...}` em `application.yml` base, `application-prod*.yml` ou variável de manifest | `application-local.yml`/`-test.yml`; `${spring.application.name}` (propriedade do Spring, sem default) | Teste de contexto que sobe sem a variável e falha com `Could not resolve placeholder` |
| `CFG-PRF-01` | Manifest de produção sem `SPRING_PROFILES_ACTIVE` quando há `spring.profiles.default` | NÃO DEVE | Crítico | não | Deployment/task definition sem a variável (direta ou via ConfigMap) nem `-Dspring.profiles.active` | App sem `spring.profiles.default` e com falha no startup sem perfil | `kubectl get deploy -o yaml` mostra `SPRING_PROFILES_ACTIVE` |
| `CFG-LOC-01` | Valor de desenvolvimento fora de perfil local/test | DEVERIA | Importante; Crítico se credencial | não | `localhost`, `127.0.0.1`, porta de emulador, credencial de teste no `application.yml` base | Valor igual em todos os ambientes (ex.: limite de corpo) | `grep -n localhost application.yml` (e `127.0.0.1`, `:4566`) sem ocorrências |
| `CFG-PRP-01` | Configuração da aplicação em `@ConfigurationProperties` (record) com `@Validated`; sem `@Value` espalhado | DEVERIA | Importante | sim | `@Value("${app...}")` em várias classes; properties sem restrições de validação | Propriedade única do framework lida uma vez em `@Configuration` | `ApplicationContextRunner` com valor inválido falha no bind |
| `CFG-IMP-01` | `spring.config.import` remoto sem `optional:` em produção | NÃO DEVERIA | Importante | não | `spring.config.import: optional:aws-parameterstore:` no base/prod | `optional:` só em `application-local.yml` | Teste de contexto com a fonte remota indisponível falha no startup |
| `CFG-ACT-01` | Actuator expondo `env`, `configprops`, `heapdump` ou `*` sem proteção | NÃO DEVE | Crítico | não | `management.endpoints.web.exposure.include: "*"` ou com `env`/`configprops`/`heapdump` | Porta de gestão separada e não exposta, com autenticação, documentada | `curl -i /actuator/env` responde 404 (ou 401) |

## Onde está o mecanismo

- Perfis, placeholders e o perfil explícito (`CFG-DEF-01`, `CFG-PRF-01`, `CFG-LOC-01`): [perfis-placeholders](../../configuracao-java/references/perfis-placeholders.md).
- Propriedades tipadas e validadas (`CFG-PRP-01`): [propriedades-tipadas](../../configuracao-java/references/propriedades-tipadas.md).
- Import remoto, IAM e Actuator (`CFG-IMP-01`, `CFG-ACT-01`): [segredos-aws](../../configuracao-java/references/segredos-aws.md).
- Visão geral e tabela "onde o valor mora": [configuracao-java](../../configuracao-java/SKILL.md).

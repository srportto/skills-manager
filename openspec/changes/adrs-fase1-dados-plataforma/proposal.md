## Why

Os grupos 1a e 1b da fase 1 (arquivados em 2026-11-30) completaram `QCJ`, `EST`, `ERR`, `TST`, `MSG`, `RES`, `CON`
e `CCH`. Restam dados (`DAD`), observabilidade (`OBS`), segurança (`SEG`), runtime JVM em container (`JVM`) e AWS
(`AWS`): `DAD`, `SEG` e `AWS` não têm nenhuma regra registrada (as ADRs saem "pendentes no catálogo"), e `OBS`/`JVM`
têm só 5. As skills donas, porém, já ensinam essas regras em "MUST DO / MUST NOT DO", gotchas e "regras não
negociáveis" — inclusive as mais graves do catálogo (SQL concatenado, senha fraca, segredo no código,
`allowedOrigins("*")` com credenciais, IAM `*`). Esta change é o grupo 1c, que fecha a fase 1.

## What Changes

- **37 regras verificáveis novas**, todas promovidas do que as skills donas já ensinam:
  - `DAD` (10): N+1, `EAGER`/`@Data` em entidade, `JOIN FETCH` com `Pageable`, `@Transactional` em
    auto-invocação, unicidade por constraint, conflito concorrente (`@Version` → 409), réplica fora de decisão,
    migration expand/contract sem `ddl-auto: update`, orçamento de conexões somando réplicas, índice sem
    `CONCURRENTLY`.
  - `OBS` (4): tipo de métrica, log JSON com `traceId` no MDC, propagação `traceparent`, alerta por burn rate.
  - `SEG` (11): query parametrizada, hash de senha, segredo no código, CORS curinga com credenciais, CSRF,
    headers na `SecurityFilterChain`, validação de JWT, SSRF por allowlist, ownership (IDOR), desserialização
    Java, varredura de CVEs.
  - `JVM` (8): memória do container × heap, multi-stage, não-root, tag `latest`, graceful shutdown, readiness
    sem dependência compartilhada, Deployment sem probes, `requests`/`limits`.
  - `AWS` (4): IAM least-privilege, criptografia at rest/in transit, S3 sem acesso público, tags de custo.
- **Checklists novos em `revisao-de-codigo-java`**: `checklist-dados.md`, `checklist-seguranca.md`,
  `checklist-observabilidade.md` e `checklist-runtime-cloud.md` (JVM + AWS). As linhas existentes `OBS-CRD-01` e
  `JVM-PRB-01` mudam de arquivo com o mesmo ID; `OBS-LOG-*` ficam em `checklist-logs-arquitetura.md`.
- **Agents** `java-revisor` e `arquiteto-sistemas`: roteamento para os checklists novos.
- **`adr-padroes-java`**: filtro por tecnologia das áreas novas; as ADRs 10, 11 e 13 deixam de ser "pendentes no
  catálogo".
- **Skills donas**: citação do ID no trecho que ensina.
- **Validação**: `RegrasVerificaveisTest` exige os 37 IDs do grupo 1c.

## Capabilities

### New Capabilities
- `regras-dados-plataforma`: regras `DAD`, `OBS`, `SEG`, `JVM` e `AWS` da fase 1, checklist de cada uma, skill dona
  e filtro por tecnologia na geração de ADR.

### Modified Capabilities
<!-- Nenhuma: a regra de local (regras-verificaveis) já prevê checklist por assunto. -->

## Impact

- **Skills**: `revisao-de-codigo-java` (4 checklists novos, `checklist-testes-resiliencia.md`, `SKILL.md`),
  `adr-padroes-java` (`deteccao-stack.md`, `SKILL.md` se citar pendências), citações em `persistencia-jpa`,
  `banco-de-dados-performance`, `monitoramento-java`, `seguranca-aplicacao-java`, `devops-cicd`, `cloud-architect`.
- **Agents**: `java-revisor`, `arquiteto-sistemas` (só roteamento).
- **Validação**: `RegrasVerificaveisTest`.
- **Evals**: `revisao-de-codigo-java` e `adr-padroes-java`; `/exj:av` em Sonnet 5.5 (esforço medium).
- **Fora do escopo**: fase 2 — `CFG` (configuração, `${X:default}` em produção, Parameter Store), `CRG`, `CUS`,
  SNS, DynamoDB, runtime JVM além do que `devops-cicd` ensina (flags de GC, CDS), AWS de rede (gateway → VPC link
  → NLB, ownership da fila); lint automático; `Catalogo.AUXILIARES`.

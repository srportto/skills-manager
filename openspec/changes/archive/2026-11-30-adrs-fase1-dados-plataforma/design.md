## Context

Fase 1, grupo 1c (último). Regras só nos checklists de `revisao-de-codigo-java`, um arquivo por assunto quando
faltar; skill dona só cita o ID (regra do 1a). Hoje `DAD`, `SEG` e `AWS` não têm nenhuma regra; `OBS` tem
`OBS-LOG-01..03` (logs) e `OBS-CRD-01`; `JVM` tem `JVM-PRB-01`. Fontes nas skills donas:
- `persistencia-jpa`: Gotchas, Validação, `migrations-expand-contract.md`, `locking.md`, `replica-leitura.md`.
- `banco-de-dados-performance`: Gotchas, `orcamento-conexoes.md` (fonte única do orçamento), `indices.md`.
- `monitoramento-java`: MUST DO / MUST NOT DO, Gotchas.
- `seguranca-aplicacao-java`: Constraints (MUST DO / MUST NOT DO), Gotchas, `injecao.md`, `autenticacao-jwt.md`,
  `ssrf.md`, `controle-acesso.md`, `integridade-dependencias.md`, `configuracao-headers-cors.md`.
- `devops-cicd`: Gotchas, MUST DO / MUST NOT DO, "Regras não negociáveis" de `dockerfile-jvm.md`,
  `probes-graceful-shutdown.md`.
- `cloud-architect`: MUST DO / MUST NOT DO, `aws.md`.

## Goals / Non-Goals

**Goals:**
- Fechar a fase 1: todo assunto com skill dona passa a ter regras verificáveis.
- Tirar `DAD`, `SEG` e `AWS` do estado "pendente no catálogo".

**Non-Goals:**
- Fase 2: `CFG`, `CRG`, `CUS`, SNS, DynamoDB; runtime JVM além do que `devops-cicd` ensina (GC, CDS, AppCDS);
  AWS de rede (gateway → VPC link → NLB) e ownership da infra da fila.
- Mensagem interna em resposta de erro: já é `ERR-HTTP-01` ("500 técnico sem vazar detalhe").
- Rate limit em autenticação: coberto por `RES-QTA-01` + `RES-LIM-01`; não duplicar em `SEG`.
- `findAll()` sem paginação: já é `RES-PAG-01`.

## Decisions

### D1 — Quatro checklists novos
`checklist-dados.md` (`DAD`), `checklist-seguranca.md` (`SEG`), `checklist-observabilidade.md` (`OBS` de métricas,
tracing e alertas; recebe `OBS-CRD-01`) e `checklist-runtime-cloud.md` (`JVM` e `AWS`; recebe `JVM-PRB-01`).
`OBS-LOG-*` (incluindo o novo `OBS-LOG-04`) ficam em `checklist-logs-arquitetura.md`, onde o revisor já lê logs.
- *Alternativa:* `JVM` e `AWS` separados — descartada: ambos revisam artefatos de deploy (Dockerfile, manifests,
  IaC) e `AWS` tem só 4 regras; um arquivo por artefato revisado é mais útil ao revisor que um por prefixo.
- *Alternativa:* mover `OBS-LOG-*` para o checklist de observabilidade — descartada: os logs são revisados junto
  com o código de cada camada; mover não ajuda e mexe em linhas estáveis.

### D2 — Registro do grupo 1c

| ID | Regra (resumo) | Sev. base | Ajust. | Checklist | Skill dona (trecho) |
|---|---|---|---|---|---|
| `DAD-NMU-01` | Sem N+1 | Importante | não | dados | `persistencia-jpa` (`n-mais-um.md`, Validação) |
| `DAD-EAG-01` | Sem `EAGER` em coleção nem `@Data` em entidade | Importante | sim | dados | `persistencia-jpa` (Gotchas) |
| `DAD-PAG-01` | `JOIN FETCH` de coleção com `Pageable` | Importante | não | dados | `persistencia-jpa` (Gotchas) |
| `DAD-TRX-01` | `@Transactional` em auto-invocação | Importante; Crítico se protege dinheiro/estoque | não | dados | `persistencia-jpa` (Gotchas) |
| `DAD-UNQ-01` | Unicidade por constraint, não check-then-act | Crítico | não | dados | `persistencia-jpa` (Gotchas) |
| `DAD-LCK-01` | `@Version`/lock em atualização concorrente; 409 | Importante | não | dados | `persistencia-jpa` (Gotchas, `locking.md`) |
| `DAD-RPL-01` | Réplica em decisão ou read-your-writes | Crítico | não | dados | `persistencia-jpa` (Gotchas, `replica-leitura.md`) |
| `DAD-MIG-01` | Expand/contract; sem `ddl-auto: update` em produção | Importante; Crítico se remove coluna em uso | não | dados | `persistencia-jpa` (`migrations-expand-contract.md`); `seguranca-aplicacao-java` (`integridade-dependencias.md`) |
| `DAD-POL-01` | Orçamento de conexões somando réplicas; timeout de aquisição | Importante | não | dados | `banco-de-dados-performance` (`orcamento-conexoes.md`) |
| `DAD-IDX-01` | Índice sem `CONCURRENTLY`/Online DDL em tabela existente | Importante | não | dados | `banco-de-dados-performance` (Gotchas, `indices.md`) |
| `OBS-MET-01` | Counter × Gauge | Importante | não | observabilidade | `monitoramento-java` (MUST NOT, Gotchas) |
| `OBS-LOG-04` | Log JSON com `traceId` no MDC | Importante | sim | logs-arquitetura | `monitoramento-java` (MUST DO, Gotchas) |
| `OBS-TRC-01` | `traceparent` W3C propagado | Importante | sim | observabilidade | `monitoramento-java` (MUST DO) |
| `OBS-ALR-01` | Alerta por burn rate com `for` e runbook | Importante | sim | observabilidade | `monitoramento-java` (MUST DO, MUST NOT) |
| `SEG-SQL-01` | Entrada concatenada em query | Crítico | não | seguranca | `seguranca-aplicacao-java` (Constraints, `injecao.md`) |
| `SEG-SEN-01` | Hash de senha fraco/reversível | Crítico | não | seguranca | idem (`criptografia-senhas.md`) |
| `SEG-SEC-01` | Segredo no código/config versionada | Crítico | não | seguranca | idem (Constraints); `cloud-architect` (MUST NOT) |
| `SEG-COR-01` | CORS `*` com credenciais | Crítico | não | seguranca | idem (Constraints) |
| `SEG-CSR-01` | `csrf.disable()` com sessão por cookie | Crítico | não | seguranca | idem (Gotchas) |
| `SEG-HDR-01` | Headers na `SecurityFilterChain` | Importante | sim | seguranca | idem (Gotchas, `configuracao-headers-cors.md`) |
| `SEG-JWT-01` | Validação completa de JWT | Crítico | não | seguranca | idem (`autenticacao-jwt.md`) |
| `SEG-SSR-01` | SSRF sem allowlist | Crítico | não | seguranca | idem (`ssrf.md`) |
| `SEG-ACL-01` | IDOR | Crítico | não | seguranca | idem (`controle-acesso.md`) |
| `SEG-DSR-01` | Desserialização Java de dado do cliente | Crítico | não | seguranca | idem (`integridade-dependencias.md`) |
| `SEG-DEP-01` | Varredura de CVEs no CI | Importante | sim | seguranca | idem (`integridade-dependencias.md`) |
| `JVM-MEM-01` | Limite do container > heap | Importante | não | runtime-cloud | `devops-cicd` (MUST DO) |
| `JVM-IMG-01` | Multi-stage | Importante | sim | runtime-cloud | `devops-cicd` (`dockerfile-jvm.md`) |
| `JVM-IMG-02` | Não-root | Importante | não | runtime-cloud | idem |
| `JVM-TAG-01` | `latest` em produção | Importante | não | runtime-cloud | `devops-cicd` (MUST NOT) |
| `JVM-SHD-01` | Graceful shutdown coerente | Importante | não | runtime-cloud | `devops-cicd` (Gotchas, MUST DO) |
| `JVM-PRB-02` | Readiness com dependência compartilhada ou métrica de carga | Importante | não | runtime-cloud | `monitoramento-java` (MUST NOT) |
| `JVM-PRB-03` | Deployment sem probes | Crítico | não | runtime-cloud | `devops-cicd` (MUST NOT: "achado crítico") |
| `JVM-RES-01` | Sem `requests`/`limits` | Importante | não | runtime-cloud | `devops-cicd` (MUST NOT) |
| `AWS-IAM-01` | IAM curinga | Crítico | não | runtime-cloud | `cloud-architect` (MUST DO, `padroes-cloud.md`) |
| `AWS-ENC-01` | Criptografia at rest/in transit | Importante; Crítico com dado sensível | não | runtime-cloud | `cloud-architect` (MUST NOT, `aws.md`) |
| `AWS-S3-01` | S3 sem block public access | Crítico | não | runtime-cloud | `cloud-architect` (`aws.md`) |
| `AWS-TAG-01` | Tags de alocação de custo | Importante | sim | runtime-cloud | `cloud-architect` (MUST DO) |

Justificativas que fogem do óbvio:
- `DAD-NMU-01`, `DAD-PAG-01`, `DAD-POL-01`, `DAD-IDX-01` são `não`: o risco é queda do banco sob carga, não
  convenção de projeto.
- `JVM-IMG-02` e `JVM-TAG-01` são `não`: root amplia o impacto de uma invasão; `latest` torna o rollback não
  reproduzível.
- `AWS-TAG-01` é `sim`: o esquema de tags é convenção da organização; a ausência total é o achado.
- `SEG-SEC-01` cobre segredo literal; a gestão de configuração (`${X:default}`, Parameter Store) é `CFG`, fase 2.

### D3 — Filtro por tecnologia
Conforme o requisito "Filtro por tecnologia das áreas novas" da spec. Com as regras novas, ADR 10 (`DAD`),
11 (`AWS`) e 13 (`SEG`) deixam de ser "pendentes no catálogo"; continuam pendentes 02 (`CFG`), 15 (`CRG`) e
16 (`CUS`).

### D4 — Agents só roteiam
`java-revisor` (tabela de skills) e `arquiteto-sistemas` (linha "Regras verificáveis") passam a citar os quatro
checklists novos.

## Risks / Trade-offs

- [37 regras numa change] → mesma mecânica dos grupos anteriores (tabelas, teste, evals); revisão por prefixo.
- [Regras de IaC (AWS) cobradas em diff Java] → filtro por tecnologia: sem AWS, as regras não entram; o checklist
  diz quando ler (IaC, Dockerfile, manifests).
- [Muitas regras Críticas de segurança] → todas são "MUST NOT DO" explícitos da skill dona, com "Não é violação"
  para cortar falso positivo (ex.: `csrf.disable()` em API stateless com Bearer).
- [Mover `OBS-CRD-01` e `JVM-PRB-01`] → IDs inalterados; `RegrasVerificaveisTest` e `ReferenciasCatalogoTest`
  cobrem órfãos e links.

## Migration Plan

1. `RegrasVerificaveisTest` com os 37 IDs — RED.
2. Quatro checklists novos, `OBS-LOG-04` em `checklist-logs-arquitetura.md`, linhas movidas — GREEN.
3. `SKILL.md` (tabela e guia), agents, `deteccao-stack.md`, citações nas donas.
4. Evals, `verify`, commits, `/exj:av` em Sonnet 5.5 medium.
5. Rollback: reverter os commits.

## Open Questions

- Nenhuma.

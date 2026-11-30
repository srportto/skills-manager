# regras-dados-plataforma Specification

## Purpose
Regras verificáveis da fase 1, grupo 1c — dados (`DAD`), observabilidade (`OBS`), segurança (`SEG`), runtime JVM em container (`JVM`) e AWS (`AWS`): quais existem, em que checklist de `revisao-de-codigo-java` vivem (`checklist-dados.md`, `checklist-seguranca.md`, `checklist-observabilidade.md`, `checklist-runtime-cloud.md`, `checklist-logs-arquitetura.md`), a skill dona e o filtro por tecnologia na geração de ADR.

## Requirements
### Requirement: Regras de dados (DAD) da fase 1
O registro SHALL definir em `revisao-de-codigo-java/references/checklist-dados.md` as regras abaixo. Skills donas:
`persistencia-jpa` e `banco-de-dados-performance`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `DAD-NMU-01` | Sem N+1: número de queries não cresce com a lista | Importante | não |
| `DAD-EAG-01` | Sem `FetchType.EAGER` em coleção nem `@Data` em entidade | Importante | sim |
| `DAD-PAG-01` | `JOIN FETCH` de coleção com `Pageable` (paginação em memória) | Importante | não |
| `DAD-TRX-01` | `@Transactional` chamado por auto-invocação é ignorado | Importante (escala a Crítico se a atomicidade protege dinheiro ou estoque) | não |
| `DAD-UNQ-01` | Unicidade arbitrada por unique constraint, não por `existsBy` + `save` | Crítico | não |
| `DAD-LCK-01` | Atualização concorrente com `@Version` ou lock, conflito mapeado (409) | Importante | não |
| `DAD-RPL-01` | Leitura de réplica em decisão de negócio ou read-your-writes | Crítico | não |
| `DAD-MIG-01` | Migration expand/contract compatível com a versão em execução; sem `ddl-auto: update` em produção | Importante (escala a Crítico se remove coluna usada pela versão em execução) | não |
| `DAD-POL-01` | Σ réplicas máximas × pool + jobs ≤ orçamento do banco; timeout de aquisição | Importante | não |
| `DAD-IDX-01` | Índice em tabela existente sem `CONCURRENTLY` (PostgreSQL) ou Online DDL (MySQL) | Importante | não |

#### Scenario: Check-then-act de unicidade
- **WHEN** o use case faz `if (!repo.existsByEmail(email)) repo.save(cliente)` sem unique constraint
- **THEN** o achado é Crítico e cita `DAD-UNQ-01`

#### Scenario: Auto-invocação transacional
- **WHEN** um método público chama `this.debitar(...)` anotado com `@Transactional` na mesma classe
- **THEN** o achado cita `DAD-TRX-01`

### Requirement: Regras de observabilidade (OBS) da fase 1
O registro SHALL definir em `revisao-de-codigo-java/references/checklist-observabilidade.md` as regras abaixo, além
de receber `OBS-CRD-01` com ID e conteúdo inalterados. `OBS-LOG-01` a `OBS-LOG-03` continuam em
`checklist-logs-arquitetura.md`, que também recebe `OBS-LOG-04`. Skill dona: `monitoramento-java`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `OBS-MET-01` | Contagem cumulativa é Counter, não Gauge | Importante | não |
| `OBS-LOG-04` | Log estruturado JSON com `traceId` e ids de negócio no MDC | Importante | sim |
| `OBS-TRC-01` | `traceparent` (W3C) propagado entre serviços e mensagens | Importante | sim |
| `OBS-ALR-01` | Alerta por consumo do orçamento de erro, com `for` e runbook | Importante | sim |

#### Scenario: Gauge como contador
- **WHEN** o diff registra `Gauge` para "pedidos criados" incrementado a cada pedido
- **THEN** o achado é Importante e cita `OBS-MET-01`

### Requirement: Regras de segurança (SEG) da fase 1
O registro SHALL definir em `revisao-de-codigo-java/references/checklist-seguranca.md` as regras abaixo. Skill dona:
`seguranca-aplicacao-java`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `SEG-SQL-01` | Entrada concatenada em SQL/JPQL/HQL | Crítico | não |
| `SEG-SEN-01` | Senha com hash fraco, reversível ou em texto puro | Crítico | não |
| `SEG-SEC-01` | Segredo ou credencial no código ou em configuração versionada | Crítico | não |
| `SEG-COR-01` | `allowedOrigins("*")` com `allowCredentials(true)` | Crítico | não |
| `SEG-CSR-01` | `csrf.disable()` com autenticação por cookie de sessão | Crítico | não |
| `SEG-HDR-01` | Headers de segurança configurados na `SecurityFilterChain` | Importante | sim |
| `SEG-JWT-01` | JWT validado: assinatura, algoritmo fixo, `exp`, `iss` e `aud` | Crítico | não |
| `SEG-SSR-01` | URL de saída vinda do cliente sem allowlist (SSRF) | Crítico | não |
| `SEG-ACL-01` | Recurso acessado pelo id da URL sem verificar o dono pelo token (IDOR) | Crítico | não |
| `SEG-DSR-01` | Desserialização Java (`ObjectInputStream`) de dado do cliente | Crítico | não |
| `SEG-DEP-01` | Varredura de CVEs no CI com falha acima de limiar | Importante | sim |

#### Scenario: CORS curinga com credenciais
- **WHEN** a configuração tem `allowedOrigins("*")` e `allowCredentials(true)`
- **THEN** o achado é Crítico e cita `SEG-COR-01`

#### Scenario: IDOR
- **WHEN** `GET /pedidos/{id}` devolve o pedido pelo id sem comparar o dono com o usuário do token
- **THEN** o achado é Crítico e cita `SEG-ACL-01`

### Requirement: Regras de runtime JVM em container (JVM) da fase 1
O registro SHALL definir em `revisao-de-codigo-java/references/checklist-runtime-cloud.md` as regras abaixo, além
de receber `JVM-PRB-01` com ID e conteúdo inalterados. Skills donas: `devops-cicd` e `monitoramento-java`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `JVM-MEM-01` | Limite de memória do container acima do heap (`MaxRAMPercentage`), sem `-Xmx` acima do limite | Importante | não |
| `JVM-IMG-01` | Dockerfile multi-stage, runtime sem Maven/JDK | Importante | sim |
| `JVM-IMG-02` | Imagem final roda com usuário não-root | Importante | não |
| `JVM-TAG-01` | Tag `latest` em produção | Importante | não |
| `JVM-SHD-01` | `server.shutdown: graceful` e `terminationGracePeriodSeconds` > `preStop` + fase de shutdown | Importante | não |
| `JVM-PRB-02` | Readiness acoplada a dependência compartilhada por todas as réplicas ou a métrica de carga | Importante | não |
| `JVM-PRB-03` | Deployment sem liveness e readiness separadas | Crítico | não |
| `JVM-RES-01` | Container sem `resources.requests` e `limits` | Importante | não |

#### Scenario: Deployment sem probes
- **WHEN** o manifest `Deployment` não declara `livenessProbe` nem `readinessProbe`
- **THEN** o achado é Crítico e cita `JVM-PRB-03`

### Requirement: Regras de AWS (AWS) da fase 1
O registro SHALL definir em `checklist-runtime-cloud.md` as regras abaixo. Skill dona: `cloud-architect`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `AWS-IAM-01` | Policy da aplicação com `Action` ou `Resource` curinga | Crítico | não |
| `AWS-ENC-01` | Dado em repouso e em trânsito criptografado (S3, EBS, RDS, SQS) | Importante (escala a Crítico com dado sensível) | não |
| `AWS-S3-01` | Bucket sem bloqueio de acesso público | Crítico | não |
| `AWS-TAG-01` | Recurso sem tags de alocação de custo | Importante | sim |

#### Scenario: IAM curinga
- **WHEN** a policy Terraform da aplicação tem `"Action": "sqs:*"` e `"Resource": "*"`
- **THEN** o achado é Crítico e cita `AWS-IAM-01`

### Requirement: Filtro por tecnologia das áreas novas
`adr-padroes-java/references/deteccao-stack.md` SHALL declarar: `DAD-*` exige persistência relacional (`DAD-IDX-*`
e `DAD-MIG-*` exigem migrations versionadas); `SEG-COR-*`, `SEG-CSR-*`, `SEG-HDR-*`, `SEG-ACL-*` exigem camada web;
`SEG-JWT-*` exige JWT; `SEG-SEN-*` exige armazenamento de senha; `OBS-MET-*` e `OBS-ALR-*` exigem métricas;
`OBS-TRC-*` exige chamada ou mensagem entre serviços; `JVM-*` exige container (`JVM-SHD-*`, `JVM-PRB-*`,
`JVM-RES-*` e `JVM-TAG-*` exigem manifests Kubernetes); `AWS-*` exige AWS (`AWS-S3-*` exige S3).

#### Scenario: Serviço sem Kubernetes
- **WHEN** o `arquiteto-sistemas` (variante `padroes`) gera ADRs para um serviço com `Dockerfile` e sem manifests
- **THEN** a ADR 09 inclui `JVM-MEM-01`, `JVM-IMG-01` e `JVM-IMG-02` e não cita `JVM-PRB-03` nem `JVM-RES-01` pelo ID
  exato

### Requirement: Registro do grupo 1c garantido pela validação
`RegrasVerificaveisTest` SHALL exigir a definição dos 37 IDs deste grupo.

#### Scenario: ID do grupo removido
- **WHEN** a linha de `SEG-SQL-01` é apagada do checklist
- **THEN** `mvn -f validation/java/pom.xml verify` falha apontando o ID ausente do registro


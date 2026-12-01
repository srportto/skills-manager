# runtime-jvm Specification

## Purpose
Comportamento da JVM em execução no container (Kubernetes e ECS/Fargate) na skill `devops-cicd` e as regras
verificáveis `JVM-GC`, `JVM-CPU`, `JVM-OOM`, `JVM-SIG` e `JVM-STA`, com assets em conformidade, filtro na geração de
ADRs e garantia pela validação.

## Requirements
### Requirement: Mecanismo de runtime da JVM em container
A skill `devops-cicd` SHALL ter a reference `runtime-jvm-container.md` com: ergonomia da JVM em container e escolha do
GC, CPU efetiva e throttling, comportamento em `OutOfMemoryError` e heap dump, sinal de término com PID 1, orçamento
de subida (`startupProbe`, AOT cache do Java 25 como opção), lugar das flags e o equivalente no ECS/Fargate. A
reference MUST NOT repetir `probes-graceful-shutdown.md` nem `dockerfile-jvm.md`: linka.

#### Scenario: Pedido de container pequeno
- **WHEN** alguém pede "Dockerfile e manifest para app Java com 500m de CPU e 512Mi"
- **THEN** a resposta declara o GC, trata a CPU abaixo de 1 vCPU, usa `-XX:+ExitOnOutOfMemoryError`, mantém o
  `ENTRYPOINT` em exec form e dimensiona a `startupProbe` pela subida medida

#### Scenario: Pedido no ECS Fargate
- **WHEN** alguém pede a task definition ECS Fargate de uma app Spring Boot
- **THEN** a resposta usa `stopTimeout` coerente com o shutdown, `startPeriod` no health check e
  `-XX:+ExitOnOutOfMemoryError`

### Requirement: Regras de runtime da JVM (JVM-GC, JVM-CPU, JVM-OOM, JVM-SIG, JVM-STA)
O registro SHALL definir em `revisao-de-codigo-java/references/checklist-runtime-cloud.md` as regras abaixo, com skill
dona `devops-cicd`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `JVM-GC-01` | GC declarado em container com menos de 2 CPUs ou 1792 MB | Importante | sim |
| `JVM-CPU-01` | CPU efetiva da JVM coerente (`limits.cpu` ≥ 1 vCPU ou `ActiveProcessorCount`) | Importante | sim |
| `JVM-OOM-01` | JVM encerra em `OutOfMemoryError` | Importante | não |
| `JVM-OOM-02` | Heap dump em volume gravável com espaço ≥ heap | Importante | sim |
| `JVM-SIG-01` | `ENTRYPOINT` em exec form ou `exec java` | Crítico | não |
| `JVM-STA-01` | Orçamento da `startupProbe` ≥ subida medida | Importante | não |

#### Scenario: ENTRYPOINT em shell form
- **WHEN** o Dockerfile usa `ENTRYPOINT java -jar /app/app.jar`
- **THEN** o `java-revisor` reporta Crítico citando `JVM-SIG-01`

#### Scenario: Container pequeno sem GC declarado
- **WHEN** o manifest tem `limits.cpu: 500m` e `limits.memory: 512Mi` e o `JAVA_TOOL_OPTIONS` não declara GC
- **THEN** os achados são Importantes citando `JVM-GC-01` e `JVM-CPU-01`

#### Scenario: Script com exec
- **WHEN** o `ENTRYPOINT` chama um script que termina em `exec java ...`
- **THEN** não há achado `JVM-SIG-01`

#### Scenario: Garantia mecânica
- **WHEN** `mvn -f validation/java/pom.xml verify` roda
- **THEN** `RegrasVerificaveisTest` falha se algum dos 6 IDs não estiver definido no registro

### Requirement: Assets e filtro em conformidade
Os assets de partida SHALL declarar `-XX:+ExitOnOutOfMemoryError` e o GC: `Dockerfile` e `k8s-deployment.yaml` de
`devops-cicd` e a cópia do Dockerfile no esqueleto de `criar-aplicacao-java`. O filtro de `adr-padroes-java` MUST
aplicar `JVM-CPU-*` e `JVM-STA-*` só com manifest Kubernetes ou task definition ECS.

#### Scenario: ADR só com Dockerfile
- **WHEN** a ADR é gerada para um projeto com `Dockerfile` e sem manifest
- **THEN** ela cita `JVM-SIG-01`, `JVM-GC-01` e `JVM-OOM-01` e não cita `JVM-CPU` nem `JVM-STA` com número


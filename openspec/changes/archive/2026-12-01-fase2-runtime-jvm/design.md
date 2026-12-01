## Context

Fase 2, change 7 (última): runtime JVM em container. `devops-cicd` já tem `dockerfile-jvm.md` (multi-stage, não-root,
`MaxRAMPercentage`), `kubernetes-manifests.md` e `probes-graceful-shutdown.md` (memória, orçamento de shutdown,
semântica das probes). O `checklist-runtime-cloud.md` define `JVM-MEM-01`, `JVM-IMG-01/02`, `JVM-TAG-01`,
`JVM-SHD-01`, `JVM-PRB-01..03` e `JVM-RES-01`. Falta o que acontece **com a JVM rodando**: ergonomia em container
pequeno, CPU efetiva, `OutOfMemoryError`, sinal de término, orçamento de subida, e o ECS como alvo. As regras novas
cobrem só isso.

## Goals / Non-Goals

**Goals:**
- Reference acionável do runtime da JVM em container (Kubernetes e ECS/Fargate), com antes/depois.
- 6 regras sem repetir `JVM-MEM-01`, `JVM-RES-01`, `JVM-SHD-01` nem `JVM-PRB-*`.
- Assets de partida já em conformidade (`ExitOnOutOfMemoryError`).

**Non-Goals:**
- Tuning fino de GC por latência, GraalVM native image, CRaC.
- Métricas e JFR da JVM (`monitoramento-java`), virtual threads (`CON-*`).
- Terraform de cluster ou de ECS (`terraform-engineer` é auxiliar).

## Decisions

### D1 — Reference nova `runtime-jvm-container.md` em `devops-cicd`
`devops-cicd` é a dona de Dockerfile e manifests e já define `JVM-*`; uma skill nova só para runtime duplicaria o
contexto de container. Alternativa descartada: ampliar `probes-graceful-shutdown.md` — o arquivo trata ciclo de vida
do pod e passaria do tamanho útil. O `SKILL.md` ganha a linha no guia de references, uma linha na tabela de variantes
(`docker` e `k8s`) e itens em MUST DO.

| Seção | Conteúdo | Regra |
|---|---|---|
| Ergonomia | a JVM lê a cota do cgroup (memória e CPU); abaixo de 2 CPUs ou de 1792 MB ela não se considera "server class" e escolhe SerialGC (até o JDK 25 — conferir a versão em uso); declarar `-XX:+UseG1GC` (padrão) ou `-XX:+UseZGC` (latência, geracional) | `JVM-GC-01` |
| CPU | `availableProcessors()` segue `limits.cpu` (JDK 19+ ignora `requests`/shares); sem limite, a JVM vê todos os núcleos do nó e superdimensiona GC, JIT e `ForkJoinPool`; abaixo de 1 vCPU o throttling por cota alonga subida e pausas | `JVM-CPU-01` |
| OOM | `-XX:+ExitOnOutOfMemoryError` para o orquestrador reiniciar em vez de manter réplica zumbi; heap dump opcional em volume gravável pelo usuário não-root, com espaço ≥ heap, tratado como dado sensível (`SEG-SEN-01`) | `JVM-OOM-01`, `JVM-OOM-02` |
| Sinal | `ENTRYPOINT` em exec form (JSON) ou script com `exec java`; shell form e `sh -c` sem `exec` deixam o shell como PID 1, o SIGTERM não chega à JVM e o graceful shutdown (`JVM-SHD-01`) nunca roda | `JVM-SIG-01` |
| Subida | `startupProbe` com `failureThreshold × periodSeconds` ≥ subida medida (p99, com o limite de CPU de produção) + margem; ECS: `healthCheck.startPeriod` e `health_check_grace_period_seconds`; AOT cache do Java 25 (`-XX:AOTCacheOutput` no treino, `-XX:AOTCache` na execução) como opção para encurtar a subida, sem regra | `JVM-STA-01` |
| Flags | um único lugar por ambiente: `ENTRYPOINT` para o padrão da imagem, `JAVA_TOOL_OPTIONS` no manifest para o ajuste por ambiente; a JVM imprime `Picked up JAVA_TOOL_OPTIONS` no log | — |
| ECS/Fargate | `memory` da task como limite rígido (vale `JVM-MEM-01`), `cpu` da task como cota (vale `JVM-CPU-01`), `stopTimeout` (padrão 30 s, máximo 120 s) no lugar de `terminationGracePeriodSeconds` para `JVM-SHD-01` | — |

### D2 — Registro `JVM-GC`, `JVM-CPU`, `JVM-OOM`, `JVM-SIG`, `JVM-STA`

| ID | Regra | Nível | Sev. | Ajust. | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `JVM-GC-01` | Coletor de lixo declarado explicitamente em container com menos de 2 CPUs ou menos de 1792 MB | DEVERIA | Importante | sim | `limits.cpu` < 2 ou `limits.memory` < 1792Mi (ou `cpu`/`memory` da task ECS) sem `-XX:+Use*GC` no `ENTRYPOINT`/`JAVA_TOOL_OPTIONS` | SerialGC escolhido e declarado para job curto ou ferramenta de linha de comando | `jcmd 1 VM.flags` ou log de subida com `-Xlog:gc` mostrando o coletor |
| `JVM-CPU-01` | CPU efetiva da JVM coerente com o container: `limits.cpu` ≥ 1 vCPU, ou sem limite de CPU com `-XX:ActiveProcessorCount` explícito | DEVERIA | Importante | sim | `limits.cpu` abaixo de `1000m` em serviço com tráfego; container sem `limits.cpu` e sem `ActiveProcessorCount` | Job batch ou sidecar sem tráfego com subida lenta aceita | `container_cpu_cfs_throttled_periods_total` baixo sob carga; `Runtime.availableProcessors()` logado na subida |
| `JVM-OOM-01` | JVM encerra em `OutOfMemoryError` (`-XX:+ExitOnOutOfMemoryError` ou `CrashOnOutOfMemoryError`) | DEVERIA | Importante | não | `ENTRYPOINT`/`JAVA_TOOL_OPTIONS` sem a flag; `catch (OutOfMemoryError ...)` que segue executando | Processo de linha de comando que já termina no erro | Teste com heap mínimo: o container sai com código diferente de 0 e é reiniciado |
| `JVM-OOM-02` | Heap dump, quando habilitado, gravado em volume com espaço ≥ heap e permissão do usuário não-root | DEVERIA | Importante | sim | `-XX:+HeapDumpOnOutOfMemoryError` sem `HeapDumpPath`, ou com caminho no filesystem da imagem/raiz; `readOnlyRootFilesystem: true` sem volume para o dump | Heap dump desabilitado por política de dado sensível, documentado | Teste com heap mínimo gerando o `.hprof` no volume |
| `JVM-SIG-01` | `ENTRYPOINT` em exec form ou script com `exec java`, para o SIGTERM chegar à JVM | NÃO DEVE | Crítico | não | `ENTRYPOINT java ...` (shell form); `sh -c "java ..."` sem `exec`; `command` do manifest com `sh -c` sem `exec` | Init mínimo (`tini`, `dumb-init`) como PID 1 repassando sinais | `docker stop` com log de shutdown gracioso do Spring antes do fim do prazo |
| `JVM-STA-01` | `startupProbe` (ou `startPeriod` no ECS) com orçamento maior ou igual à subida medida com o limite de CPU de produção | DEVERIA | Importante | não | Deployment sem `startupProbe` e liveness com `initialDelaySeconds` menor que a subida; `failureThreshold × periodSeconds` abaixo da subida medida | Aplicação com subida medida abaixo do primeiro período da liveness | Rollout com o limite de CPU de produção sem reinício por liveness (`kubectl get pods` com `RESTARTS` 0) |

Justificativa do Crítico: `JVM-SIG-01` anula o graceful shutdown inteiro — toda troca de pod vira SIGKILL com
requisições e mensagens em andamento perdidas. As Importantes usam DEVERIA (exigência do `RegrasVerificaveisTest`).

### D3 — Assets em conformidade
`k8s-deployment.yaml` passa a `JAVA_TOOL_OPTIONS: "-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"`; o
`Dockerfile` (e a cópia idêntica do esqueleto) ganha a mesma flag no `ENTRYPOINT`. O asset tem `limits.cpu: 1000m` e
`limits.memory: 768Mi` → cai em SerialGC por ergonomia: o asset declara `-XX:+UseG1GC` também, para não ensinar a
violação de `JVM-GC-01`. A `startupProbe` do asset (120 s) já atende `JVM-STA-01`.

### D4 — Filtro e roteamento
`deteccao-stack.md`: `JVM-GC-*`, `JVM-OOM-*` e `JVM-SIG-*` valem com `Dockerfile` ou manifest; `JVM-CPU-*` e
`JVM-STA-*` exigem manifest Kubernetes ou task definition ECS. `checklist-runtime-cloud.md` ganha as 6 linhas e o item
em "Onde está o mecanismo". `engenheiro-devops` aponta a reference nas variantes `docker` e `k8s`; `java-revisor`
cita a reference no foco de runtime (prosa, sem tabela, se `devops-cicd` não estiver no frontmatter `skills`).

## Risks / Trade-offs

- [Sobreposição com `JVM-SHD-01`] → `JVM-SHD-01` é o orçamento de tempo; `JVM-SIG-01` é o sinal chegar à JVM.
- [Sobreposição com `JVM-RES-01`] → `JVM-RES-01` exige o bloco `resources`; `JVM-CPU-01` trata o valor de CPU visto
  pela JVM e permite a escolha de não limitar CPU com `ActiveProcessorCount`.
- [Limiar de ergonomia pode mudar em JDK futuro] → a reference diz "até o JDK 25, conferir a versão"; a regra pede GC
  declarado, o que continua correto se o padrão mudar.
- [Heap dump expõe dado sensível] → `JVM-OOM-02` é ajustável e a reference linka `SEG-SEN-01`.
- [Assets mudam o esqueleto] → `mvn -f examples/java/pom.xml verify` reconstrói a imagem; sem Docker, a prova fica
  pendente registrada.

## Migration Plan

1. `RegrasVerificaveisTest` com os 6 IDs — RED.
2. Reference, checklist e assets — GREEN.
3. Filtro, roteamento, evals, `verify`, commits, `/exj:av` em Sonnet 5.5 medium.
4. Rollback: reverter os commits.

## Open Questions

- Nenhuma.

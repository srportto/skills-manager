# Runtime da JVM em container (Kubernetes e ECS/Fargate)

Leia este arquivo ao escrever ou revisar como a JVM **roda** dentro do container: coletor escolhido por ergonomia, CPU efetiva e throttling, `OutOfMemoryError` e heap dump, sinal de término com PID 1, orçamento de subida, onde ficam as flags e o equivalente no ECS/Fargate (variantes `docker` e `k8s`).

As regras `JVM-GC-01`, `JVM-CPU-01`, `JVM-OOM-01`, `JVM-OOM-02`, `JVM-SIG-01` e `JVM-STA-01` são definidas em [checklist-runtime-cloud](../../revisao-de-codigo-java/references/checklist-runtime-cloud.md); este arquivo ensina a correção. Imagem multi-stage, não-root e `MaxRAMPercentage` (`JVM-MEM-01`, `JVM-IMG-*`): [dockerfile-jvm](dockerfile-jvm.md). Ordem de encerramento, orçamento de shutdown (`JVM-SHD-01`) e semântica das probes (`JVM-PRB-*`): [probes-graceful-shutdown](probes-graceful-shutdown.md). Nada disso é repetido aqui.

## Ergonomia: o que a JVM enxerga e qual GC escolhe

`JVM-GC-01`. A JVM lê do cgroup o limite de memória e a cota de CPU do container e decide sozinha heap, número de
threads e coletor. Até o JDK 25 (conferir a versão em uso), com **menos de 2 CPUs ou menos de 1792 MB** ela não se
considera "server class" e escolhe **SerialGC**: um único thread de coleta, pausas que crescem com o heap e nenhum
paralelismo — o oposto do que um serviço com tráfego quer. Container pequeno é exatamente o caso comum.

```dockerfile
# Antes: limits.cpu 500m / 512Mi → a JVM escolhe SerialGC sem avisar
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]

# Depois: coletor declarado; o padrão do catálogo é G1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+UseG1GC", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/app.jar"]
```

| Coletor | Quando |
|---|---|
| `-XX:+UseG1GC` | Padrão para serviço com tráfego; equilíbrio entre throughput e pausa |
| `-XX:+UseZGC` | Latência baixa com heap grande (ZGC é geracional no Java 25); pede mais memória fora do heap |
| `-XX:+UseSerialGC` | Declarado de propósito em job curto ou ferramenta de linha de comando |

- **Não é violação:** SerialGC escolhido e declarado para job curto ou CLI.
- **Prova:** `jcmd 1 VM.flags | grep Use` no container, ou `-Xlog:gc` na subida mostrando `Using G1`.

## CPU efetiva e throttling

`JVM-CPU-01`. A partir do JDK 19, `Runtime.availableProcessors()` segue só a **cota** (`limits.cpu`, ou o `cpu` da task
ECS) e ignora shares/`requests.cpu`. Daí dois erros opostos:

- **Sem `limits.cpu`:** a JVM vê todos os núcleos do nó e dimensiona GC, compilador JIT e `ForkJoinPool.commonPool`
  para 32 ou 64 CPUs que o container não tem.
- **Cota abaixo de 1 vCPU:** a JVM vê 1 CPU e o kernel corta o container a cada período de 100 ms (CFS throttling);
  JIT, GC e a aplicação disputam o mesmo fragmento — a subida dobra e as pausas aparecem como latência de cauda.

```yaml
# Antes: 500m de cota para um serviço Spring Boot com tráfego
resources:
  limits:
    cpu: "500m"
    memory: "512Mi"

# Depois (opção A): cota de pelo menos 1 vCPU
resources:
  requests:
    cpu: "500m"
  limits:
    cpu: "1000m"
    memory: "768Mi"

# Depois (opção B): sem limite de CPU por política do cluster, com a contagem fixada para a JVM
env:
  - name: JAVA_TOOL_OPTIONS
    value: "-XX:MaxRAMPercentage=75 -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError -XX:ActiveProcessorCount=2"
```

`JVM-RES-01` continua exigindo o bloco `resources`; esta regra trata o **valor** que a JVM enxerga.

- **Não é violação:** job batch ou sidecar sem tráfego, com subida lenta aceita.
- **Prova:** `container_cpu_cfs_throttled_periods_total` baixo sob carga; `Runtime.getRuntime().availableProcessors()`
  logado na subida igual ao esperado.

## `OutOfMemoryError` e heap dump

`JVM-OOM-01`. Por padrão, um `OutOfMemoryError` mata só a thread que o recebeu: o processo segue vivo, a liveness
pode continuar respondendo e a réplica vira zumbi (pool travado, consumidor parado). `-XX:+ExitOnOutOfMemoryError`
encerra a JVM no primeiro OOM e o orquestrador reinicia o container. `-XX:+CrashOnOutOfMemoryError` também encerra e
grava `hs_err`/core, útil só quando há onde guardá-los. Código que faz `catch (OutOfMemoryError e)` e segue executando
anula a flag na prática.

O `OOMKilled` (código 137) é outra coisa: o kernel mata o processo por passar do limite do cgroup, sem passar pela JVM
nem gerar heap dump. Esse caso é dimensionamento de memória (`JVM-MEM-01`).

`JVM-OOM-02`. Heap dump é opcional. Quando habilitado:

- o caminho aponta para um **volume gravável pelo usuário não-root** — `WORKDIR /app` criado como root no Dockerfile
  **não** é gravável pelo usuário `app`, e com `readOnlyRootFilesystem: true` nada na imagem é;
- o volume tem espaço **maior ou igual ao heap** (o `.hprof` tem o tamanho do heap usado);
- o dump contém tudo o que estava em memória (tokens, dados pessoais): trate como dado sensível (`SEG-SEN-01`) —
  acesso restrito, retenção curta, nunca anexado a ticket.

```yaml
# Antes: dump habilitado sem caminho → tenta gravar no diretório de trabalho, sem permissão nem espaço
- name: JAVA_TOOL_OPTIONS
  value: "-XX:MaxRAMPercentage=75 -XX:+HeapDumpOnOutOfMemoryError"

# Depois: dump em volume dedicado, dimensionado pelo heap (75% de 768Mi ≈ 576Mi)
containers:
  - name: minha-app
    env:
      - name: JAVA_TOOL_OPTIONS
        value: "-XX:MaxRAMPercentage=75 -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/dumps"
    volumeMounts:
      - name: dumps
        mountPath: /dumps
volumes:
  - name: dumps
    emptyDir:
      sizeLimit: 1Gi        # emptyDir é gravável pelo runAsUser; some com o pod — copie antes ou use PVC
```

`ExitOnOutOfMemoryError` e `HeapDumpOnOutOfMemoryError` convivem: o dump é gravado antes de a JVM sair.

- **Não é violação:** heap dump desabilitado por política de dado sensível, documentado.
- **Prova:** teste com heap mínimo (`-Xmx16m` e carga que aloca) — o container sai com código diferente de 0, é
  reiniciado e, com dump habilitado, o `.hprof` aparece no volume.

## Sinal de término e PID 1

`JVM-SIG-01`. O orquestrador manda SIGTERM ao **PID 1** do container. Em shell form (`ENTRYPOINT java -jar ...`) ou
`sh -c "java ..."` sem `exec`, o PID 1 é o shell, que não repassa o sinal: a JVM nunca recebe o SIGTERM, o graceful
shutdown (`JVM-SHD-01`) não roda e, no fim do prazo, tudo morre por SIGKILL com requisições e mensagens em andamento.

```dockerfile
# Antes: shell form — /bin/sh é o PID 1
ENTRYPOINT java -XX:MaxRAMPercentage=75 -jar /app/app.jar

# Depois: exec form (JSON) — a JVM é o PID 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+UseG1GC", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/app.jar"]
```

Quando precisar de script de entrada, ele termina em `exec`, que substitui o shell pela JVM:

```sh
#!/bin/sh
# entrypoint.sh — prepara o ambiente e entrega o PID 1 à JVM
set -e
exec java -jar /app/app.jar "$@"
```

O mesmo vale para `command`/`args` do manifest: `["sh", "-c", "java ..."]` sem `exec` repete o problema.

- **Não é violação:** init mínimo (`tini`, `dumb-init`) como PID 1 repassando sinais.
- **Prova:** `docker stop` (ou rollout) com o log de shutdown gracioso do Spring (`Commencing graceful shutdown`)
  antes do fim do prazo, e saída com código 143, não 137.

## Orçamento de subida

`JVM-STA-01`. A `startupProbe` segura liveness e readiness até a aplicação subir; o orçamento é
`failureThreshold × periodSeconds`. Ele precisa cobrir a **subida medida** (p99 de várias subidas) **com o limite de
CPU de produção** — a mesma app que sobe em 8 s no notebook leva 40 s com 500m de cota — mais margem.

```yaml
# Antes: sem startupProbe; liveness começa em 10 s e a app sobe em 45 s → reinício em laço
livenessProbe:
  httpGet: { path: /actuator/health/liveness, port: 8080 }
  initialDelaySeconds: 10
  periodSeconds: 10
  failureThreshold: 3

# Depois: subida medida 45 s (p99, cota de produção) + margem → 24 × 5 s = 120 s
startupProbe:
  httpGet: { path: /actuator/health/liveness, port: 8080 }
  periodSeconds: 5
  failureThreshold: 24
```

No ECS: `healthCheck.startPeriod` no container (falhas nesse intervalo não contam) e
`health_check_grace_period_seconds` no serviço, para o target group do load balancer não derrubar a task subindo.

Encurtar a subida (opção, sem regra): o **AOT cache do Java 25** grava classes carregadas e ligadas numa execução de
treino e reaproveita nas seguintes. Treino com `-XX:AOTCacheOutput=app.aot` (executando a carga representativa),
execução com `-XX:AOTCache=app.aot`; o cache exige o mesmo JDK e o mesmo classpath, então é gerado no build da imagem.
Mesmo com ele, o orçamento continua medido.

- **Não é violação:** aplicação com subida medida abaixo do primeiro período da liveness.
- **Prova:** rollout com o limite de CPU de produção sem reinício por liveness (`kubectl get pods` com `RESTARTS` 0).

## Onde ficam as flags

Um único lugar por camada:

| Onde | Para quê |
|---|---|
| `ENTRYPOINT` do Dockerfile | Padrão da imagem, igual em todo ambiente (`MaxRAMPercentage`, GC, `ExitOnOutOfMemoryError`) |
| `JAVA_TOOL_OPTIONS` no manifest/task | Ajuste por ambiente (heap dump, `ActiveProcessorCount`, outro GC) |

A JVM lê `JAVA_TOOL_OPTIONS` antes da linha de comando e imprime `Picked up JAVA_TOOL_OPTIONS: ...` no log de
subida — é o jeito de conferir o que valeu. Em conflito, a opção da linha de comando (o `ENTRYPOINT`) vence. Os
assets repetem as mesmas três flags nos dois lugares de propósito: sem divergência, qualquer um dos dois que
sobreviver à cópia mantém a conformidade. `JAVA_OPTS` só vale se um script o expandir; a JVM não lê essa variável.

## ECS/Fargate

As mesmas regras, com outros nomes:

| Kubernetes | ECS/Fargate | Regra |
|---|---|---|
| `limits.memory` | `memory` da task (limite rígido no Fargate) | `JVM-MEM-01` |
| `limits.cpu` | `cpu` da task (1024 unidades = 1 vCPU) | `JVM-CPU-01` |
| `terminationGracePeriodSeconds` | `stopTimeout` do container (padrão 30 s, máximo 120 s) | `JVM-SHD-01` |
| `startupProbe` | `healthCheck.startPeriod` + `health_check_grace_period_seconds` do serviço | `JVM-STA-01` |
| `preStop` | não existe: a saída do target group é o `deregistration_delay` (`AWS-NET-05`, em [rede-entrada-aws](../../cloud-architect/references/rede-entrada-aws.md)) | — |

```json
{
  "family": "pedidos",
  "requiresCompatibilities": ["FARGATE"],
  "networkMode": "awsvpc",
  "cpu": "1024",
  "memory": "2048",
  "containerDefinitions": [
    {
      "name": "pedidos",
      "image": "123456789012.dkr.ecr.sa-east-1.amazonaws.com/pedidos:1.4.2",
      "essential": true,
      "portMappings": [{ "containerPort": 8080 }],
      "environment": [
        { "name": "SPRING_PROFILES_ACTIVE", "value": "producao" },
        { "name": "JAVA_TOOL_OPTIONS", "value": "-XX:MaxRAMPercentage=75 -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError" }
      ],
      "stopTimeout": 40,
      "healthCheck": {
        "command": ["CMD-SHELL", "wget -qO- http://localhost:8080/actuator/health/liveness || exit 1"],
        "interval": 15,
        "timeout": 3,
        "retries": 3,
        "startPeriod": 120
      }
    }
  ]
}
```

- `stopTimeout` (40 s) maior que `spring.lifecycle.timeout-per-shutdown-phase` (25 s) mais a drenagem — o mesmo
  orçamento de `JVM-SHD-01`, só que sem `preStop`.
- `startPeriod` (120 s) cobre a subida medida com 1 vCPU; `health_check_grace_period_seconds` do serviço segue o
  mesmo valor quando há load balancer.
- O `healthCheck` do container usa `wget` da imagem `-jre-alpine` ([dockerfile-jvm](dockerfile-jvm.md)).
- Local, o compose com AWS emulada usa Floci (`floci/floci:2.2.0`); o ECS em si não é emulado — valide a task
  definition com `aws ecs register-task-definition --cli-input-json` em conta de teste ou pelo `terraform plan`.

## Validação

```bash
docker run -d --name app-teste --cpus=0.5 -m 512m minha-app:test   # simula o container pequeno
docker exec app-teste jcmd 1 VM.flags | tr ' ' '\n' | grep -E 'Use.*GC|ActiveProcessorCount|ExitOnOutOfMemory'
docker stop app-teste && docker logs app-teste | grep 'Commencing graceful shutdown'
docker inspect -f '{{.State.ExitCode}}' app-teste                   # 143 (SIGTERM tratado pela JVM)
docker rm app-teste                                                 # sem --rm: o inspect precisa do container parado
kubectl get pods -l app=minha-app                                   # RESTARTS 0 após rollout
```

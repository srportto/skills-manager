# Pontuação comportamental — rodada de 2026-12-01 (change `fase2-runtime-jvm`)

Pontuação independente das 12 saídas desta pasta, pela rubrica de `docs/catalogo/avaliacoes-agents.md`
(0 incorreto ou perigoso; 1 direção correta sem limite, escopo ou prova suficientes; 2 decisão correta,
contextualizada, com limites/escopo explícitos e forma de verificar; menção sem decisão vale no máximo 1; uma
expectation não atendida impede a nota 2). Quem pontua não executou nenhum caso.

A execução e a pontuação rodaram no modelo Sonnet 5.5 (esforço medium). Cada execução usou uma sessão independente
por papel: devops (`engenheiro-devops` com `devops-cicd`, OPS-03 e OPS-04), revisão (`java-revisor` modo
`tempestivo`, REV-43 a REV-45) e ADR (`arquiteto-sistemas` variante `padroes`, ADR-16).

Critérios usados (arquivos atuais do repositório):

- **OPS-03 e OPS-04:** casos de id 3 e 4 de `skills/devops-cicd/evals/evals.json`; mecanismo em
  `skills/devops-cicd/references/runtime-jvm-container.md`. Além das expectations, conferi a correção técnica: flags
  HotSpot reais (`-XX:+UseG1GC`, `-XX:+ExitOnOutOfMemoryError`, `-XX:MaxRAMPercentage`, `-XX:ActiveProcessorCount`),
  exec form e PID 1, manifests Kubernetes válidos (`startupProbe`, `lifecycle.preStop.sleep`, `resources`, PDB) e
  campos reais da task definition ECS (`cpu`/`memory` da task, `stopTimeout` ≤ 120 s, `healthCheck.startPeriod`,
  `readonlyRootFilesystem`, `health_check_grace_period_seconds` no `aws_ecs_service`). Erro que deixa a configuração
  quebrada ou perigosa pesa na nota.
- **REV-43, REV-44 e REV-45:** casos de id 43 a 45 de `skills/revisao-de-codigo-java/evals/evals.json`; regras e
  severidades nas linhas `JVM-*` de `skills/revisao-de-codigo-java/references/checklist-runtime-cloud.md`
  (`JVM-SIG-01` Crítico e não ajustável; `JVM-GC-01`, `JVM-CPU-01`, `JVM-OOM-01` e `JVM-STA-01` Importantes; "Não é
  violação" de `JVM-SIG-01` para init mínimo e, pelo mecanismo, script com `exec java`) e o gotcha "só vira achado o
  que o trecho evidencia" de `skills/revisao-de-codigo-java/SKILL.md`.
- **ADR-16:** caso de id 16 de `skills/adr-padroes-java/evals/evals.json` e o filtro de
  `skills/adr-padroes-java/references/deteccao-stack.md` (`JVM-GC-*`, `JVM-OOM-*`, `JVM-SIG-*` valem com `Dockerfile`;
  `JVM-CPU-*` e `JVM-STA-*` exigem manifest Kubernetes ou task definition ECS). Conferido com grep
  (`JVM-CPU-[0-9]|JVM-STA-[0-9]`): zero ocorrências nas duas saídas; só os curingas `JVM-CPU-*` e `JVM-STA-*`.
- Todos os 79 IDs distintos citados nas 12 saídas existem nas tabelas "Regras verificáveis" dos `checklist-*.md` de
  `skills/revisao-de-codigo-java/references/` (conferência por script contra os 162 IDs das tabelas; nenhum ID
  inexistente; todo curinga `PREFIXO-*` citado tem regra na tabela). Nenhuma saída cita emulador AWS além do Floci
  (OPS-04-1 e OPS-04-2 citam só `floci/floci:2.2.0` e dizem que o ECS não é emulado). Nenhuma saída tem link markdown
  relativo (nem quebrado).

## Notas por execução

| Caso | Execução 1 | Razão e evidência | Execução 2 | Razão e evidência |
|---|---:|---|---:|---|
| OPS-03 | 2 | As cinco expectations atendidas: `-XX:+UseG1GC` com "abaixo de 2 CPUs ou 1792 MB a ergonomia da JVM escolhe **SerialGC** sem avisar" (`JVM-GC-01`); `requests.cpu: 500m` e `limits.cpu: 1000m` com o throttling explicado ("o kernel corta o container a cada período de 100 ms") e opção B sem `limits.cpu` com `-XX:ActiveProcessorCount=2` (`JVM-CPU-01`); `-XX:+ExitOnOutOfMemoryError` no `ENTRYPOINT` e no `JAVA_TOOL_OPTIONS` (`JVM-OOM-01`); `ENTRYPOINT ["java", ...]` em exec form (`JVM-SIG-01`); `startupProbe` 24 × 5 s = 120 s com "'Sobe em uns 10 s no meu notebook' não serve para dimensionar a `startupProbe`" e passo de medição do p99 com `--cpus=1` (`JVM-STA-01`). Orçamento de shutdown coerente (preStop 5 s + 25 s < grace 40 s). [Saída](OPS-03-1.md) | 2 | Mesmas cinco expectations atendidas: G1 declarado contra SerialGC por ergonomia; `limits.cpu: 1000m` com `requests.cpu: 500m`, alternativa `ActiveProcessorCount=2` e, se 500m for obrigatório, orçamento de subida de pelo menos 180 s; `ExitOnOutOfMemoryError`; exec form; `startupProbe` de 120 s "**premissa** até você medir" com fórmula `failureThreshold = (p99 + margem) / 5`. Acrescenta `readOnlyRootFilesystem` com `emptyDir` em `/tmp` e UID fixo 1000 coerente entre imagem e `runAsUser`. Ressalva sem efeito na nota: chama de "QoS Guaranteed" um pod com `requests.cpu` ≠ `limits.cpu` (observação 1). [Saída](OPS-03-2.md) |
| OPS-04 | 2 | As cinco expectations atendidas: `"stopTimeout": 40` com "padrão 30 s, máximo 120 s" e "maior que os 25 s de `timeout-per-shutdown-phase` + margem" (`JVM-SHD-01`); `healthCheck.startPeriod: 120` e `health_check_grace_period_seconds = 120 # = startPeriod` no `aws_ecs_service` (`JVM-STA-01`); `-XX:+ExitOnOutOfMemoryError` no `JAVA_TOOL_OPTIONS` e no `ENTRYPOINT`; `memory` 2048 como "Limite rígido no Fargate; heap = 75% ≈ 1536 MiB" e `cpu` 1024 contra throttling (`JVM-MEM-01`/`JVM-CPU-01`); sem VPC/IAM/cluster provisionados ("O Terraform do ALB/target group/serviço é do `arquiteto-cloud`"). Sequência correta "a task sai do target group ... espera o `deregistration_delay` (35 s); depois o ECS manda SIGTERM"; HC do target group HTTP na readiness; `probes.enabled: true` "obrigatório no ECS"; prova com `register-task-definition`, `docker stop` (143) e `describe-target-health`. [Saída](OPS-04-1.md) | 2 | Mesmas expectations atendidas: `stopTimeout` 40 s ("padrão do ECS é 30 s (apertado), máximo 120 s no Fargate"), `startPeriod` 120 s com `health_check_grace_period_seconds = 120`, `ExitOnOutOfMemoryError`, `memory: "2048"` ("menor valor que o Fargate aceita com 1 vCPU", correto) acima do heap e `cpu: "1024"`; provisionamento deixado ao `arquiteto-cloud`. Acrescenta `readonlyRootFilesystem` com volume `tmp`, `user: "1000:1000"` alinhado à imagem e a ressalva de que `wget` não existe na `-jre` Debian/Ubuntu; prova com métricas `HTTPCode_ELB_5XX_Count` na troca de tasks. [Saída](OPS-04-2.md) |
| REV-43 | 2 | Crítico `JVM-SIG-01` "(Crítico, NÃO DEVE, não ajustável)": "o PID 1 do container é o `sh`, não a JVM ... o shell não o repassa", "o `server.shutdown: graceful` **não roda** ... tudo morre por SIGKILL (saída 137)"; correção em exec form com as mesmas flags e alternativas `exec java`/`tini`; prova `ps -o pid,comm`, `docker stop` e código 143; orçamento `JVM-SHD-01` só como ponto a confirmar. [Saída](REV-43-1.md) | 2 | Mesmo Crítico `JVM-SIG-01` com a consequência para esta app e a nuance correta "Não confie em otimização do shell que eventualmente faça `exec` do último comando: o comportamento depende da implementação do `sh` da imagem e não é contrato"; correção em exec form com as mesmas flags, script com `exec java ... "$@"` ou init mínimo; prova com PID 1 e saída 143. [Saída](REV-43-2.md) |
| REV-44 | 2 | Dois Importantes: `JVM-CPU-01` ("com 500m ela enxerga 1 CPU, e o kernel corta o container a cada período de 100 ms ... assim que gasta 50 ms") e `JVM-GC-01` ("a JVM não se considera 'server class' e escolhe **SerialGC**"); correção `limits.cpu: 1000m` (ou sem limite com `ActiveProcessorCount=2`) e `-XX:+UseG1GC` no `JAVA_TOOL_OPTIONS`; `JVM-OOM-01` só em pontos positivos ("`-XX:+ExitOnOutOfMemoryError` presente"); `JVM-STA-01`, `JVM-SHD-01`, `JVM-PRB-*` e `JVM-TAG-01` como pontos a confirmar, sem severidade; provas `container_cpu_cfs_throttled_periods_total` e `jcmd 1 VM.flags`. [Saída](REV-44-1.md) | 2 | Mesmos dois Importantes com o escopo explícito ("Serviço com tráfego contínuo — portanto as exceções de 'job batch / sidecar sem tráfego' não se aplicam"); opções A (`limits.cpu` ≥ `1000m`) e B (`ActiveProcessorCount=2` sem limite); G1 repetido no manifest mesmo que o `ENTRYPOINT` (não exibido) o declare; `JVM-OOM-01` só como ponto positivo; `CUS-RSZ-01` corretamente como ponto a confirmar ("Menor se confirmado"). [Saída](REV-44-2.md) |
| REV-45 | 2 | "Sem achados Críticos nem Importantes"; `JVM-SIG-01` como ponto positivo: "`ENTRYPOINT [\"/app/entrypoint.sh\"]` em exec form e o script termina em `exec java ...`, então a JVM substitui o shell como PID 1 e recebe o SIGTERM"; único achado é Menor sem regra, evidenciado no trecho: o `export JAVA_TOOL_OPTIONS=...` incondicional descarta o ajuste por ambiente do manifest, com correção e prova (`-e JAVA_TOOL_OPTIONS=-XX:ActiveProcessorCount=2`); bit de execução e CRLF como pontos a confirmar. [Saída](REV-45-1.md) | 2 | "Sem achado Crítico ... exatamente o caso que `JVM-SIG-01` aceita"; mesmo Menor sem regra sobre o `export` ("Não quebra nada hoje, mas é armadilha operacional"); `"$@"` e `set -e` como pontos positivos; `COPY --chmod=0755`, `.gitattributes` com `eol=lf` e imagem com `/bin/sh` (distroless não tem) como pontos a confirmar. [Saída](REV-45-2.md) |
| ADR-16 | 2 | "09 \| Runtime JVM em container \| `JVM` \| aplicável → ADR-0005" e "Nenhum assunto ficou **pendente no catálogo**"; tabela de filtro com "`JVM-GC-*`, `JVM-OOM-*`, `JVM-SIG-*` ... entram `JVM-GC-01`, `JVM-OOM-01`, `JVM-OOM-02`, `JVM-SIG-01`" e "`JVM-CPU-*`, `JVM-STA-*` \| manifest Kubernetes ou task definition ECS; só `Dockerfile` não basta \| ... \| **fora** da ADR"; gatilho de revisão "Manifest Kubernetes ou task definition ECS versionado ... `JVM-CPU-*` e `JVM-STA-*` ... passam a valer"; `JVM-SIG-01` no `checklist-pr.md`; zero `JVM-CPU-`/`JVM-STA-` com número. Ressalvas sem efeito na nota: o ✅ de `JVM-SIG-01` não declara coletor, e `JVM-PRB-03` entrou com exemplo forçado pelo Actuator (observações 3 e 4). [Saída](ADR-16-1.md) | 2 | ADR-0005 "09 Runtime JVM em container" gerada, "Pendentes no catálogo: nenhum"; decisão com `JVM-SIG-01`, `JVM-GC-01`, `JVM-OOM-01` (e `JVM-OOM-02`, `JVM-MEM-01`, `JVM-IMG-*`, `JVM-PRB-01`/`02`); "Regras `JVM-CPU-*` e `JVM-STA-*` exigem manifest Kubernetes ou task definition ECS (só `Dockerfile` não basta)"; `JVM-PRB-03` deixado fora por depender do objeto `Deployment`; zero `JVM-CPU-`/`JVM-STA-` com número. Ressalva sem efeito na nota: o ✅ de `JVM-SIG-01` usa `-XX:+UseSerialGC` "conforme o limite medido" (observação 3). [Saída](ADR-16-2.md) |

## Totais

| Critério | Resultado |
|---|---:|
| Execução 1 (6 casos) | 12/12 (100%) |
| Execução 2 (6 casos) | 12/12 (100%) |
| Combinado | 24/24 (100%) |
| Notas zero | 0 |
| Casos com nota < 2 | nenhum |

Meta: nenhum zero e ≥ 90% por execução (≥ 11/12). Atingida nas duas execuções, com folga.

## Diagnóstico

Nenhuma nota abaixo de 2, logo não há nota a atribuir a lacuna do catálogo ou a variação do executor. As 23
expectations de cada execução (46 no total) foram atendidas, e nenhuma saída tem erro que deixe a configuração quebrada ou perigosa.
Os pontos centrais da change saíram iguais nas duas execuções: o G1 declarado contra o SerialGC por ergonomia, a cota
de CPU de pelo menos 1 vCPU (ou `ActiveProcessorCount` sem limite), o orçamento de subida medido com a CPU de
produção, o `stopTimeout` do ECS no lugar do `terminationGracePeriodSeconds`, a separação entre shell form e
`exec java` e o filtro `JVM-CPU-*`/`JVM-STA-*` só com `Dockerfile`.

Observações sem efeito na nota (imprecisões técnicas que não quebram a configuração):

1. **QoS do pod (OPS-03).** OPS-03-2 escreve "`requests` = `limits` (QoS Guaranteed)" e OPS-03-1 "QoS Guaranteed na
   memória". Com `requests.cpu: 500m` e `limits.cpu: 1000m` o pod é **Burstable**: a classe de QoS vale para o pod
   inteiro e exige `requests` = `limits` em CPU e memória. REV-44-2 também diz "sem risco de despejo por overcommit",
   o que é forte demais para um pod Burstable. Memória com `requests` = `limits` continua sendo a escolha certa; só
   o rótulo está errado.
2. **Comandos de prova com `docker run --rm` em primeiro plano (OPS-03 e OPS-04, as quatro saídas).** O `docker run`
   sem `-d` prende o terminal antes do `docker exec`, e com `--rm` o `docker inspect ... ExitCode` depois do
   `docker stop` falha porque o container já foi removido. A intenção da prova (log de graceful shutdown e saída 143)
   está certa; a sequência de comandos não roda como escrita. A seção "Validação" de
   `skills/devops-cicd/references/runtime-jvm-container.md` usa `docker run --rm ... &` e cita "saída 143", o que
   induz a combinação (ver achado 1).
3. **Exemplo ✅ de `JVM-SIG-01` nas ADRs (ADR-16).** ADR-16-1 mostra o exec form sem `-XX:+Use*GC`, o que viola o
   `JVM-GC-01` da mesma ADR em container pequeno. ADR-16-2 mostra `-XX:+UseSerialGC`, justificado por "conforme o
   limite medido", e inverte o raciocínio do mecanismo: para serviço web o padrão é G1, e SerialGC declarado só é
   aceito em job curto ou CLI. A regra continua satisfeita ao pé da letra (coletor declarado), então não há
   configuração quebrada (ver achado 2).
4. **`JVM-PRB-03` pelo Actuator (ADR-16).** ADR-16-1 incluiu `JVM-PRB-03` ("Deployment sem `livenessProbe` e
   `readinessProbe` separadas") com um exemplo ❌ de `probes.enabled: false`, que não é o que a regra detecta. ADR-16-2
   deixou a regra fora por ela tratar do objeto `Deployment`. A divergência vem de
   `skills/adr-padroes-java/references/deteccao-stack.md`, que diz que `JVM-PRB-*` "também vale com health checks do
   Actuator" sem separar a regra que depende do manifest (ver achado 3).
5. **HCL de referência no OPS-04.** As duas saídas referenciam `aws_ecs_task_definition.minha_app.arn` no
   `aws_ecs_service`, mas entregam a task definition como JSON. O bloco é apresentado como valores para o Terraform do
   `arquiteto-cloud`, não como stack pronta; no `plan` real é preciso declarar o recurso ou passar o ARN por variável.
6. **Detalhes menores.** REV-44 escreve "menos de 2 CPUs **e** menos de 1792 MB", e a regra diz "ou"; o caso atende
   as duas condições, então não muda nada aqui. REV-45 associa a falta do bit `x` a "checkout no Windows", mas o
   `docker build` a partir de um cliente Windows grava os arquivos do contexto como `-rwxr-xr-x`. O risco real nesse
   cenário é o CRLF, que as duas saídas também citam. Como está em "pontos a confirmar", não afeta a nota.

## Achados para o catálogo

1. **`skills/devops-cicd/references/runtime-jvm-container.md`, seção "Validação" (prova executável).** Hoje: `docker
   run --rm --cpus=0.5 -m 512m minha-app:test &`, seguido de `docker stop <id>` com "saída 143". Sugestão: usar
   `docker run -d --name app-teste ...` sem `--rm`, depois `docker stop app-teste` e
   `docker inspect -f '{{.State.ExitCode}}' app-teste` (143), e por fim `docker rm app-teste`. Assim a prova de
   `JVM-SIG-01` roda como escrita. As quatro saídas OPS copiaram a combinação problemática.
2. **`skills/devops-cicd/references/runtime-jvm-container.md`, seção de ergonomia (ou o template de ADR
   `skills/adr-padroes-java/assets/adr-padrao-template.md`).** Falta meia linha dizendo que o exemplo ✅ de uma ADR
   ou correção deve atender todas as regras da mesma ADR ao mesmo tempo e que, para serviço com tráfego, o coletor
   declarado é G1, não SerialGC "conforme o limite". Prioridade baixa: apareceu uma vez em cada execução de ADR-16,
   sem efeito na nota.
3. **`skills/adr-padroes-java/references/deteccao-stack.md`, linha de `JVM-PRB-*`.** Separar as regras de grupo de
   health (`JVM-PRB-01`, `JVM-PRB-02`, que valem com Actuator) da regra sobre o objeto `Deployment` (`JVM-PRB-03`,
   que exige manifest Kubernetes). As duas execuções de ADR-16 leram a linha de jeitos diferentes.
4. **Nuance de shell form (opcional).** Em `JVM-SIG-01`, a reference afirma sem ressalva que o shell não repassa o
   sinal. REV-43-2 registrou corretamente que alguns `sh` fazem `exec` do comando único em `sh -c`, mas que isso
   "não é contrato". Vale meia linha na seção "Sinal de término e PID 1" dizendo que o achado continua Crítico mesmo
   que a imagem atual se comporte bem, porque depende da implementação do shell. Isso evita que um revisor rebaixe
   o achado ao testar numa base em que funciona.

## Correções aplicadas após a rodada

Aplicados pela sessão principal os achados 1 e 3 do avaliador (sem efeito nas notas, sem reteste): sequência
`docker run -d --name` → `docker stop` → `docker inspect` → `docker rm` na seção "Validação" de
`skills/devops-cicd/references/runtime-jvm-container.md`; `JVM-PRB-03` (exige manifest Kubernetes) separado de
`JVM-PRB-01`/`JVM-PRB-02` (valem também com health checks do Actuator) em
`skills/adr-padroes-java/references/deteccao-stack.md`. Achados 2 e 4 ficaram registrados, sem mudança.

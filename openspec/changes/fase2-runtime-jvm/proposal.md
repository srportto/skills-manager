## Why

A ADR 09 (JVM) cobre imagem, memória, probes, shutdown, recursos e tag (`JVM-IMG-*`, `JVM-MEM-01`, `JVM-PRB-*`,
`JVM-SHD-01`, `JVM-RES-01`, `JVM-TAG-01`), mas o comportamento da JVM **em execução** dentro do container não tem
mecanismo nem regra: o coletor escolhido por ergonomia (container pequeno cai em SerialGC), a CPU efetiva vista pela
JVM e o throttling por cota, o processo que sobrevive a `OutOfMemoryError` como zumbi, o heap dump gravado onde não
cabe, o `ENTRYPOINT` em shell form que impede o SIGTERM de chegar à JVM e a `startupProbe` com orçamento menor que a
subida real. Tudo isso passa no code review sem cobrança, e o ECS (Fargate) nem aparece no `devops-cicd`. Última change
da fase 2.

## What Changes

- **Reference nova `devops-cicd/references/runtime-jvm-container.md`**: ergonomia da JVM em container (detecção de cota
  de CPU e memória, escolha do GC), dimensionamento de CPU e throttling, comportamento em `OutOfMemoryError` e heap
  dump, sinal de término com PID 1, orçamento de subida (`startupProbe`, AOT cache do Java 25 como opção), onde ficam
  as flags (`JAVA_TOOL_OPTIONS` × `ENTRYPOINT`) e o equivalente no ECS (`memory`/`cpu` da task, `stopTimeout`).
  Antes/depois em Dockerfile e manifest. Linkada no `SKILL.md` com "quando ler".
- **6 regras verificáveis**: `JVM-GC-01`, `JVM-CPU-01`, `JVM-OOM-01`, `JVM-OOM-02`, `JVM-SIG-01`, `JVM-STA-01` no
  `checklist-runtime-cloud.md` de `revisao-de-codigo-java`.
- **Assets**: `JAVA_TOOL_OPTIONS` do `k8s-deployment.yaml` e `ENTRYPOINT` do `Dockerfile` (e da cópia no esqueleto de
  `criar-aplicacao-java`) ganham `-XX:+ExitOnOutOfMemoryError`.
- **`adr-padroes-java`**: filtro dos prefixos novos em `deteccao-stack.md`.
- **Agents**: `engenheiro-devops` (tabela de variantes) e `java-revisor` apontam a reference.
- **Validação**: `RegrasVerificaveisTest` exige os 6 IDs.

## Capabilities

### New Capabilities
- `runtime-jvm`: comportamento da JVM em execução no container (Kubernetes e ECS) e regras `JVM-GC`, `JVM-CPU`,
  `JVM-OOM`, `JVM-SIG`, `JVM-STA`.

### Modified Capabilities
<!-- Nenhuma: as regras JVM existentes (regras-dados-plataforma) não mudam. -->

## Impact

- **Skills**: `devops-cicd` (reference nova, `SKILL.md`, assets `Dockerfile` e `k8s-deployment.yaml`),
  `criar-aplicacao-java` (cópia do Dockerfile no esqueleto), `revisao-de-codigo-java` (`checklist-runtime-cloud.md`),
  `adr-padroes-java` (`deteccao-stack.md`).
- **Agents**: `engenheiro-devops`, `java-revisor`.
- **Comandos**: nenhum.
- **Validação**: `RegrasVerificaveisTest`; `mvn -f examples/java/pom.xml verify` pela cópia do Dockerfile.
- **Evals**: `devops-cicd`, `revisao-de-codigo-java`, `adr-padroes-java`; `/exj:av` em Sonnet 5.5 medium.
- **Fora do escopo**: tuning fino de GC por latência (flags de região, pausas-alvo), GraalVM native image, CRaC,
  JFR contínuo e métricas da JVM (ficam em `monitoramento-java`), virtual threads (`CON-*`), provisionamento de
  cluster/ECS em Terraform (`terraform-engineer` auxiliar, sem mudança).

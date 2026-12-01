## 1. Garantia mecânica (RED primeiro)

- [ ] 1.1 `RegrasVerificaveisTest`: `REGISTRO_FASE2_JVM` com os 6 IDs do design D2
- [ ] 1.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado

## 2. Conteúdo e regras

- [ ] 2.1 Criar `skills/devops-cicd/references/runtime-jvm-container.md` (D1), citando os IDs e linkando `dockerfile-jvm.md`, `probes-graceful-shutdown.md`, `JVM-SHD-01` e `SEG-SEN-01` sem repetir
- [ ] 2.2 `devops-cicd/SKILL.md`: guia de references ("quando ler"), tabela de variantes (`docker`, `k8s`) e MUST DO
- [ ] 2.3 `revisao-de-codigo-java/references/checklist-runtime-cloud.md`: 6 linhas (D2) e item em "Onde está o mecanismo"
- [ ] 2.4 Assets (D3): `devops-cicd/assets/Dockerfile`, cópia em `criar-aplicacao-java/assets/esqueleto/Dockerfile` (idênticas) e `devops-cicd/assets/k8s-deployment.yaml` com `-XX:+UseG1GC -XX:+ExitOnOutOfMemoryError`; ajustar o trecho de `dockerfile-jvm.md` e `kubernetes-manifests.md` que mostra as flags
- [ ] 2.5 Rodar `mvn -f validation/java/pom.xml verify` e confirmar GREEN; rodar `mvn -f examples/java/pom.xml verify` (ou registrar pendência sem Docker)

## 3. Roteamento e filtro

- [ ] 3.1 `adr-padroes-java/references/deteccao-stack.md`: filtro de `JVM-GC/OOM/SIG-*` (Dockerfile ou manifest) e `JVM-CPU/STA-*` (manifest K8s ou task ECS) (D4)
- [ ] 3.2 Agents: `engenheiro-devops` (variantes `docker` e `k8s`) e `java-revisor` apontam a reference

## 4. Evals e fechamento

- [ ] 4.1 `devops-cicd/evals/evals.json` (ids 3 e 4): (a) "Dockerfile e manifest para app Java com 500m de CPU e 512Mi" → GC declarado, CPU tratada, `ExitOnOutOfMemoryError`, exec form, `startupProbe` pela subida medida; (b) "task definition ECS Fargate para app Spring Boot" → `stopTimeout` coerente, `startPeriod`, `ExitOnOutOfMemoryError`
- [ ] 4.2 `revisao-de-codigo-java/evals/evals.json` (ids 43–45): (a) `ENTRYPOINT java -jar` em shell form → Crítico `JVM-SIG-01`; (b) manifest com `limits.cpu: 500m`, `512Mi` e sem GC → Importantes `JVM-GC-01` e `JVM-CPU-01`; (c) não-violação: script com `exec java` → sem achado `JVM-SIG-01`
- [ ] 4.3 `adr-padroes-java/evals/evals.json` (id 16): projeto só com `Dockerfile` → ADR JVM com `JVM-SIG-01`, `JVM-GC-01`, `JVM-OOM-01`, sem `JVM-CPU`/`JVM-STA` com número
- [ ] 4.4 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado aqui
- [ ] 4.5 Commits no padrão `tipo(escopo): resumo`, sem incluir o rename staged de `tangodown-out/`
- [ ] 4.6 `/exj:av` nos casos novos (Sonnet 5.5 medium), saída em `docs/catalogo/avaliacoes/2026-12-01-jvm/`

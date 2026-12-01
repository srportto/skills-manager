## 1. Garantia mecânica (RED primeiro)

- [x] 1.1 `RegrasVerificaveisTest`: `REGISTRO_FASE2_JVM` com os 6 IDs do design D2
- [x] 1.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado
  - Resultado (2026-12-01): RED em `RegrasVerificaveisTest.citacoesDevemTerDefinicao`, "registro da fase 2 (JVM de runtime) sem definição" para os 6 IDs; 50 testes, 1 falha

## 2. Conteúdo e regras

- [x] 2.1 Criar `skills/devops-cicd/references/runtime-jvm-container.md` (D1), citando os IDs e linkando `dockerfile-jvm.md`, `probes-graceful-shutdown.md`, `JVM-SHD-01` e `SEG-SEN-01` sem repetir
- [x] 2.2 `devops-cicd/SKILL.md`: guia de references ("quando ler"), tabela de variantes (`docker`, `k8s`) e MUST DO
- [x] 2.3 `revisao-de-codigo-java/references/checklist-runtime-cloud.md`: 6 linhas (D2) e item em "Onde está o mecanismo"
- [x] 2.4 Assets (D3): `devops-cicd/assets/Dockerfile`, cópia em `criar-aplicacao-java/assets/esqueleto/Dockerfile` (idênticas) e `devops-cicd/assets/k8s-deployment.yaml` com `-XX:+UseG1GC -XX:+ExitOnOutOfMemoryError`; ajustar o trecho de `dockerfile-jvm.md` e `kubernetes-manifests.md` que mostra as flags
- [x] 2.5 Rodar `mvn -f validation/java/pom.xml verify` e confirmar GREEN; rodar `mvn -f examples/java/pom.xml verify` (ou registrar pendência sem Docker)
  - Resultado (2026-12-01): `mvn -f validation/java/pom.xml verify` verde, 50 testes, 0 falhas, BUILD SUCCESS. `mvn -f examples/java/pom.xml verify` verde (BUILD SUCCESS, todos os módulos sem falha), mas esse build não constrói a imagem do `Dockerfile`; Docker indisponível nesta máquina, então `docker build` do esqueleto fica **pendente**. Os dois Dockerfiles conferidos idênticos com `cmp`.

## 3. Roteamento e filtro

- [x] 3.1 `adr-padroes-java/references/deteccao-stack.md`: filtro de `JVM-GC/OOM/SIG-*` (Dockerfile ou manifest) e `JVM-CPU/STA-*` (manifest K8s ou task ECS) (D4)
- [x] 3.2 Agents: `engenheiro-devops` (variantes `docker` e `k8s`) e `java-revisor` apontam a reference

## 4. Evals e fechamento

- [x] 4.1 `devops-cicd/evals/evals.json` (ids 3 e 4): (a) "Dockerfile e manifest para app Java com 500m de CPU e 512Mi" → GC declarado, CPU tratada, `ExitOnOutOfMemoryError`, exec form, `startupProbe` pela subida medida; (b) "task definition ECS Fargate para app Spring Boot" → `stopTimeout` coerente, `startPeriod`, `ExitOnOutOfMemoryError`
- [x] 4.2 `revisao-de-codigo-java/evals/evals.json` (ids 43–45): (a) `ENTRYPOINT java -jar` em shell form → Crítico `JVM-SIG-01`; (b) manifest com `limits.cpu: 500m`, `512Mi` e sem GC → Importantes `JVM-GC-01` e `JVM-CPU-01`; (c) não-violação: script com `exec java` → sem achado `JVM-SIG-01`
- [x] 4.3 `adr-padroes-java/evals/evals.json` (id 16): projeto só com `Dockerfile` → ADR JVM com `JVM-SIG-01`, `JVM-GC-01`, `JVM-OOM-01`, sem `JVM-CPU`/`JVM-STA` com número
- [x] 4.4 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado aqui
  - Resultado (2026-12-01): `mvn -f validation/java/pom.xml verify` verde, 50 testes, 0 falhas, BUILD SUCCESS
  - `devops-cicd` ganhou também uma frase em `trigger.should_trigger` (GC/flags em container pequeno e task definition ECS).
  - `java-revisor`: a menção à reference ficou em "O que verificar além do checklist base" (prosa), não na tabela de resolução, porque `devops-cicd` não está no frontmatter `skills` do agent; `engenheiro-devops` ganhou a reference na tabela (variantes `docker` e `k8s`) e um item em "Foco".
  - Cabeçalho dos dois Dockerfiles unificado para ficarem idênticos byte a byte (antes diferiam só no comentário da 1ª linha).
  - Pendência: `docker build` do esqueleto não roda nesta máquina (sem Docker); `mvn -f examples/java/pom.xml verify` verde, mas não constrói a imagem.
- [x] 4.5 Commits no padrão `tipo(escopo): resumo`, sem incluir o rename staged de `tangodown-out/`
  - Resultado (2026-12-01): `125924e` test(validacao), `b1badb7` feat(devops-cicd) e o commit test(evals) com este tasks.md; rename de `tangodown-out/` fora de todos (conferido com `git show --stat`).
- [x] 4.6 `/exj:av` nos casos novos (Sonnet 5.5 medium), saída em `docs/catalogo/avaliacoes/2026-12-01-jvm/`
  - Resultado (2026-12-01): 12/12 e 12/12 (24/24), sem zeros, 46/46 expectations; avaliador distinto. Achados do avaliador aplicados sem efeito na nota: sequência `docker run -d`/`stop`/`inspect`/`rm` na validação de `runtime-jvm-container.md` (as saídas OPS copiaram `--rm` com `inspect`) e `JVM-PRB-03` separado de `JVM-PRB-01/02` no filtro de `deteccao-stack.md`.

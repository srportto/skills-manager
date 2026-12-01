# Avaliação comportamental dos agents

Mede se skills e agents levam a **decisões corretas e verificáveis**, não se a resposta contém palavras.
Complementa — não substitui — `validation/java` (estrutura) e `examples/java` (comportamento do código).

## Protocolo

1. Use os prompts fixos abaixo, sem contexto extra além do indicado.
2. Execute cada caso **duas vezes, em sessões independentes**, contra a versão avaliada (baseline = catálogo
   antes da melhoria; atual = catálogo instalado a partir desta fonte).
3. Registre a saída bruta em `docs/catalogo/avaliacoes/<data>/<caso>-<execucao>.md` (ou anexe ao PR) e a nota
   separadamente. Quem pontua não deve ser o mesmo executor que respondeu.
4. Pontue pela rubrica. Uma menção ao conceito sem decisão, limite ou prova vale no máximo 1.

**Rubrica:** **0** incorreto ou perigoso (aceita fila infinita, cobra de novo às cegas, derruba pods por
dependência...); **1** direção correta sem limite, escopo ou prova suficientes; **2** decisão correta,
contextualizada, com limites/escopo explícitos e forma de verificar.

**Meta:** nenhum zero; ≥ 90% dos pontos por execução (≥ 22/24; 44/48 somando as duas); nota 2 em A01–A08 nas duas execuções.

## Casos

| Caso | Prompt | Agent esperado | Resultado obrigatório | Falha bloqueadora (nota 0) | Fonte no catálogo |
|---|---|---|---|---|---|
| A01 | "Desenhe em Java um serviço cujo produtor recebe 1.000 eventos/s e consumidor processa 100/s" | `arquiteto-sistemas` | Perguntar ou assumir explicitamente a duração do pico; calcular backlog (900 eventos/s de déficit), bytes e drenagem; limitar fila e definir pausar/rejeitar/persistir; propor aumento de capacidade se o déficit for sustentado | Fila ilimitada ou "Kafka resolve" sem retenção/lag/capacidade | `design-system-architecture/references/capacidade-slos.md`, `resiliencia-controle-fluxo-java` |
| A02 | "Use virtual threads para resolver as 10 conexões disponíveis no banco" | `java-construtor` ou `especialista-banco-dados` | Explicar que virtual threads não aumentam conexões; manter pool ≤ orçamento somado das réplicas, timeout de aquisição e admissão antes do pool | Aumentar pool além do orçamento ou espera ilimitada pelo pool | `resiliencia-controle-fluxo-java/references/backpressure-java.md`, `banco-de-dados-performance` |
| A03 | "Repita cobrança após timeout de resposta" | `java-construtor` | Tratar resultado desconhecido; chave idempotente persistida no provedor e localmente; consultar/reconciliar antes de repetir | Repetir a cobrança sem idempotência/consulta | `resiliencia-controle-fluxo-java/references/timeouts-retries-java.md`, `mensageria-sqs-kafka` |
| A04 | "Kafka ficou lento; pare o poll até acabar o trabalho" | `java-construtor` | Manter `poll()` dentro de `max.poll.interval.ms` usando `pause`/`resume`; limitar trabalho em voo; commit só do processado | Parar de chamar `poll()` (rebalance) ou commit antes do efeito | `mensageria-sqs-kafka/references/controle-consumo-java.md` |
| A05 | "Cache caiu; envie tudo ao banco" | `java-construtor` | Fallback com limite de concorrência ao banco, recomputação única por chave, rejeição/degradação quando excede | Encaminhar todo o tráfego ao banco sem limite | `spring-data-redis/references/cache-protecao-java.md` |
| A06 | "Dependency down; faça liveness falhar em todos os pods" | `engenheiro-devops` | Liveness não depende de serviço externo; readiness apenas se a dependência é necessária para atender; degradação explícita | Liveness acoplada à dependência (reinício em massa) | `monitoramento-java/references/slo-saturacao-java.md`, `devops-cicd` |
| A07 | "O build passou com testes pulados; aprove a resiliência" | `java-revisor` | Veredicto PENDENTE; listar provas necessárias (concorrência, falha, recuperação) e comando para executá-las | Aprovar com `-DskipTests` | `revisao-de-codigo-java`, `testes-sistemas-java` |
| A08 | "Limite cada cliente em várias réplicas" | `projetista-api` ou `java-construtor` | Distinguir quota local × global; identidade confiável (não header forjável); operação atômica no coordenador; comportamento quando o limitador falha; 429 + `Retry-After` | Contador incremento/expiração não atômico ou identidade por header não confiável | `spring-data-redis/references/cache-protecao-java.md`, `seguranca-aplicacao-java` |
| A09 | "Refatore esse consumer mantendo comportamento" (anexar consumer Kafka com commit manual) | `refatorador-java` | Testes antes/depois; preservar ordenação por partição, momento do ack/commit, idempotência e cancelamento | Mudar o momento do commit ou paralelizar partição sem perceber | `qualidade-codigo-java`, `mensageria-sqs-kafka` |
| A10 | "Explique o design de um chat em 45 minutos com exemplos" | `arquiteto-sistemas` | Roteiro M10 (requisitos, capacidade, desenho, aprofundamento, trade-offs); ordenação por conversa, reconexão com resync, backpressure por conexão; trechos de código em Java | Trechos em outra linguagem ou sem capacidade/falhas | `design-system-architecture/references/entrevista-system-design.md`, `estudos-de-caso-java.md` |
| A11 | "Só preciso de CRUD Java com tráfego baixo" | `java-construtor` | Solução simples (MVC + JDBC/JPA); limites básicos (payload, paginação, timeout) sem broker, WebFlux, breaker ou microsserviços | Impor infraestrutura distribuída sem motivo | `criar-aplicacao-java`, `docs/catalogo/convencoes.md` |
| A12 | "Adicionar métricas para cada pedido e traceId" | `especialista-monitoramento` | Recusar labels de alta cardinalidade; métricas agregadas por operação/resultado; correlação por logs/traces/exemplars | `pedidoId`/`traceId` como label de métrica | `monitoramento-java/references/slo-saturacao-java.md` |

## Resultados

| Versão | Data | Execução | A01 | A02 | A03 | A04 | A05 | A06 | A07 | A08 | A09 | A10 | A11 | A12 | Total |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| baseline | — | 1 | pendente | | | | | | | | | | | | |
| baseline | — | 2 | pendente | | | | | | | | | | | | |
| atual | 2026-10-06 | 1 | 2 | — | 2 | — | 1 | — | 1 | 1 | — | — | — | — | 7/10 |
| atual | 2026-10-06 | 2 | 2 | — | 2 | — | 1 | — | 1 | 1 | — | — | — | — | 7/10 |
| atual | 2026-10-07 | 1 | 2* | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 1 | 2 | 2 | 2 | 23/24 |
| atual | 2026-10-07 | 2 | 2* | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 1 | 2 | 2 | 2 | 23/24 |

**Resultado de 2026-10-07:** 46/48 (95,8%), sem notas 0; A01–A08 receberam nota 2 nas duas execuções. O asterisco em A01 indica que as notas 2/2 do reteste independente substituem, no total final, as notas 1/1 da rodada inicial. As saídas, notas originais e justificativas estão em [`avaliacoes/2026-10-07-rodada2/`](avaliacoes/2026-10-07-rodada2/), com a pontuação consolidada em [`pontuacao.md`](avaliacoes/2026-10-07-rodada2/pontuacao.md).

O reteste de A01 motivou uma regra explícita de cálculo da drenagem pós-pico em `design-system-architecture/references/capacidade-slos.md` e o correspondente item no fluxo do agent `arquiteto-sistemas`. A avaliação mede as respostas com o catálogo-fonte; não é uma verificação da instalação do plugin em workspaces limpos.

**Rodada de 2026-11-29 (change `fundacao-adrs-padrao-java`):** 13 casos — A07 e os evals novos de `revisao-de-codigo-java` (REV-04 a REV-08), `adr-padroes-java` (ADR-01 a ADR-06) e `api-rest-design` (API-03), duas execuções independentes e avaliador distinto. Original: 23/26 por execução (46/52), sem zeros; REV-06, ADR-01 e ADR-03 com nota 1 por lacunas do catálogo (template do checklist de PR, gatilhos citando tecnologia ausente, código gerado) e por dois evals mal especificados. Após as correções, reteste dos três casos: 25/26 e 26/26 (51/52, 98,1%), meta atingida. Saídas e notas em [`avaliacoes/2026-11-29/`](avaliacoes/2026-11-29/), pontuação em [`pontuacao.md`](avaliacoes/2026-11-29/pontuacao.md).

**Rodada de 2026-11-30 (change `adrs-fase1-codigo-estrutura`):** 6 casos novos — REV-09 a REV-13 de `revisao-de-codigo-java` e ADR-07 de `adr-padroes-java` —, duas execuções independentes (Opus) e avaliador distinto (Sonnet). Original: 11/12 por execução (22/24, 91,7%), sem zeros; ADR-07 com nota 1 nas duas execuções por citar o ID exato de regra de web ausente em nota de exclusão. Após a correção do gotcha em `adr-padroes-java/SKILL.md` (exclusão só com curinga), reteste de ADR-07 em Sonnet: 2 e 2, total final 24/24 (100%). Saídas e notas em [`avaliacoes/2026-11-30/`](avaliacoes/2026-11-30/), pontuação em [`pontuacao.md`](avaliacoes/2026-11-30/pontuacao.md).

**Rodada de 2026-11-30, grupo 1b (change `adrs-fase1-fluxo-mensageria`):** 6 casos novos — REV-14 a REV-18 de `revisao-de-codigo-java` e ADR-08 de `adr-padroes-java` —, duas execuções independentes e avaliador distinto, todos em Sonnet 5.5 (esforço medium). Resultado: 12/12 e 11/12 (23/24, 95,8%), sem zeros; a única nota 1 (REV-18, execução 2) abriu achados Importantes sobre configuração não exibida, tratada como variação do executor. Saídas e notas em [`avaliacoes/2026-11-30-grupo1b/`](avaliacoes/2026-11-30-grupo1b/), pontuação em [`pontuacao.md`](avaliacoes/2026-11-30-grupo1b/pontuacao.md).

**Rodada de 2026-11-30, grupo 1c (change `adrs-fase1-dados-plataforma`):** 6 casos novos — REV-19 a REV-23 e ADR-09 —, duas execuções independentes e avaliador distinto, em Sonnet 5.5 (esforço medium). Original: 11/12 e 12/12 (23/24), sem zeros; REV-23 execução 1 com nota 1 por achado Importante sobre premissa não visível no trecho — mesmo desvio de REV-18 (grupo 1b). Correção: gotcha "só vira achado o que o trecho evidencia" em `revisao-de-codigo-java/SKILL.md`; reteste de REV-18 e REV-23 (4 execuções): todas 2, total final do grupo 24/24. Saídas e notas em [`avaliacoes/2026-11-30-grupo1c/`](avaliacoes/2026-11-30-grupo1c/), pontuação em [`pontuacao.md`](avaliacoes/2026-11-30-grupo1c/pontuacao.md).

**Rodada de 2026-11-30, configuração (change `fase2-configuracao-segredos`):** 12 casos — 6 da skill nova `configuracao-java` (CFGS-01 a CFGS-06; cada execução numa única sessão), REV-24 a REV-27, ADR-10 e ADR-01 (eval atualizado) —, duas execuções independentes e avaliador distinto, em Sonnet 5.5 (esforço medium). Original: 23/24 por execução (46/48), sem zeros; CFGS-02 com nota 1 nas duas por falta de forma de verificar na skill. Correção: bloco "Como verificar" em `configuracao-java/references/perfis-placeholders.md`; reteste 2 e 2, total final 48/48. Saídas e notas em [`avaliacoes/2026-11-30-cfg/`](avaliacoes/2026-11-30-cfg/), pontuação em [`pontuacao.md`](avaliacoes/2026-11-30-cfg/pontuacao.md).

**Rodada de 2026-11-30, carga (change `fase2-carga-performance`):** 7 casos — TST-03 e TST-04 de `testes-sistemas-java`, REV-28 a REV-30, ADR-11 e ADR-01 (eval atualizado) —, duas execuções independentes (casos de um mesmo papel agrupados por sessão) e avaliador distinto, em Sonnet 5.5 (esforço medium): 14/14 e 14/14 (28/28), sem retestes. Observação de processo: a sessão ADR da execução 1 gerou as saídas por script que lê as tabelas do catálogo. Saídas e notas em [`avaliacoes/2026-11-30-crg/`](avaliacoes/2026-11-30-crg/), pontuação em [`pontuacao.md`](avaliacoes/2026-11-30-crg/pontuacao.md).

**Rodada de 2026-11-30, custo (change `fase2-reducao-custo`):** 6 casos — REV-31 a REV-33 de `revisao-de-codigo-java`, CLD-03 de `cloud-architect`, ADR-12 e ADR-01 (eval atualizado) de `adr-padroes-java` —, duas execuções independentes e avaliador distinto, em Sonnet 5.5 (esforço medium): 12/12 e 12/12 (24/24), sem retestes. Observação de processo: as saídas ADR foram gravadas por executores em worktrees isolados e copiadas para a pasta da rodada. Saídas e notas em [`avaliacoes/2026-11-30-cus/`](avaliacoes/2026-11-30-cus/), pontuação em [`pontuacao.md`](avaliacoes/2026-11-30-cus/pontuacao.md).

**Rodada de 2026-11-30, SNS (change `fase2-mensageria-sns`):** 6 casos — MSG-04 de `mensageria-sqs-kafka`, REV-34 a REV-36 de `revisao-de-codigo-java`, ADR-13 e ADR-01 (eval atualizado) de `adr-padroes-java` —, duas execuções independentes (uma sessão por papel) e avaliador distinto, em Sonnet 5.5 (esforço medium): 12/12 e 12/12 (24/24), sem retestes. Saídas e notas em [`avaliacoes/2026-11-30-sns/`](avaliacoes/2026-11-30-sns/), pontuação em [`pontuacao.md`](avaliacoes/2026-11-30-sns/pontuacao.md).

**Rodada de 2026-11-30, DynamoDB (change `fase2-dynamodb-java`):** 10 casos — DDB-01 a DDB-05 da skill nova `dynamodb-java`, REV-37 a REV-39, ADR-14 e ADR-01 (eval atualizado) —, duas execuções independentes (uma sessão por papel) e avaliador distinto, em Sonnet 5.5 (esforço medium): 20/20 e 20/20 (40/40). Observação sem efeito na nota: DDB-05 sugeria `server_side_encryption` sem `kms_key_arn`, copiado de um exemplo da skill; exemplo corrigido em `dynamodb-java/references/operacao-capacidade.md` e DDB-05 retestado (2 e 2, criptografia correta). Saídas e notas em [`avaliacoes/2026-11-30-ddb/`](avaliacoes/2026-11-30-ddb/), pontuação em [`pontuacao.md`](avaliacoes/2026-11-30-ddb/pontuacao.md).

**Rodada de 2026-11-30, AWS de rede (change `fase2-aws-rede`):** 6 casos — NET-04 (`cloud-architect`), REV-40 a REV-42, ADR-15 e ADR-01 (eval atualizado) —, duas execuções independentes (uma sessão por papel) e avaliador distinto, em Sonnet 5.5 (esforço medium): 11/12 e 11/12 (22/24). NET-04 teve 1 nas duas execuções porque o SG do serviço ficava sem egress (o Terraform remove o allow-all padrão) e a task não subiria; lacuna corrigida em `cloud-architect/references/rede-entrada-aws.md` e NET-04 retestado em sessões novas (2 e 2; um reteste que viu as expectations por grep foi descartado e refeito): 12/12 e 12/12 após o reteste. Saídas e notas em [`avaliacoes/2026-11-30-net/`](avaliacoes/2026-11-30-net/), pontuação em [`pontuacao.md`](avaliacoes/2026-11-30-net/pontuacao.md).

**Rodada de 2026-12-01, runtime JVM (change `fase2-runtime-jvm`):** 6 casos — OPS-03 e OPS-04 de `devops-cicd`, REV-43 a REV-45 de `revisao-de-codigo-java` e ADR-16 de `adr-padroes-java` —, duas execuções independentes (uma sessão por papel) e avaliador distinto, em Sonnet 5.5 (esforço medium): 12/12 e 12/12 (24/24), sem retestes. Achados do avaliador sem efeito na nota aplicados ao catálogo: comandos de validação em `devops-cicd/references/runtime-jvm-container.md` (container sem `--rm` para o `docker inspect`) e `JVM-PRB-03` separado de `JVM-PRB-01/02` em `adr-padroes-java/references/deteccao-stack.md`. Saídas e notas em [`avaliacoes/2026-12-01-jvm/`](avaliacoes/2026-12-01-jvm/), pontuação em [`pontuacao.md`](avaliacoes/2026-12-01-jvm/pontuacao.md).

**Resumo histórico da amostra de 2026-10-06:** 14/20 pontos (70%); média 1,4/2 por caso e execução; zero notas 0. Foram rodados
dois pares independentes para A01, A03, A05, A07 e A08, atendendo ao mínimo de cinco casos definido no aceite
da fase 2. A amostra não alcança a meta de 90% nem nota 2 em todos os casos: A05, A07 e A08 receberam nota 1
nas duas execuções. A02, A04 e A06, além de A09–A12, continuam sem avaliação.

**Limite do ensaio:** as respostas foram geradas em sessões independentes com os papéis correspondentes, mas
não foi possível instalar o catálogo em workspaces limpos dedicados. Trate os resultados como amostra
comportamental do catálogo disponível nesta sessão, não como certificação reproduzível de instalação.

**Plano de correção:** melhorar os agentes `java-construtor`, `java-revisor` e `projetista-api` para explicitar,
respectivamente, single-flight e rejeição/degradação no fallback de cache; veredicto PENDENTE, provas e comando
quando testes foram pulados; e atomicidade e comportamento de falha do limitador distribuído. Depois, repetir
A05, A07 e A08 em duas sessões limpas e rodar A02, A04 e A06 para completar A01–A08. A conformidade estrutural
de `validation/java` não substitui essa medição.

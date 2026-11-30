# Checklist 14 — Runtime JVM em container e AWS (Dockerfile, manifests, IaC)

Leia este arquivo ao revisar `Dockerfile`, manifests Kubernetes (Deployment, probes, recursos) ou IaC AWS (IAM, S3, criptografia, tags). O mecanismo está em [devops-cicd](../../devops-cicd/SKILL.md) e [cloud-architect](../../cloud-architect/SKILL.md).

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md).

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `JVM-PRB-01` | Liveness depender de serviço externo — a queda da dependência reinicia todas as réplicas | NÃO DEVERIA | Importante | não | grupo `liveness` incluindo `db`, `redis`, broker ou HTTP externo | Dependência externa no grupo de readiness | `SaudeAplicacao`: dependência fora não derruba liveness |
| `JVM-MEM-01` | Limite de memória do container acima do heap, dimensionado por `MaxRAMPercentage`, sem `-Xmx` acima do limite | DEVERIA | Importante | não | `-Xmx` fixo maior ou igual ao `limits.memory`; container sem limite de memória com `MaxRAMPercentage` | `MaxRAMPercentage` com margem para metaspace, threads e buffers diretos | Teste de carga sem `OOMKilled` e com uso de memória medido |
| `JVM-IMG-01` | Dockerfile multi-stage: imagem de runtime só com JRE, sem Maven nem JDK | DEVERIA | Importante | sim | `FROM maven` ou JDK na imagem final; único estágio com build e execução | Imagem de build separada publicada só para CI | `docker image inspect` (tamanho e camadas) |
| `JVM-IMG-02` | Imagem final roda com usuário não-root | DEVERIA | Importante | não | Dockerfile sem `USER`; `USER root` no estágio final; `runAsUser: 0` no manifest | `runAsNonRoot: true` imposto pelo cluster com usuário definido | `docker run ... id -u` diferente de 0 |
| `JVM-TAG-01` | Imagem com tag `latest` (ou sem tag) em produção | NÃO DEVERIA | Importante | não | `image: app:latest` ou `image: app` sem tag em manifest de produção | Tag de versão ou digest (`@sha256:`) | Pipeline que publica a imagem com a versão do build |
| `JVM-SHD-01` | `server.shutdown: graceful` configurado e `terminationGracePeriodSeconds` maior que `preStop` + `timeout-per-shutdown-phase` | DEVERIA | Importante | não | ausência de `server.shutdown: graceful`; `terminationGracePeriodSeconds` menor ou igual à soma | Job curto sem requisições em andamento | `SaudeAplicacaoTest`; deploy com tráfego sem erro na troca de pods |
| `JVM-PRB-02` | Readiness acoplada a dependência compartilhada por todas as réplicas ou a métrica de carga | NÃO DEVERIA | Importante | não | grupo `readiness` incluindo banco/broker comum a todas as réplicas; readiness que falha por CPU ou fila | Dependência exclusiva da réplica (ex.: cache local aquecendo) | `SaudeAplicacaoTest` |
| `JVM-PRB-03` | Deployment sem `livenessProbe` e `readinessProbe` separadas | NÃO DEVE | Crítico | não | `Deployment` sem probes ou com a mesma probe nos dois papéis | Job/CronJob; sidecar sem tráfego | `kubectl describe` e teste das rotas `/actuator/health/liveness` e `/readiness` |
| `JVM-RES-01` | Container sem `resources.requests` e `resources.limits` | NÃO DEVERIA | Importante | não | container em manifest sem bloco `resources` | `LimitRange` do namespace aplicando defaults, com evidência registrada | `kubectl describe pod` com requests e limits |
| `AWS-IAM-01` | Policy da aplicação com `Action` ou `Resource` curinga | NÃO DEVE | Crítico | não | `"Action": "*"` ou `"servico:*"`; `"Resource": "*"` em escrita; `AdministratorAccess` anexada à role da aplicação | `Resource: "*"` exigido pela própria API (ex.: algumas ações de leitura de metadados), documentado | `terraform plan` revisado; IAM Access Analyzer sem achados |
| `AWS-ENC-01` | Dado em repouso e em trânsito criptografado (S3, EBS, RDS, SQS, tópicos) | DEVERIA | Importante; Crítico com dado sensível | não | recurso sem `kms_key_id`/`server_side_encryption`/`storage_encrypted`; endpoint sem TLS | Criptografia gerenciada pela AWS ativa por padrão e confirmada | `terraform plan` e verificação de conformidade (AWS Config) |
| `AWS-S3-01` | Bucket S3 sem bloqueio de acesso público | NÃO DEVE | Crítico | não | `aws_s3_bucket` sem `aws_s3_bucket_public_access_block` com os quatro bloqueios; ACL `public-read` | Site estático público servido por CloudFront com OAC, documentado | `aws s3api get-public-access-block` |
| `AWS-TAG-01` | Recurso AWS com tags de alocação de custo (serviço, time, ambiente) | DEVERIA | Importante | sim | recurso sem `tags` nem `default_tags` no provider | Recurso que não aceita tags | `terraform plan` com `default_tags` |

## Onde está o mecanismo

- Imagem e memória (`JVM-MEM-01`, `JVM-IMG-01`, `JVM-IMG-02`): [dockerfile-jvm](../../devops-cicd/references/dockerfile-jvm.md).
- Manifests, probes e shutdown (`JVM-PRB-*`, `JVM-SHD-01`, `JVM-RES-01`, `JVM-TAG-01`):
  [kubernetes-manifests](../../devops-cicd/references/kubernetes-manifests.md),
  [probes-graceful-shutdown](../../devops-cicd/references/probes-graceful-shutdown.md).
- AWS (`AWS-*`): [aws](../../cloud-architect/references/aws.md), [padroes-cloud](../../cloud-architect/references/padroes-cloud.md).

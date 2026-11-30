## Why

Com `CFG` e `CRG` resolvidas, a ADR 16 Redução de custo (`CUS`) é a última que sai "pendente no catálogo" quando o
serviço usa AWS. `cloud-architect/references/cost.md` ensina FinOps de forma ampla (savings plans, spot, tiering,
NAT × endpoints, right-sizing), mas não diz o que cobrar no repositório de **um** serviço Java: o IaC e os manifests
que acompanham o código. Custo sem teto (log sem retenção, bucket sem lifecycle, autoscaling sem máximo) passa no
code review porque não há regra com ID. Terceira change da fase 2.

## What Changes

- **Reference nova `cloud-architect/references/custo-por-servico.md`**: controles de custo que vivem no repositório
  do serviço — retenção de log group, lifecycle de S3 e ECR, gateway endpoint (S3/DynamoDB) em vez de NAT, teto de
  autoscaling, `requests` dimensionados por medição, gp3, Graviton/ARM64 e desligamento de ambiente não produtivo —
  com antes/depois em Terraform e YAML e como medir (Cost Explorer por tag, Container Insights). Linkada no
  `SKILL.md` com "quando ler"; `cost.md` continua a referência ampla de FinOps.
- **7 regras verificáveis `CUS`** em `revisao-de-codigo-java/references/checklist-custo.md`.
- **`adr-padroes-java`**: ADR 16 deixa de ser pendente quando há AWS; filtro por tecnologia das áreas `CUS`.
- **Agents**: `java-revisor`, `arquiteto-sistemas` e `arquiteto-cloud` apontam o checklist ou a reference.
- **Validação**: `RegrasVerificaveisTest` exige os 7 IDs `CUS`.

## Capabilities

### New Capabilities
- `reducao-custo`: controles de custo no repositório do serviço e regras `CUS`.

### Modified Capabilities
<!-- Nenhuma. -->

## Impact

- **Skills**: `cloud-architect` (reference nova, `SKILL.md`), `revisao-de-codigo-java` (checklist novo, `SKILL.md`),
  `adr-padroes-java` (`deteccao-stack.md`, gotcha de pendência se precisar), citações em `devops-cicd` e
  `cloud-architect` onde já se ensina.
- **Agents**: `java-revisor`, `arquiteto-sistemas`, `arquiteto-cloud`.
- **Validação**: `RegrasVerificaveisTest`.
- **Evals**: `cloud-architect`, `revisao-de-codigo-java`, `adr-padroes-java`; `/exj:av` em Sonnet 5.5 medium.
- **Fora do escopo**: compra de savings plans/reservas (decisão de conta, não de repositório), Azure/GCP, SNS,
  DynamoDB, AWS de rede (próximas changes); `terraform-engineer` (auxiliar, sem mudança).

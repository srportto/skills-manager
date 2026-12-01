## 1. Garantia mecânica (RED primeiro)

- [x] 1.1 `RegrasVerificaveisTest`: `REGISTRO_FASE2_AWS` com os 7 IDs do design D2
- [x] 1.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado
  - Resultado (2026-11-30): RED em `RegrasVerificaveisTest.citacoesDevemTerDefinicao`, "registro da fase 2 (AWS de rede) sem definição" para os 7 IDs; 50 testes, 1 falha

## 2. Conteúdo e regras

- [x] 2.1 Criar `skills/cloud-architect/references/rede-entrada-aws.md` (D1), citando os IDs e linkando `probes-graceful-shutdown.md`, `sns-fanout.md` e `AWS-TAG-01` sem repetir
- [x] 2.2 `cloud-architect/SKILL.md`: guia de references ("quando ler") e link na tabela de saltos
- [x] 2.3 `revisao-de-codigo-java/references/checklist-runtime-cloud.md`: 7 linhas (D2) e item em "Onde está o mecanismo"
- [x] 2.4 Rodar `mvn -f validation/java/pom.xml verify` e confirmar GREEN
  - Resultado (2026-11-30): `mvn -f validation/java/pom.xml verify` verde, 50 testes, 0 falhas, BUILD SUCCESS

## 3. Roteamento e filtro

- [x] 3.1 `adr-padroes-java/references/deteccao-stack.md`: filtro de `AWS-NET-*` e `AWS-OWN-*` (D3)
- [x] 3.2 Agents: `arquiteto-cloud`, `java-revisor` e `engenheiro-devops` apontam a reference onde rede AWS é tratada

## 4. Evals e fechamento

- [x] 4.1 `cloud-architect/evals/evals.json` (próximo id): "exponha o serviço de pedidos no ECS por API Gateway" → VPC link para NLB interno, SG do serviço só do NLB, health check na readiness, drenagem coerente, stage com throttling e access log
- [x] 4.2 `revisao-de-codigo-java/evals/evals.json` (ids 40–42): (a) NLB alvo do VPC link com `internal = false` → Crítico `AWS-NET-01`; (b) target group HTTP com health check TCP → Importante `AWS-NET-04`; (c) não-violação: `0.0.0.0/0` só no SG do ALB público e SG do serviço restrito → sem achado `AWS-NET-02`
- [x] 4.3 `adr-padroes-java/evals/evals.json` (id 15): Terraform só de SQS e DynamoDB → ADR AWS com `AWS-OWN-01`, sem ID `AWS-NET` com número; conferir que o eval 1 segue sem `AWS-NET` com número
- [x] 4.4 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado aqui
  - Resultado (2026-11-30): `mvn -f validation/java/pom.xml verify` verde, 50 testes, 0 falhas, BUILD SUCCESS
  - Eval 1 de `adr-padroes-java` (sem AWS): expectativa nova para não citar `AWS-NET` nem `AWS-OWN` com número.
  - `java-revisor` e `engenheiro-devops`: a menção à reference ficou em "Foco"/"O que verificar" (prosa), não na tabela de resolução, porque `cloud-architect` não está no frontmatter `skills` desses agents; `arquiteto-cloud` ganhou a linha na tabela.
- [x] 4.5 Commits no padrão `tipo(escopo): resumo`, sem incluir o rename staged de `tangodown-out/`
- [x] 4.6 `/exj:av` nos casos novos (Sonnet 5.5 medium), saída em `docs/catalogo/avaliacoes/2026-11-30-net/`
  - Resultado (2026-11-30): 11/12 e 11/12; NET-04 com 1 (SG do serviço sem egress). Reference corrigida e NET-04 retestado: 2 e 2 → 12/12 e 12/12. Achados 2 e 3 do avaliador (prefix list do S3, serviço existente) aplicados na reference. Saídas em `docs/catalogo/avaliacoes/2026-11-30-net/`.

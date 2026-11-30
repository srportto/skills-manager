## 1. Garantia mecânica (RED primeiro)

- [x] 1.1 `RegrasVerificaveisTest`: `REGISTRO_FASE2_CUS` com os 7 IDs do design D2
- [x] 1.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado

## 2. Conteúdo e regras

- [x] 2.1 Criar `skills/cloud-architect/references/custo-por-servico.md` (D1), citando os IDs `CUS` e linkando `cost.md`, `AWS-TAG-01`, `RES-BLK-01`, `DAD-POL-01`, `JVM-RES-01` sem repetir
- [x] 2.2 `cloud-architect/SKILL.md`: guia de references ("quando ler") e citação de `CUS-ESC-01` no gotcha de autoscaling sem teto
- [x] 2.3 Criar `skills/revisao-de-codigo-java/references/checklist-custo.md` com as 7 regras do D2 e linkar no `SKILL.md` da revisão (tabela-resumo — próximo grupo — e guia de references, no lugar certo)
- [x] 2.4 Rodar `mvn -f validation/java/pom.xml verify` e confirmar GREEN

## 3. Roteamento e filtro

- [x] 3.1 `adr-padroes-java/references/deteccao-stack.md`: filtro `CUS-*`; `adr-padroes-java/SKILL.md`: ajustar o gotcha "Gatilho ausente vence pendência" se ele depender de `CUS` ser pendente
- [x] 3.2 Agents: `java-revisor` (tabela de skills), `arquiteto-sistemas` (linha "Regras verificáveis"), `arquiteto-cloud` (tabela de assuntos com a reference nova)

## 4. Evals e fechamento

- [x] 4.1 `cloud-architect/evals/evals.json`: pedido "reduza o custo AWS deste serviço" com Terraform (log group sem retenção, bucket de logs sem lifecycle, HPA sem máximo) → prioriza os controles do repositório com forma de medir, sem savings plan como mudança de código
- [x] 4.2 `revisao-de-codigo-java/evals/evals.json`: (a) log group sem `retention_in_days` → Importante `CUS-RET-01`; (b) HPA sem `maxReplicas` → `CUS-ESC-01`; (c) não-violação: bucket de dados de negócio com retenção legal declarada → sem achado `CUS-LIF-01`
- [x] 4.3 `adr-padroes-java/evals/evals.json`: serviço com Terraform de SQS e log group, sem VPC nem EBS → ADR de custo com `CUS-RET-01`, sem ID exato `CUS-NAT-01`/`CUS-EBS-01`; conferir evals antigos que esperem `CUS` pendente ou "não aplicável" e ajustar só se o caso mudar
- [x] 4.4 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado aqui
  - Resultado (2026-11-30): `mvn -f validation/java/pom.xml verify` verde, 50 testes, 0 falhas, BUILD SUCCESS
  - Ajuste na revisão: HPA sem `maxReplicas` é inválido no Kubernetes; `CUS-ESC-01` passou a detectar KEDA sem `maxReplicaCount` (default 100) e teto sem conta contra o downstream; eval 32 da revisão e eval 3 do `cloud-architect` ajustados.
- [x] 4.5 Commits no padrão `tipo(escopo): resumo` (incluir arquivos novos; sem o rename `tangodown-out/`)
- [x] 4.6 Rodar `/exj:av` nos casos novos e afetados em Sonnet 5.5 medium e registrar o placar
  - Resultado (2026-11-30): 24/24 (12/12 por execução), sem zeros nem retestes; pontuação em `docs/catalogo/avaliacoes/2026-11-30-cus/pontuacao.md`

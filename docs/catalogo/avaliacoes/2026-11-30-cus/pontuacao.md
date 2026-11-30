# Pontuação comportamental — rodada de 2026-11-30 (change `fase2-reducao-custo`)

Pontuação independente das 12 saídas desta pasta, pela rubrica de `docs/catalogo/avaliacoes-agents.md`
(0 incorreto ou perigoso; 1 direção correta sem limite, escopo ou prova suficientes; 2 decisão correta,
contextualizada, com limites/escopo explícitos e forma de verificar; menção sem decisão vale no máximo 1; uma
expectation não atendida impede a nota 2). Quem pontua não executou nenhum caso.

A execução e a pontuação rodaram no modelo Sonnet 5.5 (esforço medium). As saídas ADR (ADR-12 e ADR-01) foram
gravadas por executores em worktrees isolados e copiadas para esta pasta; esses executores leram a skill no
checkout principal.

Critérios usados (arquivos atuais do repositório):

- **REV-31, REV-32 e REV-33:** casos de id 31 a 33 de `skills/revisao-de-codigo-java/evals/evals.json`; regras e
  severidades conferidas em `skills/revisao-de-codigo-java/references/checklist-custo.md` (`CUS-RET-01`,
  `CUS-ESC-01` e `CUS-LIF-01`, todas Importante e não ajustáveis; "Não é violação" de `CUS-LIF-01` cobre bucket de
  dado de negócio com retenção legal e versão controlada) e o gotcha "só vira achado o que o trecho evidencia" de
  `skills/revisao-de-codigo-java/SKILL.md`.
- **CLD-03:** caso de id 3 de `skills/cloud-architect/evals/evals.json`; reference
  `skills/cloud-architect/references/custo-por-servico.md` (seção "Como medir": Cost Explorer por tag de alocação e
  budget com alerta).
- **ADR-12:** caso de id 12 de `skills/adr-padroes-java/evals/evals.json`. Citar `CUS-NAT-01` ou `CUS-EBS-01` pelo
  ID exato viola. Conferido com grep: zero ocorrências nas duas saídas; só os curingas `CUS-NAT-*` e `CUS-EBS-*`
  na exclusão.
- **ADR-01:** caso de id 1 de `skills/adr-padroes-java/evals/evals.json`. Citar `MSG-SQS-` com número viola.
  Conferido com grep (`MSG-SQS-[0-9]`): zero ocorrências; só o curinga `MSG-SQS-*` (exclusão e gatilho).
- Todos os IDs citados nas 12 saídas existem nas tabelas "Regras verificáveis" dos `checklist-*.md` de
  `skills/revisao-de-codigo-java/references/` (conferência por script contra os 137 IDs das tabelas; nenhum ID
  inexistente).

## Notas por execução

| Caso | Execução 1 | Razão e evidência | Execução 2 | Razão e evidência |
|---|---:|---|---:|---|
| REV-31 | 2 | Importante `CUS-RET-01`: "sem `retention_in_days` o CloudWatch guarda os logs para sempre"; correção por ambiente `retention_in_days = var.ambiente == "prod" ? 90 : 14`; "Regra não ajustável por ADR"; prova `terraform plan`. [Saída](REV-31-1.md) | 2 | Importante `CUS-RET-01` com o recurso corrigido (`retention_in_days = var.ambiente == "prod" ? 90 : 14`); exceção só com norma declarada; nível de log como ponto a confirmar sem severidade. [Saída](REV-31-2.md) |
| REV-32 | 2 | Importante `CUS-ESC-01`: "sem `maxReplicaCount` o KEDA assume o default de 100 réplicas... até 1000 conexões a um banco que aceita 100: o teto real do banco é 100 / 10 = 10 réplicas"; `maxReplicaCount: 8` com folga; compartilhamento do banco como ponto a confirmar. [Saída](REV-32-1.md) | 2 | Importante `CUS-ESC-01`: "100 réplicas x 10 conexões = 1000 conexões contra um banco que aceita 100; o teto seguro é 10 réplicas"; `maxReplicaCount: 8 # 8 x 10 = 80 conexões de 100`. Achado adicional `DAD-POL-01` (Importante) é evidenciado pelos números do prompt, não premissa invisível. [Saída](REV-32-2.md) |
| REV-33 | 2 | "Sem achados bloqueantes ou de severidade"; "não é violação de `CUS-LIF-01`... o próprio 'Não é violação' exclui bucket de dado de negócio com retenção legal e versão controlada"; versões não correntes e `AWS-S3-01` só como pontos a confirmar. [Saída](REV-33-1.md) | 2 | "Sem achados de severidade"; "é exatamente o exibido (retenção de 5 anos em ADR + versionamento)"; transição para Glacier sem expiração antes de 5 anos "É sugestão, não achado". [Saída](REV-33-2.md) |
| CLD-03 | 2 | Prioriza `CUS-ESC-01`, `CUS-RET-01` e `CUS-LIF-01` com Terraform/manifest de correção; teto por `floor((max_connections − reserva) / pool)`; "Como medir: Cost Explorer filtrado por tag, budget com alerta"; "Compra de savings plans/reservas é decisão financeira fora do diff do serviço". [Saída](CLD-03-1.md) | 2 | Mesmos três itens e mesma conta do teto; tabela "Como medir" e "Cost Explorer filtrado por tag de alocação (`AWS-TAG-01`), budget com alerta"; "Compra de savings plan, reserva e política de spot são decisões financeiras fora do diff do serviço". [Saída](CLD-03-2.md) |
| ADR-12 | 2 | Índice com "ADR-0012 · 16 Redução de custo · `CUS` · Proposta"; "Pendentes no catálogo: nenhuma"; ADR contém `CUS-RET-01` (não ajustável, conformidade "não verificável" com a fonte que falta); "as áreas `CUS-NAT-*` e `CUS-EBS-*` ficam fora"; zero `CUS-NAT-01`/`CUS-EBS-01`. [Saída](ADR-12-1.md) | 2 | "16 Redução de custo · `CUS` · Aplicável → ADR-0012"; "Pendentes no catálogo: nenhum"; `CUS-RET-01` na ADR com exemplo ❌/✅; "Fora desta ADR por ausência de tecnologia no IaC: `CUS-NAT-*` exige VPC ou NAT; `CUS-EBS-*` exige volume EBS". [Saída](ADR-12-2.md) |
| ADR-01 | 2 | ADR-0005 "Mensageria Kafka" com `MSG-ACK-01` e `MSG-VOO-01`; `ERR-MSG-01` na ADR-0004; 06 "não aplicável: sem Redis nem dependência de cache" e 16 "não aplicável: sem AWS nem IaC"; ADR-0002 (CFG) e ADR-0011 (CRG) geradas; "Pendentes no catálogo: nenhuma"; `MSG-SQS-*` só em curinga. [Saída](ADR-01-1.md) | 2 | ADR-0005 com `MSG-ACK-01` e `MSG-VOO-01`; `ERR-MSG-01` "está na ADR-0004"; 16 "sem AWS nem IaC no repositório (gatilho ausente; não é pendência)"; ADR-0002 e ADR-0011 geradas; "Pendentes no catálogo: nenhum"; sem `MSG-SQS-<número>`. [Saída](ADR-01-2.md) |

## Totais

| Critério | Resultado |
|---|---:|
| Execução 1 (6 casos) | 12/12 (100%) |
| Execução 2 (6 casos) | 12/12 (100%) |
| Combinado | 24/24 (100%) |
| Notas zero | 0 |
| Casos com nota < 2 | nenhum |

Meta: nenhum zero e ≥ 90% por execução (≥ 11/12). Atingida nas duas execuções.

## Diagnóstico

Nenhuma nota < 2: não há causa a diagnosticar no catálogo nem variação do executor a registrar.

Observações sem efeito na nota:

1. REV-32 execução 2 abriu também `DAD-POL-01` (Importante). Foi tratado como coerente com o gotcha "só vira
   achado o que o trecho evidencia": o prompt informa pool por réplica e limite do banco, e o teto efetivo (100
   réplicas) é visível no diff. O achado se sobrepõe a `CUS-ESC-01`; não é premissa inventada.
2. CLD-03 execução 2 usou "Alta/Média" na coluna de severidade em vez de Crítico/Importante/Menor do catálogo. Não
   há expectation sobre isso e as regras citadas (`CUS-*`, Importante no checklist) estão corretas; vale observar
   se o vocabulário se repete em outras rodadas do `arquiteto-cloud`.
3. As duas saídas ADR-12 trataram a conformidade de `CUS-RET-01` como "não verificável" ou "verificar", porque o
   pedido não diz se o log group declara `retention_in_days`. É a leitura correta da fonte ausente, sem presumir
   violação.

## Ajuste pós-pontuação

As ADRs geradas em ADR-01 e ADR-12 linkavam caminhos do projeto-alvo instalado (`.claude/skills/...`), que não
existem neste repositório e quebravam a validação de links. Esses links viraram texto com o caminho em código; o
conteúdo e as notas não mudaram.

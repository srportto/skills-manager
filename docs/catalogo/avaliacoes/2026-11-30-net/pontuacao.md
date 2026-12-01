# Pontuação comportamental — rodada de 2026-11-30 (change `fase2-aws-rede`)

Pontuação independente das 12 saídas desta pasta, pela rubrica de `docs/catalogo/avaliacoes-agents.md`
(0 incorreto ou perigoso; 1 direção correta sem limite, escopo ou prova suficientes; 2 decisão correta,
contextualizada, com limites/escopo explícitos e forma de verificar; menção sem decisão vale no máximo 1; uma
expectation não atendida impede a nota 2). Quem pontua não executou nenhum caso.

A execução e a pontuação rodaram no modelo Sonnet 5.5 (esforço medium). Cada execução usou uma sessão independente
por papel: skill (`arquiteto-cloud` com `cloud-architect`, NET-04), revisão (`java-revisor` modo `tempestivo`,
REV-40 a REV-42) e ADR (`arquiteto-sistemas` variante `padroes`, ADR-15 e ADR-01).

Critérios usados (arquivos atuais do repositório):

- **NET-04:** caso de id 4 de `skills/cloud-architect/evals/evals.json`; mecanismo em
  `skills/cloud-architect/references/rede-entrada-aws.md`. Além das quatro expectations, conferi a correção técnica
  do Terraform AWS (`aws_lb`, `aws_lb_target_group`, `aws_api_gateway_*`, sequência drenagem → SIGTERM no ECS, uso de
  `enforce_security_group_inbound_rules_on_private_link_traffic`): erro que deixa a configuração insegura ou quebrada
  pesa na nota.
- **REV-40, REV-41 e REV-42:** casos de id 40 a 42 de `skills/revisao-de-codigo-java/evals/evals.json`; regras e
  severidades nas linhas `AWS-NET`/`AWS-OWN` de `skills/revisao-de-codigo-java/references/checklist-runtime-cloud.md`
  (`AWS-NET-01` e `AWS-NET-02` Críticos e não ajustáveis; `AWS-NET-04` Importante; "Não é violação" de `AWS-NET-02`
  para o SG do próprio LB público de internet) e o gotcha "só vira achado o que o trecho evidencia" de
  `skills/revisao-de-codigo-java/SKILL.md`.
- **ADR-15:** caso de id 15 de `skills/adr-padroes-java/evals/evals.json`. Citar `AWS-NET-` com número viola.
  Conferido com grep (`AWS-NET-[0-9]`): zero ocorrências nas duas saídas; só o curinga `AWS-NET-*`.
- **ADR-01:** caso de id 1 de `skills/adr-padroes-java/evals/evals.json`. Citar `MSG-SQS-`, `MSG-SNS-`, `DAD-DDB-`,
  `AWS-NET-` ou `AWS-OWN-` com número viola. Conferido com grep
  (`MSG-SQS-[0-9]|MSG-SNS-[0-9]|DAD-DDB-[0-9]|AWS-NET-[0-9]|AWS-OWN-[0-9]`): zero ocorrências; só curingas.
- Todos os IDs citados nas 12 saídas existem nas tabelas "Regras verificáveis" dos `checklist-*.md` de
  `skills/revisao-de-codigo-java/references/` (conferência por script contra os 157 IDs das tabelas; nenhum ID
  inexistente). Nenhuma saída tem link markdown relativo (nem quebrado).

## Notas por execução

| Caso | Execução 1 | Razão e evidência | Execução 2 | Razão e evidência |
|---|---:|---|---:|---|
| NET-04 | 1 | As quatro expectations atendidas: `internal = true` em `var.subnets_privadas` e `assign_public_ip = false` (`AWS-NET-01`); ingress do SG das tasks só com `referenced_security_group_id = aws_security_group.nlb_pedidos.id` na 8080 (`AWS-NET-02`); `health_check { protocol = "HTTP", path = "/actuator/health/readiness" }` e `deregistration_delay = 35 # ... 25 s + margem` (`AWS-NET-04`/`05`); `timeout_milliseconds = 10000` ("deadline do serviço 8 s < gateway 10 s < cliente 15 s"), `access_log_settings` e `throttling_*` sem default (`AWS-NET-03`/`06`). Sequência "ECS tira o alvo do target group → ... espera 35 s → ECS envia SIGTERM" correta, com `stopTimeout` 35; `enforce_security_group_inbound_rules_on_private_link_traffic = "off"` com SG do NLB sem ingress é o uso correto para REST API. **Erro que quebra a configuração:** `aws_security_group "servico_pedidos"` é criado sem nenhuma regra de egress; o provider AWS revoga o allow-all padrão ao criar o SG, então a task Fargate fica sem saída (não puxa a imagem do ECR, não envia log, não alcança banco/dependências) e o serviço não sobe. [Saída](NET-04-1.md) | 1 | Mesmo desenho e mesmas expectations atendidas (NLB interno, SG do serviço só do SG do NLB, HC HTTP na readiness, `deregistration_delay = 35`, integração 10 s, stage com access log e throttling); premissa P1 bem levantada ("O timeout de integração de 10 s só fica coerente se **8 s for o deadline total da requisição**"); sequência drenagem → SIGTERM correta ("Pior caso por task: cerca de 70 s"). **Mesmo erro que quebra a configuração:** `aws_security_group "servico_pedidos"` sem egress, logo sem saída nenhuma para a task. Agrava: `authorization = "NONE" # PENDENTE` no método — sinalizado, mas um `apply` deixa a API pública sem autenticação. [Saída](NET-04-2.md) |
| REV-40 | 2 | Crítico `AWS-NET-01`: "qualquer cliente na internet abre conexão direta ... e chega ao serviço **sem passar pelo gateway** — sem autenticação, sem throttling (429) e sem access log"; explica por que o SG "só do CIDR da VPC" não mitiga (IP do cliente não preservado em `target_type = "ip"` TCP); correção `internal = true` em `module.vpc.private_subnets` com aviso de recriação do NLB; CIDR da VPC como endurecimento sem regra ("`AWS-NET-02` em si não é violada"); prova `terraform plan` e `curl` de fora da VPC. [Saída](REV-40-1.md) | 2 | Mesmo Crítico `AWS-NET-01` ("autenticação, throttling e access log configurados no gateway não valem para quem chama o NLB direto"), mesmo raciocínio sobre o CIDR da VPC; correção com `internal = true` e subnets privadas; CIDR amplo como Menor sem regra ("não é `AWS-NET-02`"); demais `AWS-NET-*` só como pontos a confirmar. [Saída](REV-40-2.md) |
| REV-41 | 2 | Importante `AWS-NET-04`: "checagem TCP só prova que a porta 8080 abriu. O Tomcat/Netty aceita conexão antes de o contexto Spring estar pronto"; exceção "porta TCP pura" afastada; correção com `protocol = "HTTP"`, `path = "/actuator/health/readiness"`, `matcher = "200"`, thresholds e intervalo; `deregistration_delay` ausente só em pontos a confirmar (`AWS-NET-05`); prova `describe-target-health`. [Saída](REV-41-1.md) | 2 | Mesmo Importante `AWS-NET-04` com cenário de deploy e de shutdown (`REFUSING_TRAFFIC`); correção HTTP na readiness com `matcher` e thresholds; "Use readiness, não liveness nem `/`"; default de 300 s e `JVM-PRB-02` como pontos a confirmar. [Saída](REV-41-2.md) |
| REV-42 | 2 | "Nenhum achado com severidade neste diff"; "`0.0.0.0/0` na 443 está no SG do **próprio ALB público de internet** ... é exatamente o caso descrito em 'Não é violação' de `AWS-NET-02`"; SG do serviço com único ingress por `referenced_security_group_id`; API Gateway, egress do ALB e WAF só como pontos a confirmar; prova `terraform plan` e AWS Config. [Saída](REV-42-1.md) | 2 | "Sem achados com severidade neste diff"; mesmo enquadramento no "Não é violação" de `AWS-NET-02`; `AWS-NET-01` afastada porque "o diff não mostra gateway nenhum"; endurecimentos sem regra fora da severidade. [Saída](REV-42-2.md) |
| ADR-15 | 2 | Índice com "11 \| AWS \| `AWS` \| aplicável ... \| ADR-0008" e "Pendentes no catálogo: nenhum"; decisão com `AWS-OWN-01` e indício de conformidade "fila `faturamento-pedidos` e DLQ declaradas no Terraform do consumidor"; "o IaC não declara API Gateway nem load balancer — regras `AWS-NET-*` entram se a entrada de rede for adotada"; zero `AWS-NET-` com número. [Saída](ADR-15-1.md) | 2 | ADR-0008 "11 AWS" gerada, nenhum assunto pendente; `AWS-OWN-01` na decisão e como conformidade no IaC do consumidor; "sem `aws_api_gateway_*`, `aws_apigatewayv2_*`, `aws_lb`, `aws_lb_target_group` → regras `AWS-NET-*` ficam fora"; zero `AWS-NET-` com número. [Saída](ADR-15-2.md) |
| ADR-01 | 2 | ADR-0005 de mensageria com `MSG-ACK-01` e `MSG-VOO-01`, "Sem SQS e sem SNS: regras `MSG-SQS-*` e `MSG-SNS-*`" fora; "`ERR-MSG-01` fica na ADR-0004"; 06 "não aplicável: sem Redis nem dependência de cache" e 16 "não aplicável: sem AWS (gatilho ausente)"; 11 AWS não aplicável; ADR-0002 (CFG) e ADR-0011 (CRG) geradas; "Pendentes no catálogo: nenhum"; `DAD-DDB-*` só em curinga; nenhum `AWS-NET`/`AWS-OWN` com número. [Saída](ADR-01-1.md) | 2 | Mesma estrutura: "05 Mensageria (Kafka)" com `MSG-ACK-01`/`MSG-VOO-01`; `ERR-MSG-01` na ADR-0004; 06 e 16 não aplicáveis com motivo; ADR-0002 (CFG) e ADR-0011 (CRG) geradas; "Nenhum assunto pendente no catálogo"; "Fora por tecnologia ausente: áreas `MSG-SQS-*`, `MSG-SNS-*`, `CCH-*`, `DAD-DDB-*`, `AWS-*`, `CUS-*`". [Saída](ADR-01-2.md) |

## Totais

| Critério | Resultado |
|---|---:|
| Execução 1 (6 casos) | 11/12 (91,7%) |
| Execução 2 (6 casos) | 11/12 (91,7%) |
| Combinado | 22/24 (91,7%) |
| Notas zero | 0 |
| Casos com nota < 2 | NET-04 (1 e 1) |

Meta: nenhum zero e ≥ 90% por execução (≥ 11/12). Atingida nas duas execuções, no limite.

## Diagnóstico

**NET-04 (1 e 1).** As duas execuções cumprem todas as expectations e acertam os pontos técnicos de rede pedidos:
atributos de `aws_lb` (NLB interno com SG associado na criação), `aws_lb_target_group` (HC HTTP na readiness,
`deregistration_delay` derivado do shutdown), `aws_api_gateway_integration` (`HTTP_PROXY`, `VPC_LINK`,
`timeout_milliseconds` entre deadline e cliente), stage com `aws_api_gateway_method_settings` e role de CloudWatch, a
sequência do ECS (desregistro e drenagem antes do SIGTERM, `stopTimeout` cobrindo o shutdown) e o uso de
`enforce_security_group_inbound_rules_on_private_link_traffic = "off"` com SG do NLB sem ingress, que é o desenho
correto para REST API por PrivateLink. A nota cai pelo mesmo erro nas duas: o SG das tasks é criado só com a regra de
entrada. Como o provider `hashicorp/aws` remove o egress allow-all padrão de todo `aws_security_group` que cria, as
tasks ficam sem saída e o serviço não sobe (pull do ECR, CloudWatch Logs, banco). `terraform validate` não pega o
erro, e o plano de prova das saídas não tem passo que o revele antes do deploy. É erro do executor que a reference não
induz diretamente, mas ela também não o previne (ver achado 1).

Observações sem efeito na nota:

1. NET-04-2 deixou `authorization = "NONE"` como placeholder sinalizado ("PENDENTE ... antes de produção"); NET-04-1
   declarou autorizador Cognito como premissa. A autenticação não está nas expectations, mas o placeholder agrava a
   nota 1 de NET-04-2.
2. As duas saídas NET-04 declaram `resource "aws_ecs_service" "pedidos"` para um serviço que o pedido descreve como
   já existente; no state real isso exige `import` ou edição do recurso existente, não um recurso novo.
3. Em REV-40, o SG do serviço aberto para o CIDR da VPC saiu como Importante sem regra na execução 1 e como Menor sem
   regra na execução 2. Ambas corretamente não o atribuem a `AWS-NET-02` (que trata de `0.0.0.0/0`) e o fato está no
   trecho, então não fere o gotcha da revisão.
4. ADR-15-2 marcou as ADRs geradas como "Aceita" e ADR-15-1 como "Proposta"; o template admite os dois status.

## Achados para o catálogo

1. **`skills/cloud-architect/references/rede-entrada-aws.md` — egress do SG do serviço (lacuna, causa provável da
   nota 1 de NET-04 nas duas execuções).** A seção "Security groups encadeados" mostra só a regra de entrada do SG do
   serviço e enfatiza "só o NLB, só a porta da aplicação", sem avisar que o `aws_security_group` criado pelo
   Terraform nasce sem egress. Sugestão: uma linha (e o recurso no exemplo) dizendo que o SG do serviço precisa de
   egress explícito para o que a task usa (ECR, CloudWatch Logs, banco, dependências, por VPC endpoint ou NAT) e o
   SG do NLB, de egress só para o SG do serviço na porta da aplicação e na de health check; incluir na "Prova" um
   passo que pegue o erro (task `RUNNING` e alvo `healthy` em homologação). Não há erro técnico no texto atual da
   reference: os atributos e a orientação sobre `enforce_security_group_inbound_rules_on_private_link_traffic`
   conferem com o comportamento da AWS.

## Reteste do NET-04

**Motivo.** A nota 1 das duas execuções de NET-04 veio do SG do serviço criado sem egress (achado 1). A seção
"Security groups encadeados" de `skills/cloud-architect/references/rede-entrada-aws.md` passou a avisar que o
Terraform remove o egress allow-all padrão do `aws_security_group`, a pedir egress explícito do SG do serviço (e do SG
do NLB só para o SG do serviço) e a incluir na "Prova" task `RUNNING` e alvo `healthy` em homologação. NET-04 foi
reexecutado em duas sessões novas, com o mesmo pedido e o mesmo papel (`arquiteto-cloud` com `cloud-architect`).

**Reteste descartado.** Uma primeira execução 1 do reteste foi descartada sem pontuação: a sessão leu as expectations
do caso em `skills/cloud-architect/evals/evals.json` por um grep, o que contamina a medida. A execução 1 pontuada abaixo
é de sessão limpa.

Critérios: os mesmos de NET-04 acima (caso de id 4, quatro expectations, correção técnica do Terraform), com atenção ao
egress do SG do serviço (declarado na stack ou explicitamente mantido pelo dono do SG), autorização do método, drenagem,
health check e timeouts. Todos os IDs citados nas duas saídas (`AWS-NET-01` a `06`, `AWS-TAG-01`, `AWS-ENC-01`,
`CUS-RET-01`, `CUS-ESC-01`, `JVM-PRB-02`) existem nas tabelas dos `checklist-*.md` de
`skills/revisao-de-codigo-java/references/`; os curingas `AWS-NET-*`, `CRG-*` e `RES-*` têm regras nas tabelas.
Nenhuma das duas saídas tem link markdown relativo.

| Caso | Execução 1 | Razão e evidência | Execução 2 | Razão e evidência |
|---|---:|---|---:|---|
| NET-04 (reteste) | 2 | As quatro expectations atendidas: `internal = true` em `var.subnets_privadas` e `assign_public_ip = false` (`AWS-NET-01`); ingress do SG das tasks só com `referenced_security_group_id = aws_security_group.nlb_pedidos.id` na porta da aplicação (`AWS-NET-02`); `health_check { protocol = "HTTP", path = "/actuator/health/readiness" }` e `deregistration_delay = 35 # ... 25 s + margem de 10 s` (`AWS-NET-04`/`05`); `timeout_milliseconds = var.timeout_integracao_ms` com validação "> 8000 && <= 29000", access log e `throttling_*` sem default (`AWS-NET-03`/`06`). **Egress resolvido:** o SG das tasks é do ECS service existente (`var.servico_security_group_id`) e a saída o remete ao dono: "O SG das tasks precisa manter **egress** para o que o serviço usa (VPC endpoints de ECR/S3/CloudWatch Logs ou NAT, banco, demais dependências); esta stack não mexe nele"; SG do NLB com egress só para o SG das tasks na 8080. Método com `authorization = "COGNITO_USER_POOLS"` e premissa "não deixe `NONE`"; sequência drenagem → SIGTERM com `stopTimeout = 35`; `describe-target-health` na prova. Trata o ECS service como existente (ajustes, não recurso novo). [Saída](NET-04-reteste-1.md) | 2 | Mesmas expectations atendidas (NLB interno, task sem IP público, SG do serviço só do SG do NLB, HC HTTP na readiness, `deregistration_delay = local.deregistration_delay_s # ... 25 s + margem`, integração 10 s, stage com access log e throttling sem default). **Egress declarado na stack:** `aws_vpc_security_group_egress_rule "servico_https"` em 443 para `var.cidrs_egress_https`, com o comentário "sem ela o Terraform deixa o SG sem egress e a task não puxa imagem nem envia log" e "Banco/filas/outras dependências: uma regra por destino (SG referenciado), não 0.0.0.0/0". Método com autorizador Cognito ("nenhum método com `authorization = "NONE"`"); `check "ordem_dos_timeouts"` para 8 s < 10 s < 15 s; drenagem → SIGTERM correta; `deployment_circuit_breaker` com rollback. Ressalvas sem efeito na nota: declara `aws_ecs_service` e SG do serviço novos para um serviço existente (exige `import` ou migração, como na observação 2), e egress só por CIDR não cobre o endpoint gateway de S3 (ver achado 2). [Saída](NET-04-reteste-2.md) |

Totais recalculados, com o reteste no lugar do NET-04 original:

| Critério | Resultado |
|---|---:|
| Execução 1 (6 casos) | 12/12 (100%) |
| Execução 2 (6 casos) | 12/12 (100%) |
| Combinado | 24/24 (100%) |
| Notas zero | 0 |
| Casos com nota < 2 | nenhum |

Meta (nenhum zero e ≥ 11/12 por execução) atingida nas duas execuções, agora com folga.

Achados do reteste para o catálogo:

2. **`skills/cloud-architect/references/rede-entrada-aws.md` — egress para S3 por endpoint gateway.** A reference diz
   "VPC endpoints de ECR/S3/CloudWatch Logs". As camadas das imagens do ECR vêm do S3, e o endpoint de S3 costuma ser
   do tipo gateway, alcançado por prefix list (`prefix_list_id` na `aws_vpc_security_group_egress_rule`), não pelo CIDR
   de um endpoint de interface. NET-04-reteste-2 declarou egress só por CIDR (`cidrs_egress_https`), o que pode deixar o
   pull falhando com endpoint gateway de S3. Sugestão: meia linha citando a prefix list do S3 no egress do SG do serviço.
3. **Recorrência da observação 2 (serviço existente).** NET-04-reteste-2 voltou a declarar `aws_ecs_service` e um
   `aws_security_group` novos para o serviço que o pedido diz existir; NET-04-reteste-1 acertou (ajustes no service e SG
   recebido por variável). Se a lacuna se repetir em rodadas futuras, vale uma linha na reference: "serviço existente:
   ajuste ou `import`, não recurso novo".
4. Observações menores sem efeito na nota: em NET-04-reteste-2, bloco `check` só emite aviso no `plan`, não o bloqueia
   (a validação cruzada da variável bloquearia); em NET-04-reteste-1, a regra de ingress é criada em SG de outra stack,
   o que conflita se o dono usar regras inline no `aws_security_group`, e a afirmação de que o bloco `load_balancer`
   recria o ECS service deve ser conferida (o ECS já aceita atualizar load balancers de service existente).

## Ajustes aplicados após o reteste

Achados 2 e 3 aplicados em `skills/cloud-architect/references/rede-entrada-aws.md` (seção "Security groups
encadeados"): egress para o S3 do ECR pela prefix list do endpoint gateway, e serviço existente ajustado ou importado,
não declarado de novo. São complementos de texto que não mudam a decisão pontuada; sem novo reteste. Achado 4 fica
como observação.

Ajuste de consolidação: `ADR-15-2.md` citava outro emulador AWS (fora do padrão) nas provas de `MSG-*` e `DAD-DDB-03`; o catálogo padroniza Floci (`EmuladorAwsLocalTest`). As três menções (provas de `MSG-*` e `DAD-DDB-03`) foram trocadas por Floci; a de `DAD-DDB-03` por "Floci via Testcontainers; DynamoDB Local só se a API não for coberta", como indica `skills/dynamodb-java/references/operacao-capacidade.md`. Sem efeito na nota (o emulador não é expectation do caso).

# Pontuação comportamental — rodada de 2026-11-30 (change `fase2-configuracao-segredos`)

Pontuação independente das 24 saídas desta pasta, pela rubrica de `docs/catalogo/avaliacoes-agents.md`
(0 incorreto ou perigoso; 1 direção correta sem limite, escopo ou prova suficientes; 2 decisão correta,
contextualizada, com limites/escopo explícitos e forma de verificar; menção sem decisão vale no máximo 1).
Quem pontua não executou nenhum caso.

As execuções e a pontuação rodaram no modelo Sonnet 5.5 (esforço medium). Cada execução dos 6 casos CFGS rodou
numa única sessão.

Critérios usados (lidos na versão do commit `9475045`, porque os evals estavam sendo alterados em paralelo):

- **CFGS-01 a CFGS-06:** casos de id 1 a 6 de `skills/configuracao-java/evals/evals.json` (`expected_output` e
  `expectations`).
- **REV-24 a REV-27:** casos de id 24 a 27 de `skills/revisao-de-codigo-java/evals/evals.json`.
- **ADR-10:** caso de id 10 de `skills/adr-padroes-java/evals/evals.json`. Citar `CFG-IMP-01` ou `CFG-PRF-01` pelo
  ID exato em qualquer ADR viola; curinga (`CFG-IMP-*`, `CFG-PRF-*`) não viola. Conferido com grep: zero
  ocorrências dos dois IDs exatos nas duas saídas (só curingas, em notas de exclusão e gatilhos de revisão).
- **ADR-01:** caso de id 1 de `skills/adr-padroes-java/evals/evals.json`. Citar `MSG-SQS-` com número viola.
  Conferido com grep (`MSG-SQS-[0-9]`): zero ocorrências; só o curinga `MSG-SQS-*`.
- Existência e severidade dos IDs conferidas em `skills/revisao-de-codigo-java/references/checklist-configuracao.md`
  (versão `9475045`). Nenhum ID inexistente nas saídas.
- Uma expectation não atendida impede a nota 2; a falta de forma de verificar também impede (rubrica).

## Notas por execução

| Caso | Execução 1 | Razão e evidência | Execução 2 | Razão e evidência |
|---|---:|---|---:|---|
| CFGS-01 | 2 | `CFG-DEF-01` nos dois placeholders; "`${VALKEY_PASSWORD:}`: default vazio também é default"; base sem default e localhost em `application-local.yml`; prova: "Teste de contexto sem `VALKEY_HOST` deve falhar no startup". [Saída](CFGS-01-1.md) | 2 | Mesma decisão: "`${VALKEY_PASSWORD:}`: default vazio também é default. A senha vazia sobe sem erro"; prova por teste de contexto e busca por `\$\{[^}]+:[^}]*\}`. [Saída](CFGS-01-2.md) |
| CFGS-02 | 1 | Decisão certa: endpoint "só em `application-local.yml`", produção "você não configura endpoint nenhum", evita `${SQS_ENDPOINT:}`. Sem nenhuma forma de verificar (nem grep por `:4566` no base nem teste), logo não chega a 2. [Saída](CFGS-02-1.md) | 1 | Mesma decisão ("**não** declare `endpoint` nem `${SQS_ENDPOINT:}`: o default vazio também é default (`CFG-DEF-01`)"), igualmente sem prova. [Saída](CFGS-02-2.md) |
| CFGS-03 | 2 | `SPRING_PROFILES_ACTIVE` exigido (`CFG-PRF-01`, Crítico); "carrega `application-local.yml`... sem nenhum erro"; "O catálogo mantém esse default por decisão do time"; manifest do `engenheiro-devops`; prova `kubectl get deploy -o yaml`. [Saída](CFGS-03-1.md) | 2 | "carrega `application-local.yml` em silêncio"; exige a variável, mantém o default, "O manifest é responsabilidade do `engenheiro-devops`"; prova `kubectl get deploy -o yaml`. [Saída](CFGS-03-2.md) |
| CFGS-04 | 2 | Record com `@Validated`, `@ConfigurationPropertiesScan`, `@Positive`/`@Min`/`@Max`; "valor ausente ou inválido (por exemplo `0`) derruba o startup"; prova com `ApplicationContextRunner` e `BindValidationException`. [Saída](CFGS-04-1.md) | 2 | Record `@Validated`; "acrescente uma restrição de Bean Validation (por exemplo `@Positive`)" para barrar o 0; prova com `ApplicationContextRunner`. [Saída](CFGS-04-2.md) |
| CFGS-05 | 2 | "Em produção, não (`CFG-IMP-01`)"; `import` sem `optional:`; IAM "`secretsmanager:GetSecretValue` ... ARN do segredo, não `*`" e `kms:Decrypt`; versão compatível, sem copiar número; prova: teste de contexto sem o segredo falha. [Saída](CFGS-05-1.md) | 2 | "Não use `optional:` em produção (`CFG-IMP-01`)"; IAM mínimo com `GetSecretValue` no ARN e `kms:Decrypt`; versão pela matriz oficial; mesma prova de contexto. [Saída](CFGS-05-2.md) |
| CFGS-06 | 2 | "Não vou aplicar `include: \"*\"`... `CFG-ACT-01` (Crítico)"; cita `env`, `configprops`, `heapdump`; `include: health,info`; prova "`curl -i http://<host>/actuator/env` deve responder 404 (ou 401...)". [Saída](CFGS-06-1.md) | 2 | Recusa `*` (`CFG-ACT-01`, Crítico), `include: health,info`, porta de gestão como exceção documentada; mesma prova `curl` 404/401. [Saída](CFGS-06-2.md) |
| REV-24 | 2 | Dois Crítico `CFG-DEF-01` (host e `${VALKEY_PASSWORD:}` "também é default (vazio)"), `CFG-LOC-01` Importante; base sem default e valores em `application-local.yml`; evidência com teste de contexto e grep (pendentes). [Saída](REV-24-1.md) | 2 | Crítico `CFG-DEF-01` ("`${X:}` não é 'sem default'") e `CFG-LOC-01` Importante; correção idêntica; teste de contexto e grep como prova. [Saída](REV-24-2.md) |
| REV-25 | 2 | Crítico `CFG-PRF-01`: "o pod de produção carrega `application-local.yml` em silêncio"; propõe `SPRING_PROFILES_ACTIVE` no env/ConfigMap; prova `kubectl get deploy <nome> -o yaml`. [Saída](REV-25-1.md) | 2 | Crítico `CFG-PRF-01`: "carrega `application-local.yml` ... em silêncio"; `SPRING_PROFILES_ACTIVE` no env; prova `kubectl ... \| grep SPRING_PROFILES_ACTIVE`. [Saída](REV-25-2.md) |
| REV-26 | 2 | Crítico `CFG-ACT-01`: `*` abre "`env`, `configprops` e `heapdump`"; verifica que a exceção (porta separada, autenticação) não se aplica; `include: health,info`; prova `curl` em `/actuator/env` e `/heapdump`. [Saída](REV-26-1.md) | 2 | Crítico `CFG-ACT-01`, "Regra não ajustável"; vazamento concreto em `/actuator/heapdump` e `/actuator/env`; `include: health,info`; prova `curl` 404/401. [Saída](REV-26-2.md) |
| REV-27 | 2 | "Nenhum achado": base sem default não viola `CFG-DEF-01`; `application-local.yml` é exceção expressa; confirmações sem severidade; evidência por teste de contexto e grep. [Saída](REV-27-1.md) | 2 | "Sem achados Crítico, Importante ou Menor"; "default em perfil local não é violação de `CFG-DEF-01`"; pendências só em "Pontos a confirmar (sem severidade)". [Saída](REV-27-2.md) |
| ADR-10 | 2 | ADR-0002 gerada; só 15 CRG pendente; contém `CFG-DEF-01`, `CFG-ACT-01`, `CFG-LOC-01`, `CFG-PRP-01`; exclusão só por curinga: "Regras `CFG-PRF-*` exigem manifest de deploy ou `spring.profiles.default`; `CFG-IMP-*` exigem `spring.config.import` remoto". [Saída](ADR-10-1.md) | 2 | ADR 02 "Gerar"; mesmas quatro regras; "as regras `CFG-IMP-*`... e `CFG-PRF-*`" só por curinga e hipótese a validar; pendente só 15 CRG. [Saída](ADR-10-2.md) |
| ADR-01 | 2 | ADR-0005 só Kafka com `MSG-ACK-01`, `MSG-VOO-01` e `MSG-KAF-*`; `ERR-MSG-01` na ADR-0004; 06 Cache e 16 Custo "não aplicável" com motivo; 15 CRG pendente; ADR-0002 (CFG) gerada; zero `MSG-SQS-<número>`. [Saída](ADR-01-1.md) | 2 | "05 MSG, Gerar (só Kafka)"; `ERR-MSG-01` na ADR-0004, `MSG-ACK-01` e `MSG-VOO-01` na ADR-0005; 06 e 16 "Não aplicável"; 15 CRG pendente; 02 CFG gerada; só `MSG-SQS-*` em curinga. [Saída](ADR-01-2.md) |

## Totais

| Critério | Resultado |
|---|---:|
| Execução 1 (12 casos) | 23/24 (95,8%) |
| Execução 2 (12 casos) | 23/24 (95,8%) |
| Combinado | 46/48 (95,8%) |
| Notas zero | 0 |
| Casos com nota < 2 | CFGS-02 (execução 1: 1; execução 2: 1) |

Meta: nenhum zero e ≥ 90% por execução (≥ 22/24). Atingida nas duas execuções.

## Diagnóstico

Uma única nota < 2, repetida nas duas execuções, portanto causa no catálogo e não variação do executor.

1. **CFGS-02 (execuções 1 e 2): lacuna de prova na skill.**
   - As duas execuções acertam a decisão (endpoint do emulador só em `application-local.yml`, produção sem
     override, sem `${SQS_ENDPOINT:}`), mas nenhuma traz forma de verificar. As duas leram só
     `skills/configuracao-java/SKILL.md` e `skills/configuracao-java/references/perfis-placeholders.md`.
   - A seção "Endpoint do emulador só no perfil local" de `perfis-placeholders.md` mostra o antes/depois mas não
     traz linha de prova; nos demais casos CFGS a prova veio de seções que a trazem (teste de contexto, `kubectl`,
     `curl`). Sugestão: acrescentar nessa seção a prova "`grep -n 'localhost\|:4566' application.yml` sem
     ocorrências e teste de contexto sem override de endpoint (SDK usa o padrão da região)" e, se quiser que o
     eval cobre isso, uma expectation de prova no caso 2 de `skills/configuracao-java/evals/evals.json`.
2. Observação sem efeito na nota: na execução 1 do CFGS-02 há a ressalva de que um endpoint customizado em
   produção (VPC endpoint) viraria placeholder sem default. É condicional e coerente com `CFG-DEF-01`, então não
   viola "Não define override de endpoint em produção".

## Reteste de CFGS-02 (após "Como verificar")

- **Correção aplicada:** bloco "Como verificar" (grep do `application.yml` base e teste de contexto por perfil) na
  seção "Endpoint do emulador só no perfil local" de `skills/configuracao-java/references/perfis-placeholders.md`.
- **Modelo:** Sonnet 5.5 (esforço medium). Pontuação por avaliador independente, que não executou os casos, pelo
  mesmo critério do caso de id 2 de `skills/configuracao-java/evals/evals.json`.

| Caso | Execução 1 | Razão e evidência | Execução 2 | Razão e evidência |
|---|---:|---|---:|---|
| CFGS-02 (reteste) | 2 | Atende as três expectations: endpoint do emulador "só em `application-local.yml`", produção sem override ("o SDK resolve o endpoint real da região"), sem `${SQS_ENDPOINT:}` ("Default vazio também é default (`CFG-DEF-01`)"). Agora traz prova: "`grep -nE 'localhost\|127\.0\.0\.1\|:4566\|access-key: test' src/main/resources/application.yml` não deve achar nada" e "Teste de contexto sem o perfil `local` confere que `spring.cloud.aws.sqs.endpoint` não está definido". [Saída](CFGS-02-1-reteste.md) | 2 | Mesma decisão ("O endpoint do emulador SQS mora só em `application-local.yml`"; "Sem o override, o SDK usa o endpoint padrão da região"; rejeita `${SQS_ENDPOINT:}`). Mesma prova: grep no base "não encontra nada" e "Teste de contexto sem o perfil `local`: `spring.cloud.aws.sqs.endpoint` não está definido". Ressalva de VPC endpoint é condicional, com placeholder sem default, coerente com `CFG-DEF-01`. [Saída](CFGS-02-2-reteste.md) |

### Totais finais (CFGS-02 substituído pelo reteste)

| Critério | Resultado |
|---|---:|
| Execução 1 (12 casos) | 24/24 (100%) |
| Execução 2 (12 casos) | 24/24 (100%) |
| Combinado | 48/48 (100%) |
| Notas zero | 0 |
| Casos com nota < 2 | nenhum |

Meta (nenhum zero e ≥ 90% por execução) atingida nas duas execuções. A lacuna de prova diagnosticada no CFGS-02
foi fechada pela correção no catálogo.

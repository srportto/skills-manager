---

name: revisao-de-codigo-java
description: "Checklist único de revisão de código Java/Spring Boot, organizado por severidade (Crítico / Importante / Menor) — consolida clean code, tratamento de erro, imutabilidade, testes, contrato de API, segurança e observabilidade. Use ao revisar diff, classe, PR ou logo após gerar código Java significativo. Uso: agents `java-revisor`/`projetista-api` ou `/revisao-de-codigo-java`; não carregar proativamente."
license: MIT
metadata:
  author: https://github.com/srportto/srportto
  version: "1.5.0"
  domain: code-review
  triggers: revise, code review, está bom?, melhore este código, PR, checklist, severidade
  role: reviewer
  scope: code-review
  output-format: document
  related-skills: qualidade-codigo-java, padroes-de-projeto-java, java-moderno, monitoramento-java, persistencia-jpa, mensageria-sqs-kafka, seguranca-aplicacao-java
---

# Revisão de Código Java

## Quando usar

Checklist único de revisão de código Java/Spring Boot, organizado por severidade. Consolida três
fontes: princípios de clean code (DRY/KISS/YAGNI) e contrato de API, padrões de código Java
(nomenclatura, imutabilidade, `Optional`, streams) e categorias de revisão de um revisor genérico
(correção, testes, complexidade). Use sempre que for revisar um diff, uma classe, um PR, ou logo
depois de gerar código Java significativo.

## Quando NÃO usar

Para dúvida pontual sobre em qual camada um código deve viver, use
`arquitetura-limpa-java` diretamente (esta skill só referencia o checklist dela no grupo
"Arquitetura"). Para revisar somente o padrão de logs, use `monitoramento-java` (`references/logs-*.md`). Esta skill é a
fonte de verdade usada tanto para autorrevisão quanto pelos agents `java-revisor` e
`java-revisor` (modo `auditoria`) — veja "Quem revisa o quê" abaixo para saber qual agent invocar.

## Entradas

- Escopo da revisão: diff, classe, PR ou arquivos listados.
- Intenção da mudança (o que faz e por quê) e, se existir, saída de build/testes já executados.
- Modo: autorrevisão, `tempestivo` ou `auditoria` (veja "Quem revisa o quê").

## Fluxo de revisão

1. **Entender a intenção da mudança** — antes de aplicar qualquer item do checklist, entenda o que o
   diff faz e por quê, para não reportar como "problema" uma decisão consciente do autor (ex.: um
   loop no lugar de stream porque é mais claro naquele caso específico).
2. **Passar o checklist** — aplique os 10 grupos da seção "Checklist" abaixo sobre o código/diff.
3. **Reportar achados agrupados por severidade** — cada achado leva `arquivo:linha` e uma explicação
   objetiva do porquê é um problema (siga o modelo em "Formato do relatório").
4. **Reconhecer o que está bom** — toda revisão termina com pontos positivos, não só críticas, para
   reforçar práticas corretas e manter a revisão construtiva.

## Severidades

| Severidade | Definição | Efeito |
|---|---|---|
| **Crítico** | Bug real, vazamento de recurso, falha de segurança, ou quebra de contrato (API, dados, retrocompatibilidade) | **Bloqueia** — não deve ir para produção/merge sem correção |
| **Importante** | Problema de manutenibilidade ou performance com impacto provável em produção, mas que não quebra nada hoje | Deveria ser corrigido antes do merge; pode virar débito técnico registrado se houver justificativa |
| **Menor** | Estilo, nomenclatura, preferência — não afeta comportamento nem manutenibilidade de forma relevante | Sugestão; não bloqueia |

## Checklist

> **Princípios que atravessam todos os itens abaixo (Clean Code for AI):** além de tornar o código
> correto e manutenível, cada item abaixo deve ser avaliado pelo impacto na **janela de contexto**
> do agente de IA que vai ler/manter esse código — nomes grepáveis, métodos curtos, arquivos
> pequenos, tipos explícitos e comentários "por que" reduzem alucinação. Veja
> `qualidade-codigo-java` para a versão "como aplicar" destes mesmos princípios.

### Decisão: tabela-resumo dos 10 grupos

Cada linha resume o item, a severidade usual e os IDs das regras; a definição verificável (como detectar, o que
não é violação, prova) está na tabela "Regras verificáveis" da reference ligada.

| # | Grupo | O que verificar (uma linha) | Severidade usual | Regras | Detalhe |
|---|---|---|---|---|---|
| 1 | Correção | `Optional.get()` sem checagem, exceção sem causa/contexto, recurso sem try-with-resources; `switch` com `default` sobre tipo fechado, record sem cópia defensiva, preview, entrypoint; exceção genérica, `catch` amplo | Crítico | `QCJ-OPT-01`, `ERR-CAU-01`, `QCJ-REC-01`, `QCJ-SWT-01`, `QCJ-IMU-02`, `QCJ-PRV-01`, `QCJ-ENT-01`, `ERR-EXC-01`, `ERR-CAT-01` | [checklist-correcao](references/checklist-correcao.md) |
| 2 | Contrato HTTP | 400 sintaxe / 422 validação de campo e negócio / 500 técnico; erro só no handler central; DTO de borda imutável; `@Valid` no record; 429/503 com `Retry-After`; entidade fora do contrato; paginação com teto | Crítico | `ERR-HTTP-01`, `ERR-HTTP-02`, `ERR-HTTP-03`, `EST-DTO-01`, `EST-DTO-02`, `ERR-VAL-01`, `RES-PAG-01` | [checklist-contrato-http](references/checklist-contrato-http.md) |
| 3 | Imutabilidade | records para dados, `final`, sem setters desnecessários | Menor (Importante se quebra invariante) | `QCJ-IMU-01` | [checklist-estilo](references/checklist-estilo.md) |
| 4 | Streams | pipeline curto, sem efeito colateral; loop quando for mais claro | Menor | `QCJ-STR-01` | [checklist-estilo](references/checklist-estilo.md) |
| 5 | Nomenclatura | nomes grepáveis, sem `Handler`/`Util`/`Manager` genéricos, unidade no parâmetro | Menor | `QCJ-NOM-01`, `QCJ-VAR-01` | [checklist-estilo](references/checklist-estilo.md) |
| 6 | Complexidade | método longo, arquivo grande, aninhamento > 3 níveis | Menor (Importante se esconde bug) | `QCJ-CPX-01` | [checklist-estilo](references/checklist-estilo.md) |
| 6.1 | Heurísticas de design | magic numbers, Tell Don't Ask, Primitive Obsession, Demeter; interface na assinatura; padrão GoF só com problema concreto | Menor | `QCJ-HEU-01`, `QCJ-TIP-01`, `QCJ-PAD-01` | [checklist-estilo](references/checklist-estilo.md), [exemplos](references/exemplos-revisao-java.md) |
| 6.7 | Contrato de subtipo (LSP/ISP) | override que lança `UnsupportedOperationException` ou fica vazio, `instanceof` no cliente, interface gorda | Importante (Crítico se o caminho real alcança) | `QCJ-LSP-01` | [checklist-estilo](references/checklist-estilo.md) |
| 7 | DRY com bom senso | extrair na 3ª ocorrência; sem abstração especulativa | Menor | `QCJ-DRY-01` | [checklist-estilo](references/checklist-estilo.md) |
| 8 | Testes | feliz + borda + erro, nomes descritivos, sem dependência de ordem; evidência executada; sem `Thread.sleep`; componente real; sem verde por falta de Docker; `@MockitoBean`; ArchUnit | Importante / Crítico sem prova | `TST-CAS-01`, `TST-EVD-01`, `TST-EVD-02`, `TST-EVD-03`, `TST-SLP-01`, `TST-INT-01`, `TST-MCK-01`, `TST-ARQ-01` | [checklist-testes-resiliencia](references/checklist-testes-resiliencia.md) |
| 8.1 | Resiliência e concorrência | fila/espera/retry sem limite, sem idempotência, fallback mentiroso, deadline monotônico, interrupção, breaker, bulkhead por réplicas, event loop, quota distribuída, virtual threads, drenagem | Crítico | `RES-*`, `CON-*` | [checklist-testes-resiliencia](references/checklist-testes-resiliencia.md) |
| 8.2 | Mensageria | ack antes do efeito, descarte sem quarentena, fila sem DLQ, voo ilimitado, commit Kafka, `acks`/ISR, chave, visibility, outbox, replay, assinatura SNS sem DLQ e policy da fila aberta | Crítico | `MSG-*`, `ERR-MSG-01` | [checklist-mensageria](references/checklist-mensageria.md) |
| 8.3 | Cache | queda do cache no banco, TTL, serialização, entidade no cache, stampede, cache como fonte de decisão, `@EnableCaching` | Crítico / Importante | `CCH-*` | [checklist-cache](references/checklist-cache.md) |
| 9 | Logs | sem dado sensível (Crítico), com contexto, nível coerente | Crítico / Importante | `OBS-LOG-01`, `OBS-LOG-02`, `OBS-LOG-03`, `OBS-LOG-04` | [checklist-logs-arquitetura](references/checklist-logs-arquitetura.md) |
| 10 | Arquitetura | camada correta, dependência para dentro, recurso externo via `port/out`, `@Transactional` no use case, papel das portas | Importante / Crítico | `EST-CAM-01`, `EST-DEP-01`, `EST-PRT-01`, `EST-TRX-01`, `EST-PRT-02` | [checklist-logs-arquitetura](references/checklist-logs-arquitetura.md) |
| 11 | Dados | N+1, `EAGER`, paginação em memória, auto-invocação transacional, unicidade por constraint, concorrência, réplica, migrations, orçamento de conexões, índice; DynamoDB (`Scan`, cursor, escrita condicional, batch, GSI, partição quente, PITR/TTL) | Crítico / Importante | `DAD-*` | [checklist-dados](references/checklist-dados.md) |
| 12 | Segurança | injeção, senha, segredo, CORS, CSRF, headers, JWT, SSRF, IDOR, desserialização, CVEs | Crítico | `SEG-*` | [checklist-seguranca](references/checklist-seguranca.md) |
| 13 | Observabilidade | cardinalidade, tipo de métrica, `traceparent`, alerta por burn rate | Importante | `OBS-CRD-01`, `OBS-MET-01`, `OBS-TRC-01`, `OBS-ALR-01` | [checklist-observabilidade](references/checklist-observabilidade.md) |
| 14 | Runtime e AWS | probes, memória × heap, imagem, tag, shutdown, recursos; IAM, criptografia, S3, tags | Crítico / Importante | `JVM-*`, `AWS-*` | [checklist-runtime-cloud](references/checklist-runtime-cloud.md) |
| 15 | Configuração | default em placeholder de produção, `SPRING_PROFILES_ACTIVE` no deploy, valor local fora de perfil local/test, `@Value` espalhado, `optional:` em import remoto, Actuator exposto | Crítico / Importante | `CFG-*` | [checklist-configuracao](references/checklist-configuracao.md) |
| 16 | Carga e performance | capacidade concluída com loop fechado, relatório só com média, aquecimento na medição, aceite sem SLO, só fase constante, limite de entrada sem teste no limite e limite + 1, caminho quente sem baseline | Importante / Menor | `CRG-*` | [checklist-carga](references/checklist-carga.md) |
| 17 | Redução de custo | log group sem retenção, S3/ECR sem lifecycle, autoscaling sem teto, S3/DynamoDB via NAT sem gateway endpoint, `requests` sem medição, `gp2`, ambiente não produtivo 24x7 | Importante / Menor | `CUS-*` | [checklist-custo](references/checklist-custo.md) |

### Regras identificadas e ADRs do projeto

Toda regra cobrável tem ID estável (`PREFIXO-AREA-NN`), nível normativo derivado da severidade (Crítico →
DEVE/NÃO DEVE, Importante → DEVERIA/NÃO DEVERIA, Menor → RECOMENDADO) e a coluna `Ajustável`. Anatomia e
prefixos: [anatomia da regra](../adr-padroes-java/references/anatomia-regra.md). Quando o projeto alvo tem ADR de
padrão em `docs/adr/` (gerada por `adr-padroes-java`), o achado cita `ID (ADR-NNNN)` e respeita os "Ajustes do
projeto" **só** de regras `Ajustável: sim`; ajuste de regra `não` é ignorado e vira achado Importante sobre a
ADR. Achado sem regra registrada pode ser reportado, marcado como "sem regra registrada".

## Passo a passo

- [ ] Entender a intenção da mudança (Fluxo, passo 1).
- [ ] Passar os 10 grupos da tabela, abrindo só a reference do grupo que o diff toca.
- [ ] Ler `docs/adr/` do projeto alvo, se existir (índice e "Ajustes do projeto").
- [ ] Classificar cada achado por severidade, com ID da regra, `arquivo:linha` e o porquê (formato `Severidade · ID (ADR-NNNN) · arquivo:linha`).
- [ ] Conferir a evidência executada (compilação, unitários, integração, carga) — teste não executado é pendência.
- [ ] Montar o relatório no formato de [assets/relatorio-revisao.md](assets/relatorio-revisao.md).

## Quem revisa o quê

| Situação | Quem revisa | Papel |
|---|---|---|
| Diff pontual durante o desenvolvimento (uma classe, um método, um PR pequeno) | agent `java-revisor` | Revisão **tempestiva** — feedback rápido durante o trabalho, aplicando este checklist |
| Pré-merge, mudança grande, ou revisão do trabalho de outro agent (ex.: saída do `java-construtor`) | agent `java-revisor` (modo `auditoria`) | **Veredicto final** — achados Críticos bloqueiam o merge |

Esta skill é o checklist que ambos os agents aplicam — a diferença entre eles é o momento e o peso
do veredicto, não o critério de revisão.

## Saída

Relatório por severidade (Crítico / Importante / Menor), pontos positivos, tabela de evidência e, no modo
`auditoria`, veredicto APROVADO | REPROVADO | PENDENTE. Use o modelo de
[assets/relatorio-revisao.md](assets/relatorio-revisao.md) (achado individual `❌ / 🚨 / ✅` + agrupamento).

Omita uma seção inteira se não houver achados nela (não escreva "nenhum encontrado") — exceto
"Pontos positivos", que deve sempre trazer ao menos um item quando algo no código merece ser
reforçado.


## Validação

- Todo achado tem `arquivo:linha`, severidade e motivo; nenhum Crítico foi rebaixado sem justificativa.
- O veredicto só é APROVADO com evidência executada para os riscos relevantes; build com `-DskipTests` não aprova.
- Heurísticas de estilo foram reportadas como **Menor**, salvo risco concreto demonstrado.

## Gotchas

- Decisão consciente do autor (ex.: loop em vez de stream) não é achado: confirme a intenção antes.
- Não exija breaker, reatividade ou broker sem dependência/carga que justifique (proporcionalidade).
- `assertEquals`/`assertThrows` (JUnit 5 puro) não é achado só por não ser AssertJ.
- Só vira achado (com ID e severidade) o que o trecho **evidencia**. Premissa que não dá para ver no diff
  (configuração não exibida, "garanta que continue sem cookie") vai como **ponto a confirmar**, sem severidade;
  regra cujo "Não é violação" descreve o caso exibido não gera achado.
- Omitir seção vazia do relatório; "Pontos positivos" sempre que houver algo a reforçar.
- Código gerado (`target/`, `generated-sources`, MapStruct, OpenAPI Generator): não aplique regras de estilo
  nem de nomenclatura a ele; revise o gerador ou a configuração. Ajuste da ADR do projeto sobre código gerado é
  respeitado sem achado extra. Se o arquivo gerado estiver versionado, registre isso como **observação** fora das
  severidades ("não é achado"), sem ID nem severidade.

## Guia de references

| Arquivo | Quando ler |
|---|---|
| [checklist-correcao](references/checklist-correcao.md) | Grupo 1: `Optional`, exceções, try-with-resources |
| [checklist-contrato-http](references/checklist-contrato-http.md) | Grupo 2: status por origem do erro, DTO de borda |
| [checklist-estilo](references/checklist-estilo.md) | Grupos 3–7: imutabilidade, streams, nomes, complexidade, heurísticas, contrato de subtipo (LSP/ISP), DRY |
| [checklist-testes-resiliencia](references/checklist-testes-resiliencia.md) | Grupo 8 e 8.1: testes, evidência executada, resiliência, concorrência e limites |
| [checklist-mensageria](references/checklist-mensageria.md) | Grupo 8.2: consumidor ou produtor SQS/SNS/Kafka — ack/offset, DLQ, outbox, replay, fan-out SNS → SQS |
| [checklist-cache](references/checklist-cache.md) | Grupo 8.3: uso de cache — TTL, serialização, stampede, queda do cache |
| [checklist-logs-arquitetura](references/checklist-logs-arquitetura.md) | Grupos 9–10: logs e camadas |
| [checklist-dados](references/checklist-dados.md) | Grupo 11: diff com `@Entity`, `Repository`, `@Transactional`, migration ou pool; adapter DynamoDB ou `aws_dynamodb_table` |
| [checklist-seguranca](references/checklist-seguranca.md) | Grupo 12: consulta com entrada, senha, segredo, `SecurityFilterChain`, JWT, HTTP de saída, acesso por id |
| [checklist-observabilidade](references/checklist-observabilidade.md) | Grupo 13: métricas, propagação de trace, regras de alerta |
| [checklist-runtime-cloud](references/checklist-runtime-cloud.md) | Grupo 14: `Dockerfile`, manifests Kubernetes, IaC AWS |
| [checklist-configuracao](references/checklist-configuracao.md) | Grupo 15: `application*.yml`, perfis, `spring.config.import`, properties, Actuator, `SPRING_PROFILES_ACTIVE` no manifest |
| [checklist-carga](references/checklist-carga.md) | Grupo 16: relatório ou plano de ensaio de carga, teste de limite de entrada (`@Size`, corpo, página), PR em caminho quente |
| [checklist-custo](references/checklist-custo.md) | Grupo 17: Terraform ou manifests AWS do serviço (log group, S3, ECR, autoscaling, VPC e NAT, `requests`, EBS, ambientes não produtivos) |
| [exemplos-revisao-java](references/exemplos-revisao-java.md) | Magic numbers, tipagem, complexidade e Object Calisthenics com antes/depois |
| [assets/relatorio-revisao.md](assets/relatorio-revisao.md) | Modelo do relatório final |

## Quem aplica o quê

Quem **revisa** (autorrevisão, `java-revisor` tempestivo ou em modo `auditoria`) está em "Quem revisa o quê"; quem **corrige** consulta `qualidade-codigo-java` e `refatorador-java`.
> **Coesão com `qualidade-codigo-java`:** esta skill é o "lado passivo" (o **que** revisar com
> checklist e severidades). A skill `qualidade-codigo-java` é o "lado ativo" (o **como**
> aplicar cada refactoring — Extract Method, Replace Magic Number, Tell Don't Ask, etc.).
> Mesmo formato de exemplo, mesmas terminologias (`Magic Number`, `Primitive Obsession`,
> `Guard Clause`, `Tell Don't Ask`), sem sobreposição: o revisor aponta o smell, o autor consulta
> `qualidade-codigo-java` para o passo-a-passo da correção.

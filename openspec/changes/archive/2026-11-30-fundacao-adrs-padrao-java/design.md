## Context

O `java-revisor` aplica o checklist de `revisao-de-codigo-java` (10 grupos, severidade Crítico/Importante/Menor)
e regras extras próprias (DLQ, ponto central de erro de mensageria, ack após efeito, três famílias de prova). O
critério é bom, mas não é citável: não há IDs, não há "como detectar" nem "o que não é violação", e o projeto
alvo não tem onde registrar exceções. O template de ADR existente
(`design-system-architecture/assets/adr-template.md`) serve a decisões arquiteturais (carga, SLO, matriz de
falhas) e fica vazio para padrões de código. Há ainda uma contradição: `arquitetura-limpa-java` declara `@Valid`
→ 422 (decisão D3 de 2026-08-09), enquanto o checklist do revisor, `api-rest-design` e o esqueleto de
`criar-aplicacao-java` usam 400.

Públicos: o time (pessoas no code review) e o Claude Code (geração e revisão). Esta é a fase 0 de três; as fases
1 e 2 preenchem o conteúdo das 16 ADRs e as lacunas (SNS, DynamoDB, configuração, runtime JVM, carga, AWS, custo).

## Goals / Non-Goals

**Goals:**
- Formato único de regra verificável, com ID estável, válido para pessoas e IA.
- Gerar ADRs de padrão por projeto, a partir da stack, sem inventar regra.
- Revisor citando `ID (ADR-NNNN)` e respeitando ajustes legítimos do projeto.
- Contrato de erro coerente (422 validação de campo e negócio / 400 sintaxe) no esqueleto e nas skills.
- Garantia mecânica (teste em `validation/java`) de que IDs são válidos, únicos e nunca órfãos.

**Non-Goals:**
- Conteúdo normativo completo das 16 ADRs (fase 1) e lacunas de conhecimento (fase 2).
- ADRs de amostra versionadas neste repositório.
- Ferramenta de lint automática que execute os "Como detectar"; nesta fase são instruções para pessoa/IA.
- Alterar ferramentas de `Catalogo.AUXILIARES`.

## Decisions

### D1 — Onde a regra é definida: tabelas "Regras verificáveis" nos checklists de `revisao-de-codigo-java`
A skill que diz **o que** revisar passa a ser o registro das regras; a skill dona do mecanismo continua dizendo
**como** aplicar, e a coluna `Prova`/link aponta para ela.
- *Alternativa:* registro central em `adr-padroes-java/references/regras-*.md` — descartada: criaria terceira
  fonte além do checklist e da skill dona, contra "não copie regras de outras skills".
- *Alternativa:* cada skill dona define suas regras (ex.: `mensageria-sqs-kafka` define `MSG-*`) — viável e
  pode ser adotada nas fases 1–2 para assuntos sem checklist; o teste aceita definição em qualquer skill. Na
  fase 0 os IDs nascem nos checklists, onde as regras já vivem hoje.

### D2 — Formato da definição: linha de tabela com colunas fixas
`| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |`, sob um título que
contenha "Regras verificáveis". Uma definição é a linha cuja primeira célula é o ID entre crases.
- *Alternativa:* bloco por regra com título `####` e campos — mais legível para regra longa, mas o 8.1 já é
  tabela e o parser fica com dois formatos. Exemplos ❌/✅ continuam como prosa abaixo da tabela, citando o ID.

### D3 — Esquema de ID: `<PREFIXO>-<AREA>-<NN>`, prefixo por assunto de ADR
Regex: `\b(QCJ|CFG|EST|ERR|MSG|CCH|RES|CON|JVM|DAD|AWS|OBS|SEG|TST|CRG|CUS)-[A-Z0-9]{2,4}-\d{2}\b`. O prefixo
liga a regra à ADR de assunto; o número da ADR no projeto alvo é independente (o índice do alvo faz a
correspondência).
- *Alternativa:* numerar pela ADR (`ADR05-03`) — descartada: o número da ADR varia por projeto.
- *Alternativa:* IDs sem semântica (`R-0042`) — descartada: o ID semântico é grepável e autoexplicativo num
  comentário de PR.

| Nº | Assunto | Prefixo | Skills donas do mecanismo | Gatilho de stack |
|---|---|---|---|---|
| 01 | Qualidade de código | `QCJ` | `qualidade-codigo-java`, `java-moderno`, `padroes-de-projeto-java` | sempre |
| 02 | Configuração e segredos | `CFG` | (fase 2) | sempre |
| 03 | Estrutura central | `EST` | `arquitetura-limpa-java` | sempre |
| 04 | Erro nas bordas | `ERR` | `api-rest-design`, `mensageria-sqs-kafka`, `qualidade-codigo-java` | web e/ou mensageria |
| 05 | Mensageria | `MSG` | `mensageria-sqs-kafka` | `spring-kafka`, SQS, SNS |
| 06 | Cache | `CCH` | `spring-data-redis` | Redis ou `spring-boot-starter-cache` |
| 07 | Resiliência | `RES` | `resiliencia-controle-fluxo-java` | dependência remota, fila ou executor |
| 08 | Concorrência | `CON` | `resiliencia-controle-fluxo-java`, `java-moderno` | executor, `@Async`, virtual threads |
| 09 | Runtime JVM em container | `JVM` | `devops-cicd` | `Dockerfile` ou manifests |
| 10 | Dados | `DAD` | `persistencia-jpa`, `banco-de-dados-performance` (DynamoDB: fase 2) | JPA/JDBC/driver, DynamoDB |
| 11 | AWS | `AWS` | `cloud-architect` | SDK AWS, Spring Cloud AWS, IaC AWS |
| 12 | Observabilidade | `OBS` | `monitoramento-java` | sempre |
| 13 | Segurança | `SEG` | `seguranca-aplicacao-java` | sempre |
| 14 | Testes | `TST` | `testes-sistemas-java` | sempre |
| 15 | Carga e performance | `CRG` | `testes-sistemas-java` (fase 2) | serviço exposto (web ou consumidor) |
| 16 | Redução de custo | `CUS` | `cloud-architect` (fase 2) | SDK AWS ou IaC AWS |

### D4 — Registro inicial (fase 0): só as regras que o revisor já aplica
Nenhuma regra nova de conteúdo; apenas identificação e anatomia do que já existe.

| ID | Regra (resumo) | Severidade base | Ajustável | Arquivo |
|---|---|---|---|---|
| `QCJ-OPT-01` | `Optional.get()` sem checagem | Crítico | não | checklist-correcao |
| `ERR-CAU-01` | Exceção relançada sem causa/contexto | Crítico | não | checklist-correcao |
| `QCJ-REC-01` | Recurso sem try-with-resources | Crítico | não | checklist-correcao |
| `ERR-HTTP-01` | Status por origem: 400 sintaxe, 422 validação/negócio, 500 técnico | Crítico | sim | checklist-contrato-http |
| `ERR-HTTP-02` | Erro HTTP só no handler central (`@RestControllerAdvice` + Problem Details) | Importante | não | checklist-contrato-http |
| `EST-DTO-01` | DTO de borda imutável (`record`) | Importante | sim | checklist-contrato-http |
| `QCJ-IMU-01` | Dados como `record`/`final`, sem setter desnecessário | Menor; Importante se quebra invariante | sim | checklist-estilo |
| `QCJ-STR-01` | Stream curto e sem efeito colateral | Menor | sim | checklist-estilo |
| `QCJ-NOM-01` | Nomes grepáveis; sem `Handler`/`Util`/`Manager` genéricos; unidade no nome | Menor | sim | checklist-estilo |
| `QCJ-CPX-01` | Método longo / aninhamento > 3 | Menor; Importante se esconde bug | sim | checklist-estilo |
| `QCJ-HEU-01` | Heurísticas de design e Object Calisthenics | Menor | sim | checklist-estilo |
| `QCJ-LSP-01` | Subtipo que não cumpre o contrato (LSP/ISP) | Importante; Crítico se caminho real alcança | não | checklist-estilo |
| `QCJ-DRY-01` | Extrair na 3ª ocorrência; sem abstração especulativa | Menor | sim | checklist-estilo |
| `TST-CAS-01` | Teste com feliz + borda + erro, nome descritivo, independente | Importante | sim | checklist-testes-resiliencia |
| `TST-EVD-01` | Evidência executada; `-DskipTests` não aprova | Crítico | não | checklist-testes-resiliencia |
| `TST-EVD-02` | Resiliência provada nas três famílias (concorrência, falha, recuperação) | Crítico | não | checklist-testes-resiliencia |
| `RES-FIL-01` | Fila/buffer/executor sem limite | Crítico | não | checklist-testes-resiliencia |
| `RES-ESP-01` | Espera/chamada remota sem timeout | Crítico | não | checklist-testes-resiliencia |
| `RES-RTY-01` | Retry infinito, sem backoff/jitter, de erro permanente ou em camadas | Crítico | não | checklist-testes-resiliencia |
| `MSG-ACK-01` | Ack/commit só após efeito durável ou quarentena durável | Crítico | não | checklist-testes-resiliencia |
| `RES-IDP-01` | Efeito repetível com idempotência persistida | Crítico | não | checklist-testes-resiliencia |
| `RES-FBK-01` | Fallback que inventa sucesso | Crítico | não | checklist-testes-resiliencia |
| `CON-PRM-01` | Permissão liberada antes do fim do trabalho assíncrono | Crítico | não | checklist-testes-resiliencia |
| `CCH-FAL-01` | Cache indisponível enviando todo o tráfego ao banco | Importante | não | checklist-testes-resiliencia |
| `RES-LIM-01` | Limite sem unidade/escopo/motivo; rejeição sem métrica | Importante | sim | checklist-testes-resiliencia |
| `JVM-PRB-01` | Liveness dependente de serviço externo | Importante | não | checklist-testes-resiliencia |
| `OBS-CRD-01` | `traceId`/id de negócio como label de métrica | Importante | não | checklist-testes-resiliencia |
| `MSG-SQS-01` | Toda fila SQS com DLQ + `RedrivePolicy` | Crítico | não | checklist-testes-resiliencia |
| `ERR-MSG-01` | Ponto central de decisão de erro no consumo (sem ack em `try/catch`) | Crítico | não | checklist-testes-resiliencia |
| `MSG-VOO-01` | Trabalho em voo limitado e poll mantido | Crítico | não | checklist-testes-resiliencia |
| `OBS-LOG-01` | Sem dado sensível em log | Crítico | não | checklist-logs-arquitetura |
| `OBS-LOG-02` | Log com contexto (ids de negócio) e causa | Importante | sim | checklist-logs-arquitetura |
| `OBS-LOG-03` | Nível coerente com a severidade do evento | Menor | sim | checklist-logs-arquitetura |
| `EST-CAM-01` | Classe na camada correta | Importante | sim | checklist-logs-arquitetura |
| `EST-DEP-01` | Dependência aponta para dentro (`domain` sem Spring/JPA) | Crítico | não | checklist-logs-arquitetura |
| `EST-PRT-01` | Recurso externo via `port/out` + adapter | Importante | sim | checklist-logs-arquitetura |

Observação: `OBS-LOG-01` sobe de Importante (grupo 9 hoje) para Crítico porque é vazamento de dado sensível —
coerente com a definição de Crítico ("falha de segurança"). As regras extras do agent (`MSG-SQS-01`,
`ERR-MSG-01`, `MSG-VOO-01`) passam a ser definidas no checklist; o agent apenas as cita.

### D5 — Geração no `arquiteto-sistemas`, variante `padroes`
O agent já é o dono das ADRs do catálogo; a variante isola o fluxo de padrão (lê stack, filtra regras, escreve
`docs/adr/`) do fluxo `design` (capacidade, matriz de falhas). Skills adicionadas ao frontmatter:
`adr-padroes-java` e `revisao-de-codigo-java` (o registro). O `java-revisor` continua só verificando.
- *Alternativa:* skill rodando na sessão principal — descartada pelo usuário em favor de um dono explícito.
- *Alternativa:* `java-revisor` gerar — descartada: ele valida, não constrói (fronteira do próprio agent).

### D6 — Conformidade atual como indício, não veredicto
O gerador aplica o "Como detectar" de cada regra com busca textual e lista `arquivo:linha` como indício; o
veredicto é do `java-revisor` em `auditoria`. Evita que a ADR declare violação com falso positivo e mantém um só
juiz.

### D7 — Precedência e limite do ajuste
`docs/adr/` do alvo tem precedência sobre o default do catálogo apenas em regras `Ajustável: sim`. Ajuste em
regra `não` é ignorado e vira achado Importante sobre a ADR. Isso permite convenções locais (ex.: um projeto
legado manter 400 em validação: `ERR-HTTP-01` é ajustável) sem permitir rebaixar perda de dado ou segurança.

### D8 — Contrato 422/400 no esqueleto
`ApiExceptionHandler` sobrescreve `handleMethodArgumentNotValid` e `handleHandlerMethodValidationException`
para 422 com a lista de campos e trata `ConstraintViolationException` com 422; `HttpMessageNotReadable` (exceto
causa de limite de corpo → 413), `MissingRequestHeader` e `MethodArgumentTypeMismatch` permanecem 400 (default
de `ResponseEntityExceptionHandler`). A nota "D3 de 2026-08-09 … distinção pelo shape" em
`arquitetura-limpa-java` é substituída pela referência a `ERR-HTTP-01`.
- *Alternativa:* tudo 422, inclusive JSON ilegível — descartada: 422 significa "bem formado, não processável";
  corpo ilegível não é bem formado.

### D9 — Teste `RegrasVerificaveisTest` em `validation/java`
Varre `Catalogo.markdownDaTrilha()` mais `commands/` e `README.md`: (a) coleta definições (linhas de tabela
"Regras verificáveis" com ID na 1ª célula), (b) valida formato, prefixo, colunas, unicidade, par
severidade/nível e valor de `Ajustável`, (c) coleta todas as ocorrências do regex de ID e exige definição.

## Risks / Trade-offs

- [Tabela larga com 8 colunas fica difícil de ler em Markdown] → células curtas; detalhe e exemplos ficam na
  prosa abaixo, citando o ID.
- [IDs no checklist mudam a forma de arquivos lidos pelos evals do revisor] → atualizar `evals.json` de
  `revisao-de-codigo-java` e rodar `/exj:av`; nenhum critério muda (spec `revisao-guiada-por-adr`).
- [Regex de ID casar texto não relacionado] → prefixos restritos à lista fechada.
- [BREAKING no contrato do esqueleto: clientes que esperavam 400 em validação] → afeta apps geradas daqui para
  frente; apps existentes continuam como estão e podem registrar ajuste de `ERR-HTTP-01` em ADR.
- [Fase 0 gera poucas ADRs úteis (CFG, CRG, CUS sem regra)] → índice declara "pendente no catálogo"; o ganho
  imediato é revisão citável nos assuntos já cobertos.
- [Indícios de conformidade com falso positivo] → rotulados como indício; coluna "Não é violação" orienta o
  descarte.

## Migration Plan

1. Teste `RegrasVerificaveisTest` primeiro, exigindo também que os 36 IDs do registro inicial (D4) estejam
   definidos: RED enquanto os checklists não têm as tabelas.
2. Tabelas nos checklists e citação no `java-revisor`.
3. Skill `adr-padroes-java`, variante `padroes`, roteamento do `/exj:adr`, índices.
4. Contrato 422/400 no esqueleto (teste RED → GREEN) e alinhamento das skills e evals.
5. Rollback: reverter os commits da change; nenhum dado ou estado externo envolvido.

## Open Questions

- Nas fases 1–2, regras de assuntos sem checklist (ex.: `DAD-DDB-*`, `CUS-*`) serão definidas na skill dona ou
  em novos checklists de `revisao-de-codigo-java`? D1 permite ambos; decidir na change da fase 1.
- O revisor deve ler também ADRs de decisão (não só de padrão) do alvo? Fora desta fase.

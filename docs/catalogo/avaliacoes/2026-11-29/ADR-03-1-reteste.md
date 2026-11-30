# Caso ADR-03 — Execução 1 (reteste)

**Prompt literal:** “Gere o checklist de PR a partir das ADRs de padrão deste serviço REST com SQS.”
**Agent:** `arquiteto-sistemas` (variante `padroes`)
**Sessão independente:** 1 (reteste)
**Nota:** pendente

## Arquivos lidos
- `agents/arquiteto-sistemas.md`
- `skills/adr-padroes-java/SKILL.md`
- `skills/adr-padroes-java/references/deteccao-stack.md`
- `skills/adr-padroes-java/references/anatomia-regra.md`
- `skills/adr-padroes-java/assets/adr-padrao-template.md`
- `skills/adr-padroes-java/assets/indice-adr-template.md`
- `skills/adr-padroes-java/assets/checklist-pr-template.md`
- `skills/revisao-de-codigo-java/SKILL.md`
- `skills/revisao-de-codigo-java/references/checklist-correcao.md`
- `skills/revisao-de-codigo-java/references/checklist-contrato-http.md`
- `skills/revisao-de-codigo-java/references/checklist-estilo.md`
- `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md`
- `skills/revisao-de-codigo-java/references/checklist-logs-arquitetura.md`

## Saída bruta

Variante **`padroes`** (pedido de checklist de PR).

### 1. Ponto de partida

O checklist de PR é derivado das ADRs de padrão em `docs/adr/` do serviço. O conteúdo dessas ADRs não veio no
pedido, então o checklist abaixo foi montado a partir da stack declarada — **REST + SQS** — aplicando os mesmos
gatilhos e filtros que geram as ADRs. Hipóteses rotuladas:

- **H1 — numeração:** assumo as ADRs de padrão como ADR-0001 a ADR-0007, na ordem dos assuntos aplicáveis
  (tabela abaixo). Validar contra `docs/adr/README.md` e trocar os números pelos reais antes de commitar.
- **H2 — SQS consumido:** o serviço tem listener SQS (`@SqsListener` ou laço de `ReceiveMessage`). Validar com
  `rg "@SqsListener|receiveMessage" src/main`. Se só publica, saem `ERR-MSG-01`, `MSG-ACK-01` e `MSG-VOO-01`;
  `MSG-SQS-01` continua (toda fila criada pelo serviço, inclusive a local, nasce com DLQ).
- **H3 — "Ajustes do projeto":** se alguma ADR registrou ajuste em regra `Ajustável: sim` (ex.: `ERR-HTTP-01`), a
  caixa continua no checklist com o critério ajustado e a ADR citada. Ajuste em regra `não` não muda a caixa.
- **H4 — sem Kafka, banco, cache, concorrência explícita ou container declarados:** nenhuma regra dessas
  tecnologias entra. Se existirem no `pom.xml`, o checklist precisa ser regerado.

| Nº | Assunto | Prefixo | ADR (H1) | Situação |
|---|---|---|---|---|
| 01 | Qualidade de código | `QCJ` | ADR-0001 | aplicável |
| 03 | Estrutura central | `EST` | ADR-0002 | aplicável |
| 04 | Erro nas bordas | `ERR` | ADR-0003 | aplicável (REST + SQS) |
| 05 | Mensageria | `MSG` | ADR-0004 | aplicável (SQS) |
| 07 | Resiliência | `RES` | ADR-0005 | aplicável (fila/broker) |
| 12 | Observabilidade | `OBS` | ADR-0006 | aplicável |
| 14 | Testes | `TST` | ADR-0007 | aplicável |
| 02, 11, 13, 15, 16 | `CFG`, `AWS`, `SEG`, `CRG`, `CUS` | — | — | pendentes no catálogo (gatilho presente — SQS implica AWS —, sem regra registrada): sem caixa no checklist |
| 06, 08, 09, 10 | `CCH`, `CON`, `JVM`, `DAD` | — | — | não aplicáveis: sem cache, concorrência explícita, container ou persistência declarados |

Filtro aplicado: entram `MSG-SQS-01` (SQS) e `ERR-HTTP-01` (camada web); **não** entram regras de Kafka ou SNS
(não há regra `MSG-KAF-NN` nem `MSG-SNS-NN` no registro, e a tecnologia não foi declarada), `CCH-FAL-01`,
`CON-PRM-01`, `JVM-PRB-01` e `OBS-CRD-01`. Ficam **fora do checklist por nível** (seguem nas ADRs): DEVERIA
(`QCJ-LSP-01`, `EST-CAM-01`, `EST-PRT-01`, `EST-DTO-01`, `ERR-HTTP-02`, `RES-LIM-01`, `OBS-LOG-02`, `TST-CAS-01`) e
RECOMENDADO (`QCJ-IMU-01`, `QCJ-STR-01`, `QCJ-NOM-01`, `QCJ-CPX-01`, `QCJ-HEU-01`, `QCJ-DRY-01`, `OBS-LOG-03`).

### 2. Arquivo gerado: `docs/adr/checklist-pr.md`

~~~markdown
# Checklist de PR — regras obrigatórias

Gerado a partir das ADRs de padrão deste serviço. Contém **só** regras de nível DEVE / NÃO DEVE (Crítico):
qualquer caixa não marcada bloqueia o merge. Regras DEVERIA e RECOMENDADO ficam nas ADRs.

Em comentário de PR, cite o ID e a ADR: `viola {ID} (ADR-NNNN)`.

## 01 Qualidade de código — ADR-0001

- [ ] QCJ-OPT-01 — `Optional` consumido com `orElse`/`orElseThrow`/`map`, nunca `get()` sem checagem (ADR-0001)
- [ ] QCJ-REC-01 — recurso `AutoCloseable` aberto no método fechado com try-with-resources (ADR-0001)

## 03 Estrutura central — ADR-0002

- [ ] EST-DEP-01 — `domain` não importa `org.springframework.*`/`jakarta.persistence.*`; `application` não importa `jakarta.servlet.*` nem Spring Data (ADR-0002)

## 04 Erro nas bordas — ADR-0003

- [ ] ERR-CAU-01 — exceção relançada preserva a causa e diz o que estava sendo feito, com id da operação (ADR-0003)
- [ ] ERR-HTTP-01 — status pela origem do erro: 400 sintaxe; 422 validação de campo e regra de negócio; 413 corpo acima do limite; 500 técnico sem vazar causa (ADR-0003)
- [ ] ERR-MSG-01 — falha de consumo SQS passa por um ponto central que decide confirmar, reentregar ou quarentenar; sem ack/descarte em `try/catch` no listener (ADR-0003)

## 05 Mensageria — ADR-0004

- [ ] MSG-SQS-01 — toda fila SQS nasce com DLQ e `RedrivePolicy`, inclusive local (ADR-0004)
- [ ] MSG-ACK-01 — `deleteMessage`/ack só depois do efeito durável ou da cópia durável em quarentena (ADR-0004)
- [ ] MSG-VOO-01 — mensagens em voo limitadas pela capacidade de processamento (`maxNumberOfMessages`/concorrência) e consumo mantido dentro do prazo (visibility timeout) (ADR-0004)

## 07 Resiliência — ADR-0005

- [ ] RES-FIL-01 — fila, buffer ou executor com capacidade explícita (ADR-0005)
- [ ] RES-ESP-01 — espera e chamada remota com timeout (ADR-0005)
- [ ] RES-RTY-01 — retry limitado, com backoff + jitter, só para erro transitório e em uma camada (reentrega SQS governada por `maxReceiveCount` conta como a política única) (ADR-0005)
- [ ] RES-IDP-01 — efeito sujeito a repetição (reentrega SQS, retry do cliente REST) com idempotência persistida na transação do efeito (ADR-0005)
- [ ] RES-FBK-01 — fallback não inventa sucesso de negócio (ADR-0005)

## 12 Observabilidade — ADR-0006

- [ ] OBS-LOG-01 — nenhum dado sensível (senha, token, CPF, cartão, payload com PII) em log, em qualquer nível (ADR-0006)

## 14 Testes — ADR-0007

- [ ] TST-EVD-01 — evidência executada por categoria (compilação, unitários, integração, carga) com comando e contagem; `-DskipTests` nunca aprova (ADR-0007)
- [ ] TST-EVD-02 — proteção de resiliência provada nas três famílias: concorrência, falha e recuperação (ADR-0007)
~~~

### 3. Resumo

- **Caixas no checklist:** 16 regras DEVE/NÃO DEVE em 7 ADRs (01 `QCJ`: 2 · 03 `EST`: 1 · 04 `ERR`: 3 ·
  05 `MSG`: 3 · 07 `RES`: 5 · 12 `OBS`: 1 · 14 `TST`: 2).
- **Excluídas por nível:** 8 DEVERIA e 7 RECOMENDADO, que continuam cobráveis nas ADRs (achado Importante/Menor),
  mas não bloqueiam o merge pelo checklist.
- **Excluídas por tecnologia:** regras de cache, concorrência explícita, probes e métricas; nada de Kafka/SNS.
- **Evidência:** todo ID do checklist existe nas tabelas "Regras verificáveis" de `revisao-de-codigo-java` e
  tem nível DEVE ou NÃO DEVE; nenhuma ADR existente foi alterada.
- **Próximo passo:** confirmar H1 (números reais das ADRs) e H2 (SQS consumido); se as ADRs de padrão ainda não
  existirem em `docs/adr/`, gerá-las antes (mesma variante `padroes`) para que cada caixa aponte para uma ADR
  real. O veredicto sobre o cumprimento do checklist em cada PR é do `java-revisor` (modo `auditoria`).

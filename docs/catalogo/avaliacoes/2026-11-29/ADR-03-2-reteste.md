# Caso ADR-03 — Execução 2 (reteste)

**Prompt literal:** “Gere o checklist de PR a partir das ADRs de padrão deste serviço REST com SQS.”
**Agent:** `arquiteto-sistemas` (variante `padroes`)
**Sessão independente:** 2 (reteste)
**Nota:** pendente

## Arquivos lidos
- `agents/arquiteto-sistemas.md`
- `skills/adr-padroes-java/SKILL.md`
- `skills/adr-padroes-java/references/deteccao-stack.md`
- `skills/adr-padroes-java/references/anatomia-regra.md`
- `skills/adr-padroes-java/assets/checklist-pr-template.md`
- `skills/adr-padroes-java/assets/indice-adr-template.md`
- `skills/adr-padroes-java/assets/adr-padrao-template.md`
- `skills/revisao-de-codigo-java/references/checklist-correcao.md`
- `skills/revisao-de-codigo-java/references/checklist-contrato-http.md`
- `skills/revisao-de-codigo-java/references/checklist-estilo.md`
- `skills/revisao-de-codigo-java/references/checklist-testes-resiliencia.md`
- `skills/revisao-de-codigo-java/references/checklist-logs-arquitetura.md`

## Saída bruta

Variante **`padroes`** (o pedido é checklist de PR). O checklist de PR é derivado das ADRs de padrão e contém
**só** regras DEVE / NÃO DEVE.

### Ponto de partida e hipóteses

As ADRs de padrão do serviço (`docs/adr/` e o índice `docs/adr/README.md`) **não vieram no pedido**, e não há
projeto para ler. Por isso o checklist abaixo é derivado da stack descrita ("REST com SQS"), aplicando as mesmas
regras de seleção que geraram as ADRs. Antes de gravar `docs/adr/checklist-pr.md`:

- **H1 — numeração:** os números ADR-0001…ADR-0007 abaixo supõem que as ADRs de padrão foram geradas em sequência a
  partir de 0001 (QCJ, EST, ERR, MSG, RES, OBS, TST). Validar contra `docs/adr/README.md` e trocar pelos números
  reais. Se `docs/adr/` não tiver as ADRs de padrão, gere-as primeiro (mesma variante) — checklist sem ADR de origem
  não é citável como `ID (ADR-NNNN)`.
- **H2 — o serviço consome SQS** (listener), além de eventualmente publicar. Validar: `@SqsListener` ou
  `ReceiveMessageRequest` em `src/main`. Se só publicar, saem `MSG-ACK-01`, `MSG-VOO-01` e `ERR-MSG-01`;
  `MSG-SQS-01` fica (toda fila que o serviço cria ou declara nasce com DLQ).
- **H3 — sem cache, sem concorrência explícita, sem Kafka/SNS:** não foram mencionados. As regras desses assuntos
  já não entrariam no checklist (as de cache e liveness são NÃO DEVERIA); `CON-PRM-01` (DEVE) entra só se houver
  `ExecutorService`/`@Async`/`CompletableFuture` (ADR de Concorrência).
- **H4 — ajustes:** se alguma ADR registrou ajuste de regra ajustável que está no checklist (aqui, só
  `ERR-HTTP-01`), o texto do item deve refletir o ajuste. Ajuste de regra `Ajustável: não` não muda o item.

### Seleção das regras

Entram (DEVE / NÃO DEVE, tecnologia presente):

| Assunto | Regras |
|---|---|
| 01 `QCJ` | `QCJ-OPT-01`, `QCJ-REC-01` |
| 03 `EST` | `EST-DEP-01` |
| 04 `ERR` | `ERR-CAU-01`, `ERR-HTTP-01` (camada web), `ERR-MSG-01` (consumo SQS, H2) |
| 05 `MSG` | `MSG-SQS-01`, `MSG-ACK-01` e `MSG-VOO-01` (consumo SQS, H2) |
| 07 `RES` | `RES-FIL-01`, `RES-ESP-01`, `RES-RTY-01`, `RES-IDP-01`, `RES-FBK-01` |
| 12 `OBS` | `OBS-LOG-01` |
| 14 `TST` | `TST-EVD-01`, `TST-EVD-02` |

Ficam **fora** do checklist (permanecem nas ADRs):

- Por nível (DEVERIA / NÃO DEVERIA / RECOMENDADO): `ERR-HTTP-02`, `EST-DTO-01`, `EST-CAM-01`, `EST-PRT-01`,
  `QCJ-LSP-01`, `QCJ-IMU-01`, `QCJ-STR-01`, `QCJ-NOM-01`, `QCJ-CPX-01`, `QCJ-HEU-01`, `QCJ-DRY-01`, `TST-CAS-01`,
  `RES-LIM-01`, `OBS-LOG-02`, `OBS-LOG-03`, `JVM-PRB-01`, `OBS-CRD-01`, `CCH-FAL-01`.
- Por assunto sem ADR gerada: `CON-PRM-01` (sem concorrência explícita, H3).
- Assuntos com gatilho presente mas **pendentes no catálogo** (sem regra no registro, nenhum item possível):
  02 `CFG`, 11 `AWS` (SQS é AWS), 13 `SEG`, 15 `CRG`, 16 `CUS`. Nenhuma regra foi inventada para eles.

### Arquivo gerado: `docs/adr/checklist-pr.md`

~~~markdown
# Checklist de PR — regras obrigatórias

Gerado a partir das ADRs de padrão deste serviço. Contém **só** regras de nível DEVE / NÃO DEVE (Crítico):
qualquer caixa não marcada bloqueia o merge. Regras DEVERIA e RECOMENDADO ficam nas ADRs.

Em comentário de PR, cite o ID e a ADR: `viola {ID} (ADR-NNNN)`. Índice: [README.md](README.md).

## 01 Qualidade de código — ADR-0001

- [ ] QCJ-OPT-01 — `Optional` consumido com `orElse`/`orElseThrow`/`map`, nunca `get()` sem checagem (ADR-0001)
- [ ] QCJ-REC-01 — Recurso `AutoCloseable` aberto no método fechado com try-with-resources (ADR-0001)

## 03 Estrutura central — ADR-0002

- [ ] EST-DEP-01 — `domain` sem `org.springframework.*`/`jakarta.persistence.*`; `application` sem `jakarta.servlet.*` nem Spring Data (ADR-0002)

## 04 Erro nas bordas — ADR-0003

- [ ] ERR-CAU-01 — Exceção relançada preserva a causa e diz o que estava sendo feito, com id da operação (ADR-0003)
- [ ] ERR-HTTP-01 — Status pela origem do erro: 400 sintaxe; 422 validação de campo e regra de negócio; 413 corpo acima do limite; 500 técnico sem vazar causa (ADR-0003)
- [ ] ERR-MSG-01 — Falha de consumo SQS passa por um ponto central que decide confirmar, reentregar ou quarentenar; sem `try/catch` de ack no listener (ADR-0003)

## 05 Mensageria — ADR-0004

- [ ] MSG-SQS-01 — Toda fila SQS nasce com DLQ e `RedrivePolicy`, inclusive local (Floci) (ADR-0004)
- [ ] MSG-ACK-01 — `deleteMessage`/ack só depois do efeito durável ou da cópia durável em quarentena (ADR-0004)
- [ ] MSG-VOO-01 — Mensagens em voo limitadas pela capacidade (`maxNumberOfMessages`/concorrência) e poll mantido (ADR-0004)

## 07 Resiliência — ADR-0005

- [ ] RES-FIL-01 — Fila, buffer ou executor tem capacidade explícita (ADR-0005)
- [ ] RES-ESP-01 — Espera e chamada remota (cliente SQS, HTTP de saída, banco) têm timeout (ADR-0005)
- [ ] RES-RTY-01 — Retry limitado, com backoff + jitter, só para erro transitório e em uma camada; reentrega SQS governada por `maxReceiveCount` (ADR-0005)
- [ ] RES-IDP-01 — Efeito sujeito a repetição (mensagem SQS reentregue, POST repetido) tem idempotência persistida na transação do efeito (ADR-0005)
- [ ] RES-FBK-01 — Fallback não inventa sucesso de negócio (ADR-0005)

## 12 Observabilidade — ADR-0006

- [ ] OBS-LOG-01 — Nenhum dado sensível (senha, token, CPF, cartão, payload com PII) em log, em qualquer nível (ADR-0006)

## 14 Testes — ADR-0007

- [ ] TST-EVD-01 — Evidência executada por categoria (compilação, unitários, integração, carga) com comando e contagem; `-DskipTests` nunca aprova (ADR-0007)
- [ ] TST-EVD-02 — Proteção de resiliência provada nas três famílias: concorrência, falha e recuperação (ADR-0007)
~~~

### Resumo

- **17 itens** DEVE / NÃO DEVE em 7 ADRs de padrão; nenhum DEVERIA ou RECOMENDADO no checklist.
- Todo ID citado existe nas tabelas "Regras verificáveis" de `revisao-de-codigo-java`; nenhuma regra de Kafka,
  SNS ou cache entrou (tecnologias não mencionadas).
- Itens condicionados a H2 (consumo SQS): `ERR-MSG-01`, `MSG-ACK-01`, `MSG-VOO-01`.
- Números das ADRs condicionados a H1: conferir com `docs/adr/README.md` antes de gravar; nenhuma ADR existente é
  alterada por este checklist.
- Checklist marcado não é veredicto: a conformidade do PR é decidida pelo `java-revisor` (modo `auditoria`).

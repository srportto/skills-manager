---
name: adr-padroes-java
description: "Gera ADRs de padrão de engenharia Java por projeto, usadas para cobrar pontos em code review (pessoa ou IA): lê a stack do alvo, escolhe entre 16 assuntos (qualidade de código, configuração, estrutura, erro nas bordas, mensageria, cache, resiliência, concorrência, runtime JVM, dados, AWS, observabilidade, segurança, testes, carga, custo), aplica só regras verificáveis do catálogo com ID estável e entrega índice, checklist de PR e conformidade atual. Também define a anatomia da regra verificável. Uso: agent `arquiteto-sistemas` (variante `padroes`) ou `/exj:adr`; não carregar proativamente."
license: MIT
metadata:
  author: https://github.com/srportto/srportto
  version: "1.0.0"
  domain: architecture
  triggers: ADR de padrão, padrões de engenharia, regra de code review, checklist de PR, ID de regra, conformidade, docs/adr
  role: architect
  scope: documentation
  output-format: document
  related-skills: revisao-de-codigo-java, design-system-architecture, qualidade-codigo-java, arquitetura-limpa-java, mensageria-sqs-kafka, resiliencia-controle-fluxo-java, testes-sistemas-java, configuracao-java, dynamodb-java
---

# ADR de padrão de engenharia Java

## Quando usar

- Registrar, para um serviço Java, **os padrões que o code review vai cobrar**: cada regra com ID estável,
  nível normativo, como detectar e o que não é violação, citável como `ID (ADR-NNNN)`.
- Criar, alterar ou revisar uma regra verificável do catálogo (anatomia em
  [anatomia-regra](references/anatomia-regra.md)).

## Quando NÃO usar

- Decisão arquitetural (tecnologia, topologia, consistência, capacidade): template de
  `design-system-architecture` (`assets/adr-template.md`), variante `design` do `arquiteto-sistemas`.
- Emitir veredicto sobre o código: `java-revisor`. Esta skill só lista **indícios**.
- Ensinar o mecanismo (como aplicar DLQ, retry, Optional): a skill dona do assunto.

## Entradas

- Raiz do projeto alvo (lê `pom.xml`/`build.gradle`, `application*.yml`, `Dockerfile`/manifests, IaC e
  `docs/adr/`).
- Assuntos pedidos (opcional; padrão: todos os aplicáveis pela stack).
- Responsáveis e data; ajustes que o time já decidiu (opcional).

## Decisão

### Os 16 assuntos

| Nº | Assunto | Prefixo | Skills donas do mecanismo | Gatilho de stack |
|---|---|---|---|---|
| 01 | Qualidade de código | `QCJ` | `qualidade-codigo-java`, `java-moderno`, `padroes-de-projeto-java` | sempre |
| 02 | Configuração e segredos | `CFG` | `configuracao-java` | sempre |
| 03 | Estrutura central | `EST` | `arquitetura-limpa-java` | sempre |
| 04 | Erro nas bordas (REST, consumer/listener, producer/publisher) | `ERR` | `api-rest-design`, `mensageria-sqs-kafka`, `qualidade-codigo-java` | web ou mensageria |
| 05 | Mensageria (Kafka, SQS, SNS) | `MSG` | `mensageria-sqs-kafka` | broker |
| 06 | Cache | `CCH` | `spring-data-redis` | cache |
| 07 | Resiliência | `RES` | `resiliencia-controle-fluxo-java` | dependência remota, fila ou executor |
| 08 | Concorrência | `CON` | `resiliencia-controle-fluxo-java`, `java-moderno` | concorrência explícita |
| 09 | Runtime JVM em container | `JVM` | `devops-cicd` | container |
| 10 | Dados (PostgreSQL, DynamoDB) | `DAD` | `persistencia-jpa`, `banco-de-dados-performance`, `dynamodb-java` | persistência |
| 11 | AWS | `AWS` | `cloud-architect` | AWS |
| 12 | Observabilidade | `OBS` | `monitoramento-java` | sempre |
| 13 | Segurança | `SEG` | `seguranca-aplicacao-java` | sempre |
| 14 | Testes | `TST` | `testes-sistemas-java` | sempre |
| 15 | Carga e performance | `CRG` | `testes-sistemas-java` | serviço exposto |
| 16 | Redução de custo | `CUS` | `cloud-architect` | AWS |

Sinais de cada gatilho e filtro de regras por tecnologia: [deteccao-stack](references/deteccao-stack.md).

### Regras invioláveis da geração

- **Nenhuma regra inventada.** Use só regras das tabelas "Regras verificáveis" do catálogo (registro em
  `revisao-de-codigo-java/references/checklist-*.md`). Prefixo sem regra definida → ADR **pendente no
  catálogo** no índice, sem arquivo gerado.
- **Não copie a definição.** A ADR traz ID, resumo, nível, severidade e ajustável; a definição completa fica no
  catálogo, linkada.
- **Ajuste só em regra `Ajustável: sim`**, registrado em "Ajustes do projeto" com motivo. Regra `não` (perda de
  dado, efeito duplicado, segurança, custo sem teto) não é ajustável.
- **Indício não é veredicto.** "Conformidade atual" lista `arquivo:linha` encontrados pelo sinal "Como detectar";
  o veredicto é do `java-revisor` (modo `auditoria`).

## Passo a passo

- [ ] Ler as fontes do alvo e montar a lista de tecnologias ([deteccao-stack](references/deteccao-stack.md)).
- [ ] Decidir as ADRs: aplicável, não aplicável (motivo) ou pendente no catálogo.
- [ ] Coletar as regras de cada ADR aplicável, filtrando pela tecnologia presente.
- [ ] Numerar a partir da maior ADR existente em `docs/adr/` (nunca reutilizar número; não alterar ADRs
      existentes).
- [ ] Escrever cada ADR com [adr-padrao-template](assets/adr-padrao-template.md): exemplos ❌/✅ com classes do
      alvo para as regras DEVE/NÃO DEVE.
- [ ] Preencher "Conformidade atual" com os indícios.
- [ ] Gerar `docs/adr/README.md` com [indice-adr-template](assets/indice-adr-template.md) e
      `docs/adr/checklist-pr.md` com [checklist-pr-template](assets/checklist-pr-template.md) (só DEVE/NÃO DEVE).
- [ ] Propor, sem aplicar sem confirmação, a linha para o `CLAUDE.md` ou `AGENTS.md` do alvo (abaixo).

### Linha proposta para o `CLAUDE.md`/`AGENTS.md` do alvo

```markdown
- Padrões de engenharia em `docs/adr/` (índice em `docs/adr/README.md`). Em code review, cite o ID da regra e a
  ADR (ex.: `MSG-SQS-01 (ADR-0012)`) e respeite "Ajustes do projeto" só de regras ajustáveis.
```

## Saída

No projeto alvo, em `docs/adr/`:

| Arquivo | Conteúdo |
|---|---|
| `NNNN-padrao-<assunto>.md` | Uma ADR por assunto aplicável, com regras por ID, exemplos, ajustes e conformidade |
| `README.md` | Índice: número ↔ prefixo, aplicáveis, não aplicáveis (motivo), pendentes no catálogo |
| `checklist-pr.md` | `- [ ] <ID> — <regra> (ADR-NNNN)` só para DEVE/NÃO DEVE |

Na resposta: ADRs geradas, não aplicáveis, pendentes, total de indícios por severidade e a linha proposta para o
`CLAUDE.md`/`AGENTS.md`.

## Validação

- Todo ID das ADRs existe numa tabela "Regras verificáveis" do catálogo; nenhuma regra de tecnologia ausente.
- Nenhuma ADR gerada para prefixo sem regra; nenhuma ADR existente alterada ou renumerada.
- `checklist-pr.md` não contém regra DEVERIA nem RECOMENDADO.
- "Conformidade atual" termina remetendo ao `java-revisor`.
- No catálogo: `mvn -f validation/java/pom.xml verify` (`RegrasVerificaveisTest`) verde após criar ou alterar regra.

## Gotchas

- O número da ADR no alvo não é o número do assunto (01–16); o índice faz a ponte.
- Heurística de estilo (Object Calisthenics) é RECOMENDADO: não vai para o checklist de PR.
- Projeto em camadas clássicas: as regras `EST-*` ajustáveis podem ser ajustadas na ADR 03, não ignoradas em silêncio.
- Não presuma tecnologia: dependência ausente no build = regra fora da ADR, inclusive de "Gatilhos de revisão" e
  exemplos; para prever adoção futura, cite a área com curinga (ex.: "regras `MSG-SQS-*` entram se SQS for adotado").
  Nem a nota de exclusão nomeia o ID exato: escreva "`EST-DTO-*` e `RES-PAG-*` exigem camada web", nunca
  "`EST-DTO-02` fica fora" — ID exato na ADR é lido como regra cobrada.
- A regra entra na ADR do **seu prefixo**: `ERR-MSG-01` fica na ADR 04 (erro nas bordas), não na de mensageria;
  a ADR 05 pode remeter a ela por link.
- Gatilho ausente vence pendência: sem AWS, a ADR 16 (`CUS`) é "não aplicável", não "pendente no catálogo".

## Guia de references

| Arquivo | Quando ler |
|---|---|
| [anatomia-regra](references/anatomia-regra.md) | Ao criar, alterar ou revisar uma regra verificável, ou quando a validação rejeitar uma tabela |
| [deteccao-stack](references/deteccao-stack.md) | Ao decidir quais ADRs gerar e quais regras entram em cada uma |
| [adr-padrao-template](assets/adr-padrao-template.md) | Ao escrever cada ADR de padrão |
| [indice-adr-template](assets/indice-adr-template.md) | Ao gerar `docs/adr/README.md` |
| [checklist-pr-template](assets/checklist-pr-template.md) | Ao gerar `docs/adr/checklist-pr.md` |

## Quem aplica o quê

| Situação | Quem | Skill |
|---|---|---|
| Gerar ADRs de padrão de um serviço | agent `arquiteto-sistemas` (variante `padroes`) | esta skill + `revisao-de-codigo-java` (registro) |
| Cobrar as regras em code review | agent `java-revisor` ou pessoa revisora | `revisao-de-codigo-java` + `docs/adr/` do alvo |
| Criar ou alterar regra verificável no catálogo | quem mantém o catálogo | esta skill (`references/anatomia-regra.md`) |
| Decisão arquitetural | agent `arquiteto-sistemas` (variante `design`) | `design-system-architecture` |

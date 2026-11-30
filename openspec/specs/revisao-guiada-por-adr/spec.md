# revisao-guiada-por-adr Specification

## Purpose
Revisão de código Java guiada por regras identificadas: checklists de `revisao-de-codigo-java` com IDs, achados citando `ID (ADR-NNNN)`, precedência das ADRs do projeto alvo só para regras ajustáveis e veredicto do `java-revisor` inalterado pelos IDs.

## Requirements
### Requirement: Checklist de revisão com regras identificadas
Os checklists de `revisao-de-codigo-java` (`references/checklist-*.md`) SHALL definir, em tabelas "Regras
verificáveis", as regras que hoje aplicam por severidade, incluindo as regras extras do agent `java-revisor`
(DLQ + `RedrivePolicy`, ponto central de decisão de erro de mensageria, ack após efeito durável e as três
famílias de prova). Os exemplos ❌/🚨/✅ existentes MUST continuar presentes.

#### Scenario: Item de checklist com ID
- **WHEN** o revisor aplica o grupo 1 (Correção)
- **THEN** encontra `QCJ-OPT-01`, `ERR-CAU-01` e `QCJ-REC-01` definidos na tabela de
  `checklist-correcao.md`, ao lado dos exemplos já existentes

### Requirement: Achado cita o ID da regra
Todo achado do `java-revisor` que corresponda a uma regra registrada SHALL citar o ID; quando o projeto alvo
tiver ADR de padrão que contém a regra, o achado MUST citar também o número da ADR no formato `ID (ADR-NNNN)`.
Achado sem regra registrada MAY ser reportado, marcado como "sem regra registrada".

#### Scenario: Projeto com ADR
- **WHEN** o diff cria uma fila SQS sem `RedrivePolicy` num projeto cuja ADR-0012 contém `MSG-SQS-01`
- **THEN** o relatório traz `🚨 Crítico · MSG-SQS-01 (ADR-0012) · <arquivo>:<linha>`

#### Scenario: Projeto sem ADR
- **WHEN** o mesmo diff ocorre num projeto sem `docs/adr/`
- **THEN** o relatório traz `🚨 Crítico · MSG-SQS-01 · <arquivo>:<linha>` com o default do catálogo

### Requirement: Precedência das ADRs do projeto
O `java-revisor` SHALL ler `docs/adr/` do projeto alvo antes de revisar. Um ajuste registrado em "Ajustes do
projeto" MUST ser aplicado somente se a regra for `Ajustável: sim`; o achado então cita o ajuste. Para regra
`Ajustável: não`, o ajuste MUST ser ignorado, a regra aplicada com a severidade do catálogo e a ADR do projeto
reportada como achado Importante de inconsistência.

#### Scenario: Ajuste permitido
- **WHEN** a ADR do projeto rebaixa `QCJ-NOM-01` (nomes genéricos) para "não se aplica a classes geradas" e a
  regra é ajustável
- **THEN** o revisor não reporta classes geradas e menciona o ajuste da ADR

#### Scenario: Ajuste proibido
- **WHEN** a ADR do projeto declara `MSG-ACK-01` (ack após efeito) como Menor
- **THEN** o revisor reporta a violação como Crítico e adiciona um achado Importante apontando a ADR
  inconsistente

### Requirement: Veredicto inalterado pelos IDs
A introdução de IDs MUST NOT alterar os critérios de veredicto do modo `auditoria`: APROVADO, REPROVADO (1+
Crítico) e PENDENTE (evidência ausente) seguem as regras atuais do `java-revisor`.

#### Scenario: Build com testes pulados
- **WHEN** a auditoria encontra `mvn verify -DskipTests` como única evidência
- **THEN** o veredicto é PENDENTE e cita `TST-EVD-01`


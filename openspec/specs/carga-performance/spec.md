# carga-performance Specification

## Purpose
Carga e performance (`CRG`): método de ensaio em `testes-sistemas-java/references/carga-performance.md` (perfis, modelo aberto, aquecimento, histograma, aceite pelo SLO, limites no limite + 1, regressão) e as regras `CRG` em `checklist-carga.md`.

## Requirements
### Requirement: Método de ensaio de carga
A skill `testes-sistemas-java` SHALL ter a reference `carga-performance.md` com: perfis de ensaio (baseline, pico
acima da capacidade com fase de retorno, resistência/soak, estresse até a quebra), modelo aberto (taxa oferecida),
aquecimento da JVM excluído da medição, latência por histograma com p50/p95/p99/máximo e contagem de oferecidas,
aceitas, rejeitadas e concluídas, critério de aceite derivado do SLO, limites de entrada testados no limite e no
limite + 1, e regressão contra baseline versionado com tolerância. A reference MUST NOT repetir a fórmula de
capacidade de `design-system-architecture` nem os controles de abuso de `seguranca-aplicacao-java`: linka.

#### Scenario: Pedido de ensaio de carga
- **WHEN** alguém pede "faça um teste de carga do endpoint de pedidos"
- **THEN** a skill define perfis com taxa oferecida, aquecimento descartado, percentis e critério de aceite ligado
  ao SLO, sem concluir capacidade a partir de loop fechado

### Requirement: Regras de carga e performance (CRG)
O registro SHALL definir em `revisao-de-codigo-java/references/checklist-carga.md` as regras abaixo, com skill
dona `testes-sistemas-java`.

| ID | Resumo | Severidade base | Ajustável |
|---|---|---|---|
| `CRG-GER-01` | Capacidade concluída a partir de gerador em loop fechado (coordinated omission) | Importante | não |
| `CRG-PCT-01` | Resultado com histograma (p50/p95/p99/máximo) e oferecidas/aceitas/rejeitadas/concluídas; nunca só média | Importante | não |
| `CRG-WRM-01` | Aquecimento da JVM excluído da medição | Importante | sim |
| `CRG-SLO-01` | Critério de aceite do ensaio derivado do SLO declarado; número de laboratório não vira SLO | Importante | sim |
| `CRG-PER-01` | Ensaio de serviço exposto cobre pico acima da capacidade com retorno e resistência | Importante | sim |
| `CRG-BND-01` | Limite de entrada (corpo, itens por lista ou lote, página) provado no limite e no limite + 1 | Importante | não |
| `CRG-REG-01` | Mudança em caminho quente comparada a baseline versionado com tolerância | Menor (escala a Importante quando há SLO de latência) | sim |

#### Scenario: Média sem percentil
- **WHEN** o relatório de carga de um PR informa só "latência média 80 ms"
- **THEN** o `java-revisor` reporta Importante citando `CRG-PCT-01`

#### Scenario: Limite sem prova no limite
- **WHEN** o diff introduz `@Size(max = 100)` na lista de itens e só testa 3 itens
- **THEN** o achado cita `CRG-BND-01` e pede teste com 100 e 101 itens

### Requirement: ADR 15 deixa de ser pendente
`adr-padroes-java/references/deteccao-stack.md` SHALL declarar o filtro: `CRG-*` exige serviço exposto (web ou
consumidor de mensageria); `CRG-REG-*` exige perfil ou módulo de carga versionado no repositório. Com as regras, a
ADR 15 deixa de ser "pendente no catálogo"; só `CUS` continua pendente.

#### Scenario: Serviço exposto
- **WHEN** o `arquiteto-sistemas` (variante `padroes`) gera ADRs para um serviço REST sem módulo de carga
- **THEN** a ADR de carga é gerada com `CRG-GER-01`, `CRG-PCT-01` e `CRG-BND-01` e não cita `CRG-REG-01` pelo ID exato

### Requirement: Registro CRG garantido pela validação
`RegrasVerificaveisTest` SHALL exigir a definição dos 7 IDs `CRG`.

#### Scenario: ID removido
- **WHEN** a linha de `CRG-PCT-01` é apagada
- **THEN** `mvn -f validation/java/pom.xml verify` falha apontando o ID ausente


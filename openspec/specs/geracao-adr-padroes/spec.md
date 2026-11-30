# geracao-adr-padroes Specification

## Purpose
Geração, no projeto alvo, de ADRs de padrão de engenharia Java por assunto (16 prefixos) pela skill `adr-padroes-java` e pelo agent `arquiteto-sistemas` (variante `padroes`), usando só regras verificáveis do catálogo, com índice, checklist de PR e conformidade atual em forma de indícios.

## Requirements
### Requirement: Skill de geração de ADR de padrão
O catálogo SHALL ter a skill `adr-padroes-java`, seguindo a anatomia de `docs/catalogo/convencoes.md`, contendo:
o template de ADR de padrão, o mapa das 16 ADRs de assunto (prefixo, título, skills donas do mecanismo,
gatilho de stack) e as instruções de geração. A skill MUST NOT copiar o conteúdo das regras: ela referencia as
tabelas "Regras verificáveis" pelo ID e as skills donas pelo caminho.

#### Scenario: Mapa completo
- **WHEN** a skill `adr-padroes-java` é carregada
- **THEN** o mapa lista os 16 assuntos (01 qualidade de código, 02 configuração e segredos, 03 estrutura central,
  04 erro nas bordas, 05 mensageria, 06 cache, 07 resiliência, 08 concorrência, 09 runtime JVM em container,
  10 dados, 11 AWS, 12 observabilidade, 13 segurança, 14 testes, 15 carga e performance, 16 redução de custo),
  cada um com prefixo, skills donas e gatilho de stack

#### Scenario: Regra não duplicada
- **WHEN** a skill de geração descreve a regra `MSG-SQS-01`
- **THEN** ela cita o ID e o link da tabela que o define, sem reproduzir a linha da regra

### Requirement: Template de ADR de padrão
O template SHALL conter as seções: Status/Data/Responsáveis, Contexto, Decisão (regras aplicáveis por ID, com
nível e severidade), Exemplos ❌/✅ com as classes do projeto alvo, Alternativas descartadas, Consequências,
Ajustes do projeto (tabela `ID | Ajuste | Motivo`), Conformidade atual, Como é verificado e Gatilhos de revisão.

#### Scenario: Ajuste registrado
- **WHEN** o projeto alvo decide rebaixar uma regra ajustável
- **THEN** a ADR gerada registra a linha em "Ajustes do projeto" com o ID, o novo critério e o motivo

### Requirement: Geração orientada pela stack do projeto alvo
A geração SHALL ler `pom.xml` ou `build.gradle` (e, quando existirem, `Dockerfile`, manifests Kubernetes e IaC)
do projeto alvo e gerar apenas as ADRs cujo gatilho de stack está presente. Dentro de uma ADR, as regras de
uma tecnologia ausente MUST ser omitidas. ADRs sem gatilho aparecem no índice como "não aplicável" com o motivo.

#### Scenario: Projeto só com Kafka
- **WHEN** o projeto alvo declara `spring-kafka` e não declara SQS nem SNS
- **THEN** a ADR de mensageria contém regras `MSG-KAF-*` e nenhuma regra `MSG-SQS-*` ou `MSG-SNS-*`

#### Scenario: Projeto sem cache
- **WHEN** o projeto alvo não declara Redis nem `spring-boot-starter-cache`
- **THEN** a ADR 06 não é gerada e o índice a lista como "não aplicável: sem dependência de cache"

### Requirement: Nenhuma regra inventada
A geração SHALL usar somente regras definidas nas tabelas "Regras verificáveis" do catálogo. Um assunto cujo
prefixo ainda não tem regra definida MUST aparecer no índice como "pendente no catálogo", sem ADR gerada.

#### Scenario: Assunto sem regras
- **WHEN** o prefixo `CUS` não tem nenhuma regra definida no catálogo
- **THEN** a ADR de redução de custo não é gerada e o índice registra "pendente no catálogo"

### Requirement: Saída no projeto alvo
A geração SHALL escrever em `docs/adr/` do projeto alvo: um arquivo `NNNN-padrao-<assunto>.md` por ADR, o
índice `docs/adr/README.md` (número da ADR ↔ prefixo de assunto) e `docs/adr/checklist-pr.md`, com somente as
regras de nível `DEVE`/`NÃO DEVE` aplicáveis, como caixas de seleção com o ID. A numeração continua a partir
da maior ADR existente e nunca reutiliza número. A geração MUST propor (não aplicar sem confirmação) uma linha
no `CLAUDE.md` ou `AGENTS.md` do alvo apontando para `docs/adr/` e pedindo a citação do ID na revisão.

#### Scenario: Projeto com ADRs anteriores
- **WHEN** `docs/adr/` do alvo já contém `0007-persistir-pedidos.md`
- **THEN** a primeira ADR de padrão gerada é `0008-padrao-<assunto>.md` e a 0007 não é alterada

#### Scenario: Checklist de PR
- **WHEN** a geração termina
- **THEN** `docs/adr/checklist-pr.md` lista cada regra `DEVE`/`NÃO DEVE` aplicável como `- [ ] <ID> — <regra>
  (ADR-NNNN)`, e nenhuma regra `DEVERIA` ou `RECOMENDADO`

### Requirement: Conformidade atual com indícios
Cada ADR gerada SHALL ter a seção "Conformidade atual", preenchida com a busca do sinal "Como detectar" de cada
regra no código do alvo e apresentada como indícios com `arquivo:linha`. A seção MUST declarar que o veredicto
cabe ao `java-revisor` (modo `auditoria`).

#### Scenario: Indício encontrado
- **WHEN** o alvo contém `produto.get()` sobre um `Optional` sem checagem
- **THEN** a ADR 01 lista `QCJ-OPT-01` com o `arquivo:linha` como indício e remete o veredicto ao `java-revisor`

### Requirement: Dono da geração e roteamento
O agent `arquiteto-sistemas` SHALL ter a variante `padroes`, que carrega `adr-padroes-java` e gera as ADRs de
padrão; a variante `design` continua dona das ADRs de decisão arquitetural. O comando `commands/adr.md` SHALL
encaminhar o pedido para a variante `padroes` quando o pedido for padrão de engenharia, e para `design` caso
contrário, sem repetir regras.

#### Scenario: Pedido de padrão
- **WHEN** o usuário executa `/exj:adr padrões de mensageria deste serviço`
- **THEN** o comando aciona `arquiteto-sistemas` na variante `padroes`

#### Scenario: Pedido de decisão
- **WHEN** o usuário executa `/exj:adr escolher entre SQS e Kafka para pedidos`
- **THEN** o comando aciona `arquiteto-sistemas` na variante `design` com o template de `design-system-architecture`


## Why

A fase 0 deu às regras do `java-revisor` um ID citável, mas só registrou o que o checklist já cobrava: as ADRs
de qualidade de código (`QCJ`), estrutura (`EST`), erro nas bordas (`ERR`) e testes (`TST`) saem magras, enquanto
as skills donas ensinam — e o revisor cobra em prosa — várias regras que ainda não têm ID, "como detectar" nem
"não é violação". Esta change é o grupo 1 de 3 da fase 1: completa o conteúdo normativo desses quatro assuntos,
que são gerados para **todo** projeto Java, e fecha a questão aberta da fase 0 sobre onde definir regras.

## What Changes

- **20 regras verificáveis novas**, todas promovidas do que as skills donas já ensinam (nenhuma inventada):
  - `QCJ` (7): tipo de parâmetro por interface, `switch` exaustivo sem `default` em tipo fechado, uso de `var`,
    cópia defensiva em record, proibição de feature preview, entrypoint clássico do Spring Boot, padrão GoF só
    com problema concreto.
  - `ERR` (4): exceção de domínio específica, `catch` amplo fora do ponto central, Bean Validation no record de
    request, 429/503 com `Retry-After`.
  - `EST` (3): entidade JPA fora do contrato HTTP, `@Transactional` no use case, papel de `port/in` × `port/out`.
  - `TST` (5): `Thread.sleep` como sincronização, comportamento de banco/broker provado com componente real,
    integração sem Docker não vira verde, `@MockitoBean` no Boot 4, regra de camadas provada por ArchUnit.
  - `RES` (1): listagem REST paginada com teto de página (`RES-PAG-01`), definida no checklist REST e ensinada
    por `api-rest-design`; prefixo `RES` porque o risco prevenido é sobrecarga.
- **Decisão de local**: regras continuam definidas nos checklists de `revisao-de-codigo-java`; assunto sem
  checklist (fases seguintes: `CFG`, `DAD`, `CUS`…) ganha `checklist-<assunto>.md` lá. A skill dona do
  mecanismo só **cita** o ID ao lado do ensino.
- **`adr-padroes-java`**: filtro por tecnologia das áreas novas em `references/deteccao-stack.md`; texto
  "na fase atual" da anatomia vira regra definitiva de local.
- **Skills donas** (`qualidade-codigo-java`, `java-moderno`, `padroes-de-projeto-java`, `arquitetura-limpa-java`,
  `api-rest-design`, `testes-sistemas-java`): citação do ID no trecho que ensina a regra, sem copiar a definição.
- **Validação**: `RegrasVerificaveisTest` passa a exigir também os 20 IDs do grupo 1.

## Capabilities

### New Capabilities
- `regras-codigo-estrutura`: o conjunto de regras `QCJ`, `EST`, `ERR` e `TST` da fase 1 (mais `RES-PAG-01`, paginação REST) — quais existem, em
  que checklist vivem, que skill dona ensina cada uma e como entram nas ADRs geradas (filtro por tecnologia).

### Modified Capabilities
- `regras-verificaveis`: novo requisito fixando o local de definição das regras (checklists de
  `revisao-de-codigo-java`, um arquivo por assunto sem checklist) e a citação do ID pela skill dona.

## Impact

- **Skills**: `revisao-de-codigo-java` (checklists `correcao`, `estilo`, `contrato-http`, `logs-arquitetura`,
  `testes-resiliencia`), `adr-padroes-java` (`anatomia-regra.md`, `deteccao-stack.md`) e citações de ID em
  `qualidade-codigo-java`, `java-moderno`, `padroes-de-projeto-java`, `arquitetura-limpa-java`,
  `api-rest-design`, `testes-sistemas-java`.
- **Agents/comandos**: nenhum contrato muda; `java-revisor` já lê os checklists e `arquiteto-sistemas`
  (variante `padroes`) já coleta as tabelas.
- **Validação**: `validation/java/.../RegrasVerificaveisTest.java`.
- **Evals**: `evals/evals.json` de `revisao-de-codigo-java` e `adr-padroes-java` (e das skills donas que
  receberem citação, se algum caso depender do texto); `/exj:av` nos casos afetados.
- **Fora do escopo**: grupos 1b (`MSG`, `RES`, `CON`, `CCH`, incluindo erro de producer/outbox) e 1c (`DAD`,
  `OBS`, `SEG`, `JVM`, `AWS`); fase 2 (`CFG`, `CRG`, `CUS`, SNS, DynamoDB); versionamento de API; ferramenta de lint automática; `Catalogo.AUXILIARES`.

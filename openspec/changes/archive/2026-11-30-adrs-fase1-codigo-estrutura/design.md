## Context

A fase 0 (`fundacao-adrs-padrao-java`, arquivada em 2026-11-30) criou a anatomia da regra verificável, o
esquema de ID, a skill `adr-padroes-java` e registrou 36 regras — só o que o checklist do `java-revisor` já
cobrava. Para `QCJ`, `EST`, `ERR` e `TST`, assuntos gerados para todo projeto Java, as skills donas ensinam mais
critério do que o registro expõe (gotchas de `java-moderno`, anti-padrões de `arquitetura-limpa-java`, exceções
de `qualidade-codigo-java`, gotchas de `testes-sistemas-java`, status de sobrecarga de `api-rest-design`). Sem
ID, esse critério não entra na ADR gerada nem no checklist de PR do alvo.

A fase 0 deixou aberta a questão: regra de assunto sem checklist é definida na skill dona ou num checklist novo?
O teste atual aceita definição em qualquer arquivo da trilha.

## Goals / Non-Goals

**Goals:**
- Promover a regra verificável o critério que as skills donas de `QCJ`, `EST`, `ERR` e `TST` já ensinam.
- Fixar o local de definição e tornar a decisão mecânica (teste).
- Fazer a skill dona apontar para o ID sem duplicar a definição.
- Garantir pela validação que os 20 IDs novos existem.

**Non-Goals:**
- Regras de `MSG`, `RES`, `CON`, `CCH` (grupo 1b) e `DAD`, `OBS`, `SEG`, `JVM`, `AWS` (grupo 1c).
- Lacunas de conhecimento da fase 2 (`CFG`, `CRG`, `CUS`, SNS, DynamoDB).
- Erro de producer/publisher (outbox, falha de publicação): mecanismo em `mensageria-sqs-kafka`, entra no 1b.
- Versionamento de API.
- Exemplos executáveis novos em `examples/java`; a coluna `Prova` aponta prova existente ou comando.

## Decisions

### D1 — Local de definição: checklists de `revisao-de-codigo-java`, um por assunto quando faltar
Fecha a questão aberta da fase 0. O registro fica onde o `java-revisor` e o `arquiteto-sistemas` (variante
`padroes`) já leem; assunto sem checklist ganha `checklist-<assunto>.md` na mesma skill. A skill dona cita o ID
no trecho que ensina e o checklist linka de volta.
- *Alternativa:* cada skill dona define suas regras — descartada: o gerador e o revisor teriam de varrer 15
  skills, e a regra "o que revisar" se espalharia pelas skills "como aplicar".
- *Alternativa:* manter o teste permissivo — descartada: sem garantia, a próxima regra nasce onde for mais
  cômodo. `RegrasVerificaveisTest` passa a falhar com definição fora de `revisao-de-codigo-java/references/`
  (blocos de código cercados, como o exemplo da anatomia, continuam ignorados).

### D2 — Critério de promoção: só o que a skill dona já afirma como regra
Entra regra que a skill dona diz como "nunca/sempre/não use/proibido/gotcha" com sinal procurável. Fica fora
o que é conselho de design sem sinal no diff (ex.: "teste escrito depois do código: quebre o invariante") ou o
que já está coberto por regra existente.

| Candidata | Decisão | Motivo |
|---|---|---|
| Magic number com significado de domínio | fora | já em `QCJ-HEU-01` (com escalada) |
| `else` proibido (Object Calisthenics) | fora | já em `QCJ-HEU-01` |
| Entidade JPA como modelo de domínio | fora | `import jakarta.persistence` em `domain` já é `EST-DEP-01` |
| Domínio anêmico | fora | heurística, já em `QCJ-HEU-01` (Tell Don't Ask) |
| `spring-boot-starter-aop` renomeado | fora | configuração de build; assunto `CFG` (fase 2) |
| Mutação de invariante para validar teste | fora | processo, sem sinal no diff |
| Assert por frase de documentação | fora | regra do próprio catálogo, não de projeto alvo |

### D3 — Registro do grupo 1

| ID | Regra (resumo) | Severidade base | Ajustável | Checklist | Skill dona (trecho) |
|---|---|---|---|---|---|
| `QCJ-SWT-01` | `switch` sobre `sealed`/`enum` do domínio exaustivo, sem `default` | Importante | sim | correcao | `java-moderno` (Gotchas, `sealed-e-switch.md`) |
| `QCJ-IMU-02` | Record com componente mutável faz cópia defensiva | Importante | sim | correcao | `java-moderno` (`records.md`) |
| `QCJ-PRV-01` | Feature preview do JDK não é usada (`--enable-preview`) | Importante | não | correcao | `java-moderno` (Gotchas) |
| `QCJ-ENT-01` | Entrypoint Spring Boot com `public static void main(String[] args)` | Crítico | não | correcao | `java-moderno` (`migracao-por-versao.md`) |
| `ERR-EXC-01` | Exceção de domínio específica e não checada; sem `RuntimeException` genérica nem `orElseThrow()` mudo | Importante | sim | correcao | `qualidade-codigo-java` (`excecoes.md`, `solid.md`) |
| `ERR-CAT-01` | `catch (Exception/Throwable)` só no ponto central | Importante; Crítico se engole a falha | não | correcao | `qualidade-codigo-java` (`excecoes.md`) |
| `QCJ-TIP-01` | Assinatura usa interface (`List`/`Map`/`Set`), não implementação | Menor | sim | estilo | `qualidade-codigo-java` (`genericos-tipos.md`) |
| `QCJ-VAR-01` | `var` só em variável local com tipo evidente | Menor | sim | estilo | `java-moderno` (`text-blocks-var.md`) |
| `QCJ-PAD-01` | Padrão GoF só com problema concreto (sem fábrica que só faz `new`, `getInstance()` com DI, `Cloneable`) | Menor | sim | estilo | `padroes-de-projeto-java` (`quando-nao-aplicar.md`, `criacionais.md`) |
| `ERR-VAL-01` | Bean Validation no record de request com `@Valid`; nunca na entidade JPA | Importante | sim | contrato-http | `api-rest-design` (`validacao-borda.md`) |
| `ERR-HTTP-03` | Quota → 429, saturação → 503, ambos com `Retry-After`; nunca 500 | Importante | sim | contrato-http | `api-rest-design` (Gotchas, `idempotencia-quotas-http.md`) |
| `EST-DTO-02` | Entidade JPA não é corpo de request/response | Importante | não | contrato-http | `arquitetura-limpa-java` (anti-padrão 5) |
| `EST-TRX-01` | `@Transactional` no use case, não em controller/listener | Importante | sim | logs-arquitetura | `arquitetura-limpa-java` (Gotchas) |
| `EST-PRT-02` | `port/in` oferece, `port/out` precisa | Menor | sim | logs-arquitetura | `arquitetura-limpa-java` (Gotchas) |
| `TST-SLP-01` | `Thread.sleep` não sincroniza teste | Importante | sim | testes-resiliencia | `testes-sistemas-java` (Gotchas, `concorrencia-resiliencia.md`) |
| `TST-INT-01` | Banco/broker provado com componente real, não H2/broker em memória | Importante | não | testes-resiliencia | `testes-sistemas-java` (Gotchas) |
| `TST-EVD-03` | Integração sem Docker falha; `disabledWithoutDocker` não aprova | Crítico | não | testes-resiliencia | `testes-sistemas-java` (Gotchas) |
| `TST-MCK-01` | `@MockitoBean`/`@MockitoSpyBean` no Boot 4 | Crítico | não | testes-resiliencia | `testes-sistemas-java` (`testes-slice-spring.md`) |
| `TST-ARQ-01` | Regra de camadas provada por ArchUnit | Importante | sim | testes-resiliencia | `testes-sistemas-java` (`contratos-arquitetura.md`) |
| `RES-PAG-01` | Listagem REST paginada com teto de página; cursor para feed/export grande | Importante | sim | contrato-http | `api-rest-design` (`paginacao.md`) |

Justificativas de severidade/ajuste que fogem do óbvio:
- `ERR-CAT-01` é `não`: `catch` amplo que engole a falha é perda silenciosa de efeito; a escalada a Crítico
  cobre o caso sem relançar nem registrar.
- `EST-DTO-02` é `não`: expõe campo interno e acopla o contrato ao schema (risco de vazamento).
- `TST-INT-01` é `não`: H2 ou broker em memória "provando" ack/offset/lock é falsa evidência de perda de dado.
- `QCJ-ENT-01` e `TST-MCK-01` são Crítico: quebram `repackage`/compilação (não há entrega).
- `RES-PAG-01` (decisão do usuário, 2026-11-30): paginação fica com o contrato REST — checklist
  `contrato-http`, skill dona `api-rest-design`; o prefixo segue o risco (sobrecarga), como manda a anatomia.
- `QCJ-PRV-01` é Importante e `não`: preview exige `--enable-preview` em build e runtime e pode mudar entre JDKs.

### D4 — Filtro por tecnologia
Em `deteccao-stack.md`: `ERR-VAL-*`, `EST-DTO-*` → camada web (`EST-DTO-02` também JPA); `EST-TRX-*` →
persistência transacional; `TST-INT-*` → banco ou broker; `TST-MCK-*` → `spring-boot-starter-test`; `RES-PAG-*` → camada web. As demais
áreas novas seguem o gatilho da ADR do prefixo. `ERR-CAT-01` e `ERR-EXC-01` valem para web **ou** mensageria
(gatilho da ADR 04).

### D5 — Citação na skill dona
Uma menção curta no trecho que ensina (ex.: "**Sempre preserve a causa** (`ERR-CAU-01`)"), sem tabela nem
"como detectar". Assim o ID é grepável a partir do ensino e a validação de órfãos cobre a citação.

## Risks / Trade-offs

- [Checklists crescem e o revisor lê mais texto] → células curtas; exemplos ❌/✅ só para as regras DEVE e
  DEVERIA novas que não tenham exemplo na skill dona (link em vez de copiar).
- [Teste mais restritivo quebra definições hoje fora do registro] → varrer antes; o único caso conhecido é o
  exemplo em bloco cercado da anatomia, já ignorado.
- [Regra Crítica nova (`QCJ-ENT-01`, `TST-MCK-01`, `TST-EVD-03`) muda veredicto de evals do revisor] → atualizar
  `evals.json` de `revisao-de-codigo-java` com casos de achado e de não-violação; `/exj:av` nos afetados.
- [`QCJ-SWT-01` gera falso positivo em domínio aberto] → "Não é violação" cita `switch` sobre tipo externo ou
  aberto (ex.: `String`, enum de biblioteca).

## Migration Plan

1. `RegrasVerificaveisTest`: registro do grupo 1 e restrição de local — RED.
2. Linhas nas tabelas dos cinco checklists (e prosa curta quando faltar exemplo) — GREEN.
3. Citações nas skills donas; `deteccao-stack.md` e `anatomia-regra.md`.
4. Evals, `mvn -f validation/java/pom.xml verify`, `/exj:av`.
5. Rollback: reverter os commits da change; nada externo envolvido.

## Open Questions

- Nenhuma. (Paginação resolvida: contrato REST, `RES-PAG-01`.)

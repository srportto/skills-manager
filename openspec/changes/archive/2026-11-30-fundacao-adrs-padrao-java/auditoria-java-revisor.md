# Auditoria (java-revisor, modo auditoria) — fundacao-adrs-padrao-java

Data: 2026-11-29. Executada na sessão principal com o checklist de `revisao-de-codigo-java` (sem subagent).

## Escopo Java

- `skills/criar-aplicacao-java/assets/esqueleto/pom.xml` (+ `spring-boot-starter-validation`)
- `skills/criar-aplicacao-java/assets/esqueleto/src/main/java/.../infrastructure/web/ApiExceptionHandler.java`
- `skills/criar-aplicacao-java/assets/esqueleto/src/test/java/.../ContratoErroValidacaoTest.java` (novo)
- `validation/java/src/test/java/br/com/srportto/catalogo/RegrasVerificaveisTest.java` (novo)

## Achados corrigidos durante a auditoria

| Severidade | Regra | Local | Achado | Correção | Prova |
|---|---|---|---|---|---|
| Crítico | `ERR-HTTP-01` | `ApiExceptionHandler.handleHandlerMethodValidationException` | Violação no **valor de retorno** do controller (falha do servidor) virava 422 | `isForReturnValue()` delega ao default (500) | `ContratoErroValidacaoTest.retornoInvalido`: RED (422) → GREEN (500) |
| Importante | sem regra registrada | `ApiExceptionHandler.validacao` | Ordenação por `campo` com nome nulo (retorno/parâmetro sem nome) lançaria NPE com 2+ itens | `Comparator.nullsLast` | corpo do RED mostrou `"campo": null`; suíte GREEN |
| Importante | sem regra registrada | `RegrasVerificaveisTest.definicoes` | `i = j` pulava a linha seguinte à tabela; título colado na tabela não atualizava a seção | `i = j - 1` | mutação com título logo após a tabela detectou o cabeçalho incompleto |

## Achados remanescentes (Menor, não bloqueiam)

- `ContratoErroValidacaoTest` usa `HttpClient` sem timeout (mesmo padrão de `LimiteCorpoRequisicaoTest`;
  servidor local do próprio teste).
- `ConstraintViolationException` vinda de validação de entidade na persistência também vira 422 — coerente com
  "dado de entrada inválido"; revisar se surgir validação puramente técnica.

## Pontos positivos

- Contrato provado por teste web real (porta aleatória), cobrindo 422 × 400 × 413 × 500 e `application/problem+json`.
- `RegrasVerificaveisTest` provado por mutação: prefixo desconhecido, ID duplicado, coluna faltando, nível
  incoerente, ajustável inválido e ID órfão são todos detectados.

## Evidência

| Verificação | Comando | Resultado |
|---|---|---|
| Esqueleto (compilação + testes) | `mvn -f skills/criar-aplicacao-java/assets/esqueleto/pom.xml verify` | 16 testes, 0 falhas, 0 erros, `Skipped: 0` |
| Catálogo | `mvn -f validation/java/pom.xml verify` | 49 testes, 0 falhas, 0 erros, `Skipped: 0` |
| Integração | — | não aplicável (sem broker, banco ou cache) |
| Carga | — | não aplicável (sem proteção de capacidade nova) |
| Resiliência (3 famílias) | — | não aplicável (`TST-EVD-02`: nenhuma proteção de concorrência, falha ou recuperação introduzida) |

## Veredicto

**APROVADO** — nenhum Crítico remanescente; evidência executada para o risco relevante (contrato HTTP).

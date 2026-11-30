# Checklist 2 — Contrato HTTP (status por origem do erro, DTOs de borda)

Leia este arquivo ao revisar controller, handler de erros ou DTO de request/response. Para desenho completo de contrato (Problem Details, paginação, versionamento) use `api-rest-design`.

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md).

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `ERR-HTTP-01` | Status pela origem do erro: 400 sintaxe (JSON ilegível, header ausente, tipo incompatível); 422 validação de campo (`@Valid`, `ConstraintViolation`) e regra de negócio (`BusinessException`); 413 corpo acima do limite; 500 técnico sem vazar causa | DEVE | Crítico | sim | `RuntimeException` genérica para regra de negócio; handler que devolve 400 para `MethodArgumentNotValidException` ou 500 para validação; `e.getMessage()` técnico no corpo | Projeto que registrou ajuste de `ERR-HTTP-01` em ADR (ex.: legado com 400 em validação) | Teste web por status: campo inválido → 422, JSON ilegível → 400, negócio → 422, técnico → 500 |
| `ERR-HTTP-02` | Erro HTTP é montado só no handler central (`@RestControllerAdvice`) com Problem Details (RFC 9457) | DEVERIA | Importante | não | `ResponseEntity.status(4xx/5xx)` ou `try/catch` montando erro dentro de controller; segundo `@RestControllerAdvice` com formato próprio | Controller que devolve 201/204/404 de fluxo normal (recurso criado, ausente) | Teste do handler (`ApiExceptionHandlerTest`) cobrindo cada exceção mapeada |
| `EST-DTO-01` | DTO de request/response da borda é imutável (`record`), sem setters | DEVERIA | Importante | sim | `class *Request`/`*Response` com setters públicos ou campos não `final` | Entidade JPA (não é DTO de borda); builder de teste | Compilação: o DTO não expõe setter |
| `ERR-VAL-01` | Entrada do cliente é validada com Bean Validation no record de request e `@Valid` no controller | DEVERIA | Importante | sim | `@NotNull`/`@Size`/`@NotBlank` em classe `@Entity`; `@RequestBody` sem `@Valid`; `if (req.x() == null)` montando 400/422 no controller | Invariante de domínio validada no construtor do agregado ou value object (defesa em profundidade) | `ContratoErroValidacaoTest` (422 com a lista de campos) |
| `ERR-HTTP-03` | Rejeição por quota do cliente responde 429 e por saturação do serviço 503, ambos com `Retry-After`; nunca 500 | DEVERIA | Importante | sim | exceção de limitador/bulkhead/fila cheia mapeada para 500 ou sem header `Retry-After` | 429 emitido pelo gateway antes da aplicação; 503 de indisponibilidade planejada | `CheckoutApplicationTest` (429/503 e `Retry-After`) |
| `EST-DTO-02` | Entidade JPA ser corpo de request ou response HTTP | NÃO DEVERIA | Importante | não | controller retornando `*JpaEntity`/classe `@Entity` (inclusive em `ResponseEntity<...>` ou `Page<...>`); `@RequestBody` de `@Entity` | Record de resposta mapeado da entidade; projeção de leitura | Teste de contrato do controller conferindo os campos do JSON |
| `RES-PAG-01` | Listagem REST é paginada com tamanho padrão e teto de página; feed ou export grande usa cursor | DEVERIA | Importante | sim | `@RequestParam int size` em `PageRequest.of(page, size)` sem teto; `findAll()` devolvido sem paginação; ausência de `max-page-size` | Coleção limitada por natureza (enum, configuração, filhos de um agregado com teto) | Teste que pede `size` acima do teto e recebe no máximo o teto |

### 2. Contrato HTTP

Status correto por origem do erro (`ERR-HTTP-01`: 400 sintaxe / 422 validação de campo e negócio / 500
técnico), erro montado só no handler central (`ERR-HTTP-02`) e DTOs de borda imutáveis (`EST-DTO-01`):

**[❌ Código Não Aderente]:**
```java
// regra de negocio violada devolvendo excecao generica, que o handler mapeia como 500
@PostMapping
public ResponseEntity<ProdutoResponse> criar(@RequestBody CriarProdutoRequest request) {
    if (request.preco().signum() <= 0) {
        throw new RuntimeException("preco invalido"); // handler generico -> 500, deveria ser 422
    }
    Produto criado = service.criar(request);
    return ResponseEntity.ok(mapper.paraResposta(criado));
}
```

**[🚨 Violação e Explicação]:** validação de regra de negócio devolvendo `RuntimeException`
genérica faz o handler central mapear como 500 (erro técnico), quando o correto é 422
(recurso não processável por regra de negócio). Cliente recebe diagnóstico errado.

**[✅ Exemplo de Refatoração]:**
```java
// 422 (validacao de campo) via @Valid no record de request, 422 (negocio) via BusinessException;
// JSON ilegivel continua 400 (sintaxe), tratado pelo handler central
@PostMapping
public ResponseEntity<ProdutoResponse> criar(@RequestBody @Valid CriarProdutoRequest request) {
    // @NotNull/@DecimalMin no record cobrem o 422 de validacao de campo, com a lista de campos no corpo
    Produto criado = service.criar(request); // service delega a produto.validar(), que lanca
                                              // BusinessException (422) se a regra de negocio falhar
    return ResponseEntity.created(URI.create("/produtos/" + criado.getId()))
            .body(mapper.paraResposta(criado));
}
```

**[❌ Código Não Aderente]:**
```java
// DTO mutavel com setters: o contrato de borda pode ser alterado apos a criacao
public class ProdutoResponse {
    private Long id;
    private String nome;
    public void setId(Long id) { this.id = id; }
    public void setNome(String nome) { this.nome = nome; }
}
```

**[🚨 Violação e Explicação]:** DTO de borda com setters públicos permite que o chamador altere
o contrato de saída após a construção; o JSON serializado deixa de refletir o estado do recurso.

**[✅ Exemplo de Refatoração]:**
```java
// record imutavel: contrato de borda fixado na construcao, sem setters
public record ProdutoResponse(Long id, String nome, BigDecimal preco) {}
```


### 2.1. Validação, sobrecarga, entidade e paginação (fase 1)

- **`ERR-VAL-01`** — Bean Validation no record de request: [validacao-borda](../../api-rest-design/references/validacao-borda.md).
- **`ERR-HTTP-03`** — 429 é culpa do cliente; 503 é saturação e conta no SLO:
  [idempotencia-quotas-http](../../api-rest-design/references/idempotencia-quotas-http.md).
- **`EST-DTO-02`** — entidade como resposta acopla o contrato ao schema e expõe campo interno (anti-padrão 5 de
  [anti-padroes-e-gotchas](../../arquitetura-limpa-java/references/anti-padroes-e-gotchas.md)).
- **`RES-PAG-01`** — `Pageable` com `max-page-size` e cursor para feed: [paginacao](../../api-rest-design/references/paginacao.md).
  O prefixo é `RES` porque o risco é sobrecarga; a regra mora aqui porque é contrato REST.

## Exemplo adicional — erro de negócio como 422 (antes/depois)

**[❌ Código Não Aderente]:**
```java
// handler generico transforma qualquer excecao em 500 e vaza a mensagem interna
@ExceptionHandler(Exception.class)
public ResponseEntity<String> tratar(Exception e) {
    return ResponseEntity.status(500).body(e.getMessage());
}
```

**[✅ Exemplo de Refatoração]:**
```java
// negocio e validacao de campo -> 422, sintaxe -> 400, tecnico -> 500, sempre com ProblemDetail (RFC 9457)
@ExceptionHandler(BusinessException.class)
public ProblemDetail tratarNegocio(BusinessException e) {
    ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
    problema.setTitle("Regra de negocio violada");
    return problema;
}
```

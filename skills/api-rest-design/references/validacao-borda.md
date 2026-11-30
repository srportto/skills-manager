Leia este arquivo quando for validar entrada com Bean Validation e separar 400 (sintaxe ilegível) de 422 (validação de campo e regra de negócio, regra `ERR-HTTP-01`).

## Validação de borda — Bean Validation

Toda entrada do cliente passa por `@Valid` no DTO de request; o handler global traduz
`MethodArgumentNotValidException` em `ProblemDetail` 422 com a lista `campos` (JSON ilegível continua 400). Anotações vão **no record de request**,
nunca na entidade JPA (regra `ERR-VAL-01`):

```java
public record CriarProdutoRequest(
    @NotBlank @Size(max = 200) String nome,
    @NotNull @DecimalMin(value = "0.01") BigDecimal preco,
    @NotNull @Min(0) Integer estoque
) {}

@PostMapping
public ResponseEntity<ProdutoResponse> criar(@RequestBody @Valid CriarProdutoRequest request) {
    // 422 com campos via @Valid se um campo for invalido; 422 via BusinessException se a regra falhar;
    // 400 so se o JSON nao puder ser lido
    return ResponseEntity.status(201).body(mapper.paraResposta(service.criar(mapper.paraEntidade(request))));
}
```


## Exemplo antes/depois — validação no controller

Antes: validação manual espalhada e status errado.

```java
// ERRADO: if manual no controller, 500 quando o dado é inválido
@PostMapping
public ResponseEntity<ProdutoResponse> criar(@RequestBody CriarProdutoRequest request) {
    if (request.nome() == null || request.nome().isBlank()) {
        throw new IllegalStateException("nome vazio");
    }
    return ResponseEntity.status(201).body(service.criar(request));
}
```

Depois: o handler global traduz `MethodArgumentNotValidException` em `ProblemDetail` 422 com os campos. Versão
testada (inclui restrição em parâmetro e `ConstraintViolationException`): `ApiExceptionHandler` do esqueleto de
`criar-aplicacao-java`, provado por `ContratoErroValidacaoTest`.

```java
// CERTO: 422 com lista de campos (RFC 9457 + extensão "campos"); JSON ilegível segue o default 400
@Override
protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
        HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    var pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, "Requisição com campos inválidos");
    pd.setProperty("campos", ex.getBindingResult().getFieldErrors().stream()
            .map(e -> new CampoInvalido(e.getField(), e.getDefaultMessage()))
            .toList());
    return handleExceptionInternal(ex, pd, headers, HttpStatus.UNPROCESSABLE_CONTENT, request);
}
```

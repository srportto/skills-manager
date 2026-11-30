# contrato-erro-validacao Specification

## Purpose
Contrato de erro HTTP das aplicações geradas pelo catálogo (`ERR-HTTP-01`): 422 para validação de campo e regra de negócio, 400 para requisição ilegível, 413 para corpo excedido e 500 para erro técnico, sempre em Problem Details (RFC 9457), com o catálogo coerente sobre essa divisão.

## Requirements
### Requirement: Validação de campo responde 422
Aplicações geradas pelo catálogo SHALL responder **422** com Problem Details (RFC 9457) quando a requisição é
sintaticamente válida mas um campo viola restrição de Bean Validation: `MethodArgumentNotValidException`,
`HandlerMethodValidationException` e `ConstraintViolationException`. O corpo MUST listar os campos inválidos.

#### Scenario: Campo obrigatório ausente no JSON
- **WHEN** `POST` recebe JSON válido sem o campo `nome` anotado com `@NotBlank`
- **THEN** a resposta é 422, `Content-Type: application/problem+json`, com o campo `nome` listado

#### Scenario: Restrição em parâmetro de método
- **WHEN** um `@RequestParam @Min(1)` recebe `0`
- **THEN** a resposta é 422 com Problem Details

### Requirement: Erro de sintaxe responde 400
Aplicações geradas pelo catálogo SHALL responder **400** com Problem Details quando a requisição não pode ser
lida: corpo JSON malformado (`HttpMessageNotReadableException` sem causa de limite de corpo), header obrigatório
ausente (`MissingRequestHeaderException`) e tipo incompatível (`MethodArgumentTypeMismatchException`). Corpo
acima do limite continua respondendo 413.

#### Scenario: JSON malformado
- **WHEN** `POST` recebe `{"nome": `
- **THEN** a resposta é 400 com Problem Details

#### Scenario: Corpo acima do limite
- **WHEN** o corpo excede o limite configurado e a leitura falha no meio do JSON
- **THEN** a resposta continua 413

### Requirement: Regra de negócio e erro técnico mantidos
`BusinessException` SHALL continuar respondendo 422 e `ApplicationException` 500 sem vazar a causa. A distinção
entre validação de campo e regra de negócio, ambas 422, MUST ser carregada pelo corpo (lista de campos × código
de erro de negócio).

#### Scenario: Regra de negócio
- **WHEN** o use case lança `BusinessException`
- **THEN** a resposta é 422 com o código de erro de negócio e sem lista de campos

### Requirement: Catálogo coerente sobre o contrato de erro
O catálogo SHALL descrever um único mapeamento (422 para validação de campo e negócio, 400 para sintaxe, 500
técnico) em `revisao-de-codigo-java`, `api-rest-design`, `criar-aplicacao-java`, `arquitetura-limpa-java` e nos
evals dessas skills. Os arquivos do catálogo MUST NOT afirmar que falha de Bean Validation responde 400.

#### Scenario: Busca por contradição
- **WHEN** se busca nas skills e evals por Bean Validation/`@Valid` associado a 400
- **THEN** não há ocorrência; a regra `ERR-HTTP-01` é a única definição do mapeamento


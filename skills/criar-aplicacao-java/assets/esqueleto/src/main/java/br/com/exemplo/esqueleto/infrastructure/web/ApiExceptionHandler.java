package br.com.exemplo.esqueleto.infrastructure.web;

import br.com.exemplo.esqueleto.domain.exception.ApplicationException;
import br.com.exemplo.esqueleto.domain.exception.BusinessException;
import jakarta.validation.ConstraintViolationException;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Ponto central de erro HTTP (RFC 9457 Problem Details), regra ERR-HTTP-01 do catálogo:
 * <ul>
 *   <li>422 para validação de campo ({@code @Valid}, restrição em parâmetro, {@link ConstraintViolationException}),
 *       com a lista {@code campos} no corpo;</li>
 *   <li>422 para regra de negócio ({@link BusinessException}), sem lista de campos;</li>
 *   <li>400 para sintaxe (JSON ilegível, header ausente, tipo incompatível) — default herdado de
 *       {@link ResponseEntityExceptionHandler}; 413 para corpo acima do limite;</li>
 *   <li>500 para falha técnica, sem vazar a causa.</li>
 * </ul>
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    /** Campo inválido no corpo de erro: nome do campo/parâmetro e a mensagem da restrição. */
    public record CampoInvalido(String campo, String mensagem) {}

    private static final String DETALHE_VALIDACAO = "Requisição com campos inválidos";

    @ExceptionHandler(BusinessException.class)
    public ProblemDetail negocio(BusinessException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, erro.getMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail violacao(ConstraintViolationException erro) {
        var campos = erro.getConstraintViolations().stream()
                .map(v -> new CampoInvalido(v.getPropertyPath().toString(), v.getMessage()))
                .toList();
        return validacao(campos);
    }

    /** {@code @Valid} no corpo: Bean Validation falhou num JSON bem formado → 422 (o default herdado seria 400). */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException erro,
            HttpHeaders headers, HttpStatusCode status, WebRequest requisicao) {
        var campos = erro.getBindingResult().getFieldErrors().stream()
                .map(f -> new CampoInvalido(f.getField(), f.getDefaultMessage()))
                .toList();
        return handleExceptionInternal(erro, validacao(campos), headers, HttpStatus.UNPROCESSABLE_CONTENT, requisicao);
    }

    /**
     * Restrição em parâmetro de método do controller (ex.: {@code @RequestParam @Min(1)}) → 422. Violação no valor de
     * retorno é falha do servidor: mantém o default herdado (500).
     */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException erro,
            HttpHeaders headers, HttpStatusCode status, WebRequest requisicao) {
        if (erro.isForReturnValue()) {
            return super.handleHandlerMethodValidationException(erro, headers, status, requisicao);
        }
        var campos = erro.getParameterValidationResults().stream()
                .flatMap(resultado -> resultado.getResolvableErrors().stream()
                        .map(e -> new CampoInvalido(resultado.getMethodParameter().getParameterName(),
                                e.getDefaultMessage())))
                .toList();
        return handleExceptionInternal(erro, validacao(campos), headers, HttpStatus.UNPROCESSABLE_CONTENT, requisicao);
    }

    private static ProblemDetail validacao(List<CampoInvalido> campos) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, DETALHE_VALIDACAO);
        // ordem estável no corpo: facilita comparação em teste e leitura pelo cliente
        var porCampo = Comparator.comparing(CampoInvalido::campo, Comparator.nullsLast(Comparator.<String>naturalOrder()));
        problema.setProperty("campos", campos.stream().sorted(porCampo).toList());
        return problema;
    }

    @ExceptionHandler(CorpoExcedidoException.class)
    public ProblemDetail corpoExcedido(CorpoExcedidoException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONTENT_TOO_LARGE, erro.getMessage());
    }

    /**
     * O limite pode estourar no meio de um valor JSON; o Jackson embrulha a exceção da leitura e o Spring a entrega
     * como corpo ilegível (400). Se a causa for o limite do corpo, a resposta correta é 413.
     */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException erro,
            HttpHeaders headers, HttpStatusCode status, WebRequest requisicao) {
        for (Throwable causa = erro.getCause(); causa != null; causa = causa.getCause()) {
            if (causa instanceof CorpoExcedidoException excedido) {
                return handleExceptionInternal(erro, corpoExcedido(excedido), headers, HttpStatus.CONTENT_TOO_LARGE,
                        requisicao);
            }
        }
        return super.handleHttpMessageNotReadable(erro, headers, status, requisicao);
    }

    @ExceptionHandler(ApplicationException.class)
    public ProblemDetail aplicacao(ApplicationException erro) {
        // detalhe genérico de propósito: a causa vai para o log, nunca para o cliente
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno");
    }
}

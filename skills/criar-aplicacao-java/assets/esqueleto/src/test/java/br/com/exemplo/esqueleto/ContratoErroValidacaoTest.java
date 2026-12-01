package br.com.exemplo.esqueleto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.exemplo.esqueleto.domain.exception.BusinessException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Contrato de erro da regra ERR-HTTP-01: 422 para validação de campo (com a lista de campos) e para regra de
 * negócio (sem lista de campos); 400 para sintaxe (JSON ilegível, header ausente, tipo incompatível).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(ContratoErroValidacaoTest.ContratoController.class)
class ContratoErroValidacaoTest {

    record CriarItemRequest(@NotBlank String nome) {}

    record Item(@NotBlank String nome) {}

    /** Endpoints de teste: o esqueleto não tem POST de negócio. */
    @RestController
    static class ContratoController {
        @PostMapping("/itens")
        String criar(@Valid @RequestBody CriarItemRequest request) {
            return request.nome();
        }

        @GetMapping("/itens")
        String listar(@RequestParam @Min(1) int pagina) {
            return "pagina " + pagina;
        }

        @GetMapping("/itens/protegido")
        String protegido(@RequestHeader("X-Tenant") String tenant) {
            return tenant;
        }

        @GetMapping("/itens/negocio")
        String negocio() {
            throw new BusinessException("estoque insuficiente");
        }

        /** Valor de retorno inválido é falha do servidor, não do cliente. */
        @GetMapping("/itens/retorno")
        @NotBlank
        String retorno() {
            return "";
        }

        /** Simula validação de método na camada de serviço (@Validated), que lança ConstraintViolationException. */
        @GetMapping("/itens/servico")
        String servico() {
            try (var fabrica = Validation.buildDefaultValidatorFactory()) {
                var violacoes = fabrica.getValidator().validate(new Item(""));
                throw new ConstraintViolationException(violacoes);
            }
        }
    }

    @LocalServerPort
    int porta;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> enviar(HttpRequest.Builder requisicao) throws Exception {
        return http.send(requisicao.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder em(String caminho) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho));
    }

    private HttpResponse<String> postarJson(String corpo) throws Exception {
        return enviar(em("/itens").header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpo)));
    }

    private static void assertProblemDetails(HttpResponse<String> resposta) {
        assertTrue(resposta.headers().firstValue("Content-Type").orElse("").startsWith("application/problem+json"),
                () -> "Content-Type: " + resposta.headers().firstValue("Content-Type"));
    }

    @Test
    @DisplayName("campo obrigatório ausente no JSON válido responde 422 com o campo listado")
    void campoInvalidoNoCorpo() throws Exception {
        var resposta = postarJson("{\"nome\":\"\"}");
        assertEquals(422, resposta.statusCode(), resposta::body);
        assertProblemDetails(resposta);
        assertTrue(resposta.body().contains("\"campos\""), resposta::body);
        assertTrue(resposta.body().contains("\"nome\""), resposta::body);
    }

    @Test
    @DisplayName("restrição em parâmetro de método violada responde 422")
    void parametroInvalido() throws Exception {
        var resposta = enviar(em("/itens?pagina=0").GET());
        assertEquals(422, resposta.statusCode(), resposta::body);
        assertProblemDetails(resposta);
        assertTrue(resposta.body().contains("\"campos\""), resposta::body);
    }

    @Test
    @DisplayName("ConstraintViolationException da camada de serviço responde 422")
    void violacaoNoServico() throws Exception {
        var resposta = enviar(em("/itens/servico").GET());
        assertEquals(422, resposta.statusCode(), resposta::body);
        assertProblemDetails(resposta);
        assertTrue(resposta.body().contains("\"campos\""), resposta::body);
    }

    @Test
    @DisplayName("valor de retorno inválido responde 500 sem lista de campos (erro do servidor)")
    void retornoInvalido() throws Exception {
        var resposta = enviar(em("/itens/retorno").GET());
        assertEquals(500, resposta.statusCode(), resposta::body);
        assertFalse(resposta.body().contains("\"campos\""), resposta::body);
    }

    @Test
    @DisplayName("JSON malformado responde 400")
    void jsonMalformado() throws Exception {
        var resposta = postarJson("{\"nome\": ");
        assertEquals(400, resposta.statusCode(), resposta::body);
        assertProblemDetails(resposta);
    }

    @Test
    @DisplayName("header obrigatório ausente responde 400")
    void headerAusente() throws Exception {
        var resposta = enviar(em("/itens/protegido").GET());
        assertEquals(400, resposta.statusCode(), resposta::body);
        assertProblemDetails(resposta);
    }

    @Test
    @DisplayName("tipo incompatível em parâmetro responde 400")
    void tipoIncompativel() throws Exception {
        var resposta = enviar(em("/itens?pagina=abc").GET());
        assertEquals(400, resposta.statusCode(), resposta::body);
        assertProblemDetails(resposta);
    }

    @Test
    @DisplayName("BusinessException responde 422 sem lista de campos")
    void regraDeNegocio() throws Exception {
        var resposta = enviar(em("/itens/negocio").GET());
        assertEquals(422, resposta.statusCode(), resposta::body);
        assertProblemDetails(resposta);
        assertTrue(resposta.body().contains("estoque insuficiente"), resposta::body);
        assertFalse(resposta.body().contains("\"campos\""), resposta::body);
    }
}

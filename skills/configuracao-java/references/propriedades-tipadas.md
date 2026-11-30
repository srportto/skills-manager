# Propriedades tipadas e validadas

Leia este arquivo ao agrupar configuração da aplicação em `@ConfigurationProperties`, validar no startup ou
substituir `@Value` espalhado. Regra: `CFG-PRP-01`.

## Por que

`@Value("${app.limite}")` em dez classes é a "Configuração dispersa" listada em
[refatoracoes-fowler](../../qualidade-codigo-java/references/refatoracoes-fowler.md): sem tipo, sem validação e
sem um lugar para ver o contrato de configuração. Um record validado concentra tudo e **faz o startup falhar**
quando o valor é inválido.

## Padrão

```java
// Propriedades da aplicação: imutáveis (record) e validadas no startup
@Validated
@ConfigurationProperties(prefix = "app.pagamentos")
public record PagamentosProperties(
        @NotBlank String urlBase,
        @Positive int limiteConcorrencia,
        @NotNull @DurationUnit(ChronoUnit.MILLIS) Duration timeout,
        @Valid Retry retry) {

    public record Retry(@Min(1) @Max(5) int tentativas, @NotNull Duration espera) {}
}
```

```java
// Registro: varre os records anotados do pacote
@SpringBootApplication
@ConfigurationPropertiesScan
public class Aplicacao { }
```

```yaml
app:
  pagamentos:
    url-base: ${PAGAMENTOS_URL}      # varia por ambiente: sem default
    limite-concorrencia: 50          # igual em todos os ambientes: literal
    timeout: 2s
    retry:
      tentativas: 3
      espera: 200ms
```

Restrições úteis: `@NotBlank`, `@NotNull`, `@Positive`, `@Min`/`@Max`, `@DurationUnit`, `@Valid` em record
aninhado. Valor ausente ou inválido derruba o startup com mensagem do binder.

## Troca de `@Value` disperso

```java
// Antes: @Value espalhado, sem validação
@Value("${app.pagamentos.limite-concorrencia}") private int limite;
```

```java
// Depois: injeção por construtor do record validado
public ClientePagamentos(PagamentosProperties props) { this.limite = props.limiteConcorrencia(); }
```

## Não é violação

Propriedade única do framework lida uma vez numa `@Configuration` (ex.: `@Value("${spring.application.name}")`
para um nome de métrica) não exige record.

## Prova

Teste de contexto (`ApplicationContextRunner`) com valor inválido (`limite-concorrencia: 0`) deve falhar com
`BindValidationException`; com o valor correto, o bean sobe.

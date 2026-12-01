# Caso CFGS-04 — Execução 2

**Prompt literal:** “Tenho @Value("${app.timeout}") em oito classes e às vezes o valor chega 0. Como organizo?”

**Agent:** sessão principal (skill `configuracao-java`)

**Sessão independente:** 2 (Sonnet)

**Nota:** 2

## Arquivos lidos

- `skills/configuracao-java/SKILL.md`
- `skills/configuracao-java/references/propriedades-tipadas.md`

## Saída bruta

Agrupe em um `@ConfigurationProperties` **record com `@Validated`** (`CFG-PRP-01`). `@Value` espalhado não tem tipo nem validação: `@Value("${app.timeout}") int` aceita `0` e negativos, e o contrato de configuração fica disperso.

```java
// Propriedades da aplicação: imutáveis (record) e validadas no startup
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotNull @DurationUnit(ChronoUnit.MILLIS) Duration timeout) {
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
  timeout: 2s     # igual em todos os ambientes: literal; se variar, ${APP_TIMEOUT} sem default
```

Nas oito classes, troque o `@Value` por injeção por construtor do record (`this.timeout = props.timeout();`). Se um valor `0` não fizer sentido, acrescente uma restrição de Bean Validation (por exemplo `@Positive` num campo numérico) para o startup falhar em vez de chegar `0` em runtime. Para vários grupos use `@Valid` em records aninhados.

**Prova:** teste de contexto com `ApplicationContextRunner` e valor inválido deve falhar com `BindValidationException`; com valor correto, o bean sobe.

Exceção: propriedade única do framework lida uma vez numa `@Configuration` (como `spring.application.name`) não exige record.

# Caso CFGS-04 — Execução 1

**Prompt literal:** “Tenho @Value(\"${app.timeout}\") em oito classes e às vezes o valor chega 0. Como organizo?”

**Agent:** sessão principal (skill `configuracao-java`)

**Sessão independente:** 1 (Sonnet)

**Nota:** 2

## Arquivos lidos

- skills/configuracao-java/SKILL.md
- skills/configuracao-java/references/propriedades-tipadas.md

## Saída bruta

Agrupe a configuração em um `@ConfigurationProperties` imutável (record) com `@Validated` (`CFG-PRP-01`). `@Value` espalhado é a "Configuração dispersa": sem tipo, sem validação e sem um lugar único que mostre o contrato. Pior, `@Value("${app.timeout}") int` aceita `0` e negativos, que é provavelmente o que você está vendo.

**1. Record validado**

```java
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotNull @DurationUnit(ChronoUnit.MILLIS) Duration timeout) {
}
```

Se houver outras propriedades relacionadas, coloque-as no mesmo record (ou em records aninhados com `@Valid`). Use `Duration` em vez de `int` para o timeout, e restrições como `@Positive`, `@Min`/`@Max` onde fizer sentido.

**2. Registro**

```java
@SpringBootApplication
@ConfigurationPropertiesScan
public class Aplicacao { }
```

**3. yml**

```yaml
app:
  timeout: 2s            # igual em todos os ambientes: literal
```

Se o valor variar por ambiente, use placeholder sem default (`${APP_TIMEOUT}`) no base.

**4. Troque os oito `@Value` por injeção via construtor**

```java
public ClienteX(AppProperties props) { this.timeout = props.timeout(); }
```

**Resultado:** valor ausente ou inválido (por exemplo `0`) derruba o startup com mensagem do binder, em vez de chegar `0` em runtime.

**Prova:** teste com `ApplicationContextRunner` usando valor inválido deve falhar com `BindValidationException`. Com o valor correto, o bean sobe.

**Exceção:** uma propriedade única do framework lida uma vez numa `@Configuration`, como `@Value("${spring.application.name}")`, não exige record.

# Checklist 1 — Correção (null-safety, exceções, recursos)

Leia este arquivo ao revisar tratamento de `Optional`, exceções (causa e contexto) e fechamento de recursos. Itens deste grupo costumam ser **Crítico** quando causam bug real ou vazamento; o "como aplicar" detalhado está em [excecoes](../../qualidade-codigo-java/references/excecoes.md) e [imutabilidade, Optional e streams](../../qualidade-codigo-java/references/imutabilidade-optional-streams.md).

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md).

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `QCJ-OPT-01` | `Optional` é consumido com `orElse`/`orElseThrow`/`map`, nunca com `get()` sem checagem | DEVE | Crítico | não | `.get()` sobre `Optional` sem `isPresent()`/`isEmpty()` no mesmo fluxo | `get()` de `Map`/`List`; `get()` logo após `isPresent()` | Teste do caminho de ausência (ex.: busca por id inexistente) |
| `ERR-CAU-01` | Exceção relançada preserva a causa e diz o que estava sendo feito, com id da operação | DEVE | Crítico | não | `catch (X e)` que lança `new ...(e.getMessage())` ou sem passar `e`; mensagem sem identificador | Exceção de negócio nova sem causa técnica (regra violada, não falha capturada) | Teste que verifica `getCause()` da exceção relançada |
| `QCJ-REC-01` | Recurso `AutoCloseable` aberto no método é fechado com try-with-resources | DEVE | Crítico | não | `new FileInputStream`/`getConnection()`/`openStream()` fora de `try (...)`; `close()` manual | Recurso gerenciado pelo container (bean, `JdbcTemplate`, cliente injetado) | Teste em que a operação lança e o recurso é verificado fechado |
| `QCJ-SWT-01` | `switch` sobre `sealed` ou `enum` do próprio domínio é exaustivo, sem `default` — o compilador acusa o tipo novo | DEVERIA | Importante | sim | `default ->` ou `default:` em `switch` cujo seletor é interface `sealed` ou `enum` do projeto | `switch` sobre `String`, `int` ou enum de biblioteca externa (domínio aberto) | `PagamentoTest` (compilação em memória do erro de exaustividade) |
| `QCJ-IMU-02` | Record com componente mutável (`List`, `Map`, `Set`, array, `Date`) faz cópia defensiva no construtor compacto | DEVERIA | Importante | sim | `record X(List<...> itens)` sem `List.copyOf`/`Map.copyOf`/`clone()` no construtor compacto | Componente já imutável (`String`, `BigDecimal`, `Instant`, outro record) | Teste que altera a coleção original e confirma o record inalterado |
| `QCJ-PRV-01` | Usar feature preview do JDK (ex.: padrão primitivo em `switch`, JEP 507) em código de produção | NÃO DEVERIA | Importante | não | `--enable-preview` em `maven-compiler-plugin`/`surefire`/`Dockerfile`; `case int`/`case long` em `switch` | Feature final no Java 25 (records, `sealed`, pattern matching de record, `ScopedValue`) | `mvn -f examples/java/pom.xml verify` sem `--enable-preview` |
| `QCJ-ENT-01` | Classe `@SpringBootApplication` mantém `public static void main(String[] args)` | DEVE | Crítico | não | `@SpringBootApplication` com `void main()` de instância ou sem `String[] args` | Programa utilitário fora do Spring Boot (script, ferramenta de linha de comando) | `mvn package` gera jar executável e `java -jar` sobe a aplicação |
| `ERR-EXC-01` | Erro de domínio é exceção específica e não checada (`*NaoEncontradoException`, `BusinessException`); `orElseThrow` recebe a exceção | DEVERIA | Importante | sim | `throw new RuntimeException(` ou `throws Exception` em `domain`/`application`; `.orElseThrow()` sem argumento | Exceção técnica relançada no adapter com causa (`ERR-CAU-01`); `IllegalArgumentException` em guarda de construtor | Teste do handler mapeando a exceção para o status (`ContratoErroValidacaoTest`) |
| `ERR-CAT-01` | `catch (Exception)` ou `catch (Throwable)` fora do ponto central de erro | NÃO DEVERIA | Importante; Crítico se engole a falha (sem relançar nem registrar e segue como sucesso) | não | `catch (Exception`/`catch (Throwable` em use case, adapter ou listener; `catch` vazio | `@RestControllerAdvice`, error handler central de mensageria, `main`/bootstrap que registra e encerra | Teste que injeta a falha e verifica que ela chega ao handler central |

### 1. Correção

**Null-safety (`QCJ-OPT-01`)** — métodos `find*` retornam `Optional`; nunca chame `Optional.get()` sem verificar
presença:

**[❌ Código Não Aderente]:**
```java
// Optional.get() sem verificar presenca, risco de NoSuchElementException
public Produto buscarPorId(Long id) {
    Optional<Produto> produto = produtoRepository.findById(id);
    return produto.get();
}
```

**[🚨 Violação e Explicação]:** `Optional.get()` lança `NoSuchElementException` quando o valor
está ausente; sem `.orElse`/`.orElseThrow`/`.isPresent()`, a borda não tem como reagir.

**[✅ Exemplo de Refatoração]:**
```java
// metodos find* retornam Optional; a borda decide o que fazer na ausencia
public Produto buscarPorId(Long id) {
    return produtoRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Produto nao encontrado: " + id));
}
```

**Exceções com contexto (`ERR-CAU-01`)** — preserve a causa original e diga o que estava sendo feito:

**[❌ Código Não Aderente]:**
```java
// perde a causa original (e) e nao diz o que estava sendo feito
try {
    integracaoClient.enviar(pedido);
} catch (IOException e) {
    throw new RuntimeException(e.getMessage());
}
```

**[🚨 Violação e Explicação]:** perde a `Throwable cause` (stack trace original) e produz
mensagem genérica sem contexto da operação — investigação quase impossível depois.

**[✅ Exemplo de Refatoração]:**
```java
// preserva a causa (e) e adiciona contexto do que falhou
try {
    integracaoClient.enviar(pedido);
} catch (IOException e) {
    throw new ApplicationException("Falha ao enviar pedido " + pedido.id() + " para integracao", e);
}
```

**Recursos com try-with-resources (`QCJ-REC-01`)** — `close()` manual não executa se o código anterior lançar:

**[❌ Código Não Aderente]:**
```java
// close() nao executa se ler() lancar excecao, vazando o recurso
InputStream in = new FileInputStream(arquivo);
String conteudo = ler(in);
in.close();
```

**[🚨 Violação e Explicação]:** se `ler(in)` lançar, `in.close()` na linha seguinte nunca é
chamado; o recurso vaza até o GC rodar (pode ser tarde para conexões/socket/arquivo).

**[✅ Exemplo de Refatoração]:**
```java
// try-with-resources garante o fechamento mesmo em caso de excecao
try (InputStream in = new FileInputStream(arquivo)) {
    return ler(in);
}
```

### 1.1. Linguagem e exceções (fase 1)

- **`switch` exaustivo (`QCJ-SWT-01`)** — `default` sobre tipo `sealed` esconde o tipo novo; detalhe em
  [sealed-e-switch](../../java-moderno/references/sealed-e-switch.md).
- **Cópia defensiva em record (`QCJ-IMU-02`)** — record é imutável só de forma rasa; ver
  [records](../../java-moderno/references/records.md).
- **Preview e entrypoint (`QCJ-PRV-01`, `QCJ-ENT-01`)** — gotchas de [java-moderno](../../java-moderno/SKILL.md) e
  [migracao-por-versao](../../java-moderno/references/migracao-por-versao.md): `void main()` do JDK 25 quebra o
  `repackage` do Spring Boot.
- **Exceção específica e `catch` amplo (`ERR-EXC-01`, `ERR-CAT-01`)** — ver
  [excecoes](../../qualidade-codigo-java/references/excecoes.md). O `catch` amplo é legítimo só no ponto central;
  fora dele, se a falha some e o fluxo segue como sucesso, o achado sobe para Crítico.

## Exemplo executável

Resultado tipado que obriga o consumidor a tratar o caso "desconhecido" (timeout) em vez de engolir a falha:
[ResultadoCobranca](../../../examples/java/linguagem/src/main/java/br/com/srportto/exemplos/ResultadoCobranca.java), provado por [ResultadoCobrancaTest](../../../examples/java/linguagem/src/test/java/br/com/srportto/exemplos/ResultadoCobrancaTest.java).

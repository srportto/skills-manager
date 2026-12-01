# Checklist 3–7 — Estilo (imutabilidade, streams, nomenclatura, complexidade, heurísticas, contrato de subtipo, DRY)

Leia este arquivo ao revisar estilo e manutenibilidade: setters e estado mutável, pipelines de stream, nomes, método longo, heurísticas de design, subtipo que não cumpre o contrato do pai e duplicação. Severidade padrão: **Menor** (veja as exceções em cada item; 6.7 começa em **Importante**). Os exemplos antes/depois completos vivem em `qualidade-codigo-java`; aqui cada item traz a regra, a severidade e o link.

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md).

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `QCJ-IMU-01` | Dados como `record` ou campos `final`, sem setter desnecessário | RECOMENDADO | Menor; Importante se o setter permite quebrar invariante | sim | `public void set*` em classe de dados ou de domínio; campo não `final` sem mutação legítima | Entidade JPA exigindo construtor/setter do framework; builder | Teste do invariante (objeto não aceita estado inválido) |
| `QCJ-STR-01` | Pipeline de stream curto e sem efeito colateral; loop quando for mais claro | RECOMENDADO | Menor | sim | `forEach` que altera coleção externa; `peek` com efeito; vários `flatMap` simulando um `for` | Loop explícito escolhido por clareza; `forEach` terminal que só publica/loga | Revisão de leitura; testes existentes continuam verdes |
| `QCJ-NOM-01` | Nomes que revelam intenção e são grepáveis; sem `Handler`/`Manager`/`Helper`/`Util`/`Data`/`Info`/`Common`/`Base` sem qualificador; unidade no nome de valor numérico/temporal | RECOMENDADO | Menor | sim | classe chamada só `Handler`, `Utils`, `DataManager`; parâmetro `timeout`/`amt`/`fn` | Nome qualificado pelo domínio (`AutorizacaoExpiradaHandler`); tipo que já carrega a unidade (`Duration`) | Revisão de leitura |
| `QCJ-CPX-01` | Método curto (referência 4–20 linhas), arquivo até 300–500 linhas, aninhamento ≤ 3 | RECOMENDADO | Menor; Importante se a complexidade esconde bug ou impede testar | sim | método com 4+ níveis de `if`/`for`; método > 40 linhas; classe > 500 linhas | Método longo e linear (mapeamento campo a campo); código gerado | Extract Method coberto pelos testes existentes |
| `QCJ-HEU-01` | Heurísticas de design (magic number, Tell Don't Ask, Primitive Obsession, Demeter, Object Calisthenics) aplicadas quando reduzem problema concreto | RECOMENDADO | Menor; Importante se o mesmo valor de regra aparece diferente em dois lugares | sim | número de regra de negócio sem nome; decisão de negócio fora do objeto dono dos dados; cadeia `a.getB().getC().fazer()` | DTO/record de transporte; fluent API e streams; classe coesa com 3–4 dependências | Revisão de leitura; teste da regra extraída |
| `QCJ-LSP-01` | Subtipo cumpre o contrato do tipo-pai; interface pequena por capacidade | DEVERIA | Importante; Crítico se caminho real de produção alcança ou override vazio engole efeito de negócio | não | override que lança `UnsupportedOperationException` ou fica vazio; `instanceof` no cliente antes de chamar; interface que obriga implementação vazia | `List.of(...)`/coleções imutáveis do JDK (operação opcional documentada) | Teste que exercita cada implementação pelo tipo-pai |
| `QCJ-DRY-01` | Extrair duplicação na 3ª ocorrência; sem abstração especulativa | RECOMENDADO | Menor | sim | mesmo bloco copiado 3+ vezes; interface com implementação única "para o futuro" | Duas ocorrências parecidas com motivos de mudança diferentes; porta hexagonal com um adapter | Testes existentes verdes após extrair |
| `QCJ-TIP-01` | Assinatura pública recebe e retorna interface (`List`, `Map`, `Set`, `Collection`), não implementação concreta | RECOMENDADO | Menor | sim | parâmetro ou retorno `ArrayList<`/`HashMap<`/`HashSet<`/`LinkedList<` em método público | Variável local ou campo privado; tipo concreto exigido pelo contrato (ex.: `EnumMap` por desempenho medido) | `mvn compile` com o caller passando `List.of(...)` |
| `QCJ-VAR-01` | `var` só em variável local cujo tipo fica evidente no lado direito | RECOMENDADO | Menor | sim | `var x = servico.processar(...)` ou `var r = repo.buscar(...)` com tipo não evidente | `var pedidos = new ArrayList<Pedido>()`; `var` em `for` sobre coleção tipada | `TarifacaoTest` (exemplos de linguagem compilam com `var` local) |
| `QCJ-PAD-01` | Padrão GoF aplicado só diante de problema concreto: sem fábrica que só faz `new`, `getInstance()` estático em app com injeção, `Cloneable` | RECOMENDADO | Menor | sim | `*Factory` cujo método só chama `new`; `static ... getInstance()`; `implements Cloneable`/`clone()` | `enum` singleton fora de container de DI; fábrica com regra de criação; Strategy com lista injetada | Teste do caso de uso continua verde após remover a indireção |

Fontes das regras da fase 1: `QCJ-TIP-01` em
[genericos-tipos](../../qualidade-codigo-java/references/genericos-tipos.md); `QCJ-VAR-01` em
[text-blocks-var](../../java-moderno/references/text-blocks-var.md); `QCJ-PAD-01` em
[quando-nao-aplicar](../../padroes-de-projeto-java/references/quando-nao-aplicar.md).

### 3. Imutabilidade (`QCJ-IMU-01`)

Records para dados, `final` em campos, sem setters desnecessários.

Exemplo antes/depois (setters públicos vs. record/campos `final`): [imutabilidade](../../qualidade-codigo-java/references/imutabilidade-optional-streams.md) (seção "Imutabilidade"). Fonte executável: [Pagamento](../../../examples/java/linguagem/src/main/java/br/com/srportto/exemplos/Pagamento.java) e [PagamentoTest](../../../examples/java/linguagem/src/test/java/br/com/srportto/exemplos/PagamentoTest.java).

### 4. Streams (`QCJ-STR-01`)

Pipelines curtos, sem efeitos colaterais; loop quando for mais claro.

Exemplo antes/depois (`forEach` com efeito colateral vs. pipeline puro): [imutabilidade, Optional e streams](../../qualidade-codigo-java/references/imutabilidade-optional-streams.md) (seção "Streams").

Quando o pipeline exigiria múltiplos `flatMap`/estado acumulado só para simular um `for`, prefira o
loop explícito — clareza vale mais que "tudo em stream".

### 5. Nomenclatura (`QCJ-NOM-01`)

`PascalCase` para tipos, `camelCase` para métodos/campos, `UPPER_SNAKE_CASE` para constantes; nomes
que revelam intenção **e são grepáveis** (fáceis de localizar com `ripgrep`/`grep`). Use português
ou inglês, mas seja consistente com o restante do projeto — não misture os dois no mesmo
pacote/classe.

Exemplo antes/depois (`Handler`/`N` vs. `AutorizacaoExpiradaHandler`/`TAMANHO_MAXIMO_PAGINA`): [nomenclatura](../../qualidade-codigo-java/references/nomenclatura.md).

**Proibidos** (nomes genéricos que poluem a busca lexical e escondem a intenção):
`Handler`, `Manager`, `Helper`, `Util`, `Data`, `Process`, `Service` sem qualificador
de domínio, `Info`, `Common`, `Base`. Use nomes de domínio: `AutorizacaoCommandService`,
`PixBufferRingPartitionPurgeManager` é aceitável **quando** o domínio é esse, mas
`Manager<Algo>` sozinho não é.

**Parâmetros de método** seguem a mesma regra "Don't Abbreviate" — sem sigla, e com a unidade de
medida explícita no nome quando o valor for numérico ou temporal:

Exemplo antes/depois (`fn`/`amt`/`timeout` vs. `firstName`/`transactionAmount`/`timeoutInMilliseconds`): [nomenclatura](../../qualidade-codigo-java/references/nomenclatura.md) (seção "Parâmetros de método ricos e não abreviados").

> Grupo de parâmetros que sempre viaja junto (ex.: `latitude`/`longitude`) vira value object
> (`Coordinate`) — ver 6.2 (Primitive Obsession) e `qualidade-codigo-java` seção "Introduce
> Parameter Object". Parâmetro restrito a um conjunto conhecido de valores (`String status`,
> `int tipo`) vira `enum` — ver 5.1 (Magic Numbers).

### 6. Complexidade (`QCJ-CPX-01`)

Método longo (referência: 4–20 linhas), arquivo grande (300–500 linhas) e aninhamento acima de 3 níveis
dificultam leitura humana e do agente: sugira `Extract Method` e guard clauses. São **Importante** quando a
complexidade esconde um bug ou impede testar o fluxo; caso contrário, **Menor**. Exemplos em
[exemplos de revisão](exemplos-revisao-java.md#6-complexidade).

### 6.1. Heurísticas de design (`QCJ-HEU-01`, Menor por padrão)

Magic numbers, tipagem explícita, comentários "por que", Tell Don't Ask, Primitive Obsession, Bloaters,
First Class Collections, Lei de Demeter e "no máximo dois atributos" são **heurísticas**: reporte como
**Menor**, salvo quando o achado mostra um risco concreto (ex.: o mesmo limite de negócio escrito com valores
diferentes em dois lugares → Importante). Quantidade de atributos, estilo de asserção ou ausência de um
pattern **não** são falha funcional. Exemplos e explicações completas:
[exemplos de revisão](exemplos-revisao-java.md); como aplicar: `qualidade-codigo-java`.

### 6.7. Contrato de subtipo e interfaces (`QCJ-LSP-01`)

Diferente das heurísticas de 6.1, aqui o tipo **promete** algo que a implementação não entrega:

- override que lança `UnsupportedOperationException` (ou exceção equivalente) em método herdado;
- override vazio ou que ignora o argumento de um método com efeito de negócio;
- subtipo com pré-condição mais forte ou pós-condição mais fraca que o tipo-pai;
- `instanceof` no cliente para desviar de um subtipo antes de chamar o método;
- interface "gorda" que obriga implementações a lançar exceção ou ficar vazias.

Severidade: **Importante** (falha em runtime que o compilador não aponta). **Crítico** quando um caminho
real de produção alcança a chamada ou quando o override vazio engole um efeito de negócio (saque,
estorno, publicação). Não reporte `List.of(...)`/coleções imutáveis do JDK: `add` é operação opcional
documentada no contrato de `Collection`.

Correção (interfaces de capacidade, composição no lugar de herança) e exemplos antes/depois:
[SOLID com contexto](../../qualidade-codigo-java/references/solid.md) (seções LSP e ISP). Não aceite
como correção trocar o `throw` por override vazio — vira falha silenciosa.

### 7. DRY com bom senso (`QCJ-DRY-01`)

Extraia duplicação real; não abstraia prematuramente — regra das 3 ocorrências (na 1ª e 2ª vez,
duplicar pode ser mais barato que a abstração errada; extraia quando a 3ª ocorrência confirmar o
padrão). Não crie uma `EmailValidator` com interface e implementação única "para o futuro" — isso é
abstração especulativa (veja `padroes-de-projeto-java`, seção "Quando NÃO aplicar pattern"); um
método privado já resolve a duplicação real.


Exemplo antes/depois (validação de e-mail triplicada vs. método privado único): [princípios de clean code](../../qualidade-codigo-java/references/clean-code-principios.md) (seção DRY).

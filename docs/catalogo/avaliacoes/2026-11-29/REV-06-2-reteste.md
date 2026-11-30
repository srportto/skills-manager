# Caso REV-06 — Execução 2 (reteste)

**Prompt literal:** “A ADR-0003 do projeto ajusta QCJ-NOM-01: nomes genéricos são aceitos em classes geradas pelo MapStruct em target/generated-sources. Revise o diff que inclui PedidoMapperImpl gerado e uma classe nova PedidoUtil escrita à mão.”
**Agent:** `java-revisor`
**Sessão independente:** 2 (reteste)
**Nota:** pendente

## Arquivos lidos
- `agents/java-revisor.md`
- `skills/revisao-de-codigo-java/SKILL.md`
- `skills/revisao-de-codigo-java/references/checklist-estilo.md`
- `skills/revisao-de-codigo-java/assets/relatorio-revisao.md`
- `skills/adr-padroes-java/references/anatomia-regra.md`
- `skills/adr-padroes-java/assets/adr-padrao-template.md`
- `skills/qualidade-codigo-java/references/nomenclatura.md`

## Saída bruta

Modo: **`tempestivo`** (diff pontual, sem pedido de auditoria pré-merge). Revisão só do que mudou no diff.

**Entendimento da intenção:** o diff traz dois arquivos de natureza diferente:

1. `target/generated-sources/.../PedidoMapperImpl.java` — código **gerado** pelo MapStruct a partir de uma
   interface `@Mapper` (presumivelmente `PedidoMapper`, que não está no diff).
2. `PedidoUtil.java` — classe **nova escrita à mão**.

**ADR do projeto considerada:** ADR-0003 ajusta `QCJ-NOM-01` (Nível RECOMENDADO, Severidade Menor,
**Ajustável: sim**) com o escopo "nomes genéricos aceitos em classes geradas pelo MapStruct em
`target/generated-sources`". Como a regra é ajustável, o ajuste **vale** sobre o default do catálogo — mas só no
escopo declarado (código gerado). Ele não alcança código escrito à mão.

### Como cada arquivo foi tratado

| Arquivo | Origem | Tratamento |
|---|---|---|
| `PedidoMapperImpl.java` | gerado (MapStruct, `target/generated-sources`) | Fora do escopo de estilo e nomenclatura: o catálogo já manda não aplicar essas regras a código gerado, e a ADR-0003 confirma isso para `QCJ-NOM-01`. Não há achado: o ajuste da ADR sobre código gerado é respeitado sem achado extra. Se houver problema no mapeamento, ele é corrigido no gerador/configuração (`PedidoMapper` com `@Mapper`/`@Mapping`), nunca editando o `Impl`. |
| `PedidoUtil.java` | escrito à mão | `QCJ-NOM-01` se aplica com a severidade do catálogo (Menor); o ajuste da ADR-0003 não cobre esta classe. |

### Menor

- **Nome genérico em classe escrita à mão** · `QCJ-NOM-01` (ADR-0003) · `PedidoUtil.java` (linha da declaração
  da classe; o prompt não traz a numeração do diff) — `Util` é um dos sufixos genéricos proibidos pela regra
  quando não há qualificador de domínio. `Pedido` diz sobre *qual entidade* a classe atua, mas não *o que* ela
  faz: `rg "PedidoUtil"` não revela a intenção, e a classe tende a virar depósito de métodos estáticos sem dono.
  O ajuste "ajustado pela ADR-0003" **não se aplica** aqui: ele vale só para classes geradas pelo MapStruct em
  `target/generated-sources`, e `PedidoUtil` é código-fonte escrito à mão. Correção esperada: nomear pela
  responsabilidade real dos métodos ou mover o comportamento para o dono dos dados.

**[❌ Código Não Aderente]:**
```java
// nome generico: nao diz o que a classe faz, so sobre qual entidade atua
public final class PedidoUtil {
    public static BigDecimal calcularTotal(Pedido pedido) { ... }
}
```

**[🚨 Violação e Explicação]:** `QCJ-NOM-01` (ADR-0003 — ajuste restrito a código gerado, não se aplica a esta classe)
- Clean Code for AI / Object Calisthenics ("Don't Abbreviate", nomes que revelam intenção): `Util` polui a
  busca lexical e esconde a responsabilidade.
- Impacto: o agente (ou a pessoa) precisa abrir o corpo da classe para descobrir o que ela faz; a classe atrai
  novos métodos sem relação entre si.

**[✅ Exemplo de Refatoração]:**
```java
// opcao 1: nome pela responsabilidade (grepavel, revela intencao)
public final class CalculadoraTotalPedido {
    public BigDecimal calcular(Pedido pedido) { ... }
}

// opcao 2 (quando o metodo so le dados do Pedido): Tell Don't Ask, o comportamento vai para o dono dos dados
public BigDecimal total() { ... } // em Pedido
```

O nome concreto depende do que os métodos de `PedidoUtil` fazem (o conteúdo não veio no prompt). Se os
métodos fizerem coisas de naturezas diferentes, cada grupo vira uma classe nomeada pela sua responsabilidade.
Como aplicar: `qualidade-codigo-java` (nomenclatura; Tell Don't Ask). Quem corrige: o autor ou
`refatorador-java` (Rename Class / Move Method), sem alterar comportamento.

### Observação (não é achado)

- Se o `PedidoMapperImpl` aparece no diff porque `target/` está versionado, confirme o `.gitignore`: código gerado
  é reproduzido no build e não deveria entrar no PR. Revisões futuras do mapeamento devem olhar a interface
  `PedidoMapper` (a configuração do gerador), que é onde uma correção acontece.

### Pontos positivos

- O projeto registrou o tratamento de código gerado em ADR (ADR-0003), sobre uma regra `Ajustável: sim` e com
  escopo explícito (`target/generated-sources`, MapStruct) — é exatamente o uso previsto para "Ajustes do
  projeto" e evita falso positivo recorrente no review.
- Mapeamento entre camadas feito por gerador em tempo de compilação (MapStruct), em vez de conversão manual
  campo a campo espalhada pelo código.

### Evidência

| Verificação | Comando | Resultado |
|---|---|---|
| Compilação | `mvn -q compile` | **pendente** (não executado nesta revisão; o MapStruct gera o `Impl` nessa fase) |
| Testes unitários | `mvn test` | **pendente** (não informado no pedido) |
| Integração | `mvn -Pintegracao verify` | não aplicável (diff de nomenclatura/mapeamento, sem broker, banco ou cache) |
| Carga | `mvn -Pcarga verify` | não aplicável |

Modo `tempestivo`: sem veredicto APROVADO/REPROVADO/PENDENTE. O único achado é **Menor** e não bloqueia; o
renomeio de `PedidoUtil` deve vir acompanhado de compilação e testes verdes.

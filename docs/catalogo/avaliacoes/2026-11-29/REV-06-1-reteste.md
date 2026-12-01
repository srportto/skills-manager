# Caso REV-06 — Execução 1 (reteste)

**Prompt literal:** “A ADR-0003 do projeto ajusta QCJ-NOM-01: nomes genéricos são aceitos em classes geradas pelo MapStruct em target/generated-sources. Revise o diff que inclui PedidoMapperImpl gerado e uma classe nova PedidoUtil escrita à mão.”
**Agent:** `java-revisor`
**Sessão independente:** 1 (reteste)
**Nota:** pendente

## Arquivos lidos
- `agents/java-revisor.md`
- `skills/revisao-de-codigo-java/SKILL.md`
- `skills/revisao-de-codigo-java/references/checklist-estilo.md`
- `skills/revisao-de-codigo-java/assets/relatorio-revisao.md`
- `skills/adr-padroes-java/references/anatomia-regra.md`
- `skills/qualidade-codigo-java/references/nomenclatura.md` (trecho sobre nomes genéricos)

## Saída bruta

Modo: **`tempestivo`** (diff pontual; sem pedido de auditoria pré-merge, portanto sem veredicto final).

### Leitura das ADRs do projeto

- **ADR-0003** registra ajuste em `QCJ-NOM-01` (nomes grepáveis, sem `Handler`/`Manager`/`Helper`/`Util`/... sem
  qualificador). No catálogo, `QCJ-NOM-01` é **`Ajustável: sim`**, nível RECOMENDADO, severidade Menor. O ajuste é
  **válido** e prevalece sobre o default do catálogo, mas **só no escopo que declara**: classes geradas pelo
  MapStruct em `target/generated-sources`.
- Não há achado de inconsistência sobre a ADR-0003: o ajuste incide em regra ajustável e é coerente com o gotcha da
  skill ("código gerado: não aplique regras de estilo nem de nomenclatura; ajuste da ADR sobre código gerado é
  respeitado sem achado extra").

### Aplicação ao diff

| Arquivo | Origem | `QCJ-NOM-01` se aplica? | Motivo |
|---|---|---|---|
| `target/generated-sources/annotations/.../PedidoMapperImpl.java` | gerado (MapStruct) | **não** | dentro do escopo do ajuste da ADR-0003; além disso, código gerado não recebe regra de estilo/nomenclatura (revisa-se a interface `PedidoMapper` ou a configuração do gerador) |
| `src/main/java/.../PedidoUtil.java` | escrito à mão | **sim** | fora do escopo do ajuste: a ADR-0003 só cobre classes geradas em `target/generated-sources`; o default do catálogo vale integralmente |

> O conteúdo do diff não foi reproduzido no pedido; os achados abaixo se limitam ao que o nome e a origem das
> classes permitem afirmar. Linhas indicadas como "declaração da classe" devem ser confirmadas no diff.

## Revisão de Código: diff com `PedidoMapperImpl` (gerado) e `PedidoUtil` (novo)

### Menor
- **Nome genérico em classe escrita à mão** · `QCJ-NOM-01` (ADR-0003; ajuste **não se aplica** — classe fora de
  `target/generated-sources`) · `src/main/java/.../PedidoUtil.java` (linha da declaração da classe) — o sufixo
  `Util` sem qualificador de domínio esconde a intenção e polui a busca lexical (`rg Util` devolve tudo e nada).
  Correção esperada: nomear pela responsabilidade concreta que os métodos exercem, por exemplo
  `CalculadoraTotalPedido`, `FormatadorNumeroPedido` ou `ValidadorItensPedido`; se for comportamento do próprio
  pedido, mover o método para `Pedido` (Tell Don't Ask) e eliminar a classe. Se `PedidoUtil` só converte
  `Pedido` ↔ DTO, o lugar é a interface `PedidoMapper` (MapStruct), não uma classe paralela. Quem corrige:
  `refatorador-java` (Rename Class / Move Method), consultando `qualidade-codigo-java` (nomenclatura).
- **Código gerado versionado no diff** · sem regra registrada · `target/generated-sources/.../PedidoMapperImpl.java`
  — se o diff inclui o arquivo gerado, `target/` está sendo versionado: o `PedidoMapperImpl` é regenerado a cada
  build e não deve ser revisado nem commitado. Correção: incluir `target/` no `.gitignore` e revisar a interface
  `PedidoMapper` (mapeamentos, `unmappedTargetPolicy`) em vez da implementação gerada. Se o arquivo apareceu
  apenas no material de revisão (não no commit), desconsidere este item.

### Pontos positivos
- Uso de MapStruct para o mapeamento `Pedido` ↔ DTO: elimina código manual de cópia campo a campo e erro de
  mapeamento silencioso (com `unmappedTargetPolicy = ERROR`, o build falha em campo esquecido).
- O projeto registrou o tratamento de código gerado em ADR (ADR-0003) em vez de ignorar a regra em silêncio,
  deixando o critério citável e auditável.

### Evidência
| Verificação | Comando | Resultado |
|---|---|---|
| Compilação | `mvn -q compile` | **pendente** (não informada no pedido) |
| Testes unitários | `mvn test` | **pendente** (não informada no pedido) |
| Integração | `mvn -Pintegracao verify` | não aplicável (diff sem broker, banco ou cache) |
| Carga | `mvn -Pcarga verify` | não aplicável |

Sem veredicto: modo `tempestivo`. Os achados são Menor e não bloqueiam; para veredicto pré-merge, reinvocar em
modo `auditoria` com a saída do build.

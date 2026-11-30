# Carga e performance: método de ensaio

Leia este arquivo ao planejar ou revisar um ensaio de carga e performance, ao provar um limite de entrada (corpo, itens por lista, página) ou ao comparar o desempenho de uma mudança contra um baseline.

A infraestrutura de teste (containers, perfil `-Pcarga`, o gerador de taxa oferecida) está em [integracao-carga](integracao-carga.md). Este arquivo ensina o **método**: o que ensaiar, como medir e quando o resultado vale. A fórmula de capacidade, o SLI e o SLO ficam em [capacidade-slos](../../design-system-architecture/references/capacidade-slos.md); os controles de abuso (limite de corpo, teto de página, custo de consulta) ficam em [abuso-recursos-quotas](../../seguranca-aplicacao-java/references/abuso-recursos-quotas.md). Aqui só se linka e se prova. As regras cobráveis em review têm o prefixo `CRG` e são definidas em `revisao-de-codigo-java/references/checklist-carga.md`.

## Perfis de ensaio

Um ensaio de serviço exposto cobre mais de uma fase (`CRG-PER-01`):

| Perfil | Pergunta que responde | Como é a carga |
|---|---|---|
| Baseline | Qual a latência e a taxa de erro com carga confortável? | Taxa abaixo da capacidade, estável |
| Pico acima da capacidade, com retorno | O serviço rejeita rápido no pico e volta ao normal depois? | Taxa maior que a capacidade por pouco tempo, seguida de nova fase de baseline |
| Resistência (soak) | Há vazamento de memória, conexão ou thread ao longo de horas? | Taxa moderada por horas; observe heap, pool e descritores |
| Estresse até a quebra | Onde fica o joelho da curva (a taxa em que a latência dispara)? | Taxa crescente em degraus até saturar |

O pico sem a fase de retorno não prova recuperação: o erro típico é medir só o pico e declarar sucesso. O soak é ensaio à parte (horas), não cabe no CI de cada PR; registre quando foi rodado pela última vez.

## Modelo aberto: taxa oferecida

O gerador **oferece** uma taxa (req/s) independente da velocidade de resposta do alvo. Um laço que só envia a próxima requisição quando a anterior termina (loop fechado, ou número fixo de usuários virtuais sem taxa-alvo) deixa o alvo lento "esconder" a carga que deveria ter recebido: é a coordinated omission, e o número de capacidade que sai dali é otimista (`CRG-GER-01`). Loop fechado serve para smoke test ou para provar invariante, nunca para concluir capacidade.

```java
// ERRADO: loop fechado; a latência alta reduz a própria carga oferecida
for (int i = 0; i < 10_000; i++) cliente.send(requisicao, BodyHandlers.discarding());

// CERTO: taxa oferecida por fase, com gerador limitado (ver integracao-carga.md)
var simulacao = new CheckoutSobCargaSimulation(URI.create("http://localhost:" + porta + "/pedidos"), 300);
var resultados = simulacao.executar(List.of(
        new Fase("baseline", 50, Duration.ofSeconds(2)),
        new Fase("pico-acima-da-capacidade", 1_000, Duration.ofSeconds(3)),
        new Fase("retorno", 50, Duration.ofSeconds(2))));
```

Registre também o que o **gerador** aguenta: se o próprio gerador satura (CPU, fila de agendamento), o resultado mede o gerador, não o alvo. Separe a fila do gerador da fila do alvo. Prova de referência: [CheckoutSobCargaSimulationCargaIT](../../../examples/java/carga/src/test/java/br/com/srportto/exemplos/CheckoutSobCargaSimulationCargaIT.java).

## Aquecimento

Nos primeiros segundos a JVM compila (JIT), os pools criam conexões e os caches estão frios. Medir desde o primeiro segundo mistura o custo de partida com o regime estável e infla os percentis altos. Inclua uma fase de aquecimento e **descarte** os resultados dela antes de calcular qualquer percentil (`CRG-WRM-01`). Exceção: quando o objetivo declarado é medir o cold start.

```java
// Ilustrativo: a fase de aquecimento usa a mesma forma de Fase, mas seu resultado não entra no relatório
var aquecimento = List.of(new Fase("aquecimento", 50, Duration.ofSeconds(10)));
var medicao = List.of(
        new Fase("baseline", 50, Duration.ofSeconds(30)),
        new Fase("pico-acima-da-capacidade", 1_000, Duration.ofSeconds(3)),
        new Fase("retorno", 50, Duration.ofSeconds(10)));
// 1) executa "aquecimento" e descarta  2) executa "medicao" e calcula os percentis só dela
```

Quanto tempo aquecer depende do serviço; o critério é observável: a latência da fase de aquecimento estabiliza (compare duas janelas consecutivas) antes de começar a medir. Declare a duração escolhida no plano.

## Medição por histograma

Média esconde a cauda: 99% das requisições a 20 ms e 1% a 4 s dão média de 60 ms, e o usuário que espera 4 s é real. Registre por fase (`CRG-PCT-01`):

- percentis p50, p95, p99 e máximo, a partir de um histograma (HdrHistogram ou o do gerador), nunca da média;
- contagens por desfecho: oferecidas, aceitas, rejeitadas (429/503) e concluídas, mais erros;
- máximo de requisições ativas e uso dos pools (conexão, thread) quando observáveis;
- a recuperação: a fase de retorno volta à latência do baseline?

Taxa de requisições por segundo sem a contagem de rejeitadas engana: um serviço que rejeita 90% do pico "atende" 1.000 req/s só porque devolve 503 depressa.

```text
fase                       oferecida  aceita  rejeitada  concluída   p50    p95     p99     max
baseline                          50      50          0         50   18ms   31ms    44ms    120ms
pico-acima-da-capacidade       1.000     310        690        310   40ms  210ms   480ms   1,1s
retorno                           50      50          0         50   19ms   33ms    47ms    130ms
```

O quadro é ilustrativo do formato do relatório, não medida de nenhum serviço.

## Critério de aceite pelo SLO

O ensaio passa ou falha contra um critério escrito **antes** de rodar, derivado do SLO e da capacidade planejada (fórmulas em [capacidade-slos](../../design-system-architecture/references/capacidade-slos.md)), por exemplo "p99 do baseline <= 300 ms e erro < 0,1%; no pico, rejeição em até 50 ms; retorno ao p99 do baseline em até 10 s" (`CRG-SLO-01`).

- Sem SLO declarado, o ensaio é exploratório: marque como tal; ele não aprova nem reprova nada.
- Registre ambiente (hardware, JDK, tamanho do pool, dados) e a limitação quando ele difere da produção. Número de laptop prova invariante e ordem de grandeza; não vira capacidade de produção nem SLO.
- Dados representativos importam: tabela vazia e cache quente dão latência que produção não terá.

## Limites de entrada no limite e no limite + 1

Todo limite de entrada (corpo máximo, itens por lista ou lote, tamanho de página, comprimento de campo) é provado com **dois** testes: no limite o pedido é aceito; no limite + 1 é rejeitado com o status esperado (413 para corpo maior que o teto, 422 para violação de validação). Só o caso feliz com poucos itens não prova nada sobre o teto (`CRG-BND-01`). Os controles em si (onde pôr o limite e qual valor) estão em [abuso-recursos-quotas](../../seguranca-aplicacao-java/references/abuso-recursos-quotas.md).

```java
// Limite declarado no DTO: @Size(max = 100) em List<ItemRequest> itens
@Test
void aceitaListaNoLimiteDeCemItens() throws Exception {
    var resposta = postar("/pedidos", pedidoComItens(100));
    assertEquals(201, resposta.statusCode());
}

@Test
void rejeitaListaAcimaDoLimiteComCentoEUmItens() throws Exception {
    var resposta = postar("/pedidos", pedidoComItens(101));
    assertEquals(422, resposta.statusCode());   // violação de validação de campo
}
```

`postar` e `pedidoComItens` são auxiliares do próprio teste (ilustrativos): o essencial é o par N e N + 1 com o status assertado. Para corpo maior que o teto de bytes, o mesmo par vale com o status 413. Limite herdado de framework e testado no próprio framework não exige repetir o teste.

## Regressão contra baseline

Mudança em caminho quente (serialização, consulta, lock, filtro executado em toda requisição) é comparada a um baseline **versionado** no repositório, na mesma máquina e no mesmo perfil, com tolerância declarada (`CRG-REG-01`). Sem tolerância, ruído de medição vira falso alarme; sem baseline, não há como saber se piorou.

```java
// Ilustrativo: pseudocódigo da comparação; o formato do baseline é do projeto
var baseline = Baseline.ler("carga/baseline-checkout.json");   // p99 em ms por fase
double tolerancia = 0.10;                                       // +10% declarado no plano
assertTrue(atual.p99("baseline") <= baseline.p99("baseline") * (1 + tolerancia),
        "p99 regrediu além da tolerância de 10%");
```

Atualize o baseline só com justificativa na mesma mudança (ganho de funcionalidade, troca de hardware); atualizar para "fazer o teste passar" derrota o propósito. Projeto sem baseline ainda registra a pendência e cria o primeiro baseline.

## Ferramentas

| Ferramenta | Uso | Cuidado |
|---|---|---|
| Gerador Java do catálogo (`-Pcarga`) | Ensaio em laboratório e no CI de carga, com invariantes | Número de laboratório |
| Gatling | Cenários com taxa-alvo (`constantUsersPerSec`, `rampUsersPerSec`) | Escolha injeção de modelo aberto, não `atOnceUsers` repetido |
| k6 | Executores `constant-arrival-rate` e `ramping-arrival-rate` | Evite o executor de VUs fixos para concluir capacidade |
| JMeter | Throughput timer e grupos de threads | Número fixo de threads é loop fechado |

Qualquer ferramenta serve se oferecer taxa e registrar o histograma. O relatório sempre diz: ferramenta e versão, perfil e duração de cada fase, taxa oferecida, ambiente, o que foi descartado (aquecimento) e as limitações. Profiling (JFR, async-profiler) entra como evidência de diagnóstico quando o ensaio revela um gargalo, não como substituto do ensaio.

## Resumo das regras

| Regra | Em uma frase |
|---|---|
| `CRG-GER-01` | Capacidade não se conclui com loop fechado |
| `CRG-PCT-01` | Histograma e contagens por desfecho, nunca só média |
| `CRG-WRM-01` | Aquecimento fora da medição |
| `CRG-SLO-01` | Aceite pelo SLO; laboratório não vira SLO |
| `CRG-PER-01` | Pico acima da capacidade com retorno, mais resistência |
| `CRG-BND-01` | Limite provado no limite e no limite + 1 |
| `CRG-REG-01` | Caminho quente comparado a baseline com tolerância |

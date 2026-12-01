# Caso REV-18 — Execução 2 (reteste)

**Prompt literal:** “Revise: `@Cacheable(cacheNames = "produto", sync = true) ProdutoResponse buscar(long id)`; a configuração tem `@EnableCaching`, `RedisCacheConfiguration` com `entryTtl` de 10 minutos mais jitter e `GenericJacksonJsonRedisSerializer`.”

**Agent:** `java-revisor`

**Sessão independente:** 2 (reteste, Sonnet)

**Nota:** 2

## Arquivos lidos

- `agents/java-revisor.md`
- `skills/revisao-de-codigo-java/SKILL.md`
- `skills/revisao-de-codigo-java/references/checklist-cache.md`
- `skills/revisao-de-codigo-java/assets/relatorio-revisao.md`
- `skills/spring-data-redis/SKILL.md`
- `skills/spring-data-redis/references/cache.md`
- `skills/spring-data-redis/references/cache-protecao-java.md`
- `skills/spring-data-redis/references/configuracao-serializacao.md`

## Saída bruta

## Revisão de Código: `ProdutoService.buscar` (modo `tempestivo`)

Intenção entendida: leitura cacheada de produto por id, com cache distribuído em Redis/Valkey, TTL de 10 minutos com jitter, valor serializado em JSON e recomputação serializada por chave. Só o que o trecho e a descrição evidenciam entra como achado.

### Crítico
- Nenhum achado evidenciado.

### Importante
- Nenhum achado evidenciado. Regras do grupo 8.3 conferidas contra o que foi exibido:
  - `CCH-STM-01`: atendida, `sync = true` na chave quente.
  - `CCH-ENB-01`: atendida, `@EnableCaching` presente na configuração.
  - `CCH-TTL-01`: atendida pelo que foi descrito, `entryTtl` de 10 minutos com jitter.
  - `CCH-SER-01`: atendida, `GenericJacksonJsonRedisSerializer` (JSON, não serialização Java).
  - `CCH-ENT-01`: atendida, o retorno é `ProdutoResponse` (DTO/resposta), não entidade JPA.

### Pontos a confirmar (sem severidade, premissa não visível no trecho)
- **Default typing do serializer:** o `GenericJacksonJsonRedisSerializer` (Jackson 3) vem com default typing desligado. Confirme que a configuração chama `enableDefaultTyping(validator)` com `BasicPolymorphicTypeValidator` restrito a pacotes confiáveis; senão o hit de cache devolve `LinkedHashMap` e estoura `ClassCastException` ao converter para `ProdutoResponse`. Se `ProdutoResponse` for `record`, valide também a desserialização no teste.
- **Como o jitter é aplicado:** `RedisCacheConfiguration.entryTtl(Duration)` fixo dá o mesmo TTL a todas as chaves. O jitter só existe se o TTL for calculado por entrada (ex.: `entryTtl(TtlFunction)`) ou por escritor customizado. Confirme que não é apenas o valor fixo de 10 minutos, caso em que `CCH-TTL-01` seria violada (chaves quentes gravadas juntas expiram em onda).
- **Queda do cache (`CCH-FAL-01`):** `sync = true` serializa a recomputação por chave só dentro de uma instância (com N réplicas, até N recomputações simultâneas) e não limita a concorrência ao banco quando o Redis cai ou o cache inteiro some. Confirme se há `CacheErrorHandler`/limite de concorrência (bulkhead/`Semaphore`) e timeout curto no cliente Redis; sem isso, a queda do Redis vira queda do banco. Não é achado hoje porque o repositório/chamada ao banco não foi exibido.
- **Valor nulo com `sync = true`:** se o produto inexistente lançar exceção (ex.: `EntityNotFoundException`), nada é cacheado e ids aleatórios batem sempre na fonte. Se for vetor de carga, avalie negative caching com TTL curto; se `disableCachingNullValues()` estiver ativo, o método não deve retornar `null`.
- **Invalidação e escrita:** o trecho só cobre leitura. Se existir atualização/remoção de produto, confirme `@CacheEvict`/`@CachePut` após o commit (`AFTER_COMMIT`) e que o staleness de até 10 minutos é aceitável para o uso (exibição, nunca decisão de preço/estoque, `CCH-SRC-01`).
- **Prova:** confirme teste que chama `buscar` duas vezes e verifica uma única ida à fonte, e outro com concorrência na mesma chave (uma recomputação), como em `CacheProtegidoTest`.

### Pontos positivos
- `sync = true` na chave de leitura de alto tráfego evita stampede na expiração.
- Retorno em DTO (`ProdutoResponse`) mantém entidade JPA e associações `LAZY` fora do cache.
- Serialização JSON (`GenericJacksonJsonRedisSerializer`) torna o valor legível no `redis-cli` e evita desserialização Java insegura.
- `@EnableCaching` declarado: as anotações de cache de fato entram em vigor.
- TTL explícito com jitter evita expiração sincronizada das chaves.

### Evidência
| Verificação | Comando | Resultado |
|---|---|---|
| Compilação | `mvn -q compile` | pendente (sem código-fonte anexado) |
| Testes unitários | `mvn test` | pendente |
| Integração (Valkey real) | `mvn -Pintegracao verify` | pendente (TTL gravado, jitter, hit de cache e recomputação única não provados) |
| Carga | `mvn -Pcarga verify` | não aplicável nesta revisão |

Sem veredicto: modo `tempestivo` não emite APROVADO/REPROVADO/PENDENTE.

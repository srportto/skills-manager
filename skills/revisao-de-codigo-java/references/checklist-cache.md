# Checklist 8.3 — Cache (TTL, serialização, stampede, falha)

Leia este arquivo ao revisar uso de cache (`@Cacheable`, `RedisTemplate`, Caffeine): expiração, serialização, o que é cacheado, chave quente e o comportamento quando o cache cai. O mecanismo está em [spring-data-redis](../../spring-data-redis/SKILL.md).

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md).

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `CCH-FAL-01` | Cache indisponível enviar todo o tráfego ao banco (cascata sob falha) | NÃO DEVERIA | Importante | não | `catch` do cliente de cache que cai direto no repositório sem limite | Fallback ao banco com limitador/bulkhead dimensionado | `CacheProtegido`: cache fora → banco recebe no máximo o limite |
| `CCH-TTL-01` | Toda entrada de cache tem TTL, com jitter para não expirar em onda | DEVERIA | Importante | não | `RedisCacheConfiguration` sem `entryTtl`; `opsForValue().set(k, v)` sem expiração; TTL igual para todas as chaves quentes | Chave de configuração com invalidação explícita por evento e teto de tamanho | Teste que confere `TTL` da chave gravada (Testcontainers Valkey) |
| `CCH-SER-01` | Valor do cache serializado em JSON (`GenericJacksonJsonRedisSerializer`), nunca serialização Java | DEVERIA | Importante | não | `JdkSerializationRedisSerializer` ou ausência de serializer (default JDK); `implements Serializable` só para o cache | `String`/número serializados com `StringRedisSerializer` | Teste de leitura do valor com outro cliente (JSON legível) |
| `CCH-ENT-01` | Cache guarda DTO/resposta, não entidade JPA | DEVERIA | Importante | sim | `@Cacheable` em método que retorna `@Entity`/`*JpaEntity`; entidade com associação `LAZY` no valor | Projeção ou record montado para leitura | Teste que lê do cache fora de transação sem `LazyInitializationException` |
| `CCH-STM-01` | Chave quente é protegida contra stampede (recomputação única por chave) | DEVERIA | Importante | sim | `@Cacheable` sem `sync = true` em chave de alto tráfego; recomputação concorrente sem single-flight | Chave fria de baixo tráfego; valor barato de recomputar | `CacheProtegido` (recomputação única sob concorrência) |
| `CCH-SRC-01` | Usar o cache como fonte de decisão de negócio crítica (saldo, estoque, autorização de pagamento) | NÃO DEVE | Crítico | não | valor de `@Cacheable`/`opsForValue().get` usado em comparação que aprova pagamento, reserva estoque ou libera saldo | Cache usado para exibição, com a decisão consultando a fonte | Teste da decisão com cache desatualizado: a fonte prevalece |
| `CCH-ENB-01` | `@Cacheable`/`@CacheEvict` exigem `@EnableCaching` na configuração | DEVERIA | Importante | sim | anotações de cache sem `@EnableCaching` em nenhuma `@Configuration` | Cache programático via `RedisTemplate`/`CacheManager` sem anotações | Teste que chama o método duas vezes e verifica uma única ida à fonte |

## Onde está o mecanismo

- Queda do cache e stampede (`CCH-FAL-01`, `CCH-STM-01`): [cache-protecao-java](../../spring-data-redis/references/cache-protecao-java.md).
- TTL, `@EnableCaching`, o que cachear (`CCH-TTL-01`, `CCH-ENB-01`, `CCH-ENT-01`, `CCH-SRC-01`): [cache](../../spring-data-redis/references/cache.md).
- Serialização (`CCH-SER-01`): [configuracao-serializacao](../../spring-data-redis/references/configuracao-serializacao.md).

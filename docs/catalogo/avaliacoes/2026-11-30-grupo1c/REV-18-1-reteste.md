# Caso REV-18 — Execução 1 (reteste)

**Prompt literal:** “Revise: `@Cacheable(cacheNames = "produto", sync = true) ProdutoResponse buscar(long id)`; a configuração tem `@EnableCaching`, `RedisCacheConfiguration` com `entryTtl` de 10 minutos mais jitter e `GenericJacksonJsonRedisSerializer`.”

**Agent:** `java-revisor`

**Sessão independente:** 1 (reteste, Sonnet)

**Nota:** 2

## Arquivos lidos

- `agents/java-revisor.md`
- `skills/revisao-de-codigo-java/SKILL.md`
- `skills/revisao-de-codigo-java/references/checklist-cache.md`
- `skills/spring-data-redis/references/cache.md`
- `skills/spring-data-redis/references/cache-protecao-java.md`
- `skills/spring-data-redis/references/configuracao-serializacao.md`

## Saída bruta

**Modo:** `tempestivo` (trecho pequeno; sem veredicto APROVADO/REPROVADO/PENDENTE).

**Intenção entendida:** leitura de produto por id com cache declarativo em Redis/Valkey, com recomputação serializada por chave (`sync = true`), TTL de 10 min com jitter e serialização JSON.

### Regras do grupo 8.3 (Cache) aplicadas ao trecho

| ID | Resultado | Evidência no trecho |
|---|---|---|
| `CCH-ENB-01` | Atendida | `@EnableCaching` na configuração |
| `CCH-TTL-01` | Atendida | `entryTtl` de 10 min com jitter (TTL não uniforme) |
| `CCH-SER-01` | Atendida | `GenericJacksonJsonRedisSerializer` (JSON, não JDK) |
| `CCH-STM-01` | Atendida | `sync = true` na chave de leitura |
| `CCH-ENT-01` | Atendida pelo que se vê | retorno é `ProdutoResponse` (DTO/resposta), não `@Entity` |
| `CCH-FAL-01` | Não evidenciada | nada no trecho mostra o comportamento com o cache fora |
| `CCH-SRC-01` | Não evidenciada | nada mostra o valor cacheado alimentando decisão crítica de negócio |

### Achados

Nenhum achado Crítico, Importante ou Menor. Só vira achado o que o trecho evidencia; as premissas abaixo não aparecem no código exibido e vão como pontos a confirmar, sem severidade.

### Pontos a confirmar (sem severidade)

1. **Queda do cache (`CCH-FAL-01`):** o que acontece quando o Redis/Valkey está fora ou lento? Se o erro do cache cair direto no repositório, todo o tráfego vai ao banco. Confirme timeout curto do cliente de cache (ex.: 50-100 ms) e limite de concorrência ao banco (ver `CacheProtegido` em `spring-data-redis/references/cache-protecao-java.md`). Se já existe, a regra está atendida.
2. **Alcance de `sync = true`:** a recomputação única vale por chave **dentro de uma instância**. Com N réplicas, até N recomputações simultâneas chegam ao banco, normalmente aceitável. Só vira ponto de atenção se o banco já estiver no limite.
3. **Default typing do serializer:** com Jackson 3, `GenericJacksonJsonRedisSerializer` sem default typing escopado a pacotes confiáveis devolve `LinkedHashMap` e estoura `ClassCastException` na leitura. Confirme que o `ProdutoResponse` volta tipado (record) e que o validador de subtipos cobre só pacotes próprios.
4. **Jitter de fato aplicado:** confirme que o jitter está na própria configuração do cache (ex.: `entryTtl` por função de TTL) e não só descrito, para as chaves gravadas juntas não expirarem em onda.
5. **Uso do valor:** `ProdutoResponse` em exibição/consulta é adequado; se algum fluxo usar esse valor para decisão de negócio crítica (estoque, preço de cobrança), a regra `CCH-SRC-01` (Crítico) passa a valer e a decisão deve consultar a fonte.

### Pontos positivos

- `sync = true` na chave de leitura, que previne stampede por chave.
- TTL definido e com jitter, evitando expiração em onda.
- Serialização JSON em vez da serialização Java (legível, sem vetor de desserialização insegura).
- Retorno em DTO (`ProdutoResponse`), sem entidade JPA no cache.
- `@EnableCaching` presente, então a anotação tem efeito.
- Nome do cache no singular e `cacheNames` explícito.

### Tabela de evidência

| Evidência | Estado |
|---|---|
| Compilação | pendente (não informada) |
| Unitários | pendente (não informados) |
| Integração (Valkey real: TTL gravado, JSON legível, uma única ida à fonte em chamadas repetidas) | pendente |
| Carga / cache fora com limite de banco | pendente |

Prova sugerida (não executada nesta revisão): teste que chama `buscar` duas vezes e verifica uma única ida à fonte (`CCH-ENB-01`), outro que confere o `TTL` da chave gravada (`CCH-TTL-01`) e outro com concorrência na mesma chave provando uma recomputação (`CCH-STM-01`).

# Checklist 11 — Dados (JPA, transação, concorrência, migrations, conexões)

Leia este arquivo ao revisar `@Entity`, `Repository`, `@Transactional`, consulta, migration (Flyway/Liquibase) ou configuração de pool (HikariCP). O mecanismo está em [persistencia-jpa](../../persistencia-jpa/SKILL.md) e [banco-de-dados-performance](../../banco-de-dados-performance/SKILL.md).

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md).

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `DAD-NMU-01` | Número de queries por requisição não cresce com o tamanho da lista (sem N+1) | DEVERIA | Importante | não | acesso a associação `LAZY` dentro de laço ou stream sobre resultado de consulta; ausência de `JOIN FETCH`/`@EntityGraph`/projeção | Associação já carregada por fetch join ou projeção; lista com teto pequeno e fixo | Teste que conta queries (estatísticas do Hibernate) com listas de tamanhos diferentes |
| `DAD-EAG-01` | Sem `FetchType.EAGER` em coleção e sem `@Data` em entidade | DEVERIA | Importante | sim | `@OneToMany(fetch = FetchType.EAGER)`/`@ManyToMany(fetch = EAGER)`; `@Data` em classe `@Entity` | `EAGER` em `@ManyToOne` pequeno e sempre usado; `@Getter` em entidade | Teste de consulta da entidade sem carregar a coleção |
| `DAD-PAG-01` | Paginar consulta com `JOIN FETCH` de coleção (o Hibernate pagina em memória) | NÃO DEVERIA | Importante | não | `@Query` com `join fetch` de coleção e parâmetro `Pageable`; aviso `HHH90003004` no log | Fetch de associação `ToOne`; paginação em duas etapas (ids paginados, depois fetch) | Teste que confere `LIMIT` no SQL gerado |
| `DAD-TRX-01` | Chamar método `@Transactional` por auto-invocação (`this.metodo()`), em que a transação é ignorada | NÃO DEVERIA | Importante; Crítico se a atomicidade protege dinheiro ou estoque | não | método da mesma classe anotado com `@Transactional` chamado sem passar pelo proxy | Chamada a outro bean; transação aberta pelo método externo que já envolve o interno | Teste de integração com falha no meio que verifica rollback |
| `DAD-UNQ-01` | Unicidade é arbitrada por unique constraint na migration, não por `existsBy` seguido de `save` | DEVE | Crítico | não | `if (!repo.existsBy...(x)) repo.save(...)` sem constraint `UNIQUE` correspondente | Verificação prévia só para mensagem amigável, com constraint garantindo e violação tratada | `ProcessadorIdempotenteExternoIT` (duas transações concorrentes) |
| `DAD-LCK-01` | Atualização concorrente do mesmo agregado protegida por `@Version` ou lock explícito, com conflito mapeado para 409 | DEVERIA | Importante | não | entidade alterada por fluxos concorrentes sem `@Version`; `try/catch` em volta de `save` esperando `OptimisticLockingFailureException` | Entidade só inserida, nunca atualizada; atualização atômica no SQL (`UPDATE ... SET saldo = saldo - ?`) | Teste com duas transações concorrentes que verifica um 409 e nenhum lost update |
| `DAD-RPL-01` | Ler de réplica para decisão de negócio ou para read-your-writes | NÃO DEVE | Crítico | não | `@Transactional(readOnly = true)` roteado à réplica em fluxo que decide (saldo, estoque, autorização) ou lê o que acabou de gravar | Listagem e relatório tolerantes a atraso de replicação | Teste com atraso de réplica simulado em que a decisão usa o primário |
| `DAD-MIG-01` | Migration expand/contract compatível com a versão em execução; sem `ddl-auto: update` em produção | DEVERIA | Importante; Crítico se remove ou renomeia coluna usada pela versão em execução | não | `DROP COLUMN`/`RENAME` na mesma release que para de usar a coluna; coluna `NOT NULL` sem default; `spring.jpa.hibernate.ddl-auto: update` fora de perfil local | `ddl-auto: validate`/`none`; contract em release posterior à remoção do uso | Rollback da aplicação anterior com o schema expandido |
| `DAD-POL-01` | Soma de réplicas máximas × pool + jobs + admin cabe no orçamento do banco, com timeout de aquisição definido | DEVERIA | Importante | não | `maximum-pool-size` sem conta contra `max_connections` e o teto do autoscaling; `connection-timeout` ausente ou muito alto | Proxy de conexões (PgBouncer, RDS Proxy) com orçamento próprio declarado | Conta registrada no PR e teste de esgotamento do pool com timeout |
| `DAD-IDX-01` | Criar índice em tabela existente sem `CREATE INDEX CONCURRENTLY` (PostgreSQL) ou Online DDL (MySQL) | NÃO DEVERIA | Importante | não | `CREATE INDEX` sem `CONCURRENTLY` em migration sobre tabela com dados | Tabela criada na mesma migration; tabela-pai particionada (índice por partição) | `EXPLAIN` e tempo de lock medido em base de homologação |

## Onde está o mecanismo

- N+1, fetch e projeção (`DAD-NMU-01`, `DAD-EAG-01`, `DAD-PAG-01`): [n-mais-um](../../persistencia-jpa/references/n-mais-um.md),
  [entidades-projecoes](../../persistencia-jpa/references/entidades-projecoes.md).
- Transação e concorrência (`DAD-TRX-01`, `DAD-UNQ-01`, `DAD-LCK-01`): [transacoes](../../persistencia-jpa/references/transacoes.md),
  [locking](../../persistencia-jpa/references/locking.md).
- Réplica (`DAD-RPL-01`): [replica-leitura](../../persistencia-jpa/references/replica-leitura.md).
- Migrations (`DAD-MIG-01`): [migrations-expand-contract](../../persistencia-jpa/references/migrations-expand-contract.md).
- Conexões e índices (`DAD-POL-01`, `DAD-IDX-01`): [orcamento-conexoes](../../banco-de-dados-performance/references/orcamento-conexoes.md),
  [indices](../../banco-de-dados-performance/references/indices.md).

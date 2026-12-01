# Checklist 9–10 — Logs e arquitetura

Leia este arquivo ao revisar logs (dado sensível, contexto, nível) e a camada onde a mudança caiu (domain/application/infrastructure).

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md).

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `OBS-LOG-01` | Logar dado sensível (senha, token, CPF, cartão, payload com PII), em qualquer nível | NÃO DEVE | Crítico | não | `log.*(` concatenando `cpf`, `senha`, `token`, `authorization`, `cartao` ou o payload/DTO inteiro; `toString()` de record com PII em log | Id técnico ou de negócio sem PII; valor mascarado na origem | Teste de log (appender em memória) sem o valor sensível |
| `OBS-LOG-02` | Log de falha traz contexto para investigar sem reproduzir (ids de negócio, etapa) e a causa como último argumento | DEVERIA | Importante | sim | `log.error("Erro ao processar")` sem id; `e.getMessage()` concatenado no lugar de passar `e` | Log de ciclo de vida sem entidade de negócio (startup, shutdown) | Leitura do log no teste de falha mostra id e stack trace |
| `OBS-LOG-03` | Nível coerente com a severidade real do evento (`error` exige ação, `warn` degradação, `info` marco de negócio) | RECOMENDADO | Menor | sim | `error` para validação de entrada do cliente; `info` dentro de laço por item | `debug` desligado em produção para diagnóstico pontual | Revisão de leitura |
| `OBS-LOG-04` | Log estruturado em JSON com `traceId` e ids de negócio no MDC (campos, não texto da mensagem) | DEVERIA | Importante | sim | appender de texto livre em produção; `traceId`/id de pedido só como `{}` na mensagem, fora do MDC; MDC sem `remove`/`clear` | Log de desenvolvimento local em texto; CLI curta sem correlação | Teste do logger que confere os campos JSON (`traceId`, id de negócio) |
| `EST-CAM-01` | Cada classe vive na camada correta: regra em `domain`, orquestração em `application/usecase`, adaptador em `infrastructure` | DEVERIA | Importante | sim | regra de negócio em controller/listener/adapter; `@Transactional` com regra no adapter | App em camadas clássicas que registrou o estilo em ADR | Teste de arquitetura (ArchUnit) ou revisão de pacotes |
| `EST-DEP-01` | Dependência aponta para dentro: `domain` não importa `org.springframework.*` nem `jakarta.persistence.*`; `application` não importa `jakarta.servlet.*` nem Spring Data | DEVE | Crítico | não | `import org.springframework` ou `jakarta.persistence` em `..domain..`; `jakarta.servlet` em `..application..` | Anotação de nulidade (`org.jspecify`) no domínio | Teste de arquitetura com ArchUnit (`testes-sistemas-java`, contratos e arquitetura) |
| `EST-PRT-01` | Recurso externo (banco, HTTP, broker, cache) é acessado por `port/out` do `domain`, implementada por adapter | DEVERIA | Importante | sim | use case injetando `JpaRepository`, `RestClient`, `KafkaTemplate` ou `SqsTemplate` diretamente | App em camadas clássicas registrada em ADR | Teste do use case com dublê da porta |
| `EST-TRX-01` | `@Transactional` fica no use case (`application`), não em controller, listener nem `domain` | DEVERIA | Importante | sim | `@Transactional` em classe `@RestController`, listener (`@KafkaListener`, `@SqsListener`) ou pacote `domain` | Métodos do repositório Spring Data (transação do framework); projeto em camadas clássicas com ajuste na ADR (transação no `service`) | Teste de integração do use case com rollback quando o efeito falha |
| `EST-PRT-02` | `port/in` declara o que a aplicação oferece (implementada pelo use case); `port/out` o que ela precisa (implementada por adapter) | RECOMENDADO | Menor | sim | interface de `port/in` implementada em `infrastructure`; interface de `port/out` implementada em `application/usecase` | App em camadas clássicas sem portas | Regra ArchUnit sobre os pacotes `port/in` e `port/out` |

### 9. Logs (`OBS-LOG-01`, `OBS-LOG-02`, `OBS-LOG-03`)

Siga `monitoramento-java/references/logs-*.md` para o formato e a estrutura completos. Nesta revisão, verifique:

- nenhum dado sensível (senha, token, CPF, cartão) aparece em log, nem mesmo em nível `debug`;
- a mensagem carrega contexto suficiente para investigar sem precisar reproduzir (IDs de negócio,
  não só "erro ao processar");
- o nível (`info`/`warn`/`error`) condiz com a severidade real do evento.

### 10. Arquitetura (`EST-CAM-01`, `EST-DEP-01`, `EST-PRT-01`)

Siga a skill `arquitetura-limpa-java` para o mapa completo de camadas e o checklist arquitetural.
Nesta revisão, verifique pelo menos:

- a camada onde a mudança caiu é a correta (regra de negócio em `domain`, orquestração em
  `application/usecase`, adaptador em `infrastructure`);
- nenhuma dependência aponta "para fora" (`domain` não importa `org.springframework.*` nem
  `jakarta.persistence.*`; `application` não importa `jakarta.servlet.*` nem Spring Data);
- todo acesso a recurso externo passa por uma `port/out` do `domain`, implementada por um adapter.


Fontes de `EST-TRX-01` e `EST-PRT-02`: gotchas de
[anti-padroes-e-gotchas](../../arquitetura-limpa-java/references/anti-padroes-e-gotchas.md).

## Exemplo antes/depois — log com dado sensível e sem contexto

**[❌ Código Não Aderente]:**
```java
// vaza CPF e token, e nao diz qual pedido falhou
log.error("Erro ao processar: " + e.getMessage() + " cpf=" + cliente.cpf() + " token=" + token);
```

**[✅ Exemplo de Refatoração]:**
```java
// id de negocio como contexto, dado sensivel fora do log, causa preservada no ultimo argumento
log.error("Falha ao processar pedido pedidoId={} etapa=cobranca", pedido.id(), e);
```

## Exemplo antes/depois — dependência apontando "para fora"

**[❌ Código Não Aderente]:**
```java
package br.com.srportto.pedidos.domain;

import jakarta.persistence.Entity; // domain acoplado a JPA
import org.springframework.stereotype.Component; // domain acoplado a Spring
```

**[✅ Exemplo de Refatoração]:**
```java
package br.com.srportto.pedidos.domain.port.out;

// domain declara a necessidade; o adapter em infrastructure implementa com JPA
public interface PedidoRepositoryPort {
    Optional<Pedido> buscarPorId(PedidoId id);
    void salvar(Pedido pedido);
}
```

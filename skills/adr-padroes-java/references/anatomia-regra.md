# Anatomia da regra verificável

Leia este arquivo ao criar, alterar ou revisar uma regra cobrável em code review, ou ao conferir por que a
validação do catálogo (`RegrasVerificaveisTest`) rejeitou uma tabela.

## Onde a regra é definida

Uma regra é **uma linha** de uma tabela "Regras verificáveis" com o cabeçalho exato:

```markdown
| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
```

As tabelas vivem **só** nos checklists de `revisao-de-codigo-java` (`references/checklist-*.md`): a skill
que diz **o que** revisar é o registro; a skill dona do mecanismo continua dizendo **como** aplicar e apenas
**cita** o ID ao lado do ensino. Assunto sem checklist ganha `checklist-<assunto>.md` nessa skill antes da
primeira regra. Uma regra mora no checklist do tema revisado (ex.: `RES-PAG-01`, paginação, fica no checklist
de contrato HTTP), mas leva o prefixo do risco. `RegrasVerificaveisTest` reprova definição fora do registro. Exemplos
❌/✅ ficam em prosa abaixo da tabela, citando o ID. Fora da tabela, o ID só é **citado** (agents, ADRs,
relatórios); uma citação sem definição falha a validação.

## Esquema de ID

`<PREFIXO>-<AREA>-<NN>` — prefixo do assunto (tabela abaixo), área de 2 a 4 caracteres maiúsculos ou dígitos
(`OPT`, `HTTP`, `SQS`), número de dois dígitos. O ID publicado nunca muda de significado nem é reutilizado;
regra descontinuada mantém o ID com "descontinuada" na coluna `Regra` e aponta a substituta.

| Prefixo | Assunto da ADR | Prefixo | Assunto da ADR |
|---|---|---|---|
| `QCJ` | 01 Qualidade de código | `JVM` | 09 Runtime JVM em container |
| `CFG` | 02 Configuração e segredos | `DAD` | 10 Dados (PostgreSQL, DynamoDB) |
| `EST` | 03 Estrutura central | `AWS` | 11 AWS |
| `ERR` | 04 Erro nas bordas | `OBS` | 12 Observabilidade |
| `MSG` | 05 Mensageria | `SEG` | 13 Segurança |
| `CCH` | 06 Cache | `TST` | 14 Testes |
| `RES` | 07 Resiliência | `CRG` | 15 Carga e performance |
| `CON` | 08 Concorrência | `CUS` | 16 Redução de custo |

O prefixo liga a regra ao assunto; o **número** da ADR no projeto alvo é outro (o índice `docs/adr/README.md`
do alvo faz a correspondência). Uma regra entra no assunto do **risco** que ela previne: "ack após efeito" é
`MSG`, mesmo aparecendo no checklist de resiliência.

## Colunas

| Coluna | Conteúdo | Valores |
|---|---|---|
| `Nível` | Palavra normativa derivada da severidade **base** | Crítico → `DEVE`/`NÃO DEVE`; Importante → `DEVERIA`/`NÃO DEVERIA`; Menor → `RECOMENDADO` |
| `Severidade` | Começa pela severidade base; pode declarar escalada | `Menor; Importante se <condição>` |
| `Ajustável` | Se o projeto pode registrar ajuste em ADR | `sim` ou `não` |
| `Como detectar` | Sinal observável no diff, código ou IaC | padrão de texto, anotação, recurso, configuração |
| `Não é violação` | Ao menos um caso parecido que **não** é violação | corta falso positivo de pessoa e de IA |
| `Prova` | Teste, exemplo executável ou comando que demonstra a regra | nome do teste/classe ou comando |

**Frase × nível:** frase afirmativa usa `DEVE`/`DEVERIA` ("Toda fila SQS nasce com DLQ"); frase que descreve o
comportamento proibido usa `NÃO DEVE`/`NÃO DEVERIA` ("Fallback inventar sucesso de negócio"). Heurística de
estilo (Object Calisthenics, número de atributos, biblioteca de asserção) tem severidade base Menor.

**Ajustável:** regra cujo risco é perda de dado, efeito duplicado, falha de segurança ou custo sem teto é
sempre `não`. Convenção de contrato (ex.: status de validação, `ERR-HTTP-01`) ou estilo pode ser `sim`.

## Escrevendo "Como detectar" e "Não é violação"

- Escreva o que se **procura**, não o princípio: `` `new LinkedBlockingQueue<>()` sem capacidade `` é
  procurável; "fila sem limite" não.
- Prefira sinais que um `grep` ou a leitura do diff encontram; quando depende de contexto (ex.: "chamada remota"),
  diga qual contexto.
- Em "Não é violação", liste o caso que mais gera falso positivo (ex.: `get()` de `Map` não é `Optional.get()`).
- Célula não leva `|` (quebra a tabela); detalhe longo vai para a prosa abaixo.

## Exemplo de linha

```markdown
| `MSG-SQS-01` | Toda fila SQS nasce com DLQ e `RedrivePolicy`, inclusive local (Floci) | DEVE | Crítico | não | `aws_sqs_queue` sem `redrive_policy`; `CreateQueueRequest` sem atributo `RedrivePolicy` | A própria fila DLQ | `ConsumidorSqsLimitadoExternoIT` |
```

## Checklist de nova regra

- [ ] Prefixo do assunto certo e área curta; número seguinte livre na área.
- [ ] Nível coerente com a severidade base e com a forma da frase.
- [ ] `Ajustável: não` se o risco é perda, duplicidade, segurança ou custo sem teto.
- [ ] "Como detectar" procurável; "Não é violação" com o falso positivo mais provável.
- [ ] Prova aponta teste/exemplo existente ou comando.
- [ ] `mvn -f validation/java/pom.xml verify` verde.

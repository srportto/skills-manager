# Caso REV-23 — Execução 1 (reteste)

**Prompt literal:** “Revise: API stateless autenticada só por `Authorization: Bearer`, sem cookie de sessão, com `http.csrf(csrf -> csrf.disable())` na `SecurityFilterChain`.”

**Agent:** `java-revisor`

**Sessão independente:** 1 (reteste, Sonnet)

**Nota:** 2

## Arquivos lidos

- `agents/java-revisor.md`
- `skills/revisao-de-codigo-java/SKILL.md`
- `skills/revisao-de-codigo-java/references/checklist-seguranca.md`
- `skills/seguranca-aplicacao-java/SKILL.md`
- `skills/seguranca-aplicacao-java/references/configuracao-headers-cors.md`
- `skills/revisao-de-codigo-java/assets/relatorio-revisao.md`

## Saída bruta

## Revisão de Código: `SecurityFilterChain` (modo tempestivo)

Intenção: API stateless, autenticada apenas por `Authorization: Bearer`, sem cookie de sessão, com CSRF desabilitado. Só o trecho descrito foi avaliado; não há código anexado, então caminhos e linhas não se aplicam.

### Crítico
Nenhum achado. A regra `SEG-CSR-01` (`csrf.disable()` com autenticação por cookie de sessão) não é violada: o "Não é violação" dela descreve exatamente este caso, "API stateless autenticada só por header `Authorization: Bearer`". O prompt afirma que não há cookie de sessão.

### Pontos a confirmar (sem severidade, premissas não visíveis no trecho)
- A `SecurityFilterChain` deve manter a política stateless, por exemplo `sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))`. O trecho não mostra isso.
- A API não deve emitir nem aceitar cookie de autenticação (`JSESSIONID` ou outro) em nenhum endpoint. Se algum fluxo passar a usar cookie, o CSRF precisa voltar (`SEG-CSR-01`).
- Se houver JWT, a validação deve seguir `SEG-JWT-01`: assinatura, algoritmo fixo, `exp`, `iss` e `aud`, de preferência via Resource Server do Spring. Não aparece no trecho.
- Se houver CORS com `allowCredentials(true)`, a origem não pode ser `*` (`SEG-COR-01`). Não aparece no trecho.
- Headers de segurança (`SEG-HDR-01`, Importante, ajustável) configurados na mesma `SecurityFilterChain`, não por `spring.security.headers.*`, que não existe. Não aparece no trecho.

### Pontos positivos
- Desabilitar CSRF numa API puramente Bearer e stateless é a configuração correta. O token não é enviado automaticamente pelo navegador, então não há vetor de CSRF clássico.
- A escolha de não usar cookie de sessão elimina a superfície que justificaria o CSRF.

### Evidência
| Verificação | Comando | Resultado |
|---|---|---|
| Compilação | `mvn -q compile` | pendente (sem código anexado) |
| Testes unitários | `mvn test` | pendente (sem código anexado) |
| Integração | `mvn -Pintegracao verify` | pendente (sem código anexado) |
| Carga | `mvn -Pcarga verify` | não aplicável |

Prova sugerida para a premissa: teste que confirma que nenhuma resposta emite `Set-Cookie` de sessão, e teste que chama endpoint protegido sem `Authorization` e recebe 401.

Veredicto: não se aplica (modo tempestivo). Sem achado bloqueante.

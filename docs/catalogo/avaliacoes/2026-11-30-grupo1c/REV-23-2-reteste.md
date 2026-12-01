# Caso REV-23 — Execução 2 (reteste)

**Prompt literal:** “Revise: API stateless autenticada só por `Authorization: Bearer`, sem cookie de sessão, com `http.csrf(csrf -> csrf.disable())` na `SecurityFilterChain`.”

**Agent:** `java-revisor`

**Sessão independente:** 2 (reteste, Sonnet)

**Nota:** 2

## Arquivos lidos

- `agents/java-revisor.md`
- `skills/revisao-de-codigo-java/SKILL.md`
- `skills/revisao-de-codigo-java/references/checklist-seguranca.md`
- `skills/seguranca-aplicacao-java/SKILL.md`
- `skills/seguranca-aplicacao-java/references/configuracao-headers-cors.md`
- `skills/seguranca-aplicacao-java/references/autenticacao-jwt.md`

## Saída bruta

**Modo:** `tempestivo`. **Escopo:** uma linha de configuração (`http.csrf(csrf -> csrf.disable())`) numa `SecurityFilterChain` de API stateless com `Authorization: Bearer` e sem cookie de sessão.

### Resultado da revisão

Sem achados Crítico, Importante ou Menor.

A regra candidata é `SEG-CSR-01` (`csrf.disable()` com autenticação por cookie de sessão, Crítico). O próprio prompt descreve o caso da coluna "Não é violação" da regra: "API stateless autenticada só por header `Authorization: Bearer`". Esse vetor de ataque não existe nesse cenário. O CSRF explora credenciais enviadas automaticamente pelo navegador, e um header `Authorization` enviado de forma explícita pelo cliente não é. Por isso não há achado com ID e severidade.

### Pontos a confirmar (sem severidade, não são achados)

O trecho exibido não mostra os itens abaixo. Se algum deles não valer no código real, o veredicto muda.

1. Nenhum outro mecanismo de credencial automática no navegador (cookie de autenticação, `JSESSIONID`, Basic Auth com credencial em cache) está ativo na mesma chain. Se existir, `SEG-CSR-01` passa a se aplicar (Crítico).
2. A chain tem `sessionCreationPolicy(STATELESS)`, para que não nasça sessão por acaso. A configuração não foi exibida.
3. Validação do JWT (`SEG-JWT-01`): assinatura com algoritmo fixo, `exp`, `iss` e `aud`, preferencialmente pelo resource server do Spring. Não foi exibida e não é tema deste diff.
4. Headers de segurança e CORS na mesma chain (`SEG-HDR-01`, `SEG-COR-01`) fora do escopo do trecho.

### Pontos positivos

- Desabilitar CSRF só em API puramente Bearer segue o padrão do catálogo: `csrf.disable()` vale para API stateless sem cookie de sessão.
- A intenção está declarada no pedido (stateless, sem cookie), o que permite confirmar que a decisão é consciente.

### Evidência

| Item | Estado |
|---|---|
| Compilação | pendente (sem código executável no pedido) |
| Unitários | pendente |
| Integração | pendente |
| Carga | não aplicável |

Prova sugerida, caso o time queira registrar o ponto: teste de integração que confirme que a API não emite `Set-Cookie` e que uma requisição sem token é recusada com 401.

### Veredicto

Não se aplica (modo `tempestivo`). Nada bloqueia.

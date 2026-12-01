# Checklist 12 — Segurança de aplicação (injeção, segredos, autenticação, autorização)

Leia este arquivo ao revisar consulta montada com entrada, senha, segredo, `SecurityFilterChain`, CORS/CSRF, JWT, chamada HTTP de saída, acesso a recurso por id ou desserialização. O mecanismo está em [seguranca-aplicacao-java](../../seguranca-aplicacao-java/SKILL.md).

## Regras verificáveis

Anatomia e esquema de ID: [anatomia da regra](../../adr-padroes-java/references/anatomia-regra.md).

| ID | Regra | Nível | Severidade | Ajustável | Como detectar | Não é violação | Prova |
|---|---|---|---|---|---|---|---|
| `SEG-SQL-01` | Concatenar entrada em SQL, JPQL ou HQL | NÃO DEVE | Crítico | não | `"... WHERE x = '" + valor + "'"`; `createQuery`/`createNativeQuery`/`jdbcTemplate.query` com `+` ou `formatted` sobre entrada | Parâmetro nomeado ou posicional; nome de coluna de ordenação escolhido de allowlist | Teste com entrada `' OR '1'='1` que não altera o resultado |
| `SEG-SEN-01` | Senha armazenada em texto puro, encriptada de forma reversível ou com hash fraco (MD5, SHA-1, SHA-256 sem custo) | NÃO DEVE | Crítico | não | `MessageDigest.getInstance("MD5"/"SHA-1")` para senha; `Cipher` sobre senha; coluna de senha sem `PasswordEncoder` | `BCryptPasswordEncoder`/`Argon2PasswordEncoder`/`DelegatingPasswordEncoder` | Teste que confere o prefixo do hash (`{bcrypt}`/`{argon2}`) |
| `SEG-SEC-01` | Segredo ou credencial no código ou em configuração versionada | NÃO DEVE | Crítico | não | senha, token ou chave literal em `.java`, `application*.yml`, `Dockerfile` ou IaC; chave privada no repositório | Placeholder resolvido por secret manager ou variável de ambiente; credencial de teste local descartável em Testcontainers | Varredura de segredos no CI (ex.: gitleaks) sem achados |
| `SEG-COR-01` | `allowedOrigins("*")` (ou padrão curinga) com `allowCredentials(true)` | NÃO DEVE | Crítico | não | `CorsConfiguration` com origem `*` e credenciais habilitadas | API pública sem credenciais com origem `*` | Teste de preflight de origem não listada recusado |
| `SEG-CSR-01` | `csrf.disable()` com autenticação por cookie de sessão | NÃO DEVE | Crítico | não | `http.csrf(c -> c.disable())` em aplicação com `JSESSIONID` ou cookie de autenticação | API stateless autenticada só por header `Authorization: Bearer` | Teste de POST sem token CSRF recusado quando há sessão |
| `SEG-HDR-01` | Headers de segurança (CSP, HSTS, `X-Frame-Options`/`frame-ancestors`) configurados na `SecurityFilterChain` | DEVERIA | Importante | sim | propriedade `spring.security.headers.*` (não existe); `headers().disable()`; ausência de HSTS em produção HTTPS | Headers aplicados no gateway/borda com evidência registrada | Teste que confere os headers na resposta |
| `SEG-JWT-01` | JWT validado por assinatura com algoritmo fixo, `exp`, `iss` e `aud` | DEVE | Crítico | não | parser sem verificação de assinatura; aceita `alg: none` ou algoritmo vindo do token; sem `requireIssuer`/`requireAudience`; `exp` ignorado | Validação delegada ao Resource Server do Spring com `issuer-uri` e audiência configurados | Teste com token expirado, de outro emissor e sem assinatura, todos recusados |
| `SEG-SSR-01` | Chamar URL de saída vinda do cliente sem allowlist de destinos | NÃO DEVE | Crítico | não | `RestClient`/`HttpClient`/`URL.openConnection` com URL ou host do request; denylist de IPs privados como única proteção | Destino fixo em configuração; allowlist com parsing de URI e checagem de todos os IPs resolvidos | Teste com `http://169.254.169.254/` e redirect para interno recusados |
| `SEG-ACL-01` | Acessar recurso pelo id da URL sem verificar o dono pelo usuário do token (IDOR) | NÃO DEVE | Crítico | não | `findById(id)` devolvido em endpoint autenticado sem comparar o dono com o principal; `userId` lido da URL ou do corpo | Recurso público por natureza; checagem por `@PreAuthorize` com bean de ownership | Teste em que o usuário B recebe 403/404 ao pedir recurso de A |
| `SEG-DSR-01` | Desserializar dado do cliente com serialização Java (`ObjectInputStream`, `readObject`) | NÃO DEVE | Crítico | não | `new ObjectInputStream(` sobre request, mensagem ou arquivo enviado; `SerializationUtils.deserialize` em dado externo | JSON com tipos explícitos e sem default typing aberto | Varredura estática sem `ObjectInputStream` em dado externo |
| `SEG-DEP-01` | CI executa varredura de CVEs das dependências e falha acima de um limiar definido | DEVERIA | Importante | sim | pipeline sem `dependency-check-maven`/Snyk/Dependabot; `failBuildOnCVSS` ausente | Varredura feita por plataforma corporativa com evidência no PR | `mvn org.owasp:dependency-check-maven:check` |

## Onde está o mecanismo

- Injeção (`SEG-SQL-01`): [injecao](../../seguranca-aplicacao-java/references/injecao.md).
- Senha (`SEG-SEN-01`): [criptografia-senhas](../../seguranca-aplicacao-java/references/criptografia-senhas.md).
- CORS, CSRF e headers (`SEG-COR-01`, `SEG-CSR-01`, `SEG-HDR-01`): [configuracao-headers-cors](../../seguranca-aplicacao-java/references/configuracao-headers-cors.md).
- JWT (`SEG-JWT-01`): [autenticacao-jwt](../../seguranca-aplicacao-java/references/autenticacao-jwt.md).
- SSRF (`SEG-SSR-01`): [ssrf](../../seguranca-aplicacao-java/references/ssrf.md).
- Autorização (`SEG-ACL-01`): [controle-acesso](../../seguranca-aplicacao-java/references/controle-acesso.md).
- Desserialização e dependências (`SEG-DSR-01`, `SEG-DEP-01`): [integridade-dependencias](../../seguranca-aplicacao-java/references/integridade-dependencias.md).
- Segredo (`SEG-SEC-01`): Constraints de [seguranca-aplicacao-java](../../seguranca-aplicacao-java/SKILL.md). Configuração e Parameter Store são outro assunto (`CFG`).

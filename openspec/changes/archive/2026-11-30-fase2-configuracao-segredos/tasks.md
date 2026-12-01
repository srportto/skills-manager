## 1. Garantia mecânica (RED primeiro)

- [x] 1.1 `RegrasVerificaveisTest`: `REGISTRO_FASE2_CFG` com os 6 IDs do design D2, exigido como os registros anteriores
- [x] 1.2 Rodar `mvn -f validation/java/pom.xml verify` e registrar o RED esperado (6 IDs ausentes)
  - RED registrado: `Tests run: 5, Failures: 1` em `RegrasVerificaveisTest` (6 IDs `CFG` sem definição).

## 2. Skill `configuracao-java` e regras

- [x] 2.1 Criar `skills/configuracao-java/SKILL.md` (frontmatter no padrão das demais skills; contrato de `docs/catalogo/convencoes.md`; tabela "onde o valor mora"; gotchas; guia de references com "quando ler"; quem aplica o quê; citar `SEG-SEC-01` sem repetir)
- [x] 2.2 Criar `references/perfis-placeholders.md`, `references/propriedades-tipadas.md`, `references/segredos-aws.md` (design D1), com antes/depois e citação dos IDs `CFG`
- [x] 2.3 Criar `skills/revisao-de-codigo-java/references/checklist-configuracao.md` com as 6 regras do D2 (8 colunas, "Prova" com teste ou comando) e linkar no `SKILL.md` da revisão (tabela-resumo e guia)
- [x] 2.4 Criar `skills/configuracao-java/evals/evals.json` (casos de decisão + `trigger` should/should_not)
- [x] 2.5 Rodar `mvn -f validation/java/pom.xml verify` e corrigir inventário/anatomia até GREEN

## 3. Alinhamento do catálogo (D3)

- [x] 3.1 `spring-data-redis/references/configuracao-serializacao.md`: base sem default + bloco `application-local.yml`
- [x] 3.2 `criar-aplicacao-java/references/variante-sqs-listener.md` (endpoint do emulador só no perfil local) e `parametros.md` (nota sobre `CFG-PRF-01`)
- [x] 3.3 `monitoramento-java/assets/application-observabilidade.yml`: `${spring.application.name}` sem default
- [x] 3.4 `devops-cicd/assets/k8s-deployment.yaml` (e `kubernetes-manifests.md` se preciso): `SPRING_PROFILES_ACTIVE` explícito
- [x] 3.5 Grep final por `${...:...}` fora de perfis local/test em `skills/` e `examples/java/` (exceto ferramentas auxiliares) e registrar o resultado
  - Grep `\$\{[^}]+:[^}]*\}` em `skills/` e `examples/java/` (sem auxiliares): restam só (a) os exemplos "antes" e a regra em `skills/configuracao-java/**` e `checklist-configuracao.md` e os casos de `evals` (intencionais) e (b) dois `@Value("${checkout.capacidade:16}")` / `@Value("${checkout.pagamento.latencia:0ms}")` em `examples/java/integracao/.../CheckoutApplication.java` (código Java de demonstração, fora do escopo de YAML/Markdown da D3; ajuste futuro com propriedades tipadas).

## 4. Registro e roteamento (D4)

- [x] 4.1 `README.md`: inventário de skills e tabela "quando usar"
- [x] 4.2 `skills/exj/SKILL.md`: linha de roteamento para `configuracao-java`
- [x] 4.3 `adr-padroes-java/SKILL.md` (assunto 02 → `configuracao-java`) e `references/deteccao-stack.md` (filtro `CFG`)
- [x] 4.4 Agents: `java-construtor` (skill no frontmatter e tabela), `java-revisor` (tabela de skills/checklists), `arquiteto-sistemas` (registro de IDs)
- [x] 4.5 `docs/catalogo/matriz-cobertura.md`: linha de configuração, se houver tema correspondente
  - Sem linha correspondente: `matriz-cobertura.md` não tem tema de configuração/segredos; nada alterado.

## 5. Evals e fechamento

- [x] 5.1 `revisao-de-codigo-java/evals/evals.json`: (a) base com `${VALKEY_PASSWORD:}` → Crítico `CFG-DEF-01`; (b) Deployment sem `SPRING_PROFILES_ACTIVE` com `profiles.default: local` → Crítico `CFG-PRF-01`; (c) `exposure.include: "*"` → Crítico `CFG-ACT-01`; (d) não-violação: `application-local.yml` com `${VALKEY_HOST:localhost}` → sem achado
- [x] 5.2 `adr-padroes-java/evals/evals.json`: serviço com Actuator e sem Spring Cloud AWS → ADR de configuração gerada com `CFG-DEF-01`/`CFG-LOC-01`/`CFG-PRP-01`/`CFG-ACT-01`, sem ID exato `CFG-IMP-01`
- [x] 5.3 Evals de `spring-data-redis`/`criar-aplicacao-java` que dependam do YAML alterado: conferir por grep e ajustar
  - Grep de `VALKEY_HOST`, `SQS_ENDPOINT` e `profiles.default` nos evals de `spring-data-redis` e `criar-aplicacao-java`: sem ocorrências; nenhum ajuste.
- [x] 5.4 Rodar `mvn -f validation/java/pom.xml verify` e registrar o resultado aqui
  - 2026-11-30: `mvn -f validation/java/pom.xml verify` — `Tests run: 50, Failures: 0, Errors: 0, Skipped: 0`, BUILD SUCCESS.
- [x] 5.5 Commits no padrão `tipo(escopo): resumo` (incluir arquivos novos; sem o rename `tangodown-out/`)
- [x] 5.6 Rodar `/exj:av` nos casos novos (skill nova, 5.1, 5.2) em Sonnet 5.5 medium e registrar o placar
  - 2026-11-30: 12 casos × 2 em Sonnet 5.5 medium: 46/48 original (CFGS-02 = 1/1, sem prova); "Como verificar" em `perfis-placeholders.md`; reteste 2/2 → 48/48. Detalhe em `docs/catalogo/avaliacoes/2026-11-30-cfg/pontuacao.md`.

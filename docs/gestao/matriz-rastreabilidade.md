# Matriz de Rastreabilidade

Artefato único de rastreabilidade do projeto, registrando entregas, issues, turnos, PRs e arquivos tocados.

## Como manter esta matriz

- **Quem atualiza:** o Dev Especialista do turno, a cada abertura e fechamento de tarefa (`T<turno>.<n>` ou turno de tarefa única).
- **Coluna "Arquivos tocados":** é a base para o Tech Lead conferir independência entre tarefas do mesmo turno.
- **Linhas novas:** uma por entrega relevante (issue fechada, PR mergeado ou documentação entregue por Autoridade Delegada).

## Histórico de Entregas

| Épico | Issue | Turno / Tarefa | PR / Commit | Arquivos tocados | Testes / Validação | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| Sprint 0 — Governança | [#1](https://github.com/yuremarketing/aplicativo-coxinha/issues/1), [#3](https://github.com/yuremarketing/aplicativo-coxinha/issues/3) | Turno 1<br>`T1.1` | Commits `c5e1033`, `20aa6fd`, `5cfe78b` | `AGENTS.md`, `CLAUDE.md`, `GEMINI.md`, `.claude/skills/vigilia/SKILL.md`, `war_room.md`, `HISTORICO.md`, `docs/gestao/roster-agentes.md`, `docs/gestao/matriz-riscos.md`, `docs/gestao/definicao-de-pronto.md`, `docs/gestao/mapa-dados-lgpd.md`, `docs/gestao/matriz-rastreabilidade.md`, `docs/arquitetura/decisoes/ADR-0001-stack-java17-springboot-e-padroes-gof.md`, `docs/arquitetura/decisoes/ADR-0002-banco-h2-dev-e-mysql-producao.md` | `agloop check` 🟢 (12/12 OK) + auditoria `Gemini` | ✅ Concluído |
| Sprint 0 — Governança | [#2](https://github.com/yuremarketing/aplicativo-coxinha/issues/2) | Turno 1<br>`T1.2` | Commit `fc0ab5b` | `docs/gestao/termo-abertura.md`, `docs/gestao/artefatos/estudo-mercado-catalogo-salgados.pdf`, `docs/gestao/backlog-produto.md`, `docs/gestao/roadmap.md` | `agloop check` 🟢 + aprovação PO | ✅ Concluído |
| Sprint DEV — Entrega DIO | [#4](https://github.com/yuremarketing/aplicativo-coxinha/issues/4) | Turno 2<br>`T2.1` | PR [#5](https://github.com/yuremarketing/aplicativo-coxinha/pull/5) (`5d30482`) | `pom.xml`, `.gitignore`, `.github/workflows/ci.yml`, `README.md`, `src/main/java/com/coxinha/app/**`, `src/main/resources/**`, `src/test/java/com/coxinha/app/**` | `./mvnw test` `17/17` + CI GitHub Actions ✅ + validação ao vivo | ✅ Concluído |
| Sprint 1 — MVP Real (M3) | [#7](https://github.com/yuremarketing/aplicativo-coxinha/issues/7) | Turno 3<br>`T3.1` | PR [#10](https://github.com/yuremarketing/aplicativo-coxinha/pull/10) (`697de55`) | `README.md`, `DataSeeder.java`, `UserController.java`, `CreateOrderRequest.java`, `SettlePenduraRequest.java`, `UpdateCreditLimitRequest.java`, `PaymentMethod.java`, `User.java`, `CreditLimitValidator.java`, `OrderValidationChain.java`, `OrderCheckoutFacade.java`, `CadernetaPenduraPaymentStrategy.java`, `UserCreditService.java`, `CadernetaPenduraTest.java`, `DesignPatternsUnitTest.java` | `./mvnw test` `24/24` + CI GitHub Actions ✅ + auditoria `Gemini` | ✅ Concluído |
| Sprint 1 — MVP Real (M3) | [#8](https://github.com/yuremarketing/aplicativo-coxinha/issues/8) | Turno 4<br>`T4.1` | PR [#11](https://github.com/yuremarketing/aplicativo-coxinha/pull/11) (`b04255e`) | `README.md`, `DataSeeder.java`, `ProductController.java`, `GlobalExceptionHandler.java`, `Product.java`, `ProductModality.java`, `ProductRepository.java`, `ProductCatalogMockMvcTest.java` | `./mvnw test` `29/29` + CI GitHub Actions ✅ + auditoria `Antigravity` | ✅ Concluído |

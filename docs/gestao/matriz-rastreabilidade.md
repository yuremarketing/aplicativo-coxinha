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

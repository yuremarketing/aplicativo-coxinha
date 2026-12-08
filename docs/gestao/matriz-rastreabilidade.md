# Matriz de Rastreabilidade

Artefato único de rastreabilidade do projeto, registrando entregas, issues, turnos, PRs e arquivos tocados.

## Como manter esta matriz

- **Quem atualiza:** o Dev Especialista do turno, a cada abertura e fechamento de tarefa (`T<turno>.<n>` ou turno de tarefa única).
- **Coluna "Arquivos tocados":** é a base para o Tech Lead conferir independência entre tarefas do mesmo turno.
- **Linhas novas:** uma por entrega relevante (issue fechada, PR mergeado ou documentação entregue por Autoridade Delegada).

## Histórico de Entregas

| Épico | Issue | Turno / Tarefa | PR / Commit | Arquivos tocados | Testes / Validação | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| Sprint 0 — Governança | [#1](https://github.com/yuremarketing/aplicativo-coxinha/issues/1), [#3](https://github.com/yuremarketing/aplicativo-coxinha/issues/3) | Turno 1<br>`T1.1` | Commit `c5e1033` | `AGENTS.md`, `CLAUDE.md`, `GEMINI.md`, `.claude/skills/vigilia/SKILL.md`, `war_room.md`, `HISTORICO.md`, `docs/gestao/roster-agentes.md`, `backlog-produto.md`, `matriz-riscos.md`, `roadmap.md` | `agloop check` | 🔄 Em revisão pelo Tech Lead (`Gemini`) |
| Sprint 0 — Governança | [#2](https://github.com/yuremarketing/aplicativo-coxinha/issues/2) | Turno 1<br>`T1.2` | Commit `fc0ab5b` | `docs/gestao/termo-abertura.md`, `docs/gestao/artefatos/estudo-mercado-catalogo-salgados.pdf`, `docs/gestao/backlog-produto.md`, `docs/gestao/roadmap.md` | `agloop check` 🟢 (12/12 OK) + aprovação PO | ✅ Concluído |
| Sprint 0 — Governança | [#1](https://github.com/yuremarketing/aplicativo-coxinha/issues/1), [#3](https://github.com/yuremarketing/aplicativo-coxinha/issues/3) | Turno 1<br>`T1.3` | Commit Sprint 0 (100%) | `docs/arquitetura/decisoes/ADR-0001-*.md`, `ADR-0002-*.md`, `docs/gestao/definicao-de-pronto.md`, `docs/gestao/mapa-dados-lgpd.md`, `docs/gestao/matriz-rastreabilidade.md`, `docs/gestao/roster-agentes.md`, `.claude/skills/vigilia/SKILL.md` | `agloop check` 🟢 | 🔄 Aguardando auditoria `Gemini` |

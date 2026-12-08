# Definição de Pronto (DoD) e Convenções de Engenharia

## 1. Convenção de Branches
- `main`: branch principal, sempre com testes verdes. **Código de produção nunca entra por commit direto** — sempre via Pull Request revisado pelo Tech Lead e aprovado pelo PO.
- Feature: `feat/issue-<N>-<slug>` (ex.: `feat/issue-4-revisao-dio`)
- Correção: `fix/issue-<N>-<slug>`
- Documentação / Governança: commits escopados permitidos por Autoridade Delegada (`docs/`, `war_room.md`, `HISTORICO.md`, `.claude/skills/`).

## 2. Convenção de Commits (Conventional Commits)
- `feat(escopo): descrição curta (#issue)`
- `fix(escopo): descrição curta (#issue)`
- `test(escopo): descrição curta (#issue)`
- `refactor(escopo): descrição curta (#issue)`
- `docs(escopo): descrição curta (#issue)`
- `chore(escopo): descrição curta`

## 3. Definição de Pronto (DoD) — Código de Produção
Uma issue de código só é considerada **Pronta** quando:
1. Branch criada a partir da `main` atualizada e Pull Request aberto referenciando a issue e o turno do `war_room.md`.
2. **Testes verdes:** `./mvnw test` executa com 100% de sucesso (evidência registrada na Sala de Guerra pelo Tech Lead).
3. **Auditoria de `git diff`:** revisada pelo Tech Lead daquele turno (`STATUS: ACORDO`).
4. **Segurança / LGPD:** nenhum segredo, token, `.env` ou dado pessoal real exposto no diff.
5. **Aprovação explícita do PO** (`Yure Mark`) antes do squash merge na `main`.
6. **Rastreabilidade atualizada:** linha registrada em [`docs/gestao/matriz-rastreabilidade.md`](matriz-rastreabilidade.md).

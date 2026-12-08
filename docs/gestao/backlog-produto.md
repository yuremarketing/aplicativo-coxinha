# Backlog de Produto

## Épico 1 — Sprint 0: Governança AgLoop e Gate de Prontidão
- **Issue vinculada:** [#1](https://github.com/yuremarketing/aplicativo-coxinha/issues/1) (Milestone: `Sprint 0 — Governança (AgLoop)`)
- **Status:** Em andamento
- **Entregas:**
  - [#2](https://github.com/yuremarketing/aplicativo-coxinha/issues/2) — **Entrevista com o PO e Termo de Abertura (Empresa de Coxinha)**
    - *User Story:* Como PO e dono da empresa de coxinha, quero ser entrevistado pelos agentes para formalizar o Termo de Abertura (`docs/gestao/termo-abertura.md`), para garantir que o produto e a arquitetura reflitam os problemas reais da operação.
    - *Critérios de Aceite:* Entrevista concluída; `docs/gestao/termo-abertura.md` aprovado pelo PO sem marcadores `AGLOOP_TODO`.
  - [#3](https://github.com/yuremarketing/aplicativo-coxinha/issues/3) — **Backlog Inicial, Matriz de Riscos, Roadmap e Roster**
    - *User Story:* Como PO, quero os documentos base de gestão preenchidos e revisados, para tornar o projeto administrável conforme o AgLoop e liberar o Gate de Prontidão (🟢).
    - *Critérios de Aceite:* `roster-agentes.md`, `backlog-produto.md`, `matriz-riscos.md`, `roadmap.md` e `SKILL.md` revisados e aprovados; `agloop check` em 🟢.

## Épico 2 — Entrega do Desafio DIO (Design Patterns com Java e Spring)
- **Issue vinculada:** [#4](https://github.com/yuremarketing/aplicativo-coxinha/issues/4)
- **Status:** Planejado (aguardando Gate 🟢)
- **Entregas:**
  - *User Story:* Como desenvolvedor e PO do `aplicativo-coxinha`, quero validar a API rodando ao vivo (H2, DataSeeder, Swagger UI e endpoints `/api/products` e `/api/orders`), decidir sobre melhorias de portfólio (ex.: Observer/Events, MockMvc) e publicar na `main`, para entregar um projeto de excelência no desafio da DIO.
  - *Critérios de Aceite:* Aplicação rodando sem erros; cenários de `PIX`, `CREDIT_CARD` e produto inativo validados; testes verdes (`./mvnw test`); repositório publicado para submissão na DIO.

## Épico 3 — MVP Operacional Real (Empresa de Coxinha)
- **Issue vinculada:** A definir após a entrevista do Termo de Abertura ([#2](https://github.com/yuremarketing/aplicativo-coxinha/issues/2))
- **Status:** Descoberta (Discovery com PO)
- **Entregas:** User stories reais de catálogo, pedidos, operação de cozinha/entrega e canais de venda derivadas da entrevista com o PO **Yure Mark**.

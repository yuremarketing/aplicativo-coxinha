# Backlog de Produto

## Épico 1 — Sprint 0: Governança AgLoop e Gate de Prontidão
- **Issue vinculada:** [#1](https://github.com/yuremarketing/aplicativo-coxinha/issues/1) (Milestone: `Sprint 0 — Governança (AgLoop)`)
- **Status:** ✅ Concluído (Turno 1 aprovado por `Gemini` — Gate 🟢 12/12 OK)
- **Entregas:**
  - [#2](https://github.com/yuremarketing/aplicativo-coxinha/issues/2) — **Entrevista com o PO e Termo de Abertura (Empresa de Coxinha)** — ✅ Concluída (`docs/gestao/termo-abertura.md` + artefato `docs/gestao/artefatos/estudo-mercado-catalogo-salgados.pdf`)
  - [#3](https://github.com/yuremarketing/aplicativo-coxinha/issues/3) — **Backlog Inicial, Matriz de Riscos, Roadmap, Roster, ADRs, DoD e LGPD** — ✅ Concluída e auditada pelo Tech Lead (`Gemini`)

## Épico 2 — Sprint DEV: Revisão Rigorosa e Entrega do Desafio DIO (Design Patterns com Java e Spring)
- **Issue vinculada:** [#4](https://github.com/yuremarketing/aplicativo-coxinha/issues/4) · **PR:** [#5](https://github.com/yuremarketing/aplicativo-coxinha/pull/5) (`5d30482`)
- **Status:** ✅ Concluído (Turno 2 — CI verde `17/17`, validação ao vivo e squash merge aprovado pelo PO)
- **Entregas:**
  - *User Story:* Como desenvolvedor e PO do `aplicativo-coxinha`, quero submeter o código existente a uma revisão rigorosa na Sprint DEV, validar a API rodando ao vivo (H2, `DataSeeder`, Swagger UI e endpoints `/api/products` e `/api/orders`), avaliar diferenciais de portfólio (ex.: `CADERNETA_PENDURA` como nova Strategy, Observer/Spring Events, testes MockMvc) e publicar na `main`, para entregar um projeto exemplar no desafio da DIO.
  - *Critérios de Aceite:* Revisão técnica concluída; aplicação rodando sem erros; cenários de `PIX`, `CREDIT_CARD` e produto inativo validados; testes verdes (`./mvnw test`); repositório publicado para submissão na DIO.

## Épico 3 — MVP Operacional Real (Empresa de Coxinha: Centos/Festas → Loja Física/Delivery → B2B → Franquias)
- **Issue vinculada:** A desdobrar após Marco M2
- **Status:** Descoberta concluída (Termo de Abertura aprovado)
- **Entregas planejadas:**
  - Catálogo real alinhado ao Estudo de Mercado (base brasileira + linha *Sabores do Oriente*, combos 12/50/100 un. e pacotes congelados 25/50 un.);
  - Suporte completo à **Caderneta de Pendura** (limite de crédito, saldo devedor e baixa de pagamento);
  - Persistência real (MySQL) e preparação para operação híbrida (frito na hora + congelados), distribuição B2B para supermercados (lote/rotulagem) e futuras franquias.

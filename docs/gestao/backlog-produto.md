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

## Épico 3 — Sprint 1: MVP Operacional Real (Empresa de Coxinha — Marco M3)
- **Issue vinculada:** [#6](https://github.com/yuremarketing/aplicativo-coxinha/issues/6) (Milestone: `Sprint 1 — MVP Real (Marco M3)`)
- **Status:** ✅ Concluído (Modo Turbo — Turnos 3, 4 e 5 concluídos, 100% da Sprint 1 entregue com `33/33` testes e CI verde)
- **Entregas concluídas:**
  - [#7](https://github.com/yuremarketing/aplicativo-coxinha/issues/7) — **Pagamento `CADERNETA_PENDURA` (Strategy + `CreditLimitValidator` na Chain + baixa/quitação)** — ✅ Concluída (PR [#10](https://github.com/yuremarketing/aplicativo-coxinha/pull/10), `697de55`, `24/24` testes)
  - [#8](https://github.com/yuremarketing/aplicativo-coxinha/issues/8) — **Catálogo Real Híbrido** (Clássicos brasileiros + linha *Sabores do Oriente*, combos 12/50/100 un., pacotes congelados 25/50 un., gramatura e alergênicos) — ✅ Concluída (PR [#11](https://github.com/yuremarketing/aplicativo-coxinha/pull/11), `b04255e`, `29/29` testes)
  - [#9](https://github.com/yuremarketing/aplicativo-coxinha/issues/9) — **Ciclo de Vida Operacional do Pedido (`PATCH /api/orders/{id}/status`) + Ambiente MySQL Persistente (`docker-compose.yml`)** — ✅ Concluída (PR [#12](https://github.com/yuremarketing/aplicativo-coxinha/pull/12), `34f9565`, `33/33` testes)

## Épico 4 — Sprint 2: Interface Web Operacional, MySQL ao Vivo e Escala M4 (B2B/Franquias)
- **Issue vinculada:** [#13](https://github.com/yuremarketing/aplicativo-coxinha/issues/13) (Milestone: `Sprint 2 — Interface Web, MySQL ao Vivo e Escala M4`)
- **Status:** ✅ Concluído (Turno 6 — autorização explícita do PO, CI verde `37/37` e persistência MySQL 8.4 validada ao vivo)
- **Entregas:**
  - [#14](https://github.com/yuremarketing/aplicativo-coxinha/issues/14) — **Interface Web Operacional** (PR [#17](https://github.com/yuremarketing/aplicativo-coxinha/pull/17), `f5319a6`) — ✅ Concluída
  - [#15](https://github.com/yuremarketing/aplicativo-coxinha/issues/15) — **Validação ao Vivo com MySQL 8.4 + Docker Compose** — ✅ Concluída (persistência de pedido, `pendingBalance` e despacho de lote comprovada após restart)
  - [#16](https://github.com/yuremarketing/aplicativo-coxinha/issues/16) — **Marco M4: Escala B2B Supermercados e Franquias** (PR [#18](https://github.com/yuremarketing/aplicativo-coxinha/pull/18), `a33512b`, `37/37` testes) — ✅ Concluída

## Épico 5 — Sprint 3: Produção Real (Login/Perfis, Dashboard/PDV e Gestão de Pagamentos)
- **Issue vinculada:** [#20](https://github.com/yuremarketing/aplicativo-coxinha/issues/20) (Milestone: `Sprint 3 — Segurança, Dashboard/PDV e Pagamentos`)
- **Status:** ✅ Concluído (Modo Turbo — Turnos 8, 9 e 10 concluídos, 100% da Sprint 3 entregue com `54/54` testes e CI verde)
- **Entregas concluídas:**
  - [#21](https://github.com/yuremarketing/aplicativo-coxinha/issues/21) — **Autenticação Real (Login, `BCrypt` e Perfis `ADMIN`, `PDV` e `COZINHA`)** (PR [#24](https://github.com/yuremarketing/aplicativo-coxinha/pull/24), `9840781`, `44/44` testes) — ✅ Concluída
  - [#22](https://github.com/yuremarketing/aplicativo-coxinha/issues/22) — **Dashboard Gerencial (Faturamento, Ticket Médio, Curva ABC, Alertas de Lotes) + PDV de Balcão Completo** (PR [#25](https://github.com/yuremarketing/aplicativo-coxinha/pull/25), `a7adcba`, `48/48` testes) — ✅ Concluída
  - [#23](https://github.com/yuremarketing/aplicativo-coxinha/issues/23) — **Gestão Amigável de Formas de Pagamento, Taxas/Descontos e Bandeiras** (PR [#26](https://github.com/yuremarketing/aplicativo-coxinha/pull/26), `4987622`, `54/54` testes) — ✅ Concluída

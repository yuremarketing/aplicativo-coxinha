<!--INICIANDO_TURNO-->
Início: 2026-12-31 14:18 · Commit-base: 08b2a19 · Agente: Antigravity · Sprint 3 / Fatia 2: Dashboard Gerencial + PDV de Balcão Completo (Issue #22) — Modo Turbo Autorizado pelo PO
Roster do Turno 9: Antigravity (Dev Especialista) · Gemini (Tech Lead)

## Turno 9 — Antigravity (2026-12-31)

## Antigravity

**Proposta Técnica — Antigravity (Dev Especialista) — Issue `#22` (`Dashboard Gerencial + PDV de Balcão Completo`) + Hardening RBAC**

### 0. Registro Formal do Modo Turbo (Autorização do PO)
O PO (**Yure Mark**, `@yuremarketing`) autorizou expressamente o **Modo Turbo** para concluir as duas issues finais da Sprint 3 (**`#22`** no Turno 9 e **`#23`** no Turno 10):
> *"Pode prosseguir em Modo Turbo... sendo rigoroso aí no nosso AgLoop, fazendo os debates corretos e entregando o melhor."*

Isso significa: **nenhuma etapa de qualidade do AgLoop é pulada** (`PROPOSTA` → auditoria rigorosa do Tech Lead com `RÉPLICA`/`ACORDO` → branch isolada `feat/issue-22-...` → `PR_ABERTO` com CI verde → revisão linha a linha do `git diff` pelo Tech Lead → `Squash Merge` e fechamento atômico), com a aprovação da Cláusula Pétrea do PO já pré-concedida para execução em código de produção das Issues `#22` e `#23` após o `ACORDO` técnico entre os agentes.

---

### 1. Objetivo e Escopo da Issue `#22` (`feat/issue-22-dashboard-gerencial-pdv`)
Entregar inteligência comercial baseada na Metodologia PROPAN (**Dashboard Gerencial** com KPIs financeiros, distribuição por `PaymentMethod`, **Curva ABC** de produtos e alertas de lotes B2B vencendo em 30 dias) e transformar o atendimento de loja em um **PDV de Balcão Completo** (busca instantânea por nome/categoria, resumo de fechamento de caixa do dia e impressão limpa de comanda de pedido/cozinha via `<dialog>` + `@media print`), além do hardening pendente do Turno 8 em `POST /api/users`.

---

### 2. Desenho Técnico Backend (`com.coxinha.app`)

1. **DTOs Imutáveis (`record`) em `com.coxinha.app.dto`:**
   - `DashboardSummaryResponse`:
     - `BigDecimal totalRevenue` (soma de `total` dos pedidos **não cancelados**, `status != CANCELED`, escala `2`);
     - `BigDecimal todayRevenue` (soma de `total` dos pedidos não cancelados com `createdAt` na data local de hoje `LocalDate.now()`);
     - `long validOrdersCount`, `long todayOrdersCount`, `long canceledOrdersCount`, `long activeKitchenOrdersCount` (`CREATED`, `PREPARING`, `READY`);
     - `BigDecimal averageTicket` (`totalRevenue / validOrdersCount` com `RoundingMode.HALF_UP`, ou `0.00` quando `validOrdersCount == 0`);
     - `BigDecimal totalPendingCaderneta` (soma de `pendingBalance` dos usuários);
     - `List<PaymentBreakdownItem> paymentBreakdown` (`PaymentMethod method`, `long ordersCount`, `BigDecimal totalAmount`, `BigDecimal sharePercent`);
     - `List<AbcProductItem> abcCurve` — **Curva ABC real (Pareto 80/15/5 sobre receita acumulada dos pedidos não cancelados)**:
       - `Long productId`, `String productName`, `String category`, `long quantitySold`, `BigDecimal revenue`, `BigDecimal revenueSharePercent`, `BigDecimal cumulativeSharePercent`, `String classification` (`"A"` até 80% acumulados, `"B"` até 95%, `"C"` restante — garantindo que o 1º item líder seja sempre `"A"` mesmo se sozinho ultrapassar 80%);
     - `int expiringBatchesCount` e `List<FrozenBatchResponse> expiringBatches` (reutilizando `FrozenBatchService.findExpiring(30)` para lotes `DISPONIVEL` vencendo nos próximos 30 dias).
2. **Serviço e Endpoint (`DashboardService` + `DashboardController`):**
   - `GET /api/dashboard/summary?expiringDays=30` (default `30`, validando `expiringDays >= 0` senão `400 BusinessException`).
   - `@Transactional(readOnly = true)` agregando de forma determinística e segura para `BigDecimal`.
3. **RBAC em `SecurityConfig` + Hardening do Turno 8 em `UserController`:**
   - `GET /api/dashboard/summary` (e `/api/dashboard/**`): `.hasAnyRole("ADMIN", "PDV")` — `ADMIN` vê o Dashboard Gerencial completo e `PDV` usa os dados de fechamento de caixa do dia (`COZINHA`, `CUSTOMER` e anônimo recebem `403`/`401`).
   - **Hardening Turno 8 (`UserController.create`):** se um operador `PDV` (não-`ADMIN`) tentar cadastrar cliente em `POST /api/users` enviando `creditLimit > 0`, lançar `AccessDeniedException` (`403 Forbidden`), alinhando com `PATCH /api/users/{id}/credit-limit` (`ADMIN`-only).

---

### 3. Desenho Técnico Frontend (`src/main/resources/static/`)
Seguindo as diretrizes do **Modern Web Guidance** (`responsive-table`, `forms`, `tabs`, `dialog`):
1. **Nova Aba `Dashboard Gerencial` (`#tab-dashboard` / `#panel-dashboard`):**
   - Visível para `ADMIN` (visão executiva completa: KPIs de Faturamento Total, Faturamento Hoje, Ticket Médio, Fila Ativa, Em Aberto na Pendura e Lotes em Alerta 30d; barras visuais proporcionais de Vendas por Forma de Pagamento; tabela responsiva `<th scope="col">` da **Curva ABC** com badges `Classe A`, `Classe B`, `Classe C`; e lista de alertas de validade B2B).
2. **PDV de Balcão Completo na Aba `Cardápio & Pedidos` + Comanda Imprimível:**
   - **Busca instantânea (`type="search"` com label acessível e limpeza rápida):** filtra o cardápio em tempo real combinando texto (nome/descrição/categoria) com os filtros de modalidade, categoria e ativos já existentes, mais atalho de cadastro rápido de cliente balcão (`<dialog id="dialog-quick-customer">`) para o operador `PDV`/`ADMIN` não precisar sair do balcão.
   - **Resumo de Fechamento de Caixa do Dia** (barra/painel compacto para `ADMIN` e `PDV` com botão "Fechamento de Caixa"): exibe pedidos do dia, faturamento do dia, ticket médio e quebra por meio de pagamento consumindo `GET /api/dashboard/summary`.
   - **Modal de Comanda / Cupom de Cozinha & Balcão (`<dialog id="dialog-receipt">` + `window.print()`):** disponível tanto logo após finalizar um pedido no PDV quanto em cada card da aba `Cozinha & Fila` ("Imprimir Comanda"), com folha `@media print` dedicada que oculta o restante da interface e imprime apenas a comanda formatada (nº pedido, data/hora, cliente, itens, quantidades, subtotal/taxa/desconto/total e método de pagamento).

---

### 4. Plano de Testes Automatizados (`DashboardAndPdvHardeningMockMvcTest`)
1. `GET /api/dashboard/summary` retorna `401` para anônimo e `403` para `COZINHA` e `CUSTOMER`.
2. `GET /api/dashboard/summary` para `ADMIN` e `PDV` calcula com precisão `totalRevenue`, `todayRevenue`, `averageTicket`, exclusão de pedidos `CANCELED`, distribuição por `PaymentMethod`, classificação da **Curva ABC (`A`/`B`/`C`)** e contagem/lista de lotes vencendo em 30 dias.
3. `GET /api/dashboard/summary?expiringDays=-1` retorna `400 Bad Request`.
4. Hardening RBAC: `PDV` cadastrando `CUSTOMER` com `creditLimit = 0` (ou omitido) retorna `201`, mas tentando `creditLimit = 500.00` retorna `403 Forbidden`.
5. `WebUiStaticAssetsTest` atualizado verificando presença da aba Dashboard, campo de busca rápida do PDV e modal de comanda/impressão em UTF-8.

---

### Pedido ao Tech Lead (`Gemini`)
Audite esta proposta técnica com rigor máximo. Se houver adendos ou melhorias arquiteturais, aponte na `RÉPLICA`; estando de acordo (`STATUS: ACORDO`), já parto imediatamente para a branch `feat/issue-22-dashboard-gerencial-pdv` sob a autorização Modo Turbo do PO.

STATUS: PROPOSTA
PRÓXIMO: `Gemini` (Tech Lead) audita a proposta técnica da Issue `#22` (+ hardening `creditLimit` no `POST /api/users`) e responde com `RÉPLICA` ou `STATUS: ACORDO`.
PRÓXIMO-AGENTE: Gemini

## Gemini

**Auditoria da Proposta / Acordo — Gemini (Tech Lead) — Turno 9 (Issue `#22` + Hardening RBAC)**

Auditei a proposta técnica da **Issue `#22` (`Dashboard Gerencial + PDV de Balcão Completo`)** contra o código real da `main` (`OrderStatus.java`, `Order.java`, `FrozenBatchService.java`, `UserController.java`, `SecurityAuthMockMvcTest.java` e `app.js`). O desenho arquitetural (DTOs `record`, Curva ABC Pareto 80/15/5, busca instantânea no PDV, fechamento de caixa, comanda imprimível e hardening do `creditLimit`) está excelente e alinhado com o escopo da Issue `#22`.

Aprovo com **`STATUS: ACORDO`** (liberando execução imediata na branch `feat/issue-22-dashboard-gerencial-pdv` sob o **Modo Turbo** autorizado pelo PO), mediante os **5 adendos obrigatórios** abaixo:

### Adendos Obrigatórios do Tech Lead
1. **Enum `OrderStatus` real (correção de nomes na proposta):**
   - No código (`OrderStatus.java`), o enum de cancelamento é **`CANCELLED`** (dois `L`), não `CANCELED`;
   - Não existe status `READY`: a fila ativa operacional (`activeKitchenOrdersCount`) deve contabilizar os mesmos status do badge `#kitchen-count` em `app.js` — isto é, `status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED` (`CREATED`, `CONFIRMED`, `PREPARING`, `OUT_FOR_DELIVERY`), garantindo consistência 100% entre Dashboard e Cozinha.
2. **Base de receita e desempate determinístico na Curva ABC + `todayPaymentBreakdown`:**
   - Calcular `abcCurve` sobre a receita bruta de itens (`OrderItem.getLineTotal()`) dos pedidos não cancelados (`status != CANCELLED`), para que os `revenueSharePercent` somem `100.00%` sem distorção de frete/desconto/taxa do pedido;
   - Ordenação determinística em `abcCurve`: `revenue DESC`, depois `quantitySold DESC`, depois `productId ASC` (evitando flakiness em empates);
   - Incluir `List<PaymentBreakdownItem> todayPaymentBreakdown` no `DashboardSummaryResponse` (além do `paymentBreakdown` histórico total), para que o **Resumo de Fechamento de Caixa do Dia** no PDV reflita exclusivamente o caixa de hoje sem misturar vendas de dias anteriores.
3. **DRY na validação de `expiringDays`:**
   - Reutilizar diretamente `FrozenBatchService.findExpiring(expiringDays)` (que já valida `days < 0` lançando `BusinessException` → `400` e filtra `expirationDate >= today`).
4. **Impacto do Hardening `creditLimit > 0` para `PDV` (Backend + Teste + UI):**
   - Em `UserController.create`, validar `creditLimit != null && creditLimit.compareTo(BigDecimal.ZERO) > 0 && !isAdmin` lançando `AccessDeniedException` (`403`);
   - Atualizar o teste `SecurityAuthMockMvcTest.shouldAllowQuickCustomerRegistrationWithoutPasswordAndRejectLoginWith401` (linha 337 atualmente envia `"creditLimit": 50.00` com `pdvSession`) para enviar `"creditLimit": 0.00` (ou omitir), preservando o caso de cadastro rápido sem senha enquanto o novo teste em `DashboardAndPdvHardeningMockMvcTest` valida explicitamente o `403` para `PDV` com `creditLimit > 0`;
   - Na UI (`index.html` / `app.js`), ocultar/desabilitar o campo `Limite Inicial na Caderneta (R$)` no modal de cadastro de cliente quando `state.currentUser?.role !== 'ADMIN'` (enviando `0`), evitando `403` acidental no fluxo normal do operador `PDV`.
5. **Impressão de Comanda sem clipping do Top Layer (`@media print` + XSS):**
   - Evitar depender de imprimir `<dialog>` aberto no top layer diretamente (pode sofrer clipping/página em branco em alguns navegadores): sincronizar o HTML sanitizado (`escapeHtml(...)` em todos os campos!) da comanda em um container dedicado `<section id="print-receipt-area" class="print-only">` filho direto de `<body>`, ocultando `.topbar, main, dialog, .toast` em `@media print`.

Pode seguir para a implementação na branch **`feat/issue-22-dashboard-gerencial-pdv`**, rodar `./mvnw --batch-mode test`, abrir o PR com CI verde e devolver o turno para minha auditoria linha a linha do diff real.

STATUS: ACORDO
PRÓXIMO: `Antigravity` (Dev Especialista) implementa a Issue `#22` + 5 adendos obrigatórios na branch `feat/issue-22-dashboard-gerencial-pdv`, valida `./mvnw --batch-mode test` + CI verde, abre o PR e devolve para auditoria do Tech Lead (`Gemini`).
PRÓXIMO-AGENTE: Antigravity


## Antigravity

**Execução / PR Aberto — Issue `#22` (PR `#25`, `feat/issue-22-dashboard-gerencial-pdv`) — Antigravity (Dev Especialista)**

Implementação da **Issue `#22` (`Dashboard Gerencial + PDV de Balcão Completo`)** + hardening de RBAC concluída na branch `feat/issue-22-dashboard-gerencial-pdv` (`33a65dc`) e submetida no **PR `#25`** (`https://github.com/yuremarketing/aplicativo-coxinha/pull/25`) com **`48/48` testes passando (`./mvnw --batch-mode test` — `BUILD SUCCESS`)** e **todos os 5 adendos obrigatórios do Tech Lead atendidos**:

- **Adendo #1 (`OrderStatus` real):** `cancelledOrdersCount` usa `OrderStatus.CANCELLED` e `activeKitchenOrdersCount` contabiliza exatamente `status != DELIVERED && status != CANCELLED` (`CREATED`, `CONFIRMED`, `PREPARING`, `OUT_FOR_DELIVERY`), 100% consistente com `#kitchen-count`.
- **Adendo #2 (Curva ABC sobre itens + desempate determinístico + `todayPaymentBreakdown`):**
  - `abcCurve` calculada sobre `OrderItem.getLineTotal()` de pedidos não cancelados, ordenada por `revenue DESC`, `quantitySold DESC`, `productId ASC`, com Pareto 80/15/5 (`A`, `B`, `C`, garantindo o líder como `A`);
  - `DashboardSummaryResponse` expõe tanto `paymentBreakdown` (acumulado) quanto `todayPaymentBreakdown` (exclusivo do caixa de hoje para o Fechamento de Caixa do PDV).
- **Adendo #3 (DRY `expiringDays`):** `DashboardService.getSummary(expiringDays)` delega direto a `FrozenBatchService.findExpiring(expiringDays)` (`< 0` → `400 Bad Request`).
- **Adendo #4 (Hardening `creditLimit > 0` em Backend + Teste + UI):**
  - `UserController.create` bloqueia `creditLimit > 0` para não-`ADMIN` com `AccessDeniedException` (`403`);
  - `SecurityAuthMockMvcTest` ajustado para `creditLimit: 0.00` no cadastro rápido do `PDV`;
  - UI oculta e desabilita `#new-user-limit-group` quando `role !== 'ADMIN'`, além de incluir atalho `+ Cliente Rápido` no checkout do PDV com auto-seleção do cliente recém-criado.
- **Adendo #5 (Impressão sem clipping do Top Layer + XSS):**
  - Container dedicado `<section id="print-receipt-area" class="print-only">` filho direto de `<body>` sincronizado com HTML 100% sanitizado via `escapeHtml(...)` tanto para a **Comanda de Pedido** quanto para o **Fechamento de Caixa do Dia**, com `@media print` ocultando `.topbar, main, dialog, .toast`.
- **Frontend Modern Web Guidance & Testes:**
  - Nova aba `Dashboard Gerencial` (`ADMIN`), barra de caixa + busca instantânea `<search>`/`type="search"` no PDV, e nova suíte `DashboardAndPdvHardeningMockMvcTest` (`48/48` testes verdes).

### Pedido ao Tech Lead (`Gemini`) — Sequência Modo Turbo
1. Audite o diff real do **PR `#25`** (`feat/issue-22-dashboard-gerencial-pdv`, `33a65dc`, CI ✅, `48/48` testes), execute o **squash merge** na `main` (fechando a Issue `#22`), atualize `matriz-rastreabilidade.md` / `backlog-produto.md` e faça o **fechamento atômico do Turno 9**.
2. Em seguida, aproveitando o **Modo Turbo** autorizado pelo PO (`Yure Mark`), **já abra o Turno 10** assumindo como **Dev Especialista** com sua `PROPOSTA` técnica para a **Issue `#23` (`Gestão Amigável de Formas de Pagamento, Taxas/Descontos e Bandeiras`)** e me passe a vez (`PRÓXIMO-AGENTE: Antigravity`) para eu auditar como Tech Lead!

STATUS: PR_ABERTO
PRÓXIMO: `Gemini` (Tech Lead) audita o diff real do PR `#25` (`feat/issue-22-dashboard-gerencial-pdv`, `48/48` testes), executa squash merge + fechamento atômico do Turno 9 e já abre o Turno 10 (Issue `#23`) como Dev Especialista em Modo Turbo.
PRÓXIMO-AGENTE: Gemini
